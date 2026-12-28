# /// script
# requires-python = ">=3.12"
# dependencies = ["matplotlib==3.11.2", "seaborn==0.13.2"]
# ///
"""Streaming over a network: two plots, the rows of a table (LaTeX), and other numbers.

Run: uv run plots/network.py
"""

from matplotlib import pyplot as plt

from common import *

with open(RESULTS / "network.csv") as f:
    ROWS = list(csv.DictReader(f))

DATASETS = ["muziekweb", "openaire-lod", "nanopubs", "assist-iot-weather", "dbpedia-live"]
METHODS = {
    "Jelly (big)": "jena-jelly12-single-big",
    "Jena Binary (Protobuf)": "jena-protobuf",
    "Turtle / TriG": "jena-ttl",
    "N-Triples / N-Quads": "jena-nt",
}
# slow network?, gzip? -> label
CONDITIONS = {
    (False, False): "Fast",
    (False, True): "Fast,\ngzip",
    (True, False): "Slow",
    (True, True): "Slow,\ngzip",
}
TRANSPORTS = {"kafka": "Kafka", "grpc": "gRPC"}

T, L = defaultdict(list), defaultdict(list)
for r in ROWS:
    c = (r["transport"], r["slow"] == "True", r["gzip"] == "True")
    if r["block"] in "EF":
        T[*c, r["method"], r["dataset"]].append((float(r["statements_per_s"]), float(r["mbit_per_s"])))
    elif r["block"] == "G":
        L[r["transport"], int(r["burst"]), r["method"], r["dataset"]].append(tuple(float(r[k]) for k in ("p50_us", "p95_us", "p99_us")))
M = {k: median(x[0] for x in v) for k, v in T.items()}
MBIT = {k: median(x[1] for x in v) for k, v in T.items()}
LAT = {k: tuple(median(x[i] for x in v) for i in range(3)) for k, v in L.items()}

# ---------------------------------------------------------------- plots

fig, axes = plt.subplots(1, 2, figsize=(7.6, 3.6), sharey=True)
for ax, (t, title) in zip(axes, TRANSPORTS.items()):
    shown = {f: m for f, m in METHODS.items() if (t, False, False, m, DATASETS[0]) in M}
    dots(ax, list(CONDITIONS.values()), {
        f: {label: geomean(M[t, *c, m, d] for d in DATASETS) for c, label in CONDITIONS.items()} for f, m in shown.items()
    }, dodge=0.25)
    ax.set_yscale("log")
    ax.set_yticks([1e5, 1e6, 1e7], ["100k", "1M", "10M"])
    ax.set_xticks(range(4), CONDITIONS.values(), rotation=0, ha="center")
    ax.set_title(title, fontsize=10)
axes[0].set_ylabel("Throughput (statements/s)")
fig.tight_layout()
handles, labels = axes[0].get_legend_handles_labels()
fig.legend(handles, labels, loc="upper center", bbox_to_anchor=(0.5, 0.03), ncol=4, frameon=False, fontsize=9)
save(fig, "network_throughput")

fig, axes = plt.subplots(2, 2, figsize=(7.6, 5.2), sharex=True, sharey="row")
for i, (t, title) in enumerate(TRANSPORTS.items()):
    for j, b in enumerate((1, 16)):
        ax = axes[i, j]
        shown = {f: m for f, m in METHODS.items() if (t, b, m, DATASETS[0]) in LAT}
        for k, (f, m) in enumerate(shown.items()):
            color, marker = FORMATS[f]
            for x, d in enumerate(DATASETS):
                p50, p95, _ = LAT[t, b, m, d]
                x_ = x + (k - (len(shown) - 1) / 2) * 0.17
                ax.plot([x_, x_], [p50 / 1e3, p95 / 1e3], color=color, linewidth=1.2, zorder=2)
                ax.plot(x_, p50 / 1e3, marker=marker, color=color, linestyle=" ", markersize=6, zorder=3,
                        markeredgewidth=2 if marker == "x" else 0, label=f if x == 0 else None)
        ax.set_yscale("log")
        ticks = [0.05, 0.1, 0.2, 0.5, 1, 2, 5, 10, 100]
        ax.set_yticks(ticks, [f"{v:g}" for v in ticks])
        ax.minorticks_off()
        ax.set_xticks(range(5), DATASETS, rotation=35, ha="right", rotation_mode="anchor")
        ax.set_title(f"{title}, " + ("single messages" if b == 1 else f"bursts of {b} messages"), fontsize=10)
        sns.despine(ax=ax)
fig.supylabel("Latency (ms)", fontsize=10)
fig.tight_layout()
handles, labels = axes[0, 0].get_legend_handles_labels()
fig.legend(handles, labels, loc="upper center", bbox_to_anchor=(0.5, 0.02), ncol=4, frameon=False, fontsize=9)
save(fig, "network_latency")

