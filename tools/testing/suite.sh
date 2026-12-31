#!/bin/bash
# usage: suite.sh <name> [gradle args]   Unit tests, the 1.2.1 worlds, the Crystal screen and a dedicated server.
. "$(dirname "$0")/common.sh"
name=${1:?give a name}; shift; out="$REPORTS/$name"; rm -rf "$out"; mkdir -p "$out"; rm -rf run/fixture-reports run/server/fixture-reports
"$PYTHON" "$TOOLS/worlds.py" "$ROOT" || exit 1
worlds=""; for n in base bad_values broken_maps duplicate_ids lost_stacks missing_files renamed_form; do worlds="$worlds,reload:s_$n"; done
timeout 900 ./gradlew test runClient "$@" -Pfixtures="datreload:s_dat_player$worlds,resave:s_resave,stack:s_stack,screen:s_screen" $PLAYER > "$out/single.log" 2>&1; echo "single exit $?"
cp run/fixture-reports/*.txt "$out/"
prepare_server
run_server 560 ./gradlew runServer "$@" -Pfixtures=dedicated > "$out/server.log" 2>&1 &
wait_for_server_task "$out/server.log" || { wait; exit 1; }
timeout 400 ./gradlew runClient "$@" -Pfixtures=join:25577 $PLAYER > "$out/join.log" 2>&1; echo "join exit $?"; wait; rm -f run/server/fixture-reports/ended
cp run/fixture-reports/25577-join.txt run/server/fixture-reports/dedicated.txt "$out/"
"$PYTHON" "$TOOLS/summary.py" "$out" "$ROOT"
