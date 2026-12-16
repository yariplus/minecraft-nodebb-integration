package com.radiofreederp.nodebbintegration.ranks;

import com.radiofreederp.nodebbintegration.MinecraftServerCommon;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.socketio.ESocketEvent;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the server's linked groups and the forum's groups of the same names
 * in step, both ways.
 *
 * The server owner lists the groups to link in the settings ("Linked
 * Groups"). For those, and only those:
 *
 * <ul>
 *   <li>{@code linkedRanks} tells the forum which they are, with their
 *       prefixes, when the plugin connects. The forum makes a group for each.</li>
 *   <li>{@code playerRanks} tells the forum which of them a player is in,
 *       when they join, and with LuckPerms whenever their groups change. The
 *       forum puts the player's linked forum users in the same groups.</li>
 *   <li>{@code eventSetRank}, from the forum, puts a player in one of them or
 *       takes them out, when a forum admin changes a linked user's groups.</li>
 * </ul>
 *
 * Nothing happens while the list is empty, as it is at first.
 */
public final class GroupSync {
    private GroupSync() {}

    private static RankProvider provider;
    private static boolean listening = false;

    // The missing groups already logged since the plugin last connected, so
    // that each is logged once, not on every join and group change.
    private static final Set<String> warned = ConcurrentHashMap.newKeySet();

    /**
     * LuckPerms when it is installed, else the platform's own (Vault, Sponge),
     * else null. Looked up again until found: LuckPerms may load after us.
     */
    public static synchronized RankProvider getProvider() {
        if (provider != null) return provider;

        if (luckPermsInstalled()) {
            try {
                provider = LuckPermsRanks.create();
            } catch (IllegalStateException notLoaded) {
                // Installed, but not loaded yet, or it failed to load.
            } catch (Throwable e) {
                Logger.error("Could not hook into LuckPerms: " + e);
            }
        }

        if (provider == null) provider = server().getPlatformRanks();
        if (provider != null) Logger.log("Using " + provider.getName() + " for permission groups.");

        return provider;
    }

    // Without naming LuckPermsRanks, which can't even be loaded without
    // LuckPerms on some platforms, such as Sponge.
    private static boolean luckPermsInstalled() {
        try {
            Class.forName("net.luckperms.api.LuckPermsProvider", false, GroupSync.class.getClassLoader());
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    private static MinecraftServerCommon server() {
        return NBBPlugin.instance.getMinecraftServer();
    }

    /** The groups to link, as the server owner wrote them. */
    private static List<String> configured() {
        return PluginConfig.instance.getLinkedGroups();
    }

    /**
     * The linked groups that exist, spelled as the permissions plugin spells
     * them. Groups in the settings that don't exist are logged, once each.
     */
    private static List<String> linkedGroups(RankProvider ranks) {
        List<String> existing = ranks.getGroups();
        List<String> linked = new ArrayList<>();

        for (String name : configured()) {
            String found = find(existing, name);
            if (found == null) {
                if (warned.add(name.toLowerCase())) Logger.notice("Linked group \"" + name + "\" is not a " + ranks.getName() + " group.");
            } else if (!linked.contains(found)) {
                linked.add(found);
            }
        }

        return linked;
    }

    private static String find(List<String> groups, String name) {
        for (String group : groups) if (group.equalsIgnoreCase(name)) return group;
        return null;
    }

    // Calls to the permissions plugin can block: they are made off the main
    // thread, unless the permissions plugin needs it.
    private static void run(RankProvider ranks, Runnable task) {
        Runnable safe = () -> {
            try {
                task.run();
            } catch (Throwable e) {
                Logger.error("Could not sync permission groups with the forum: " + e);
                if (PluginConfig.getDebug()) e.printStackTrace();
            }
        };

        try {
            if (ranks.needsMainThread()) {
                NBBPlugin.instance.runTask(safe);
            } else {
                NBBPlugin.instance.runTaskAsynchronously(safe);
            }
        } catch (Exception ignored) {} // The plugin is shutting down.
    }

    /** After connecting to the forum: tell it which groups are linked. */
    public static void onConnect() {
        warned.clear();
        if (configured().isEmpty()) return;

        RankProvider ranks = getProvider();
        if (ranks == null) {
            Logger.notice("Linked Groups are set, but there is no permissions plugin to get them from.");
            return;
        }

        listen(ranks);

        run(ranks, () -> {
            JSONArray list = new JSONArray();
            for (String group : linkedGroups(ranks)) {
                JSONObject rank = new JSONObject();
                rank.put("name", group);
                String prefix = ranks.getGroupPrefix(group);
                if (prefix != null && !prefix.isEmpty()) rank.put("prefix", prefix);
                rank.put("rank", ranks.getGroupWeight(group));
                list.put(rank);
            }

            JSONObject data = new JSONObject();
            data.put("ranks", list);
            SocketIOClient.emit(ESocketEvent.LINKED_RANKS, data, null);
        });
    }

    // Where the permissions plugin can tell (LuckPerms), send a player's
    // groups when they change.
    private static synchronized void listen(RankProvider ranks) {
        if (listening) return;

        listening = ranks.listen((id, name) -> {
            if (name != null && !configured().isEmpty()) sendPlayerRanks(id, name);
        });
    }

    /** When the plugin shuts down. */
    public static synchronized void close() {
        if (provider != null) provider.close();
        provider = null;
        listening = false;
    }

    /** After a player joined: tell the forum which linked groups they are in. */
    public static void onPlayerJoin(String id, String name) {
        if (configured().isEmpty()) return;

        UUID uuid = parseUUID(id);
        if (uuid != null && name != null) sendPlayerRanks(uuid, name);
    }

    private static void sendPlayerRanks(UUID id, String name) {
        RankProvider ranks = getProvider();
        if (ranks == null || SocketIOClient.disconnected()) return;

        run(ranks, () -> {
            List<String> linked = linkedGroups(ranks);
            JSONArray in = new JSONArray();
            for (String group : ranks.getPlayerGroups(id, name)) {
                String found = find(linked, group);
                if (found != null) in.put(found);
            }

            JSONObject data = new JSONObject();
            data.put("id", id.toString());
            data.put("name", name);
            data.put("ranks", in);
            SocketIOClient.emit(ESocketEvent.PLAYER_RANKS, data, null);
        });
    }

    /**
     * From the forum: {id, name, rank, member}. A forum admin put a linked
     * user in a linked group (member true) or took them out of it.
     */
    public static void onSetRank(Object args) {
        if (!(args instanceof JSONObject)) return;
        JSONObject data = (JSONObject) args;

        UUID id = parseUUID(data.optString("id", ""));
        String name = data.optString("name", "");
        String rank = data.optString("rank", "");
        boolean member = data.optBoolean("member", false);
        if (id == null || rank.isEmpty()) return;

        RankProvider ranks = getProvider();
        if (ranks == null) return;

        run(ranks, () -> {
            // Only groups the server owner linked, whatever the forum asks.
            String group = find(linkedGroups(ranks), rank);
            if (group == null) {
                Logger.notice("The forum asked to change " + name + "'s group \"" + rank + "\", which is not a linked group.");
                // The forum's groups go back to what the player is in.
                sendPlayerRanks(id, name);
                return;
            }

            boolean inGroup = find(ranks.getPlayerGroups(id, name), group) != null;
            if (inGroup == member) return;

            boolean changed;
            try {
                changed = ranks.setPlayerGroup(id, name, group, member);
            } catch (RuntimeException e) {
                changed = false;
                if (PluginConfig.getDebug()) e.printStackTrace();
            }

            if (!changed) {
                // Such as with Sponge's own permissions, whose groups are the
                // operator levels and can't be changed this way. The forum's
                // groups go back to what the player is in.
                Logger.error("Could not " + (member ? "add " + name + " to" : "remove " + name + " from") + " group " + group + ". " + ranks.getName() + " refused.");
                sendPlayerRanks(id, name);
                return;
            }

            Logger.notice((member ? "Added " + name + " to" : "Removed " + name + " from") + " group " + group + ", as on the forum.");

            // A permissions plugin that tells of changes has sent them already.
            if (!listening) sendPlayerRanks(id, name);
        });
    }

    /**
     * Every group and its members, for "/nodebb syncgroups":
     * {ranks: [{name, rank, prefix, linked, members: [{id, name}]}]}.
     * Blocks: call it off the main thread unless the provider needs it.
     */
    public static JSONObject getGroupsWithMembers(RankProvider ranks) {
        JSONObject data = new JSONObject();
        if (ranks == null) return data;

        List<String> groups = ranks.getGroups();
        List<String> linked = configured().isEmpty() ? new ArrayList<>() : linkedGroups(ranks);
        Map<String, List<RankProvider.Member>> members = ranks.getMembers(groups);

        JSONArray list = new JSONArray();
        for (String group : groups) {
            JSONObject rank = new JSONObject();
            rank.put("name", group);
            rank.put("rank", ranks.getGroupWeight(group));
            String prefix = ranks.getGroupPrefix(group);
            if (prefix != null && !prefix.isEmpty()) rank.put("prefix", prefix);
            if (linked.contains(group)) rank.put("linked", true);

            JSONArray memberList = new JSONArray();
            for (RankProvider.Member member : members.getOrDefault(group, new ArrayList<>())) {
                JSONObject player = new JSONObject();
                player.put("id", member.id.toString());
                player.put("name", member.name);
                memberList.put(player);
            }
            rank.put("members", memberList);
            list.put(rank);
        }

        data.put("ranks", list);
        return data;
    }

    /** Runs {@code task} with the groups and their members, where the provider wants it run. */
    public static void withGroupsWithMembers(java.util.function.Consumer<JSONObject> task) {
        RankProvider ranks = getProvider();
        if (ranks == null) {
            task.accept(new JSONObject());
            return;
        }
        run(ranks, () -> task.accept(getGroupsWithMembers(ranks)));
    }

    // The forum may send ids with or without dashes.
    static UUID parseUUID(String id) {
        if (id == null) return null;
        if (id.length() == 32) {
            id = id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-" + id.substring(16, 20) + "-" + id.substring(20);
        }
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
