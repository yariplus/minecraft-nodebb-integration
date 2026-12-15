package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.utils.Logger;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.StatList;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.ForgeVersion;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import org.json.JSONArray;
import com.radiofreederp.nodebbintegration.utils.Afk;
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

/**
 * The server as the shared code sees it, for Forge 1.7.10.
 */
public class ForgeServer extends MinecraftServerCommon {

    private static final Pattern FORMAT_CODES = Pattern.compile("(?i)§[0-9A-FK-ORX]");

    // The scoreboard's display slots: list, sidebar and below name. The team
    // colors' sidebars came in Minecraft 1.8.
    private static final int DISPLAY_SLOTS = 3;

    private final NodeBBIntegrationForge plugin;

    public ForgeServer(NodeBBIntegrationForge plugin) {
        this.plugin = plugin;
    }

    static MinecraftServer server() {
        return FMLCommonHandler.instance().getMinecraftServerInstance();
    }

    // Messages from the socket thread are sent from the server thread.
    private void onServerThread(Runnable task) {
        if (plugin.onServerThread()) task.run();
        else plugin.runTask(task);
    }

    private void send(Object receiver, IChatComponent text) {
        onServerThread(() -> {
            if (receiver instanceof ICommandSender) ((ICommandSender) receiver).addChatMessage(text);
        });
    }

    @Override
    public void sendMessage(Object receiver, String message) {
        send(receiver, new ChatComponentText(translateColors("&f[&7n&9BB&7i&f] &r" + message)));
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

            for (EntityPlayerMP player : players(server)) {
                if (player.canCommandSenderUseCommand(2, "nodebb")) sendMessage(player, "&d" + message);
            }
        });
    }

    @Override
    public void sendLink(Object receiver, String url) {
        IChatComponent link = new ChatComponentText(url);
        try {
            // Checked here, as later versions check it.
            URI.create(url);

            link.getChatStyle()
                .setColor(EnumChatFormatting.AQUA)
                .setUnderlined(true)
                .setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url))
                .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText("Click to open in your browser")));
        } catch (IllegalArgumentException e) {
            // Sent as plain text.
        }

        send(receiver, link);
    }

    // Minecraft 1.7.10 lists its players without their type.
    @SuppressWarnings("unchecked")
    private static List<EntityPlayerMP> players(MinecraftServer server) {
        return server.getConfigurationManager().playerEntityList;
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

        long total = 0;
        for (long nanos : server.tickTimeArray) total += nanos;
        double millis = total / (double) server.tickTimeArray.length / 1_000_000.0;
        double tps = millis <= 0 ? 20.0 : Math.min(20.0, 1000.0 / millis);
        return String.format(Locale.ROOT, "%.2f", tps);
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        ArrayList<JSONObject> players = new ArrayList<>();

        MinecraftServer server = server();
        if (server == null) return players;

        for (EntityPlayerMP player : players(server)) players.add(getPlayerJSON(player));

        return players;
    }

    @Override
    public JSONObject getPlayerJSON(Object _player) {
        JSONObject playerObj = new JSONObject();
        EntityPlayerMP player = (EntityPlayerMP) _player;

        try {
            playerObj.put("name", player.getCommandSenderName());
            playerObj.put("displayName", player.getDisplayName());
            playerObj.put("id", player.getUniqueID().toString());

            // The server marks a player active with the time it keeps in milliseconds.
            playerObj.put("afk", Afk.isIdleTooLong(MinecraftServer.getCurrentTimeMillis() - player.getLastActiveTime()));

            // The forum counts playtime in milliseconds, the server in ticks.
            // Minecraft 1.7.10 names the stat for time played minutesPlayed, though it counts
            // ticks, and the method that reads it writeStat.
            int ticks = player.getStatFile().writeStat(StatList.minutesPlayedStat);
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
    public List<JSONObject> getModList() {
        List<JSONObject> mods = new ArrayList<>();

        for (ModContainer mod : Loader.instance().getActiveModList()) {
            JSONObject modObj = new JSONObject();

            try {
                modObj.put("name", mod.getName());
                modObj.put("version", mod.getVersion());
                mods.add(modObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return mods;
    }

    @Override
    public String getVersion() {
        return ForgeVersion.getVersion() + " (MC: " + Loader.MC_VERSION + ")";
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        return "Forge";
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
        return server == null ? null : server.getFolderName();
    }

    @Override
    public String getMotd() {
        MinecraftServer server = server();
        return server == null ? "" : server.getMOTD();
    }

    @Override
    public int getOnlinePlayers() {
        MinecraftServer server = server();
        return server == null ? 0 : server.getCurrentPlayerCount();
    }

    @Override
    public int getMaxPlayers() {
        MinecraftServer server = server();
        return server == null ? 0 : server.getMaxPlayers();
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        MinecraftServer server = server();
        if (server == null) return null;

        for (EntityPlayerMP player : players(server)) {
            if (player.getUniqueID().equals(id)) return player;
        }
        return null;
    }

    @Override
    public JSONArray getScoreboards() {
        JSONArray jObjectives = new JSONArray();

        MinecraftServer server = server();
        if (server == null) return jObjectives;

        Scoreboard scoreboard = server.getEntityWorld().getScoreboard();

        // Names of online players, to match scoreboard entries to players.
        Map<String, UUID> players = new HashMap<>();
        for (EntityPlayerMP player : players(server)) players.put(player.getCommandSenderName(), player.getUniqueID());

        // Each objective shown in a display slot, with the slot's name. An objective in several slots gets the first.
        Map<ScoreObjective, String> slots = new HashMap<>();
        for (int slot = 0; slot < DISPLAY_SLOTS; slot++) {
            ScoreObjective objective = scoreboard.getObjectiveInDisplaySlot(slot);
            if (objective != null) slots.putIfAbsent(objective, Scoreboard.getObjectiveDisplaySlot(slot));
        }

        for (Object o : scoreboard.getScoreObjectives()) {
            ScoreObjective objective = (ScoreObjective) o;
            JSONArray jEntries = new JSONArray();

            for (Object s : scoreboard.getSortedScores(objective)) {
                Score score = (Score) s;
                // Entries can be anything, the forum only tracks players.
                UUID id = players.get(score.getPlayerName());
                if (id == null) continue;

                JSONObject jEntry = new JSONObject();
                jEntry.put("id", id.toString());
                jEntry.put("name", score.getPlayerName());
                jEntry.put("score", score.getScorePoints());
                jEntries.put(jEntry);
            }

            JSONObject jObjective = new JSONObject();
            jObjective.put("name", objective.getName());
            jObjective.put("displayname", objective.getDisplayName());
            jObjective.put("criteria", objective.getCriteria().getName());
            if (slots.containsKey(objective)) jObjective.put("displayslot", slots.get(objective));
            jObjective.put("entries", jEntries);
            jObjectives.put(jObjective);
        }

        return jObjectives;
    }
}
