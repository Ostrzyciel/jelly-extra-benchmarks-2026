package eu.neverblink.jelly.netbench

import java.io.{BufferedReader, InputStreamReader}
import java.net.{InetSocketAddress, ServerSocket, Socket}
import java.nio.charset.StandardCharsets.UTF_8

/** A text line connection between the receiver (which listens) and the sender. */
final class Control(socket: Socket):
  socket.setTcpNoDelay(true)
  private val in = BufferedReader(InputStreamReader(socket.getInputStream, UTF_8))
  private val out = socket.getOutputStream

  def send(line: String): Unit = synchronized {
    out.write((line + "\n").getBytes(UTF_8))
    out.flush()
  }

  /** The next line, split on the first space. */
  def receive(): (String, String) =
    val line = in.readLine()
    if line == null then throw IllegalStateException("the other side closed the control connection")
    val space = line.indexOf(' ')
    if space < 0 then (line, "") else (line.take(space), line.drop(space + 1))

  def expect(command: String): String = receive() match
    case (`command`, rest) => rest
    case (other, rest) => throw IllegalStateException(s"expected $command, got $other $rest")

object Control:
  def listen(port: Int): Control =
    val server = ServerSocket(port)
    server.setSoTimeout(60_000)
    try Control(server.accept())
    finally server.close()

  def connect(host: String, port: Int): Control =
    val deadline = System.nanoTime() + 60_000_000_000L
    def attempt(): Socket =
      val socket = Socket()
      try
        socket.connect(InetSocketAddress(host, port), 2000)
        socket
      catch
        case _: java.io.IOException if System.nanoTime() < deadline =>
          socket.close()
          Thread.sleep(50)
          attempt()
    Control(attempt())
