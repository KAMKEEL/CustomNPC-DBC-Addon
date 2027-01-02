#!/bin/bash
# usage: run.sh [--no-limit] <who> <fixtures> [gradle args]   One client run of the given fixtures, in the queue, on fresh worlds.
#   run.sh PLAN-6-A formplay:s_combat -PwithoutCNPC
# --no-limit is for a game somebody plays, such as editor:<world>: it stays open, and holds the queue, until they close it.
[ "$1" != --no-limit ] || { export NPCDBC_MAXRUN=0; shift; }
[ $# -ge 2 ] || { echo "usage: run.sh [--no-limit] <who> <fixtures> [gradle args]"; exit 1; }
[ -n "$NPCDBC_LOCKED" ] || export NPCDBC_WHO="$1"
. "$(dirname "$0")/common.sh"
fixtures=$2; shift 2
"$PYTHON" "$TOOLS/worlds.py" "$ROOT" || exit 1
rm -rf run/fixture-reports
limit=900; [ "$NPCDBC_MAXRUN" != 0 ] || limit=0
timeout $limit ./gradlew runClient "-Pfixtures=$fixtures" "$@" $PLAYER > build/run.log 2>&1; status=$?
grep -hE 'ERROR|STALL|^DONE' run/fixture-reports/*.txt || echo "No report, see build/run.log"
echo "exit $status, reports in run/fixture-reports, log in build/run.log"
exit $status
