package eu.neverblink.jelly.jmh.messages

import eu.neverblink.jelly.convert.jena.JenaConverterFactory
import eu.neverblink.jelly.convert.rdf4j.Rdf4jConverterFactory
import eu.neverblink.jelly.core.{JellyConverterFactory, JellyOptions}
import eu.neverblink.jelly.core.RdfHandler.AnyStatementHandler
import eu.neverblink.jelly.core.proto.v1.RdfStreamFrame
import eu.neverblink.jelly.jmh.sparql.RiverBenchData
import org.apache.jena.graph.{Node, Triple}
import org.apache.jena.sparql.core.Quad
import org.eclipse.rdf4j.model.{IRI, Resource, Statement, Value}
import org.eclipse.rdf4j.model.impl.SimpleValueFactory

import java.io.{BufferedInputStream, FileInputStream}
import java.nio.file.Path
import java.util.Properties
import java.util.zip.GZIPInputStream
import scala.collection.mutable
import scala.reflect.ClassTag

/** Original messages of the RiverBench datasets, for the message stream benchmarks.
  *
  * The local files are the Jelly distributions of RiverBench, in which each frame is one original
  * message. The messages are never split or merged.
  *
  * As in the benchmarks with flat streams ([[eu.neverblink.jelly.jmh.rdf.RdfBenchData]]), the
  * statements are decoded from Jelly, so a repeated term is often one shared object.
  */
object MessageData:

  /** @param name
    *   the dataset
    * @param quads
    *   whether the messages are RDF datasets (quads) or RDF graphs (triples)
    * @param prefixes
    *   (prefix, namespace) pairs, given to every writer that can use them, except Jelly
    */
  final class Data(
      val name: String,
      val quads: Boolean,
      val prefixes: Seq[(String, String)],
      jena: => Array[Array[Quad]] | Array[Array[Triple]],
      rdf4jMessages: => Array[Array[Statement]],
  ):
    private lazy val jenaMessages = jena
    def jenaTriples: Array[Array[Triple]] =
      require(!quads, s"'$name' is made of quads")
      jenaMessages.asInstanceOf[Array[Array[Triple]]]
    def jenaQuads: Array[Array[Quad]] =
      require(quads, s"'$name' is made of triples")
      jenaMessages.asInstanceOf[Array[Array[Quad]]]
    lazy val rdf4j: Array[Array[Statement]] = rdf4jMessages

  /** @param minStatements
    *   stop when there are at least this many statements
    * @param maxMessages
    *   stop after this many messages, even with fewer statements
    */
  final case class Limit(minStatements: Int, maxMessages: Int = Int.MaxValue)

  def load(dataset: String, limit: Limit): Data =
    val quads = isQuads(dataset)
    Data(
      dataset,
      quads,
      RiverBenchData.prefixes(dataset),
      if quads then loadJenaQuads(dataset, limit) else loadJenaTriples(dataset, limit),
      loadRdf4j(dataset, limit),
    )

  private val cacheDir: Path =
    val props = Properties()
    val in = getClass.getResourceAsStream("/riverbench.properties")
    try props.load(in)
    finally in.close()
    Path.of(sys.props.getOrElse("jelly.bench.data", props.getProperty("dir")))

  private val supportedOptions = JellyOptions.DEFAULT_SUPPORTED_OPTIONS
    .clone()
    .setMaxNameTableSize(1 << 16)
    .setMaxPrefixTableSize(1 << 16)

  private def isQuads(dataset: String): Boolean =
    var quads = false
    val _ = loadMessages[Node, AnyRef](
      dataset,
      Limit(1),
      JenaConverterFactory.getInstance(),
      (_, _, _) => "",
      (_, _, _, _) => { quads = true; "" },
    )
    quads

  private def loadJenaTriples(dataset: String, limit: Limit): Array[Array[Triple]] =
    loadMessages[Node, Triple](
      dataset,
      limit,
      JenaConverterFactory.getInstance(),
      (s, p, o) => Triple.create(s, p, o),
      (_, _, _, _) => throw IllegalStateException(s"'$dataset' has quads"),
    )

  private def loadJenaQuads(dataset: String, limit: Limit): Array[Array[Quad]] =
    loadMessages[Node, Quad](
      dataset,
      limit,
      JenaConverterFactory.getInstance(),
      (_, _, _) => throw IllegalStateException(s"'$dataset' has triples"),
      (s, p, o, g) =>
        Quad.create(
          if g == null || Quad.isDefaultGraph(g) then Quad.defaultGraphNodeGenerated else g,
          s,
          p,
          o,
        ),
    )

  private def loadRdf4j(dataset: String, limit: Limit): Array[Array[Statement]] =
    val vf = SimpleValueFactory.getInstance()
    loadMessages[Value, Statement](
      dataset,
      limit,
      Rdf4jConverterFactory.getInstance(),
      (s, p, o) => vf.createStatement(s.asInstanceOf[Resource], p.asInstanceOf[IRI], o),
      (s, p, o, g) =>
        if g == null then vf.createStatement(s.asInstanceOf[Resource], p.asInstanceOf[IRI], o)
        else
          vf.createStatement(
            s.asInstanceOf[Resource],
            p.asInstanceOf[IRI],
            o,
            g.asInstanceOf[Resource],
          ),
    )

  private def loadMessages[TNode, TStatement: ClassTag](
      dataset: String,
      limit: Limit,
      factory: JellyConverterFactory[TNode, ?, ?, ?],
      triple: (TNode, TNode, TNode) => TStatement,
      quad: (TNode, TNode, TNode, TNode) => TStatement,
  ): Array[Array[TStatement]] =
    val messages = mutable.ArrayBuffer.empty[Array[TStatement]]
    val current = mutable.ArrayBuffer.empty[TStatement]
    var statements = 0L
    val decoder = factory.anyStatementDecoder(
      new AnyStatementHandler[TNode]:
        override def handleTriple(s: TNode, p: TNode, o: TNode): Unit = current += triple(s, p, o)
        override def handleQuad(s: TNode, p: TNode, o: TNode, g: TNode): Unit =
          current += quad(s, p, o, g)
      ,
      supportedOptions,
    )
    val file = cacheDir.resolve(s"$dataset.jelly.gz").toFile
    val in = BufferedInputStream(GZIPInputStream(FileInputStream(file), 1 << 16), 1 << 16)
    try
      var frame = RdfStreamFrame.parseDelimitedFrom(in)
      while frame != null do
        decoder.ingestFrame(frame)
        messages += current.toArray
        statements += current.size
        current.clear()
        frame =
          if statements >= limit.minStatements || messages.size >= limit.maxMessages then null
          else RdfStreamFrame.parseDelimitedFrom(in)
    finally in.close()
    messages.toArray
