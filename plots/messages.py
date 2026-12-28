# /// script
# requires-python = ">=3.12"
# dependencies = ["matplotlib==3.11.2", "seaborn==0.13.2"]
# ///
"""Streams of messages in memory: one plot, the rows of two tables (LaTeX), and other numbers.

Run: uv run plots/messages.py
"""

from matplotlib import pyplot as plt

from common import *


def throughput():
    d = defaultdict(list)
    with open(RESULTS / "throughput.csv") as f:
        for r in csv.DictReader(f):
            if r["block"] == "A":
                d[r["task"], r["method"], r["dataset"]].append(float(r["statements_per_s"]))
    return d


T = throughput()
M = medians(T)
with open(RESULTS / "sizes.csv") as f:
    S = {(r["method"], r["dataset"]): {k: float(v) for k, v in r.items() if k not in ("method", "dataset") and v} for r in csv.DictReader(f)}

LENGTH = {d: s["statements"] / s["messages"] for (m, d), s in S.items() if m == "jena-nt"}
DATASETS = sorted(LENGTH, key=LENGTH.get)
TRIPLES = [d for d in DATASETS if ("jena-rdfxml", d) in S]
GROUPS = {"all": DATASETS, "tiny": DATASETS[:3], "small": DATASETS[3:10], "large": DATASETS[10:]}
COLUMNS = ("stream_raw", "stream_gzip", "stream_zstd", "pieces_gzip", "pieces_zstd")

# ---------------------------------------------------------------- plot

_P = sns.color_palette("colorblind")
fig, axes = plt.subplots(1, 2, figsize=(7.6, 3.5), sharey=True)
for ax, (op, title) in zip(axes, (("write", "Serialization"), ("read", "Deserialization"))):
    for variant, name, color in (("packed", "Many messages per frame", _P[1]), ("single", "One message per frame", _P[0])):
        for lib, lname, marker in (("jena", "Jena", "o"), ("rdf4j", "RDF4J", "x")):
            ax.plot(
                [LENGTH[d] for d in DATASETS],
                [M[op, f"{lib}-jelly12-{variant}-big", d] / M[op, f"{lib}-jelly11-big", d] for d in DATASETS],
                linestyle=" ", marker=marker, color=color, markersize=6,
                markeredgecolor=color if marker == "x" else "white", markeredgewidth=1.8 if marker == "x" else 0.4,
                label=f"{name}, {lname}",
            )
    ax.axhline(1, color="#333333", linewidth=1)
    ax.set_xscale("log")
    ax.set_xticks([5, 10, 20, 50, 100, 1000], ["5", "10", "20", "50", "100", "1,000"])
    ax.minorticks_off()
    ax.set_title(title, fontsize=10)
    ax.set_xlabel("Mean number of statements per message", fontsize=9)
    sns.despine(ax=ax)
axes[0].set_ylabel("Throughput relative to Jelly-RDF 1.1")
fig.tight_layout()
handles, labels = axes[0].get_legend_handles_labels()
fig.legend(handles, labels, loc="upper center", bbox_to_anchor=(0.5, 0.02), ncol=2, frameon=False)
save(fig, "messages_vs_11")

# ---------------------------------------------------------------- tables

print("\n% Table: size relative to N-Triples without compression, geometric means over", len(TRIPLES), "datasets:", *COLUMNS)
for m in sorted({k[0] for k in S}):
    row = []
    for c in COLUMNS:
        ok = all(S.get((m, d), {}).get(c) for d in TRIPLES)
        row.append(f"{100 * geomean(S[m, d][c] / S['jena-nt', d]['stream_raw'] for d in TRIPLES):.1f}\\%" if ok else "---")
    print(f"{m:26}", " & ".join(row))

print("\n% Table: throughput in thousands of statements/s, geometric means over the same datasets: write & read")
for m in sorted({k[1] for k in M}):
    print(f"{m:26}", " & ".join(f"{geomean(M[op, m, d] for d in TRIPLES) / 1e3:,.0f}" for op in ("write", "read")))

# ---------------------------------------------------------------- other numbers

print("\n% Jelly compared with the fastest other format on each dataset")
for lib in ("jena", "rdf4j"):
    for op in ("write", "read"):
        best = {d: max(v for (o, m, x), v in M.items() if o == op and x == d and m.startswith(lib) and "jelly" not in m) for d in DATASETS}
        for j in ("jelly12-packed-big", "jelly12-single-big", "jelly12-single-small", "jelly11-big"):
            r = {d: M[op, f"{lib}-{j}", d] / best[d] for d in DATASETS}
            lo, hi = min(r, key=r.get), max(r, key=r.get)
            print(f"{lib:5} {op:5} {j:21}", ", ".join(f"{g} {geomean(r[d] for d in ds):.2f}" for g, ds in GROUPS.items()), f" from {r[lo]:.2f} ({lo}) to {r[hi]:.2f} ({hi})")

print("\n% Jelly 1.2 compared with 1.1")
for lib in ("jena", "rdf4j"):
    for op in ("write", "read"):
        for v in ("packed", "single"):
            r = {d: M[op, f"{lib}-jelly12-{v}-big", d] / M[op, f"{lib}-jelly11-big", d] for d in DATASETS}
            print(f"{lib:5} {op:5} {v:6} mean {geomean(r.values()):.2f}", " ".join(f"{LENGTH[d]:.0f}:{r[d]:.2f}" for d in DATASETS))

print("\n% Size of Jelly 1.2 compared with the smallest other format, and with 1.1")
for c in COLUMNS:
    for v in ("packed", "single"):
        r = {d: S[f"jena-jelly12-{v}-big", d][c] / min(s[c] for (m, x), s in S.items() if x == d and "jelly" not in m and s.get(c)) for d in DATASETS}
        hi = max(r, key=r.get)
        print(f"{c:12} {v:6} mean {geomean(r.values()):.2f}, larger on {sum(x > 1 for x in r.values())}, worst {r[hi]:.2f} ({hi})", f"  vs 1.1: {geomean(S[f'jena-jelly12-{v}-big', d][c] / S['jena-jelly11-big', d][c] for d in DATASETS):.2f}, tiny {geomean(S[f'jena-jelly12-{v}-big', d][c] / S['jena-jelly11-big', d][c] for d in GROUPS['tiny']):.2f}")
print("Turtle log / Turtle documents:", {c: round(geomean(S["jena-ttl-log", d][c] / S["jena-ttl", d][c] for d in DATASETS), 3) for c in COLUMNS[:3]})
print("packed / single:", {c: round(geomean(S["jena-jelly12-packed-big", d][c] / S["jena-jelly12-single-big", d][c] for d in DATASETS), 3) for c in COLUMNS[:3]})

unstable = [k for k, v in T.items() if max(v) / min(v) > 1.1]
print("\n% Results that differ by more than 10% between sweeps:", len(unstable), "of", len(T), unstable)
