package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginMessages;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.ranks.RankProvider;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Created by Yari on 4/17/2016.
 */
public abstract class MinecraftServerCommon implements IMinecraftServerCommon {

    // Base methods are implemented by the actual server.
    abstract public void sendMessage(Object receiver, String message);
    abstract public void sendConsoleMessage(String message);

    /**
     * Sends a web address the receiver can click to open.
     * Servers that can't make text clickable send it as plain text.
     */
    public void sendLink(Object receiver, String url) {
        sendMessage(receiver, url);
    }

    abstract public String translateColors(String string);
    abstract public String removeColors(String string);

    // What follows is optional: a proxy has no worlds, tick rate, scoreboards or
    // permission groups. Null and empty values are left out of what is sent to the forum.
    @Override public String getTPS() { return null; }
    @Override public String getWorldType() { return null; }
    @Override public String getWorldName() { return null; }
    @Override public String getServerIcon() { return ""; }
    @Override public String getPlayerPrefix(Object player) { return null; }
    @Override public JSONArray getScoreboards() { return new JSONArray(); }

    /** The mods on a modded server, as {name, version}, or null where there are none. */
    public List<JSONObject> getModList() { return null; }

    /** The names of the servers behind a proxy, or null on a server. */
    public List<String> getServerNames() { return null; }

    /**
     * A placeholder's value from the platform's placeholder plugin, by name
     * without the percent signs, or null if it can't be resolved there. The
     * built-in placeholders are tried after this.
     */
    public String resolvePlaceholder(String name) { return null; }

    /** The online player with this id, as the object sendMessage takes, or null. */
    public Object getOnlinePlayer(UUID id) { return null; }

    /** Whether an online player is vanished, and so not shown on the forum. */
    public boolean isHidden(Object player) { return false; }

    // The permission groups of the platform's own permissions API, used when
    // LuckPerms is not installed. Null if there is none.
    public RankProvider getPlatformRanks() { return null; }
    @Override public JSONObject getOfflinePlayers() { return new JSONObject(); }

    // Send one of the messages in messages.yml, a line at a time.
    @Override
    public final void sendMessage(final Object receiver, Message message) {
        sendMessage(receiver, PluginMessages.get(message));
    }
    @Override
    public final void sendMessage(final Object receiver, Message message, Map<String, String> vars) {
        sendMessage(receiver, PluginMessages.get(message, vars));
    }

    // Send message list.
    @Override
    public final void sendMessage(final Object receiver, List<String> messages) {
        for (String message : messages) {
            sendMessage(receiver, message);
        }
    }
    @Override
    public final void sendConsoleMessage(List<String> messages) {
        for (String message : messages) {
            sendConsoleMessage(message);
        }
    }
    @Override
    public final void sendMessageToOps(List<String> messages) {
        for (String message : messages) {
            sendMessageToOps(message);
        }
    }
}
