package eu.neverblink.jelly.jmh.messages

import eu.neverblink.jelly.core.proto.v1.{RdfStreamFrame, RdfStreamOptions, RdfStreamType}
import eu.neverblink.jelly.jmh.TermMatcher
import eu.neverblink.jelly.jmh.TermMatcher.show
import eu.neverblink.jelly.jmh.messages.MessageMethods.{JellyMethod, Method, Variant}
import org.apache.jena.graph.Triple
import org.apache.jena.sparql.core.Quad
import org.eclipse.rdf4j.model.{BNode, Statement}

import scala.collection.mutable
import scala.jdk.CollectionConverters.*
import scala.util.{Failure, Success, Try}

/** Writes streams of messages with every method, reads them back, and compares the number of
  * messages, and every statement of every message.
  *
  * Blank nodes may be renamed within a message. Writers that collect the statements of a message
  * (see [[MessageMethods.Method.buffers]]) are checked for the same set of statements in each
  * message.
  *
  * For Jelly, it also checks the frames: 1.2 streams must be of type MESSAGES and contain the
  * message lengths, and each variant must divide the messages into frames correctly.
  *
  * Additionally, it checks artificial streams with empty messages and messages longer than a frame.
  * They are not used in the benchmarks.
  *
  * {{{
  * MessageRoundTripCheck [-m method,...] [dataset ...]
  * }}}
  */
