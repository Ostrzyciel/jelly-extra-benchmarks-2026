#!/usr/bin/env bash
# Measures the sizes of the messages in every format (block D), and saves them in sizes/sizes.csv in the
# results folder. PARALLEL is the number of datasets processed at the same time (6 by default), each with
# up to 12 GB of memory. Do not run it during measurements.
set -euo pipefail
source "$(dirname "$0")/env.sh"
D=$RESULTS/sizes; mkdir -p "$D/parts"
export JAVA D CP="$(cat "$STAGE/jmh/cp.txt")"
printf '%s\n' $TRIPLES $QUADS | xargs -P "${PARALLEL:-6}" -I{} bash -c \
  '"$JAVA" -Xmx12g -cp "$CP" eu.neverblink.jelly.jmh.messages.MessageSizeReport "$D/parts/{}.csv" {} > "$D/parts/{}.log" 2>&1 || { echo "FAILED {}, see $D/parts/{}.log"; exit 1; }'
first=1
for d in $TRIPLES $QUADS; do
  if [ $first = 1 ]; then cat "$D/parts/$d.csv"; first=0; else tail -n +2 "$D/parts/$d.csv"; fi
done > "$D/sizes.csv.tmp"
mv "$D/sizes.csv.tmp" "$D/sizes.csv"
echo "$(($(wc -l < "$D/sizes.csv") - 1)) rows, $(tail -n +2 "$D/sizes.csv" | cut -d, -f1 | sort -u | wc -l) datasets"
