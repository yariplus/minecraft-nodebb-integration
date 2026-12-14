package com.radiofreederp.nodebbintegration;

import com.imaginarycode.minecraft.redisbungee.AbstractRedisBungeeAPI;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The players on every proxy of a network kept in step by RedisBungee (now
 * named ValioBungee), on BungeeCord or Velocity. With it, each proxy reports
 * the whole network, so proxies that share an API key send the same status
 * instead of replacing each other's.
 *
 * Only call this after the proxy says the plugin is loaded: without it, these
 * classes can't be found.
 */
public final class RedisBungeeHook {
    private RedisBungeeHook() {}

    // Report a failure once, not every minute.
    private static boolean failed = false;

    /** The number of players on the whole network, or -1 if RedisBungee can't say. */
    public static int getPlayerCount() {
        try {
            return AbstractRedisBungeeAPI.getAbstractRedisBungeeAPI().getPlayerCount();
        } catch (Throwable e) {
            fail(e);
            return -1;
        }
    }

    /**
     * The players on the network's other proxies, those not in {@code localPlayers}.
     * The players on this proxy are left to the caller, which knows more about them.
     * Returns an empty list if RedisBungee can't say.
     */
    public static List<JSONObject> getOtherPlayers(Set<UUID> localPlayers) {
        List<JSONObject> players = new ArrayList<>();

        try {
            AbstractRedisBungeeAPI api = AbstractRedisBungeeAPI.getAbstractRedisBungeeAPI();

            // Only methods with Java's own types: RedisBungee's BungeeCord jar
            // carries a relocated copy of Guava, so its Guava types differ by platform.
            for (UUID id : api.getPlayersOnline()) {
                if (localPlayers.contains(id)) continue;

                // From RedisBungee's cache or Redis, never from Mojang.
                String name = api.getNameFromUuid(id, false);
                if (name == null) continue;

                JSONObject player = new JSONObject();
                player.put("name", name);
                player.put("displayName", name);
                player.put("id", id.toString());

                // Which server behind the network's proxies they are on, once they are on one.
                String server = api.getServerNameFor(id);
                if (server != null) player.put("server", server);

                players.add(player);
            }
        } catch (Throwable e) {
            fail(e);
            return new ArrayList<>();
        }

        return players;
    }

    private static void fail(Throwable e) {
        if (failed) return;
        failed = true;
        Logger.notice("Could not get the network's players from RedisBungee, reporting only this proxy's: " + e);
    }
}