object MessageRoundTripCheck:

  private def isBlank(term: AnyRef): Boolean = term match
    case n: org.apache.jena.graph.Node => n.isBlank
    case _: BNode => true
    case _ => false

  /** The distinct statements of a message, with blank nodes written as colors (three rounds of
    * color refinement), as in [[eu.neverblink.jelly.jmh.rdf.RdfRoundTripCheck]].
    */
  private def statementSet(method: Method, statements: Seq[AnyRef]): Map[String, Int] =
    val rows = statements.map(method.terms).distinctBy(_.toSeq)
    var color = Map.empty[AnyRef, Int]
    def text(term: AnyRef): String =
      if term == null then "-"
      else if isBlank(term) then "_:" + color.getOrElse(term, 0)
      else term.toString
    for _ <- 1 to 3 do
      val signatures = mutable.HashMap.empty[AnyRef, mutable.ArrayBuffer[String]]
      for row <- rows; p <- row.indices if row(p) != null && isBlank(row(p)) do
        signatures.getOrElseUpdate(row(p), mutable.ArrayBuffer.empty) +=
          row.indices.map(i => if i == p then "*" else text(row(i))).mkString(" ")
      color = signatures.view.mapValues(_.sorted.mkString("\n").hashCode).toMap
    rows.groupMapReduce(_.map(text).mkString(" "))(_ => 1)(_ + _)

  /** Describes the first difference between two messages, if there is one. */
  private[jelly] def compare(
      method: Method,
      expected: Seq[AnyRef],
      actual: Seq[AnyRef],
  ): Option[String] =
    if method.buffers then
      val (e, a) = (statementSet(method, expected), statementSet(method, actual))
      if actual.size != e.values.sum then
        Some(s"read ${actual.size} statements, wrote ${e.values.sum} distinct ones")
      else if e != a then
        Some(s"not the same set, e.g. ${show((e.keySet -- a.keySet).headOption.orNull)}")
      else None
    else if expected.size != actual.size then
      Some(s"read ${actual.size} statements, wrote ${expected.size}")
    else
      val matcher = TermMatcher()
      expected.indices.iterator.flatMap { i =>
        val (e, a) = (method.terms(expected(i)), method.terms(actual(i)))
        e.indices.find(p => !matcher.same(e(p), a(p)))
          .map(p => s"statement $i, position $p: expected ${show(e(p))}, got ${show(a(p))}")
      }.nextOption()

  /** Checks how the messages are divided into frames, and returns a description. */
  private def checkFrames(method: JellyMethod, data: MessageData.Data): String =
    val sizes = method.original(data).map(_.size)
    val frames =
      method.encodeFrames(data).map(b => RdfStreamFrame.parseFrom(b)).toIndexedSeq
    val options = frames.flatMap(_.getRows.asScala.filter(_.hasOptions).map(_.getOptions))
    def ensure(condition: Boolean, message: => String): Unit =
      if !condition then throw IllegalStateException(message)
    // The 1.1 encoder writes the options with the first statement, so not in an empty stream
    if method.variant == Variant.V11 && sizes.forall(_ == 0) then
      ensure(options.isEmpty && frames.size == sizes.size, "unexpected frames")
      return s"${frames.size} frames"
    ensure(options.size == 1, s"${options.size} stream options")
    val o: RdfStreamOptions = options.head
    if method.variant == Variant.V11 then
      ensure(o.getVersion <= 2, s"version ${o.getVersion}")
      ensure(frames.forall(_.getColumns == null), "a 1.1 stream has column batches")
      ensure(frames.size == sizes.size, s"${frames.size} frames for ${sizes.size} messages")
      s"${frames.size} frames"
    else
      ensure(o.getVersion == 3, s"version ${o.getVersion}")
      ensure(o.getStreamType == RdfStreamType.MESSAGES, s"stream type ${o.getStreamType}")
      // Sizes of the messages, computed only from the message lengths
      val lengths = mutable.ArrayBuffer.empty[Int]
      var open = 0
      var spanning = 0
      for frame <- frames do
        val columns = frame.getColumns
        val ends = (0 until columns.getMessageLengths.size).map(columns.getMessageLengths.get)
        for (length, i) <- ends.zipWithIndex do
          if i == 0 && open > 0 then spanning += 1
          lengths += open + length
          open = 0
        open += columns.getRowCount - ends.sum
      ensure(open == 0, s"$open statements after the last message end")
      ensure(lengths == sizes, "the message lengths are not the sizes of the messages")
      val noEnd = frames.count(_.getColumns.getMessageLengths.isEmpty)
      if method.variant == Variant.Single then
        ensure(
          frames.forall(_.getColumns.getMessageLengths.size <= 1),
          "a frame ends more than one message",
        )
        ensure(frames.size - noEnd == sizes.size, "not one frame with a message end per message")
      else
        ensure(
          frames.forall(_.getColumns.getRowCount <= MessageMethods.packedFrameSize),
          "a frame is larger than the frame size",
        )
      s"${frames.size} frames, $noEnd without a message end, $spanning messages over several frames"

  /** @return
    *   whether the messages are the same after reading, and the text to print
    */
  def check(data: MessageData.Data, method: Method): (Boolean, String) =
    Try {
      val original = method.original(data)
      val read = method.readAll(method.encode(data), data.quads)
      val note = method match
        case jelly: JellyMethod => checkFrames(jelly, data)
        case _ => ""
      (original, read, note)
    } match
      case Failure(e) => (false, s"failed: $e")
      case Success((original, read, note)) =>
        if original.size != read.size then
          (false, s"read ${read.size} messages, wrote ${original.size}")
        else
          val bad = original.indices.iterator
            .flatMap(i => compare(method, original(i), read(i)).map(i -> _)).toSeq
          if bad.isEmpty then
            val dropped = original.map(_.size).sum - read.map(_.size).sum
            (
              true,
              s"${original.size} messages" + (if note.isEmpty then "" else s"; $note") +
                (if dropped > 0 then s"; the writer dropped $dropped duplicates" else ""),
            )
          else (false, s"${bad.size} messages differ. Message ${bad.head._1}: ${bad.head._2}")

  /** The same statements divided into messages of the given sizes, for the artificial streams. */
  private def regroup(data: MessageData.Data, label: String, sizes: Seq[Int]): MessageData.Data =
    def cut[T](all: Array[Array[T]], slice: (Int, Int) => Array[T]): Seq[Array[T]] =
      val ends = sizes.scanLeft(0)(_ + _)
      require(ends.last <= all.map(_.length).sum, "not enough statements")
      ends.zip(ends.tail).map((a, b) => slice(a, b))
    def jena: Array[Array[Quad]] | Array[Array[Triple]] =
      if data.quads then
        val flat = data.jenaQuads.flatten
        cut[Quad](data.jenaQuads, flat.slice(_, _)).toArray
      else
        val flat = data.jenaTriples.flatten
        cut[Triple](data.jenaTriples, flat.slice(_, _)).toArray
    def rdf4j =
      val flat = data.rdf4j.flatten
      cut[Statement](data.rdf4j, flat.slice(_, _)).toArray
    MessageData.Data(s"${data.name}/$label", data.quads, data.prefixes, jena, rdf4j)

  private val madeUp: Seq[(String, Seq[Int])] = Seq(
    "empty-messages" -> Seq(0, 0, 5, 0, 1, 0, 0, 0, 30, 0),
    "only-empty" -> Seq(0, 0, 0),
    "long-messages" -> Seq(3, 5000, 1, 0, 2500, 7),
    "frame-edges" -> Seq(1024, 1024, 1023, 1, 0, 1025, 2048, 0, 1),
    "one-statement" -> Seq.fill(3000)(1),
    "one-huge" -> Seq(20000),
  )

  def main(args: Array[String]): Unit =
    var methods: Seq[Method] = MessageMethods.all
    var minStatements = 100_000
    val datasets = mutable.ArrayBuffer.empty[String]
    var rest = args.toList
    while rest.nonEmpty do
      rest match
        case "-m" :: value :: tail =>
          methods = value.split(",").toSeq.map(MessageMethods(_))
          rest = tail
        case "-s" :: value :: tail =>
          minStatements = value.toInt
          rest = tail
        case name :: tail =>
          datasets += name
          rest = tail
        case Nil => ()
    var failures = 0
    def run(data: MessageData.Data): Unit =
      for method <- methods do
        if data.quads && !method.supportsQuads then
          println(f"SKIP  ${data.name}%-42s ${method.name}%-28s triples only")
        else
          val (ok, text) = check(data, method)
          if !ok then failures += 1
          println(f"${if ok then "OK" else "DIFF"}%-5s ${data.name}%-42s ${method.name}%-28s $text")
    for name <- datasets do
      val data = MessageData.load(name, MessageData.Limit(minStatements))
      run(data)
      if name == "muziekweb" || name == "nanopubs" || name == "dbpedia-live" then
        for (label, sizes) <- madeUp do run(regroup(data, label, sizes))
    println(s"\n$failures failing combinations")
    if failures > 0 then sys.exit(1)
