#!/bin/bash
# Tests a running real server: a bot player chats, uses /say, /link, /nodebb
# and a scoreboard, then the forum is checked for what arrived. Where the bot
# cannot join that Minecraft version, the console does what it can instead.
#
#   check.sh <name> [sid]
#
# sid is the server's id on the forum, 0 by default. Set NODEBB_DIR to the
# forum's folder to check scoreboards too.
. "$(dirname "$0")/lib.sh"

name=$1 sid=${2:-0}; [[ -n $name ]] || die "usage: check.sh <name> [sid]"
mc=$(server_mc "$name"); log=$(log_file "$name")
tag=$(date +%s) score=$((RANDOM % 900 + 100))
[[ -d $HERE/bot/node_modules ]] || die "Install the bot first: (cd $HERE/bot && npm install)"

node "$HERE/bot/bot.js" "$(property "$name" server-port)" "$mc" "$tag" "$score" 2>/dev/null \
  | grep -E "joined|open_url|Forum Name|Set \[|kicked|^error|left|cannot join" | cut -c1-160
if [[ ${PIPESTATUS[0]} == 3 ]]; then
  echo "Testing from the console instead: chat, /link and the scoreboard are untested."
  rcon "$name" say test-say "$tag" > /dev/null
  rcon "$name" nodebb name
  sleep 65
  node "$HERE/bot/forum.js" "$FORUM_URL" "$sid" "$tag"
  result=$?
else
  sleep 2
  node "$HERE/bot/forum.js" "$FORUM_URL" "$sid" "$tag" "$score"
  result=$?
  echo "joins and quits the forum refused for an offline-mode player: $(grep -cE '(join|quit) callback received with error' "$log")"
fi
echo "errors from the mod in the log: $(grep -cE 'at [^ ]*com\.radiofreederp|NodeBB Integration task failed' "$log")"
exit $result
