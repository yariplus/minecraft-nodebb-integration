package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CommandLink extends MinecraftCommand {

    public CommandLink() {
        super();
    }

    @Override
    public boolean doCommand(final Object sender, String pkey, String uuid, String name) {

        // If we're not connected, don't do anything.
        if (SocketIOClient.disconnected()) {
            server.sendMessage(sender, Message.DISCONNECTED);
            return true;
        }

        server.sendMessage(sender, Message.LINKING);

        // Construct request object.
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", uuid);
            obj.put("name", name);
            obj.put("prefix", server.getPlayerPrefix(sender));
        } catch (JSONException e) {
            e.printStackTrace();
            return true;
        }

        Logger.log("Sending link command");

        SocketIOClient.emit("keygen", obj, res -> {

            Logger.log("Received link callback");

            String error = SocketIOClient.getError(res);
            if (error != null) {
                server.sendMessage(sender, PluginMessages.literal(error));
                return;
            }

            Object data = SocketIOClient.getResult(res);
            JSONObject result = data instanceof JSONObject ? (JSONObject) data : new JSONObject();
            String key = result.optString("key", "");

            if (key.isEmpty()) {
                Logger.error("The forum did not send a link key.");
                server.sendMessage(sender, Message.FAIL_RESPONSE);
                return;
            }

            // The forum users the player is linked to already. Forums older
            // than this list send none, and the player only gets the link.
            List<String> linked = linkedUsers(result);

            if (!linked.isEmpty()) {
                server.sendMessage(sender, Message.ALREADY_LINKED, Collections.singletonMap("%users%", String.join(", ", linked)));

                if (!result.optBoolean("linkAnother", true)) {
                    server.sendMessage(sender, Message.UNLINK_FIRST);
                    return;
                }
            }

            String url = config.getForumURL();
            if (!url.endsWith("/")) url += "/";

            server.sendMessage(sender, linked.isEmpty() ? Message.LINK : Message.LINK_ANOTHER);
            server.sendLink(sender, url + "m/link/" + key);
        });

        return true;
    }

    /** The names in the forum's list of users the player is linked to, if it sent one. */
    static List<String> linkedUsers(JSONObject result) {
        List<String> names = new ArrayList<>();
        JSONArray linked = result.optJSONArray("linked");
        if (linked == null) return names;

        for (int i = 0; i < linked.length(); i++) {
            String name = linked.optString(i, "").trim();
            if (!name.isEmpty()) names.add(name);
        }
        return names;
    }
}
