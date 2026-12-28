package eu.neverblink.jelly.jmh.messages

import eu.neverblink.jelly.convert.jena.JenaConverterFactory
import eu.neverblink.jelly.convert.jena.riot.JellyLanguage
import eu.neverblink.jelly.convert.rdf4j.Rdf4jConverterFactory
import eu.neverblink.jelly.core.*
import eu.neverblink.jelly.core.RdfHandler.AnyStatementHandler
import eu.neverblink.jelly.core.memory.{EncoderAllocator, RowBuffer}
import eu.neverblink.jelly.core.proto.v1.*
import eu.neverblink.jelly.core.utils.IoUtils
import eu.neverblink.jelly.jmh.{FairSettings, UnsyncByteArrayInputStream}
import eu.neverblink.protoc.java.runtime.{DelimitedMessageWriter, MessageFactory, ProtobufUtil}
import org.apache.jena.graph.{Node, Triple}
import org.apache.jena.riot.system.{StreamRDFBase, StreamRDFWriter}
import org.apache.jena.riot.{RDFFormat, RDFParserBuilder, RDFWriter}
import org.apache.jena.sparql.core.{DatasetGraphFactory, Quad}
import org.apache.jena.sparql.graph.GraphFactory
import org.eclipse.rdf4j.model.{Statement, Value}
import org.eclipse.rdf4j.rio.helpers.AbstractRDFHandler
import org.eclipse.rdf4j.rio.{Rio, WriterConfig, RDFFormat as Rdf4jFormat}
import org.openjdk.jmh.infra.Blackhole

import java.io.{ByteArrayOutputStream, InputStream, OutputStream}
import scala.annotation.nowarn
import scala.collection.mutable

/** Every way of writing and reading a stream of RDF messages used in [[MessageFormatBench]].
  *
  * Jena and RDF4J do not support messages. Therefore, in formats other than Jelly, each message is
  * a separate, complete document with its own prefixes. Jelly has three variants:
  *
  *   - `jelly12-packed` – Jelly-RDF 1.2, many messages per frame, up to 1,024 statements. A message
  *     can continue in the next frame.
  *   - `jelly12-single` – Jelly-RDF 1.2, the frame is ended after every message.
  *   - `jelly11` – Jelly-RDF 1.1, one frame per message. Only the end of a frame can mark the end
  *     of a message.
  *
  * Both 1.2 variants are streams of type MESSAGES with explicit message lengths. Their reader uses
  * only these lengths to find the messages, and ignores the ends of frames.
  *
  * The settings are in [[FairSettings]], and are the same as with flat streams. Objects that a
  * library allows to be reused for many messages are reused (the parser and writer settings of
  * RDF4J, and the parser builder of Jena).
  */
