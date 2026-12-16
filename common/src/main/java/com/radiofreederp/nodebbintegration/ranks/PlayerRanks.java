package com.radiofreederp.nodebbintegration.ranks;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONObject;

import java.util.UUID;

/**
 * A player's prefix and groups from LuckPerms, for platforms with no
 * permissions API of their own: the proxies. Without LuckPerms, nothing.
 */
public final class PlayerRanks {
    private PlayerRanks() {}

    private static Boolean installed;
    private static boolean warned = false;

    // Without naming LuckPermsPlayers, which can't be loaded without LuckPerms.
    private static boolean luckPermsInstalled() {
        if (installed == null) {
            try {
                Class.forName("net.luckperms.api.LuckPermsProvider", false, PlayerRanks.class.getClassLoader());
                installed = true;
            } catch (Throwable e) {
                installed = false;
            }
        }
        return installed;
    }

    /** The online player's prefix in LuckPerms, or null. */
    public static String getPrefix(UUID id) {
        if (!luckPermsInstalled()) return null;
        try {
            return LuckPermsPlayers.getPrefix(id);
        } catch (Throwable e) {
            fail(e);
            return null;
        }
    }

    /** Adds the online player's prefix, suffix, primaryGroup and groups from LuckPerms. */
    public static void addTo(JSONObject player, UUID id) {
        if (!luckPermsInstalled()) return;
        try {
            LuckPermsPlayers.addTo(player, id);
        } catch (Throwable e) {
            fail(e);
        }
    }

    private static void fail(Throwable e) {
        // LuckPerms not loaded yet, or failed to load: IllegalStateException.
        if (e instanceof IllegalStateException) return;
        if (!warned) {
            warned = true;
            Logger.error("Could not get a player's prefix and groups from LuckPerms: " + e);
        }
        if (PluginConfig.getDebug()) e.printStackTrace();
    }
}
