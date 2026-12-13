package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.socketio.ESocketEvent;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.utils.Doable;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import org.json.JSONObject;

public class MinecraftServerEvents {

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
        if (!PluginConfig.instance.getRole().sendsJoinQuit()) return;

        final String socketEvent = ESocketEvent.PLAYER_JOIN;

        sendEvent(socketEvent, data, object -> {
            // The forum only describes the linked user in some versions, say nothing if it didn't.
            if (!(object instanceof JSONObject)) return;

            JSONObject resObj = (JSONObject) object;
            if (!resObj.has("user")) return;

            // Inform the player.
            if (resObj.optJSONObject("user") != null) {
                NBBPlugin.instance.getMinecraftServer().sendMessage(player, "Thanks for registering at " + PluginConfig.instance.getForumName());
            } else {
                NBBPlugin.instance.getMinecraftServer().sendMessage(player, "Use /link to connect your player to your account at " + PluginConfig.instance.getForumURL());
                //TODO: This is where we could add forced registration, or pushy limitations until registered.
            }
        });
    }

    public static void onPlayerQuit(final Object player, final JSONObject data) {
        if (!PluginConfig.instance.getRole().sendsJoinQuit()) return;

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
}