// Jelly-RDF 1.1 is written with the deprecated ProtoEncoder. The copies of inlined anonymous classes
// (E197) are intended, see readInto.
@nowarn("cat=deprecation") @nowarn("id=E197")
object MessageMethods:

  /** Frame size of `jelly12-packed`, the default in Jelly-JVM. */
  val packedFrameSize = 1024

  /** Statements and messages read. */
  final case class Count(statements: Long, messages: Long)

  sealed trait Method:
    def name: String
    def library: String

    /** Whether the writer collects the statements of a message before writing them, in an order of
      * its own and without duplicates.
      */
    def buffers: Boolean
    def supportsQuads: Boolean

    /** Creates the statements of the library before the measurement. */
    def prepare(data: MessageData.Data): Unit

    /** Writes the whole stream of messages. */
    def write(data: MessageData.Data, out: OutputStream): Unit

    /** What [[read]] reads: one array per message, or for Jelly, one array with all the frames of
      * the stream, each with its length before it.
      */
    def encode(data: MessageData.Data): Array[Array[Byte]]

    def read(encoded: Array[Array[Byte]], quads: Boolean, blackhole: Blackhole): Count

    /** Reads all messages. This is a separate method, so that [[read]] has only one sink, see
      * [[eu.neverblink.jelly.jmh.rdf.RdfMethods.Method.readAll]].
      */
    def readAll(encoded: Array[Array[Byte]], quads: Boolean): IndexedSeq[IndexedSeq[AnyRef]]

    /** The messages that [[write]] writes, as objects of this library. */
    def original(data: MessageData.Data): IndexedSeq[IndexedSeq[AnyRef]]

    /** Subject, predicate, object, and graph (null for triples and the default graph). */
    def terms(statement: AnyRef): Array[AnyRef]

  /** A format that writes each message as a document. The two methods are for the network
    * benchmarks, in which messages are written and read one at a time.
    */
  sealed trait DocumentMethod extends Method:
    def writeMessage(data: MessageData.Data, index: Int, out: OutputStream): Unit

    /** A reader of single messages, which passes every statement to the sink. */
    def messageReader(quads: Boolean, sink: AnyRef => Unit): InputStream => Unit

  /** Collects messages for `readAll`. */
  private final class Collector:
    val messages = mutable.ArrayBuffer.empty[IndexedSeq[AnyRef]]
    val current = mutable.ArrayBuffer.empty[AnyRef]
    def end(): Unit =
      messages += current.toIndexedSeq
      current.clear()
    def result(): IndexedSeq[IndexedSeq[AnyRef]] =
      if current.nonEmpty then
        throw IllegalStateException(s"${current.size} statements after the end of the last message")
      messages.toIndexedSeq

  private trait JenaLibrary extends Method:
    override def library = "jena"
    override def prepare(data: MessageData.Data): Unit =
      val _ = if data.quads then data.jenaQuads else data.jenaTriples
    override def original(data: MessageData.Data): IndexedSeq[IndexedSeq[AnyRef]] =
      if data.quads then data.jenaQuads.toIndexedSeq.map(_.toIndexedSeq)
      else data.jenaTriples.toIndexedSeq.map(_.toIndexedSeq)
    override def terms(statement: AnyRef): Array[AnyRef] = statement match
      case t: Triple => Array(t.getSubject, t.getPredicate, t.getObject, null)
      case q: Quad =>
        Array(
          q.getSubject,
          q.getPredicate,
          q.getObject,
          if Quad.isDefaultGraph(q.getGraph) then null else q.getGraph,
        )

  private trait Rdf4jLibrary extends Method:
    override def library = "rdf4j"
    override def prepare(data: MessageData.Data): Unit =
      val _ = data.rdf4j
    override def original(data: MessageData.Data): IndexedSeq[IndexedSeq[AnyRef]] =
      data.rdf4j.toIndexedSeq.map(_.toIndexedSeq)
    override def terms(statement: AnyRef): Array[AnyRef] =
      val st = statement.asInstanceOf[Statement]
      Array(st.getSubject, st.getPredicate, st.getObject, st.getContext)

  // ------------------------------------------------------------ one document per message

  private final class JenaDocuments(
      val name: String,
      triplesFormat: RDFFormat,
      quadsFormat: RDFFormat | Null,
  ) extends JenaLibrary,
        DocumentMethod:
    override def writeMessage(data: MessageData.Data, index: Int, out: OutputStream): Unit =
      writeOne(data, index, out)

    override def messageReader(quads: Boolean, sink: AnyRef => Unit): InputStream => Unit =
      val builder = FairSettings.jenaParser(
        org.apache.jena.riot.RDFParser.create().lang(format(quads).getLang),
      )
      val output = new StreamRDFBase:
        override def triple(triple: Triple): Unit = sink(triple)
        override def quad(quad: Quad): Unit = sink(quad)
      in => builder.source(in).parse(output)

    override val buffers: Boolean = !StreamRDFWriter.registered(triplesFormat)
    override def supportsQuads: Boolean = quadsFormat != null

    private def format(quads: Boolean): RDFFormat =
      if !quads then triplesFormat
      else if quadsFormat == null then
        throw UnsupportedOperationException(s"'$name' cannot write quads")
      else quadsFormat

    override def write(data: MessageData.Data, out: OutputStream): Unit =
      val n = if data.quads then data.jenaQuads.length else data.jenaTriples.length
      var i = 0
      while i < n do
        writeOne(data, i, out)
        i += 1

    override def encode(data: MessageData.Data): Array[Array[Byte]] =
      val n = if data.quads then data.jenaQuads.length else data.jenaTriples.length
      Array.tabulate(n) { i =>
        val out = ByteArrayOutputStream()
        writeOne(data, i, out)
        out.toByteArray
      }

    private def writeOne(data: MessageData.Data, i: Int, out: OutputStream): Unit =
      if buffers then writeBuffered(data, i, out) else writeStream(data, i, out)

    private def writeStream(data: MessageData.Data, i: Int, out: OutputStream): Unit =
      val writer = StreamRDFWriter.getWriterStream(out, format(data.quads))
      writer.start()
      data.prefixes.foreach((p, ns) => writer.prefix(p, ns))
      var j = 0
      if data.quads then
        val quads = data.jenaQuads(i)
        while j < quads.length do
          writer.quad(quads(j))
          j += 1
      else
        val triples = data.jenaTriples(i)
        while j < triples.length do
          writer.triple(triples(j))
          j += 1
      writer.finish()

    private def writeBuffered(data: MessageData.Data, i: Int, out: OutputStream): Unit =
      val f = format(data.quads)
      if data.quads then
        val dataset = DatasetGraphFactory.create()
        data.prefixes.foreach((p, ns) => dataset.prefixes().add(p, ns))
        data.jenaQuads(i).foreach(dataset.add)
        FairSettings.jenaWriter(RDFWriter.source(dataset).format(f)).output(out)
      else
        val graph = GraphFactory.createDefaultGraph()
        data.prefixes.foreach((p, ns) => graph.getPrefixMapping.setNsPrefix(p, ns))
        data.jenaTriples(i).foreach(graph.add)
        FairSettings.jenaWriter(RDFWriter.source(graph).format(f)).output(out)

    override def read(encoded: Array[Array[Byte]], quads: Boolean, blackhole: Blackhole): Count =
      Count(readInto(encoded, quads)(blackhole.consume)(()), encoded.length)

    override def readAll(
        encoded: Array[Array[Byte]],
        quads: Boolean,
    ): IndexedSeq[IndexedSeq[AnyRef]] =
      val c = Collector()
      val _ = readInto(encoded, quads)(c.current += _)(c.end())
      c.result()

    // Inlined, so that read and readAll each have their own copy of the parser's sink
    private inline def readInto(encoded: Array[Array[Byte]], quads: Boolean)(
        inline sink: AnyRef => Unit,
    )(inline endMessage: => Unit): Long =
      var statements = 0L
      val builder: RDFParserBuilder = FairSettings.jenaParser(
        org.apache.jena.riot.RDFParser.create().lang(format(quads).getLang),
      )
      val output = new StreamRDFBase:
        override def triple(triple: Triple): Unit =
          sink(triple)
          statements += 1
        override def quad(quad: Quad): Unit =
          sink(quad)
          statements += 1
      var i = 0
      while i < encoded.length do
        builder.source(UnsyncByteArrayInputStream(encoded(i))).parse(output)
        endMessage
        i += 1
      statements

  private final class Rdf4jDocuments(
      val name: String,
      triplesFormat: Rdf4jFormat,
      quadsFormat: Rdf4jFormat | Null,
      val buffers: Boolean,
  ) extends Rdf4jLibrary,
        DocumentMethod:
    override def writeMessage(data: MessageData.Data, index: Int, out: OutputStream): Unit =
      writeOne(data, index, out)

    override def messageReader(quads: Boolean, sink: AnyRef => Unit): InputStream => Unit =
      val parser = Rio.createParser(format(quads))
      FairSettings.rdf4jParser(parser)
      parser.setRDFHandler(new AbstractRDFHandler:
        override def handleStatement(st: Statement): Unit = sink(st))
      in => parser.parse(in)

    override def supportsQuads: Boolean = quadsFormat != null
    private def format(quads: Boolean): Rdf4jFormat =
      if !quads then triplesFormat
      else if quadsFormat == null then
        throw UnsupportedOperationException(s"'$name' cannot write quads")
      else quadsFormat

    // This also turns off pretty printing
    private val writerConfig = FairSettings.rdf4jWriter(WriterConfig())

    override def write(data: MessageData.Data, out: OutputStream): Unit =
      var i = 0
      while i < data.rdf4j.length do
        writeOne(data, i, out)
        i += 1

    override def encode(data: MessageData.Data): Array[Array[Byte]] =
      Array.tabulate(data.rdf4j.length) { i =>
        val out = ByteArrayOutputStream()
        writeOne(data, i, out)
        out.toByteArray
      }

    private def writeOne(data: MessageData.Data, i: Int, out: OutputStream): Unit =
      val writer = Rio.createWriter(format(data.quads), out)
      writer.setWriterConfig(writerConfig)
      writer.startRDF()
      data.prefixes.foreach((p, ns) => writer.handleNamespace(p, ns))
      val statements = data.rdf4j(i)
      var j = 0
      while j < statements.length do
        writer.handleStatement(statements(j))
        j += 1
      writer.endRDF()

    override def read(encoded: Array[Array[Byte]], quads: Boolean, blackhole: Blackhole): Count =
      Count(readInto(encoded, quads)(blackhole.consume)(()), encoded.length)

    override def readAll(
        encoded: Array[Array[Byte]],
        quads: Boolean,
    ): IndexedSeq[IndexedSeq[AnyRef]] =
      val c = Collector()
      val _ = readInto(encoded, quads)(c.current += _)(c.end())
      c.result()

    private inline def readInto(encoded: Array[Array[Byte]], quads: Boolean)(
        inline sink: AnyRef => Unit,
    )(inline endMessage: => Unit): Long =
      var statements = 0L
      val parser = Rio.createParser(format(quads))
      FairSettings.rdf4jParser(parser)
      parser.setRDFHandler(new AbstractRDFHandler:
        override def handleStatement(st: Statement): Unit =
          sink(st)
          statements += 1)
      var i = 0
      while i < encoded.length do
        parser.parse(UnsyncByteArrayInputStream(encoded(i)))
        endMessage
        i += 1
      statements

  // ------------------------------------------------------------ Jelly

  enum Variant(val label: String):
    case Packed extends Variant("jelly12-packed")
    case Single extends Variant("jelly12-single")
    case V11 extends Variant("jelly11")

    /** A flat stream without messages, in frames of up to 1,024 statements. Used only to compare
      * the low-level API with the Jena and RDF4J integrations.
      */
    case Flat extends Variant("jelly12-flat")

  def jellyOptions(preset: String, variant: Variant, quads: Boolean): RdfStreamOptions =
    val options = (if preset == "small" then JellyOptions.SMALL_STRICT
                   else JellyOptions.BIG_STRICT)
      .clone()
      .setPhysicalType(if quads then PhysicalStreamType.QUADS else PhysicalStreamType.TRIPLES)
    variant match
      case Variant.V11 =>
        options
          .setVersion(JellyConstants.PROTO_VERSION_1_1_X)
          .setLogicalType(if quads then LogicalStreamType.DATASETS else LogicalStreamType.GRAPHS)
      case Variant.Flat => options.setStreamType(RdfStreamType.FLAT)
      case _ => options.setStreamType(RdfStreamType.MESSAGES)

  /** Writes the statements of one stream with the low-level API of Jelly. */
  sealed abstract class StreamEncoder[TNode]:
    def triple(s: TNode, p: TNode, o: TNode): Unit
    def quad(s: TNode, p: TNode, o: TNode, g: TNode): Unit
    def endMessage(): Unit
    def endStream(): Unit

  private final class ColumnStreamEncoder[TNode](
      factory: JellyConverterFactory[TNode, ?, ?, ?],
      options: RdfStreamOptions,
      variant: Variant,
      onFrame: RdfStreamFrame => Unit,
  ) extends StreamEncoder[TNode]:
    private val single = variant == Variant.Single
    private val flat = variant == Variant.Flat
    private val encoder = factory.encoder(
      RdfEncoder.Params.of(
        options,
        // With one message per frame, a message is split only if the lookup tables are full
        if single then RdfEncoder.MAX_FRAME_SIZE else packedFrameSize,
        frame => onFrame(frame),
      ),
    )
    override def triple(s: TNode, p: TNode, o: TNode): Unit = encoder.handleTriple(s, p, o)
    override def quad(s: TNode, p: TNode, o: TNode, g: TNode): Unit =
      encoder.handleQuad(s, p, o, g)
    override def endMessage(): Unit =
      if !flat then
        encoder.handleMessageEnd()
        if single then encoder.flush()
    override def endStream(): Unit = encoder.flush()

  private final class RowStreamEncoder[TNode](
      factory: JellyConverterFactory[TNode, ?, ?, ?],
      options: RdfStreamOptions,
      onFrame: RdfStreamFrame => Unit,
  ) extends StreamEncoder[TNode]:
    // Reused buffers, as in the 1.1 writers of Jelly-JVM
    private val buffer = RowBuffer.newReusableForEncoder(2048)
    private val allocator = EncoderAllocator.newArenaAllocator(8192)
    private val frame = RdfStreamFrame.newInstance().setRows(buffer)
    private val encoder =
      factory.encoder(ProtoEncoder.Params.of(options, false, buffer, allocator))
    override def triple(s: TNode, p: TNode, o: TNode): Unit = encoder.handleTriple(s, p, o)
    override def quad(s: TNode, p: TNode, o: TNode, g: TNode): Unit =
      encoder.handleQuad(s, p, o, g)
    override def endMessage(): Unit =
      frame.resetCachedSize()
      onFrame(frame)
      buffer.clear()
      allocator.releaseAll()
    override def endStream(): Unit = ()

  def streamEncoder[TNode](
      factory: JellyConverterFactory[TNode, ?, ?, ?],
      options: RdfStreamOptions,
      variant: Variant,
      onFrame: RdfStreamFrame => Unit,
  ): StreamEncoder[TNode] =
    if variant == Variant.V11 then RowStreamEncoder(factory, options, onFrame)
    else ColumnStreamEncoder(factory, options, variant, onFrame)

  sealed trait JellyMethod extends Method:
    def preset: String
    def variant: Variant
    override val name: String = s"$library-${variant.label}-$preset"
    override def buffers: Boolean = false
    override def supportsQuads: Boolean = true

    protected def writeFrames(data: MessageData.Data, onFrame: RdfStreamFrame => Unit): Unit

    override final def write(data: MessageData.Data, out: OutputStream): Unit =
      val coded = ProtobufUtil.createCodedOutputStream(out)
      val frames = DelimitedMessageWriter(coded)
      if variant == Variant.Packed || variant == Variant.Flat then
        writeFrames(data, frame => frames.write(frame))
      else
        // Flushed after each message, so that it can be sent immediately
        writeFrames(
          data,
          frame => {
            frames.write(frame)
            coded.flush()
          },
        )
      coded.flush()
      out.flush()

    override final def encode(data: MessageData.Data): Array[Array[Byte]] =
      val out = ByteArrayOutputStream()
      write(data, out)
      Array(out.toByteArray)

    /** The frames one by one, without their lengths, as they are sent over Kafka or gRPC. */
    final def encodeFrames(data: MessageData.Data): Array[Array[Byte]] =
      val frames = mutable.ArrayBuffer.empty[Array[Byte]]
      writeFrames(data, frame => frames += frame.toByteArray)
      frames.toArray

    /** Passes the frames to a decoder, and calls `endFrame` after each. */
    protected final inline def decode(
        encoded: Array[Array[Byte]],
        decoder: ProtoDecoder[?, ?],
    )(inline endFrame: => Unit): Unit =
      // Rows are passed to the decoder as soon as they are parsed, as in the readers of Jelly-JVM
      val frame =
        RdfStreamFrame.newInstance().setRows(RowBuffer.newSingle(row => decoder.ingestRow(row)))
      val reuse: MessageFactory[RdfStreamFrame] = () => frame
      var i = 0
      while i < encoded.length do
        IoUtils.readStream[RdfStreamFrame](
          UnsyncByteArrayInputStream(encoded(i)),
          reuse,
          _ => {
            decoder.endParsedFrame(frame)
            endFrame
          },
        )
        i += 1

  private final class JenaJelly(val variant: Variant, val preset: String)
      extends JenaLibrary,
        JellyMethod:
    private val factory = JenaConverterFactory.getInstance()

    override protected def writeFrames(
        data: MessageData.Data,
        onFrame: RdfStreamFrame => Unit,
    ): Unit =
      val encoder =
        streamEncoder(factory, jellyOptions(preset, variant, data.quads), variant, onFrame)
      var i = 0
      if data.quads then
        val messages = data.jenaQuads
        while i < messages.length do
          val quads = messages(i)
          var j = 0
          while j < quads.length do
            val q = quads(j)
            encoder.quad(q.getSubject, q.getPredicate, q.getObject, q.getGraph)
            j += 1
          encoder.endMessage()
          i += 1
      else
        val messages = data.jenaTriples
        while i < messages.length do
          val triples = messages(i)
          var j = 0
          while j < triples.length do
            val t = triples(j)
            encoder.triple(t.getSubject, t.getPredicate, t.getObject)
            j += 1
          encoder.endMessage()
          i += 1
      encoder.endStream()

    override def read(encoded: Array[Array[Byte]], quads: Boolean, blackhole: Blackhole): Count =
      var messages = 0L
      val statements = readInto(encoded)(blackhole.consume)(messages += 1)
      Count(statements, messages)

    override def readAll(
        encoded: Array[Array[Byte]],
        quads: Boolean,
    ): IndexedSeq[IndexedSeq[AnyRef]] =
      val c = Collector()
      val _ = readInto(encoded)(c.current += _)(c.end())
      c.result()

    private inline def readInto(encoded: Array[Array[Byte]])(
        inline sink: AnyRef => Unit,
    )(inline endMessage: => Unit): Long =
      var statements = 0L
      val converter = factory.decoderConverter()
      val v11 = variant == Variant.V11
      val handler = new AnyStatementHandler[Node]:
        override def handleTriple(s: Node, p: Node, o: Node): Unit =
          sink(converter.makeTriple(s, p, o))
          statements += 1
        override def handleQuad(s: Node, p: Node, o: Node, g: Node): Unit =
          sink(converter.makeQuad(s, p, o, g))
          statements += 1
        override def handleMessageEnd(): Unit = endMessage
      decode(
        encoded,
        factory.anyStatementDecoder(handler, JellyOptions.DEFAULT_SUPPORTED_OPTIONS),
      )(if v11 then endMessage)
      statements

  private final class Rdf4jJelly(val variant: Variant, val preset: String)
      extends Rdf4jLibrary,
        JellyMethod:
    private val factory = Rdf4jConverterFactory.getInstance()

    override protected def writeFrames(
        data: MessageData.Data,
        onFrame: RdfStreamFrame => Unit,
    ): Unit =
      val encoder =
        streamEncoder(factory, jellyOptions(preset, variant, data.quads), variant, onFrame)
      val quads = data.quads
      val messages = data.rdf4j
      var i = 0
      while i < messages.length do
        val statements = messages(i)
        var j = 0
        while j < statements.length do
          val st = statements(j)
          if quads then
            encoder.quad(st.getSubject, st.getPredicate, st.getObject, st.getContext)
          else encoder.triple(st.getSubject, st.getPredicate, st.getObject)
          j += 1
        encoder.endMessage()
        i += 1
      encoder.endStream()

    override def read(encoded: Array[Array[Byte]], quads: Boolean, blackhole: Blackhole): Count =
      var messages = 0L
      val statements = readInto(encoded)(blackhole.consume)(messages += 1)
      Count(statements, messages)

    override def readAll(
        encoded: Array[Array[Byte]],
        quads: Boolean,
    ): IndexedSeq[IndexedSeq[AnyRef]] =
      val c = Collector()
      val _ = readInto(encoded)(c.current += _)(c.end())
      c.result()

    private inline def readInto(encoded: Array[Array[Byte]])(
        inline sink: AnyRef => Unit,
    )(inline endMessage: => Unit): Long =
      var statements = 0L
      val converter = factory.decoderConverter()
      val v11 = variant == Variant.V11
      val handler = new AnyStatementHandler[Value]:
        override def handleTriple(s: Value, p: Value, o: Value): Unit =
          sink(converter.makeTriple(s, p, o))
          statements += 1
        override def handleQuad(s: Value, p: Value, o: Value, g: Value): Unit =
          sink(converter.makeQuad(s, p, o, g))
          statements += 1
        override def handleMessageEnd(): Unit = endMessage
      decode(
        encoded,
        factory.anyStatementDecoder(handler, JellyOptions.DEFAULT_SUPPORTED_OPTIONS),
      )(if v11 then endMessage)
      statements

  // ------------------------------------------------------------ all methods

  FairSettings.initJena()
  JellyLanguage.register()

  private val presets = Seq("small", "big")
  private val messageVariants = Seq(Variant.Packed, Variant.Single, Variant.V11)

  /** The methods of block A. */
  val all: IndexedSeq[Method] = IndexedSeq(
    JenaDocuments("jena-nt", RDFFormat.NTRIPLES, RDFFormat.NQUADS),
    JenaDocuments("jena-ttl", RDFFormat.TURTLE_BLOCKS, RDFFormat.TRIG_BLOCKS),
    JenaDocuments("jena-rdfxml", RDFFormat.RDFXML_PLAIN, null),
    JenaDocuments("jena-jsonld", RDFFormat.JSONLD11_FLAT, RDFFormat.JSONLD11_FLAT),
    JenaDocuments("jena-thrift", RDFFormat.RDF_THRIFT, RDFFormat.RDF_THRIFT),
    JenaDocuments("jena-protobuf", RDFFormat.RDF_PROTO, RDFFormat.RDF_PROTO),
  ) ++ messageVariants.flatMap(v => presets.map(JenaJelly(v, _))) ++ IndexedSeq(
    Rdf4jDocuments("rdf4j-nt", Rdf4jFormat.NTRIPLES, Rdf4jFormat.NQUADS, buffers = false),
    Rdf4jDocuments("rdf4j-ttl", Rdf4jFormat.TURTLE, Rdf4jFormat.TRIG, buffers = false),
    Rdf4jDocuments("rdf4j-rdfxml", Rdf4jFormat.RDFXML, null, buffers = false),
    Rdf4jDocuments("rdf4j-jsonld", Rdf4jFormat.JSONLD, Rdf4jFormat.JSONLD, buffers = true),
    Rdf4jDocuments("rdf4j-binary", Rdf4jFormat.BINARY, Rdf4jFormat.BINARY, buffers = false),
  ) ++ messageVariants.flatMap(v => presets.map(Rdf4jJelly(v, _)))

  /** Flat streams through the low-level API, only for block C. */
  val flat: IndexedSeq[Method] =
    presets.map(JenaJelly(Variant.Flat, _)).toIndexedSeq ++ presets.map(Rdf4jJelly(Variant.Flat, _))

  private val byName = (all ++ flat).map(m => m.name -> m).toMap

  def apply(name: String): Method = byName.getOrElse(
    name,
    throw IllegalArgumentException(
      s"Unknown method '$name'. Available: ${(all ++ flat).map(_.name).mkString(", ")}",
    ),
  )
