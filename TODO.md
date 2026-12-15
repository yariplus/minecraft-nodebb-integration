# What still needs work

Last updated 2026-12-15, at version 0.9.0-alpha.1.

## Not yet confirmed by testing

- **Forum-to-server web chat** (`eventWebChat`), on Bukkit and Sponge. On Velocity it reached players on two proxies sharing a key.
- **Vault prefixes and groups**, and scoreboard entries with real scores.
- **Players on Sponge.** SpongeVanilla 1.21.10 (Java 21) and the 26.4 release candidate (API 22, Java 25) were run without players: the plugin loaded, connected, sent its status and ran `/nodebb`. Joins, quits, chat, `/link`, vanish, playtime, prefixes and scoreboard entries are untested. SpongeForge is untried.
- **Players on BungeeCord.** BungeeCord build 2118 was run on Java 21 without players or backend servers: the plugin loaded, connected, sent its status, ran `/nodebb` and shut down cleanly. Joins, quits, chat, `/link` and the `server` field are untested, as are Java 17 and forks such as Waterfall. The module is compiled against API 1.21-R0.4; build 2118 reports API 26.1.
- **`/nodebb syncgroups` with real groups.** The forum accepts the `ranks` and `ranksWithMembers` events since nodebb-plugin-minecraft-integration#147, but no sync has been sent from a server with Vault and a permissions plugin.
- **Broadcasts on Sponge,** and plugins' broadcasts on Bukkit (`BroadcastMessageEvent`). Console `/say` on Paper was tested, with and without a player online.
- **Mods with real players.** On 2026-12-14 every mod jar was run on a server set up the way a server owner would, with Fabric's server launcher or the loader's own installer, and the Java the version needs: Fabric for Minecraft 1.21.11, 1.21.1 and 1.20.1, NeoForge 21.11 and 21.1, and MinecraftForge 47 (1.20.1). An offline-mode bot was the player. On each, status, mod list, chat, `/say`, `/link` (a clickable link), `/nodebb`, forum-to-server web chat and scoreboards all reached the forum or the game, with no exceptions from the mod. Joins and quits were refused by the forum, which looks up the player's name at Mojang. Servers using fabric-permissions-api are untried.
- **Fabric 26.1 to 26.3, and Quilt.** On 2026-12-14 the `fabric/mc26.1` jar was run with Fabric's launcher on Minecraft 26.1, 26.2 and 26.3. The Fabric jars were also run on Quilt Loader 0.30.2, with Fabric API, on 1.20.1, 1.21.1, 1.21.11, 26.1 and 26.3, and with Quilted Fabric API on 1.20.1. The bot played on 26.1 and the older versions, where everything passed as above. On 26.2 and 26.3, which mineflayer can't join, the console's `/say`, `/nodebb`, status, mod list and web chat passed. Chat, `/link` and scoreboards are untested there. `test/real-servers/quilt.sh` repeats the Quilt runs.
- **NeoForge and Forge for 26.x.** On 2026-12-14 each new jar was run on its loader's test server (`runServer`), not one set up by an installer. NeoForge 26.1.2.130 and 26.4.0.33-beta, and Forge 64 (26.1.2) and 67 (26.4), passed the console's `/say`, `/nodebb`, status and mod list. The bot played on NeoForge 26.1.0.19-beta and Forge 62, the builds for Minecraft 26.1, which mineflayer can join: chat, `/say`, `/link`, scoreboards and web chat all passed. NeoForge 26.2 and 26.3, and Forge 63, 65 and 66, were not run: the mod compiles to the same classes against each of them as against the build it ships for. Chat, `/link`, joins and scoreboards on 26.4 are untested, as no test client can join it.
- **Fabric 26.4 with players.** The 26.4 jar was run on a server set up with Fabric's launcher: it connected, sent its status and mod list, sent the console's `/say` and ran `/nodebb`. No test client can join 26.4 yet (mineflayer stops at 26.1), so chat, a player's `/say`, `/link`, joins, quits and scoreboards are untested there.
- **ValioBungee (RedisBungee) networks** were tested on 2026-12-14 with two BungeeCord proxies (build 2118, ValioBungee 0.12.6), then two Velocity 4.3.1 proxies (ValioBungee 0.12.5), a Paper backend and a bot through each proxy: the forum showed both players, on their server, and the count stayed at 2 whichever proxy reported. Web chat across proxies, and proxies with different backend servers, are untested. Releases older than 0.12 are untried.
- **Proxies sharing an API key without ValioBungee** were tested on 2026-12-14, with the forum changes in nodebb-plugin-minecraft-integration#183, #184 and #185. On two Velocity 4.3.1 proxies with a bot each, the forum showed both proxies' players and the sum of their limits, web chat reached both bots once, the MOTD stayed one proxy's, and a proxy that shut down was gone from the forum within a second. Two BungeeCord proxies, each in front of its own Paper server, showed both players on their own servers. Joins and quits were tested with scripted proxies and real Mojang players, as the bots' joins are refused. Untested: a `backend` server sharing a proxy's key, notifications in game, and PaperProxy.
- **PaperProxy** 1.2.6-BETA was tested on 2026-12-14 with two proxies on one API key, a Paper backend and a bot through each, with the forum change in nodebb-plugin-minecraft-integration#185. The Velocity jar runs as on Velocity. The BungeeCord jar also runs, through PaperProxy's BungeeCord layer, with its settings in `plugins/NodeBBIntegration`. With one proxy on each jar, the forum showed both bots and the sum of the limits, web chat reached both bots once, and a proxy that shut down was gone from the forum within half a second. With ValioBungee 0.12.5 on both proxies, each reported both bots. When one shut down, the quit it sent for its bot removed it from the other's report at once.
- **A proxy and a backend sharing an API key** were tested on 2026-12-14, with a Velocity 4.3.1 proxy in `proxy` role, a Paper 1.21.11 server in `backend` role and a bot through the proxy. The join and quit reached the forum once, from the proxy, and chat once, from Paper. Web chat was shown once, by the proxy, and ignored by Paper. The proxy also sent `stop` when it shut down. A set **Instance ID** replaced the one made from the machine, and an invalid one was reported and ignored. Against a forum without `stop` (before nodebb-plugin-minecraft-integration#185), the proxy shut down cleanly with nothing logged.
- **Forum notifications in game** were tested on 2026-12-14 with a real player linked to a forum account, on two online-mode Velocity 4.3.1 proxies sharing an API key, with a Paper 1.21.11 server in `backend` role. A mention and a reply posted on the forum each showed once, through the proxy the player was on. Joining through the other proxy with unread notifications showed the unread message once. Only Velocity has shown them; Bukkit, Sponge, BungeeCord and the mods have the same handler but are untried.
- **Messages in `messages.yml` and `/nodebb messages`** were tested on 2026-12-15 on Paper 1.21.11, from the console and by a bot: changed, multi-line and hand-edited messages reached the player after `/nodebb reload`, and the raw view showed `&` codes as written. The same was tested on Fabric 1.21.11 (Fabric's launcher) and NeoForge 21.11.48 (its installer), on Java 21, over RCON and by a bot, along with `/nodebb messages reset`: the server sent the full raw view, though mineflayer cuts it short when it reads `§` codes in plain text, as the mods send them. Sponge, BungeeCord, Velocity and Forge send them through the same code but are untried.
- **Other servers.** Only Paper 1.21.11, SpongeVanilla, BungeeCord, Velocity 4.3.1 and PaperProxy 1.2.6-BETA have been run. Plain Spigot and 26.x Bukkit servers are untried.

## Known gaps

- **Events sent while disconnected are dropped.** Joins, quits and chat are not queued for when the forum comes back. The plugin retries after 5, 10, 20 and 40 seconds, then every minute.
- **Proxies report no prefixes or groups.** Velocity and BungeeCord need a LuckPerms hook.
- **`backend` role sends chat only.** A server that shares an API key with a proxy cannot report its TPS, world or scoreboards. Fixing this needs the forum plugin to accept a partial status. Until then, give each instance its own API key.
- **Folia is not supported.** The Bukkit plugin uses the Bukkit scheduler.

## Other platforms

New plugin platforms should be added to the universal jar's `platforms` list. Mod loaders are tied to Minecraft versions, so they get their own jar for each version instead. NeoForge has modules for Minecraft 26.4, 26.1 to 26.3, 1.21.11 and 1.21.1, Fabric for 26.4, 26.1 to 26.3, 1.21.11, 1.21.1 and 1.20.1, and MinecraftForge for 26.4, 26.1 to 26.3 and 1.20.1 (see **Building for more than one Minecraft version** in the README). Suggested order:

1. **Bedrock, through Geyser and Floodgate.** Mostly forum-side handling of Floodgate names and UUIDs.
2. **Fabric:** permissions through fabric-permissions-api when it is installed.
3. **NeoForge:** rebuild the 26.4 jar once NeoForge 26.4 is out of beta. Also permission nodes through NeoForge's PermissionAPI instead of operator levels.
4. **Older Minecraft versions,** such as 1.19.2 and 1.18.2, for Forge and Fabric. Each needs its own copy of `Vanilla`, and 1.18.2 has no Fabric chat event.

Beyond three or four Minecraft versions, a multi-version build tool such as Stonecutter could replace the module per version.

## Depends on the forum plugin

These are fixed in nodebb-plugin-minecraft-integration, not here:

- Accepting a partial status, for the `backend` role above.
