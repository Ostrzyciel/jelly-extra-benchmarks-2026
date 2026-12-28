#!/usr/bin/env python3
"""Checks that messages in every format are the same after sending them over Kafka and gRPC. The first
messages of each dataset are sent twice, and the receiver compares every statement with the original.
Writes roundtrip/network.txt in the results folder. The datasets are checked in parallel."""
import os, sys
from concurrent.futures import ThreadPoolExecutor

import config, netlib

DATASETS = ["muziekweb", "nanopubs", "openaire-lod", "assist-iot-weather", "dbpedia-live"]
KAFKA = ["jena-nt", "jena-ttl", "jena-protobuf", "jena-jelly11-big", "jena-jelly12-single-big"]
GRPC = [m for m in KAFKA if m != "jena-ttl"]
JVM = ["-Xmx3g", "-Xss2m", "-Dorg.slf4j.simpleLogger.defaultLogLevel=warn"]


def dataset(name):
    lines = []
    for transport, methods in (("kafka", KAFKA), ("grpc", GRPC)):
        for m in methods:
            for gzip in (False, True):
                entry = dict(transport=transport, task="check", dataset=name, method=m, gzip=gzip, awake=False)
                label = f"{transport:6s} {name:20s} {m:26s} {'gzip' if gzip else 'plain':5s}"
                try:
                    r = netlib.measure(entry, config.RUN, suffix=f"-{name}", timeout=90, jvm=JVM)
                    lines.append(f"OK    {label} {r['result']['messages']} messages, {r['result']['records']} records")
                except Exception as e:
                    lines.append(f"FAIL  {label} {str(e)[-1500:]}")
    return lines


if __name__ == "__main__":
    config.check()
    netlib.check()
    os.makedirs(config.RUN, exist_ok=True)
    os.makedirs(f"{config.RESULTS}/roundtrip", exist_ok=True)
    netlib.start_broker()
    with ThreadPoolExecutor(5) as pool:
        lines = [l for part in pool.map(dataset, DATASETS) for l in part]
    netlib.remove("jellybench-broker")
    failures = sum(not l.startswith("OK") for l in lines)
    out = f"{config.RESULTS}/roundtrip/network.txt"
    with open(out + ".tmp", "w") as f:
        f.write("\n".join(lines) + f"\n\n{failures} failing combinations of {len(lines)}\n")
    os.replace(out + ".tmp", out)
    print(f"{failures} failing combinations of {len(lines)}")
    sys.exit(failures > 0)
