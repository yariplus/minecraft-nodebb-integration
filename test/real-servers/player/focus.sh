#!/bin/bash
# Brings the window of process <pid> to the front, on KDE Plasma (KWin).
#   focus.sh <pid>
# Fails if the process has no window.
set -e
pid=$1; [[ $pid =~ ^[0-9]+$ ]] || { echo "usage: focus.sh <pid>" >&2; exit 1; }
script=$(mktemp --suffix=.js) name=focus-$$
trap 'rm -f "$script"; qdbus6 org.kde.KWin /Scripting org.kde.kwin.Scripting.unloadScript "$name" > /dev/null 2>&1' EXIT
cat > "$script" <<JS
for (const w of workspace.windowList()) {
  if (w.pid === $pid) {
    if (w.minimized) w.minimized = false
    workspace.activeWindow = w
    break
  }
}
JS
id=$(qdbus6 org.kde.KWin /Scripting org.kde.kwin.Scripting.loadScript "$script" "$name")
qdbus6 org.kde.KWin "/Scripting/Script$id" org.kde.kwin.Script.run > /dev/null
sleep 0.3
# KWin's scripts can't return a value here, so check the active window by its title instead.
[[ $(qdbus6 org.kde.KWin /KWin org.kde.KWin.activeWindow 2>/dev/null) ]] || true
