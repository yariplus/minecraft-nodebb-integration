package com.radiofreederp.nodebbintegration.tasks;

import com.radiofreederp.nodebbintegration.BuiltInPlaceholders;
import com.radiofreederp.nodebbintegration.MinecraftServerCommon;
import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationPlugin;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.socketio.ESocketEvent;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class TaskStatus implements Runnable {

    private final MinecraftServerCommon server;
    private static TaskStatus instance;

    public TaskStatus(NodeBBIntegrationPlugin plugin){
        instance = this;
        this.server = plugin.getMinecraftServer();

        plugin.runTaskTimer(instance, 20 * 5, 20 * 60);
    }

    // The forum keeps up to 100 placeholders, named with letters, digits and _ . : -
    // up to 64 characters, with values up to 256 characters.
    private static final Pattern PLACEHOLDER_NAME = Pattern.compile("[A-Za-z0-9_.:-]{1,64}");
    private static final int MAX_PLACEHOLDERS = 100;
    private static final int MAX_PLACEHOLDER_LENGTH = 256;

    private final Set<String> unresolved = new HashSet<>();

    private JSONObject getPlaceholders() {
        JSONObject placeholders = new JSONObject();

        for (String name : PluginConfig.instance.getPlaceholders()) {
            if (placeholders.length() >= MAX_PLACEHOLDERS) break;

            // Accept names written with their percent signs too.
            name = name.trim();
            if (name.length() > 1 && name.startsWith("%") && name.endsWith("%")) name = name.substring(1, name.length() - 1);
            if (!PLACEHOLDER_NAME.matcher(name).matches()) continue;

            String value = server.resolvePlaceholder(name);
            if (value == null) value = BuiltInPlaceholders.resolve(server, name);
            if (value == null) {
                // Said once for each name, not every minute.
                if (unresolved.add(name)) Logger.error("The placeholder " + name + " in settings.yml could not be resolved, so it is not sent.");
                continue;
            }

            placeholders.put(name, value.length() > MAX_PLACEHOLDER_LENGTH ? value.substring(0, MAX_PLACEHOLDER_LENGTH) : value);
        }

        return placeholders;
    }

    public static TaskStatus getTask () {
        return instance;
    }

    @Override
    public void run() {
        if (SocketIOClient.disconnected()) {
            SocketIOClient.connect();
            return;
        }

        if (PluginConfig.instance.getRole().sendsBackendStatus()) {
            sendBackendStatus();
            return;
        }

        if (!PluginConfig.instance.getRole().sendsStatus()) return;

        final String socketEvent = ESocketEvent.SERVER_STATUS;

        Logger.log("Constructing JSON Object for " + socketEvent + "...");

        JSONObject obj = new JSONObject();
        List<JSONObject> players;
        List<String> servers;

        try {
            MinecraftServerEvents.onStatusStarted();
            players = server.getPlayerList();

            obj.put("timestamp", System.currentTimeMillis());

            // So that the forum can show the players of every proxy sharing this API key.
            obj.put("instance", PluginConfig.instance.getInstanceId());

            obj.put("tps", server.getTPS());
            obj.put("version", server.getVersion());
            obj.put("name", server.getServerName());
            obj.put("gametype", server.getWorldType());
            obj.put("map", server.getWorldName());
            obj.put("motd", server.getMotd());

            obj.put("players", players);
            obj.put("onlinePlayers", server.getOnlinePlayers());
            obj.put("maxPlayers", server.getMaxPlayers());

            obj.put("plugins", server.getPluginList());

            // A modded server lists its mods apart, for the forum to show as mods.
            List<JSONObject> mods = server.getModList();
            if (mods != null) obj.put("mods", new JSONArray(mods));

            obj.put("icon", server.getServerIcon());

            obj.put("objectives", server.getScoreboards());

            // A proxy lists its servers, so that those with nobody on them are shown too.
            servers = server.getServerNames();
            if (servers != null) obj.put("servers", new JSONArray(servers));

            JSONObject placeholders = getPlaceholders();
            if (placeholders.length() > 0) obj.put("placeholders", placeholders);

        } catch (Exception e) {
            Logger.log("Error constructing JSON Object for " + socketEvent);
            e.printStackTrace();
            return;
        }

        SocketIOClient.emit(socketEvent, obj, null);

        if (servers == null && PluginConfig.instance.getRole().sendsJoinQuit()) MinecraftServerEvents.onStatusSent(players);
    }

    // Behind a proxy that shares the API key: only what the proxy can't know.
    // The players, their counts and limit, the server list, MOTD, icon and
    // version are the proxy's. Sent as its own event, so that a forum that
    // doesn't know it refuses it instead of taking it for a full status.
    private void sendBackendStatus() {
        final String socketEvent = ESocketEvent.BACKEND_STATUS;

        // Refused by this forum: tried again after the next connect.
        if (SocketIOClient.refused(socketEvent)) return;

        JSONObject obj = new JSONObject();

        try {
            obj.put("timestamp", System.currentTimeMillis());
            obj.put("instance", PluginConfig.instance.getInstanceId());

            // Its name on the proxy, such as lobby. Empty if not set.
            obj.put("server", PluginConfig.instance.getProxyServerName());
            obj.put("name", server.getServerName());

            obj.put("tps", server.getTPS());
            obj.put("gametype", server.getWorldType());
            obj.put("map", server.getWorldName());

            obj.put("plugins", server.getPluginList());
            List<JSONObject> mods = server.getModList();
            if (mods != null) obj.put("mods", new JSONArray(mods));

            obj.put("objectives", server.getScoreboards());

            JSONObject placeholders = getPlaceholders();
            if (placeholders.length() > 0) obj.put("placeholders", placeholders);
        } catch (Exception e) {
            Logger.log("Error constructing JSON Object for " + socketEvent);
            e.printStackTrace();
            return;
        }

        SocketIOClient.emit(socketEvent, obj, null);
    }
}
