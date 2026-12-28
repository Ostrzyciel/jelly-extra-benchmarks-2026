package eu.neverblink.jelly.jmh.messages

import com.github.luben.zstd.Zstd
import eu.neverblink.jelly.jmh.messages.MessageMethods.JellyMethod
import org.apache.jena.riot.Lang

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path}
import java.util.zip.GZIPOutputStream

/** Sizes of streams of messages in every format, as CSV: raw, gzip level 6, and zstd level 3, with
  * the pieces compressed one by one and as one stream.
  *
  * A piece is one message, except in `jelly12-packed`, where messages share frames and a piece is
  * one frame. The stream of Jelly includes the length of each frame. The documents in other formats
  * are concatenated without any separator.
  *
  * Text formats also get a row `<method>-log`: the same messages as one RDF message log, see
  * [[MessageLog]]. The messages in a log cannot be compressed separately, as they depend on the
  * prefixes at the start.
  *
  * {{{
  * MessageSizeReport OUT.csv [dataset ...]
  * }}}
  */
object MessageSizeReport:

  private def gzip(bytes: Array[Byte]): Long =
    val out = ByteArrayOutputStream()
    val gzip = GZIPOutputStream(out)
    gzip.write(bytes)
    gzip.close()
    out.size()

  private def zstd(bytes: Array[Byte]): Long = Zstd.compress(bytes, 3).length

  private def concat(pieces: Array[Array[Byte]]): Array[Byte] =
    val out = ByteArrayOutputStream()
    pieces.foreach(out.write(_))
    out.toByteArray

  def main(args: Array[String]): Unit =
    val tests = MessageLog.selfTest()
    if tests.exists(!_._1) then throw IllegalStateException(tests.filterNot(_._1).mkString("; "))
    val lines = Seq.newBuilder[String]
    lines += "dataset,method,messages,statements,pieces,stream_raw,stream_gzip,stream_zstd," +
      "pieces_raw,pieces_gzip,pieces_zstd"
    for name <- args.tail do
      val data = MessageData.load(name, MessageData.Limit(100_000))
      for method <- MessageMethods.all if !data.quads || method.supportsQuads do
        val original = method.original(data)
        val prefix = s"$name,${method.name}"
        val counts = s"${original.size},${original.map(_.size).sum}"
        def row(label: String, stream: Array[Byte], pieces: Option[Array[Array[Byte]]]): Unit =
          val each = pieces.map(p =>
            s"${p.map(_.length.toLong).sum},${p.map(gzip).sum},${p.map(zstd).sum}",
          ).getOrElse(",,")
          lines += s"$label,$counts,${pieces.fold("")(_.length.toString)},${stream.length}," +
            s"${gzip(stream)},${zstd(stream)},$each"
        method match
          case jelly: JellyMethod =>
            row(prefix, jelly.encode(data).head, Some(jelly.encodeFrames(data)))
          case _ =>
            val documents = method.encode(data)
            row(prefix, concat(documents), Some(documents))
            if method.name.endsWith("-nt") || method.name.endsWith("-ttl") then
              val log = MessageLog.write(documents)
              // Reading the log must give the same statements in the same messages
              val lang = if method.name.endsWith("-nt") then Lang.NQUADS else Lang.TRIG
              val jena = MessageMethods("jena-nt")
              val (wrote, read) = (jena.original(data), MessageLog.read(String(log, UTF_8), lang))
              val problems = wrote.zip(read).flatMap(MessageRoundTripCheck.compare(jena, _, _))
              if wrote.size != read.size || problems.nonEmpty then
                throw IllegalStateException(
                  s"$prefix-log: ${read.size} of ${wrote.size} messages, ${problems.headOption}",
                )
              row(s"$prefix-log", log, None)
        Console.err.println(s"$prefix done")
    val out = Path.of(args.head)
    val tmp = out.resolveSibling(s"${out.getFileName}.tmp")
    Files.writeString(tmp, lines.result().mkString("", "\n", "\n"))
    val _ = Files.move(tmp, out, java.nio.file.StandardCopyOption.ATOMIC_MOVE)
