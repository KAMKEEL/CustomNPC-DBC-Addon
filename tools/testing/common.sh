# Sourced by the test scripts. Puts the script in the one-game-at-a-time queue and sets ROOT and REPORTS.
TOOLS="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$TOOLS/../.." && pwd)"
REPORTS="$ROOT/build/test-reports"
PYTHON="${PYTHON:-python}"
[ -f "$ROOT/.test-checkout" ] || { echo "The tests delete worlds under run/. Use a separate worktree and create the file .test-checkout in it."; exit 1; }
[ -n "$JAVA_HOME" ] || { echo "Set JAVA_HOME to the JDK that runs Gradle (25)."; exit 1; }
[ -n "$NPCDBC_LOCKED" ] || exec bash "$TOOLS/withlock.sh" "${NPCDBC_WHO:+$NPCDBC_WHO }$(basename "$0")" bash "$0" "$@"
cd "$ROOT" || exit 1
mkdir -p "$REPORTS"
OFFLINE=55aa1ede-1517-348f-a14e-160da783ec73
SERVER=92d74dda-76fe-332c-b669-d0daddfb7952
PLAYER=-PdevelopmentEnvironmentUserName=FixturePlayer

# A dedicated server in run/server holding a fresh copy of the base world.
prepare_server() {
    local d=run/server
    grep -qs '^eula=true' $d/eula.txt || { echo "Accept Minecraft's EULA yourself: put eula=true into $ROOT/$d/eula.txt"; exit 1; }
    printf 'online-mode=false\nserver-port=25577\nlevel-name=world\nmax-tick-time=-1\n' > $d/server.properties
    rm -rf $d/world $d/w $d/fixture-reports
    rm -f $d/config/CustomNpcPlus/dbc/general.cfg
    "$PYTHON" -I "$TOOLS/preparedserver.py" src/test/resources/fixtures/1.2.1/base.zip $d $OFFLINE $SERVER > /dev/null || exit 1
    mv $d/world $d/w && mv $d/w/base $d/world && rmdir $d/w
    sed -i "s/$OFFLINE/$SERVER/g" $d/world/customnpcs/playerdata/*.json
}

# Until Gradle has built everything and runs the server, a second Gradle would build the same files at once. The client
# itself waits for the server to be ready.
wait_for_server_task() {
    for i in $(seq 1 180); do
        grep -q '> Task :runServer' "$1" 2>/dev/null && return
        grep -qE 'BUILD (SUCCESSFUL|FAILED)' "$1" 2>/dev/null && break
        sleep 2
    done
    echo "The server did not start, see $1"; return 1
}

# Runs the dedicated server, and says when it has ended, so that a client still waiting for it gives up.
run_server() {
    timeout "$@"
    mkdir -p run/server/fixture-reports; touch run/server/fixture-reports/ended
}
