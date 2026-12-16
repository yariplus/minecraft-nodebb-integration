package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes players link their player to a forum account ("Require Linking" in
 * settings.yml).
 *
 * <ul>
 *   <li>{@code off}, the default: nothing happens.</li>
 *   <li>{@code nice}: an unlinked player is told to link on each join, and is
 *       restricted once the grace period ("Linking Grace Days") from their
 *       first join is over.</li>
 *   <li>{@code strict}: an unlinked player is restricted from their first join.</li>
 * </ul>
 *
 * A restricted player can chat and run the commands in "Commands While
 * Unlinked" (/link and /register), and nothing else: each platform cancels
 * their movement, block changes and interactions while {@link #isRestricted}
 * says so. The restriction lifts as soon as the forum says they are linked.
 *
 * A forum that tells whether a player is linked says so in its reply to the
 * player's join ({@code user}, null if unlinked), and with the socket event
 * {@code eventPlayerLink} when the player is linked or unlinked, which lifts
 * or applies the restriction at once.
 *
 * Until the forum has said so for a player, as older forums never do, it is
 * asked of the forum's public API,
 * {@code GET <forum>/api/minecraft-integration/users/uuid/<id>}, which answers
 * with the forum user, or 404 if the player is not linked. It is asked when
 * the player joins, and again every 20 seconds while they are unlinked, so
 * that linking on the forum's website lifts the restriction.
 *
 * A player the forum could not be asked about is not restricted: an
 * unreachable forum doesn't stop everyone playing.
 *
 * The time of each player's first join is kept in first-joins.yml.
 */
public final class LinkRequirement {
    private LinkRequirement() {}

    public static final String FILE = "first-joins.yml";

    public enum Mode {
        OFF, NICE, STRICT;

        /** Null if no mode has this name. */
        public static Mode fromName(String name) {
            if (name == null) return null;
            String wanted = name.trim().toLowerCase(Locale.ROOT);
            switch (wanted) {
                case "off": case "false": case "no": case "": return OFF;
                case "nice": case "warn": return NICE;
                case "strict": case "true": case "yes": return STRICT;
                default: return null;
            }
        }

        public String getName() { return name().toLowerCase(Locale.ROOT); }
    }

    private enum Status { UNKNOWN, LINKED, UNLINKED }

    private static final long DAY = 24L * 60 * 60 * 1000;
    // How often unlinked players are asked about again, in ticks.
    private static final int RECHECK_TICKS = 20 * 20;
    // How often a restricted player is told why, at most.
    private static final long REMIND_MILLIS = 5000;
    private static final int TIMEOUT_MILLIS = 5000;

    // The players online now, as the forum last described them.
    private static final Map<UUID, Status> status = new ConcurrentHashMap<>();
    private static final Map<UUID, Object> players = new ConcurrentHashMap<>();
    private static final Set<UUID> exempt = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> restricted = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> checking = ConcurrentHashMap.newKeySet();
    // Players the forum told us about itself: its public API is not asked about them.
    private static final Set<UUID> told = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> reminded = new ConcurrentHashMap<>();

    // First joins, by player id, in milliseconds.
    private static final Map<String, Long> firstJoins = new ConcurrentHashMap<>();
    private static File file;

    private static volatile boolean started = false;
    // The last kind of failure logged, so that each is logged once until the
    // forum answers again.
    private static volatile String lastFailure = null;

    private static Mode mode() {
        PluginConfig config = PluginConfig.instance;
        return config == null ? Mode.OFF : config.getRequireLinking();
    }

    private static MinecraftServerCommon server() {
        return NBBPlugin.instance.getMinecraftServer();
    }

    /** Reads first-joins.yml from the plugin's folder. Called with the settings. */
    public static synchronized void load(File dataFolder) {
        file = new File(dataFolder, FILE);
        firstJoins.clear();
        if (!file.isFile()) return;

        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Object root = new Yaml().load(reader);
            Object section = root instanceof Map ? ((Map<?, ?>) root).get("First Joins") : null;
            if (!(section instanceof Map)) return;

            for (Map.Entry<?, ?> entry : ((Map<?, ?>) section).entrySet()) {
                if (entry.getValue() instanceof Number) {
                    firstJoins.put(String.valueOf(entry.getKey()), ((Number) entry.getValue()).longValue());
                }
            }
        } catch (IOException | RuntimeException e) {
            Logger.error("Could not read " + file + ": " + e.getMessage());
        }
    }

    private static synchronized void save() {
        if (file == null) return;

        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);

        Map<String, Object> root = new TreeMap<>();
        root.put("First Joins", new TreeMap<>(firstJoins));

        try {
            Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
            try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                writer.write("# When each player first joined while Require Linking was on, in milliseconds\n");
                writer.write("# since 1970. Nice mode's grace period counts from here. Remove a player to\n");
                writer.write("# give them a new grace period from their next join.\n");
                new Yaml(options).dump(root, writer);
            }
        } catch (IOException e) {
            Logger.error("Could not save " + file + ": " + e.getMessage());
        }
    }

    /** When the player first joined, recorded now if not before. */
    private static long firstJoin(UUID id) {
        Long time = firstJoins.get(id.toString());
        if (time != null) return time;

        long now = System.currentTimeMillis();
        firstJoins.put(id.toString(), now);
        NBBPlugin.instance.runTaskAsynchronously(LinkRequirement::save);
        return now;
    }

    /**
     * After a player joined, on the main thread.
     *
     * @param exemptPlayer True if the player may play unlinked, such as one
     *                     with the nodebb.link.exempt permission.
     */
    public static void onPlayerJoin(Object player, UUID id, boolean exemptPlayer) {
        if (id == null || mode() == Mode.OFF) return;

        start();

        players.put(id, player);
        status.put(id, Status.UNKNOWN);
        if (exemptPlayer) {
            exempt.add(id);
            return;
        }

        firstJoin(id);
        check(id, true);
    }

    /** After a player left. */
    public static void onPlayerQuit(UUID id) {
        if (id == null) return;
        players.remove(id);
        status.remove(id);
        exempt.remove(id);
        restricted.remove(id);
        reminded.remove(id);
        told.remove(id);
    }

    /**
     * The forum's join reply named the player's linked user, or said there
     * is none.
     */
    public static void onJoinReply(UUID id, boolean linked) {
        onForumSaid(id, linked);
    }

    /** The forum says the player was linked or unlinked ({@code eventPlayerLink}). */
    public static void onLinkChange(UUID id, boolean linked) {
        onForumSaid(id, linked);
    }

    private static void onForumSaid(UUID id, boolean linked) {
        if (id == null || mode() == Mode.OFF || !players.containsKey(id) || exempt.contains(id)) return;
        told.add(id);
        // The first answer for a player who just joined tells them where they stand.
        boolean first = status.get(id) == Status.UNKNOWN;
        update(id, linked ? Status.LINKED : Status.UNLINKED, first);
    }

    /** True if the player may not move, change blocks or interact now. */
    public static boolean isRestricted(UUID id) {
        return id != null && restricted.contains(id);
    }

    /**
     * True if a restricted player may run this command, such as "link" or
     * "/register abc". The command's namespace, such as "nodebbintegration:",
     * is ignored.
     */
    public static boolean isAllowedCommand(String command) {
        if (command == null) return false;
        String name = command.trim();
        if (name.startsWith("/")) name = name.substring(1);
        int space = name.indexOf(' ');
        if (space >= 0) name = name.substring(0, space);
        int colon = name.indexOf(':');
        if (colon >= 0) name = name.substring(colon + 1);
        name = name.toLowerCase(Locale.ROOT);

        for (String allowed : PluginConfig.instance.getUnlinkedCommands()) {
            String wanted = allowed.trim().toLowerCase(Locale.ROOT);
            if (wanted.startsWith("/")) wanted = wanted.substring(1);
            if (wanted.equals(name)) return true;
        }
        return false;
    }

    /**
     * A restricted player tried something they may not do. Tells them why,
     * no more than once every few seconds.
     */
    public static void onBlocked(Object player, UUID id) {
        long now = System.currentTimeMillis();
        Long last = reminded.get(id);
        if (last != null && now - last < REMIND_MILLIS) return;
        reminded.put(id, now);
        server().sendMessage(player, Message.LINK_REQUIRED);
    }

    // Checks the players still unlinked, or not yet known, every so often.
    private static synchronized void start() {
        if (started) return;
        started = true;

        NBBPlugin.instance.runTaskTimerAsynchronously(() -> {
            if (mode() == Mode.OFF) {
                // Turned off with /nodebb reload: let everyone go.
                restricted.clear();
                return;
            }
            for (Map.Entry<UUID, Status> entry : status.entrySet()) {
                UUID id = entry.getKey();
                if (entry.getValue() != Status.LINKED && !exempt.contains(id) && !told.contains(id)) check(id, false);
            }
        }, RECHECK_TICKS, RECHECK_TICKS);
    }

    // Asks the forum, off the main thread.
    private static void check(UUID id, boolean joined) {
        if (told.contains(id) || !checking.add(id)) return;

        NBBPlugin.instance.runTaskAsynchronously(() -> {
            try {
                Status answer = ask(id);
                // The forum's own word, if it came while the API was asked, stands.
                if (!told.contains(id)) update(id, answer, joined);
            } finally {
                checking.remove(id);
            }
        });
    }

    private static Status ask(UUID id) {
        String forum = PluginConfig.instance.getForumURL();
        if (!forum.endsWith("/")) forum += "/";
        String url = forum + "api/minecraft-integration/users/uuid/" + id.toString().replace("-", "");

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", NBBPlugin.NAME + "/" + NBBPlugin.VERSION);

            int code = connection.getResponseCode();
            drain(connection);

            if (code == 200) return answered(Status.LINKED);
            if (code == 404) return answered(Status.UNLINKED);

            if (code == 403) {
                failed("forbidden", "Require Linking can't tell who is linked: the forum doesn't let guests view its users (" + url + " answered 403). Players are not restricted until it does.");
            } else {
                failed("http " + code, "Require Linking can't tell who is linked: " + url + " answered " + code + ". Players are not restricted until it answers.");
            }
        } catch (IOException | RuntimeException e) {
            failed("unreachable", "Require Linking can't tell who is linked: could not reach " + url + " (" + e.getMessage() + "). Players are not restricted until it answers.");
        } finally {
            if (connection != null) connection.disconnect();
        }
        return Status.UNKNOWN;
    }

    private static void drain(HttpURLConnection connection) {
        try (InputStream in = connection.getResponseCode() < 400 ? connection.getInputStream() : connection.getErrorStream()) {
            if (in == null) return;
            byte[] buffer = new byte[4096];
            while (in.read(buffer) >= 0) { /* Read so the connection can be reused. */ }
        } catch (IOException ignored) {}
    }

    private static Status answered(Status result) {
        if (lastFailure != null) Logger.notice("Require Linking: the forum answers again.");
        lastFailure = null;
        return result;
    }

    private static void failed(String kind, String message) {
        if (!kind.equals(lastFailure)) Logger.notice(message);
        lastFailure = kind;
    }

    /** Whether an unlinked player is restricted now, and if not, how long they have left. */
    private static long graceLeft(UUID id) {
        if (mode() == Mode.STRICT) return 0;
        long grace = (long) (PluginConfig.instance.getLinkingGraceDays() * DAY);
        return Math.max(0, firstJoin(id) + grace - System.currentTimeMillis());
    }

    // Applies what the forum said, and tells the player what changed.
    private static void update(UUID id, Status now, boolean joined) {
        Object player = players.get(id);
        if (player == null) return; // Left while the forum was asked.

        Status before = status.put(id, now);
        if (now == Status.UNKNOWN && before != null && before != Status.UNKNOWN) {
            // Keep what was known before the forum stopped answering.
            status.put(id, before);
            return;
        }

        boolean wasRestricted = restricted.contains(id);
        boolean restrict = now == Status.UNLINKED && mode() != Mode.OFF && graceLeft(id) == 0;

        if (restrict) restricted.add(id);
        else restricted.remove(id);

        if (now == Status.LINKED) {
            if (wasRestricted) server().sendMessage(player, Message.LINK_REQUIRED_DONE);
            return;
        }
        if (now != Status.UNLINKED) return;

        if (restrict && (joined || !wasRestricted)) {
            reminded.put(id, System.currentTimeMillis());
            server().sendMessage(player, Message.LINK_REQUIRED);
        } else if (!restrict && joined) {
            server().sendMessage(player, Message.LINK_REQUIRED_SOON,
                Collections.singletonMap("%time%", describe(graceLeft(id))));
        }
    }

    /** Such as "3 days", "5 hours" or "10 minutes". */
    static String describe(long millis) {
        long minutes = Math.max(1, (millis + 59_999) / 60_000);
        if (minutes >= 2 * 24 * 60) return (minutes / (24 * 60)) + " days";
        if (minutes >= 2 * 60) return (minutes / 60) + " hours";
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }

    /** The players restricted now, for the platforms that check them each tick. */
    public static List<UUID> getRestricted() {
        return new ArrayList<>(restricted);
    }
}
