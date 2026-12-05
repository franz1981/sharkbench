#!/bin/bash
# bodies/ws-<size>.json: {"id":1,"name":"abc" padded with spaces to <size> bytes, ending with }
cd "$(dirname "$0")" && mkdir -p bodies
for s in 22 3304 8597 65536 100000 200000; do
  { printf '{"id":1,"name":"abc"'; printf '%*s' $((s - 21)) ''; printf '}'; } > bodies/ws-$s.json
done
