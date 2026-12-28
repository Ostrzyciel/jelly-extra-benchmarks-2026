package eu.neverblink.jelly.netbench

import com.google.protobuf.CodedInputStream
import eu.neverblink.jelly.convert.jena.JenaConverterFactory
import eu.neverblink.jelly.core.RdfHandler.AnyStatementHandler
import eu.neverblink.jelly.core.memory.RowBuffer
import eu.neverblink.jelly.core.proto.v1.{RdfStreamFrame, RdfStreamRow}
import eu.neverblink.jelly.core.{JellyConverterFactory, JellyOptions, ProtoDecoder}
import eu.neverblink.jelly.jmh.UnsyncByteArrayInputStream
import eu.neverblink.jelly.jmh.messages.{MessageData, MessageMethods}
import eu.neverblink.jelly.jmh.messages.MessageMethods.{DocumentMethod, JellyMethod, Variant}
import eu.neverblink.jelly.pekko.stream.MessageFrames
import eu.neverblink.protoc.java.runtime.{MessageFactory, ProtoMessage}
import org.apache.jena.graph.Node

import java.io.{ByteArrayOutputStream, InputStream, OutputStream}
import java.util.zip.{GZIPInputStream, GZIPOutputStream}

/** The messages of a dataset, sent repeatedly. Message `k` that is sent is message `k % size` of
  * the data. Each repetition is a new Jelly stream.
  */
final class Messages(val data: MessageData.Data):
  val size: Int = if data.quads then data.jenaQuads.length else data.jenaTriples.length
  def statements: Long =
    if data.quads then data.jenaQuads.iterator.map(_.length.toLong).sum
    else data.jenaTriples.iterator.map(_.length.toLong).sum

  inline def foreach(index: Int)(inline statement: (Node, Node, Node, Node) => Unit): Unit =
    var i = 0
    if data.quads then
      val quads = data.jenaQuads(index)
      while i < quads.length do
        val q = quads(i)
        statement(q.getSubject, q.getPredicate, q.getObject, q.getGraph)
        i += 1
    else
      val triples = data.jenaTriples(index)
      while i < triples.length do
        val t = triples(i)
        statement(t.getSubject, t.getPredicate, t.getObject, null)
        i += 1

/** Writes messages as byte arrays, for Kafka and for [[ByteStreamService]]. */
trait ByteEncoder:
  def encode(k: Long, emit: Array[Byte] => Unit): Unit

object ByteEncoder:
  private def toBytes(gzip: Boolean)(write: OutputStream => Unit): Array[Byte] =
    val bytes = ByteArrayOutputStream(1024)
    if gzip then
      val out = GZIPOutputStream(bytes)
      write(out)
      out.close()
    else write(bytes)
    bytes.toByteArray

  def apply(method: MessageMethods.Method, messages: Messages, gzip: Boolean): ByteEncoder =
    method match
      case m: DocumentMethod =>
        (k, emit) =>
          emit(toBytes(gzip)(m.writeMessage(messages.data, (k % messages.size).toInt, _)))
      case m: JellyMethod =>
        new ByteEncoder:
          private var target: Array[Byte] => Unit = _ => ()
          private def newStream(): MessageMethods.StreamEncoder[Node] =
            MessageMethods.streamEncoder(
              JenaConverterFactory.getInstance(),
              MessageMethods.jellyOptions(m.preset, m.variant, messages.data.quads),
              m.variant,
              frame =>
                target(if gzip then toBytes(true)(frame.writeTo(_)) else frame.toByteArray),
            )
          private var encoder = newStream()
          override def encode(k: Long, emit: Array[Byte] => Unit): Unit =
            val index = (k % messages.size).toInt
            if index == 0 && k > 0 then encoder = newStream()
            target = emit
            if messages.data.quads then messages.foreach(index)(encoder.quad(_, _, _, _))
            else messages.foreach(index)((s, p, o, _) => encoder.triple(s, p, o))
            encoder.endMessage()

  /** Returns records prepared in advance, for measuring only the transport. */
  def readyMade(records: Array[Array[Byte]]): ByteEncoder =
    (k, emit) => emit(records((k % records.length).toInt))

