#!/bin/bash
# The queue for builds that start the game: one at a time on a computer, first come, first served.
# usage: queue.sh status
# Sourced by withlock.sh.
L="${NPCDBC_LOCK:-/tmp/npcdbc-test.lock}"; Q="$L.queue"

# Whether a file of the queue is from before the computer started, so the process ids in it mean nothing any more.
before_boot() { [ $(($(date +%s) - $(stat -c %Y "$1" 2>/dev/null || date +%s))) -gt "$(cut -d. -f1 /proc/uptime)" ]; }

# A process and everything it started, children first.
tree() {
    local c
    for c in $(grep -lx "$1" /proc/[0-9]*/ppid 2>/dev/null); do c=${c#/proc/}; tree "${c%/ppid}"; done
    echo "$1"
}

killtree() {
    local p
    p=$(tree "$1")
    kill $p 2>/dev/null; sleep 2; kill -9 $p 2>/dev/null
}

# Removes the waiters whose process is gone and lists the others, first in line first.
waiters() {
    local f
    for f in $(ls "$Q" 2>/dev/null); do
        if kill -0 "${f##*-}" 2>/dev/null && ! before_boot "$Q/$f"; then echo "$f"; else rm -f "$Q/$f"; fi
    done
}

# Stops the games that a test run of the given checkout left behind. Only test games carry these properties, so a game
# somebody is playing is never touched.
sweep() {
    [ -n "$1" ] && command -v powershell.exe > /dev/null || return 0
    SWEEP_ROOT="$1" powershell.exe -NoProfile -Command '
        $root = "*" + $env:SWEEP_ROOT + "/*"
        Get-CimInstance Win32_Process -Filter "Name like '\''java%'\''" | Where-Object {
            $c = "$($_.CommandLine)".Replace("\", "/")
            ($c -like "*-Dnpcdbc.fixtures=*" -or $c -like "*-Dnpcdbc.testrun=*") -and $c -like $root
        } | ForEach-Object { "Stopping a game left behind by a test run, process $($_.ProcessId)"; Stop-Process -Id $_.ProcessId -Force }' < /dev/null
}

release() { rm -f "$L/pid" "$L/child" "$L/owner" "$L/root"; rmdir "$L" 2>/dev/null; }

# A holder that was killed never releases the lock.
stale() {
    local p
    if p=$(cat "$L/pid" 2>/dev/null); then
        if before_boot "$L/pid"; then release; return; fi
        kill -0 "$p" 2>/dev/null && return
    else
        [ -n "$(find "$L" -maxdepth 0 -mmin +1 2>/dev/null)" ] || return
    fi
    # The run of a holder that was killed goes on by itself.
    p=$(cat "$L/child" 2>/dev/null) && kill -0 "$p" 2>/dev/null && killtree "$p"
    sweep "$(cat "$L/root" 2>/dev/null)"
    release
}

if [ "${BASH_SOURCE[0]}" = "$0" ]; then
    [ "$1" = status ] || { echo "usage: queue.sh status"; exit 1; }
    mkdir -p "$Q"
    if p=$(cat "$L/pid" 2>/dev/null) && kill -0 "$p" 2>/dev/null; then echo "running: $(cat "$L/owner")"; else echo "running: nothing"; fi
    for f in $(waiters); do echo "waiting: $(cat "$Q/$f" 2>/dev/null)"; done
fi
