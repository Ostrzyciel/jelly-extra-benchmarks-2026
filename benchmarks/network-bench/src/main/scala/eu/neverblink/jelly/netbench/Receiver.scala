package eu.neverblink.jelly.netbench

import eu.neverblink.jelly.core.proto.v1.RdfStreamSubscribe
import eu.neverblink.jelly.grpc.RdfStreamService
import eu.neverblink.jelly.jmh.messages.MessageMethods.JellyMethod
import eu.neverblink.jelly.jmh.messages.{MessageData, MessageRoundTripCheck}
import io.grpc.Status
import org.apache.kafka.clients.admin.{Admin, AdminClientConfig, NewTopic}
import org.apache.kafka.clients.consumer.{ConsumerConfig, KafkaConsumer}
import org.apache.kafka.common.TopicPartition
import org.apache.kafka.common.serialization.ByteArrayDeserializer

import java.nio.file.{Files, StandardCopyOption}
import java.time.Duration as JDuration
import java.util.Properties
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.{AtomicLong, AtomicReference}
import java.util.concurrent.locks.LockSupport
import scala.collection.mutable
import scala.jdk.CollectionConverters.*

/** The process that receives and parses the messages, and measures the throughput or latency. */
final class Receiver(config: Config):
  private val quads = MessageData.load(config.dataset, MessageData.Limit(1)).quads
  private val control = Control.listen(config.controlPort)

  // Written by the reading thread only
  private var statementCount = 0L
  private var messageCount = 0L
  private var recordCount = 0L
  private var byteCount = 0L
  // Updated by the reading thread after each record, for the other threads
  private val statements = AtomicLong()
  private val messages = AtomicLong()
  private val records = AtomicLong()
  private val bytes = AtomicLong()

  @volatile private var done = false
  private val failure = AtomicReference[Throwable]()

  // Keeps the statements reachable, so that the JIT compiler cannot skip creating them
  private val recent = new Array[AnyRef](1024)
  // Arrival time of every message, in latency runs
  private val arrivals = if config.task == Task.Latency then new Array[Long](1 << 23) else null
  private val collected = mutable.ArrayBuffer.empty[IndexedSeq[AnyRef]]
  private val current = mutable.ArrayBuffer.empty[AnyRef]

  private val sink: Sink =
    if config.task == Task.Check then
      new Sink:
        override def statement(s: AnyRef): Unit =
          statementCount += 1
          current += s
        override def messageEnd(): Unit =
          messageCount += 1
          collected += current.toIndexedSeq
          current.clear()
    else if config.task == Task.Latency then
      new Sink:
        override def statement(s: AnyRef): Unit =
          recent((statementCount & 1023).toInt) = s
          statementCount += 1
        override def messageEnd(): Unit =
          arrivals(messageCount.toInt) = System.nanoTime()
          messageCount += 1
    else
      new Sink:
        override def statement(s: AnyRef): Unit =
          recent((statementCount & 1023).toInt) = s
          statementCount += 1
        override def messageEnd(): Unit = messageCount += 1

  private def publish(size: Int): Unit =
    recordCount += 1
    byteCount += size
    records.lazySet(recordCount)
    bytes.lazySet(byteCount)
    statements.lazySet(statementCount)
    messages.lazySet(messageCount)

  private def byteReader(gzip: Boolean): Array[Byte] => Unit =
    if config.task == Task.Limit then
      record => {
        recent(0) = record
        publish(record.length)
      }
    else
      val decode = Decoders.bytes(config.method, quads, gzip, sink)
      record => {
        decode(record)
        publish(record.length)
      }

  // ------------------------------------------------------------ measuring

  private final case class Snapshot(
      time: Long,
      statements: Long,
      messages: Long,
      records: Long,
      bytes: Long,
      cpu: Long,
      gc: Long,
  )
  private def snapshot() = Snapshot(
    System.nanoTime(),
    statements.get,
    messages.get,
    records.get,
    bytes.get,
    ProcessStats.cpuNanos,
    ProcessStats.gcMillis,
  )

  private def progress(): Unit = control.send(s"P ${bytes.get} ${messages.get}")

  private def checkFailure(): Unit = if failure.get != null then throw failure.get

  /** Waits until the given time, and reports the progress to the sender. */
  private def waitUntil(time: Long): Unit =
    while System.nanoTime() < time do
      checkFailure()
      progress()
      LockSupport.parkNanos(math.max(1, math.min(2_000_000L, time - System.nanoTime())))

  private def measureThroughput(): Seq[(String, Any)] =
    val limit = System.nanoTime() + 60_000_000_000L
    while records.get == 0 do
      checkFailure()
      if System.nanoTime() > limit then throw IllegalStateException("nothing arrived")
      Thread.sleep(1)
    waitUntil(System.nanoTime() + config.warmupNanos)
    val begin = snapshot()
    control.send("B")
    // One sample per second, to check whether the throughput was stable
    val samples = mutable.ArrayBuffer(begin)
    val step = 1_000_000_000L
    for i <- 1 to (config.measureNanos / step).toInt do
      waitUntil(begin.time + i * step)
      samples += snapshot()
    val end = samples.last
    control.send("E")
    done = true
    val seconds = (end.time - begin.time) / 1e9
    def rate(of: Snapshot => Long): Double = (of(end) - of(begin)) / seconds
    Seq(
      "seconds" -> seconds,
      "statements_per_s" -> rate(_.statements),
      "messages_per_s" -> rate(_.messages),
      "records_per_s" -> rate(_.records),
      "bytes_per_s" -> rate(_.bytes),
      "receiver_cpu_cores" -> rate(_.cpu) / 1e9,
      "receiver_gc_ms" -> (end.gc - begin.gc),
      "records_per_s_samples" -> samples.zip(samples.tail).map((a, b) =>
        ((b.records - a.records) * 1e9 / (b.time - a.time)).round,
      ),
    )

  private def measureLatency(): Seq[(String, Any)] =
    // The sender reports the end of the warm-up
    val schedule = AtomicReference[String]()
    val listener = Thread.ofPlatform().daemon().start(() =>
      try schedule.set(control.expect("T"))
      catch case e: Throwable => failure.compareAndSet(null, e): Unit,
    )
    var reported = 0L
    while schedule.get == null do
      checkFailure()
      val now = messages.get
      if now != reported then
        progress()
        reported = now
      else Thread.onSpinWait()
    listener.join()
    val Array(first, start) = schedule.get.split(' ').map(_.toLong): @unchecked
    val total = config.ticks * config.burst
    val before = snapshot()
    val limit = start + config.ticks * config.intervalNanos + 30_000_000_000L
    while messages.get < first + total do
      checkFailure()
      if System.nanoTime() > limit then
        throw IllegalStateException(s"only ${messages.get - first} of $total messages arrived")
      Thread.sleep(5)
    val after = snapshot()
    control.send("B")
    control.send("E")
    done = true
    val latencies = Array.tabulate(total)(i =>
      arrivals((first + i).toInt) - (start + (i / config.burst) * config.intervalNanos),
    )
    val sorted = latencies.sorted
    // Nearest-rank method
    def percentile(p: Double): Double =
      sorted(math.max(0, math.ceil(p / 100 * total).toInt - 1)) / 1000.0
    Seq(
      "messages" -> total,
      "warmup_messages" -> first,
      "p50_us" -> percentile(50),
      "p95_us" -> percentile(95),
      "p99_us" -> percentile(99),
      "mean_us" -> latencies.map(_.toDouble).sum / total / 1000,
      "min_us" -> sorted.head / 1000.0,
      "max_us" -> sorted.last / 1000.0,
      "percentiles_us" -> (1 to 99).map(p => percentile(p)),
      "receiver_gc_ms" -> (after.gc - before.gc),
    )

  private def check(): Seq[(String, Any)] =
    val data = MessageData.load(config.dataset, config.limit)
    val original = config.method.original(data)
    val expected = original ++ original
    val limit = System.nanoTime() + 60_000_000_000L
    while messages.get < expected.size && System.nanoTime() < limit do
      checkFailure()
      progress()
      Thread.sleep(5)
    control.send("E")
    done = true
    val problems = expected.indices.take(collected.size)
      .flatMap(i => MessageRoundTripCheck.compare(config.method, expected(i), collected(i)))
    if collected.size != expected.size || problems.nonEmpty then
      throw IllegalStateException(
        s"${collected.size} of ${expected.size} messages, ${problems.size} differ: " +
          problems.headOption.getOrElse(""),
      )
    Seq("ok" -> true, "messages" -> expected.size, "records" -> records.get)

  // ------------------------------------------------------------ transports

  private def runKafka(): Seq[(String, Any)] =
    val properties = Properties()
    def set(key: String, value: Any): Unit = properties.put(key, value.toString)
    set(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, config.broker)
    set(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false)
    set(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
    set(ConsumerConfig.MAX_PARTITION_FETCH_BYTES_CONFIG, 8 << 20)
    set(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 5000)
    set(ConsumerConfig.RECEIVE_BUFFER_CONFIG, -1)
    set(ConsumerConfig.SEND_BUFFER_CONFIG, -1)
    val admin = Admin.create(
      java.util.Map.of[String, Object](AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, config.broker),
    )
    try
      val topic = NewTopic(config.topic, 1, 1.toShort).configs(
        java.util.Map.of(
          // The broker keeps its data in memory, so old data has to be deleted quickly
          "segment.bytes",
          (128 << 20).toString,
          "retention.bytes",
          (1 << 30).toString,
          "file.delete.delay.ms",
          "1000",
          "max.message.bytes",
          (32 << 20).toString,
        ),
      )
      admin.createTopics(java.util.List.of(topic)).all().get(30, TimeUnit.SECONDS)
      val consumer = KafkaConsumer(properties, ByteArrayDeserializer(), ByteArrayDeserializer())
      val partition = TopicPartition(config.topic, 0)
      consumer.assign(java.util.List.of(partition))
      consumer.seek(partition, 0)
      val read = byteReader(config.gzip)
      val reader = Thread.ofPlatform().name("reader").start(() =>
        try
          while !done do
            val batch = consumer.poll(JDuration.ofMillis(100)).iterator
            while !done && batch.hasNext do read(batch.next().value)
        catch case e: Throwable => failure.compareAndSet(null, e): Unit
        finally consumer.close(),
      )
      try
        control.expect("READY")
        control.send("GO")
        measure()
      finally
        done = true
        reader.join(20_000)
        admin.deleteTopics(java.util.List.of(config.topic)).all().get(30, TimeUnit.SECONDS)
    finally admin.close()

  private def runGrpc(): Seq[(String, Any)] =
    control.expect("READY")
    def closed(status: Status): Unit =
      if !done then
        failure.compareAndSet(
          null,
          IllegalStateException(s"the stream ended too early: $status", status.getCause),
        ): Unit
    if config.jellyService then
      val read = Decoders.frames(config.method.asInstanceOf[JellyMethod], sink)
      val service = RdfStreamService.MethodDescriptors.subscribeRdfDescriptor
      val counting = CountingMarshaller(service.getResponseMarshaller)
      GrpcStreamClient.subscribe(
        config.sender,
        config.grpcPort,
        service.toBuilder(service.getRequestMarshaller, counting).build(),
        RdfStreamSubscribe.newInstance(),
        frame => {
          read(frame)
          publish(counting.lastSize)
        },
        closed,
      )
    else
      // The messages are already decompressed by gRPC
      GrpcStreamClient.subscribe(
        config.sender,
        config.grpcPort,
        ByteStreamService.descriptor,
        Array.emptyByteArray,
        byteReader(gzip = false),
        closed,
      )
    control.send("GO")
    measure()

  private def measure(): Seq[(String, Any)] = config.task match
    case Task.Throughput | Task.Limit => measureThroughput()
    case Task.Latency => measureLatency()
    case Task.Check => check()

  def run(): Unit =
    val results = config.transport match
      case Transport.Kafka => runKafka()
      case Transport.Grpc => runGrpc()
    val sender = control.expect("S")
    val json = Json.obj(
      "transport" -> config.transport.toString.toLowerCase,
      "task" -> config.task.toString.toLowerCase,
      "dataset" -> config.dataset,
      "method" -> config.methodName,
      "gzip" -> config.gzip,
      "burst" -> config.burst,
      "result" -> Json.Raw(Json.obj(results*)),
      "sender" -> Json.Raw(sender),
    )
    val tmp = config.out.resolveSibling(s"${config.out.getFileName}.tmp")
    Files.writeString(tmp, json + "\n")
    Files.move(tmp, config.out, StandardCopyOption.ATOMIC_MOVE): Unit