/** Writes messages as Jelly frames, for the gRPC service of Jelly. */
final class FrameEncoder(method: JellyMethod, messages: Messages):
  private given JenaConverterFactory = JenaConverterFactory.getInstance()
  private def newStream() = MessageFrames[Node](
    MessageMethods.jellyOptions(method.preset, method.variant, messages.data.quads),
    messages.data.quads,
  )
  private var stream = newStream()
  def encode(k: Long): Seq[RdfStreamFrame] =
    val index = (k % messages.size).toInt
    if index == 0 && k > 0 then stream = newStream()
    stream.message(statement => messages.foreach(index)(statement(_, _, _, _)))

/** Receives the decoded statements. */
trait Sink:
  def statement(statement: AnyRef): Unit
  def messageEnd(): Unit

object Decoders:
  /** Reads documents or Jelly frames from byte arrays. */
  def bytes(
      method: MessageMethods.Method,
      quads: Boolean,
      gzip: Boolean,
      sink: Sink,
  ): Array[Byte] => Unit =
    // Closed after each message. Otherwise, the memory of the gzip stream outside the heap is freed
    // only by the garbage collector, which makes the reader slower if there are many messages.
    def withInput(bytes: Array[Byte])(read: InputStream => Unit): Unit =
      val in = UnsyncByteArrayInputStream(bytes)
      if gzip then
        val unzipped = GZIPInputStream(in)
        try read(unzipped)
        finally unzipped.close()
      else read(in)
    method match
      case m: DocumentMethod =>
        val read = m.messageReader(quads, sink.statement(_))
        bytes => {
          withInput(bytes)(read)
          sink.messageEnd()
        }
      case m: JellyMethod =>
        val jelly = JellyStreams(m.variant, sink)
        // Rows are passed to the decoder as soon as they are parsed, as in Jelly-JVM
        val frame =
          RdfStreamFrame.newInstance().setRows(RowBuffer.newSingle(row => jelly.row(row)))
        val reuse: MessageFactory[RdfStreamFrame] = () => frame
        bytes => {
          if gzip then
            withInput(bytes) { in =>
              val _ = ProtoMessage.parseFrom(in, reuse)
            }
          else
            ProtoMessage.mergeFrom(
              frame,
              CodedInputStream.newInstance(bytes),
              ProtoMessage.DEFAULT_MAX_RECURSION_DEPTH,
            )
          jelly.endParsedFrame(frame)
        }

  def frames(method: JellyMethod, sink: Sink): RdfStreamFrame => Unit =
    val jelly = JellyStreams(method.variant, sink)
    frame => jelly.frame(frame)

  /** Decodes a sequence of Jelly streams. Each stream starts with its options. */
  private final class JellyStreams(variant: Variant, sink: Sink):
    private val factory = JenaConverterFactory.getInstance()
    private val converter = factory.decoderConverter()
    private val v11 = variant == Variant.V11
    private val handler = new AnyStatementHandler[Node]:
      override def handleTriple(s: Node, p: Node, o: Node): Unit =
        sink.statement(converter.makeTriple(s, p, o))
      override def handleQuad(s: Node, p: Node, o: Node, g: Node): Unit =
        sink.statement(converter.makeQuad(s, p, o, g))
      // In 1.2 streams, the end of a frame does not end a message
      override def handleMessageEnd(): Unit = sink.messageEnd()
    private def newDecoder(): ProtoDecoder[Node, ?] =
      factory.anyStatementDecoder(handler, JellyOptions.DEFAULT_SUPPORTED_OPTIONS)
    private var decoder: ProtoDecoder[Node, ?] = newDecoder()

    def row(row: RdfStreamRow): Unit =
      if row.hasOptions then decoder = newDecoder()
      decoder.ingestRow(row)

    def endParsedFrame(frame: RdfStreamFrame.Mutable): Unit =
      // This passes the last row to the decoder, and that row may start a new stream
      frame.getRows.clear()
      decoder.endParsedFrame(frame)
      if v11 then sink.messageEnd()

    def frame(frame: RdfStreamFrame): Unit =
      val rows = frame.getRows.iterator
      if rows.hasNext && rows.next().hasOptions then decoder = newDecoder()
      decoder.ingestFrame(frame)
      if v11 then sink.messageEnd()
