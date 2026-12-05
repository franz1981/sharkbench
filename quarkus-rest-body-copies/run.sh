#!/bin/bash
# usage: ./run.sh <label> <paths> <warmup> <n> <prof: 0|sizes> -- <java args...>
# Starts the app pinned to CPUs 2,3 (JDK 25, Serial, -Xmx512m), measures every body size, optionally takes an
# async-profiler alloc profile at one body size, then stops the app by pid (SIGTERM).
W=$(cd "$(dirname "$0")" && pwd); mkdir -p $W/out
J=${JAVA_HOME:?set JAVA_HOME to a JDK 25}; ASPROF=${ASPROF:-asprof}
label=$1; path=$2; warmup=$3; n=$4; prof=$5; shift 6
SIZES=${SIZES:-22 3304 8597 65536 100000 200000}
if ss -ltn | grep -q ':5001 '; then echo "port 5001 busy"; exit 1; fi
taskset -c 2,3 $J/bin/java -XX:+UseSerialGC -Xmx512m -XX:+UnlockDiagnosticVMOptions -XX:+DebugNonSafepoints "$@" > $W/out/$label.app.log 2>&1 &
app=$!
trap 'kill -TERM $app 2>/dev/null; wait $app 2>/dev/null' EXIT
for i in $(seq 100); do ss -ltn | grep -q ':5001 ' && break; sleep 0.2; done
ss -ltnp | grep ':5001 ' | grep -q "pid=$app," || { echo "app not listening"; tail -20 $W/out/$label.app.log; exit 1; }
$J/bin/jcmd $app VM.flags | tr ' ' '\n' | grep -E 'UseSerialGC|MaxHeapSize|UseCompressedOops' | tr '\n' ' '; echo
for p in $path; do
  files=""; for s in $SIZES; do files="$files $W/bodies/ws-$s.json"; done
  taskset -c 4 $J/bin/java -cp $W/probe Probe $app $label$p http://127.0.0.1:5001$p 5 $warmup $n 2 $files || exit 1
  if [ "$prof" != 0 ]; then
    for s in $prof; do
      o=$W/out/$label$(echo $p | tr / _)-$s.alloc.collapsed
      $ASPROF start -e alloc --alloc 1 -o collapsed --total $app > /dev/null
      taskset -c 5 h2load --h1 -c 1 -t 1 -n ${PROFN:-5000} -d $W/bodies/ws-$s.json -H 'content-type: application/json' http://127.0.0.1:5001$p | grep 'status codes'
      $ASPROF stop -o collapsed --total -f $o $app > /dev/null
      echo "profile: $o ($(wc -l < $o) stacks, ${PROFN:-5000} requests)"
    done
  fi
done
