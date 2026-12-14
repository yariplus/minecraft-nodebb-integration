package com.radiofreederp.nodebbintegration;

import java.util.Locale;

/**
 * Placeholders every platform can resolve without a placeholder plugin. They
 * are named as in PlaceholderAPI's Server expansion, so that one list of
 * placeholders works on servers and proxies alike. A placeholder plugin's
 * value comes first, where there is one.
 */
public final class BuiltInPlaceholders {

    private BuiltInPlaceholders() {}

    /** The value, or null if this is not a built-in placeholder or has no value here. */
    public static String resolve(MinecraftServerCommon server, String name) {
        switch (name.toLowerCase(Locale.ROOT)) {
            case "server_online":      return String.valueOf(server.getOnlinePlayers());
            case "server_max_players": return String.valueOf(server.getMaxPlayers());
            case "server_name":        return server.getServerName();
            case "server_version":     return server.getVersion();
            case "server_tps":         return server.getTPS(); // Null on proxies, which have no ticks.
            case "server_count": {
                java.util.List<String> servers = server.getServerNames();
                return servers == null ? null : String.valueOf(servers.size());
            }
            default: return null;
        }
    }
}
