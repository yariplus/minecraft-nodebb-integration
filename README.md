# NodeBB Integration

Connects a Minecraft server to a [NodeBB](https://nodebb.org/) forum running [nodebb-plugin-minecraft-integration](https://github.com/yariplus/nodebb-plugin-minecraft-integration). Runs as a plugin on Bukkit, Sponge, Velocity and BungeeCord, and as a server-side mod on Fabric, Quilt, NeoForge and MinecraftForge. Players don't need to install anything.

![In-game chat with forum web chat, a /link reply and a forum notification](docs/images/in-game-chat.png)

## Features

- Server status, players, plugins, mods, TPS and scoreboards on the forum, updated live.
- Two-way chat between the game and the forum. `/say`, broadcasts and [Dynmap](https://github.com/webbukkit/dynmap) web chat are forwarded too.
- `/link` connects a player to their forum account.
- Forum notifications shown in game to linked players, with a link.
- Forum groups that follow permission groups, optionally both ways ([Linked groups](#linked-groups)).
- Optionally require players to link before they can play ([Require linking](#require-linking)).
- AFK players, from Essentials, CMI, Purpur, or 5 minutes without input.
- Placeholder values for forum widgets ([Placeholders](#placeholders)).
- Proxy networks: every backend server listed, and several proxies shown as one server.

<p>
  <img src="docs/images/forum-chat.png" alt="The same conversation in the forum's chat" width="49%">
  <img src="docs/images/forum-server.png" alt="The server's page on the forum" width="49%">
</p>

Widgets and pages on the forum side are documented in the [forum plugin's README](https://github.com/yariplus/nodebb-plugin-minecraft-integration).

## Requirements

- NodeBB 4.14.0+ with nodebb-plugin-minecraft-integration 0.9.0-alpha.2+.
- One of these servers:

| Platform | Minecraft | Java |
|---|---|---|
| Bukkit, Spigot, Paper | 1.21+ | 25+ |
| Sponge (SpongeVanilla, API 17+) | 1.21.10+ | 21+ |
| Velocity 4, PaperProxy | — | 25+ |
| BungeeCord, Waterfall | 1.21+ | 17+ |
| Fabric or Quilt, with Fabric API | 26.1–26.4 | 25+ |
| | 1.20.5–1.21.11 | 21+ |
| | 1.18.2–1.20.4 | 17+ |
| NeoForge | 26.1–26.4 | 25+ |
| | 1.21.11, 1.21.1 | 21+ |
| | 1.20.1 (use the Forge 1.20.1 jar) | 17+ |
| MinecraftForge | 26.1–26.4 | 25 |
| | 1.20.2, 1.20.1, 1.19.4, 1.19.2, 1.18.2 | 17+ |
| | 1.16.5, 1.12.2, 1.7.10 | 8 |

Forge 1.21.x is not supported; use NeoForge. NeoForge 26.4 is built against a beta (26.4.0.33-beta). On Quilt, use the Fabric jar with Fabric API or Quilted Fabric API.

Optional:

- Prefixes and groups: [LuckPerms](https://luckperms.net/) on any platform, or Vault and a permissions plugin on Bukkit, or any permissions plugin on Sponge.
- More placeholders: [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI) on Bukkit, [MiniPlaceholders](https://github.com/MiniPlaceholders/MiniPlaceholders) on Velocity.
- Several proxies: [ValioBungee](https://github.com/ProxioDev/ValioBungee) (formerly RedisBungee).

## Setup

1. Put the jar for your platform in the server's `plugins` folder (or `mods` for mod loaders) and start the server. The universal jar works on Bukkit, Sponge, Velocity and BungeeCord. Mod loaders need the jar for their Minecraft version.
2. On the forum, go to **Admin → Plugins → Minecraft Integration**, add a server and copy its API key.
3. In the server console:

       /nodebb url https://forum.example.com/
       /nodebb key <API key>

The server connects as soon as both are set; no restart needed.

## Configuration

Settings are in `settings.yml`:

- Bukkit, BungeeCord: `plugins/NodeBBIntegration/`
- Velocity: `plugins/nodebbintegration/`
- Sponge and mod loaders: `config/nodebbintegration/`

Run `/nodebb reload` after editing it.

To keep the API key out of the console and command logs, which record what is typed, set it in `settings.yml` instead of with `/nodebb key`. On Linux and macOS a new `settings.yml` can only be read by the user the server runs as. An existing one keeps its permissions, except those of other users outside its group, which are removed.

| Option | Default | Description |
|---|---|---|
| **Forum URL** | | The forum's address, including its folder if it has one. |
| **Forum Name** | | Shown on messages from the plugin. `&` color codes work. |
| **Forum API Key** | | From the server's settings on the forum. |
| **Role** | `standalone` | `standalone`, `proxy` or `backend`. See [Proxies](#proxies). |
| **Server Name** | | For a `backend`: its name on the proxy, such as `lobby`. |
| **Instance ID** | auto | Tells apart servers that share an API key. Made from the hostname and plugin folder if empty. |
| **Forward Limited Chat** | `false` | `true` also sends chat that doesn't reach everyone online. See [Chat and broadcasts](#chat-and-broadcasts). |
| **Proxy Chat** | `false` | On a proxy: `true` sends chat to the forum from the proxy. See [Proxies](#proxies). |
| **Broadcasts** | `true` | `false` stops `/say`, announcements and other broadcasts from being sent. |
| **Placeholders** | none | Placeholders to send with the status. See [Placeholders](#placeholders). |
| **Linked Groups** | none | See [Linked groups](#linked-groups). |
| **Require Linking** | `off` | `off`, `nice` or `strict`. See [Require linking](#require-linking). |
| **Linking Grace Days** | `7` | Days an unlinked player may play in `nice` mode. Fractions work. |
| **Commands While Unlinked** | `link` | Commands a held-back player may still use. See [Require linking](#require-linking). |
| **SocketIO Address**, **Transports**, **Namespace** | | Advanced. Only change these if the forum serves socket.io somewhere unusual. |

An address without `http://` or `https://` gets `https://`, unless it's local (`localhost:4567`, `192.168.1.20:4567`), which gets `http://`. With an `http://` address that isn't local the API key is sent unencrypted, and the plugin warns about it.

### Chat and broadcasts

The forum may be public, so on Bukkit and Sponge only chat that reaches every online player is sent. A message that a chat plugin limits to a channel, staff, a party or nearby players stays in game. Set **Forward Limited Chat** to `true` to send it anyway.

- Ignoring a player limits their chat too: with EssentialsX and similar plugins, nothing a player says is sent while someone online ignores them.
- A chat plugin that takes everyone off a message and delivers it itself makes all chat look limited.
- A staff message still looks public while only staff are online, as it reaches everyone. If staff talk through a channel of a chat plugin, make sure that the plugin cancels the chat event, or don't use it with nobody else on.
- Mod loaders don't say who gets a message. Chat that another mod cancels isn't sent, and all other chat is.

On Bukkit, plugins' broadcasts are sent only if they reach everyone and at least one player who isn't staff (an operator, or with `nodebb.admin`) is online. So a public announcement isn't sent while only staff are online. A notice for moderators who are neither can still be sent if nobody else is on: give them `nodebb.admin`, which also allows `/nodebb`, or turn **Broadcasts** off.

On Bukkit and Sponge, vanished players are left out of the player list and count, and their joins and quits aren't sent. A player who vanishes while online leaves the forum's list within a second, as if they quit, and one who reappears returns to it, as if they joined.

### Messages

Player-facing messages are in `messages.yml` next to `settings.yml`. Each is a line or a list of lines; `[]` sends nothing. Use `&` for colors. Available everywhere: `%forumname%`, `%forumurl%`. Also `%message%` in `notification` and `%time%` in `link-required-soon`. Edit them in game with `/nodebb messages`. `link-wait` is shown to a player who repeats `/link` too soon.

When an update changes a default, unchanged messages take the new default and customized ones are kept. Don't edit `messages-defaults.yml`; it tracks which is which.

## Commands

| Command | Description |
|---|---|
| `/link` | Sends the player a link that connects them to the forum account they're logged in with. Everyone can use it, once every 5 seconds. |
| `/nodebb` | Lists commands. Needs `nodebb.admin` (or operator level 2 on mod loaders). |
| `/nodebb reload` | Reloads settings and reconnects. |
| `/nodebb url [url]` | Shows or sets the forum URL. |
| `/nodebb key [key]` | Shows the end of the API key, or sets it. |
| `/nodebb name [name]` | Shows or sets the forum name. |
| `/nodebb role [standalone\|proxy\|backend]` | Shows or sets the role. |
| `/nodebb servername [name\|none]` | Shows or sets the backend's name on its proxy. |
| `/nodebb settings` | Shows the connection status and settings. |
| `/nodebb messages [name] [text\|none\|reset]` | Lists, shows or changes messages. Use `\n` between lines. `/nodebb messages reset` resets all. |
| `/nodebb syncgroups` | Sends every permission group and its members to the forum. |
| `/nodebb debug` | Toggles verbose logging. |

## Platforms

### Sponge

Sponge reports the same as Bukkit, except the world type. World names are keys like `overworld`. Prefixes, suffixes and groups come from the permission plugin's `prefix` and `suffix` options and the player's parent groups.

### Mod loaders

Fabric, Quilt, NeoForge and MinecraftForge report joins, quits, chat, `/say`, scoreboards, TPS, the mod list and the built-in placeholders. Prefixes aren't sent. Linked groups need LuckPerms. Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api).

### Proxies

On Velocity or BungeeCord, the proxy reports the players on the whole network, the MOTD, icon, plugins and the list of backend servers. It handles `/link` for every server behind it. Proxy broadcasts (`/alert`, `/alertraw`, Velocity's `/broadcast`) go to the forum's chat.

With LuckPerms on the proxy, prefixes and groups come from the proxy's LuckPerms. In LuckPerms' contexts, `server` is the proxy's own name and `world` is the backend the player is on, so set prefixes globally or for `world=<backend>`, or share LuckPerms' database with the backends.

A proxy doesn't send chat unless **Proxy Chat** is `true`. It can't tell what the servers behind it do with a message, so private channels and messages that a server blocks would reach the forum. Install the plugin on the servers to send chat from there, or turn **Proxy Chat** on if all chat on the network is public.

Give the proxy its own server entry on the forum. If the proxy and its backends must share an API key, set each one's role so nothing is reported twice:

| Role | Reports |
|---|---|
| `standalone` | Everything. On a proxy, chat only with **Proxy Chat**. |
| `proxy` | Joins, quits and status. Chat is left to the backends, whatever **Proxy Chat** is. |
| `backend` | Chat, plus TPS, world, scoreboards, placeholders and plugins every minute. Set **Server Name** to its name on the proxy so the forum can match them. Needs a forum with yariplus/nodebb-plugin-minecraft-integration#186. |

#### Several proxies

Install the plugin on every proxy and give them all the same server entry and API key. The forum shows the players of every proxy that reported in the last two minutes. In containers that get recreated, set **Instance ID** so each proxy keeps its identity. This needs a forum with yariplus/nodebb-plugin-minecraft-integration#183, #184 and #185; with an older forum, give each proxy its own entry.

With ValioBungee installed, each proxy reports the whole network, so it works even if only one proxy runs the plugin.

## Linked groups

Forum groups follow the permission groups listed in **Linked Groups**, for players linked with `/link`:

```yaml
General:
  Linked Groups:
  - builder
  - name: vip
    inherited: true
    direction: both
  - staff: {direction: to-server}
```

- On connect, the forum creates a group for each, with the group's prefix as its badge, or links an existing group of the same name. Groups with forum powers, like `administrators` and `Global Moderators`, are never linked.
- When a linked player joins, their forum groups are updated. With LuckPerms this happens immediately on any change. `/nodebb syncgroups` updates everyone, online or not.
- Unlinking a player removes the groups only that player gave.
- Taking a group off the list, or emptying the list, stops the sync at the next connect or `/nodebb reload`. The forum group and its members stay as they are.

| Option | Values |
|---|---|
| `inherited` | `true` to include players who get the group through another group. Default `false`. |
| `direction` | `to-forum` (default): server changes reach the forum, forum changes are reverted. `both`: changes go both ways. `to-server`: forum changes reach the server, server changes don't reach the forum. |

With `both` or `to-server`, players the forum already has in a group are added on the server when they link, join, or on `/nodebb syncgroups`. Back sync only adds players; removing one takes a forum admin's change while the server is connected. Anyone who can edit these groups on either side can grant them, so only use back sync for groups both sides may hand out.

Groups are read from LuckPerms if installed, otherwise Vault on Bukkit or the permission service on Sponge. Without LuckPerms, changes reach the forum when players join or on `/nodebb syncgroups`. PowerRanks through Vault is read-only. Mod loaders and proxies need LuckPerms, which has no build for Forge 1.7.10, 1.12.2 or 1.16.5.

Requires a forum with yariplus/nodebb-plugin-minecraft-integration#188 (and #190 for back sync catch-up).

> Upgrading: plain group names used to sync both ways. They're now `to-forum` only. Write `{name: vip, direction: both}` to keep the old behaviour.

## Require linking

```yaml
General:
  Require Linking: nice
  Linking Grace Days: 7
  Commands While Unlinked:
  - link
```

- `off`: nothing happens.
- `nice`: unlinked players are reminded on join and held back once the grace period ends.
- `strict`: unlinked players are held back from their first join.

A held-back player can look around, chat and run the allowed commands, but can't move, build, interact, use items or other commands, and can't be hurt. They're freed as soon as the forum reports the link. Players with `nodebb.link.exempt` are never held back (operators by default).

A name in **Commands While Unlinked** allows only the plain command: `spawn` allows `/spawn`, but not `/otherplugin:spawn`. To allow a command by its full name, list that too, such as `essentials:spawn`. `/nodebbintegration:link` works when `link` is listed.

First joins are stored in `first-joins.yml`. Remove a player from it to reset their grace period. If the forum can't be reached, nobody is held back until it answers.

Supported on Bukkit and Sponge. On Fabric and NeoForge, movement, blocks and entity use are blocked; NeoForge also blocks commands. On MinecraftForge 1.16.5+, only movement is blocked. Not supported on Forge 1.12.2 and 1.7.10, or on proxies (turn it on on the backends instead).

## Placeholders

Placeholders listed in **Placeholders** are sent with the status every minute. Up to 100, values cut to 256 characters. Percent signs are optional.

Built in, on every platform:

| Placeholder | Value |
|---|---|
| `server_online` | Players online |
| `server_max_players` | Player limit |
| `server_name` | Server software, like `Paper` or `Velocity` |
| `server_version` | Its version |
| `server_tps` | Ticks per second (not on proxies) |
| `server_count` | Number of backend servers (proxies only) |

Also:

- **Bukkit:** any PlaceholderAPI placeholder, such as `vault_eco_balance_top_1`.
- **Velocity:** any global MiniPlaceholders tag without brackets, like `velocity_online_players`, or `name:argument`.
- **Sponge:** Sponge placeholders by key, like `sponge:name`. Text after a second colon is the argument.

## Development

See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for building, the module layout, testing and releases.

## License

CC0 or MIT.
