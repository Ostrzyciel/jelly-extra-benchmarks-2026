# Benchmarks of Jelly with streams of messages, Kafka, and gRPC

Additional end-to-end benchmarks for [Jelly-RDF](https://w3id.org/jelly), a fast binary serialization format for RDF.

This repository contains the code and the results of benchmarks from December 2026. They compare Jelly-RDF 1.2 and 1.1 (Jelly-JVM 4.0.2) with the formats of Apache Jena 6.2.0 and RDF4J 6.1.0 on streams of RDF messages: in memory, over Kafka, and over gRPC.

The benchmarks with flat streams (sequences of statements without messages) are published at: [Jelly-JVM](https://github.com/Jelly-RDF/jelly-jvm/tree/v4.0.0/jmh) and [pyjelly](https://github.com/Jelly-RDF/pyjelly/tree/v0.9.0/benchmarks).

## What was measured

The results are divided into blocks, and the letters are used in the result files. There is no block B.

| Block | What | Datasets | Repetitions |
|---|---|---|---|
| A | Throughput of writing and reading messages in memory | 13 | 3 |
| C | Flat streams in Jelly: the low-level API compared with the Jena and RDF4J integrations | 3 | 3 |
| D | Size of the messages, without compression, with gzip, and with zstd | 13 | 1 |
| E | Throughput over Kafka | 5 | 3 |
| F | Throughput over gRPC | 5 | 3 |
| G | Latency over Kafka and gRPC | 5 | 3 |
| H | Throughput of Kafka and gRPC alone, with bytes prepared in advance that are not parsed | 5 | 1 |

A method is named after the library and the format, e.g., `jena-ttl` or `rdf4j-jelly12-single-big`. The names are explained in [results/README.md](results/README.md#names-of-the-methods).

[SETTINGS.md](SETTINGS.md) describes the settings in detail.

## Results

All results are in [results/TABLES.md](results/TABLES.md).

## Contents

| Path | What |
|---|---|
| [`benchmarks/`](benchmarks/) | The benchmark code, an sbt project that uses Jelly-JVM 4.0.2 from Maven Central |
| [`scripts/`](scripts/) | Scripts that build and run the benchmarks, and make the tables |
| [`plots/`](plots/) | Scripts that make the plots and tables |
| [`results/`](results/) | The results, with a [description of each file and column](results/README.md) |
| [`original-code/`](original-code/) | The exact code of the published runs, as a patch for Jelly-JVM |

## Building and running

You need Linux, Docker, JDK 25, [sbt](https://www.scala-sbt.org/), and Python 3.

### Short test

This downloads the data, compiles the code, and runs a few short in-memory benchmarks:

```bash
scripts/fetch-data.sh
scripts/build.sh
java -cp "$(cat benchmarks/target/stage/jmh/cp.txt)" org.openjdk.jmh.Main -wi 1 -i 1 \
  -p dataset=muziekweb -p method=jena-nt,jena-jelly12-single-big MessageFormatBench
```

The throughput is in the lines with `:statements` and `:messages`. The results of such a short run are not reliable.

### Preparation

After the first two steps of the short test, set the JDK and get the two Docker images:

```bash
export JAVA_HOME=/path/to/jdk-25
docker pull apache/kafka:4.2.0
docker build -t jellybench-tools:1 scripts/image
```

`JAVA_HOME` should be a JDK unpacked from an archive. The JDK packages of Debian and Ubuntu have links to files in `/etc`, which are not available in the containers.

### Checking the contents

These scripts write and read the data with every method, and compare each statement of each message:

```bash
scripts/roundtrip.sh    # in memory
scripts/net-check.py    # over Kafka and gRPC
```

### Full experiments

```bash
scripts/sizes.sh                  # block D
scripts/bench-ctl start c main    # all other blocks, about 18 hours
scripts/bench-ctl status          # also: pause, resume
scripts/report.py                 # makes the CSV files and TABLES.md
```

`bench-ctl` runs the benchmarks in the background. New results are saved in `work/results`, and do not overwrite the published ones.

Each block starts only when other programs use less than 0.3 of a core in total and less than 2% of each core used for the benchmarks, and at least 40 GB of memory is available. A desktop computer in use usually does not meet these conditions.

The scripts are set up for the processor of the machine that we used. On another machine, set these environment variables first:

| Variable | Default | Meaning |
|---|---|---|
| `JAVA_HOME` | – | The JDK, required |
| `JMH_CPUS` | `15-19` | Cores for the in-memory benchmarks |
| `SENDER_CPUS`, `RECEIVER_CPUS` | `15-19`, `5-9` | Cores for the sender and the receiver |
| `BROKER_CPUS` | `0-4,10-14` | Cores for the Kafka broker and the scripts |
| `BENCH_WORK` | `work` in this repository | Folder for new results |

`roundtrip.sh` uses up to 16 GB of memory. `sizes.sh` processes 6 datasets at the same time, with up to 12 GB for each. To use less, set `PARALLEL`, e.g., `PARALLEL=1 scripts/sizes.sh`.

## License

[Apache License 2.0](LICENSE). The code in `benchmarks/` includes files from [Jelly-JVM](https://github.com/Jelly-RDF/jelly-jvm), which has the same license.
