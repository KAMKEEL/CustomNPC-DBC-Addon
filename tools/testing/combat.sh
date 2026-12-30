#!/bin/bash
# usage: combat.sh <name>   Fixtures mode combat in a fresh world.
. "$(dirname "$0")/common.sh"
out="$REPORTS/${1:?give a name}"; rm -rf "$out"; mkdir -p "$out"; rm -f run/fixture-reports/s_combat-combat.txt
"$PYTHON" "$TOOLS/worlds.py" "$ROOT" || exit 1
timeout 900 ./gradlew runClient -Pfixtures=combat:s_combat $PLAYER > "$out/combat.log" 2>&1; echo "exit $?"
cp run/fixture-reports/s_combat-combat.txt "$out/" && tail -1 "$out/s_combat-combat.txt"
