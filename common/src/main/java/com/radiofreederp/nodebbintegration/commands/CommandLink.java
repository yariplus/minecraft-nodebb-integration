package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.Messages;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONException;
import org.json.JSONObject;

public class CommandLink extends MinecraftCommand {

    public CommandLink() {
        super();
    }

    @Override
    public boolean doCommand(final Object sender, String pkey, String uuid, String name) {

        // If we're not connected, don't do anything.
        if (SocketIOClient.disconnected()) {
            server.sendMessage(sender, Messages.DISCONNECTED);
            return true;
        }

        server.sendMessage(sender, "Linking...");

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
                server.sendMessage(sender, error);
                return;
            }

            Object data = SocketIOClient.getResult(res);
            String key = data instanceof JSONObject ? ((JSONObject) data).optString("key", "") : "";

            if (key.isEmpty()) {
                Logger.error("The forum did not send a link key.");
                server.sendMessage(sender, Messages.FAIL_RES);
                return;
            }

            String url = config.getForumURL();
            if (!url.endsWith("/")) url += "/";

            server.sendMessage(sender, Messages.LINK);
            server.sendMessage(sender, url + "m/link/" + key);
        });

        return true;
    }
}
