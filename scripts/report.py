#!/usr/bin/env python3
"""Makes throughput.csv, network.csv, sizes.csv and TABLES.md from the raw results.

    report.py [FOLDER]    a folder with sweep-1, sweep-2, sweep-3 and sizes, by default the results of new runs
"""
import collections, csv, os, shutil, statistics

import entries
from analyze import MARK, R, gmean, load, medians, millions, table, write_csv

JELLY = ["jelly12-packed", "jelly12-single", "jelly11"]
LIBS = ("jena", "rdf4j")
NET_OTHERS = ["jena-nt", "jena-ttl", "jena-protobuf"]

memory, network = [], []
for s in (1, 2, 3):
    m, n = load(f"sweep-{s}")
    memory += m
    network += n
write_csv(f"{R}/throughput.csv", memory)
write_csv(f"{R}/network.csv", network)
shutil.copy(f"{R}/sizes/sizes.csv", f"{R}/sizes.csv")

A = [r for r in memory if r["block"] == "A"]
speed = medians(A, ("dataset", "method", "task"), "statements_per_s")
size = {}
with open(f"{R}/sizes.csv") as f:
    for r in csv.DictReader(f):
        size[r["dataset"], r["method"]] = r
per_message = {d: int(size[d, "jena-nt"]["statements"]) / int(size[d, "jena-nt"]["messages"]) for d in entries.TRIPLES + entries.QUADS}
DATASETS = sorted(per_message, key=per_message.get)
QUADS = set(entries.QUADS)


def group(d):
    return "tiny" if per_message[d] < 10 else "small" if per_message[d] < 100 else "large"


# Stops if a result does not have all its sweeps
count = collections.Counter((r["block"], r["dataset"], r["method"], r["task"], r.get("transport"), r.get("slow"), r.get("gzip"), r.get("burst"))
                            for r in memory + network)
for k, n in count.items():
    assert n == (1 if k[0] == "H" else 3), (k, n)

out = []


def h(text, level=2):
    out.append(f"\n{'#' * level} {text}\n")


def p(text):
    out.append(text + "\n")


def t(header, rows):
    out.append(table(header, rows) + "\n")


def x(v):
    return f"{v:.2f}×" if v < 9.95 else f"{v:.1f}×"


def mark(spread):
    return " §" if spread > MARK else ""


def others(lib, d=None):
    return [f"{lib}-{f}" for f in ("nt", "ttl", "rdfxml", "jsonld", "thrift", "protobuf", "binary")
            if (f"{lib}-{f}" in entries.METHODS) and not (d in QUADS and f == "rdfxml")]


def best_other(lib, d, task):
    return max(others(lib, d), key=lambda m: speed[d, m, task][0])


out.append("# All tables\n\nMade by `scripts/report.py`. The blocks are described in the [main README](../README.md), and the names of the methods in [README.md](README.md#names-of-the-methods).\n")
p("The numbers are medians of three repetitions (sweeps), except for block H and the sizes, which were measured once. § marks results in which the sweeps differ by more "
  "than 10% (the largest divided by the smallest). Averages are geometric means. The groups of datasets are tiny (under 10 statements per message), small (under 100), and large. \"Best other\" is the fastest format other than Jelly in the "
  "same library, selected separately for each dataset and task.")

h("Datasets")
t(["Dataset", "Group", "Messages", "Statements", "Statements per message"],
  [[d, group(d), size[d, "jena-nt"]["messages"], size[d, "jena-nt"]["statements"], f"{per_message[d]:.1f}"] for d in DATASETS])

# ---------------------------------------------------------------- Block A
h("Block A. In memory")
for task in ("write", "read"):
    h(f"{task.capitalize()}, averages", 3)
    rows = []
    for m in entries.METHODS:
        lib = m.split("-")[0]
        have = [d for d in DATASETS if (d, m, task) in speed]
        triples = [d for d in have if d not in QUADS]
        vs_nt = lambda ds: gmean(speed[d, m, task][0] / speed[d, f"{lib}-nt", task][0] for d in ds)
        ratios = {d: speed[d, m, task][0] / speed[d, best_other(lib, d, task), task][0] for d in have}
        low = min(ratios, key=ratios.get)
        high = max(ratios, key=ratios.get)
        rows.append([m, x(vs_nt(triples)), f"{x(vs_nt(have))} ({len(have)})", x(gmean(ratios.values())),
                     f"{x(ratios[low])} ({low})", f"{x(ratios[high])} ({high})",
                     millions(gmean(speed[d, m, task][0] for d in triples))])
    t(["Method", "vs N-Triples in the same library, 10 triple datasets", "vs N-Triples in the same library, all supported datasets (number)", "vs best other, all supported datasets", "Lowest", "Highest",
       "M statements/s, geometric mean, 10 triple datasets"], rows)

