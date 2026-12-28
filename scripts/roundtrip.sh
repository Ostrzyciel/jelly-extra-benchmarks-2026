#!/usr/bin/env bash
# Writes and reads every dataset with every method in memory, and compares the messages.
# The output is saved in roundtrip/messages.txt in the results folder. To check only some methods, use
# e.g. -m jena-nt,jena-ttl.
set -euo pipefail
source "$(dirname "$0")/env.sh"
mkdir -p "$RESULTS/roundtrip"
out=$RESULTS/roundtrip/messages.txt
status=0
taskset -c "$JMH_CPUS" "$JAVA" -Xmx16g -cp "$(cat "$STAGE/jmh/cp.txt")" \
  eu.neverblink.jelly.jmh.messages.MessageRoundTripCheck "$@" $TRIPLES $QUADS > "$out.tmp" 2> "$out.log" || status=$?
mv "$out.tmp" "$out"
tail -1 "$out"
[ $status = 0 ] || { echo "failed, see $out and $out.log" >&2; exit $status; }
