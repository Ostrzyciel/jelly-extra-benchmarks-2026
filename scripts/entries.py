"""The queue of measurements. One entry is one block, sweep, dataset, method, and task.

    python3 entries.py          prints the number of entries of each phase and block

Phases: `test` (a few entries, saved separately from the results), `c` (block C), and `main` (blocks A, H,
E, F, and G). Block D (sizes) is run by sizes.sh.
"""
import collections, random

TRIPLES = ["assist-iot-weather", "citypulse-traffic", "dbpedia-live", "digital-agenda-indicators",
           "linked-spending", "lod-katrina", "muziekweb", "officegraph", "openaire-lod", "osm2rdf-denmark"]
QUADS = ["assist-iot-weather-graphs", "citypulse-traffic-graphs", "nanopubs"]
JELLY = [f"{v}-{p}" for v in ("jelly12-packed", "jelly12-single", "jelly11") for p in ("small", "big")]
METHODS = [f"jena-{f}" for f in ["nt", "ttl", "rdfxml", "jsonld", "thrift", "protobuf"] + JELLY] + \
          [f"rdf4j-{f}" for f in ["nt", "ttl", "rdfxml", "jsonld", "binary"] + JELLY]

NET_DATASETS = ["muziekweb", "nanopubs", "openaire-lod", "assist-iot-weather", "dbpedia-live"]
NET_METHODS = {"kafka": ["jena-nt", "jena-ttl", "jena-protobuf", "jena-jelly11-big", "jena-jelly12-single-big"]}
NET_METHODS["grpc"] = [m for m in NET_METHODS["kafka"] if m != "jena-ttl"]

C_DATASETS = ["muziekweb", "assist-iot-weather", "nanopubs"]
C_METHODS = ["jena-nt", "jena-jelly-big", "rdf4j-binary", "rdf4j-jelly-big"]
C_LOW_LEVEL = ["jena-jelly12-flat-big", "rdf4j-jelly12-flat-big"]


def entry(phase, block, sweep, **kw):
    e = dict(phase=phase, block=block, sweep=sweep, **kw)
    parts = [e["dataset"], e["method"], e["task"]]
    if "transport" in e:
        parts = [e["transport"]] + parts
        parts += ["slow" if e.get("slow") else "fast", "gzip" if e.get("gzip") else "plain"]
        if e["task"] == "latency":
            parts.append(f"burst{e['burst']}")
    e["id"] = f"{'test' if phase == 'test' else 'sweep-' + str(sweep)}/{block}/{'.'.join(parts)}"
    return e


def shuffled(items, seed):
    items = list(items)
    random.Random(seed).shuffle(items)
    return items


def rotated(items, n):
    n %= len(items)
    return items[n:] + items[:n]


def block_a(phase, sweep, datasets):
    out = []
    # Each sweep starts from another dataset, and the methods are shuffled for each dataset
    for d in rotated(datasets, (sweep - 1) * 5):
        for task in rotated(["write", "read"], sweep - 1):
            for m in shuffled(METHODS, f"A-{sweep}-{d}-{task}"):
                if d in QUADS and m.endswith("rdfxml"):
                    continue
                out.append(entry(phase, "A", sweep, dataset=d, method=m, task=task))
    return out


def block_c(phase, sweep, datasets):
    out = []
    for d in rotated(datasets, sweep - 1):
        for task in ("serialize", "deserialize"):
            for m in shuffled(C_METHODS + C_LOW_LEVEL, f"C-{sweep}-{d}-{task}"):
                out.append(entry(phase, "C", sweep, dataset=d, method=m, task=task))
    return out


def throughput(phase, block, sweep, transport, datasets):
    out = []
    for d in rotated(datasets, sweep - 1):
        for slow, gzip in shuffled([(a, b) for a in (False, True) for b in (False, True)], f"{block}-{sweep}-{d}"):
            for m in shuffled(NET_METHODS[transport], f"{block}-{sweep}-{d}-{slow}-{gzip}"):
                out.append(entry(phase, block, sweep, transport=transport, task="throughput", dataset=d,
                                 method=m, slow=slow, gzip=gzip))
    return out


def latency(phase, sweep, datasets):
    out = []
    for transport in rotated(["kafka", "grpc"], sweep - 1):
        for d in rotated(datasets, sweep - 1):
            for burst in rotated([1, 16], sweep - 1):
                for m in shuffled(NET_METHODS[transport], f"G-{sweep}-{transport}-{d}-{burst}"):
                    out.append(entry(phase, "G", sweep, transport=transport, task="latency", dataset=d,
                                     method=m, burst=burst))
    return out


def limits(phase, datasets):
    return [entry(phase, "H", 1, transport=t, task="limit", dataset=d, method=m)
            for t in ("kafka", "grpc") for d in datasets for m in shuffled(NET_METHODS[t], f"H-{t}-{d}")]


def phase(name):
    if name == "test":
        return block_a(name, 1, ["muziekweb"])[:8] + limits(name, ["muziekweb"])[3:6] + latency(name, 1, ["muziekweb"])[:2]
    if name == "c":
        return [e for s in (1, 2, 3) for e in block_c(name, s, C_DATASETS)]
    if name == "main":
        out = [e for s in (1, 2, 3) for e in block_a(name, s, TRIPLES + QUADS)]
        out += limits(name, NET_DATASETS)
        for s in (1, 2, 3):
            blocks = {"E": throughput(name, "E", s, "kafka", NET_DATASETS),
                      "F": throughput(name, "F", s, "grpc", NET_DATASETS),
                      "G": latency(name, s, NET_DATASETS)}
            for b in rotated(["E", "F", "G"], s - 1):
                out += blocks[b]
        return out
    raise ValueError(name)


if __name__ == "__main__":
    for p in ("test", "c", "main"):
        entries = phase(p)
        assert len({e["id"] for e in entries}) == len(entries), "duplicate ids"
        counts = collections.Counter(e["block"] for e in entries)
        print(p, len(entries), dict(counts))
