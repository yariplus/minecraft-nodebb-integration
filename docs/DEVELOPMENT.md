# Development

## Building

Requires JDK 25 or later.

    ./gradlew build

The plugin jars are written to `bukkit/build/libs`, `sponge/build/libs`, `bungeecord/build/libs` and `velocity/build/libs`. The universal jar, which contains all four, is in `universal/build/libs`. Each mod jar is in its module's `build/libs` (see the table below). The first build downloads Minecraft, NeoForge, Forge and Fabric.

Each module targets the oldest Java its server runs on: Java 8 for Forge 1.16.5 and older, 17 for the shared code and BungeeCord, 21 for Sponge, and 25 for Bukkit and Velocity. A server only loads its own module's classes, so one jar can mix them.

New plugin platforms go in the universal jar's `platforms` list. Mod loaders are tied to Minecraft versions, so they get one jar per version range instead.

### Shaded libraries

Every jar contains the shared code's libraries, moved to `com.radiofreederp.nodebbintegration.lib` so that they don't clash with other plugins' or mods' copies. A library added to `common/build.gradle` needs a `relocate` line for each of its packages, and its dependencies' packages, in every module's `build.gradle`.

OkHttp is pinned to a newer version than the socket.io client asks for, to fix known vulnerabilities. Stay on OkHttp 4 or test again on Java 8, which the older Forge jars run on. OkHttp is written in Kotlin, so Kotlin's standard library is shaded too. The jars aren't minimized, as Kotlin and OkHttp load some classes by name.

## Mod modules

The Fabric jars are built from `fabric/src/main`, the NeoForge jars from `neoforge/src/main`, and the Forge jars from `forge/src/main`. Game code shared by all three loaders is in `VanillaServer`, in `vanilla/shared`. Game code that changes between Minecraft versions is in one small class, `Vanilla`, with a copy per version in `vanilla/mc<version>`.

Each loader has a module per Minecraft version, in `<loader>/mc<version>`, which builds the loader's sources with `vanilla/shared` and that version's `Vanilla`:

