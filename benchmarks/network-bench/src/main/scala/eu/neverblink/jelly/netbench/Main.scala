package eu.neverblink.jelly.netbench

/** `Main sender|receiver key=value ...`, see [[Config]]. */
object Main:
  def main(args: Array[String]): Unit =
    val config = Config.parse(args.tail)
    val status =
      try
        args.head match
          case "sender" => Sender(config).run()
          case "receiver" => Receiver(config).run()
        0
      catch
        case e: Throwable =>
          e.printStackTrace()
          1
    // Do not wait for the threads of Pekko and Netty
    System.out.flush()
    Runtime.getRuntime.halt(status)
