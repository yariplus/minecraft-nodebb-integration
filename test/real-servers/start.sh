#!/bin/bash
# Starts a real server in the background and waits until the mod connects to the forum.
#
#   start.sh <name>     (a folder in run/real, such as quilt-1.20.1)
#
# Works for any server set up there: Fabric, Quilt, or a NeoForge or Forge
# server made with its installer. The log is run/real/<name>.log.
. "$(dirname "$0")/lib.sh"

name=$1; [[ -n $name ]] || die "usage: start.sh <name>"
dir=$(server_dir "$name"); log=$(log_file "$name")
[[ -d $dir ]] || die "No server at $dir"
java=$(find_java "$(java_major "$(server_mc "$name")")")
ss -ltn | grep -q ":$(property "$name" server-port) " && die "Port $(property "$name" server-port) is in use: stop the other server first."

cd "$dir"
if [[ -f quilt-server-launch.jar ]]; then cmd=("$java" -Xmx2G -jar quilt-server-launch.jar nogui)
elif [[ -f fabric-server-launch.jar ]]; then cmd=("$java" -Xmx2G -jar fabric-server-launch.jar nogui)
elif args=$(find libraries -name unix_args.txt 2>/dev/null | head -1) && [[ -n $args ]]; then cmd=("$java" @user_jvm_args.txt "@$args" nogui)
# Forge up to 1.16.5 installs a launcher jar instead.
elif launcher=$(ls forge-*.jar 2>/dev/null | grep -v installer | head -1) && [[ -n $launcher ]]; then cmd=("$java" -Xmx2G -jar "$launcher" nogui)
else die "Don't know how to start the server in $dir"; fi

setsid "${cmd[@]}" < /dev/null > "$log" 2>&1 &
echo $! > "$SERVERS/$name.pid"

# A crash also ends the process, which is checked too. Forge logs some harmless
# exceptions while it loads, so an exception alone is not a failure. Java's own
# errors, such as a missing main class, start their line with "Error: ".
pattern='Connected to the forum|Encountered an unexpected exception|Failed to start|Incompatible mods|Crashed!|requires version|^Error: '
timeout 900 bash -c "until grep -qE '$pattern' '$log' || ! kill -0 $! 2>/dev/null; do sleep 2; done"
grep -E "$pattern" "$log" | head -3 | cut -c1-200
grep -q "Connected to the forum" "$log"
