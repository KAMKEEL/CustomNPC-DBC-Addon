#!/bin/bash
# usage: withlock.sh <who> <command...>   Waits for its turn in the queue (queue.sh), then runs the command.
# NPCDBC_MAXRUN is the longest a run may take, NPCDBC_MAXWAIT the longest it waits, both in seconds.
# NPCDBC_MAXRUN=0 sets no limit on the run.
. "$(dirname "${BASH_SOURCE[0]}")/queue.sh"
who=$1; shift; mkdir -p "$Q"
root="${NPCDBC_ROOT:-$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)}"
command -v cygpath > /dev/null && root=$(cygpath -m "$root")
T="$(date +%s%N)-$$"; echo "$who since $(date +%T), $root" > "$Q/$T"
trap 'rm -f "$Q/$T"' EXIT; trap 'exit 1' INT TERM
deadline=$((SECONDS + ${NPCDBC_MAXWAIT:-10800})); told=
until [ "$(waiters | head -n 1)" = "$T" ] && mkdir "$L" 2>/dev/null; do
    [ "$(waiters | head -n 1)" = "$T" ] && stale
    [ -n "$told" ] || { told=1; echo "Waiting for the queue: $(cat "$L/owner" 2>/dev/null)"; }
    [ $SECONDS -lt $deadline ] || { echo "Gave up waiting for the queue, held by: $(cat "$L/owner" 2>/dev/null)"; exit 75; }
    sleep 2
done
echo $$ > "$L/pid"; echo "$root" > "$L/root"; echo "$who since $(date +%T), $root" > "$L/owner"
rm -f "$Q/$T"; child=
trap '[ -z "$child" ] || ! kill -0 $child 2>/dev/null || killtree $child; sweep "$root"; release' EXIT
[ -z "$told" ] || echo "Our turn, after $SECONDS s"
export NPCDBC_LOCKED=1
"$@" &
child=$!; echo $child > "$L/child"
max=${NPCDBC_MAXRUN:-2700}; end=$((SECONDS + max))
while kill -0 $child 2>/dev/null; do
    if [ $max -gt 0 ] && [ $SECONDS -ge $end ]; then
        echo "Stopped: the run took longer than $max s"
        killtree $child; exit 124
    fi
    sleep 1
done
wait $child
