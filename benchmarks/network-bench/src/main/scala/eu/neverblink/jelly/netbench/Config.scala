package eu.neverblink.jelly.netbench

import eu.neverblink.jelly.jmh.messages.{MessageData, MessageMethods}

import java.lang.management.ManagementFactory
import java.nio.file.{Files, Path}

enum Transport:
  case Kafka, Grpc

enum Task:
  /** As many messages as possible, for a fixed time. */
  case Throughput

  /** Bursts of messages at fixed times. */
  case Latency

  /** Like Throughput, but with bytes prepared in advance that are not parsed. */
  case Limit

  /** Sends the data twice, and compares all received messages with the original ones. */
  case Check

/** One measurement. Both processes get the same arguments, as `key=value`. */
final class Config(args: Map[String, String]):
  private def get(key: String): String =
    args.getOrElse(key, throw IllegalArgumentException(s"missing argument $key"))
  private def int(key: String, default: Int): Int = args.get(key).fold(default)(_.toInt)

  val transport: Transport = Transport.values.find(_.toString.equalsIgnoreCase(get("transport"))).get
  val task: Task = Task.values.find(_.toString.equalsIgnoreCase(get("task"))).get
  val dataset: String = get("dataset")
  val methodName: String = get("method")
  lazy val method: MessageMethods.Method = MessageMethods(methodName)
  val gzip: Boolean = args.get("gzip").contains("true")
  val burst: Int = int("burst", 1)
  val ticks: Int = int("ticks", 1000)
  val intervalNanos: Long = int("intervalMs", 30) * 1_000_000L
  val warmupNanos: Long = int("warmup", 10) * 1_000_000_000L
  val measureNanos: Long = int("measure", 20) * 1_000_000_000L
  val receiver: String = args.getOrElse("receiver", "localhost")
  val sender: String = args.getOrElse("sender", "localhost")
  val broker: String = args.getOrElse("broker", "localhost:9092")
  val topic: String = args.getOrElse("topic", "bench")

  val out: Path = Path.of(args.getOrElse("out", "result.json"))
  val controlPort: Int = 9999
  val grpcPort: Int = 8080

  /** Jelly uses its own gRPC service, except when only the transport is measured. */
  def jellyService: Boolean =
    transport == Transport.Grpc && methodName.contains("jelly") && task != Task.Limit

  def limit: MessageData.Limit =
    if task == Task.Check then MessageData.Limit(50_000, 5000)
    else MessageData.Limit(1_000_000, 100_000)

object Config:
  /** The sender waits when the receiver is more than this many bytes behind. */
  val maxBehind: Long = 64L << 20

  def parse(args: Array[String]): Config = Config(args.map { a =>
    val i = a.indexOf('=')
    require(i > 0, s"not key=value: $a")
    a.take(i) -> a.drop(i + 1)
  }.toMap)

object ProcessStats:
  private val os = ManagementFactory.getPlatformMXBean(classOf[com.sun.management.OperatingSystemMXBean])
  private val gc = ManagementFactory.getGarbageCollectorMXBeans
  def cpuNanos: Long = os.getProcessCpuTime
  def gcMillis: Long =
    var sum = 0L
    gc.forEach(b => sum += b.getCollectionTime)
    sum

  /** Bytes sent by the container's network interface, -1 if there is none. */
  def txBytes: Long =
    val file = Path.of("/sys/class/net/eth0/statistics/tx_bytes")
    if Files.isReadable(file) then Files.readString(file).trim.toLong else -1

object Json:
  def obj(fields: (String, Any)*): String =
    fields.map((k, v) => s"\"$k\": ${value(v)}").mkString("{", ", ", "}")
  final case class Raw(json: String)
  private def value(v: Any): String = v match
    case Raw(json) => json
    case s: String => "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    case d: Double => if d.isNaN || d.isInfinite then "null" else d.toString
    case s: Iterable[?] => s.map(value).mkString("[", ", ", "]")
    case other => other.toString
