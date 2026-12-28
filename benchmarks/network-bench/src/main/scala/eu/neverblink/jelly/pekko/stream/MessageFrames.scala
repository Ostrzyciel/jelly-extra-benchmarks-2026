package eu.neverblink.jelly.pekko.stream

import eu.neverblink.jelly.core.memory.RowBuffer
import eu.neverblink.jelly.core.proto.v1.{RdfStreamFrame, RdfStreamOptions}
import eu.neverblink.jelly.core.{JellyConstants, JellyConverterFactory, ProtoEncoder}
import eu.neverblink.jelly.pekko.stream.impl.ColumnFrameWriter

import scala.annotation.nowarn
import scala.jdk.CollectionConverters.*

/** Writes messages as frames in the same way as [[EncoderFlow]] without a size limiter. Jelly-RDF
  * 1.2 is written with ColumnFrameWriter, which is private to this package, and Jelly-RDF 1.1 with
  * ProtoEncoder.
  *
  * EncoderFlow is not used, because it starts a new Jelly stream only for a new Pekko stream. The
  * benchmark needs a new Jelly stream for each repetition of the data, within one gRPC call.
  */
@nowarn("cat=deprecation")
final class MessageFrames[TNode](options: RdfStreamOptions, quads: Boolean)(using
    factory: JellyConverterFactory[TNode, ?, ?, ?],
):
  type Statement = (TNode, TNode, TNode, TNode) => Unit

  private val writer =
    if JellyConstants.requestsRowLayout(options.getVersion) then null
    else ColumnFrameWriter[TNode](options, None)
  private val buffer = RowBuffer.newLazyImmutable(16)
  private val rowEncoder =
    if writer != null then null
    else factory.encoder(ProtoEncoder.Params.of(options, false, buffer))
  private val statement: Statement =
    if writer != null then
      if quads then writer.quad(_, _, _, _) else (s, p, o, _) => writer.triple(s, p, o)
    else if quads then rowEncoder.handleQuad(_, _, _, _)
    else (s, p, o, _) => rowEncoder.handleTriple(s, p, o)

  /** @param write
    *   writes the statements of one message, given a function for one statement (the graph is null
    *   for triples)
    */
  def message(write: Statement => Unit): Seq[RdfStreamFrame] =
    if writer != null then
      writer.write {
        write(statement)
        writer.endGroup()
      }
    else
      write(statement)
      val frame = RdfStreamFrame.newInstance()
      buffer.getRows.asScala.foreach(frame.addRows)
      frame :: Nil
