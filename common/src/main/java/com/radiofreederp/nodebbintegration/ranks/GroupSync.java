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
import java.util.HashMap;
import java.util.LinkedHashMap;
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
 * Each linked group may also count the groups a player inherits, and says
 * which way changes go (see {@link LinkedGroup}). By default the forum only
 * mirrors the server. A change the server won't make sends the player's
 * groups back, so the forum's go back to match.
 *
 * For groups that take changes from the forum ("back sync"), the server
 * also asks the forum who is in its group ({@code forumRankMembers}) when it
 * connects, when a player joins, and on "/nodebb syncgroups", and puts those
 * players in the group here. The forum offers a newly linked player the
 * groups their user is already in with {@code eventSetRank}.
 *
 * Nothing happens while the list is empty, as it is at first, except that a
 * forum this server gave linked groups before is told once that there are none.
 */
public final class GroupSync {
    private GroupSync() {}

    private static RankProvider provider;
    private static boolean listening = false;
    private static ForumGroups forumGroups;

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
    private static List<LinkedGroup> configured() {
        return PluginConfig.instance.getLinkedGroups();
    }

    /** Whether any linked group counts inherited groups, for providers that tell of parent changes. */
    static boolean countsInherited() {
        for (LinkedGroup group : configured()) if (group.inherited) return true;
        return false;
    }

    private static synchronized ForumGroups forumGroups() {
        if (forumGroups == null) forumGroups = new ForumGroups(PluginConfig.instance.getDataFolder());
        return forumGroups;
    }

    /**
     * The linked groups that exist, spelled as the permissions plugin spells
     * them. Groups in the settings that don't exist are logged, once each.
     */
    private static List<LinkedGroup> linkedGroups(RankProvider ranks) {
        List<String> existing = ranks.getGroups();
        List<LinkedGroup> linked = new ArrayList<>();

        for (LinkedGroup group : configured()) {
            String found = find(existing, group.name);
            if (found == null) {
                if (warned.add(group.name.toLowerCase())) Logger.notice("Linked group \"" + group.name + "\" is not a " + ranks.getName() + " group.");
            } else if (findLinked(linked, found) == null) {
                linked.add(group.named(found));
            }
        }

        return linked;
    }

    private static String find(List<String> groups, String name) {
        if (groups == null) return null;
        for (String group : groups) if (group.equalsIgnoreCase(name)) return group;
        return null;
    }

    private static LinkedGroup findLinked(List<LinkedGroup> groups, String name) {
        for (LinkedGroup group : groups) if (group.name.equalsIgnoreCase(name)) return group;
        return null;
    }

    /** The groups a player is in on the server: their own, and all of them where inherited ones count. */
    private static final class Membership {
        final List<String> own;
        final List<String> all;

        private Membership(List<String> own, List<String> all) {
            this.own = own;
            this.all = all;
        }

        /** Whether the player is in the group, as it counts for the group. */
        boolean in(LinkedGroup group) {
            return find(group.inherited ? all : own, group.name) != null;
        }

        boolean inOwn(LinkedGroup group) {
            return find(own, group.name) != null;
        }
    }

    private static Membership membership(RankProvider ranks, List<LinkedGroup> linked, UUID id, String name) {
        List<String> own = ranks.getPlayerGroups(id, name);
        List<String> all = own;

        boolean inherited = false;
        for (LinkedGroup group : linked) inherited |= group.inherited;

        if (inherited) {
            List<String> found = ranks.getInheritedPlayerGroups(id, name);
            if (found != null) {
                // Own groups count wherever inherited ones do.
                all = new ArrayList<>(found);
                for (String group : own) if (find(all, group) == null) all.add(group);
            } else if (warned.add("inherited:" + ranks.getName())) {
                Logger.notice(ranks.getName() + " can't tell which groups a player inherits, so linked groups count only a player's own groups.");
            }
        }

        return new Membership(own, all);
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
        if (configured().isEmpty()) {
            unlinkAll();
            return;
        }

        RankProvider ranks = getProvider();
        if (ranks == null) {
            Logger.notice("Linked Groups are set, but there is no permissions plugin to get them from.");
            return;
        }

        listen(ranks);

        // What the forum has is kept only for groups whose server changes
        // don't reach it.
        List<String> toServer = new ArrayList<>();
        for (LinkedGroup group : configured()) if (!group.toForum()) toServer.add(group.name);
        forumGroups().retain(toServer);

        run(ranks, () -> {
            JSONArray list = new JSONArray();
            for (LinkedGroup group : linkedGroups(ranks)) {
                JSONObject rank = new JSONObject();
                rank.put("name", group.name);
                String prefix = ranks.getGroupPrefix(group.name);
                if (prefix != null && !prefix.isEmpty()) rank.put("prefix", prefix);
                rank.put("rank", ranks.getGroupWeight(group.name));
                list.put(rank);
            }

            JSONObject data = new JSONObject();
            data.put("ranks", list);
            forumGroups().setLinked(true);
            // Once the forum knows the ranks, catch up on its members.
            SocketIOClient.emit(ESocketEvent.LINKED_RANKS, data, args -> backSync(ranks, null, added -> {
                if (!listening) for (Map.Entry<UUID, String> player : added.entrySet()) sendPlayerRanks(player.getKey(), player.getValue());
            }));
        });
    }

