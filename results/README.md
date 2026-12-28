# Results

| File | Contents |
|---|---|
| [`TABLES.md`](TABLES.md) | All tables: medians, averages, comparisons, and the variability |
| [`throughput.csv`](throughput.csv) | Throughput in memory (blocks A and C) |
| [`network.csv`](network.csv) | Throughput and latency over Kafka and gRPC (blocks E, F, G, and H) |
| [`sizes.csv`](sizes.csv) | Sizes (block D) |
| [`roundtrip/`](roundtrip/) | Checks that each method returns the same messages: 695 combinations in memory and 90 over the network, all correct |
| [`network-check.txt`](network-check.txt) | Speed and delay of the fast and the slow network, measured with `iperf3` and `ping` before the experiments. The IP addresses were replaced with names. |
| `raw.tar.xz` | The raw results, 8 MB after unpacking |

The blocks are described in the [main README](../README.md#what-was-measured).

`throughput.csv` and `network.csv` have one row for each measurement. The results in `TABLES.md` are the medians of the three sweeps.

## Names of the methods

A *message* is an RDF graph or dataset sent as one unit. A *frame* is the unit of a Jelly stream. In the formats other than Jelly, each message is a separate, complete document.

| Format | Meaning |
|---|---|
| `jelly12-single` | Jelly-RDF 1.2, one message per frame |
| `jelly12-packed` | Jelly-RDF 1.2, many messages per frame |
| `jelly11` | Jelly-RDF 1.1, one message per frame |
| `jelly`, `jelly12-flat` | Only in block C: a flat stream in Jelly-RDF 1.2, through the Jena or RDF4J integration (`jelly`) or the low-level API (`jelly12-flat`) |
| `-big`, `-small` | The preset of Jelly, i.e., the size of its lookup tables |
| `nt`, `ttl` | N-Triples and Turtle, or N-Quads and TriG for datasets with quads |
| `nt-log`, `ttl-log` | The same data as one [message log](https://w3c-cg.github.io/rsp/spec/serializations/turtle), only in block D |
| `rdfxml`, `jsonld` | RDF/XML (only for datasets with triples) and JSON-LD |
| `thrift`, `protobuf` | The two binary formats of Jena |
| `binary` | The binary format of RDF4J |

## Columns in both `throughput.csv` and `network.csv`

| Column | Meaning |
|---|---|
| `block` | The letter of the experiment |
| `sweep` | Repetition, 1 to 3 |
| `dataset`, `method` | What was measured |
| `task` | `write` or `read` (block A), `serialize` or `deserialize` (block C), `throughput`, `latency`, or `limit` (block H) |
| `started` | Start time of the measurement |
| `seconds` | Duration of the entire measurement in seconds, including the start of the processes and the warm-up |
| `attempt` | 2 if the measurement was repeated because of other work on the machine |
| `disturbed` | Other work on the machine during the measurement. Always empty, because disturbed measurements were repeated. |
| `statements_per_s` | Statements per second |
| `messages_per_s` | Messages per second. It has no meaning in block C, where the streams have no messages. |

## Other columns in `throughput.csv`

| Column | Meaning |
|---|---|
| `iterations` | Statements per second in each of the 5 iterations. `statements_per_s` is their mean. |
| `iteration_spread` | The largest iteration divided by the smallest |
| `warnings` | Number of differences found after writing and reading the data before the measurement. Always 0. Used only for some methods in block C. The other methods were checked separately, see `roundtrip/`. |

## Other columns in `network.csv`

| Column | Meaning |
|---|---|
| `transport` | `kafka` or `grpc` |
| `slow` | Whether the network was limited to 100 Mbit/s with a delay of 20 ms |
| `gzip` | Whether each message was compressed with gzip |
| `burst` | Messages sent at once in the latency experiments, 1 or 16 |

Throughput (blocks E, F, and H):

| Column | Meaning |
|---|---|
| `mbit_per_s` | Data received in the messages, in Mbit/s, without the overhead of the protocol. For Kafka with gzip, this is the compressed data. **For gRPC with gzip, this is the data after decompression.** |
| `interface_mbit_per_s` | Everything sent by the network interface of the sender, in Mbit/s |
| `sender_cores`, `receiver_cores` | Processor use during the measurement, in cores |
| `broker_cores` | Average processor use of the Kafka broker in the entire run, including the warm-up. Empty for gRPC. |
| `waited_s` | Time in seconds in which the Kafka producer waited, because the receiver was 64 MB behind. This is for the entire run, including the warm-up. |
| `sample_spread` | The largest number of Kafka records or gRPC messages received in one second, divided by the smallest |

Latency (block G):

| Column | Meaning |
|---|---|
| `messages` | Number of measured messages |
| `p50_us`, `p95_us`, `p99_us`, `mean_us`, `max_us` | Median, 95th and 99th percentile, mean, and maximum latency in microseconds |
| `receiver_gc_ms` | Time spent on garbage collection in the receiver, in milliseconds |
| `worst_burst_start_us` | The longest delay between the planned and the actual start of a burst, in microseconds |

## Columns in `sizes.csv`

All sizes are in bytes. A piece is one message, or one frame in `jelly12-packed`.

| Column | Meaning |
|---|---|
| `dataset`, `method` | What was measured. `-log` marks message logs. |
| `messages`, `statements`, `pieces` | Their number in the data |
| `stream_raw`, `stream_gzip`, `stream_zstd` | Size of the entire stream: not compressed, or compressed at once |
| `pieces_raw`, `pieces_gzip`, `pieces_zstd` | Sum of the sizes of all pieces: not compressed, or compressed one by one. Empty for message logs, which cannot be divided. |

In Jelly, `stream_raw` includes the length of each frame, and `pieces_raw` does not. The streams of the other formats do not contain anything that separates the documents.

## Raw results

`raw.tar.xz` has one JSON file for each measurement, named `sweep-<n>/<block>/<dataset>.<method>.<task>.json`. For the network experiments, the name also has the transport and the conditions. Each file contains:

- `entry`: what was measured,
- `commit`: the version of the code, see [`original-code/`](../original-code/README.md#commits-in-the-raw-results),
- `started`, `finished`, `seconds`, `attempt`, `waited_s`: when the measurement was run, and how long it waited for other work to end (not the same as `waited_s` in `network.csv`),
- `other_cores`, `freq_mhz`, `max_temp_c`: processor use of other programs, the frequency of the cores, and the highest temperature,
- `jmh` or `network`: the full output of the benchmark. For the network, it includes the throughput in each second, or all percentiles of latency.

`sizes/sizes.csv` is the same as `sizes.csv`. The only change in the raw results is that the path of the Java installation was shortened. Preliminary tests are not included.
