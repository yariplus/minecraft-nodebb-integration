package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface IMinecraftServerCommon {

    // Text may use & color codes. Messages players see are in messages.yml:
    // send those with sendMessage(receiver, Message) so they can be changed.
    void sendMessage(Object receiver, String message);
    void sendMessage(Object receiver, List<String> messages);
    void sendMessage(Object receiver, Message message);
    void sendMessage(Object receiver, Message message, Map<String, String> vars);

    void sendConsoleMessage(String message);
    void sendConsoleMessage(List<String> messages);

    void sendMessageToOps(String message);
    void sendMessageToOps(List<String> messages);

    String translateColors(String string);
    String removeColors(String string);

    String getTPS();

    ArrayList<JSONObject> getPlayerList();
    ArrayList<JSONObject> getPluginList();

    JSONObject getPlayerJSON(Object _player);

    String getVersion();
    String getServerName();

    String getServerIcon();

    String getWorldType();
    String getWorldName();

    String getMotd();

    String getPlayerPrefix(Object player);

    int getOnlinePlayers();
    int getMaxPlayers();

    JSONObject getGroups();
    JSONObject getGroupsWithMembers();
    JSONObject getOfflinePlayers();

    JSONArray getScoreboards();
}
