#!/bin/bash
# usage: servertest.sh <name>   Dedicated server and client without CustomNPC+ (fixtures mode start).
. "$(dirname "$0")/common.sh"
out="$REPORTS/${1:?give a name}"; rm -rf "$out"; mkdir -p "$out"; rm -f run/fixture-reports/25577-start.txt
prepare_server
run_server 500 ./gradlew runServer -PwithoutCNPC -Pfixtures=start > "$out/server.log" 2>&1 &
wait_for_server_task "$out/server.log" || { wait; exit 1; }
timeout 300 ./gradlew runClient -PwithoutCNPC -Pfixtures=start:25577 $PLAYER > "$out/join.log" 2>&1; echo "join exit $?"; wait; rm -f run/server/fixture-reports/ended
cp run/server/fixture-reports/start.txt "$out/server.txt"; cp run/fixture-reports/25577-start.txt "$out/client.txt"
tail -n 1 "$out/server.txt" "$out/client.txt"
