# What still needs work

Last updated 2026-12-13, at version 0.9.0-alpha.1.

## Not yet confirmed by testing

- **Chat and quit through a proxy.** With a Velocity proxy in `proxy` role and a Paper server in `backend` role, chat should reach the forum once (from Paper) and quit once (from the proxy). Both were lost to forum restarts during the test and need another pass.
- **Forum-to-server web chat** (`eventWebChat`), on Bukkit, Sponge and Velocity.
- **Vault prefixes and groups**, and scoreboard entries with real scores.
- **Players on Sponge.** SpongeVanilla 1.21.10 (Java 21) and the 26.4 release candidate (API 22, Java 25) were run without players: the plugin loaded, connected, sent its status and ran `/nodebb`. Joins, quits, chat, `/link`, vanish, playtime, prefixes and scoreboard entries are untested. SpongeForge is untried.
- **Players on BungeeCord.** BungeeCord build 2118 was run on Java 21 without players or backend servers: the plugin loaded, connected, sent its status, ran `/nodebb` and shut down cleanly. Joins, quits, chat, `/link` and the `server` field are untested, as are Java 17 and forks such as Waterfall. The module is compiled against API 1.21-R0.4; build 2118 reports API 26.1.
- **Forum notifications in game.** The handler is written for every platform but has not shown a notification to a player. The forum only sends them for players whose UUID matches their Mojang account, which an offline-mode test server cannot give.
- **Broadcasts on Sponge,** and plugins' broadcasts on Bukkit (`BroadcastMessageEvent`). Console `/say` on Paper was tested, with and without a player online.
- **Other servers.** Only Paper 1.21.11, SpongeVanilla, BungeeCord and Velocity 4.3.1 have been run. Plain Spigot and 26.x Bukkit servers are untried.

## Known gaps

- **Events sent while disconnected are dropped.** Joins, quits and chat are not queued for when the forum comes back. The plugin retries after 5, 10, 20 and 40 seconds, then every minute.
- **Proxies report no prefixes or groups.** Velocity and BungeeCord need a LuckPerms hook.
- **`backend` role sends chat only.** A server that shares an API key with a proxy cannot report its TPS, world or scoreboards. Fixing this needs the forum plugin to accept a partial status. Until then, give each instance its own API key.
- **Proxies send no broadcasts.** BungeeCord's `/alert` and Velocity have no hook yet. Placeholders are Bukkit only.
- **Folia is not supported.** The Bukkit plugin uses the Bukkit scheduler.
- **`syncgroups` does nothing useful.** The forum plugin has the `ranksWithMembers` and `offlinePlayers` routes commented out.

## Other platforms

The Forge sources in this repository predate NodeBB v4 and are left out of the build. New plugin platforms should be added to the universal jar's `platforms` list. Mod loaders are tied to Minecraft versions, so they get their own jar for each version instead. NeoForge 21.11 (Minecraft 1.21.11) has its own module. Suggested order:

1. **Bedrock, through Geyser and Floodgate.** Mostly forum-side handling of Floodgate names and UUIDs.
2. **Fabric,** perhaps sharing the vanilla code with the NeoForge module.
3. **NeoForge:** permission nodes through NeoForge's PermissionAPI instead of operator levels, and the next Minecraft version once NeoForge 26 is out of beta.
4. **MinecraftForge,** only if asked for: NeoForge has most of its servers.

## Depends on the forum plugin

These are fixed in nodebb-plugin-minecraft-integration, not here:

- The link page should ask for confirmation, send logged-out users to log in, delete the key after use, and show a page for an expired key.
- Expired avatars should be fetched before the page is sent.
- Accepting a partial status, for the `backend` role above.
