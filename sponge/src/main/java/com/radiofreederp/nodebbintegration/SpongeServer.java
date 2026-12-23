package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.utils.Afk;
import com.radiofreederp.nodebbintegration.utils.Logger;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.spongepowered.api.Platform;
import org.spongepowered.api.ResourceKey;
import org.spongepowered.api.Server;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.data.Keys;
import org.spongepowered.api.effect.VanishState;
import org.spongepowered.api.entity.living.player.server.ServerPlayer;
import org.spongepowered.api.placeholder.PlaceholderContext;
import org.spongepowered.api.placeholder.PlaceholderParser;
import org.spongepowered.api.registry.RegistryTypes;
import org.spongepowered.api.scoreboard.Score;
import org.spongepowered.api.scoreboard.Scoreboard;
import org.spongepowered.api.scoreboard.displayslot.DisplaySlot;
import org.spongepowered.api.scoreboard.objective.Objective;
import org.spongepowered.api.service.permission.SubjectReference;
import org.spongepowered.api.statistic.Statistics;
import org.spongepowered.api.world.DefaultWorldKeys;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.metadata.PluginMetadata;

import java.io.File;
import java.util.Optional;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class SpongeServer extends MinecraftServerCommon {

    public static final String ADMIN_PERMISSION = "nodebb.admin";

    private static final LegacyComponentSerializer AMPERSAND = LegacyComponentSerializer.legacyAmpersand();
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();

    private final NodeBBIntegrationPlugin plugin;

    public SpongeServer(NodeBBIntegrationPlugin plugin) {
        this.plugin = plugin;
    }

    private static Server server() {
        return Sponge.server();
    }

    // Messages from the socket thread are sent from the main thread.
    private void onMainThread(Runnable task) {
        if (server().onMainThread()) task.run();
        else plugin.runTask(task);
    }

    // Handle messaging.
    @Override
    public void sendMessage(Object receiver, String message) {
        Component text = AMPERSAND.deserialize("&f[&7n&9BB&7i&f] &r" + message);
        onMainThread(() -> ((Audience) receiver).sendMessage(text));
    }
    @Override
    public void sendConsoleMessage(String message) {
        Logger.log(removeColors(message));
    }
    @Override
    public void sendMessageToOps(String message) {
        onMainThread(() -> server().onlinePlayers().stream()
            .filter(player -> player.hasPermission(ADMIN_PERMISSION))
            .forEach(op -> sendMessage(op, "&d" + message)));
    }

    @Override
    public void sendLink(Object receiver, String url) {
        // Chat only turns text into a link when told to.
        Component link = Component.text(url, NamedTextColor.AQUA)
            .decorate(TextDecoration.UNDERLINED)
            .clickEvent(ClickEvent.openUrl(url))
            .hoverEvent(HoverEvent.showText(Component.text("Click to open in your browser")));

        onMainThread(() -> ((Audience) receiver).sendMessage(link));
    }

    // Handle color.
    @Override
    public String translateColors(String string) {
        return SECTION.serialize(AMPERSAND.deserialize(string));
    }
    @Override
    public String removeColors(String string) {
        return PlainTextComponentSerializer.plainText().serialize(SECTION.deserialize(translateColors(string)));
    }

    public static boolean isVanished(ServerPlayer player) {
        return player.get(Keys.VANISH_STATE).map(VanishState::invisible).orElse(false);
    }

    @Override
    public boolean isHidden(Object player) {
        return isVanished((ServerPlayer) player);
    }

    @Override
    public String getTPS() {
        return String.format(Locale.ROOT, "%.2f", Math.min(server().ticksPerSecond(), 20.0));
    }

    @Override
    public ArrayList<JSONObject> getPlayerList() {
        final ArrayList<JSONObject> playerList = new ArrayList<>();

        for (ServerPlayer player : server().onlinePlayers()) {
            if (isVanished(player)) continue;

            playerList.add(getPlayerJSON(player));
        }

        return playerList;
    }

    @Override
    public JSONObject getPlayerJSON(Object _player) {
        JSONObject playerObj = new JSONObject();
        ServerPlayer player = (ServerPlayer) _player;

        try {
            playerObj.put("name", player.name());
            playerObj.put("displayName", player.get(Keys.DISPLAY_NAME).map(SECTION::serialize).orElse(player.name()));
            playerObj.put("id", player.uniqueId().toString());
            playerObj.put("afk", Afk.isAfk(player.uniqueId()));

            // Permission plugins such as LuckPerms provide these as options.
            player.option("prefix").ifPresent(prefix -> playerObj.put("prefix", prefix));
            player.option("suffix").ifPresent(suffix -> playerObj.put("suffix", suffix));

            List<String> groups = getPlayerGroups(player);
            if (!groups.isEmpty()) {
                playerObj.put("primaryGroup", groups.get(0));
                playerObj.put("groups", new JSONArray(groups));
            }

            // The forum counts playtime in milliseconds, the server in ticks.
            Long ticks = player.statistics().get().get(Statistics.PLAY_TIME.get());
            if (ticks != null) playerObj.put("playtime", ticks * 50L);
        } catch (JSONException e) {
            e.printStackTrace();
        }

        return playerObj;
    }

    // Without LuckPerms: the permission service's groups.
    @Override
    public com.radiofreederp.nodebbintegration.ranks.RankProvider getPlatformRanks() {
        return new SpongeRanks();
    }

    private static List<String> getPlayerGroups(ServerPlayer player) {
        List<String> groups = new ArrayList<>();
        for (SubjectReference parent : player.parents()) groups.add(parent.subjectIdentifier());
        return groups;
    }

    @Override
    public ArrayList<JSONObject> getPluginList() {
        final ArrayList<JSONObject> pluginList = new ArrayList<>();

        for (PluginContainer container : Sponge.pluginManager().plugins()) {
            PluginMetadata meta = container.metadata();

            JSONObject pluginObj = new JSONObject();

            try {
                pluginObj.put("name", meta.name().orElse(meta.id()));
                pluginObj.put("version", meta.version().toString());

                pluginList.add(pluginObj);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return pluginList;
    }

    @Override
    public String getVersion() {
        PluginMetadata implementation = Sponge.platform().container(Platform.Component.IMPLEMENTATION).metadata();
        return implementation.version() + " (MC: " + Sponge.platform().minecraftVersion().name() + ")";
    }

    @Override
    public String getServerName() {
        // Servers no longer have a name of their own, the forum uses the one set in its admin page.
        PluginMetadata implementation = Sponge.platform().container(Platform.Component.IMPLEMENTATION).metadata();
        return implementation.name().orElse("Sponge");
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
    public String getWorldName() {
        return server().worldManager().world(DefaultWorldKeys.DEFAULT)
            .map(world -> world.key().value())
            .orElse(null);
    }

    @Override
    public String getMotd() {
        return SECTION.serialize(server().motd());
    }

    @Override
    public String getPlayerPrefix(Object player) {
        return ((ServerPlayer) player).option("prefix").orElse(null);
    }

    @Override
    public int getOnlinePlayers() {
        // As many as getPlayerList names, or the count would give vanished players away.
        return (int) server().onlinePlayers().stream().filter(player -> !isVanished(player)).count();
    }

    @Override
    public int getMaxPlayers() {
        return server().maxPlayers();
    }

    /**
     * Sponge's own placeholders, by their key: "sponge:name". Anything after a
     * second colon is the placeholder's argument. They are resolved for the
     * server, not a player.
     */
    @Override
    public String resolvePlaceholder(String name) {
        String[] parts = name.split(":", 3);
        if (parts.length < 2) return null;

        try {
            ResourceKey key = ResourceKey.of(parts[0], parts[1]);
            Optional<PlaceholderParser> parser = RegistryTypes.PLACEHOLDER_PARSER.get().findValue(key);
            if (!parser.isPresent()) return null;

            PlaceholderContext.Builder context = PlaceholderContext.builder();
            if (parts.length > 2) context.argumentString(parts[2]);

            return PlainTextComponentSerializer.plainText().serialize(parser.get().parse(context.build()));
        } catch (RuntimeException e) {
            Logger.log("Could not resolve placeholder " + name + ": " + e);
            return null;
        }
    }

    @Override
    public Object getOnlinePlayer(UUID id) {
        return server().player(id).orElse(null);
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
            server().userManager().streamAll().forEach(profile ->
                profile.name().ifPresent(name -> knownPlayers.put(name, profile.uniqueId())));
        }

        for (ServerPlayer player : server().onlinePlayers()) knownPlayers.put(player.name(), player.uniqueId());

        return knownPlayers;
    }

    @Override
    public JSONArray getScoreboards() {
        JSONArray jObjectives = new JSONArray();

        Scoreboard scoreboard = server().serverScoreboard().orElse(null);
        if (scoreboard == null) return jObjectives;

        Map<String, UUID> players = getKnownPlayers();

        // Which objective is shown where.
        Map<Objective, String> slots = new HashMap<>();
        RegistryTypes.DISPLAY_SLOT.get().streamEntries().forEach(entry -> {
            DisplaySlot slot = entry.value();
            scoreboard.objective(slot).ifPresent(objective -> slots.putIfAbsent(objective, entry.key().value()));
        });

        for (Objective objective : scoreboard.objectives()) {
            JSONObject jObjective = new JSONObject();
            JSONArray jEntries = new JSONArray();

            for (Map.Entry<String, Score> entry : objective.scores().entrySet()) {
                // Entries can be anything, the forum only tracks players.
                UUID id = players.get(entry.getKey());
                if (id == null) continue;

                try {
                    JSONObject jEntry = new JSONObject();
                    jEntry.put("id", id.toString());
                    jEntry.put("name", entry.getKey());
                    jEntry.put("score", entry.getValue().score());
                    jEntries.put(jEntry);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            try {
                jObjective.put("name", objective.name());
                jObjective.put("displayname", SECTION.serialize(objective.displayName()));
                jObjective.put("criteria", objective.criterion().key(RegistryTypes.CRITERION).value());
                if (slots.containsKey(objective)) jObjective.put("displayslot", slots.get(objective));
                jObjective.put("entries", jEntries);
                jObjectives.put(jObjective);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }

        return jObjectives;
    }
}