    /**
     * The list was emptied: tells the forum, if it still has groups from this
     * server. Only then, as the forum keeps one list for each API key: a
     * backend that never linked any would clear the list of the proxy it
     * shares a key with. Tried at each connect until the forum takes it.
     */
    private static void unlinkAll() {
        ForumGroups kept = forumGroups();
        kept.retain(new ArrayList<>());
        if (!kept.isLinked()) return;

        JSONObject data = new JSONObject();
        data.put("ranks", new JSONArray());
        SocketIOClient.emit(ESocketEvent.LINKED_RANKS, data, args -> {
            // Unless groups were linked again meanwhile.
            if (SocketIOClient.getError(args) == null && configured().isEmpty()) kept.setLinked(false);
        });
    }

    /**
     * Back sync: asks the forum which linked players are in the forum groups
     * of linked groups that take changes from the forum, and puts them in
     * those groups here. Only {@code only}, or every linked player if null.
     * Then calls {@code after} with the players it added to a group, off the
     * socket's thread. Nothing is asked when no group takes forum changes.
     */
    private static void backSync(RankProvider ranks, UUID only, java.util.function.Consumer<Map<UUID, String>> after) {
        boolean any = false;
        for (LinkedGroup group : configured()) any |= group.toServer();

        if (!any || SocketIOClient.disconnected()) {
            run(ranks, () -> after.accept(new HashMap<>()));
            return;
        }

        JSONObject data = new JSONObject();
        if (only != null) data.put("id", only.toString());

        SocketIOClient.emit(ESocketEvent.FORUM_RANK_MEMBERS, data, args -> {
            String error = SocketIOClient.getError(args);
            Object result = SocketIOClient.getResult(args);

            run(ranks, () -> {
                Map<UUID, String> added = new LinkedHashMap<>();
                try {
                    if (error != null || !(result instanceof JSONObject)) {
                        if (warned.add("back-sync")) Logger.notice("The forum can't say who is in its linked groups, so players it already has in them are not added here. It needs nodebb-plugin-minecraft-integration#190.");
                    } else {
                        added = applyBackSync(ranks, (JSONObject) result, only);
                    }
                } finally {
                    after.accept(added);
                }
            });
        });
    }

