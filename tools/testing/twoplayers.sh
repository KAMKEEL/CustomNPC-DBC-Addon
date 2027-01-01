#!/bin/bash
# usage: twoplayers.sh <name>   A dedicated server and two clients, before and after a restart of the server
# (fixtures mode multi). Ends with PASS or FAIL, which is also the exit status.
. "$(dirname "$0")/common.sh"
out="$REPORTS/${1:?give a name}"; rm -rf "$out"; mkdir -p "$out"
rm -rf run/fixture-reports run/client2/fixture-reports run/client2/screenshots run/screenshots/FixtureTwo_*
prepare_server
config=run/server/config/CustomNpcPlus/dbc/general.cfg
mkdir -p "$(dirname $config)" run/client2
printf 'content {\n    S:"Content System"=new\n}\n' > $config
# Other runs must not find it.
trap 'rm -f $config' EXIT
shared=run/server/fixture-reports

give_up() {
    mkdir -p $shared/multi; touch $shared/multi/abort
    echo "$1"; wait; echo FAIL; exit 1
}

# Starts a server in the background and waits until Gradle runs it.
server() {
    run_server 900 ./gradlew runServer "-Pfixtures=$1" > "$out/$1-server.log" 2>&1 &
    server_job=$!
    wait_for_server_task "$out/$1-server.log" || give_up "No server"
}

# usage: client <user> <directory>
client() {
    timeout 1500 ./gradlew runClient -Pfixtures=multi:25577 "-PdevelopmentEnvironmentUserName=$1" "-PrunClientWorkingDirectory=$2" > "$out/$1.log" 2>&1 &
    for i in $(seq 1 180); do
        grep -q '> Task :runClient' "$out/$1.log" && return
        grep -qE 'BUILD (SUCCESSFUL|FAILED)' "$out/$1.log" && break
        sleep 2
    done
    give_up "Client $1 did not start, see $out/$1.log"
}

passed() {
    tail -n 1 "$1" 2>/dev/null | grep -q '^DONE  0 errors'
}

finish_server() {
    wait $server_job
    cp $shared/$1.txt "$out/" 2>/dev/null
}

server multi
client FixturePlayer run
client FixtureTwo run/client2
finish_server multi
passed $shared/multi.txt || { cp run/screenshots/FixtureTwo_* run/client2/screenshots/* "$out/" 2>/dev/null; grep -hE '^ERROR|STALL' $shared/multi.txt; give_up "The first server's run failed"; }
server multi-restart
finish_server multi-restart
passed $shared/multi-restart.txt || { touch $shared/multi/abort; echo "The run after the restart failed"; }
# The clients close by themselves.
wait
cp run/client2/screenshots/*.png "$out/" 2>/dev/null
cp run/client2/fixture-reports/*.txt run/fixture-reports/*.txt "$out/" 2>/dev/null
grep -hE '^ERROR|STALL' "$out"/*.txt
if passed $shared/multi.txt && passed $shared/multi-restart.txt && passed run/fixture-reports/FixturePlayer-multi.txt \
    && passed run/client2/fixture-reports/FixtureTwo-multi.txt; then echo PASS; else echo FAIL; exit 1; fi
