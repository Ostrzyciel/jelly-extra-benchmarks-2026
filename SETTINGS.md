# Settings of the benchmarks

## In memory (blocks A, C, and D)

- **Measurement.** JMH, one thread, 5 warm-up and 5 measured iterations of 1 s, in one new JVM for each result. The JVM flags are in [`CommonParams.scala`](benchmarks/jmh/src/main/scala/eu/neverblink/jelly/jmh/CommonParams.scala). The JVM was limited to 5 fast cores.
- **Repetitions.** Three, called *sweeps*, except for the sizes, which were measured once. The order of the methods was random, and the order of the datasets changed between the sweeps.
- **Data.** Whole messages from the start of each dataset, until there are at least 100,000 statements. The messages are never split or merged. The statements are decoded from Jelly files before the measurement.
- **Version of the data.** The published runs used a development version of RiverBench 3.0.0 from 28 September 2026. The released datasets, which the scripts download, contain the same messages, except for a few IRIs in 19 of the 100,000 messages of `dbpedia-live`.
- **Readers and writers.** The settings in [`FairSettings.scala`](benchmarks/jmh/src/main/scala/eu/neverblink/jelly/jmh/FairSettings.scala) turn off optional work, such as checking IRIs and datatypes. Writers write to a stream that discards the data, and readers read from byte arrays.
- **Other formats.** Each message is a complete document with the prefixes of the dataset, written with a new writer. Objects that the libraries allow to be reused are reused: the parser builder of Jena, and the parser and settings of RDF4J.
- **Jelly.** Each frame is preceded by its length, as in a Jelly file.
  - `jelly12-packed`: the stream type is MESSAGES, with up to 1,024 statements in a frame. A message can continue in the next frame.
  - `jelly12-single`: the stream type is MESSAGES, and the frame is ended after each message. The encoder also ends a frame when its lookup tables are full, so with the small preset, a long message can need several frames.
  - `jelly11`: protocol version 1, with one frame per message.

## Sizes (block D)

- Gzip level 6 and zstd level 3.
- Messages were compressed one by one, and as one stream. In `jelly12-packed`, a message cannot be compressed separately, so each frame was compressed instead.
- The message logs follow the RDF Messages draft of 15 December 2026: a `VERSION` line, the prefixes once, and a `MESSAGE` line after each message.

## Network (blocks E, F, G, and H)

- **Methods.** Only Jena and the big preset of Jelly. Turtle was not tested over gRPC. One message is one Kafka record or one gRPC message, and in Jelly, also one frame.
- **Data.** The first 100,000 messages or 1 million statements, whichever is reached first, sent repeatedly. Each repetition is a new Jelly stream with empty lookup tables.
- **Processes.** The sender and the receiver have 5 fast cores each, and the Kafka broker has the slower cores. Each is in its own Docker container, in one Docker network. The JVM flags are the same as in memory, but with 8 GB of heap.
- **Slow network.** The outgoing traffic of the sender is limited with NetEm: `delay 20ms rate 100mbit limit 400`. The measured speed and delay are in [`results/network-check.txt`](results/network-check.txt).
- **Throughput.** 10 s of warm-up, then 20 s of measurement. The receiver counts the messages that it has parsed.
- **Latency.** After 10 s of warm-up, the sender sends one message or a burst of 16 messages every 30 ms, 1,000 times. The latency is the time from the planned moment of sending to the moment when the receiver has parsed the entire message. Both processes use the same clock. This was measured only with the fast network and without gzip.
- **Transport only (block H).** The same as throughput, but with bytes prepared in advance that the receiver does not parse. This was measured once, with the fast network and without gzip.
- **Kafka.** One broker, one partition, `acks=all`, idempotent producer, batches of up to 1 MB, and `linger.ms` of 5 (0 for latency).
  - Gzip is applied to each message before sending. The compression of Kafka itself is not used.
  - The producer waits if the receiver is more than 64 MB behind.
  - The operating system sets the size of the socket buffers. The default sizes in Kafka limit a connection with a delay of 20 ms to 40–50 Mbit/s.
- **gRPC.** The sender is the server (Pekko gRPC), and the receiver is the client (grpc-java). Gzip is the one built into gRPC, for each message.
  - Jelly uses its own gRPC service. The other formats use a simple service that sends arbitrary bytes. In block H, all formats use this simple service.
  - The client requests 256 messages at the start, and 128 more each time it has read 128. The client of Pekko gRPC requests one message at a time. In a separate test with messages of 206 bytes and no parsing, it received about 91,000 messages per second, and grpc-java with these settings 1.5 million. With messages of 22 KB, both were equally fast.
- **Cores kept awake.** During all network experiments, a separate container ran one small process on each core that wakes up every millisecond. Together, these processes used about 5% of one core.

## Other work on the machine

Before each block, the runner checked for two minutes that other processes used less than 0.3 of a core in total. During each measurement, all other processes had to use less than half a core in total. Otherwise, the measurement was repeated. This happened for 3 of the 2,721 measurements.