for task in ("write", "read"):
    h(f"{task.capitalize()}, million statements per second", 3)
    for lib in LIBS:
        ms = [m for m in entries.METHODS if m.startswith(lib)]
        t([lib] + [m[len(lib) + 1:] for m in ms],
          [[d] + [millions(speed[d, m, task][0]) + mark(speed[d, m, task][1]) if (d, m, task) in speed else "–" for m in ms] for d in DATASETS])

h("Jelly variants compared with each other and with the best other format, big preset", 3)
for task in ("write", "read"):
    for lib in LIBS:
        rows = []
        cols = [("jelly12-packed", "jelly11"), ("jelly12-single", "jelly11"), ("jelly12-single", "jelly12-packed")]
        v = {(d, j): speed[d, f"{lib}-{j}-big", task][0] for d in DATASETS for j in JELLY}
        b = {d: best_other(lib, d, task) for d in DATASETS}
        line = lambda ds: [x(gmean(v[d, i] / v[d, j] for d in ds)) for i, j in cols] + \
                          [x(gmean(v[d, j] / speed[d, b[d], task][0] for d in ds)) for j in JELLY]
        for d in DATASETS:
            rows.append([d, f"{per_message[d]:.0f}"] + line([d]) + [b[d]])
        for g in ("tiny", "small", "large"):
            rows.append([f"**{g}**", ""] + line([d for d in DATASETS if group(d) == g]) + [""])
        rows.append(["**all**", ""] + line(DATASETS) + [""])
        p(f"**{lib}, {task}**")
        t(["Dataset", "Statements per message"] + [f"{i} / {j}" for i, j in cols] + [f"{j} / best other" for j in JELLY] + ["Best other"], rows)

h("Big preset compared with small preset", 3)
t(["Library", "Task"] + [f"{j}, big / small" for j in JELLY],
  [[lib, task] + [x(gmean(speed[d, f"{lib}-{j}-big", task][0] / speed[d, f"{lib}-{j}-small", task][0] for d in DATASETS)) for j in JELLY]
   for lib in LIBS for task in ("write", "read")])

# ---------------------------------------------------------------- Block C
h("Block C. Flat streams, low-level API compared with the integrations")
p("Jelly 1.2, big preset, million statements per second. In the other blocks, Jelly is used through its low-level API, because its integrations "
  "with Jena and RDF4J cannot mark messages. This table shows how much faster the low-level API is on streams without messages.")
flat = medians([r for r in memory if r["block"] == "C"], ("dataset", "method", "task"), "statements_per_s")
rows = []
for task, name in (("serialize", "write"), ("deserialize", "read")):
    for d in entries.C_DATASETS:
        for lib in LIBS:
            a, b = flat[d, f"{lib}-jelly-big", task][0], flat[d, f"{lib}-jelly12-flat-big", task][0]
            rows.append([name, d, lib, millions(a), millions(b), f"{100 * (b / a - 1):+.1f}%"])
t(["Task", "Dataset", "Library", "Integration", "Low-level API", "Difference"], rows)

# ---------------------------------------------------------------- Block D
h("Block D. Sizes")
p("A piece is one message, or one frame in `jelly12-packed`.")
KINDS = [("stream_raw", "raw"), ("stream_gzip", "gzip, one stream"), ("stream_zstd", "zstd, one stream"),
         ("pieces_gzip", "gzip, each piece"), ("pieces_zstd", "zstd, each piece")]
