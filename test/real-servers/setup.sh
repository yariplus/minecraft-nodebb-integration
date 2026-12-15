#!/bin/bash
# Sets up a real server with this repo's mod, in run/real/<loader>-<version>.
#
#   setup.sh <fabric|quilt|forge|neoforge> <minecraft version> [--qfapi] --eula
#
# Downloads the loader's server launcher or installer and Minecraft, and for
# Fabric and Quilt the API mod (Fabric API, or Quilted Fabric API with
# --qfapi), and installs the mod jar built by its module. Forge and NeoForge
# are their newest builds for the version, or FORGE_VERSION if set (such as
# 47.4.29, or 21.1.200 for NeoForge). --eula accepts Minecraft's EULA (https://aka.ms/MinecraftEULA)
# for the server, which will not start without it.
#
# FORUM_URL (default http://localhost:4567/) and FORUM_KEY, the server's API
# key from the forum's admin page, are written to the mod's settings.
set -e
. "$(dirname "$0")/lib.sh"

loader=$1 mc=$2; shift 2 || die "usage: setup.sh <fabric|quilt|forge|neoforge> <minecraft version> [--qfapi] --eula"
api=fabric-api eula=
for arg; do
  case $arg in
    --qfapi) api=qsl ;;
    --eula) eula=true ;;
    *) die "unknown option $arg" ;;
  esac
done
[[ $eula ]] || die "Pass --eula to accept Minecraft's EULA (https://aka.ms/MinecraftEULA) for this server."
[[ -n $FORUM_KEY ]] || die "Set FORUM_KEY to the server's API key from the forum."

name=$loader-$mc
dir=$(server_dir "$name")
case $loader in
  forge) module=$(forge_module "$mc") ;;
  neoforge) module=$(neoforge_module "$mc") ;;
  *) module=$(fabric_module "$mc") ;;
esac
jar=$(module_jar "$module")
java=$(find_java "$(java_major "$mc")")
mkdir -p "$dir/mods" "$CACHE"
cd "$dir"

case $loader in
  fabric)
    meta=https://meta.fabricmc.net/v2/versions
    fl=$(curl -sf "$meta/loader" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s).find(v=>v.stable).version))')
    fi=$(curl -sf "$meta/installer" | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>console.log(JSON.parse(s).find(v=>v.stable).version))')
    echo "Fabric Loader $fl, installer $fi"
    curl -sfL -o fabric-server-launch.jar "$meta/loader/$mc/$fl/$fi/server/jar"
    ;;
  quilt)
    qi=$(curl -sf https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-installer/maven-metadata.xml | grep -oP '(?<=<release>)[^<]+')
    installer=$CACHE/quilt-installer-$qi.jar
    [[ -f $installer ]] || curl -sfL -o "$installer" "https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-installer/$qi/quilt-installer-$qi.jar"
    echo "Quilt installer $qi"
    "$java" -jar "$installer" install server "$mc" --download-server --install-dir="$dir" | tail -1
    ;;
  forge|neoforge)
    if [[ $loader == forge ]]; then
      group=net/minecraftforge/forge repo=https://maven.minecraftforge.net prefix="$mc-"
    elif [[ $mc == 1.20.1 ]]; then
      # NeoForge's only release for 1.20.1 kept Forge's name.
      group=net/neoforged/forge repo=https://maven.neoforged.net/releases prefix="$mc-"
    else
      # NeoForge numbers its builds after the version: 21.1.x is for 1.21.1, 26.1.x for 26.1.
      group=net/neoforged/neoforge repo=https://maven.neoforged.net/releases
      prefix=$(sed -E 's/^1\.//; s/^([0-9]+)$/\1.0/' <<< "$mc").
    fi
    v=${FORGE_VERSION:+$prefix$FORGE_VERSION}
    [[ -n $v ]] || v=$(curl -sf "$repo/$group/maven-metadata.xml" | grep -oP '(?<=<version>)[^<]+' | grep -F "$prefix" | grep -v -- '-beta\|-alpha\|-pre\|-rc' | sort -V | tail -1)
    [[ -n $v ]] || die "No $loader build for Minecraft $mc"
    installer=$CACHE/${group##*/}-$v-installer.jar
    [[ -f $installer ]] || curl -sfL -o "$installer" "$repo/$group/$v/${group##*/}-$v-installer.jar" || die "No installer for $loader $v"
    echo "${loader^} $v"
    [[ -d libraries ]] || "$java" -jar "$installer" --installServer "$dir" > "$CACHE/install-$name.log" 2>&1 || die "The installer failed, see $CACHE/install-$name.log"
    ;;
  *) die "setup.sh sets up fabric, quilt, forge or neoforge servers; got $loader" ;;
esac

rm -f mods/nodebb-integration-*.jar

# The newest release of the API mod for this version and loader, from Modrinth.
[[ $loader == forge || $loader == neoforge ]] || {
rm -f mods/fabric-api-*.jar mods/qfapi-*.jar mods/qsl-*.jar mods/quilted-fabric-api-*.jar mods/nodebb-integration-*.jar
url=$(curl -sfG "https://api.modrinth.com/v2/project/$api/version" -A nodebb-integration-tests \
  --data-urlencode "game_versions=[\"$mc\"]" --data-urlencode "loaders=[\"$([[ $api == qsl ]] && echo quilt || echo fabric)\"]" \
  | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const v=JSON.parse(s)[0];if(!v)process.exit(1);console.log(v.files.find(f=>f.primary)?.url||v.files[0].url)})') \
  || die "Modrinth has no $api for Minecraft $mc"
echo "API mod: $(basename "${url//%2B/+}")"
curl -sfL -o "mods/$(basename "${url//%2B/+}")" "$url"
}
cp "$jar" mods/
echo "Mod: ${jar##*/}"

echo "eula=true" > eula.txt
if [[ ! -f server.properties ]]; then
  cat > server.properties <<PROPS
server-port=25566
online-mode=false
enable-rcon=true
rcon.port=25576
rcon.password=$(head -c 12 /dev/urandom | base64 | tr -dc 'A-Za-z0-9')
motd=Real $loader $mc
pause-when-empty-seconds=60
PROPS
fi

# The test bot needs operator for /say, /nodebb and /scoreboard. It plays in
# offline mode, where its UUID comes from its name.
[[ -f ops.json ]] || node -e '
const h=require("crypto").createHash("md5").update("OfflinePlayer:ChatTestBot").digest()
h[6]=h[6]&0x0f|0x30; h[8]=h[8]&0x3f|0x80
const u=h.toString("hex").replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/,"$1-$2-$3-$4-$5")
console.log(JSON.stringify([{uuid:u,name:"ChatTestBot",level:4,bypassesPlayerLimit:false}],null,2))' > ops.json

mkdir -p config/nodebbintegration
cat > config/nodebbintegration/settings.yml <<YAML
General:
  Forum URL: $FORUM_URL
  Forum API Key: $FORUM_KEY
YAML
echo "Set up $dir"
