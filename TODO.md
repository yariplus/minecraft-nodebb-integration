# What still needs work

Last updated 2026-12-15, at version 0.9.0-alpha.1.

## Not yet confirmed by testing

- **Forum-to-server web chat** (`eventWebChat`), on Bukkit and Sponge. On Velocity it reached players on two proxies sharing a key.
- **Vault prefixes and groups**, and scoreboard entries with real scores.
- **Players on Sponge.** SpongeVanilla 1.21.10 (Java 21) and the 26.4 release candidate (API 22, Java 25) were run without players: the plugin loaded, connected, sent its status and ran `/nodebb`. Joins, quits, chat, `/link`, vanish, playtime, prefixes and scoreboard entries are untested. SpongeForge is untried.
- **Players on BungeeCord.** BungeeCord build 2118 was run on Java 21 without players or backend servers: the plugin loaded, connected, sent its status, ran `/nodebb` and shut down cleanly. Joins, quits, chat, `/link` and the `server` field are untested, as are Java 17 and forks such as Waterfall. The module is compiled against API 1.21-R0.4; build 2118 reports API 26.1.
- **Linked groups** were tested on 2026-12-15 with a bot linked to a forum user and the forum change in nodebb-plugin-minecraft-integration#188. With LuckPerms on Paper 1.21.11 (5.5.96), SpongeVanilla 1.21.10 (5.5.96), Velocity 4.3.1 (5.5.96), BungeeCord (a December 2026 build, 5.5.96), Fabric and NeoForge for 1.21.11 (5.5.21), Forge 47.4.29 for 1.20.1 (5.4.102), and Forge 43.5.2 for 1.19.2 and 45.4.5 for 1.19.4 (5.4.66):
  - The forum made the groups with the prefixes' colors.
  - LuckPerms changes reached the forum at once.
  - An admin's changes on the forum reached LuckPerms, with the player online or offline.
  - `/nodebb syncgroups` and unlinking worked.

  Through Vault on Paper:
  - PermissionsEx 1.23.4, its last release, and GroupManager 3.2 worked both ways, with the player online or offline. Its changes reached the forum on join or `syncgroups`.
  - PowerRanks 1.10.10 only worked from the server to the forum: its Vault support refuses to change a player's ranks, and the forum's groups went back.

  SpongeVanilla 1.21.10 without a permissions plugin linked the operator levels (`op_0` to `op_4`) from the server to the forum, and refused the forum's changes, which went back.

  Options for each group (`inherited`, `direction`) were tested on 2026-12-15 on Paper 1.21.11 with LuckPerms 5.5.96 and the bot: inherited groups reached the forum, as did a change to a group's parents, online and offline; a forum removal from a group only inherited was ignored and sent back; `to-forum` refused the forum's changes, which went back; `to-server` made the forum's changes and kept the server's off the forum, across a restart; `syncgroups` followed all of them.

  Back sync (`direction: both` or `to-server`) was tested the same day with nodebb-plugin-minecraft-integration#190:
  - A user already in the forum groups was given them on the server when it connected, when the player joined, and on `syncgroups`.
  - A player linked through `/link` was given them at once. When the server was offline at the link, they were caught up when it next connected.
  - Plain entries refused every change from the forum.
  - Against a forum without #190, the server logged once and took live changes only.

  Back sync and the options through Vault 1.7.3 with GroupManager 3.2 on Paper 1.21.11, the same day:
  - Catching up on connect (player offline), on join, and on a link confirmed with the player offline or the server offline: all worked.
  - `inherited` worked: `Moderator` inherits `Builder` in GroupManager's default groups.
  - `to-server` took the forum's changes. Plain entries refused the forum's changes.
  - GroupManager's Vault support counts inherited groups among a player's own groups. So a forum removal from a group the player only inherits is tried, refused and sent back, instead of being ignored. The result is the same.
  - A player the server has never seen can't be changed through Vault until they join. Catching up when the server connects leaves them for their join, without taking the user out of the forum's group. The test found and fixed that.
  - An offline change through GroupManager is made to an entry under the player's name. The catch-up when they join adds it again to their real entry.

  Untested:
  - The options and back sync with PermissionsEx through Vault, and with Sponge's permission service (its parent groups, followed one by one).
  - Vault with UltraPermissions (paid).
  - LuckPerms on Forge 1.18.2. Its first Forge builds, from May 2022, were for 1.18.2, but none could be found to download: those on Modrinth start at 1.19. The Forge 1.7.10, 1.12.2 and 1.16.5 mods have no groups to link, as LuckPerms has no build for them.