val = lambda d, m, k: float(size[d, m][k]) if (d, m) in size and size[d, m][k] else None
SM = list(dict.fromkeys(m for _, m in size))
h("Size as a percentage of raw N-Triples/N-Quads, geometric mean over the supported datasets", 3)
rows = []
for m in SM:
    have = [d for d in DATASETS if (d, m) in size]
    rows.append([m, len(have)] + [f"{100 * gmean(val(d, m, k) / val(d, 'jena-nt', 'stream_raw') for d in have):.1f}%" if val(have[0], m, k) else "–"
                                  for k, _ in KINDS])
t(["Method", "n"] + [n for _, n in KINDS], rows)


def size_table(title, candidates):
    h(title, 3)
    for k, name in KINDS:
        rows = []
        for lib in LIBS:
            for j in JELLY:
                m = f"{lib}-{j}-big"
                r = {d: val(d, m, k) / min(val(d, o, k) for o in candidates(lib, d) if val(d, o, k)) for d in DATASETS}
                worst = max(r, key=r.get)
                rows.append([lib, j, f"{gmean(r.values()):.2f}"] + [f"{gmean(v for d, v in r.items() if group(d) == g):.2f}" for g in ("tiny", "small", "large")]
                            + [sum(v > 1 for v in r.values()), f"{r[worst]:.2f} ({worst})"])
        p(f"**{name}**")
        t(["Library", "Jelly, big preset", "all", "tiny", "small", "large", "Datasets where Jelly is larger", "Worst"], rows)


size_table("Jelly's size divided by the smallest other format of the same library (below 1: Jelly is smaller)", others)
size_table("The same, with the text message logs of the RDF Messages draft among the other formats",
           lambda lib, d: others(lib, d) + [f"{lib}-nt-log", f"{lib}-ttl-log"])
h("Size of Jelly 1.2 divided by the size of Jelly 1.1, big preset", 3)
t(["1.2 variant", "Measure", "all", "tiny", "small", "large", "Highest"],
  [[j, name] + [f"{gmean(val(d, f'jena-{j}-big', k) / val(d, 'jena-jelly11-big', k) for d in DATASETS if g in (None, group(d))):.2f}" for g in (None, "tiny", "small", "large")]
   + ["{:.2f} ({})".format(*max((val(d, f'jena-{j}-big', k) / val(d, 'jena-jelly11-big', k), d) for d in DATASETS))]
   for j in ("jelly12-packed", "jelly12-single") for k, name in KINDS])
h("Bytes per dataset", 3)
p("In `sizes.csv`.")

# ---------------------------------------------------------------- Blocks E and F
h("Blocks E and F. Throughput over Kafka and gRPC")
TP = [r for r in network if r["task"] == "throughput"]
key = ("transport", "dataset", "method", "slow", "gzip")
rate = medians(TP, key, "statements_per_s")
wire = medians(TP, key, "interface_mbit_per_s")
CONF = [(False, False, "fast, plain"), (False, True, "fast, gzip"), (True, False, "slow, plain"), (True, True, "slow, gzip")]
ND = [d for d in DATASETS if d in entries.NET_DATASETS]
p("Thousand statements per second, with the traffic at the sender's network interface in Mbit/s in brackets. Slow means 100 Mbit/s with a 20 ms round trip.")
for tr in ("kafka", "grpc"):
    p(f"**{tr}**")
    t(["Dataset", "Method"] + [c[2] for c in CONF],
      [[d, m] + [f"{rate[tr, d, m, s, g][0] / 1000:.1f}{mark(rate[tr, d, m, s, g][1])} ({wire[tr, d, m, s, g][0]:.0f})" for s, g, _ in CONF]
       for d in ND for m in entries.NET_METHODS[tr]])


def net_best(tr, d, s, g):
    return max((m for m in NET_OTHERS if m in entries.NET_METHODS[tr]), key=lambda m: rate[tr, d, m, s, g][0])


h("Jelly compared with the best other format, over a network", 3)
for tr in ("kafka", "grpc"):
    for j in ("jelly12-single", "jelly11"):
        p(f"**{tr}, {j}, big preset**")
        rows = []
        for d in ND:
            rows.append([d] + [f"{x(rate[tr, d, f'jena-{j}-big', s, g][0] / rate[tr, d, net_best(tr, d, s, g), s, g][0])} ({net_best(tr, d, s, g)[5:]})" for s, g, _ in CONF])
        rows.append(["**geometric mean**"] + [f"**{x(gmean(rate[tr, d, f'jena-{j}-big', s, g][0] / rate[tr, d, net_best(tr, d, s, g), s, g][0] for d in ND))}**" for s, g, _ in CONF])
        t(["Dataset"] + [c[2] for c in CONF], rows)
