#!/bin/sh
# Lab 13 load test — variant 8: delay 500 ms · Tomcat pool 20 · concurrency 200.
# Requires `hey` (go install github.com/rakyll/hey@latest) or edit LOAD to use oha.
# usage: scripts/loadtest.sh <url> [requests]
URL=$1
N=${2:-2000}
C=${C:-200}
echo "### $URL  (warm-up: 500 requests, c=50 — discarded)"
hey -n 500 -c 50 -t 60 "$URL" > /dev/null
echo "### $URL  measured: n=$N c=$C"
hey -n "$N" -c "$C" -t 60 "$URL" | grep -E "Requests/sec|Slowest|Fastest|50% in|90% in|99% in|\[[0-9]+\]|Error distribution|^\s+\[[0-9]+\]"
echo "### thread of one response:"
curl -s "$URL"; echo