- **Player prefixes and groups on proxies** were tested on 2026-12-15 with LuckPerms 5.5.96 on Velocity 4.3.1 and BungeeCord build 2118, a Paper 1.21.11 backend and a bot. The forum's player list showed the bot's LuckPerms prefix, primary group and groups, and followed a change of groups at the next status. `/link` sent the prefix. A prefix set for the backend's `server` context was left out, and one set for `world=<backend>` was sent. Without LuckPerms, both proxies sent what they did before, with no errors. The join carries the same fields, but the forum refused the bot's joins (it looks up the name at Mojang), so they weren't seen stored. PaperProxy is untried.
- **Broadcasts on Sponge,** and plugins' broadcasts on Bukkit (`BroadcastMessageEvent`). Console `/say` on Paper was tested, with and without a player online.
- **Mods with real players.** On 2026-12-14 every mod jar was run on a server set up the way a server owner would, with Fabric's server launcher or the loader's own installer, and the Java the version needs: Fabric for Minecraft 1.21.11, 1.21.1 and 1.20.1, NeoForge 21.11 and 21.1, and MinecraftForge 47 (1.20.1). An offline-mode bot was the player. On each, status, mod list, chat, `/say`, `/link` (a clickable link), `/nodebb`, forum-to-server web chat and scoreboards all reached the forum or the game, with no exceptions from the mod. Joins and quits were refused by the forum, which looks up the player's name at Mojang. Servers using fabric-permissions-api are untried.
- **Older versions, for the top 500 modpacks.** On 2026-12-14 the jars for older versions were run on servers set up with Fabric's launcher or the loader's installer, with the bot as the player: Fabric 1.18.2, 1.19.2, 1.19.4, 1.20.2, 1.20.4, 1.20.6, 1.21.1, 1.21.4, 1.21.5, 1.21.8 and 1.21.10; MinecraftForge 40 (1.18.2), 43 (1.19.2), 45 (1.19.4), 48 (1.20.2), 47 (1.20.1), 36 (1.16.5), 14 (1.12.2) and 10 (1.7.10); NeoForge 47.1 (1.20.1) with the Forge 1.20.1 jar; and Quilt 1.18.2. Chat, `/say`, status, mod list and scoreboards all reached the forum, with no errors from the mod; 1.7.10 was run from the console, as mineflayer can't join it, so its chat, `/link` and scoreboard are untested. Fabric 1.21.2 was run from the console, as mineflayer can't join it: `/say`, status and mod list passed. The other versions in each Fabric jar's range (1.19.3, 1.20, 1.20.3, 1.20.5, 1.21, 1.21.3, 1.21.6, 1.21.7 and 1.21.9) were not run: their remapped jars use the same game methods and fields as the jar that ships.
- **Fabric 26.1 to 26.3, and Quilt.** On 2026-12-14 the `fabric/mc26.1` jar was run with Fabric's launcher on Minecraft 26.1, 26.2 and 26.3. The Fabric jars were also run on Quilt Loader 0.30.2, with Fabric API, on 1.20.1, 1.21.1, 1.21.11, 26.1 and 26.3, and with Quilted Fabric API on 1.20.1. The bot played on 26.1 and the older versions, where everything passed as above. On 26.2 and 26.3, which mineflayer can't join, the console's `/say`, `/nodebb`, status, mod list and web chat passed. Chat, `/link` and scoreboards are untested there. `test/real-servers/quilt.sh` repeats the Quilt runs.
- **NeoForge and Forge for 26.x.** On 2026-12-14 each new jar was run on its loader's test server (`runServer`), not one set up by an installer. NeoForge 26.1.2.130 and 26.4.0.33-beta, and Forge 64 (26.1.2) and 67 (26.4), passed the console's `/say`, `/nodebb`, status and mod list. The bot played on NeoForge 26.1.0.19-beta and Forge 62, the builds for Minecraft 26.1, which mineflayer can join: chat, `/say`, `/link`, scoreboards and web chat all passed. NeoForge 26.2 and 26.3, and Forge 63, 65 and 66, were not run: the mod compiles to the same classes against each of them as against the build it ships for. Chat, `/link`, joins and scoreboards on 26.4 are untested, as no test client can join it.
- **Fabric 26.4 with players.** The 26.4 jar was run on a server set up with Fabric's launcher: it connected, sent its status and mod list, sent the console's `/say` and ran `/nodebb`. No test client can join 26.4 yet (mineflayer stops at 26.1), so chat, a player's `/say`, `/link`, joins, quits and scoreboards are untested there.
- **ValioBungee (RedisBungee) networks** were tested on 2026-12-14 with two BungeeCord proxies (build 2118, ValioBungee 0.12.6), then two Velocity 4.3.1 proxies (ValioBungee 0.12.5), a Paper backend and a bot through each proxy: the forum showed both players, on their server, and the count stayed at 2 whichever proxy reported. Web chat across proxies, and proxies with different backend servers, are untested. Releases older than 0.12 are untried.
- **Proxies sharing an API key without ValioBungee** were tested on 2026-12-14, with the forum changes in nodebb-plugin-minecraft-integration#183, #184 and #185. On two Velocity 4.3.1 proxies with a bot each, the forum showed both proxies' players and the sum of their limits, web chat reached both bots once, the MOTD stayed one proxy's, and a proxy that shut down was gone from the forum within a second. Two BungeeCord proxies, each in front of its own Paper server, showed both players on their own servers. Joins and quits were tested with scripted proxies and real Mojang players, as the bots' joins are refused. Untested: a `backend` server sharing a proxy's key, notifications in game, and PaperProxy.
- **PaperProxy** 1.2.6-BETA was tested on 2026-12-14 with two proxies on one API key, a Paper backend and a bot through each, with the forum change in nodebb-plugin-minecraft-integration#185. The Velocity jar runs as on Velocity. The BungeeCord jar also runs, through PaperProxy's BungeeCord layer, with its settings in `plugins/NodeBBIntegration`. With one proxy on each jar, the forum showed both bots and the sum of the limits, web chat reached both bots once, and a proxy that shut down was gone from the forum within half a second. With ValioBungee 0.12.5 on both proxies, each reported both bots. When one shut down, the quit it sent for its bot removed it from the other's report at once.
- **A proxy and a backend sharing an API key** were tested on 2026-12-14, with a Velocity 4.3.1 proxy in `proxy` role, a Paper 1.21.11 server in `backend` role and a bot through the proxy. The join and quit reached the forum once, from the proxy, and chat once, from Paper. Web chat was shown once, by the proxy, and ignored by Paper. The proxy also sent `stop` when it shut down. A set **Instance ID** replaced the one made from the machine, and an invalid one was reported and ignored. Against a forum without `stop` (before nodebb-plugin-minecraft-integration#185), the proxy shut down cleanly with nothing logged.
- **A backend's status** was tested on 2026-12-15 with a Velocity 4.3.1 proxy and a Paper 1.21.11 backend (Server Name `lobby`) on one API key and a bot through the proxy. Against a forum with nodebb-plugin-minecraft-integration#189, the forum kept the proxy's MOTD, version and limit and showed the backend's TPS, world, placeholder, plugins and scoreboard, and the backend's `stop` removed them at once. Against a forum without it, the backend said once that the forum doesn't accept its status, chat still arrived once, and the proxy's status was unchanged. Untested: BungeeCord, Sponge and the mods in `backend` role, and several backends on real servers.
- **Forum notifications in game** were tested on 2026-12-14 with a real player linked to a forum account, on two online-mode Velocity 4.3.1 proxies sharing an API key, with a Paper 1.21.11 server in `backend` role. A mention and a reply posted on the forum each showed once, through the proxy the player was on. Joining through the other proxy with unread notifications showed the unread message once. Only Velocity has shown them; Bukkit, Sponge, BungeeCord and the mods have the same handler but are untried.
- **Require Linking** was tested on 2026-12-15 on Paper 1.21.11 with offline-mode bots and the local forum. In `strict` mode an unlinked bot could not walk, break a block or run `/me`, and could chat and run `/link` and `/register`; once its player was linked on the forum it was told so within 20 seconds and could walk. In `nice` mode a bot was warned on joining, could walk, and was held back once a short grace period ran out while it was online. An operator was not held back. On Fabric 1.21.11 a `strict` bot was held in place and could not break a block, and was freed once linked; `/me` still ran, as Fabric can't stop commands. Sponge, NeoForge and MinecraftForge were built but not run with players.
- **The release workflow** (`.github/workflows/build.yml`) has not run on GitHub yet: it was checked locally, with its manifest built and its scripts run against it, but no tag has been pushed. Its uploads to Modrinth, CurseForge and Hangar wait for their projects, tokens and variables (see **Releasing** in the README). On the first release, check that CurseForge and Hangar know every Minecraft version the jars are tagged with, and that Hangar takes Velocity `4.3`.
- **Other servers.** Only Paper 1.21.11, SpongeVanilla, BungeeCord, Velocity 4.3.1 and PaperProxy 1.2.6-BETA have been run. Plain Spigot and 26.x Bukkit servers are untried.

## Known gaps

- **Events sent while disconnected are dropped.** Joins, quits and chat are not queued for when the forum comes back. The plugin retries after 5, 10, 20 and 40 seconds, then every minute.
- **A backend's status needs a newer forum.** A server in `backend` role sends its TPS, world, scoreboards, placeholders and plugins in a `backendStatus` event, which only a forum with nodebb-plugin-minecraft-integration#189 (for #186) accepts. With an older forum it sends chat only, as before.
- **Proxies have prefixes only through LuckPerms.** Without it, Velocity and BungeeCord send no prefix or groups. With it, a prefix set only in a backend's LuckPerms, for that backend's `server` context, isn't seen by the proxy.
- **Require Linking holds back less on the mods.** MinecraftForge only puts held-back players back in place: they can still use blocks, run commands and be hurt. Fabric can't stop their commands. Forge 1.7.10 and 1.12.2 don't support it at all, and proxies can't hold players back (the servers behind them can).
- **SpigotMC and dev.bukkit.org releases are manual.** SpigotMC has no upload API; dev.bukkit.org has one, which the release workflow does not use.
- **Folia is not supported.** The Bukkit plugin uses the Bukkit scheduler.

## Other platforms

New plugin platforms should be added to the universal jar's `platforms` list. Mod loaders are tied to Minecraft versions, so they get their own jar for each version instead. NeoForge has modules for Minecraft 26.4, 26.1 to 26.3, 1.21.11 and 1.21.1, Fabric for every version from 1.18.2 to 26.4, and MinecraftForge for 26.4, 26.1 to 26.3, and 1.20.2 down to 1.7.10 (see **Building for more than one Minecraft version** in the README). Together they cover all of Modrinth's top 500 modpacks that need a server. Suggested order:

1. **Bedrock, through Geyser and Floodgate.** Mostly forum-side handling of Floodgate names and UUIDs.
2. **Fabric:** permissions through fabric-permissions-api when it is installed.
3. **NeoForge:** rebuild the 26.4 jar once NeoForge 26.4 is out of beta. Also permission nodes through NeoForge's PermissionAPI instead of operator levels.
4. **MinecraftForge 1.21.x and NeoForge 1.20.2 to 1.21.10,** if modpacks start using them; none of the top 500 does.
5. **Fewer modules.** With 25 mod modules, a multi-version build tool such as Stonecutter could replace the module per version.

## Depends on the forum plugin

These are fixed in nodebb-plugin-minecraft-integration, not here:

- Accepting a backend's partial status, the `backendStatus` event: nodebb-plugin-minecraft-integration#189, open.
- Telling the server when a player links or unlinks, so that **Require Linking** frees them at once instead of within 20 seconds, and naming the linked user (`user`) in its reply to `join`, which the plugin already reads. Until then the plugin asks the forum's public `users/uuid/:id` API, which needs guests to be allowed to view users.
