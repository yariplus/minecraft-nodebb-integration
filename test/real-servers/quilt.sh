#!/bin/bash
# Tests the Fabric jars on Quilt servers: sets up, starts, checks and stops
# one Quilt server for each Minecraft version given, by default every one
# that both Quilt and the mod support.
#
#   FORUM_KEY=... quilt.sh --eula [version...]
#
# Uses Fabric API, as modern Quilt packs do; 1.20.1 is tested with Quilted
# Fabric API too, which its Quilt packs mostly use. Forum web chat can't be
# sent from here: send some from the forum's chat page while a server runs,
# and stop.sh shows whether it arrived.
set -o pipefail
cd "$(dirname "$0")"
[[ $1 == --eula ]] || { echo "Pass --eula to accept Minecraft's EULA (https://aka.ms/MinecraftEULA) for the test servers."; exit 1; }
shift
versions=("${@:-1.20.1 1.21.1 1.21.11 26.1 26.3}")
failed=()
for mc in ${versions[@]}; do
  for api in fabric-api $([[ $mc == 1.20.1 ]] && echo qfapi); do
    echo "===== Quilt $mc with $api"
    ./setup.sh quilt "$mc" $([[ $api == qfapi ]] && echo --qfapi) --eula | tail -3 || { failed+=("$mc/$api setup"); continue; }
    if ./start.sh "quilt-$mc"; then ./check.sh "quilt-$mc" || failed+=("$mc/$api"); else failed+=("$mc/$api start"); fi
    ./stop.sh "quilt-$mc"
  done
done
echo "===== ${#failed[@]} failed ${failed[*]}"
[[ ${#failed[@]} == 0 ]]
