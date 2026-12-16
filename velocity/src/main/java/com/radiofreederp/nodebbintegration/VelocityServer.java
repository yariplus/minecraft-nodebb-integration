package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.ranks.PlayerRanks;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.util.Favicon;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * A proxy has no worlds, tick rate or scoreboards of its own, so those parts
 * of the status are left out. Prefixes and groups come from LuckPerms, if
 * it is installed.
 */
public class VelocityServer extends MinecraftServerCommon {
    public static final String ADMIN_PERMISSION = "nodebb.admin";

    private static final Pattern AMPERSAND_CODES = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern SECTION_CODES = Pattern.compile("§[0-9a-fk-orA-FK-OR]");

    private final ProxyServer proxy;

    public VelocityServer(ProxyServer proxy) {
        this.proxy = proxy;
    }

    // Handle messaging.
    @Override
    public void sendMessage(Object receiver, String message) {
        ((CommandSource) receiver).sendMessage(LegacyComponentSerializer.legacyAmpersand().deserialize("&f[&7n&9BB&7i&f] &r" + message));
    }
    @Override
    public void sendLink(Object receiver, String url) {
        ((CommandSource) receiver).sendMessage(Component.text(url, NamedTextColor.AQUA, TextDecoration.UNDERLINED)
            .clickEvent(ClickEvent.openUrl(url))
            .hoverEvent(HoverEvent.showText(Component.text("Click to open in your browser"))));
    }
    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }
    @Override
    public void sendMessageToOps(String message) {
        for (Player player : proxy.getAllPlayers()) {
            if (player.hasPermission(ADMIN_PERMISSION)) sendMessage(player, "&d" + message);
        }
    }

    // Handle color.
    @Override
    public String translateColors(String string) {
        return AMPERSAND_CODES.matcher(string).replaceAll("§$1");
    }
    @Override
    public String removeColors(String string) {
        return SECTION_CODES.matcher(translateColors(string)).replaceAll("");
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        final ArrayList<JSONObject> playerList = new ArrayList<>();

        final Set<UUID> localPlayers = new HashSet<>();

        for (Player player : proxy.getAllPlayers()) {
            playerList.add(getPlayerJSON(player));
            localPlayers.add(player.getUniqueId());
        }

        // And the players on the network's other proxies.
        if (hasRedisBungee()) playerList.addAll(RedisBungeeHook.getOtherPlayers(localPlayers));

        return playerList;
    }

    // RedisBungee, now named ValioBungee, still loads under its old id.
    private boolean hasRedisBungee() {
        return proxy.getPluginManager().isLoaded("redisbungee");
    }

    @Override
    public JSONObject getPlayerJSON(Object _player) {
        Player player = (Player) _player;
        JSONObject playerObj = new JSONObject();

        playerObj.put("name", player.getUsername());
        playerObj.put("displayName", player.getUsername());
        playerObj.put("id", player.getUniqueId().toString());

        // Which server behind the proxy the player is on, once they are on one.
        player.getCurrentServer().ifPresent(server -> playerObj.put("server", server.getServerInfo().getName()));

        // With LuckPerms, as Bukkit sends them through Vault.
        PlayerRanks.addTo(playerObj, player.getUniqueId());

        return playerObj;
    }

    @Override
    public String getPlayerPrefix(Object player) {
        return PlayerRanks.getPrefix(((Player) player).getUniqueId());
    }

    @Override
    public ArrayList<JSONObject> getPluginList() {
        final ArrayList<JSONObject> pluginList = new ArrayList<>();

        for (PluginContainer plugin : proxy.getPluginManager().getPlugins()) {
            JSONObject pluginObj = new JSONObject();

            pluginObj.put("name", plugin.getDescription().getName().orElse(plugin.getDescription().getId()));
            pluginObj.put("version", plugin.getDescription().getVersion().orElse(""));

            pluginList.add(pluginObj);
        }

        return pluginList;
    }

    @Override
    public String getVersion() {
        return proxy.getVersion().getName() + " " + proxy.getVersion().getVersion();
    }

    @Override
    public String getServerName() {
        return proxy.getVersion().getName();
    }

    @Override
    public String getServerIcon() {
        return proxy.getConfiguration().getFavicon().map(Favicon::getBase64Url).orElse("");
    }

    @Override
    public String getMotd() {
        return LegacyComponentSerializer.legacySection().serialize(proxy.getConfiguration().getMotd());
    }

    @Override
    public int getOnlinePlayers() {
        int network = hasRedisBungee() ? RedisBungeeHook.getPlayerCount() : -1;
        return network >= 0 ? network : proxy.getPlayerCount();
    }

    @Override
    public int getMaxPlayers() {
        return proxy.getConfiguration().getShowMaxPlayers();
    }

    @Override
    public List<String> getServerNames() {
        List<String> names = new ArrayList<>();
        for (RegisteredServer server : proxy.getAllServers()) names.add(server.getServerInfo().getName());
        return names;
    }

    @Override
    public String resolvePlaceholder(String name) {
        if (!proxy.getPluginManager().isLoaded("miniplaceholders")) return null;

        try {
            return MiniPlaceholdersHook.resolve(name);
        } catch (Throwable e) {
            Logger.log("Could not resolve placeholder " + name + " with MiniPlaceholders: " + e);
            return null;
        }
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        return proxy.getPlayer(id).orElse(null);
    }
}