    // {ranks: [{name, members: [{id, name}]}]}, from forumRankMembers.
    private static Map<UUID, String> applyBackSync(RankProvider ranks, JSONObject result, UUID only) {
        List<LinkedGroup> linked = linkedGroups(ranks);
        Map<UUID, Membership> looked = new HashMap<>();
        Map<UUID, String> added = new LinkedHashMap<>();
        JSONArray list = result.optJSONArray("ranks");
        if (list == null) return added;

        for (int i = 0; i < list.length(); i++) {
            JSONObject rank = list.optJSONObject(i);
            LinkedGroup group = rank == null ? null : findLinked(linked, rank.optString("name", ""));
            if (group == null || !group.toServer()) continue;

            java.util.Set<UUID> onForum = new java.util.HashSet<>();
            JSONArray members = rank.optJSONArray("members");
            for (int j = 0; members != null && j < members.length(); j++) {
                JSONObject member = members.optJSONObject(j);
                UUID id = member == null ? null : parseUUID(member.optString("id", ""));
                String name = member == null ? "" : member.optString("name", "");
                if (id == null || name.isEmpty() || (only != null && !only.equals(id))) continue;
                onForum.add(id);

                if (!group.toForum()) forumGroups().set(id, name, group.name, true);

                Membership membership = looked.get(id);
                if (membership == null) {
                    membership = membership(ranks, linked, id, name);
                    looked.put(id, membership);
                }
                if (membership.in(group)) continue;

                boolean changed;
                try {
                    changed = ranks.setPlayerGroup(id, name, group.name, true);
                } catch (RuntimeException e) {
                    changed = false;
                    if (PluginConfig.getDebug()) e.printStackTrace();
                }

                if (changed) {
                    Logger.notice("Added " + name + " to group " + group.name + ", as they are in it on the forum.");
                    looked.remove(id);
                    added.put(id, name);
                } else if (only == null) {
                    // Catching up every player, such as when the server
                    // connects. Some permissions plugins can't change players
                    // they haven't seen yet (GroupManager): sending their
                    // groups back would take the user out of the forum's
                    // group, the very thing to copy. Tried again when they join.
                    Logger.log("Could not add " + name + " to group " + group.name + ", as on the forum, yet. " + ranks.getName() + " refused. Trying again when they join.");
                } else {
                    Logger.error("Could not add " + name + " to group " + group.name + ", as on the forum. " + ranks.getName() + " refused.");
                    // The forum's group goes back to what the player is in.
                    if (!group.toForum()) forumGroups().set(id, name, group.name, false);
                    added.put(id, name);
                }
            }

            // Asked about one player: the forum's answer is all it has for them.
            if (only != null && !group.toForum() && !onForum.contains(only)) {
                Boolean kept = forumGroups().get(only, group.name);
                if (kept == null || kept) forumGroups().set(only, null, group.name, false);
            }
        }

        return added;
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
        forumGroups = null;
    }

    /** After a player joined: tell the forum which linked groups they are in. */
    public static void onPlayerJoin(String id, String name) {
        if (configured().isEmpty()) return;

        UUID uuid = parseUUID(id);
        if (uuid == null || name == null) return;

        RankProvider ranks = getProvider();
        if (ranks == null || SocketIOClient.disconnected()) return;

        // The forum's groups first, where they count here, then the player's.
        backSync(ranks, uuid, added -> sendPlayerRanks(uuid, name));
    }

