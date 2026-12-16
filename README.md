# NodeBB Integration
This Bukkit plugin is a companion app for [Minecraft Integration](https://community.nodebb.org/topic/3559/nodebb-plugin-minecraft-integration-minecraft-integration), a [NodeBB](https://nodebb.org/) forum plugin. It establishes a WebSocket connection to the forum which allows communication between the forum and your Minecraft server. This allows information on your Minecraft server and players to be displayed on your forum via widgets, user profiles, posts, shoutboxes, etc.. Your forum can also send events back to the server such as posts, messages, awards, groups. The plugin is a WebSocket client only and exposes it's API only to the Minecraft Integration plugin. The WebSocket client is run asynchronously to prevent network lag from interfering with normal server processes. If your forum uses a secure connection, this plugin's connection will be secure as well.

## Requirements

- One of:
  - A Bukkit, Spigot or Paper server for Minecraft 1.21 or later, running Java 25 or later.
  - A SpongeVanilla server with Sponge API 17 (Minecraft 1.21.10) or later, running Java 21 or later. SpongeForge should work too, but is untested.
  - A Velocity 4 proxy, running Java 25 or later.
  - A BungeeCord proxy, or a fork such as Waterfall, for Minecraft 1.21 or later, running Java 17 or later.
  - A NeoForge server for Minecraft 26.1 to 26.4 (NeoForge 26.1 to 26.4), running Java 25 or later, or for 1.21.11 (NeoForge 21.11) or 1.21.1 (NeoForge 21.1), running Java 21 or later.
  - A NeoForge server for Minecraft 1.20.1 (NeoForge 47.1), running Java 17 or later, with the MinecraftForge 1.20.1 jar.
  - A Fabric or Quilt server with Fabric Loader 0.15 or later (or Quilt Loader) and Fabric API (or Quilted Fabric API), for Minecraft 26.1 to 26.4 (running Java 25 or later), 1.20.5 to 1.21.11 (running Java 21 or later), or 1.18.2 to 1.20.4 (running Java 17 or later).
  - A MinecraftForge server for Minecraft 26.1 to 26.4 (Forge 62 to 67), running Java 25; for 1.20.2, 1.20.1, 1.19.4, 1.19.2 or 1.18.2 (Forge 48, 47, 45, 43 or 40), running Java 17 or later; or for 1.16.5, 1.12.2 or 1.7.10 (Forge 36, 14 or 10), running Java 8.
- A NodeBB forum v4.0.0 or later with [nodebb-plugin-minecraft-integration](https://github.com/yariplus/nodebb-plugin-minecraft-integration) 0.9.0 or later.
- Optional: [Vault](https://github.com/MilkBowl/Vault) and a permissions plugin, to send player prefixes and groups to the forum. On Sponge, a permissions plugin such as LuckPerms is enough. On Velocity and BungeeCord, [LuckPerms](https://luckperms.net/).
- Optional, for **Linked Groups** (see below): [LuckPerms](https://luckperms.net/) on any platform, proxies and mods included, or Vault and a permissions plugin on Bukkit, or any permissions plugin on Sponge.
- Optional, on a network of several BungeeCord, Velocity or PaperProxy proxies: [ValioBungee](https://github.com/ProxioDev/ValioBungee) (formerly RedisBungee). See **More than one proxy** below.
- Optional, for more placeholders than the built-in ones (see **Placeholders** below): [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) on Bukkit servers, or [MiniPlaceholders](https://github.com/MiniPlaceholders/MiniPlaceholders) on Velocity. Sponge's own placeholders need nothing extra.

MinecraftForge is supported for the versions Forge modpacks use, from 1.7.10 to 1.20.2, and for 26.1 to 26.4. For 1.21.x, use the NeoForge mod.

### Supported modpack versions

Which Minecraft versions and mod loaders the mod supports, and how many modpacks use each. The counts are from [Modrinth](https://modrinth.com/modpacks) on 14 December 2026. Most Forge modpacks are published on CurseForge instead, so Modrinth undercounts Forge.

Each cell reads `all / top 500`:
- **all** is the number of Modrinth modpacks for that version and loader, as Modrinth's search counts them. A pack made for several versions counts under each one. A pack also counts under every loader it has ever used, even if its version for that row uses another, so this overcounts the less common loaders, Quilt most of all.
- **top 500** is how many of the 500 most-downloaded modpacks that need a server are on that version, counting each pack only at its newest version, under the loaders that version uses. Rows include the patch releases their jars run on: 26.1 includes 26.1.1 and 26.1.2, and 1.21.1 includes 1.21.

✅ supported · ❌ not supported · ❔ untested · — no modpacks · 👤 not yet tested with a real player; the link goes to its issue

| Minecraft | Fabric | Quilt | NeoForge | MinecraftForge |
|---|---|---|---|---|
| 26.4 | ✅ 141 / 4 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/70) | — | ✅ 10 / 2 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/70) † | ✅ 2 / 1 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/70) |
| 26.3 | ✅ 1,182 / 22 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/71) | ✅ 11 / 1 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/71) | ✅ 35 / 1 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/71) | ✅ 8 / 0 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/71) |
| 26.2 | ✅ 1,716 / 15 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/72) | ✅ 16 / 1 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/72) | ✅ 65 / 1 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/72) | ✅ 5 / 0 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/72) |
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
| 1.7.10 | ❌ 1 / 0 | — | — | ✅ 65 / 7 [👤](https://github.com/yariplus/minecraft-nodebb-integration/issues/74) |

† NeoForge for 26.4 is still in beta; the jar is built against NeoForge 26.4.0.33-beta.

‡ NeoForge's only release for 1.20.1, 47.1, still loads MinecraftForge mods, so it runs the MinecraftForge 1.20.1 jar.

Together, the supported versions cover all of the top 500 modpacks. Quilt runs the Fabric jars. Quilt has no build for 26.4 yet, beyond its 26.4 pre-release, and no modpack on Modrinth uses Quilt on 26.4. On the versions marked 👤, and on 1.21.2 ([#73](https://github.com/yariplus/minecraft-nodebb-integration/issues/73)), the mod's chat, `/link` and scoreboards have not been tested with a player yet, because the test bot can't join those versions; they were tested from the server console. Versions inside a Fabric jar's range that have no row here, such as 1.21.3, were not run at all; the jar uses the same game methods there as on the versions that were.

### On a Sponge server

Place the Sponge jar, or the universal jar, in the server's `mods` folder. Sponge reports the same things as Bukkit, except the world type, and the world name is the world's key, such as `overworld`. Prefixes, suffixes and groups come from the permissions plugin's `prefix` and `suffix` options and the player's parent groups.

### On a Velocity or BungeeCord proxy

Place the Velocity or BungeeCord jar, or the universal jar, in the proxy's plugins folder. On [PaperProxy](https://codeberg.org/LucasTHCR/PaperProxy), a Velocity fork, use the Velocity jar. A proxy reports the players on the whole network, the MOTD, the icon and its plugins. It has no worlds, tick rate, scoreboards, playtime or AFK players to report.

With [LuckPerms](https://luckperms.net/) installed on the proxy, each player's prefix, suffix, primary group and groups are sent to the forum, as Bukkit sends them through Vault: on the player list, on joins, and the prefix with `/link`. Without LuckPerms, none are sent. They come from the proxy's own LuckPerms, in the player's contexts there: `server` is the proxy's name in LuckPerms' config (`server:` in its `config.yml`), and `world` is the backend server the player is on. A prefix set only for a backend's own `server` context won't show. Set prefixes on the proxy, globally or for `world=<backend>`, or have the proxy share LuckPerms' database with the backends and set them globally there.

The proxy takes over the `/link` command for every server behind it.

Broadcasts made on the proxy are sent to the forum's chat: BungeeCord's `/alert` and `/alertraw`, and on Velocity, `/alert` and `/broadcast` from whichever plugin provides them. Broadcasts are sent whatever the role, since each exists only on the instance that made it.

Give the proxy its own server entry and API key on the forum. If the proxy and the servers behind it must share one API key, set a role on each with `/nodebb role` so that nothing is reported twice:

Role | Reports
---------------|-------------
**standalone** | Everything. The default, for an instance with its own API key.
**proxy** | Joins, quits and the status. Chat is left to the servers.
**backend** | Chat, and a partial status (see below). Joins, quits, the players and the rest of the status are left to the proxy, which also shows the forum's web chat and notifications.

#### A backend's status

Every minute, a server in `backend` role sends what the proxy can't know: its TPS, world, game type, scoreboards, placeholders and plugins or mods. Set its name on the proxy, such as `lobby`, with `/nodebb servername lobby` or **Server Name** in `settings.yml`, so that the forum can show these beside that server. It leaves the players, their count and limit, the server list, MOTD, icon and version to the proxy, and sends `stop` when it shuts down.

This needs a forum that accepts the `backendStatus` event (yariplus/nodebb-plugin-minecraft-integration#186, implemented in yariplus/nodebb-plugin-minecraft-integration#189). An older forum refuses it, and nothing changes there: the server says so once in its console, keeps sending chat, and sends no `stop`. It tries again after each reconnect, in case the forum was updated.

The event is `plugins.MinecraftIntegration.backendStatus`, with:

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

`server` is empty if **Server Name** is not set. `mods` is sent only by a modded server, and `placeholders` only when some are set and resolve. The fields have the same form as in the full `status` event. The `stop` it sends at shutdown is `{"key", "instance"}`, as a proxy's is, and is sent only if the forum accepted its status since it last connected.

#### More than one proxy

A network with several proxies can show on the forum as one server: install this plugin on every proxy, and give them all the same server entry and API key. Each proxy sends its own players with an id of its own, and the forum shows the players of every proxy that reported in the last three minutes, each player once. Each proxy reports the joins, quits and chat of its own players. This needs a forum with yariplus/nodebb-plugin-minecraft-integration#183; with an older forum, each proxy's status replaces the others', so give each proxy its own server entry and API key instead. The id is made from the machine's name and the plugin's folder, so it stays the same when a proxy restarts.

With [ValioBungee](https://github.com/ProxioDev/ValioBungee) (formerly RedisBungee) installed, each proxy also reports every player on the whole network and the network's player count. Then the forum shows the whole network even if only one proxy runs this plugin, or with an older forum. Tested with ValioBungee 0.12.6 on BungeeCord and 0.12.5 on Velocity 4.3.1.

With a forum that has yariplus/nodebb-plugin-minecraft-integration#184, the maximum player count shown is the sum of the proxies' own. With an older forum, it is that of the proxy that reported last.

With a forum that has yariplus/nodebb-plugin-minecraft-integration#185:
- Web chat and forum notifications reach every proxy, and each shows them to its own players. With an older forum, they reach only one proxy at a time.
- A proxy that shuts down stops counting on the forum at once. One that stops without saying so stops counting after two minutes.
- The MOTD, icon and version shown are those of one proxy, the same each minute, and the plugins are those of all of them.

The id each proxy sends is made from the machine's name and the plugin's folder. A proxy in a container that is recreated gets a new machine name, so set **Instance ID** in its settings.yml to keep the same one.

### What is NodeBB?

Form the [NodeBB](https://nodebb.org/) Docs:

![NodeBB logo](https://i.imgur.com/3yj1n6N.png)

**NodeBB** is a next-generation discussion platform that utilizes web sockets for instant interactions and real-time notifications. NodeBB forums have many modern features out of the box such as social network integration and streaming discussions.

## What does the NodeBB Integration plugin do?

NodeBB Integration sends socket events to your forum when a Bukkit event occurs. The forum listens for these events and displays relevant information to forum users.

- Display server info such as online time, plugins, mods, and online players, updated in real-time.
- Show rankings such as most money, playtime, or McMMO skills on your forum, also updated in real-time.
- Synchronize server chat and forum shoutboxes. `/say`, plugins' broadcasts to every player and [Dynmap](https://github.com/webbukkit/dynmap) web chat are sent to the forum's chat as broadcasts. Dynmap web chatters named only by their IP address are sent without a name.
- Show forum notifications to linked players while they are in game, with a link to what they are about.
- On a proxy, list every server behind it on the forum, including those with nobody on them.
- Show which players are away from the keyboard: those that Essentials, CMI or Purpur marks AFK, and those who have not moved, looked around, chatted or run a command for 5 minutes.
- Send placeholder values to the forum, for its pages and widgets to show.
- Synchronize server ranks with forum group membership.
- Optionally make players link their player to a forum account before they can play, at once or after a grace period.
- Apply ranks to Minecraft players based on Forum usage. (Posts, reputation, etc..)

## Plugin Configuration

1. Place the NodeBB Integration jar into your plugins folder and restart your Minecraft server. The universal jar works on Bukkit, Spigot, Paper, Sponge, BungeeCord and Velocity.
2. On your forum, go to **Plugins->Minecraft Integration** in the admin control panel, add a server, and copy its API key.
3. On your Minecraft server console, enter `/nodebb url https://community.example.com/` and then `/nodebb key {APIkey}`

The server connects to the forum as soon as both are set. *No server restart is required.*

The settings are saved to `plugins/NodeBBIntegration/settings.yml` (`plugins/nodebbintegration/settings.yml` on Velocity, `config/nodebbintegration/settings.yml` on Sponge):

Option | Usage
---------------|-------------
**Forum URL** | The web address of the forum the plugin is connecting to. e.g., https://community.example.com/. Include the folder if the forum is installed in one.
**Forum Name** | The name of your forum, displayed on messages sent by this plugin. Can use color codes with '&'.
**Forum API Key** | The API Key for your forum from the server settings section of Minecraft Integration.
**SocketIO Address** | Advanced use only. Where the forum serves socket.io, if that is not the forum URL.
**SocketIO Transports** | Advanced use only. Default is `polling` and `websocket`
**SocketIO Namespace** | Advanced use only. Default is `plugins.MinecraftIntegration`
**Role** | `standalone`, `proxy` or `backend`. See "On a Velocity or BungeeCord proxy" above. Default is `standalone`
**Server Name** | For a server in `backend` role: its name on the proxy, such as `lobby`, up to 64 characters. Default is empty. See "A backend's status" above
**Instance ID** | Tells this server apart from others that share its API key, such as the other proxies of a network. Letters, digits and `_ . : -`, up to 64. Default is empty, for one made from the machine's name and the plugin's folder. See "More than one proxy" above
**Placeholders** | A list of placeholders to send with the server's status, resolved for the server, not a player. Default is none. See "Placeholders" below.
**Linked Groups** | A list of permission groups whose members the forum's groups of the same names follow. Each is a name, or a name with options for inherited groups and for taking changes from the forum (back sync). Default is none. See "Linked groups" below.
**Require Linking** | `off`, `nice` or `strict`: whether players must link their player to a forum account to play. Default is `off`. See "Requiring a linked forum account" below.
**Linking Grace Days** | In `nice` mode, how many days a player may play unlinked, from their first join. May be a fraction, such as `0.5`. Default is `7`.
**Commands While Unlinked** | The commands a player held back by **Require Linking** may still run. Default is `link` and `register`.

After editing the file by hand, use the command `/nodebb reload` to reconnect to the forum.

### Messages

The messages players see, such as the reply to `/link` and forum notifications, are in `messages.yml` in the same folder. Each can be one line of text or a list of lines, and an empty list (`[]`) sends nothing. Colors use `&`. `%forumname%` and `%forumurl%` work in all of them, `%message%` in `notification`, and `%time%` (such as `6 days`) in `link-required-soon`. Use `/nodebb reload` after editing the file, or change them in game with `/nodebb messages`.

When an update changes a default message, a message you never changed takes the new one, and one you changed is kept, with a note in the console. `messages-defaults.yml` records the defaults the file was written from, to tell them apart: leave it alone. If `messages.yml` can't be read, the defaults are used and the file is left as it is until it is fixed.

## Linked groups

Forum groups follow the permission groups listed under **Linked Groups** in settings.yml, for players linked to a forum account with `/link`. By default the forum only mirrors the server. A group's options can also let the forum's changes reach the server (back sync):

```yaml
General:
  Linked Groups:
  - vip
  - builder
```

- When the server connects, the forum makes a group for each, named as the permission group, with the group's prefix as its badge. If the forum already has a group of that name, that group is linked instead, and is closed to join requests. Groups that give forum powers by name, such as `administrators` and `Global Moderators`, are never linked.
- When a linked player joins, the forum puts their forum account in the linked groups they are in on the server, and takes it out of the others. With LuckPerms, this also happens as soon as their groups change, such as with `/lp user <name> parent add vip`. `/nodebb syncgroups` does it for every player, online or not.
- When a forum admin puts a linked user in a linked group, or takes them out, the server refuses the change and sends the player's groups back, so the forum's group goes back to match. Groups with back sync (`direction: both` or `to-server`, below) take the change instead. Only the groups in the list can be changed this way, whatever the forum asks.
- A user who unlinks a player leaves the groups only that player gave them.

### Options for each group

A group written as a plain name, like `builder` above, counts only when a player is in it directly, and goes from the server to the forum only. To change that, write it with options instead:

```yaml
General:
  Linked Groups:
  - builder
  - name: vip
    inherited: true
    direction: both
  - staff: {direction: to-server}
```

Option | Values
---|---
`inherited` | `true` to count players who are in the group through another group, such as everyone in `admin` when `admin` inherits `vip`. Default is `false`
`direction` | `to-forum`, `both` or `to-server`. Default is `to-forum`

- **`inherited: true`:** a player in the group through another group is in the forum's group too. When the forum takes a player out of a group they only inherit, the server leaves it alone, logs why and sends their groups back, so the forum puts them back in. With LuckPerms, a change to a group's own parents, such as `/lp group admin parent add vip`, updates every member on the forum at once, online or not.
- **`direction: to-forum`** (the default): changes on the server reach the forum, but the forum can't change the group on the server. When a forum admin tries, the server logs it and sends the player's groups back, so the forum's group goes back to match.
- **`direction: both`:** back sync. Changes on the server reach the forum, and a forum admin's changes are made on the server.
- **`direction: to-server`:** back sync only. A forum admin's changes are made on the server, but changes on the server don't reach the forum: the forum's group stays as the forum has it. The server keeps what the forum has in `linked-groups.json`, next to settings.yml. Changing a group away from `to-server` forgets what was kept for it.
- **Back sync also catches up players the forum already has in its group**, such as those who were in it before they linked, or before the group was linked:
  - When a player is linked, the forum offers the server the linked groups the user is already in.
  - When the server connects, when a player joins, and on `/nodebb syncgroups`, the server asks the forum who is in its groups and adds them. A server that was offline when a player linked catches up this way. Players the permissions plugin can't change yet, such as those who never joined a server using Vault, are caught up when they join.
  - Back sync only adds players to groups. Taking a player out takes a forum admin's change, made while the server is connected.
  - The catching up needs nodebb-plugin-minecraft-integration#190. Without it, the server logs once and only takes live changes.
- A group with an unknown `direction` is left out until it is fixed, and the console says why. Unknown options are reported and ignored.

How inherited groups are read:

- **LuckPerms:** every group the player inherits, in any context, as for their own groups.
- **Vault:** the groups the permissions plugin says the player is in, which counts inherited groups for LuckPerms, PermissionsEx and GroupManager. Vault can't tell when a group's parents change: members catch up when they join or with `/nodebb syncgroups`. GroupManager counts inherited groups among a player's own groups even without `inherited: true`, and a forum removal from a group the player only inherits is refused and sent back.
- **Sponge's permission service:** the player's groups, those groups' parents, and so on, in the global context. As with Vault, members catch up when they join or with `/nodebb syncgroups`.

Without options, only the server's own groups are used, not those a player inherits. Changes are made for every world and server, in LuckPerms' global context. Anyone who can change linked permission groups can change who is in the forum groups. With back sync, forum admins can also change who is in the permission groups, so give it only to groups that both may hand out.

Before back sync was an option, plain entries went both ways: forum admins could change them on the server. They now go from the server to the forum only. To keep the old behaviour for a group, write it as `{name: vip, direction: both}`.

Groups are read from LuckPerms when it is installed, on any platform, proxies and mod loaders included. Without it, Bukkit uses Vault and Sponge its permission service, and players' groups reach the forum when they join or with `/nodebb syncgroups`.

- **Vault:** PermissionsEx and GroupManager work both ways, with back sync. PowerRanks lets Vault read its ranks but not change them, so its ranks only go from the server to the forum.
- **Sponge without a permissions plugin:** the only groups are the operator levels, `op_0` to `op_4`. They go from the server to the forum, but the forum can't change them.
- **Mod loaders and proxies without LuckPerms** have no groups to link. LuckPerms has no build for Forge 1.7.10, 1.12.2 or 1.16.5, so those mods have no groups to link.

When the server can't make a change the forum asks for, it logs why and sends the player's groups back, so the forum's groups go back to match. This needs a forum with linked groups (nodebb-plugin-minecraft-integration#188). An older forum refuses them, and the server logs an `invalid-event` error each time it connects.

## Requiring a linked forum account

**Require Linking** in settings.yml makes players link their player to a forum account with `/link` (or `/register`) before they can play:

```yaml
General:
  Require Linking: nice
  Linking Grace Days: 7
  Commands While Unlinked:
  - link
  - register
```

- `off`, the default: nothing happens.
- `nice`: an unlinked player is told on each join how long they have left to link (the `link-required-soon` message). Once **Linking Grace Days** have passed since their first join, they are held back.
- `strict`: an unlinked player is held back from their first join.

A player who is held back is told why (`link-required`), and can look around, chat, and run the commands in **Commands While Unlinked**, but can't move (except to fall), break or place blocks, use or hit anything, open containers, drop or pick up items, or run other commands. They can't be hurt either, except by falling out of the world. As soon as the forum says they are linked they are free to play, and are told so (`link-required-done`). Players with the `nodebb.link.exempt` permission are never held back. Operators have it by default on Bukkit, and on Sponge without a permissions plugin.

The server asks the forum whether each player is linked when they join, and every 20 seconds while they are not, at `<Forum URL>/api/minecraft-integration/users/uuid/<id>`. The forum lets anyone who may view its user list ask, which includes guests by default. If the forum can't be asked, because it is down or guests may not view users, the console says so once, and players are not held back until it answers: a forum that is down doesn't stop everyone playing.

When each player first joined is kept in `first-joins.yml`, beside settings.yml. Players are counted from their first join while **Require Linking** is on, so turning on `nice` mode gives everyone a grace period. Remove a player from the file to give them a new one. A change of mode with `/nodebb reload` applies to players as they next join.

What is held back on each platform:

- **Bukkit and Sponge:** everything above.
- **Fabric, NeoForge and MinecraftForge 1.16.5 and later:** a held-back player who moves is put back where they were, each tick. On Fabric and NeoForge, breaking, placing and using blocks and using or hitting entities are stopped too, and on NeoForge other commands. On Fabric, Fabric API has no event to stop commands with. On MinecraftForge, only movement is held back, and players can still be hurt. Operators who may use `/nodebb` (level 2 and up) are never held back.
- **MinecraftForge 1.7.10 and 1.12.2:** not supported; the setting does nothing.
- **Velocity and BungeeCord proxies:** a proxy can't stop a player moving, so the setting does nothing there. Turn it on on the servers behind the proxy instead: each asks the forum itself, whatever its **Role**.

## Placeholders

The placeholders listed under **Placeholders** in settings.yml are sent with the server's status each minute, for the forum's pages and widgets to show. Names may use letters, digits and `_ . : -`, up to 64 characters, and may be written with or without their percent signs. Values are cut to 256 characters, and at most 100 are sent. A placeholder that can't be resolved is reported once in the console and left out.

These work on every server and proxy, without a placeholder plugin:

Placeholder | Value
---|---
`server_online` | Players online
`server_max_players` | The player limit
`server_name` | The server or proxy software, such as `Paper` or `Velocity`
`server_version` | Its version
`server_tps` | Ticks per second (not on proxies)
`server_count` | How many servers a proxy has (proxies only)

Each platform also resolves its own placeholders first:

- **Bukkit, Spigot and Paper:** any [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) placeholder, such as `vault_eco_balance_top_1`, if PlaceholderAPI is installed.
- **Velocity:** any global [MiniPlaceholders](https://github.com/MiniPlaceholders/MiniPlaceholders) placeholder, written as its tag without the brackets: `velocity_online_players` for `<velocity_online_players>`, or `name:argument` for a tag with an argument.
- **Sponge:** Sponge's own placeholders, by key, such as `sponge:name`. Anything after a second colon is passed as the argument.
- **BungeeCord:** only the built-in ones.

## Commands

### For OPs

These commands are available to all OPs and any players that have the permission **nodebb.admin**

**/nodebb**
Displays all plugin commands.

!["Picture of commands using /nodebb"](http://puu.sh/lYDZZ/14c755d95a.png)

**/nodebb reload**
Reloads the settings from disk and reconnects to the forum.

**/nodebb key [key]**
Gets or sets the forum API Key and reconnects.

**/nodebb url [url]**
Gets or sets the forum URL and reconnects. An address without `http://` or `https://` gets `https://`, unless it is on the server's machine or local network, such as `localhost:4567` or `192.168.1.20:4567`, which gets `http://`. The same goes for addresses typed into the config file.

**/nodebb name [name]**
Gets or sets the forum name.

**/nodebb role [standalone|proxy|backend]**
Gets or sets what this server reports to the forum.

**/nodebb servername [name|none]**
Gets or sets this server's name on its proxy, for a server in `backend` role. `none` clears it.

**/nodebb settings**
Shows the connection status and all settings.

**/nodebb messages**
Lists the messages players see, changed ones in yellow. `/nodebb messages [name]` shows one as written and as sent, with the placeholders it can use. `/nodebb messages [name] [text]` changes it: put `\n` between lines. `/nodebb messages [name] none` sends nothing in its place, `/nodebb messages [name] reset` returns it to its default, and `/nodebb messages reset` returns them all.

**/nodebb syncgroups**
Sends every permission group and its members to the forum, for its Server Groups page and for **Linked Groups**.

**/nodebb debug**
Toggles verbose logging, useful for fixing errors.

### For Players

All players have these commands. No permission is required.

**/link**
Sends the player a link. Opening it while logged in to the forum connects the player to that forum account. With **Require Linking** on, this frees a held-back player within 20 seconds.

## Setting up your NodeBB forum

NodeBB Integration is designed for use with the NodeBB plugin [Minecraft Integration](https://community.nodebb.org/topic/3559/nodebb-plugin-minecraft-integration-minecraft-integration).

Minecraft Integration provides a GUI to manage:

- Forum accounts linked to a player's UUID.
- Linking a users' avatar to their Minecraft skin.

as well as adding Widgets to your forum:

- Server Status (dynamically updated)
- TPS Graph
- Player Rankings (for Playtime, Money, or McMMO stats.)
- Player Graphs (for displaying online players or player rankings over time.)

### Example Widgets

#### Server Status

Dynamically updates player count, avatars, online status, and plugins.

![](http://yariplus.x10.mx/images/widgetServerStatus.png)

#### Player Graph

Updates dynamically.

![](http://yariplus.x10.mx/images/widgetOnlinePlayersGraph.png)

#### Player Rankings

Dynamically updates the statistic and player order.

![](http://yariplus.x10.mx/images/widgetTopPlayersList.png)

## Advanced Configuration

Advanced users can create their own NodeBB plugin to listen for Bukkit events using the socket.io module.

The **SocketIO Namespace** must be changed to the appropriate value in the settings.yml.

> var socketPlugins = require('./socket.io/plugins');
>
> socketPlugins.MyPlugin = {
>   eventPlayerJoin: function (socket, data, callback) {
>     // The event is parsed into a plain js object.
>     console.log(data.player.name);
>   }
> }

### On a NeoForge server

Place the NeoForge jar for the server's Minecraft version in its `mods` folder; players need nothing installed. There is one for Minecraft 26.4, one for 26.1 to 26.3, and one each for 1.21.11 and 1.21.1. On 1.20.1, use the MinecraftForge jar: NeoForge 47.1 still loads MinecraftForge mods. Each is built for its Minecraft versions, so they are not in the universal jar. Settings are in `config/nodebbintegration/settings.yml`. `/nodebb` needs operator level 2. The server sends its mods to the forum as a mod list, and reports joins, quits, chat, `/say` broadcasts, scoreboards, TPS and the built-in placeholders. Prefixes and groups are not sent, since NeoForge has no permissions plugin API.

### On a Fabric server

Place the Fabric jar for the server's Minecraft version in its `mods` folder, with [Fabric API](https://modrinth.com/mod/fabric-api); players need nothing installed. There is one for each range of Minecraft versions in the table below, from 1.18.2 to 26.4. The same jars run on Quilt, with Fabric API or Quilted Fabric API. As with NeoForge, each is built for its Minecraft versions and is not in the universal jar, settings are in `config/nodebbintegration/settings.yml`, and `/nodebb` needs operator level 2. The server reports the same things as a NeoForge server. Fabric API for 1.18.2 has no chat events, so the 1.18.2 jar reads chat and `/say` through two small mixins. Fabric API's modules are listed as Fabric API in the mod list.

### On a MinecraftForge server

Place the Forge jar for the server's Minecraft version in its `mods` folder; players need nothing installed, and can join with or without the mod. There is one for Minecraft 26.4 (Forge 67), one for 26.1 to 26.3 (Forge 62 to 66), and one each for 1.20.2 (Forge 48), 1.20.1 (Forge 47), 1.19.4 (Forge 45), 1.19.2 (Forge 43), 1.18.2 (Forge 40), 1.16.5 (Forge 36), 1.12.2 (Forge 14) and 1.7.10 (Forge 10). As with NeoForge, settings are in `config/nodebbintegration/settings.yml`, `/nodebb` needs operator level 2, and the server reports the same things as a NeoForge server.

### Building for more than one Minecraft version

The Fabric jars are all built from the sources in `fabric/src/main`, the NeoForge jars from `neoforge/src/main`, and the Forge jars from `forge/src/main`. What all three loaders do through the game's own code is in `VanillaServer`, in `vanilla/shared`. The game's code that differs between Minecraft versions is in one small class, `Vanilla`, with a copy for each version in `vanilla/mc<version>`. Each loader's folder has a module for each Minecraft version, in `<loader>/mc<version>`, such as `fabric/mc1.21.1`. Each module builds its loader's sources with `vanilla/shared` and its version's copy of `Vanilla`:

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

`./gradlew :<Gradle project>:runServer` starts a test server with the mod, in its folder under `run`. Add `--args=nogui` for Fabric. The modules built with Unimined have no test server here; test them on a real server (see `test/real-servers`).

Minecraft 26.1 to 26.3 use the same game code as 1.21.11 where the mod uses it, so the `mc26.1` modules share `vanilla/mc1.21.11`. Each is built against one of them, and the one jar runs on all three: the mod compiles to the same classes against each version of the loader, Forge 62 to 66 and NeoForge 26.1 to 26.3 alike.

A Fabric jar for an obfuscated Minecraft version, up to 1.21.11, runs on each version where it is remapped to the same names: the jar for 1.20.1 calls the same methods by the same intermediary names on 1.19.3 to 1.20.1, for example. That is checked by building the module against each version in its range and comparing the game methods and fields the remapped jars use. Comparing the classes before remapping is not enough: 1.21.2 compiles to the same classes as 1.21.1, but some of the methods it calls have other intermediary names there.

Some loader code differs between versions too, and has a copy for each in its own folder beside `src/main`:

- **Commands.** NeoForge and Forge tell the mod about a command before it runs, and the mod sends a `/say` on to the forum (in `SayCommand`, in `vanilla/shared`). Up to Minecraft 26.3, the command event carries Brigadier's parse results; from 26.4 it carries Minecraft's own `ParseBox`. `NeoForgeCommands` and `ForgeCommands` read the event, with one copy in `<loader>/src/parseresults` and one in `<loader>/src/parsebox`.
- **Forge's events and mod list.** Forge 36 (1.16.5) uses EventBus 4 and FML's server events, Forge 40 to 48 (1.18.2 to 1.20.2) use EventBus 6, and Forge for 26.x uses EventBus 7, which also changed how the mod list is read. `ForgeLoader` has a copy for each, in `forge/src/eventbus4`, `forge/src/eventbus6` and `forge/src/eventbus7`.
- **Forge's chat event.** From 1.19 it gives the player's text as `getRawText`, and in 1.18.2 and 1.16.5 as `getMessage`. `ForgeChat` reads it, in `forge/src/rawtext` and `forge/src/message`.
- **Fabric's events.** From 1.19, Fabric API has chat events and version 2 of its command event; 1.18.2 has neither, so its `FabricEvents` registers commands with version 1 and reads chat and `/say` through mixins. One copy is in `fabric/src/message`, the other in `fabric/src/mixin`.

Forge 1.12.2 and 1.7.10 have neither Brigadier nor Mojang's names, so their mod and server classes are their own, in each module's `src`, in MCP's names. They share `TickScheduler`, in `forge/src/legacy`, which runs tasks on the server's tick, as these versions have nothing to hand tasks to.

The Forge 26.x modules are built with ForgeGradle 7, and compile the shared code in `common` into the mod rather than depend on its project: Forge 26's test server would load it as a module of its own, splitting the mod's package in two. Forge 1.18.2 to 1.20.1 are built with ModDevGradle. Forge 1.20.2, 1.16.5, 1.12.2 and 1.7.10, which ModDevGradle does not build for, are built with [Unimined](https://github.com/unimined/unimined). The Forge 1.16.5, 1.12.2 and 1.7.10 modules compile `common` into the mod too, for Java 8.

`test/real-servers` has scripts that set up servers the way a server owner would, and test the mod on them with a bot player; see its README.

A new module also sets `ext.minecraftRange`, the range its mod metadata states, so a release tags its jar with the right Minecraft versions (see **Releasing** below).

The Forge modules for 1.18.2 to 1.20.2 build and run on Java 17, those for 1.16.5, 1.12.2 and 1.7.10 on Java 8, and the Forge 26.x modules on Java 25, as Forge 26 does not run on later Javas yet. If the machine has no such Java, Gradle downloads one into its own folder the first time.

## Building

Requires a JDK 25 or later.

    ./gradlew build

The plugin jars are written to `bukkit/build/libs`, `sponge/build/libs`, `bungeecord/build/libs` and `velocity/build/libs`. The universal jar, which contains all four, is written to `universal/build/libs`. Each mod is written to its module folder's `build/libs`, as in the table above; the first build downloads Minecraft, NeoForge, Forge and Fabric.

Each module is compiled for the oldest Java its server runs on: the Forge mods for 1.16.5 and older for Java 8, the shared code and the BungeeCord module for Java 17, the Sponge module for Java 21, and the Bukkit and Velocity modules for Java 25. Each server loads only its own module's classes, so one jar can mix them.

## Releasing

GitHub Actions (`.github/workflows/build.yml`) builds every module on each push to `master` and on each pull request. Other branches are built through their pull request, or by running the workflow by hand from the Actions tab. Pushing a version tag, `v` and the version in the root `build.gradle` (such as `v0.9.0-alpha.2`), also publishes the jars:

- **GitHub:** a release for the tag, with every jar but the `-dev` and `-sources` ones. A version with `alpha`, `beta`, `rc` or `pre` in it is marked as a pre-release.
- **Modrinth:** every mod jar and the Bukkit, Sponge, Velocity and BungeeCord plugin jars, each a version of one project, with [mc-publish](https://github.com/Kir-Antipov/mc-publish). The universal jar is on GitHub only.
- **CurseForge:** every mod jar, also with mc-publish. CurseForge's plugins are on another site, dev.bukkit.org, which this does not upload to.
- **Hangar:** the Bukkit jar, as a Paper plugin, and the Velocity jar, as one version.
- **SpigotMC** has no upload API, so a release there stays manual.

The channel is the version's: `alpha` in it is Modrinth's and CurseForge's alpha channel, `beta`, `rc` or `pre` their beta channel, and anything else a release. On Hangar, alphas and betas go to the Snapshot channel, and releases to Release.

Which jars go where, and the loaders, Minecraft versions, Java version and dependencies each is tagged with, come from the modules' builds: `./gradlew releaseManifest` writes them to `build/release/manifest.json`, which the workflow reads. A mod's Minecraft versions are the releases inside the `minecraftRange` its build gives its metadata, from Mojang's list of versions; its loaders follow from its folder, with the Forge 1.20.1 jar also tagged NeoForge. The plugins state theirs in their own `build.gradle`. Each Fabric jar requires Fabric API. Each jar's version number on Modrinth and CurseForge is the version and its project, such as `0.9.0-alpha.2+fabric-1.21.1`.

The tag must match the version in `build.gradle`, or the build fails before anything is published. If an upload fails, rerun only the failed jobs: rerunning the GitHub job replaces the jars on its release, but rerunning a site's job that succeeded uploads its jar there again.

### Before the first release

Each site is published to only when both its token and its project are set, so nothing needs setting up to build, and a site can be added later. In the repository's **Settings → Secrets and variables → Actions**:

| Site | Secret | Variable | Where |
|---|---|---|---|
| Modrinth | `MODRINTH_TOKEN` | `MODRINTH_PROJECT_ID` | A [personal access token](https://modrinth.com/settings/pats) with the *Create versions* scope. The project's ID, from its page's menu, or its slug. |
| CurseForge | `CURSEFORGE_TOKEN` | `CURSEFORGE_PROJECT_ID` | An [API token](https://legacy.curseforge.com/account/api-tokens). The project's numeric ID, from its page's *About Project*. |
| Hangar | `HANGAR_TOKEN` | `HANGAR_PROJECT` | An API key, from the account's settings on [Hangar](https://hangar.papermc.io/), allowed to create versions. The project's slug, such as `NodeBB-Integration`. |

First create the projects:

- **Modrinth:** one project, for the mods and the plugins. Set its environment to server-side. Modrinth reviews a project before it is public; its first version can be uploaded while the project is a draft.
- **CurseForge:** a project in **Minecraft → Mods**. CurseForge also reviews new projects, and the game versions a file is tagged with must be in CurseForge's list: a Minecraft version CurseForge does not have yet fails that jar's upload.
- **Hangar:** a project for Paper and Velocity. Hangar checks each platform's versions against its own list: if it refuses one, such as a Minecraft version it does not have yet, or Velocity `4.3` (`ext.hangarPlatformVersions` in `velocity/build.gradle`), change that list.

Then, for a release: set the version in the root `build.gradle`, commit, and push a tag for that commit, such as `git tag v0.9.0-alpha.2 && git push origin v0.9.0-alpha.2`.

The tests in `test/real-servers` need a forum and downloaded servers, so they are not run by the workflow: run them before tagging a release.

## Project Information

**License:**
CC0 or MIT License.

**Source:**
[https://github.com/yariplus/minecraft-nodebb-integration](https://github.com/yariplus/minecraft-nodebb-integration)
