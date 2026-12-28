package eu.neverblink.jelly.netbench

import eu.neverblink.jelly.convert.jena.JenaConverterFactory
import eu.neverblink.jelly.core.proto.v1.{RdfStreamFrame, RdfStreamReceived, RdfStreamSubscribe}
import eu.neverblink.jelly.grpc.{RdfStreamServer, RdfStreamService}
import eu.neverblink.jelly.jmh.messages.MessageData
import eu.neverblink.jelly.jmh.messages.MessageMethods.JellyMethod
import org.apache.kafka.clients.producer.{KafkaProducer, ProducerConfig, ProducerRecord}
import org.apache.kafka.common.serialization.ByteArraySerializer
import org.apache.pekko.NotUsed
import org.apache.pekko.actor.typed.ActorSystem
import org.apache.pekko.actor.typed.scaladsl.Behaviors
import org.apache.pekko.http.scaladsl.Http
import org.apache.pekko.http.scaladsl.model.{HttpRequest, HttpResponse}
import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.stream.{BoundedSourceQueue, Materializer, QueueOfferResult, SystemMaterializer}

import java.time.Duration as JDuration
import java.util.Properties
import java.util.concurrent.atomic.{AtomicLong, AtomicReference}
import java.util.concurrent.locks.LockSupport
import scala.collection.mutable
import scala.concurrent.duration.*
import scala.concurrent.{Await, Future, Promise}

/** The process that writes messages and sends them. See network-bench/README.md for the protocol
  * between the two processes.
  */
