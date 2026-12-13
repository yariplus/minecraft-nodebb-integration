# What still needs work

Last updated 2026-12-13, at version 0.9.0-alpha.1.

## Not yet confirmed by testing

- **Chat and quit through a proxy.** With a Velocity proxy in `proxy` role and a Paper server in `backend` role, chat should reach the forum once (from Paper) and quit once (from the proxy). Both were lost to forum restarts during the test and need another pass.
- **Forum-to-server web chat** (`eventWebChat`), on Bukkit and on Velocity.
- **Vault prefixes and groups**, and scoreboard entries with real scores.
- **Other servers.** Only Paper 1.21.11 and Velocity 4.3.1 have been run. Plain Spigot and 26.x servers are untried.

## Known gaps

- **Events sent while disconnected are dropped.** Joins, quits and chat are not queued for when the forum comes back. The plugin retries after 5, 10, 20 and 40 seconds, then every minute.
- **Velocity reports no prefixes or groups.** This needs a LuckPerms hook.
- **`backend` role sends chat only.** A server that shares an API key with a proxy cannot report its TPS, world or scoreboards. Fixing this needs the forum plugin to accept a partial status. Until then, give each instance its own API key.
- **Paper logs an exception on shutdown.** `SocketIOClient.closeSocket()` closes the socket on the socket library's own thread, which runs after Paper has closed the plugin's jar, so it fails with `zip file closed`. The connection still ends.
- **Folia is not supported.** The Bukkit plugin uses the Bukkit scheduler.
- **`syncgroups` does nothing useful.** The forum plugin has the `ranksWithMembers` and `offlinePlayers` routes commented out.

## Other platforms

The Sponge, Forge and BungeeCord sources in this repository predate NodeBB v4 and are left out of the build. Plugin platforms (BungeeCord, Sponge) should be added to the universal jar's `platforms` list once ported. Mod loaders are tied to Minecraft versions, so they should get their own jar for each version instead. Suggested order:

1. **BungeeCord.** Reuses most of the Velocity module. BungeeCord is still maintained; Waterfall is not.
2. **Bedrock, through Geyser and Floodgate.** Mostly forum-side handling of Floodgate names and UUIDs.
3. **NeoForge and Fabric,** sharing one module for the vanilla code. Whether their Gradle plugins work with this build's Gradle and JDK is unchecked.
4. **Sponge** (API 17).

## Depends on the forum plugin

These are fixed in nodebb-plugin-minecraft-integration, not here:

- The link page should ask for confirmation, send logged-out users to log in, delete the key after use, and show a page for an expired key.
- Expired avatars should be fetched before the page is sent.
- Accepting a partial status, for the `backend` role above.
