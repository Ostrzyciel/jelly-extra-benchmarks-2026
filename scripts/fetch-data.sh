#!/usr/bin/env bash
# Downloads the 13 datasets of RiverBench 3.0.0 (about 420 MB) and checks them.
set -euo pipefail
cd "$(dirname "$0")/../benchmarks"
sbt jmh/riverbenchFetch
sbt shutdown
cd jmh/data/riverbench
sha256sum --check --quiet ../../../riverbench.sha256
echo "All files are correct."