h("Jelly 1.2 (one frame per message) divided by 1.1, over a network", 3)
rows = []
for tr in ("kafka", "grpc"):
    f_ = lambda d, s, g: rate[tr, d, "jena-jelly12-single-big", s, g][0] / rate[tr, d, "jena-jelly11-big", s, g][0]
    rows += [[tr, d] + [f"{f_(d, s, g):.2f}" for s, g, _ in CONF] for d in ND]
    rows.append([tr, "**geometric mean**"] + [f"**{gmean(f_(d, s, g) for d in ND):.2f}**" for s, g, _ in CONF])
t(["Transport", "Dataset"] + [c[2] for c in CONF], rows)

h("Jelly compared with the best other format, in memory and over a network", 3)
p("Throughput of `jelly12-single` with the big preset, divided by the best of N-Triples/N-Quads, Turtle/TriG, and Protobuf in Jena (over gRPC, without Turtle). "
  "The columns for memory are computed from block A. \"Slower side\" uses the slower of writing and reading, which limits the throughput if both are "
  "done at the same time on different cores. \"Both\" is for writing and then reading each statement. "
  "The network experiments use up to 1 million statements of each dataset, and block A uses 100,000.")
rows = []


def lead(d, what, cands):
    def cost(m):
        w, r = 1 / speed[d, m, "write"][0], 1 / speed[d, m, "read"][0]
        return {"write": w, "read": r, "both": w + r, "slower": max(w, r)}[what]
    return min(cost(m) for m in cands) / cost("jena-jelly12-single-big")


cols = [("slower side", lambda d: lead(d, "slower", NET_OTHERS)), ("write", lambda d: lead(d, "write", NET_OTHERS)), ("read", lambda d: lead(d, "read", NET_OTHERS)), ("both", lambda d: lead(d, "both", NET_OTHERS))]
for tr in ("kafka", "grpc"):
    for s, g, n in CONF:
        cols.append((f"{tr}, {n}", lambda d, tr=tr, s=s, g=g: rate[tr, d, "jena-jelly12-single-big", s, g][0] / rate[tr, d, net_best(tr, d, s, g), s, g][0]))
rows = [[d] + [x(f(d)) for _, f in cols] for d in ND] + [["**geometric mean**"] + [f"**{x(gmean(f(d) for d in ND))}**" for _, f in cols]]
t(["Dataset"] + [("memory, " if i < 4 else "") + n for i, (n, _) in enumerate(cols)], rows)

h("gRPC divided by Kafka, statements per second", 3)
both = entries.NET_METHODS["grpc"]
t(["Method"] + [c[2] for c in CONF],
  [[m] + ["{:.2f} ({:.2f}–{:.2f})".format(gmean(v), min(v), max(v)) for s, g, _ in CONF for v in [[rate["grpc", d, m, s, g][0] / rate["kafka", d, m, s, g][0] for d in ND]]] for m in both])
p("Geometric mean over the five datasets, with the lowest and highest dataset in brackets.")
h("Processor use in cores, median", 3)
sc, rc, bc = (medians([r for r in TP if r.get(c) not in ("", None)], key, c) for c in ("sender_cores", "receiver_cores", "broker_cores"))
t(["Transport", "Dataset", "Method"] + [f"{c[2]}: sender / receiver" + " / broker" for c in CONF],
  [[tr, d, m] + [f"{sc[tr, d, m, s, g][0]:.1f} / {rc[tr, d, m, s, g][0]:.1f}" + (f" / {bc[tr, d, m, s, g][0]:.1f}" if (tr, d, m, s, g) in bc else "") for s, g, _ in CONF]
   for tr in ("kafka", "grpc") for d in ND for m in entries.NET_METHODS[tr]])

