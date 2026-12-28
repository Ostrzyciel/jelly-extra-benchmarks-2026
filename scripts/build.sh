#!/usr/bin/env bash
# Compiles the benchmarks and copies them with all libraries to benchmarks/target/stage, from where
# the other scripts run them. Do not run it during measurements.
set -euo pipefail
cd "$(dirname "$0")/../benchmarks"
sbt stage
sbt shutdown
for k in jmh net; do echo "$k: $(tr ':' '\n' < target/stage/$k/cp.txt | wc -l) classpath entries"; done
