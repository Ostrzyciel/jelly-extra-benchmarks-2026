"""Reads the result files and makes tables. Used by report.py."""
import collections, csv, glob, json, math, os, statistics, sys

import config

R = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else config.RESULTS
MARK = 1.10  # sweeps that differ by more than this factor are marked


def gmean(xs):
    xs = list(xs)
    return math.exp(sum(map(math.log, xs)) / len(xs)) if xs else float("nan")


def load(folder):
    """Reads all results in a subfolder, and returns the rows for memory and network."""
    memory, network = [], []
    for path in sorted(glob.glob(f"{R}/{folder}/*/*.json")):
        with open(path) as f:
            d = json.load(f)
        e = d["entry"]
        row = dict(block=e["block"], sweep=e["sweep"], dataset=e["dataset"], method=e["method"], task=e["task"],
                   started=d["started"], seconds=d["seconds"], attempt=d["attempt"], disturbed=d.get("disturbed", ""))
        if "jmh" in d:
            j = d["jmh"]
            m = j["secondaryMetrics"]
            key = "statements" if "statements" in m else "cells"
            its = m[key]["rawData"][0]
            row.update(statements_per_s=m[key]["score"], messages_per_s=m["messages"]["score"] if "messages" in m else "",
                       iteration_spread=max(its) / min(its), iterations=";".join(f"{x:.0f}" for x in its),
                       warnings=len(d.get("warnings", [])))
            memory.append(row)
        else:
            n, r, s = d["network"], d["network"]["result"], d["network"]["sender"]
            row.update(transport=e["transport"], slow=e.get("slow", False), gzip=e.get("gzip", False), burst=e.get("burst", ""))
            if e["task"] == "latency":
                row.update({k: r[k] for k in ("messages", "p50_us", "p95_us", "p99_us", "mean_us", "max_us", "receiver_gc_ms")},
                           worst_burst_start_us=s["worst_burst_start_us"])
            else:
                per_record = s["pass_statements"] / s["pass_records"] if e["task"] == "limit" else None
                samples = r["records_per_s_samples"]
                row.update(
                    statements_per_s=r["records_per_s"] * per_record if per_record else r["statements_per_s"],
                    messages_per_s=r["records_per_s"] * s["pass_messages"] / s["pass_records"] if per_record else r["messages_per_s"],
                    mbit_per_s=r["bytes_per_s"] * 8e-6, interface_mbit_per_s=s["interface_tx_bytes"] * 8e-6 / s["seconds"],
                    sender_cores=s["cpu_cores"], receiver_cores=r["receiver_cpu_cores"],
                    broker_cores=n["broker_cpu_s"] / n["wall_s"] if "broker_cpu_s" in n else "",
                    waited_s=s["waited_for_receiver_s"], sample_spread=max(samples) / max(1, min(samples)))
            network.append(row)
    return memory, network


def write_csv(path, rows):
    fields = list(dict.fromkeys(k for r in rows for k in r))
    with open(path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=fields)
        w.writeheader()
        w.writerows(rows)


def medians(rows, keys, value):
    """keys -> (median over the sweeps, largest divided by smallest)"""
    groups = collections.defaultdict(list)
    for r in rows:
        groups[tuple(r[k] for k in keys)].append(r[value])
    return {k: (statistics.median(v), max(v) / min(v) if min(v) > 0 else float("inf")) for k, v in groups.items()}


def table(header, rows):
    return "\n".join(["| " + " | ".join(header) + " |", "|" + "---|" * len(header)] +
                     ["| " + " | ".join(str(c) for c in r) + " |" for r in rows])


def millions(x):
    return f"{x / 1e6:.2f}" if x < 1e7 else f"{x / 1e6:.1f}"
