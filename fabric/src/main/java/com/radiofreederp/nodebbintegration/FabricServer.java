package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.utils.Logger;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.stats.Stats;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class FabricServer extends MinecraftServerCommon {

    // What a player needs for /nodebb: operator level 2, as for /say and other game master commands.
    // Built here, as Commands.LEVEL_GAMEMASTERS was, since Minecraft 26 removed that constant.
    static final PermissionCheck ADMIN = new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    private static final Pattern FORMAT_CODES = Pattern.compile("(?i)§[0-9A-FK-ORX]");

    private final NodeBBIntegrationPlugin plugin;

    // Fabric has no global for the running server, so it is kept from startup to shutdown.
    private static volatile MinecraftServer server;

    public FabricServer(NodeBBIntegrationPlugin plugin) {
        this.plugin = plugin;
    }

    static MinecraftServer server() {
        return server;
    }

    static void setServer(MinecraftServer running) {
        server = running;
    }

    static boolean isAdmin(CommandSourceStack source) {
        return ADMIN.check(source.permissions());
    }

    // Messages from the socket thread are sent from the server thread.
    private void onServerThread(Runnable task) {
        MinecraftServer server = server();
        if (server != null && server.isSameThread()) task.run();
        else plugin.runTask(task);
    }

    // The client shows § format codes in plain text.
    private void send(Object receiver, Component text) {
        onServerThread(() -> {
            if (receiver instanceof ServerPlayer player) player.sendSystemMessage(text);
            else if (receiver instanceof CommandSourceStack source) source.sendSystemMessage(text);
        });
    }

    @Override
    public void sendMessage(Object receiver, String message) {
        send(receiver, Component.literal(translateColors("&f[&7n&9BB&7i&f] &r" + message)));
    }

    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }

    @Override
    public void sendMessageToOps(String message) {
        onServerThread(() -> {
            MinecraftServer server = server();
            if (server == null) return;

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (isAdmin(player.createCommandSourceStack())) sendMessage(player, "&d" + message);
            }
        });
    }

    @Override
    public void sendLink(Object receiver, String url) {
        Component link;
        try {
            link = Component.literal(url).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.OpenUrl(URI.create(url)))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to open in your browser"))));
        } catch (IllegalArgumentException e) {
            link = Component.literal(url);
        }

        send(receiver, link);
    }

    @Override
    public String translateColors(String string) {
        return string.replaceAll("(?i)&([0-9a-fk-or])", "§$1");
    }

    @Override
    public String removeColors(String string) {
        return FORMAT_CODES.matcher(translateColors(string)).replaceAll("");
    }

    @Override
    public String getTPS() {
        MinecraftServer server = server();
        if (server == null) return null;

        double millis = server.getAverageTickTimeNanos() / 1_000_000.0;
        double tps = millis <= 0 ? 20.0 : Math.min(20.0, 1000.0 / millis);
        return String.format(Locale.ROOT, "%.2f", tps);
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        ArrayList<JSONObject> players = new ArrayList<>();

        MinecraftServer server = server();
        if (server == null) return players;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) players.add(getPlayerJSON(player));

        return players;
    }

    @Override
    public JSONObject getPlayerJSON(Object _player) {
        JSONObject playerObj = new JSONObject();
        ServerPlayer player = (ServerPlayer) _player;

        try {
            playerObj.put("name", player.getName().getString());
            playerObj.put("displayName", player.getDisplayName().getString());
            playerObj.put("id", player.getUUID().toString());

            // The forum counts playtime in milliseconds, the server in ticks.
            int ticks = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
            playerObj.put("playtime", ticks * 50L);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return playerObj;
    }

    // A Fabric server has mods, not plugins.
    @Override
    public ArrayList<JSONObject> getPluginList() {
        return new ArrayList<>();
    }

    @Override
    public List<JSONObject> getModList() {
        List<JSONObject> mods = new ArrayList<>();

        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            // Mods inside other mods are listed as part of the mod they came in.
            if (mod.getContainingMod().isPresent()) continue;

            // Fabric API's forty or so modules are listed as Fabric API, even
            // where they are loaded on their own. Java is not a mod.
            ModMetadata meta = mod.getMetadata();
            if (meta.containsCustomValue("fabric-api:module-lifecycle") || meta.getId().equals("java")) continue;

            JSONObject modObj = new JSONObject();

            try {
                modObj.put("name", meta.getName());
                modObj.put("version", meta.getVersion().getFriendlyString());
                mods.add(modObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return mods;
    }

    private static String modVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id).map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    @Override
    public String getVersion() {
        MinecraftServer server = server();
        return modVersion("fabricloader") + " (MC: " + (server == null ? modVersion("minecraft") : server.getServerVersion()) + ")";
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        return "Fabric";
    }

    @Override
    public String getServerIcon() {
        File file = new File("server-icon.png");
        if (!file.isFile()) return "";

        try {
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            e.printStackTrace();
            return "";
        }
    }

    @Override
    public String getWorldName() {
        MinecraftServer server = server();
        return server == null ? null : server.getWorldData().getLevelName();
    }

    @Override
    public String getMotd() {
        MinecraftServer server = server();
        return server == null ? "" : server.getMotd();
    }

    @Override
    public int getOnlinePlayers() {
        MinecraftServer server = server();
        return server == null ? 0 : server.getPlayerCount();
    }

    @Override
    public int getMaxPlayers() {
        MinecraftServer server = server();
        return server == null ? 0 : server.getMaxPlayers();
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        MinecraftServer server = server();
        return server == null ? null : server.getPlayerList().getPlayer(id);
    }

    @Override
    public JSONArray getScoreboards() {
        JSONArray jObjectives = new JSONArray();

        MinecraftServer server = server();
        if (server == null) return jObjectives;

        Scoreboard scoreboard = server.getScoreboard();

        // Names of online players, to match scoreboard entries to players.
        Map<String, UUID> players = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) players.put(player.getScoreboardName(), player.getUUID());

        Map<Objective, String> slots = new HashMap<>();
        for (DisplaySlot slot : DisplaySlot.values()) {
            Objective objective = scoreboard.getDisplayObjective(slot);
            if (objective != null) slots.putIfAbsent(objective, slot.getSerializedName());
        }

        for (Objective objective : scoreboard.getObjectives()) {
            JSONArray jEntries = new JSONArray();

            for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) {
                // Entries can be anything, the forum only tracks players.
                UUID id = players.get(entry.owner());
                if (id == null) continue;

                JSONObject jEntry = new JSONObject();
                jEntry.put("id", id.toString());
                jEntry.put("name", entry.owner());
                jEntry.put("score", entry.value());
                jEntries.put(jEntry);
            }

            JSONObject jObjective = new JSONObject();
            jObjective.put("name", objective.getName());
            jObjective.put("displayname", objective.getDisplayName().getString());
            jObjective.put("criteria", objective.getCriteria().getName());
            if (slots.containsKey(objective)) jObjective.put("displayslot", slots.get(objective));
            jObjective.put("entries", jEntries);
            jObjectives.put(jObjective);
        }

        return jObjectives;
    }
}
