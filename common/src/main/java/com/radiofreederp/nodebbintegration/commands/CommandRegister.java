package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONException;
import org.json.JSONObject;

public class CommandRegister extends MinecraftCommand {

    public CommandRegister() {
        super();
    }

    @Override
    public boolean doCommand(final Object sender, String pkey, String uuid, String name) {
        // If no key, remind them how to use the command.
        if (pkey == null || pkey.isEmpty()) {
            server.sendMessage(sender, Message.REGISTER_HELP);
            return true;
        }

        // Trim the prefix "key-" from the key.
        if (pkey.startsWith("key-")) pkey = pkey.substring(4);

        // If we're not connected, don't do anything.
        if (SocketIOClient.disconnected()) {
            server.sendMessage(sender, Message.DISCONNECTED);
            return true;
        }

        server.sendMessage(sender, Message.REGISTER);

        // Construct request object.
        JSONObject obj = new JSONObject();
        try {
            obj.put("id", uuid);
            obj.put("name", name);
            obj.put("pkey", pkey);
            obj.put("prefix", server.getPlayerPrefix(sender));
        } catch (JSONException e) {
            e.printStackTrace();
            return true;
        }

        Logger.log("Sending commandRegister");

        SocketIOClient.emit("commandRegister", obj, res -> {

            Logger.log("Received commandRegister callback");

            // The forum answers with an error code, or {result: "REGISTER"}.
            String result = SocketIOClient.getError(res);

            if (result == null) {
                Object data = SocketIOClient.getResult(res);
                result = data instanceof JSONObject ? ((JSONObject) data).optString("result", "BADRES") : "BADRES";
            }

            switch (result) {
                case "REGISTER":
                    server.sendMessage(sender, Message.REGISTER_SUCCESS);
                    break;
                case "FAILKEY":
                    server.sendMessage(sender, Message.FAIL_KEY);
                    break;
                case "FAILDB":
                    server.sendMessage(sender, Message.FAIL_FORUM);
                    break;
                case "FAILDATA":
                    server.sendMessage(sender, Message.FAIL_DATA);
                    break;
                default:
                    Logger.error("Unexpected commandRegister response: " + result);
                    server.sendMessage(sender, Message.FAIL_RESPONSE);
                    break;
            }
        });

        return true;
    }
}
