package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.ranks.PlayerRanks;
import com.radiofreederp.nodebbintegration.utils.Logger;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.Favicon;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import net.md_5.bungee.api.config.ListenerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A proxy has no worlds, tick rate or scoreboards of its own, so those parts
 * of the status are left out. Prefixes and groups come from LuckPerms, if
 * it is installed.
 */
public class BungeeCordServer extends MinecraftServerCommon {
    public static final String ADMIN_PERMISSION = "nodebb.admin";

    private static ProxyServer proxy() {
        return ProxyServer.getInstance();
    }

    // Handle messaging.
    @Override
    public void sendMessage(Object receiver, String message) {
        ((CommandSender) receiver).sendMessage(TextComponent.fromLegacy(translateColors("&f[&7n&9BB&7i&f] &r" + message)));
    }
    @Override
    public void sendLink(Object receiver, String url) {
        // Chat only turns text into a link when told to.
        TextComponent link = new TextComponent(url);
        link.setColor(ChatColor.AQUA);
        link.setUnderlined(true);
        link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        link.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text("Click to open in your browser")));

        ((CommandSender) receiver).sendMessage(link);
    }
    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }
    @Override
    public void sendMessageToOps(String message) {
        for (ProxiedPlayer player : proxy().getPlayers()) {
            if (player.hasPermission(ADMIN_PERMISSION)) sendMessage(player, "&d" + message);
        }
    }

    // Handle color.
    @Override
    public String translateColors(String string) {
        return ChatColor.translateAlternateColorCodes('&', string);
    }
    @Override
    public String removeColors(String string) {
        return ChatColor.stripColor(translateColors(string));
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        final ArrayList<JSONObject> playerList = new ArrayList<>();

        final Set<UUID> localPlayers = new HashSet<>();

        for (ProxiedPlayer player : proxy().getPlayers()) {
            playerList.add(getPlayerJSON(player));
            localPlayers.add(player.getUniqueId());
        }

        // And the players on the network's other proxies.
        if (hasRedisBungee()) playerList.addAll(RedisBungeeHook.getOtherPlayers(localPlayers));

        return playerList;
    }

    // RedisBungee, now named ValioBungee, still loads under its old name.
    private static boolean hasRedisBungee() {
        return proxy().getPluginManager().getPlugin("RedisBungee") != null;
    }

    @Override
    public JSONObject getPlayerJSON(Object _player) {
        ProxiedPlayer player = (ProxiedPlayer) _player;
        JSONObject playerObj = new JSONObject();

        playerObj.put("name", player.getName());
        playerObj.put("displayName", player.getDisplayName());
        playerObj.put("id", player.getUniqueId().toString());

        // Which server behind the proxy the player is on, once they are on one.
        if (player.getServer() != null) playerObj.put("server", player.getServer().getInfo().getName());

        // With LuckPerms, as Bukkit sends them through Vault.
        PlayerRanks.addTo(playerObj, player.getUniqueId());

        return playerObj;
    }

    @Override
    public String getPlayerPrefix(Object player) {
        return PlayerRanks.getPrefix(((ProxiedPlayer) player).getUniqueId());
    }

    @Override
    public ArrayList<JSONObject> getPluginList() {
        final ArrayList<JSONObject> pluginList = new ArrayList<>();

        for (Plugin plugin : proxy().getPluginManager().getPlugins()) {
            JSONObject pluginObj = new JSONObject();

            pluginObj.put("name", plugin.getDescription().getName());
            pluginObj.put("version", plugin.getDescription().getVersion());

            pluginList.add(pluginObj);
        }

        return pluginList;
    }

    @Override
    public String getVersion() {
        return proxy().getName() + " " + proxy().getVersion();
    }

    @Override
    public String getServerName() {
        return proxy().getName();
    }

    @Override
    public String getServerIcon() {
        Favicon favicon = proxy().getConfig().getFaviconObject();
        return favicon == null ? "" : favicon.getEncoded();
    }

    // The first listener is the one players connect to, unless a network is set up oddly.
    private static ListenerInfo listener() {
        Iterator<ListenerInfo> listeners = proxy().getConfig().getListeners().iterator();
        return listeners.hasNext() ? listeners.next() : null;
    }

    @Override
    public String getMotd() {
        ListenerInfo listener = listener();
        return listener == null ? "" : translateColors(listener.getMotd());
    }

    @Override
    public int getOnlinePlayers() {
        int network = hasRedisBungee() ? RedisBungeeHook.getPlayerCount() : -1;
        return network >= 0 ? network : proxy().getOnlineCount();
    }

    @Override
    public int getMaxPlayers() {
        ListenerInfo listener = listener();
        return listener == null ? proxy().getConfig().getPlayerLimit() : listener.getMaxPlayers();
    }

    @Override
    public List<String> getServerNames() {
        return new ArrayList<>(proxy().getServers().keySet());
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        return proxy().getPlayer(id);
    }
}
