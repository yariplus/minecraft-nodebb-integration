# Shared by the real-server scripts. Sourced, not run.

REPO=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
HERE=$REPO/test/real-servers
SERVERS=$REPO/run/real
CACHE=$SERVERS/.cache
FORUM_URL=${FORUM_URL:-http://localhost:4567/}

die() { echo "$*" >&2; exit 1; }

# A server's name is <loader>-<minecraft version>, such as quilt-1.20.1.
server_dir() { echo "$SERVERS/$1"; }
server_mc() { echo "${1#*-}"; }
server_loader() { echo "${1%%-*}"; }

# The Java a Minecraft version needs: 25 for 26.x, 21 from 1.20.5, else 17.
java_major() {
  case $1 in
    26.*) echo 25 ;;
    1.20.[5-6]|1.21*) echo 21 ;;
    *) echo 17 ;;
  esac
}

# JAVA_17, JAVA_21 or JAVA_25 if set, else a JDK Gradle or the system installed.
find_java() {
  local major=$1 var="JAVA_$1" j
  if [[ -n ${!var} ]]; then echo "${!var}"; return; fi
  for j in ~/.gradle/jdks/*-"$major"-*/bin/java /usr/lib/jvm/java-"$major"-*/bin/java /usr/lib/jvm/*-"$major"/bin/java; do
    [[ -x $j ]] && { echo "$j"; return; }
  done
  die "No Java $major found. Set JAVA_$major to its java binary."
}

# The module whose jar runs on a Minecraft version with Fabric or Quilt.
fabric_module() {
  case $1 in
    26.4) echo fabric-26.4 ;;
    26.[1-3]|26.[1-3].*) echo fabric-26.1 ;;
    1.21.11) echo fabric ;;
    1.21|1.21.1) echo fabric-1.21.1 ;;
    1.20|1.20.1) echo fabric-1.20.1 ;;
    *) die "No Fabric jar is built for Minecraft $1." ;;
  esac
}

module_jar() {
  local jar
  jar=$(ls "$REPO/$1"/build/libs/nodebb-integration-*.jar 2>/dev/null | grep -v -- '-dev\|-sources' | head -1)
  [[ -n $jar ]] || die "Build the mod first: ./gradlew :nodebb-integration-$1:build"
  echo "$jar"
}

property() { grep "^$2=" "$(server_dir "$1")/server.properties" | cut -d= -f2-; }

rcon() {
  local name=$1; shift
  node "$HERE/bot/rcon.js" "$(property "$name" rcon.port)" "$(property "$name" rcon.password)" "$@"
}

log_file() { echo "$SERVERS/$1.log"; }
