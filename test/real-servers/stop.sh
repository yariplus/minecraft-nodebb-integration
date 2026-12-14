#!/bin/bash
# Shows the forum web chat a real server received, then stops it.
#
#   stop.sh <name>
. "$(dirname "$0")/lib.sh"

name=$1; [[ -n $name ]] || die "usage: stop.sh <name>"
log=$(log_file "$name"); pidfile=$SERVERS/$name.pid
grep "\[WEB\]" "$log" | cut -c1-150 | sed 's/^/web chat: /'
rcon "$name" stop > /dev/null
pid=$(cat "$pidfile" 2>/dev/null)
if [[ -n $pid ]] && timeout 120 bash -c "while kill -0 $pid 2>/dev/null; do sleep 1; done"; then echo stopped; rm -f "$pidfile"
else echo "still running (pid $pid)"; exit 1; fi
