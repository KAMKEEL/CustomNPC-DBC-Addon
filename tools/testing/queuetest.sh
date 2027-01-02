#!/bin/bash
# usage: queuetest.sh   Checks the queue with commands that only sleep, on a lock of its own.
T="$(cd "$(dirname "$0")" && pwd)"; d=$(mktemp -d); export NPCDBC_LOCK="$d/lock"; log="$d/log"; failed=0
run() { bash "$T/withlock.sh" "$1" bash -c "echo start $1 >> '$log'; sleep $2; echo end $1 >> '$log'" > "$d/$1.out" 2>&1; }
check() { if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: expected '$3', got '$2'"; failed=1; fi; }
steps() { tr '\n' ' ' < "$log"; : > "$log"; }

run a 3 & sleep 1; run b 1 & sleep 1; run c 1 & wait
check "in the order they came, one at a time" "$(steps)" "start a end a start b end b start c end c "

run a 4 & sleep 1; run b 1 & b=$!; sleep 1; run c 1 & sleep 1
kill -9 "$(cut -d- -f2 <<< "$(ls "$NPCDBC_LOCK.queue" | head -n 1)")"; wait
check "a killed waiter is skipped" "$(steps)" "start a end a start c end c "

run a 30 & sleep 2; run b 1 & sleep 1
kill -9 "$(cat "$NPCDBC_LOCK/pid")"; wait
check "a killed holder is taken over, and its run stopped" "$(steps)" "start a start b end b "

NPCDBC_MAXRUN=2 run a 20; check "a run over its time is stopped" "$? $(steps)" "124 start a "
NPCDBC_MAXRUN=0 run a 3; check "a run without a limit finishes" "$? $(steps)" "0 start a end a "
run a 4 & sleep 1; NPCDBC_MAXWAIT=1 run b 1; check "a wait over its time gives up" "$?" 75; wait; : > "$log"
bash "$T/withlock.sh" x bash -c '[ "$NPCDBC_LOCKED" = 1 ]'; check "a run knows it is in the queue" "$?" 0
check "nothing is left in the queue" "$(bash "$T/queue.sh" status)" "running: nothing"
rm -rf "$d"; exit $failed
