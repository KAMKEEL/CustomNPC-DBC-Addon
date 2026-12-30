#!/bin/bash
# usage: release.sh <name>   Builds the release jar and starts it in the obfuscated game, with CustomNPC+ on both sides,
# on neither, on the client only and on the server only (which must turn the client away), and on a server
# without our mod (which the client must turn away).
# Needs JAVA8 (java of a JDK 8) and CNPC_JAR (the published CustomNPC+ jar). Run combat.sh once before: it makes run/natives.
. "$(dirname "$0")/common.sh"
[ -x "$JAVA8" ] && [ -f "$CNPC_JAR" ] || { echo "Set JAVA8 and CNPC_JAR."; exit 1; }
name=${1:?give a name}
grep -qs '^eula=true' run/server/eula.txt || { echo "Accept Minecraft's EULA yourself: put eula=true into $ROOT/run/server/eula.txt"; exit 1; }
rm -rf "$REPORTS/obf/run-$name"-*
timeout 900 ./gradlew build > "$REPORTS/$name-build.log" 2>&1 || { echo "build failed"; tail -30 "$REPORTS/$name-build.log"; exit 1; }
./gradlew -I "$TOOLS/obfcp.init.gradle" obfCp > "$REPORTS/$name-classpath.log" 2>&1 || { tail -30 "$REPORTS/$name-classpath.log"; exit 1; }
jar=$(ls -t build/libs/*.jar | grep -v -- '-dev\|-sources\|-api' | head -1); cp "$jar" "$REPORTS/$name.jar"; echo "jar $jar $(git log --oneline -1)"
for mode in cnpc nocnpc clientcnpc servercnpc noaddon; do
    echo "== $mode"; "$PYTHON" "$TOOLS/obfgame.py" "$REPORTS/$name.jar" "$name-$mode" $mode 45
done
