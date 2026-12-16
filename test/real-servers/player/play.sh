#!/bin/bash
# Tests a real server with a real Minecraft client, for the versions the bot
# can't join. Starts the server, launches a Prism Launcher instance that joins
# it, types chat and commands into the game, and acts on the forum as a test
# user. Then checks the forum, the game's log and the server's log.
#
#   play.sh <server name> <Prism instance id> [sid]
#
# such as `play.sh fabric-26.3 NodeBB-Test-26.3`. The server is one set up in
# run/real (see ../README.md), in online mode. The instance plays as Prism's
# active account, which is made an operator. sid is the server's id on the
# forum, 0 by default.
#
# The keyboard is taken over while it runs: the game window is brought to the
# front and typed into through a virtual keyboard. Needs KDE Plasma (KWin),
# write access to /dev/uinput, python-evdev and a US keyboard layout.
#
# FORUM_USER and FORUM_PASSWORD are a forum user for linking and web chat, read
# from player/.forum-account if not set. NODEBB_DIR is the forum's folder.
. "$(dirname "$0")/../lib.sh"
P=$HERE/player

name=$1 instance=$2 sid=${3:-0}
[[ -n $name && -n $instance ]] || die "usage: play.sh <server name> <Prism instance id> [sid]"
[[ -n $NODEBB_DIR ]] || die "Set NODEBB_DIR to the forum's folder."
if [[ -z $FORUM_USER && -f $P/.forum-account ]]; then set -a; . "$P/.forum-account"; set +a; fi
[[ -n $FORUM_USER && -n $FORUM_PASSWORD ]] || die "Set FORUM_USER and FORUM_PASSWORD, or write them to $P/.forum-account."
export FORUM_URL NODEBB_DIR FORUM_USER FORUM_PASSWORD

prism=${PRISM_DIR:-$HOME/.local/share/PrismLauncher}
game=$prism/instances/$instance/minecraft
[[ -d $prism/instances/$instance ]] || die "No Prism instance $instance in $prism/instances"
[[ $(property "$name" online-mode) == true ]] || die "$name must be in online mode, so that the forum takes the player's join."

log=$(log_file "$name") tag=$(date +%s) score=$((RANDOM % 900 + 100))
results=()
pass() { results+=("$([[ $1 == 0 ]] && echo PASS || echo FAIL) $2"); }

# The game must keep running when its window loses focus, or the pause menu
# swallows the keys.
mkdir -p "$game"
touch "$game/options.txt"
grep -q '^pauseOnLostFocus:' "$game/options.txt" \
  && sed -i 's/^pauseOnLostFocus:.*/pauseOnLostFocus:false/' "$game/options.txt" \
  || echo 'pauseOnLostFocus:false' >> "$game/options.txt"

launcher=
# Prism's launcher stays open after the game closes: close it too.
trap '[[ -n $launcher ]] && kill "$launcher" 2> /dev/null; "$HERE/stop.sh" "$name" > /dev/null' EXIT
"$HERE/start.sh" "$name" || die "The server didn't connect to the forum."

echo "Launching $instance"
prismlauncher --launch "$instance" --server "localhost:$(property "$name" server-port)" > /dev/null 2>&1 &
launcher=$!
# Prism may download the game first.
timeout 600 bash -c "until grep -q 'joined the game' '$log'; do sleep 2; done" || die "No player joined."
player=$(grep 'joined the game' "$log" | tail -1 | sed -E 's/.* ([A-Za-z0-9_]{2,16}) joined the game.*/\1/')
id=$(grep "UUID of player $player is" "$log" | tail -1 | grep -oE '[0-9a-f-]{36}$' | tr -d -)
client=$(pgrep -f -- "instances/$instance/" | head -1)
[[ -n $client && -n $id ]] || die "Can't find the game's process or the player's id."
echo "$player ($id) joined, game pid $client"
rcon "$name" op "$player" > /dev/null
sleep 3

gamelog=$game/logs/latest.log
start=$(wc -l < "$gamelog")
in_game() { "$P/focus.sh" "$client" && python3 -I "$P/type.py" chat "$*"; sleep 1.5; }
in_game "test-chat $tag"
in_game "/say test-say $tag"
in_game "/scoreboard objectives add testobj dummy"
in_game "/scoreboard players set $player testobj $score"
expect=$(node "$P/link-expect.js" "$id")
in_game "/link"

# /link: the link must be in chat, and link the player to the test user. A
# player who is linked, on a forum that doesn't let players be shared, is told
# to unlink first and gets no link.
url=$(tail -n +$((start + 1)) "$gamelog" | grep -oE 'https?://[^ ]*/m/link/[^ ]+' | tail -1)
if [[ $expect == unlink-first ]]; then
  told=$(tail -n +$((start + 1)) "$gamelog" | grep -c 'unlink it on the forum first')
  pass $([[ -z $url && $told -gt 0 ]]; echo $?) "/link said to unlink first, with no link (shared players are off): link ${url:-none}"
else
  pass $([[ -n $url ]]; echo $?) "/link showed a link: ${url:-none}"
fi
if [[ -n $url && $expect == link ]]; then
  if node "$P/forum-user.js" linked "$id" > /dev/null; then had=1; else had=; fi
  node "$P/forum-user.js" link "$url" > /dev/null
  node "$P/forum-user.js" linked "$id" > /dev/null; pass $? "the link linked $player to $FORUM_USER"
  [[ $had ]] || node "$P/forum-user.js" unlink "$id" > /dev/null
fi

# Web chat: sent from the forum, shown in game.
node "$P/forum-user.js" webchat "$sid" "test-web $tag" > /dev/null
sleep 3
tail -n +$((start + 1)) "$gamelog" | grep -q "\[WEB\].*test-web $tag"; pass $? "forum web chat showed in game"

# The join: the forum lists the player while they're on.
online() { curl -sf "${FORUM_URL}api/minecraft-integration/server/$sid" | node -e '
  let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const d=JSON.parse(s).data;process.exit((d.players||[]).some(p=>p.id===process.argv[1])?0:1)})' "$id"; }
online; pass $? "the forum lists $player as online"

echo "Waiting for the next status, for the scoreboard"
sleep 65
node "$HERE/bot/forum.js" "$FORUM_URL" "$sid" "$tag" "$score"; forum=$?

# The quit: closing the game drops the player, and the forum stops listing them.
kill "$client"
timeout 30 bash -c "until grep -qE '$player (left the game|lost connection)' '$log'; do sleep 1; done"
sleep 3
! online; pass $? "the forum dropped $player after they quit"

printf '%s\n' "${results[@]}"
echo "errors from the mod in the server log: $(grep -cE 'at [^ ]*com\.radiofreederp|NodeBB Integration task failed' "$log")"
[[ $forum == 0 ]] && ! printf '%s\n' "${results[@]}" | grep -q '^FAIL'
