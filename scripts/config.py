"""Settings shared by all scripts. Those read from os.environ can be changed with environment variables.

Run as a program, it prints them as shell variables, for the shell scripts.
"""
import os, shlex, sys

ROOT = os.path.dirname(os.path.dirname(os.path.realpath(__file__)))
BENCHMARKS = f"{ROOT}/benchmarks"
STAGE = f"{BENCHMARKS}/target/stage"  # the compiled code, made by build.sh
DATA = f"{BENCHMARKS}/jmh/data/riverbench"

# Where new runs keep their results, state, and logs
BENCH_WORK = os.path.abspath(os.environ.get("BENCH_WORK", f"{ROOT}/work"))
RESULTS = f"{BENCH_WORK}/results"
RUN = f"{BENCH_WORK}/run"

# The JDK that runs the benchmarks
JAVA_HOME = os.path.realpath(os.environ["JAVA_HOME"]) if os.environ.get("JAVA_HOME") else None

# Processor cores, for an NVIDIA DGX Spark: 5-9 and 15-19 are its two groups of fast cores
JMH_CPUS = os.environ.get("JMH_CPUS", "15-19")
SENDER_CPUS = os.environ.get("SENDER_CPUS", "15-19")
RECEIVER_CPUS = os.environ.get("RECEIVER_CPUS", "5-9")
BROKER_CPUS = os.environ.get("BROKER_CPUS", "0-4,10-14")  # also runs the scripts


def cpus(text):
    """"0-2,5" -> {0, 1, 2, 5}"""
    out = set()
    for part in text.split(","):
        first, _, last = part.partition("-")
        out |= set(range(int(first), int(last or first) + 1))
    return out


def java():
    if not JAVA_HOME:
        sys.exit("Set JAVA_HOME to a JDK 25 first.")
    return f"{JAVA_HOME}/bin/java"


def check():
    """Exits with a message if the compiled code or the datasets are missing."""
    java()
    if not all(os.path.exists(f"{STAGE}/{k}/cp.txt") for k in ("jmh", "net")):
        sys.exit("The benchmarks are not compiled. Run scripts/build.sh first.")
    if not os.path.isdir(f"{DATA}/prefixes"):
        sys.exit("The datasets are missing. Run scripts/fetch-data.sh first.")


if __name__ == "__main__":
    check()
    for name in ("ROOT", "BENCHMARKS", "STAGE", "DATA", "BENCH_WORK", "RESULTS", "RUN", "JAVA_HOME", "JMH_CPUS"):
        print(f"{name}={shlex.quote(globals()[name])}")
