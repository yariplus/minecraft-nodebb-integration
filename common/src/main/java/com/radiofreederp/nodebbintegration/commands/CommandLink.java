package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.utils.Logger;
import io.socket.client.Ack;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CommandLink extends MinecraftCommand {

    // Shared, as some platforms make a new CommandLink for each use.
    private static final LinkCooldown COOLDOWN = new LinkCooldown(() -> System.nanoTime() / 1000000);

    private final LinkCooldown cooldown;

    public CommandLink() {
        this(COOLDOWN);
    }

    CommandLink(LinkCooldown cooldown) {
        super();
        this.cooldown = cooldown;
    }

    /** The connection was lost or replaced: requests it didn't answer hold nobody back. */
    public static void forgetPending() { COOLDOWN.allDone(); }

    // Replaced in tests, which have no forum.
    boolean disconnected() { return SocketIOClient.disconnected(); }
    boolean emit(JSONObject data, Ack ack) { return SocketIOClient.emit("keygen", data, ack); }

    @Override
    public boolean doCommand(final Object sender, String pkey, String uuid, String name) {

        // If we're not connected, don't do anything.
        if (disconnected()) {
            server.sendMessage(sender, Message.DISCONNECTED);
            return true;
        }

        if (!cooldown.start(uuid)) {
            server.sendMessage(sender, Message.LINK_WAIT);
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
            cooldown.done(uuid);
            return true;
        }

        Logger.log("Sending link command");

        boolean sent = emit(obj, res -> {
            cooldown.done(uuid);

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

            server.sendMessage(sender, linked.isEmpty() ? Message.LINK : Message.LINK_ANOTHER);
            server.sendLink(sender, config.getForumURL() + "m/link/" + key);
        });

        // Too many events wait already, or the connection was just lost.
        if (!sent) {
            cooldown.done(uuid);
            server.sendMessage(sender, disconnected() ? Message.DISCONNECTED : Message.LINK_WAIT);
        }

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
