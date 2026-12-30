#!/bin/bash
# usage: worldtest.sh <name>   One copy of the base world with, without and again with CustomNPC+ (fixtures mode start).
. "$(dirname "$0")/common.sh"
out="$REPORTS/${1:?give a name}"; rm -rf "$out"; mkdir -p "$out"
"$PYTHON" "$TOOLS/worlds.py" "$ROOT" || exit 1
for r in 1-with 2-without 3-with; do
    x=""; [ $r = 2-without ] && x=-PwithoutCNPC; rm -f run/fixture-reports/s_base-start.txt
    timeout 600 ./gradlew runClient $x -Pfixtures=start:s_base $PLAYER > "$out/$r.log" 2>&1; echo "== $r exit $?"
    cp run/fixture-reports/s_base-start.txt "$out/$r.txt" || { echo "$r wrote no report, see $out/$r.log"; exit 1; }
    (cd run/saves/s_base && find customnpcs -type f | sort | xargs sha1sum) > "$out/$r.files"
    grep ERROR "$out/$r.txt" | cut -c1-200; tail -1 "$out/$r.txt"
done
for r in 2-without 3-with; do
    echo "== 1-with against $r"
    for k in ITEM DATA; do echo "$k differences:"; diff <(grep ^$k "$out/1-with.txt") <(grep ^$k "$out/$r.txt") | grep '^[<>]' | cut -c1-200 | head -40; done
    echo "customnpcs files:"; diff "$out/1-with.files" "$out/$r.files" | grep '^[<>]' | head
done
