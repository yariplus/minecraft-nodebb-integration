package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.ranks.GroupSync;
import com.radiofreederp.nodebbintegration.socketio.ESocketEvent;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.utils.Doable;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MinecraftServerEvents {

    // The players reported as joined and not yet as quit, by id. A server
    // shutting down disconnects its players after the plugin's connection
    // closed, or not at all, so their quits are sent from here instead.
    private static final Map<String, JSONObject> joined = new ConcurrentHashMap<>();

    /**
     * The players reported as joined and not yet as quit, forgotten as they
     * are returned. Each is the quit event's data.
     */
    public static List<JSONObject> takeJoinedPlayers() {
        List<JSONObject> players = new ArrayList<>();
        for (String id : new ArrayList<>(joined.keySet())) {
            JSONObject player = joined.remove(id);
            if (player != null) players.add(player);
        }
        return players;
    }

    private static void sendEvent(final String socketEvent, final JSONObject data, final Doable res) {

        // Send socket event to the forum.
        SocketIOClient.emit(socketEvent, data, args -> {

            // Errors are logged by the socket client.
            if (SocketIOClient.getError(args) != null) return;

            Object result = SocketIOClient.getResult(args);

            if (result == null) {
                Logger.log(socketEvent + " callback no response object found.");
            } else if (res != null) {
                res.doit(result);
            }
        });
    }

    public static void onPlayerJoin(final Object player, final JSONObject data) {
        // Whatever the role: each instance may have its own permissions.
        GroupSync.onPlayerJoin(data.optString("id", null), data.optString("name", null));

        if (!PluginConfig.instance.getRole().sendsJoinQuit()) return;

        final String socketEvent = ESocketEvent.PLAYER_JOIN;

        // The forum adds the player to this instance's players until its next status.
        data.put("instance", PluginConfig.instance.getInstanceId());

        String id = data.optString("id", "");
        if (!id.isEmpty()) joined.put(id, new JSONObject(data.toString()));

        sendEvent(socketEvent, data, object -> {
            // The forum only describes the linked user in some versions, say nothing if it didn't.
            if (!(object instanceof JSONObject)) return;

            JSONObject resObj = (JSONObject) object;
            if (!resObj.has("user")) return;

            boolean linked = resObj.optJSONObject("user") != null;
            LinkRequirement.onJoinReply(parseUUID(data.optString("id", "")), linked);

            // Inform the player.
            if (linked) {
                NBBPlugin.instance.getMinecraftServer().sendMessage(player, Message.JOIN_LINKED);
            } else {
                NBBPlugin.instance.getMinecraftServer().sendMessage(player, Message.JOIN_UNLINKED);
            }
        });
    }

    public static void onPlayerQuit(final Object player, final JSONObject data) {
        if (!PluginConfig.instance.getRole().sendsJoinQuit()) return;

        joined.remove(data.optString("id", ""));

        final String socketEvent = ESocketEvent.PLAYER_QUIT;

        sendEvent(socketEvent, data, null);
    }

    public static void onPlayerChat(final String id, final String name, final String message) {
        if (!PluginConfig.instance.getRole().sendsChat()) return;
        if (SocketIOClient.disconnected()) return;

        JSONObject data = new JSONObject();
        data.put("id", id);
        data.put("name", name);
        data.put("message", message);
        data.put("date", System.currentTimeMillis());

        sendEvent(ESocketEvent.PLAYER_CHAT_EVENT, data, null);
    }

    /**
     * A message sent to everyone on the server, such as /say or a plugin's
     * announcement. It only exists on the instance that sent it, so it is sent
     * whatever this instance's role is.
     *
     * @param name Where it came from, such as "Server", or null.
     */
    public static void onBroadcast(final String name, final String message) {
        if (message == null || message.trim().isEmpty()) return;
        if (SocketIOClient.disconnected()) return;

        JSONObject data = new JSONObject();
        data.put("type", "broadcast");
        if (name != null && !name.isEmpty()) data.put("name", name);
        data.put("message", message);
        data.put("date", System.currentTimeMillis());

        sendEvent(ESocketEvent.PLAYER_CHAT_EVENT, data, null);
    }

    /**
     * A forum notification for a linked player: {id, name, message, url, unread}.
     * Shown to the player if they are on this server.
     */
    public static void onNotification(final Object args) {
        if (!(args instanceof JSONObject)) return;
        final JSONObject data = (JSONObject) args;

        final UUID id = parseUUID(data.optString("id", ""));
        final String message = data.optString("message", "");
        final String url = data.optString("url", "");
        if (id == null || message.isEmpty()) return;

        // Socket events arrive on the socket's own thread.
        NBBPlugin.instance.runTask(() -> {
            MinecraftServerCommon server = NBBPlugin.instance.getMinecraftServer();

            Object player = server.getOnlinePlayer(id);
            if (player == null) return;

            server.sendMessage(player, Message.NOTIFICATION, Collections.singletonMap("%message%", message));
            if (!url.isEmpty()) server.sendLink(player, url);
        });
    }

    /** The forum says a player was linked or unlinked: {id, linked}. */
    public static void onPlayerLink(final Object args) {
        if (!(args instanceof JSONObject)) return;
        final JSONObject data = (JSONObject) args;

        final UUID id = parseUUID(data.optString("id", ""));
        if (id == null || !data.has("linked")) return;

        LinkRequirement.onLinkChange(id, data.optBoolean("linked", false));
    }

    // The forum may send ids with or without dashes.
    private static UUID parseUUID(String id) {
        if (id.length() == 32) {
            id = id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-" + id.substring(16, 20) + "-" + id.substring(20);
        }
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