| Folder | Gradle project | Minecraft | `Vanilla` from | Test server |
|---|---|---|---|---|
| `fabric/mc26.4` | `nodebb-integration-fabric-26.4` | 26.4 | `vanilla/mc26.4` | `run/fabric-26.4` |
| `fabric/mc26.1` | `nodebb-integration-fabric-26.1` | 26.1 to 26.3 | `vanilla/mc1.21.11` | `run/fabric-26.1` |
| `fabric/mc1.21.11` | `nodebb-integration-fabric` | 1.21.11 | `vanilla/mc1.21.11` | `run/fabric` |
| `fabric/mc1.21.5` | `nodebb-integration-fabric-1.21.5` | 1.21.5 to 1.21.10 | `vanilla/mc1.21.5` | `run/fabric-1.21.5` |
| `fabric/mc1.21.4` | `nodebb-integration-fabric-1.21.4` | 1.21.2 to 1.21.4 | `vanilla/mc1.21.1` | `run/fabric-1.21.4` |
| `fabric/mc1.21.1` | `nodebb-integration-fabric-1.21.1` | 1.20.5 to 1.21.1 | `vanilla/mc1.21.1` | `run/fabric-1.21.1` |
| `fabric/mc1.20.3` | `nodebb-integration-fabric-1.20.3` | 1.20.3 to 1.20.4 | `vanilla/mc1.20.3` | `run/fabric-1.20.3` |
| `fabric/mc1.20.2` | `nodebb-integration-fabric-1.20.2` | 1.20.2 | `vanilla/mc1.20.2` | `run/fabric-1.20.2` |
| `fabric/mc1.20.1` | `nodebb-integration-fabric-1.20.1` | 1.19.3 to 1.20.1 | `vanilla/mc1.20.1` | `run/fabric-1.20.1` |
| `fabric/mc1.19.2` | `nodebb-integration-fabric-1.19.2` | 1.19.2 | `vanilla/mc1.19.2` | `run/fabric-1.19.2` |
| `fabric/mc1.18.2` | `nodebb-integration-fabric-1.18.2` | 1.18.2 | `vanilla/mc1.18.2` | `run/fabric-1.18.2` |
| `neoforge/mc26.4` | `nodebb-integration-neoforge-26.4` | 26.4 | `vanilla/mc26.4` | `run/neoforge-26.4` |
| `neoforge/mc26.1` | `nodebb-integration-neoforge-26.1` | 26.1 to 26.3 | `vanilla/mc1.21.11` | `run/neoforge-26.1` |
| `neoforge/mc1.21.11` | `nodebb-integration-neoforge` | 1.21.11 | `vanilla/mc1.21.11` | `run/neoforge` |
| `neoforge/mc1.21.1` | `nodebb-integration-neoforge-1.21.1` | 1.21.1 | `vanilla/mc1.21.1` | `run/neoforge-1.21.1` |
| `forge/mc26.4` | `nodebb-integration-forge-26.4` | 26.4 | `vanilla/mc26.4` | `run/forge-26.4` |
| `forge/mc26.1` | `nodebb-integration-forge-26.1` | 26.1 to 26.3 | `vanilla/mc1.21.11` | `run/forge-26.1` |
| `forge/mc1.20.2` | `nodebb-integration-forge-1.20.2` | 1.20.2 | `vanilla/mc1.20.2` | — |
| `forge/mc1.20.1` | `nodebb-integration-forge` | 1.20.1, and NeoForge 1.20.1 | `vanilla/mc1.20.1` | `run/forge` |
| `forge/mc1.19.4` | `nodebb-integration-forge-1.19.4` | 1.19.4 | `vanilla/mc1.20.1` | `run/forge-1.19.4` |
| `forge/mc1.19.2` | `nodebb-integration-forge-1.19.2` | 1.19.2 | `vanilla/mc1.19.2` | `run/forge-1.19.2` |
| `forge/mc1.18.2` | `nodebb-integration-forge-1.18.2` | 1.18.2 | `vanilla/mc1.18.2` | `run/forge-1.18.2` |
| `forge/mc1.16.5` | `nodebb-integration-forge-1.16.5` | 1.16.5 | `vanilla/mc1.16.5` | — |
| `forge/mc1.12.2` | `nodebb-integration-forge-1.12.2` | 1.12.2 | — (its own sources) | — |
| `forge/mc1.7.10` | `nodebb-integration-forge-1.7.10` | 1.7.10 | — (its own sources) | — |

`./gradlew :<Gradle project>:runServer` starts a test server in its folder under `run`. Add `--args=nogui` for Fabric. Modules built with Unimined have no test server; test them on a real server (see `test/real-servers`).

A new module must also set `ext.minecraftRange`, the range its mod metadata states, so a release tags the jar with the right Minecraft versions.

### Why one jar covers a range

- Minecraft 26.1 to 26.3 use the same game code as 1.21.11 where the mod touches it, so the `mc26.1` modules share `vanilla/mc1.21.11`. The mod compiles to the same classes against Forge 62 to 66 and NeoForge 26.1 to 26.3.
- A Fabric jar for an obfuscated version (up to 1.21.11) runs wherever it remaps to the same intermediary names. This is checked by building the module against each version in its range and comparing the game methods and fields the remapped jars use. Comparing classes before remapping is not enough: 1.21.2 compiles to the same classes as 1.21.1, but some methods it calls have different intermediary names.

### Loader code that varies by version

These have one copy per variant in a folder beside `src/main`:

- **Commands.** NeoForge and Forge raise an event before a command runs, which the mod uses to forward `/say` (`SayCommand`, in `vanilla/shared`). Up to 26.3 the event carries Brigadier's parse results; from 26.4 it carries Minecraft's `ParseBox`. `NeoForgeCommands` and `ForgeCommands` are in `<loader>/src/parseresults` and `<loader>/src/parsebox`.
- **Forge events and mod list.** Forge 36 (1.16.5) uses EventBus 4 and FML's server events, Forge 40 to 48 (1.18.2 to 1.20.2) EventBus 6, and Forge 26.x EventBus 7, which also changed how the mod list is read. `ForgeLoader` is in `forge/src/eventbus4`, `eventbus6` and `eventbus7`.
- **Forge chat event.** From 1.19 the text is `getRawText`; in 1.18.2 and 1.16.5 it is `getMessage`. `ForgeChat` is in `forge/src/rawtext` and `forge/src/message`.
- **Fabric events.** From 1.19, Fabric API has chat events and v2 of its command event. 1.18.2 has neither, so its `FabricEvents` uses command v1 and reads chat and `/say` through two mixins. They are in `fabric/src/message` and `fabric/src/mixin`.

Forge 1.12.2 and 1.7.10 have neither Brigadier nor Mojang mappings, so their mod and server classes are their own, in each module's `src`, using MCP names. They share `TickScheduler` (`forge/src/legacy`) to run tasks on the server tick.

### Build tooling