    private static void sendPlayerRanks(UUID id, String name) {
        RankProvider ranks = getProvider();
        if (ranks == null || SocketIOClient.disconnected()) return;

        run(ranks, () -> {
            List<LinkedGroup> linked = linkedGroups(ranks);
            Membership membership = membership(ranks, linked, id, name);

            JSONArray in = new JSONArray();
            for (LinkedGroup group : linked) {
                boolean member = membership.in(group);

                // The forum keeps what it last had, whatever the server has now.
                if (!group.toForum()) {
                    Boolean kept = forumGroups().get(id, group.name);
                    if (kept == null) {
                        forumGroups().set(id, name, group.name, member);
                    } else {
                        member = kept;
                    }
                }

                if (member) in.put(group.name);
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

        // With no linked groups there is nothing to answer with: an empty
        // list would undo the change on the forum. The forum asks when the
        // list was just emptied, or for another server with the same API key.
        if (configured().isEmpty()) return;

        RankProvider ranks = getProvider();
        if (ranks == null) return;

        run(ranks, () -> {
            // Only groups the server owner linked, whatever the forum asks.
            List<LinkedGroup> linked = linkedGroups(ranks);
            LinkedGroup group = findLinked(linked, rank);
            if (group == null) {
                Logger.notice("The forum asked to change " + name + "'s group \"" + rank + "\", which is not a linked group.");
                // The forum's groups go back to what the player is in.
                sendPlayerRanks(id, name);
                return;
            }

            String change = member ? "add " + name + " to" : "remove " + name + " from";

            if (!group.toServer()) {
                Logger.notice("The forum asked to " + change + " group " + group.name + ", which only goes from the server to the forum.");
                sendPlayerRanks(id, name);
                return;
            }

            Membership before = membership(ranks, linked, id, name);
            ForumGroups kept = group.toForum() ? null : forumGroups();

            // What the forum has now, even if the server already had it so.
            if (kept != null) kept.set(id, name, group.name, member);

            if (before.in(group) == member) return;

            if (!member && !before.inOwn(group)) {
                // Only through another group: taking it away from the player
                // would take it from everyone in that group.
                Logger.notice("The forum asked to " + change + " group " + group.name + ", but " + name + " only inherits it. Ignored.");
                if (kept != null) kept.set(id, name, group.name, true);
                sendPlayerRanks(id, name);
                return;
            }

            boolean changed;
            try {
                changed = ranks.setPlayerGroup(id, name, group.name, member);
            } catch (RuntimeException e) {
                changed = false;
                if (PluginConfig.getDebug()) e.printStackTrace();
            }

            if (!changed) {
                // Such as with Sponge's own permissions, whose groups are the
                // operator levels and can't be changed this way. The forum's
                // groups go back to what the player is in.
                Logger.error("Could not " + change + " group " + group.name + ". " + ranks.getName() + " refused.");
                if (kept != null) kept.set(id, name, group.name, before.in(group));
                sendPlayerRanks(id, name);
                return;
            }

            Logger.notice((member ? "Added " + name + " to" : "Removed " + name + " from") + " group " + group.name + ", as on the forum.");

            // Taken out of their own group, a player may still inherit it.
            if (group.inherited && !member && membership(ranks, linked, id, name).in(group)) {
                Logger.notice(name + " still inherits group " + group.name + " through another group.");
                if (kept != null) kept.set(id, name, group.name, true);
                sendPlayerRanks(id, name);
                return;
            }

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
        List<LinkedGroup> linked = configured().isEmpty() ? new ArrayList<>() : linkedGroups(ranks);
        Map<String, List<RankProvider.Member>> members = ranks.getMembers(groups);

        // Linked groups list their members as the forum should have them.
        Map<UUID, Membership> looked = new HashMap<>();
        for (LinkedGroup group : linked) members.put(group.name, linkedMembers(ranks, linked, group, members, looked));

        JSONArray list = new JSONArray();
        for (String group : groups) {
            JSONObject rank = new JSONObject();
            rank.put("name", group);
            rank.put("rank", ranks.getGroupWeight(group));
            String prefix = ranks.getGroupPrefix(group);
            if (prefix != null && !prefix.isEmpty()) rank.put("prefix", prefix);
            if (findLinked(linked, group) != null) rank.put("linked", true);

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

    /**
     * The players in a linked group as it counts: with those who inherit it,
     * where that counts, and as the forum last had it, where server changes
     * don't reach the forum.
     */
    private static List<RankProvider.Member> linkedMembers(RankProvider ranks, List<LinkedGroup> linked, LinkedGroup group, Map<String, List<RankProvider.Member>> members, Map<UUID, Membership> looked) {
        Map<UUID, String> found = new LinkedHashMap<>();
        for (RankProvider.Member member : members.getOrDefault(group.name, new ArrayList<>())) found.put(member.id, member.name);

        if (group.inherited) {
            // Anyone in any group may inherit it.
            Map<UUID, String> everyone = new LinkedHashMap<>();
            for (List<RankProvider.Member> list : members.values()) for (RankProvider.Member member : list) everyone.put(member.id, member.name);

            for (Map.Entry<UUID, String> player : everyone.entrySet()) {
                if (found.containsKey(player.getKey())) continue;
                Membership membership = looked.get(player.getKey());
                if (membership == null) {
                    membership = membership(ranks, linked, player.getKey(), player.getValue());
                    looked.put(player.getKey(), membership);
                }
                if (membership.in(group)) found.put(player.getKey(), player.getValue());
            }
        }

        if (!group.toForum()) {
            for (Map.Entry<UUID, Map.Entry<String, Boolean>> kept : forumGroups().all(group.name).entrySet()) {
                if (!kept.getValue().getValue()) {
                    found.remove(kept.getKey());
                } else if (!found.containsKey(kept.getKey()) && !kept.getValue().getKey().isEmpty()) {
                    found.put(kept.getKey(), kept.getValue().getKey());
                }
            }
        }

        List<RankProvider.Member> list = new ArrayList<>();
        for (Map.Entry<UUID, String> player : found.entrySet()) list.add(new RankProvider.Member(player.getKey(), player.getValue()));
        return list;
    }

    /** Runs {@code task} with the groups and their members, where the provider wants it run. */
    public static void withGroupsWithMembers(java.util.function.Consumer<JSONObject> task) {
        RankProvider ranks = getProvider();
        if (ranks == null) {
            task.accept(new JSONObject());
            return;
        }
        // The forum's members first, where they count here.
        backSync(ranks, null, added -> task.accept(getGroupsWithMembers(ranks)));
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
