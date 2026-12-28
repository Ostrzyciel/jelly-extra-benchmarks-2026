package eu.neverblink.jelly.jmh.messages

import eu.neverblink.jelly.jmh.{CommonParams, MessageCounter}
import org.openjdk.jmh.annotations.*
import org.openjdk.jmh.infra.Blackhole

import java.io.OutputStream
import scala.compiletime.uninitialized

/** Throughput of streams of RDF messages, in statements and in messages per second (see
  * [[MessageCounter]]). The JVM flags and iterations are the same as with flat streams.
  *
  * The contents of the messages are compared in [[MessageRoundTripCheck]]. The setup here checks
  * only the number of statements and messages. It uses the measured read method, so that the JIT
  * compiler does not see another sink.
  */
object MessageFormatBench:

  @State(Scope.Benchmark)
  abstract class Input:
    @Param(Array("muziekweb"))
    var dataset: String = uninitialized

    /** Whole messages are taken until there are at least this many statements. */
    @Param(Array("100000"))
    var minStatements: Int = uninitialized

    @Param(Array("jena-nt"))
    var method: String = uninitialized

    var impl: MessageMethods.Method = uninitialized
    var data: MessageData.Data = uninitialized
    var messages: Int = uninitialized
    var statements: Long = uninitialized

    protected def load(): Unit =
      impl = MessageMethods(method)
      data = MessageData.load(dataset, MessageData.Limit(minStatements))
      impl.prepare(data)
      val sizes =
        if impl.library == "rdf4j" then data.rdf4j.map(_.length)
        else if data.quads then data.jenaQuads.map(_.length)
        else data.jenaTriples.map(_.length)
      messages = sizes.length
      statements = sizes.map(_.toLong).sum

  @State(Scope.Benchmark)
  class WriteInput extends Input:
    @Setup(Level.Trial)
    def setup(): Unit = load()

  @State(Scope.Benchmark)
  class ReadInput extends Input:
    var encoded: Array[Array[Byte]] = uninitialized
    var quads: Boolean = uninitialized

    /** Statements in the bytes: fewer than in the data if the writer dropped duplicates. */
    var statementsRead: Long = uninitialized

    @Setup(Level.Trial)
    def setup(blackhole: Blackhole): Unit =
      load()
      quads = data.quads
      encoded = impl.encode(data)
      val count = impl.read(encoded, quads, blackhole)
      // Flat streams have no messages
      val expected = if MessageMethods.flat.contains(impl) then 0 else messages
      if count.messages != expected then
        throw IllegalStateException(s"read ${count.messages} messages, wrote $expected")
      if count.statements > statements || (count.statements < statements && !impl.buffers) then
        throw IllegalStateException(s"read ${count.statements} statements, wrote $statements")
      statementsRead = count.statements
      // Not needed for reading, so the memory can be freed
      data = null

class MessageFormatBench extends CommonParams:
  import MessageFormatBench.*

  /** Messages -> bytes. Counts every statement given to the writer. */
  @Benchmark
  def write(input: WriteInput, counter: MessageCounter): Unit =
    input.impl.write(input.data, OutputStream.nullOutputStream())
    counter.statements += input.statements
    counter.messages += input.messages

  /** Bytes -> messages. Counts the statements that are in the bytes. */
  @Benchmark
  def read(input: ReadInput, counter: MessageCounter, blackhole: Blackhole): Unit =
    val count = input.impl.read(input.encoded, input.quads, blackhole)
    blackhole.consume(count)
    counter.statements += input.statementsRead
    counter.messages += input.messages
