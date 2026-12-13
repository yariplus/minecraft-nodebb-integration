package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.Messages;
import com.radiofreederp.nodebbintegration.utils.ConfigMap;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Arrays;

public class CommandRegister extends MinecraftCommand {

    public CommandRegister() {
        super();
    }

    @Override
    public boolean doCommand(final Object sender, String pkey, String uuid, String name) {
        final ConfigMap<String, String> vars = new ConfigMap<String, String>().add("%forumurl%", config.getForumURL()).add("%forumname%", config.getForumName());

        // If no key, remind them how to use the command.
        if (pkey == null || pkey.isEmpty()) {
            server.sendMessage(sender, Arrays.asList(Messages.HELP_REGISTER), vars);
            return true;
        }

        // Trim the prefix "key-" from the key.
        if (pkey.startsWith("key-")) pkey = pkey.substring(4);

        // If we're not connected, don't do anything.
        if (SocketIOClient.disconnected()) {
            server.sendMessage(sender, Messages.DISCONNECTED);
            return true;
        }

        server.sendMessage(sender, Messages.REGISTER, vars);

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
                    server.sendMessage(sender, Messages.REGISTER_SUCCESS, vars);
                    break;
                case "FAILKEY":
                    server.sendMessage(sender, Messages.FAIL_KEY);
                    break;
                case "FAILDB":
                    server.sendMessage(sender, Messages.FAIL_DB);
                    break;
                case "FAILDATA":
                    server.sendMessage(sender, Messages.FAIL_DATA);
                    break;
                default:
                    Logger.error("Unexpected commandRegister response: " + result);
                    server.sendMessage(sender, Messages.FAIL_RES);
                    break;
            }
        });

        return true;
    }
}
