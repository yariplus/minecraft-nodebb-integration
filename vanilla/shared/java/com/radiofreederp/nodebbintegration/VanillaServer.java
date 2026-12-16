package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.utils.Afk;
import com.radiofreederp.nodebbintegration.utils.Logger;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * What every mod loader's server does the same way, through the game's own
 * code. Each loader's class adds how it finds the running server and lists
 * its mods. Code that differs between Minecraft versions is in Vanilla.
 */
public abstract class VanillaServer extends MinecraftServerCommon {

    // Written for Java 8, which Forge for Minecraft 1.16.5 runs on.

    private static final Pattern FORMAT_CODES = Pattern.compile("(?i)§[0-9A-FK-ORX]");

    private final NodeBBIntegrationPlugin plugin;

    protected VanillaServer(NodeBBIntegrationPlugin plugin) {
        this.plugin = plugin;
    }

    // The running server, or null before it starts and after it stops.
    protected abstract MinecraftServer runningServer();

    static boolean isAdmin(CommandSourceStack source) {
        return Vanilla.isAdmin(source);
    }

    /**
     * For Require Linking, after a player joined. Operators who may use
     * /nodebb may play unlinked.
     */
    public void onLinkJoin(ServerPlayer player) {
        LinkRequirement.onPlayerJoin(player, player.getUUID(), isAdmin(player.createCommandSourceStack()));
    }

    public void onLinkQuit(ServerPlayer player) {
        LinkRequirement.onPlayerQuit(player.getUUID());
    }

    /** Holds back restricted players each tick, from when the server starts. */
    public void startLinkGuard() {
        plugin.runTaskTimer(() -> VanillaLinkGuard.tick(runningServer()), 20, 1);
    }

    /** True if the player may not change blocks or interact now. */
    public static boolean isRestricted(Object player) {
        if (!(player instanceof ServerPlayer)) return false;
        ServerPlayer serverPlayer = (ServerPlayer) player;
        if (!LinkRequirement.isRestricted(serverPlayer.getUUID())) return false;
        LinkRequirement.onBlocked(serverPlayer, serverPlayer.getUUID());
        return true;
    }

    // Messages from the socket thread are sent from the server thread.
    private void onServerThread(Runnable task) {
        MinecraftServer server = runningServer();
        if (server != null && server.isSameThread()) task.run();
        else plugin.runTask(task);
    }

    // The client shows § format codes in plain text.
    private void send(Object receiver, Component text) {
        onServerThread(() -> {
            if (receiver instanceof ServerPlayer) Vanilla.send((ServerPlayer) receiver, text);
            else if (receiver instanceof CommandSourceStack) Vanilla.send((CommandSourceStack) receiver, text);
        });
    }

    @Override
    public void sendMessage(Object receiver, String message) {
        send(receiver, Vanilla.literal(translateColors("&f[&7n&9BB&7i&f] &r" + message)));
    }

    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }

    @Override
    public void sendMessageToOps(String message) {
        onServerThread(() -> {
            MinecraftServer server = runningServer();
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
            // applyFormats, as Minecraft 1.16.5 servers have no withUnderlined.
            link = Vanilla.literal(url).withStyle(style -> Vanilla.link(style
                .applyFormats(ChatFormatting.AQUA, ChatFormatting.UNDERLINE), url, "Click to open in your browser"));
        } catch (IllegalArgumentException e) {
            link = Vanilla.literal(url);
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
        MinecraftServer server = runningServer();
        if (server == null) return null;

        double millis = Vanilla.averageTickMillis(server);
        double tps = millis <= 0 ? 20.0 : Math.min(20.0, 1000.0 / millis);
        return String.format(Locale.ROOT, "%.2f", tps);
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        ArrayList<JSONObject> players = new ArrayList<>();

        MinecraftServer server = runningServer();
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

            // The server marks a player active with Util.getMillis(), which counts from System.nanoTime().
            playerObj.put("afk", Afk.isIdleTooLong(System.nanoTime() / 1_000_000L - player.getLastActionTime()));

            // The forum counts playtime in milliseconds, the server in ticks.
            int ticks = Vanilla.playTicks(player);
            playerObj.put("playtime", ticks * 50L);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return playerObj;
    }

    // A modded server has mods, not plugins.
    @Override
    public ArrayList<JSONObject> getPluginList() {
        return new ArrayList<>();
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
        MinecraftServer server = runningServer();
        return server == null ? null : server.getWorldData().getLevelName();
    }

    @Override
    public String getMotd() {
        MinecraftServer server = runningServer();
        return server == null ? "" : server.getMotd();
    }

    @Override
    public int getOnlinePlayers() {
        MinecraftServer server = runningServer();
        return server == null ? 0 : server.getPlayerCount();
    }

    @Override
    public int getMaxPlayers() {
        MinecraftServer server = runningServer();
        return server == null ? 0 : server.getMaxPlayers();
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        MinecraftServer server = runningServer();
        return server == null ? null : server.getPlayerList().getPlayer(id);
    }

    @Override
    public JSONArray getScoreboards() {
        JSONArray jObjectives = new JSONArray();

        MinecraftServer server = runningServer();
        if (server == null) return jObjectives;

        Scoreboard scoreboard = server.getScoreboard();

        // Names of online players, to match scoreboard entries to players.
        Map<String, UUID> players = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) players.put(player.getScoreboardName(), player.getUUID());

        Map<Objective, String> slots = Vanilla.displaySlots(scoreboard);

        for (Objective objective : scoreboard.getObjectives()) {
            JSONArray jEntries = new JSONArray();

            for (Map.Entry<String, Integer> entry : Vanilla.scores(scoreboard, objective).entrySet()) {
                // Entries can be anything, the forum only tracks players.
                UUID id = players.get(entry.getKey());
                if (id == null) continue;

                JSONObject jEntry = new JSONObject();
                jEntry.put("id", id.toString());
                jEntry.put("name", entry.getKey());
                jEntry.put("score", entry.getValue());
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
