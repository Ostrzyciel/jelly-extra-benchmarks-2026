# Kafka and gRPC benchmarks of RDF message streams

Two processes take part in every measurement, a sender and a receiver, started with the same
`key=value` arguments (see `Config`):

    Main receiver transport=kafka task=throughput dataset=muziekweb method=jena-jelly12-single-big ...
    Main sender   ...

- The receiver listens on port 9999. The sender connects to it, and they exchange text lines:
  `READY` (the sender has loaded its data), `GO` (the receiver is ready), `P bytes messages` (progress),
  `T first start` (latency runs: the first measured message and the time of the first burst), `B` and
  `E` (the throughput measurement begins and ends), and `S {...}` (the counters of the sender).
- Each RDF message is one Kafka record or one gRPC message. Jelly has one frame per message.
- Jelly uses the gRPC service of `jelly-pekko-grpc`. The other formats, and all formats in block H, use `ByteStreamService`.
- The gRPC server uses Pekko gRPC. The client (`GrpcStreamClient`) uses grpc-java, because the client of Pekko gRPC
  requests one message at a time, which limits it to about 90,000 small messages per second.
- Each repetition of the data is a new Jelly stream.
- Both processes run on one machine, so `System.nanoTime` is the same clock for both.