- Forge 26.x: ForgeGradle 7. These compile `common` into the mod instead of depending on its project, because Forge 26's test server would otherwise load it as a separate module and split the package.
- Forge 1.18.2 to 1.20.1: ModDevGradle.
- Forge 1.20.2, 1.16.5, 1.12.2 and 1.7.10: [Unimined](https://github.com/unimined/unimined). The 1.16.5, 1.12.2 and 1.7.10 modules also compile `common` in, for Java 8.

Forge 1.18.2 to 1.20.2 build and run on Java 17, 1.16.5 and older on Java 8, and Forge 26.x on Java 25 (Forge 26 doesn't run on later Javas yet). If no matching Java is installed, Gradle downloads one.

## Version coverage

Modrinth modpack counts per Minecraft version and loader, from 14 December 2026, used to decide which versions get a jar. Most Forge packs are on CurseForge, so Forge is undercounted.

Each cell is `all / top 500`. **all** is Modrinth's search count for that version and loader; packs count under every version and every loader they have ever used, which overcounts the rarer loaders, Quilt most. **top 500** counts the 500 most-downloaded server packs, each once at its newest version. Rows include patch releases (26.1 includes 26.1.1 and 26.1.2).

| Minecraft | Fabric | Quilt | NeoForge | MinecraftForge |
|---|---|---|---|---|
| 26.4 | ✅ 141 / 4 | — | ✅ 10 / 2 † | ✅ 2 / 1 |
| 26.3 | ✅ 1,182 / 22 | ✅ 11 / 1 | ✅ 35 / 1 | ✅ 8 / 0 |
| 26.2 | ✅ 1,716 / 15 | ✅ 16 / 1 | ✅ 65 / 1 | ✅ 5 / 0 |
| 26.1 | ✅ 484 / 4 | ✅ 6 / 0 | ✅ 17 / 1 | ✅ 2 / 0 |
| 1.21.11 | ✅ 2,979 / 18 | ✅ 37 / 0 | ✅ 86 / 0 | ❌ 19 / 0 |
| 1.21.10 | ✅ 1,591 / 3 | ✅ 20 / 0 | ❌ 48 / 0 | ❌ 10 / 0 |
| 1.21.8 | ✅ 1,524 / 2 | ✅ 28 / 0 | ❌ 68 / 0 | ❌ 8 / 0 |
| 1.21.5 | ✅ 1,365 / 5 | ✅ 29 / 0 | ❌ 63 / 0 | ❌ 9 / 0 |
| 1.21.4 | ✅ 1,834 / 5 | ✅ 46 / 0 | ❌ 79 / 0 | ❌ 13 / 0 |
| 1.21.1 | ✅ 3,152 / 66 | ✅ 57 / 0 | ✅ 2,364 / 68 | ❌ 26 / 0 |
| 1.20.6 | ✅ 479 / 0 | ✅ 23 / 0 | ❌ 20 / 0 | ❌ 8 / 0 |
| 1.20.4 | ✅ 1,196 / 5 | ✅ 77 / 0 | ❌ 42 / 0 | ❌ 13 / 0 |
| 1.20.2 | ✅ 547 / 1 | ✅ 47 / 0 | ❌ 11 / 0 | ✅ 29 / 1 |
| 1.20.1 | ✅ 4,319 / 71 | ✅ 344 / 1 | ✅ 265 / 8 ‡ | ✅ 3,082 / 139 |
| 1.19.4 | ✅ 429 / 3 | ✅ 95 / 0 | — | ✅ 60 / 1 |
| 1.19.3 | ✅ 199 / 1 | ✅ 71 / 0 | — | ❌ 15 / 0 |
| 1.19.2 | ✅ 628 / 9 | ✅ 161 / 1 | ❌ 1 / 0 | ✅ 365 / 14 |
| 1.18.2 | ✅ 272 / 1 | ✅ 60 / 3 | — | ✅ 169 / 10 |
| 1.16.5 | ❌ 183 / 0 | ❌ 8 / 0 | — | ✅ 139 / 6 |
| 1.12.2 | ❌ 3 / 0 | — | — | ✅ 193 / 15 |
| 1.7.10 | ❌ 1 / 0 | — | — | ✅ 65 / 7 |

† NeoForge for 26.4 is still in beta; the jar is built against NeoForge 26.4.0.33-beta.

‡ NeoForge's only release for 1.20.1, 47.1, still loads MinecraftForge mods, so it runs the MinecraftForge 1.20.1 jar.

On 1.21.2 ([#73](https://github.com/yariplus/minecraft-nodebb-integration/issues/73)), chat, `/link` and scoreboards were only tested from the console, as the test bot can't join. Versions inside a Fabric jar's range without a row, such as 1.21.3, were not run; the jar uses the same game methods there.

## Testing

`test/real-servers` sets up servers the way a server owner would and tests the mod on them with a bot, or with a real client through Prism Launcher. See [its README](../test/real-servers/README.md). These tests need a forum and downloaded servers, so CI doesn't run them: run them before tagging a release.

## Releasing

GitHub Actions (`.github/workflows/build.yml`) builds every module on each push to `master` and on each pull request. Other branches build through their pull request, or by running the workflow by hand.

Pushing a version tag, `v` plus the version in the root `build.gradle` (such as `v0.8.0-alpha.23`), also publishes:

- **GitHub:** a release with every jar except `-dev` and `-sources`. Versions containing `alpha`, `beta`, `rc` or `pre` are marked pre-release.
- **Modrinth:** every mod jar plus the Bukkit, Sponge, Velocity and BungeeCord jars, as versions of one project, via [mc-publish](https://github.com/Kir-Antipov/mc-publish). The universal jar is GitHub only.
- **CurseForge:** every mod jar, via mc-publish. CurseForge plugins live on dev.bukkit.org, which isn't uploaded to.
- **Hangar:** the Bukkit jar (as a Paper plugin) and the Velocity jar, as one version.
- **SpigotMC** has no upload API; upload by hand.

Channels follow the version: `alpha` goes to Modrinth/CurseForge alpha, `beta`/`rc`/`pre` to beta, anything else to release. On Hangar, alphas and betas go to Snapshot and releases to Release.

`./gradlew releaseManifest` writes `build/release/manifest.json`, which says which jars go where and the loaders, Minecraft versions, Java version and dependencies of each. The workflow reads it. A mod's Minecraft versions are the releases inside its `minecraftRange`, from Mojang's version list. Its loaders follow from its folder; the Forge 1.20.1 jar is also tagged NeoForge. Plugins state theirs in their own `build.gradle`. Each Fabric jar requires Fabric API. Version numbers on Modrinth and CurseForge are the version plus the project, such as `0.8.0-alpha.23+fabric-1.21.1`.

The tag must match the version in `build.gradle`, or the build fails before publishing. If an upload fails, rerun only the failed jobs: rerunning the GitHub job replaces its release's jars, but rerunning a site job that already succeeded uploads again.

### First-time setup

A site is published to only when both its secret and its variable are set, in **Settings → Secrets and variables → Actions**:

| Site | Secret | Variable | Where |
|---|---|---|---|
| Modrinth | `MODRINTH_TOKEN` | `MODRINTH_PROJECT_ID` | A [personal access token](https://modrinth.com/settings/pats) with *Create versions*. The project ID or slug. |
| CurseForge | `CURSEFORGE_TOKEN` | `CURSEFORGE_PROJECT_ID` | An [API token](https://legacy.curseforge.com/account/api-tokens). The numeric project ID from *About Project*. |
| Hangar | `HANGAR_TOKEN` | `HANGAR_PROJECT` | An API key from your [Hangar](https://hangar.papermc.io/) account settings, allowed to create versions. The project slug, such as `NodeBB-Integration`. |

Keep the tokens as repository secrets, not in the `release` environment described below: the job that chooses the sites must see which ones are set, and runs outside that environment. Only that job and the job that uploads to a site can read its token. Neither runs any of the build's code.

Create the projects first:

- **Modrinth:** one project for mods and plugins, environment server-side. Modrinth reviews new projects; the first version can be uploaded while it's a draft.
- **CurseForge:** a project under **Minecraft → Mods**. Game versions must exist in CurseForge's list, or that jar's upload fails.
- **Hangar:** a project for Paper and Velocity. Hangar checks platform versions against its own list; if it rejects one, adjust the list (for Velocity, `ext.hangarPlatformVersions` in `velocity/build.gradle`).

### Protecting releases

A version tag publishes to everyone, so limit who can push one and check it before it goes out. These are settings of the repository, which only its owner can change:

1. **Require a review.** The publishing jobs run in an environment named `release`. GitHub creates it, without any protection, the first time a release runs, so releases also work without this step. To set it up, open **Settings → Environments → New environment** (or `release`, if it is there):
   - Enter `release` as the name.
   - Tick **Required reviewers**, add yourself, and press **Save protection rules**. Leave **Prevent self-review** off if you are the only reviewer, or you can't approve your own releases.
   - Under **Deployment branches and tags**, choose **Selected branches and tags** and add a *tag* rule for `v*`.

   A release then waits after the build until you press **Review deployments** on its page under **Actions**. It may ask more than once, as the Modrinth and CurseForge jobs start a few at a time.
2. **Protect `master`.** Under **Settings → Rules → Rulesets**, add a branch ruleset for `master` with **Restrict deletions**, **Block force pushes** and **Require a pull request before merging**, and require the `Build` status check.
3. **Protect version tags.** Add a tag ruleset for `v*` with **Restrict creations**, **Restrict updates** and **Restrict deletions**, and only yourself in the bypass list.

### Making a release

To release: set the version in the root `build.gradle`, commit, then tag and push:

    git tag v0.8.0-alpha.23 && git push origin v0.8.0-alpha.23

## Who gets a message

Chat and broadcasts may be meant for some players only, and the forum may be public. `ChatAudience`, in `common`, decides from who is online and who gets the message.

- **Paper:** `PaperChatHook` listens to `AsyncChatEvent` by reflection. Paper raises Bukkit's `AsyncPlayerChatEvent` first and carries its recipients over to the viewers of its own event, so listening to the later one sees what plugins did to either. Paper's deprecated synchronous `ChatEvent` comes later still and isn't read.
- **Spigot:** `ListenerPlayerChat` reads the recipients of `AsyncPlayerChatEvent`. It is only registered where Paper's event is missing.
- **Sponge:** the filter of `PlayerChatEvent.Submit`.
- **Fabric, NeoForge, MinecraftForge:** their chat events have no recipients. A cancelled or blocked message isn't seen.
- **Proxies:** they see chat before the backend does, so it goes through `onProxyChat`, which the **Proxy Chat** setting turns on.

`JoinedPlayers` keeps the players the forum lists for the server. A `quit` is only sent for one of them, so a vanished player's isn't. On a server each `status` replaces the list, which covers a reload of the plugin. A proxy's status may name other proxies' players, so it doesn't.

## Forum protocol

The plugin talks to the forum over socket.io, in the `plugins.MinecraftIntegration` namespace (the **SocketIO Namespace** setting). A NodeBB plugin of your own can listen on another namespace:

```js
const socketPlugins = require.main.require('./src/socket.io/plugins')

socketPlugins.MyPlugin = {
  join (socket, data, callback) {
    console.log(data.name)
    callback()
  },
}
```

### `join`

Sent as `<namespace>.join` when a player joins, except by a server in `backend` role:

```json
{
  "key": "<API key>",
  "instance": "<Instance ID>",
  "id": "<player UUID>",
  "name": "Steve",
  "displayName": "Steve"
}
```

Depending on the platform and the plugins installed, it also has `prefix`, `suffix`, `primaryGroup`, `groups`, `playtime` (in milliseconds), `afk`, and on a proxy `server`, the backend the player is on.

### `quit`

Sent as `<namespace>.quit` with the same fields when a player leaves, if the forum was told that they are online by a `join` or a `status`. A player who vanishes while online gets one too, and a `join` when they reappear. Bukkit and Sponge look for both every second, as vanish plugins have no event in common, only the `vanished` metadata.

### Flood limit

NodeBB disconnects a socket that sends more than 100 events within 10 seconds. The plugin sends at most 75 in any 10 seconds, plus its pings. The rest wait and are sent in order as there is room, with chat and players' groups after everything else. Up to 1,000 of each wait; more are dropped, as is everything still waiting when the connection is lost. The first event dropped on a connection is logged even without debug mode; the rest only in debug mode.

`/link` is the only command every player has that sends an event of its own (`keygen`), so it is limited in `LinkCooldown`: one request per player every 5 seconds, and none while the player's last is unanswered, for up to 30 seconds. An answer, an error, a lost connection or a dropped event ends the wait for an answer. The forum has no limit of its own on `keygen`. Errors it returns are shown to the player.

### `stop`

Sent when the server shuts down, instead of a `quit` for each player:

```json
{
  "key": "<API key>",
  "instance": "<Instance ID>",
  "players": ["<player UUID>"]
}
```

`players` is left out when nobody is online, and in `backend` role, as the proxy reports the players. With more than 1,000 players, several are sent. A forum older than yariplus/nodebb-plugin-minecraft-integration@43bb0b0 ignores `players`: when several proxies share an API key, it may list the players until the other proxies' next status.

### `backendStatus`

Sent every minute by a server in `backend` role (yariplus/nodebb-plugin-minecraft-integration#186):

```json
{
  "key": "<API key>",
  "timestamp": 1797380000000,
  "instance": "<Instance ID>",
  "server": "lobby",
  "name": "<the server's own name>",
  "tps": "20.0",
  "gametype": "DEFAULT",
  "map": "world",
  "plugins": [{"name": "LuckPerms", "version": "5.4.0"}],
  "mods": [{"name": "Lithium", "version": "0.14.0"}],
  "objectives": [{"name": "kills", "displayname": "Kills", "criteria": "playerKillCount", "displayslot": "SIDEBAR",
                  "entries": [{"id": "<player UUID>", "name": "Steve", "score": 3}]}],
  "placeholders": {"server_name": "Lobby"}
}
```

`server` is empty when **Server Name** isn't set. `mods` is only sent by modded servers, and `placeholders` only when some are configured and resolve. Fields match the full `status` event. On shutdown the server sends `stop`, described above. In `backend` role it does so only if the forum accepted a `backendStatus` since the last connect; in the other roles, whenever it is connected.

A forum without this event rejects it; the server logs that once, keeps sending chat, and retries after each reconnect.
