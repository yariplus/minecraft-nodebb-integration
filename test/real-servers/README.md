# Tests on real servers

These scripts test the mod on servers set up the way a server owner would set them up, with the loader's own launcher or installer and the Java the Minecraft version needs. A bot plays on them, and the scripts check what reached the forum.

They need a NodeBB forum with nodebb-plugin-minecraft-integration, a server added to it, and that server's API key. Servers go in `run/real/<loader>-<version>` and all use port 25566, so run one at a time.

## Setting up

Install the bot once, and build the mod:

    (cd test/real-servers/bot && npm install)
    ./gradlew build

Then set up a server. `setup.sh` handles Fabric and Quilt:

    FORUM_KEY=<API key> test/real-servers/setup.sh quilt 1.20.1 --eula

It downloads the loader's server, Minecraft and Fabric API (or Quilted Fabric API, with `--qfapi`), and installs the jar built for that version. `--eula` accepts [Minecraft's EULA](https://aka.ms/MinecraftEULA) for the server. `FORUM_URL` defaults to `http://localhost:4567/`. The bot is made an operator.

`start.sh`, `check.sh` and `stop.sh` also work on a NeoForge or Forge server made with its installer in `run/real`, named the same way. Give it the same `server.properties` and `ops.json` settings as `setup.sh` writes.

## Testing

    test/real-servers/start.sh quilt-1.20.1
    NODEBB_DIR=<forum folder> test/real-servers/check.sh quilt-1.20.1
    test/real-servers/stop.sh quilt-1.20.1

`start.sh` waits until the mod connects to the forum. `check.sh` has the bot chat and run `/say`, `/link`, `/nodebb` and `/scoreboard`, then checks the forum for the chat, the `/say`, the status and the mod list. With `NODEBB_DIR` set, it also reads the scoreboard from the forum's MongoDB. Where the bot can't join a version (mineflayer goes up to 26.1), the console runs `/say` and `/nodebb` instead.

Forum web chat can't be sent from a script. Send some from the forum's chat page while the server runs, and `stop.sh` shows whether it arrived.

The forum refuses joins and quits from the bot, since it looks up the player's name at Mojang and the bot plays in offline mode.

## Quilt

`quilt.sh` runs all of the above on a Quilt server for each version that both Quilt and the mod support, by default 1.20.1, 1.21.1, 1.21.11, 26.1 and 26.3:

    FORUM_KEY=<API key> NODEBB_DIR=<forum folder> test/real-servers/quilt.sh --eula

Each server uses Fabric API, as modern Quilt packs do. 1.20.1 is also tested with Quilted Fabric API, which most of its Quilt packs use.