final class Sender(config: Config):
  private val messages = Messages(MessageData.load(config.dataset, config.limit))
  private val control = Control.connect(config.receiver, config.controlPort)

  // The progress reported by the receiver
  private val receivedBytes = AtomicLong()
  private val receivedMessages = AtomicLong()
  @volatile private var stopped = false
  private val failure = AtomicReference[Throwable]()

  // The progress of the sender
  private val sentBytes = AtomicLong()
  private val sentRecords = AtomicLong()
  private var waitedNanos = 0L

  private final case class Snapshot(cpu: Long, gc: Long, tx: Long, bytes: Long, time: Long)
  private def snapshot() = Snapshot(
    ProcessStats.cpuNanos,
    ProcessStats.gcMillis,
    ProcessStats.txBytes,
    sentBytes.get,
    System.nanoTime(),
  )
  @volatile private var begin: Snapshot = snapshot()
  @volatile private var end: Snapshot = begin

  /** Reads the messages from the receiver until the end of the measurement. */
  private def listen(): Thread =
    Thread.ofPlatform().daemon().start(() =>
      try
        while !stopped do
          control.receive() match
            case ("P", progress) =>
              val space = progress.indexOf(' ')
              receivedBytes.set(progress.take(space).toLong)
              receivedMessages.set(progress.drop(space + 1).toLong)
            case ("B", _) => begin = snapshot()
            case ("E", _) =>
              end = snapshot()
              stopped = true
            case (other, _) => throw IllegalStateException(s"unexpected $other")
      catch
        case e: Throwable =>
          failure.compareAndSet(null, e)
          stopped = true,
    )

  private lazy val readyMade: Array[Array[Byte]] =
    val records = mutable.ArrayBuffer.empty[Array[Byte]]
    val encoder = ByteEncoder(config.method, messages, config.gzip)
    for k <- 0 until messages.size do encoder.encode(k, records += _)
    records.toArray

  private def byteEncoder(gzip: Boolean): ByteEncoder =
    if config.task == Task.Limit then ByteEncoder.readyMade(readyMade)
    else ByteEncoder(config.method, messages, gzip)

  private val lastMessage: Long =
    if config.task == Task.Check then 2L * messages.size else Long.MaxValue

  // ------------------------------------------------------------ latency schedule

  private var worstStart = 0L

  /** Sends bursts, first as fast as the receiver reads them (warm-up), and then at fixed times. The
    * latency of a message is counted from the planned time of its burst.
    */
  private def runSchedule(send: Long => Unit): Unit =
    var next = 0L
    val warmupEnd = System.nanoTime() + config.warmupNanos
    while System.nanoTime() < warmupEnd && !stopped do
      for _ <- 0 until config.burst do
        send(next)
        next += 1
      while receivedMessages.get < next && !stopped do Thread.onSpinWait()
    // The warm-up must not influence the first bursts
    System.gc()
    Thread.sleep(500)
    val start = System.nanoTime() + 500_000_000L
    control.send(s"T $next $start")
    var tick = 0
    while tick < config.ticks && !stopped do
      val planned = start + tick * config.intervalNanos
      // No sleeping, as waking up can take up to 1 ms, which would be counted as latency
      while System.nanoTime() < planned do Thread.onSpinWait()
      worstStart = math.max(worstStart, System.nanoTime() - planned)
      var i = 0
      while i < config.burst do
        send(next)
        next += 1
        i += 1
      tick += 1

  // ------------------------------------------------------------ Kafka

  private def runKafka(): Unit =
    val properties = Properties()
    def set(key: String, value: Any): Unit = properties.put(key, value.toString)
    set(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, config.broker)
    set(ProducerConfig.ACKS_CONFIG, "all")
    set(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true)
    set(ProducerConfig.BATCH_SIZE_CONFIG, 1 << 20)
    set(ProducerConfig.LINGER_MS_CONFIG, if config.task == Task.Latency then 0 else 5)
    set(ProducerConfig.COMPRESSION_TYPE_CONFIG, "none")
    set(ProducerConfig.MAX_REQUEST_SIZE_CONFIG, 32 << 20)
    set(ProducerConfig.BUFFER_MEMORY_CONFIG, 64L << 20)
    // -1: the operating system sets the size. The default of 128 KB would limit a connection with a
    // round trip of 20 ms to about 50 Mbit/s.
    set(ProducerConfig.SEND_BUFFER_CONFIG, -1)
    set(ProducerConfig.RECEIVE_BUFFER_CONFIG, -1)
    val producer = KafkaProducer(properties, ByteArraySerializer(), ByteArraySerializer())
    val encoder = byteEncoder(config.gzip)
    val emit: Array[Byte] => Unit = bytes => {
      producer.send(
        ProducerRecord[Array[Byte], Array[Byte]](config.topic, 0, null, bytes),
        (_, error) =>
          if error != null && !stopped then
            failure.compareAndSet(null, error)
            stopped = true,
      )
      sentBytes.lazySet(sentBytes.get + bytes.length)
      sentRecords.lazySet(sentRecords.get + 1)
    }
    control.send("READY")
    control.expect("GO")
    val listener = listen()
    try
      if config.task == Task.Latency then
        runSchedule(k => encoder.encode(k, emit))
        producer.flush()
      else
        var k = 0L
        while !stopped && k < lastMessage do
          encoder.encode(k, emit)
          k += 1
          if sentBytes.get - receivedBytes.get > Config.maxBehind then
            val from = System.nanoTime()
            while !stopped && sentBytes.get - receivedBytes.get > Config.maxBehind do
              LockSupport.parkNanos(50_000)
            waitedNanos += System.nanoTime() - from
        if !stopped then producer.flush()
      listener.join(120_000)
    finally producer.close(JDuration.ZERO)

  // ------------------------------------------------------------ gRPC

  private def runGrpc(): Unit =
    given system: ActorSystem[Nothing] = ActorSystem(Behaviors.empty, "sender")
    given Materializer = SystemMaterializer(system).materializer
    val queue = Promise[BoundedSourceQueue[Long]]()
    // The numbers of the messages to send, requested by the stream or given by the schedule
    def numbers(): Source[Long, NotUsed] =
      if config.task == Task.Latency then
        Source.queue[Long](1 << 16).mapMaterializedValue { q =>
          queue.success(q)
          NotUsed
        }
      else
        // In the check, the stream must stay open until the receiver has read everything
        Source.fromIterator(() =>
          Iterator.iterate(0L)(_ + 1).takeWhile(k => !stopped && k < lastMessage),
        ).concat(if config.task == Task.Check then Source.maybe[Long] else Source.empty)

    if config.jellyService then
      val service = new RdfStreamService:
        override def subscribeRdf(in: RdfStreamSubscribe): Source[RdfStreamFrame, NotUsed] =
          val encoder = FrameEncoder(config.method.asInstanceOf[JellyMethod], messages)
          numbers().mapConcat { k =>
            val frames = encoder.encode(k)
            frames.foreach { frame =>
              sentBytes.lazySet(sentBytes.get + frame.getSerializedSize)
              sentRecords.lazySet(sentRecords.get + 1)
            }
            frames
          }
        override def publishRdf(in: Source[RdfStreamFrame, NotUsed]): Future[RdfStreamReceived] =
          Future.failed(UnsupportedOperationException())
      val options = RdfStreamServer.Options("0.0.0.0", config.grpcPort, enableGzip = config.gzip)
      Await.result(RdfStreamServer(options, service).run(), 20.seconds)
    else
      val handler = ByteStreamService.handler(() => {
        // The compression is done by gRPC, for each message
        val encoder = byteEncoder(gzip = false)
        val records = mutable.ArrayBuffer.empty[Array[Byte]]
        numbers().mapConcat { k =>
          records.clear()
          encoder.encode(k, records += _)
          records.foreach { bytes =>
            sentBytes.lazySet(sentBytes.get + bytes.length)
            sentRecords.lazySet(sentRecords.get + 1)
          }
          records.toList
        }
      })
      // As in RdfStreamServer, the server does not compress without this header
      val withGzipOption: HttpRequest => Future[HttpResponse] =
        if config.gzip then handler
        else r => handler(r.withHeaders(r.headers.filterNot(_.lowercaseName == "grpc-accept-encoding")))
      Await.result(
        Http().newServerAt("0.0.0.0", config.grpcPort).bind(withGzipOption),
        20.seconds,
      )
    if config.task == Task.Limit then
      val _ = readyMade.length
    control.send("READY")
    control.expect("GO")
    val listener = listen()
    if config.task == Task.Latency then
      val q = Await.result(queue.future, 30.seconds)
      runSchedule(k =>
        if q.offer(k) != QueueOfferResult.Enqueued then
          throw IllegalStateException("the queue is full"),
      )
    listener.join()

  def run(): Unit =
    val passStatements = messages.statements
    config.transport match
      case Transport.Kafka => runKafka()
      case Transport.Grpc => runGrpc()
    if failure.get != null then throw failure.get
    val seconds = (end.time - begin.time) / 1e9
    control.send("S " + Json.obj(
      "pass_messages" -> messages.size,
      "pass_statements" -> passStatements,
      "pass_records" -> (if config.task == Task.Limit then readyMade.length else -1),
      "cpu_cores" -> (end.cpu - begin.cpu) / 1e9 / seconds,
      "gc_ms" -> (end.gc - begin.gc),
      "interface_tx_bytes" -> (end.tx - begin.tx),
      "sent_bytes" -> (end.bytes - begin.bytes),
      "seconds" -> seconds,
      "waited_for_receiver_s" -> waitedNanos / 1e9,
      "worst_burst_start_us" -> worstStart / 1000.0,
    ))
