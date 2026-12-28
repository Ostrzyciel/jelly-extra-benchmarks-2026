package eu.neverblink.jelly.netbench

import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder
import io.grpc.{CallOptions, ClientCall, Metadata, MethodDescriptor, Status}

import java.io.{FilterInputStream, InputStream}

/** Receives a server stream with plain grpc-java.
  *
  * The client of Pekko gRPC 1.2.0 requests one message at a time. With small messages, this limited
  * every format to about 90,000 messages per second. This client requests [[ahead]] messages at the
  * start, and more each time it has read half of that number.
  */
object GrpcStreamClient:
  val ahead: Int = 256
  private val refill = ahead / 2

  /** @param read
    *   called with one message at a time, in order
    * @param closed
    *   called when the stream ends or fails, also if `read` throws
    */
  def subscribe[I, O](
      host: String,
      port: Int,
      method: MethodDescriptor[I, O],
      request: I,
      read: O => Unit,
      closed: Status => Unit,
  ): Unit =
    val channel = NettyChannelBuilder.forAddress(host, port)
      .usePlaintext()
      .maxInboundMessageSize(64 << 20)
      .build()
    val call = channel.newCall(method, CallOptions.DEFAULT)
    call.start(
      new ClientCall.Listener[O]:
        private var sinceRefill = 0
        override def onMessage(message: O): Unit =
          read(message)
          sinceRefill += 1
          if sinceRefill == refill then
            sinceRefill = 0
            call.request(refill)
        override def onClose(status: Status, trailers: Metadata): Unit = closed(status)
      ,
      Metadata(),
    )
    call.request(ahead)
    call.sendMessage(request)
    call.halfClose()

/** Parses messages with another marshaller and counts the bytes that it reads. Computing the size
  * of a parsed Jelly frame would be additional work, which the other formats do not have. grpc-java
  * parses each message just before calling `onMessage`, on the same thread.
  */
final class CountingMarshaller[T](parser: MethodDescriptor.Marshaller[T])
    extends MethodDescriptor.Marshaller[T]:
  private var count = 0
  def lastSize: Int = count
  override def stream(value: T): InputStream = parser.stream(value)
  override def parse(stream: InputStream): T =
    count = 0
    parser.parse(
      new FilterInputStream(stream):
        override def read(): Int =
          val b = in.read()
          if b >= 0 then count += 1
          b
        override def read(bytes: Array[Byte], offset: Int, length: Int): Int =
          val n = in.read(bytes, offset, length)
          if n > 0 then count += n
          n
      ,
    )
