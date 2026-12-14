# What still needs work

Last updated 2026-12-13, at version 0.9.0-alpha.1.

## Not yet confirmed by testing

- **Chat and quit through a proxy.** With a Velocity proxy in `proxy` role and a Paper server in `backend` role, chat should reach the forum once (from Paper) and quit once (from the proxy). Both were lost to forum restarts during the test and need another pass.
- **Forum-to-server web chat** (`eventWebChat`), on Bukkit, Sponge and Velocity.
- **Vault prefixes and groups**, and scoreboard entries with real scores.
- **Players on Sponge.** SpongeVanilla 1.21.10 (Java 21) and the 26.4 release candidate (API 22, Java 25) were run without players: the plugin loaded, connected, sent its status and ran `/nodebb`. Joins, quits, chat, `/link`, vanish, playtime, prefixes and scoreboard entries are untested. SpongeForge is untried.
- **Players on BungeeCord.** BungeeCord build 2118 was run on Java 21 without players or backend servers: the plugin loaded, connected, sent its status, ran `/nodebb` and shut down cleanly. Joins, quits, chat, `/link` and the `server` field are untested, as are Java 17 and forks such as Waterfall. The module is compiled against API 1.21-R0.4; build 2118 reports API 26.1.
- **Forum notifications in game.** The handler is written for every platform but has not shown a notification to a player. The forum only sends them for players whose UUID matches their Mojang account, which an offline-mode test server cannot give.
- **`/nodebb syncgroups` with real groups.** The forum accepts the `ranks` and `ranksWithMembers` events since nodebb-plugin-minecraft-integration#147, but no sync has been sent from a server with Vault and a permissions plugin.
- **Broadcasts on Sponge,** and plugins' broadcasts on Bukkit (`BroadcastMessageEvent`). Console `/say` on Paper was tested, with and without a player online.
- **Fabric with real players.** The jar was run on a Fabric 0.20.1 server for Minecraft 1.21.11, set up with Fabric's server launcher, with an offline-mode bot as the player. Status, mod list, chat, `/say`, `/link`, forum-to-server web chat and scoreboards all reached the forum or the game. Joins and quits were refused by the forum, which looks up the player's name at Mojang. Fabric servers using fabric-permissions-api are untried.
- **Fabric 26.4 with players.** The 26.4 jar was run with Loom's `runServer`: it connected, sent its status and mod list, sent the console's `/say`, ran `/nodebb`, and showed forum web chat in game. No test client can join 26.4 yet (mineflayer stops at 26.1), so chat, a player's `/say`, `/link`, joins, quits and scoreboards are untested there, as is the jar on a server set up with Fabric's installer.
- **Other servers.** Only Paper 1.21.11, SpongeVanilla, BungeeCord and Velocity 4.3.1 have been run. Plain Spigot and 26.x Bukkit servers are untried.

## Known gaps

- **Events sent while disconnected are dropped.** Joins, quits and chat are not queued for when the forum comes back. The plugin retries after 5, 10, 20 and 40 seconds, then every minute.
- **Proxies report no prefixes or groups.** Velocity and BungeeCord need a LuckPerms hook.
- **`backend` role sends chat only.** A server that shares an API key with a proxy cannot report its TPS, world or scoreboards. Fixing this needs the forum plugin to accept a partial status. Until then, give each instance its own API key.
- **Folia is not supported.** The Bukkit plugin uses the Bukkit scheduler.

## Other platforms

New plugin platforms should be added to the universal jar's `platforms` list. Mod loaders are tied to Minecraft versions, so they get their own jar for each version instead. NeoForge 21.11 (Minecraft 1.21.11) has its own module, and Fabric has one for Minecraft 26.4 and one for 1.21.11. Suggested order:

1. **Bedrock, through Geyser and Floodgate.** Mostly forum-side handling of Floodgate names and UUIDs.
2. **Fabric:** permissions through fabric-permissions-api when it is installed. Most of `FabricServer` is the same vanilla code as `NeoForgeServer`; a shared module would need building against Minecraft for both loaders.
3. **NeoForge:** Minecraft 26 once NeoForge 26 is stable. Commands there need what the Fabric 26.4 module does: vanilla's own permission check (`Commands.hasPermission`) and argument types (`StringArgument`), since Minecraft 26 refuses others and the server fails to start. Also permission nodes through NeoForge's PermissionAPI instead of operator levels.

MinecraftForge is not planned; NeoForge has most modded servers.

## Depends on the forum plugin

These are fixed in nodebb-plugin-minecraft-integration, not here:

- Accepting a partial status, for the `backend` role above.