# ---------------------------------------------------------------- Block H
h("Block H. Throughput of the transport only")
p("The last column is the throughput in blocks E and F (fast, plain), as a percentage of the throughput here.")
t(["Transport", "Dataset", "Method", "M messages/s", "M statements/s", "Mbit/s", "Sender cores", "Receiver cores", "Broker cores", "Reached in blocks E and F"],
  [[r["transport"], r["dataset"], r["method"], millions(r["messages_per_s"]), millions(r["statements_per_s"]), f"{r['mbit_per_s']:.0f}", f"{r['sender_cores']:.1f}", f"{r['receiver_cores']:.1f}",
    f"{r['broker_cores']:.1f}" if r["broker_cores"] != "" else "–", f"{100 * rate[r['transport'], r['dataset'], r['method'], False, False][0] / r['statements_per_s']:.0f}%"]
   for r in sorted((r for r in network if r["task"] == "limit"), key=lambda r: (r["transport"], DATASETS.index(r["dataset"]), r["method"]))])

# ---------------------------------------------------------------- Block G
h("Block G. Latency")
p("Time from the planned start of the burst until the receiver has parsed the message, in microseconds: median / 95th / 99th percentile. § refers to the median latency.")
LT = [r for r in network if r["task"] == "latency"]
lat = {q: medians(LT, ("transport", "dataset", "method", "burst"), q) for q in ("p50_us", "p95_us", "p99_us")}
for tr in ("kafka", "grpc"):
    p(f"**{tr}**")
    rows = []
    for d in ND:
        for m in entries.NET_METHODS[tr]:
            rows.append([d, m] + [" / ".join(f"{lat[q][tr, d, m, b][0]:.0f}" for q in lat) + mark(lat["p50_us"][tr, d, m, b][1]) for b in (1, 16)])
    t(["Dataset", "Method", "1 message per burst", "16 messages per burst"], rows)
h("Jelly's latency divided by the best other format's (below 1: Jelly is faster)", 3)
rows = []
for tr in ("kafka", "grpc"):
    for j in ("jelly12-single", "jelly11"):
        for q in ("p50_us", "p99_us"):
            f_ = lambda d, b: lat[q][tr, d, f"jena-{j}-big", b][0] / min(lat[q][tr, d, m, b][0] for m in NET_OTHERS if m in entries.NET_METHODS[tr])
            for b in (1, 16):
                rows.append([tr, j, q[:3], b] + [f"{f_(d, b):.2f}" for d in ND] + [f"**{gmean(f_(d, b) for d in ND):.2f}**"])
t(["Transport", "Jelly", "Percentile", "Burst"] + ND + ["Geometric mean"], rows)
late = medians(LT, ("transport", "dataset", "method", "burst"), "worst_burst_start_us")
slow_starts = {k: v[0] for k, v in late.items() if v[0] > 1000}
p("In these cases, bursts started more than 1 ms late, because the sender was still processing the previous one (largest delay in a sweep, median of the sweeps): " +
  "; ".join(f"{' '.join(str(c) for c in k)}: {v / 1000:.0f} ms" for k, v in slow_starts.items()) +
  f". This is included in the latency. In all other cases, the delay was at most {max(v[0] for k, v in late.items() if k not in slow_starts):.0f} microseconds.")

# ---------------------------------------------------------------- Variability
h("Variability between the sweeps")
rows, far = [], []
for name, sp in [("A, write", {k: v for k, v in speed.items() if k[2] == "write"}), ("A, read", {k: v for k, v in speed.items() if k[2] == "read"}),
                 ("E and F", rate), ("G, median", lat["p50_us"]), ("G, 99th percentile", lat["p99_us"])]:
    s_ = [v[1] - 1 for v in sp.values()]
    rows.append([name, len(s_), f"{100 * statistics.median(s_):.1f}%", f"{100 * max(s_):.1f}%", sum(v > MARK - 1 for v in s_)])
    far += [[name, " ".join(str(c) for c in k), f"{100 * (v[1] - 1):.0f}%"] for k, v in sp.items() if v[1] > MARK and name != "G, 99th percentile"]
t(["Block", "Results", "Median difference", "Largest", "Over 10%"], rows)
p("Results in which the sweeps differ by more than 10%:")
t(["Block", "Result", "Difference"], far or [["–", "none", ""]])

with open(f"{R}/TABLES.md", "w") as f:
    f.write("\n".join(out))
print(f"{len(memory)} in-memory and {len(network)} network rows, {len(out)} blocks of text")
