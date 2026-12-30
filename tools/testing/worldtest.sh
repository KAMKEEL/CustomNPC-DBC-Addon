#!/bin/bash
# usage: worldtest.sh <name>   One copy of the base world with, without and again with CustomNPC+ (fixtures mode start).
# The last run also gets files of 2.0 in npcdbc/, one of them damaged, which it must report and leave as they are.
. "$(dirname "$0")/common.sh"
out="$REPORTS/${1:?give a name}"; rm -rf "$out"; mkdir -p "$out"
"$PYTHON" "$TOOLS/worlds.py" "$ROOT" || exit 1
new=run/saves/s_base/npcdbc/records
for r in 1-with 2-without 3-with; do
    x=""; [ $r = 2-without ] && x=-PwithoutCNPC; rm -f run/fixture-reports/s_base-start.txt
    if [ $r = 3-with ]; then
        mkdir -p $new
        echo '{"format":1,"id":"11111111-1111-1111-1111-111111111111","kind":"form","key":"npcdbc:custom/test","fields":{}}' > $new/test.json
        echo '{"format":1,' > $new/broken.json
        (cd run/saves/s_base && find npcdbc -type f | sort | xargs sha1sum) > "$out/npcdbc.before"
    fi
    timeout 600 ./gradlew runClient $x -Pfixtures=start:s_base $PLAYER > "$out/$r.log" 2>&1; echo "== $r exit $?"
    cp run/fixture-reports/s_base-start.txt "$out/$r.txt" || { echo "$r wrote no report, see $out/$r.log"; exit 1; }
    (cd run/saves/s_base && find customnpcs playerdata level.dat -type f | sort | xargs sha1sum) > "$out/$r.files"
    grep ERROR "$out/$r.txt" | cut -c1-200; tail -1 "$out/$r.txt"
done
for r in 2-without 3-with; do
    echo "== 1-with against $r"
    for k in ITEM DATA; do echo "$k differences:"; diff <(grep ^$k "$out/1-with.txt") <(grep ^$k "$out/$r.txt") | grep '^[<>]' | cut -c1-200 | head -40; done
    echo "customnpcs, player and level files:"; diff "$out/1-with.files" "$out/$r.files" | grep '^[<>]' | head
done
(cd run/saves/s_base && find npcdbc -type f | sort | xargs sha1sum) > "$out/npcdbc.after"
echo "== npcdbc files changed by the last run:"; diff "$out/npcdbc.before" "$out/npcdbc.after"
echo "== damaged files reported by the last run (expected: broken.json):"; grep -o 'Not loaded.*' "$out/3-with.log" | cut -c1-200
