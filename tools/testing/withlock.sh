#!/bin/bash
# usage: withlock.sh <who> <command...>   One build or game at a time on this computer, first come, first served.
L=/tmp/npcdbc-test.lock; Q="$L.queue"; who=$1; shift; mkdir -p "$Q"
T="$(date +%s%N)-$$"; echo "$who $*" > "$Q/$T"; trap 'rm -f "$Q/$T"' EXIT; trap 'exit 1' INT TERM
mine() { for f in $(ls "$Q"); do [ "$f" = "$T" ] && return 0; kill -0 "${f#*-}" 2>/dev/null && return 1; rm -f "$Q/$f"; done; return 0; }
# A holder that was killed never releases the lock.
stale() { if p=$(cat "$L/pid" 2>/dev/null); then kill -0 "$p" 2>/dev/null && return; else [ -n "$(find "$L" -maxdepth 0 -mmin +1 2>/dev/null)" ] || return; fi; rm -f "$L/pid" "$L/owner"; rmdir "$L"; }
until mine && mkdir "$L" 2>/dev/null; do mine && stale; sleep 2; done
echo $$ > "$L/pid"
rm -f "$Q/$T"; echo "$who $(date +%T) $*" > "$L/owner"; trap 'rm -f "$L/pid" "$L/owner"; rmdir "$L"' EXIT
"$@"
