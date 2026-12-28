package eu.neverblink.jelly.jmh.messages

import eu.neverblink.jelly.jmh.FairSettings
import org.apache.jena.graph.Triple
import org.apache.jena.riot.system.{ErrorHandlerFactory, StreamRDFBase}
import org.apache.jena.riot.{Lang, RDFParser}
import org.apache.jena.sparql.core.Quad

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets.UTF_8
import scala.collection.mutable
import scala.util.Try

/** Text logs of RDF messages, as defined by the RDF Messages draft of 15 December 2026
  * (https://w3c-cg.github.io/rsp/spec/serializations/turtle): a `VERSION` line, then the messages,
  * each ended with a `MESSAGE` line.
  *
  * Jena and RDF4J have no support for these logs, so they are put together from documents written
  * with the writers of the libraries. A Turtle or TriG log contains the prefixes only once. The
  * logs are used only in the size report.
  *
  * The reader is used only for checking, and expects each delimiter on a separate line. Running
  * this object checks the reader and the writer with the test cases from the draft
  * (https://w3c-cg.github.io/rsp/spec/serializations/turtle-tests).
  */
object MessageLog:

  // The datasets are RDF 1.1
  private val header = "VERSION \"1.1-messages\"\n"
  private val delimiter = "MESSAGE\n"
  private val prefixLine = """(?i)^\s*@?prefix\s.*""".r

  /** @param documents
    *   the messages, each as a complete document in the same format
    */
  def write(documents: Array[Array[Byte]]): Array[Byte] =
    val out = ByteArrayOutputStream()
    out.write(header.getBytes(UTF_8))
    var prefixes: Option[Seq[String]] = None
    for document <- documents do
      val lines = String(document, UTF_8).linesWithSeparators.toSeq
      val (head, body) = lines.span(l => l.isBlank || prefixLine.matches(l.stripLineEnd))
      val declared = head.filterNot(_.isBlank)
      if prefixes.isEmpty then
        prefixes = Some(declared)
        declared.foreach(l => out.write(l.getBytes(UTF_8)))
      else if !prefixes.contains(declared) then
        throw IllegalStateException(s"The prefixes changed: $declared")
      body.foreach(l => out.write(l.getBytes(UTF_8)))
      if body.nonEmpty && !body.last.endsWith("\n") then out.write('\n')
      out.write(delimiter.getBytes(UTF_8))
    out.toByteArray

  /** Reads a log into messages, each a sequence of quads or triples. */
  def read(log: String, lang: Lang): IndexedSeq[IndexedSeq[AnyRef]] =
    val versionLine = """(?i)^\s*(?:VERSION\s+"([^"]*)"|@version\s+"([^"]*)"\s*\.)\s*(#.*)?$""".r
    val delimiterLine = """^\s*(?:MESSAGE|@message\s*\.)\s*(#.*)?$""".r
    val messages = mutable.ArrayBuffer.empty[IndexedSeq[AnyRef]]
    val prefixes = mutable.ArrayBuffer.empty[String]
    val chunk = StringBuilder()
    var messagesMode = false

    def parseChunk(): IndexedSeq[AnyRef] =
      val statements = mutable.ArrayBuffer.empty[AnyRef]
      // Prefixes from earlier messages are still valid, blank node labels are not
      RDFParser
        .fromString(prefixes.mkString("", "\n", "\n") + chunk.result(), lang)
        .errorHandler(ErrorHandlerFactory.errorHandlerStrictNoLogging)
        .parse(new StreamRDFBase:
          override def triple(t: Triple): Unit = statements += t
          override def quad(q: Quad): Unit = statements += q)
      prefixes ++= chunk.result().linesIterator.filter(prefixLine.matches)
      chunk.clear()
      statements.toIndexedSeq

    for line <- log.split("\n", -1) do
      line match
        case versionLine(a, b, _) => messagesMode = Option(a).getOrElse(b).endsWith("-messages")
        case delimiterLine(_) if messagesMode => messages += parseChunk()
        case _ => chunk.append(line).append('\n')
    val last = parseChunk()
    if last.nonEmpty then messages += last
    messages.toIndexedSeq

  // ------------------------------------------------------------ the draft's test cases

  private val ex = "http://example.org/"
  private def t(s: String, p: String, o: String, g: String = ""): String =
    s"<$ex$s> <$ex$p> <$ex$o>" + (if g.isEmpty then "" else s" <$ex$g>") + " ."
  private val v12 = "VERSION \"1.2-messages\"\n"

  private final case class Case(id: String, langs: Seq[Lang], input: String, expected: Seq[Int])
  private val line = Seq(Lang.NQUADS, Lang.TRIG)

  private val cases = Seq(
    Case("2.1", line, s"$v12${t("s1", "p", "o1")}\n", Seq(1)),
    Case("2.2", line, s"$v12${t("s1", "p", "o1")}\nMESSAGE\n${t("s2", "p", "o2")}\n", Seq(1, 1)),
    Case(
      "2.3",
      Seq(Lang.TURTLE, Lang.TRIG),
      s"@version \"1.2-messages\" .\n@prefix ex: <$ex> .\n\nex:s1 ex:p ex:o1 .\n@message .\n" +
        "ex:s2 ex:p ex:o2 .\n",
      Seq(1, 1),
    ),
    Case("2.4", line, s"${v12}MESSAGE\n${t("s1", "p", "o1")}\n", Seq(0, 1)),
    Case(
      "2.5",
      line,
      s"$v12${t("s1", "p", "o1")}\nMESSAGE\nMESSAGE\n${t("s2", "p", "o2")}\n",
      Seq(1, 0, 1),
    ),
    Case("2.6", line, s"$v12${t("s1", "p", "o1")}\nMESSAGE\n", Seq(1)),
    Case(
      "2.7",
      Seq(Lang.NQUADS),
      s"$v12${t("s1", "p", "o1", "g1")}\nMESSAGE\n${t("s2", "p", "o2", "g2")}\n",
      Seq(1, 1),
    ),
    Case(
      "2.8",
      Seq(Lang.TRIG),
      s"${v12}PREFIX ex: <$ex>\n\nex:s1 ex:p ex:o1 .\nex:g {\n  ex:s2 ex:p ex:o2 .\n" +
        "  ex:s3 ex:p ex:o3 .\n}\nMESSAGE\nex:s4 ex:p ex:o4 .\n",
      Seq(3, 1),
    ),
    Case(
      "2.9",
      line,
      s"${v12}_:b0 <${ex}p> <${ex}o1> .\nMESSAGE\n_:b0 <${ex}p> <${ex}o2> .\n",
      Seq(1, 1),
    ),
    Case(
      "2.10",
      Seq(Lang.TRIG),
      s"${v12}PREFIX ex: <${ex}one/>\nex:s ex:p ex:o .\nMESSAGE\nPREFIX ex: <${ex}two/>\n" +
        "ex:s ex:p ex:o .\n",
      Seq(1, 1),
    ),
    Case(
      "2.11",
      Seq(Lang.TRIG),
      s"$v12<${ex}g> {\n  ${t("a", "b", "c")}\n}\nMESSAGE\n${t("d", "e", "f")}\n",
      Seq(1, 1),
    ),
  )

  private val errors = Seq(
    "4.1" -> s"${t("s", "p", "o")}\nMESSAGE\n",
    "4.2" -> s"$v12${t("s", "p", "o")}\n@message <${ex}invalid>\n",
    "4.3" -> s"$v12<${ex}g> {\n  ${t("a", "b", "c")}\nMESSAGE\n  ${t("d", "e", "f")}\n}\n",
  )

  /** Whether the draft's test cases pass, with one line of text for each. */
  def selfTest(): Seq[(Boolean, String)] =
    val parsed = cases.flatMap(c => c.langs.map(l => c -> l)).map { (c, lang) =>
      val result = Try(read(c.input, lang))
      var ok = result.toOption.map(_.map(_.size)).contains(c.expected)
      def subject(i: Int) = result.get(i).head match
        case t: Triple => t.getSubject
        case q: Quad => q.getSubject
      if ok && c.id == "2.9" then ok = subject(0).isBlank && subject(0) != subject(1)
      if ok && c.id == "2.10" then
        ok = subject(0).getURI == s"${ex}one/s" && subject(1).getURI == s"${ex}two/s"
      ok -> s"read ${c.id} ${lang.getName}: ${result.map(_.map(_.size).mkString(", "))}"
    }
    val rejected = errors.map { (id, input) =>
      val result = Try(read(input, Lang.TRIG))
      result.isFailure -> s"reject $id: ${if result.isFailure then "parse error" else "accepted"}"
    }
    // Section 3: reading the output of the writer must give the same messages
    val documents = Seq(
      Seq(t("s1", "p", "o1") + "\n", "", t("s2", "p", "o2") + "\n"),
      Seq(t("a", "b", "c", "g") + "\n", t("d", "e", "f", "g") + "\n"),
    )
    val written = documents.zipWithIndex.map { (d, i) =>
      val messages = read(String(write(d.map(_.getBytes(UTF_8)).toArray), UTF_8), Lang.NQUADS)
      val expected = d.map(text => read(s"$v12$text", Lang.NQUADS).flatten)
      (messages == expected) -> s"write 3/${i + 1}: ${messages.map(_.size).mkString(", ")}"
    }
    parsed ++ rejected ++ written

  def main(args: Array[String]): Unit =
    FairSettings.initJena()
    val results = selfTest()
    for (ok, text) <- results do println(s"${if ok then "OK  " else "FAIL"} $text")
    if results.exists(!_._1) then sys.exit(1)
