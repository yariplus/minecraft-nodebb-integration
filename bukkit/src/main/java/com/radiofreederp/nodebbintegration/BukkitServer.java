package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.bukkit.hooks.PlaceholderHook;
import com.radiofreederp.nodebbintegration.bukkit.hooks.VaultHook;
import com.radiofreederp.nodebbintegration.utils.Afk;
import com.radiofreederp.nodebbintegration.utils.Logger;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class BukkitServer extends MinecraftServerCommon {
    private NodeBBIntegrationPlugin plugin;

    public BukkitServer(NodeBBIntegrationPlugin plugin) {
        this.plugin = plugin;
    }

    // Handle messaging.
    @Override
    public void sendMessage(Object receiver, String message) {
        ((CommandSender)receiver).sendMessage(translateColors("&f[&7n&9BB&7i&f] &r" + message));
    }
    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }
    @Override
    public void sendMessageToOps(String message) {
        Bukkit.getOnlinePlayers().stream().filter(player->player.hasPermission("nodebb.admin")).forEach(op->sendMessage(op, "&d" + message));
    }

    @Override
    public void sendLink(Object receiver, String url) {
        // Chat only turns text into a link when told to.
        TextComponent link = new TextComponent(url);
        link.setColor(net.md_5.bungee.api.ChatColor.AQUA);
        link.setUnderlined(true);
        link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        link.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text("Click to open in your browser")));

        ((CommandSender)receiver).spigot().sendMessage(link);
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

    /**
     * Vanish plugins (SuperVanish, PremiumVanish, VanishNoPacket, Essentials...) mark
     * hidden players with the "vanished" metadata key.
     */
    public static boolean isVanished(Player player) {
        for (MetadataValue meta : player.getMetadata("vanished")) {
            if (meta.asBoolean()) return true;
        }
        return false;
    }

    /**
     * Essentials keeps its own AFK flag, set by /afk and by its auto-afk setting. Without it,
     * Paper's idle time is used. Spigot has neither, so its players are never shown as away.
     */
    private static boolean afkLookedUp = false;
    private static Method paperIdleDuration;
    private static Plugin essentials;
    private static Method essentialsGetUser;
    private static Method essentialsIsAfk;
    private static void lookupAfk() {
        afkLookedUp = true;

        try {
            paperIdleDuration = Player.class.getMethod("getIdleDuration");
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        try {
            Plugin plugin = Bukkit.getPluginManager().getPlugin("Essentials");
            if (plugin == null) return;
            essentialsGetUser = plugin.getClass().getMethod("getUser", Player.class);
            essentialsIsAfk = essentialsGetUser.getReturnType().getMethod("isAfk");
            essentials = plugin;
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }
    public static boolean isAfk(Player player) {
        if (!afkLookedUp) lookupAfk();

        try {
            if (essentials != null && essentials.isEnabled()) {
                Object user = essentialsGetUser.invoke(essentials, player);
                if (user != null) return (Boolean) essentialsIsAfk.invoke(user);
            }
            if (paperIdleDuration != null) {
                return Afk.isIdleTooLong(((java.time.Duration) paperIdleDuration.invoke(player)).toMillis());
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        return false;
    }

    // Get TPS
    // Paper has Server#getTPS(). Spigot only keeps it in the internal server object.
    private static boolean tpsLookedUp = false;
    private static Method paperTps;
    private static Object minecraftServer;
    private static Field recentTps;
    private static void lookupTps() {
        tpsLookedUp = true;

        try {
            paperTps = Bukkit.getServer().getClass().getMethod("getTPS");
            return;
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        try {
            Field consoleField = Bukkit.getServer().getClass().getDeclaredField("console");
            consoleField.setAccessible(true);
            minecraftServer = consoleField.get(Bukkit.getServer());

            for (Class<?> c = minecraftServer.getClass(); c != null && recentTps == null; c = c.getSuperclass()) {
                try {
                    recentTps = c.getDeclaredField("recentTps");
                    recentTps.setAccessible(true);
                } catch (NoSuchFieldException ignored) {}
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }
    @Override
    public String getTPS() {
        if (!tpsLookedUp) lookupTps();

        try {
            double[] tps = null;
            if (paperTps != null) tps = (double[]) paperTps.invoke(Bukkit.getServer());
            else if (recentTps != null) tps = (double[]) recentTps.get(minecraftServer);

            if (tps != null && tps.length > 0) return String.format(Locale.ROOT, "%.2f", Math.min(tps[0], 20.0));
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        return "0.000";
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {

        final ArrayList<JSONObject> playerList = new ArrayList<>();

        for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (isVanished(player)) continue;

            playerList.add(getPlayerJSON(player));
        }

        return playerList;
    }

    @Override
    public JSONObject getPlayerJSON (Object _player) {
        JSONObject playerObj = new JSONObject();
        Player player = (Player)_player;

        try {
            playerObj.put("name", player.getName());
            playerObj.put("displayName", player.getDisplayName());
            playerObj.put("id", player.getUniqueId().toString());
            playerObj.put("afk", isAfk(player));

            if (VaultHook.hasChat()) {
                playerObj.put("primaryGroup", VaultHook.getPrimaryGroup(player));
                playerObj.put("prefix", VaultHook.getPlayerPrefix(player));
                playerObj.put("suffix", VaultHook.getPlayerSuffix(player));
            }
            if (VaultHook.hasGroupSupport()) {
                playerObj.put("groups", new JSONArray(Arrays.asList(VaultHook.getPlayerGroups(null, player))));
            }

            // The forum counts playtime in milliseconds, the server in ticks.
            playerObj.put("playtime", (long) player.getStatistic(Statistic.PLAY_ONE_MINUTE) * 50L);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return playerObj;
    }

    @Override
    public ArrayList<JSONObject> getPluginList() {

        final ArrayList<JSONObject> pluginList = new ArrayList<>();

        for (Plugin plugin : Bukkit.getServer().getPluginManager().getPlugins()) {

            JSONObject pluginObj = new JSONObject();

            try {
                pluginObj.put("name", plugin.getName());
                pluginObj.put("version", plugin.getDescription().getVersion());

                pluginList.add(pluginObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return pluginList;
    }

    @Override
    public String getVersion() {
        return Bukkit.getVersion();
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        return Bukkit.getName();
    }

    @Override
    public String getServerIcon() {

        String icon = "";

        File file = new File("server-icon.png");
        if (file.isFile()) {
            try {
                icon = "data:image/png;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(file.toPath()));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return icon;
    }

    @Override
    public String getWorldType() {
        return Bukkit.getWorldType();
    }

    @Override
    public String getWorldName() {
        return Bukkit.getWorlds().get(0).getName();
    }

    @Override
    public String getMotd() {
        return Bukkit.getMotd();
    }

    @Override
    public String getPlayerPrefix(Object _player) {
        return VaultHook.getPlayerPrefix((Player)_player);
    }

    @Override
    public int getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().size();
    }

    @Override
    public int getMaxPlayers() {
        return Bukkit.getMaxPlayers();
    }

    @Override
    public String resolvePlaceholder(String name) {
        return PlaceholderHook.resolve(name);
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        return Bukkit.getPlayer(id);
    }

    private JSONArray getPlayerGroups(OfflinePlayer player) {
        JSONArray groups = new JSONArray();

        for (String g : VaultHook.getPlayerGroups(Bukkit.getWorlds().get(0).getName(), player)) {
            try {
                JSONObject group = new JSONObject();

                group.put("name", g);

                groups.put(group);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return groups;
    }

    @Override
    public JSONObject getGroups() {
        JSONObject groups = new JSONObject();

        for (String g : VaultHook.getGroups()) {
            JSONObject group = new JSONObject();

            try {
                group.put("name", g);
                group.put("members", new JSONArray());

                groups.put(g, group);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return groups;
    }

    @Override
    public JSONObject getGroupsWithMembers() {
        JSONObject data = new JSONObject();

        if (!VaultHook.hasGroupSupport()) return data;

        JSONObject groupsObj = getGroups();
        String world = Bukkit.getWorlds().get(0).getName();

        for (OfflinePlayer p : Bukkit.getOfflinePlayers()) {
            for (String g : VaultHook.getPlayerGroups(world, p)) {
                JSONObject group = groupsObj.optJSONObject(g);
                if (group == null) continue;

                try {
                    JSONObject player = new JSONObject();

                    player.put("id", p.getUniqueId().toString());
                    player.put("name", p.getName());
                    player.put("lastplayed", p.getLastPlayed());

                    group.getJSONArray("members").put(player);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }

        try {
            JSONArray ranks = new JSONArray();
            for (String name : groupsObj.keySet()) ranks.put(groupsObj.getJSONObject(name));
            data.put("ranks", ranks);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return data;
    }

    @Override
    public JSONObject getOfflinePlayers() {
        JSONObject data = new JSONObject();

        JSONArray players = new JSONArray();

        Arrays.stream(Bukkit.getOfflinePlayers()).forEach(offlinePlayer -> {
            JSONObject player = new JSONObject();

            try {
                player.put("id", offlinePlayer.getUniqueId().toString());
                player.put("name", offlinePlayer.getName());
                player.put("lastPlayed", offlinePlayer.getLastPlayed());
                player.put("groups", getPlayerGroups(offlinePlayer));

                players.put(player);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        });

        try {
            data.put("players", players);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return data;
    }

    // Names of the players that have been on this server, to match scoreboard entries to players.
    private final Map<String, UUID> knownPlayers = new HashMap<>();
    private long knownPlayersStamp = 0;
    private Map<String, UUID> getKnownPlayers() {
        long now = System.currentTimeMillis();

        // Reading every player file is slow, so only do it now and then.
        if (now - knownPlayersStamp > 10 * 60 * 1000) {
            knownPlayersStamp = now;
            knownPlayers.clear();
            for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
                if (player.getName() != null) knownPlayers.put(player.getName(), player.getUniqueId());
            }
        }

        for (Player player : Bukkit.getOnlinePlayers()) knownPlayers.put(player.getName(), player.getUniqueId());

        return knownPlayers;
    }

    @Override
    public JSONArray getScoreboards() {
        JSONArray jObjectives = new JSONArray();

        // There is no scoreboard until the worlds have loaded.
        if (Bukkit.getScoreboardManager() == null) return jObjectives;

        Scoreboard scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        Map<String, UUID> players = getKnownPlayers();

        for (Objective objective : scoreboard.getObjectives()) {
            JSONObject jObjective = new JSONObject();
            JSONArray jEntries = new JSONArray();

            for (String entry : scoreboard.getEntries()) {
                // Entries can be anything, the forum only tracks players.
                UUID id = players.get(entry);
                if (id == null) continue;

                Score score = objective.getScore(entry);
                if (!score.isScoreSet()) continue;

                try {
                    JSONObject jEntry = new JSONObject();
                    jEntry.put("id", id.toString());
                    jEntry.put("name", entry);
                    jEntry.put("score", score.getScore());
                    jEntries.put(jEntry);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            try {
                jObjective.put("name", objective.getName());
                jObjective.put("displayname", objective.getDisplayName());
                jObjective.put("criteria", objective.getTrackedCriteria().getName());
                if (objective.getDisplaySlot() != null) jObjective.put("displayslot", objective.getDisplaySlot().toString());
                jObjective.put("entries", jEntries);
                jObjectives.put(jObjective);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return jObjectives;
    }
}