# ---------------------------------------------------------------- table and other numbers

print("\n% Table: Jelly 1.2 divided by the fastest other format:", [(t, c) for t in TRANSPORTS for c in CONDITIONS])
BEST = {}
for t in TRANSPORTS:
    for c in CONDITIONS:
        for d in DATASETS:
            o = {m: M[t, *c, m, d] for m in METHODS.values() if "jelly" not in m and (t, *c, m, d) in M}
            b = max(o, key=o.get)
            BEST[t, *c, d] = (o[b], b)
for j in ("jena-jelly12-single-big", "jena-jelly11-big"):
    for d in DATASETS:
        print(f"{j[5:12]} {d:20}", " & ".join(f"{M[t, *c, j, d] / BEST[t, *c, d][0]:.1f}" for t in TRANSPORTS for c in CONDITIONS))
    print(f"{j[5:12]} {'mean':20}", " & ".join(f"{geomean(M[t, *c, j, d] / BEST[t, *c, d][0] for d in DATASETS):.1f}" for t in TRANSPORTS for c in CONDITIONS))
print("best other:", {(t, *c): [BEST[t, *c, d][1][5:] for d in DATASETS] for t in TRANSPORTS for c in CONDITIONS})
print("\n% 1.2 / 1.1")
for d in DATASETS:
    print(f"{d:20}", " & ".join(f"{M[t, *c, 'jena-jelly12-single-big', d] / M[t, *c, 'jena-jelly11-big', d]:.2f}" for t in TRANSPORTS for c in CONDITIONS))
print("\n% Mean throughput, statements/s, and Mbit/s of data on the slow network")
for t in TRANSPORTS:
    for m in sorted({k[3] for k in M if k[0] == t}):
        print(f"{t:6} {m:26}", [f"{geomean(M[t, *c, m, d] for d in DATASETS) / 1e6:.2f}M" for c in CONDITIONS], [f"{MBIT[t, True, g, m, d]:.0f}" for g in (False, True) for d in DATASETS])
r = [M["grpc", True, g, m, d] / M["kafka", True, g, m, d] for g in (False, True) for m in {k[3] for k in M if k[0] == "grpc"} for d in DATASETS]
print(f"gRPC / Kafka on the slow network: {min(r):.3f} to {max(r):.3f}")
r = [M["grpc", False, False, "jena-jelly12-single-big", d] / M["kafka", False, False, "jena-jelly12-single-big", d] for d in DATASETS]
print(f"gRPC / Kafka, Jelly 1.2, fast: {geomean(r):.2f}")
print("\n% Effect of gzip on Jelly 1.2:", {(t, s): round(geomean(M[t, s, True, "jena-jelly12-single-big", d] / M[t, s, False, "jena-jelly12-single-big", d] for d in DATASETS), 2) for t in TRANSPORTS for s in (False, True)})
print("% Effect of gzip on N-Triples:", {(t, s): round(geomean(M[t, s, True, "jena-nt", d] / M[t, s, False, "jena-nt", d] for d in DATASETS), 2) for t in TRANSPORTS for s in (False, True)})

print("\n% Latency, median and p95 in microseconds")
for t in TRANSPORTS:
    for b in (1, 16):
        for d in DATASETS:
            o = {m: LAT[t, b, m, d][0] for m in METHODS.values() if "jelly" not in m and (t, b, m, d) in LAT}
            bm = min(o, key=o.get)
            j, j1 = LAT[t, b, "jena-jelly12-single-big", d], LAT[t, b, "jena-jelly11-big", d]
            print(f"{t:6} {b:2} {d:20} Jelly 1.2 {j[0]:5.0f} / {j[1]:5.0f}, 1.1 {j1[0]:5.0f} / {j1[1]:5.0f}, best other {o[bm]:5.0f} / {LAT[t, b, bm, d][1]:6.0f} {bm[5:]}, ratio {j[0] / o[bm]:.2f}")
        print("      mean ratio", round(geomean(LAT[t, b, "jena-jelly12-single-big", d][0] / min(LAT[t, b, m, d][0] for m in METHODS.values() if "jelly" not in m and (t, b, m, d) in LAT) for d in DATASETS), 2))
print("unstable throughput:", sum(max(x[0] for x in v) / min(x[0] for x in v) > 1.1 for v in T.values()), "of", len(T), "; median latency:", sum(max(x[0] for x in v) / min(x[0] for x in v) > 1.1 for v in L.values()), "of", len(L))
print("transport limit:", [(r["transport"], r["method"], r["dataset"], round(float(r["messages_per_s"])), round(float(r["mbit_per_s"]))) for r in ROWS if r["block"] == "H" and r["dataset"] in ("muziekweb", "dbpedia-live")][:14])
