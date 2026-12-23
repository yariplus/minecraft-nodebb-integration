package com.radiofreederp.nodebbintegration.ranks;

import com.radiofreederp.nodebbintegration.utils.Logger;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Which players the forum has in each "to-server" linked group, as last
 * agreed with the forum.
 *
 * The forum puts a user in a linked group while the server says one of their
 * players is in it. For a group whose server changes must not reach the
 * forum, the server keeps saying what the forum last had, not what the
 * permissions plugin now has: this is that. A player with nothing kept yet
 * starts from the permissions plugin.
 *
 * Kept in linked-groups.json in the plugin's folder, so it lasts across
 * restarts, or only in memory where there is no folder.
 *
 * <pre>
 * {"linked": true, "players": {"&lt;uuid&gt;": {"name": "Notch", "groups": {"vip": true}}}}
 * </pre>
 *
 * "linked" is whether this server has told the forum of linked groups, and
 * not yet that there are none any more.
 */
final class ForumGroups {

    private final File file;
    private final JSONObject players;
    private boolean linked;

    ForumGroups(File folder) {
        this.file = folder == null ? null : new File(folder, "linked-groups.json");
        JSONObject root = read(file);
        JSONObject players = root.optJSONObject("players");
        this.players = players == null ? new JSONObject() : players;
        this.linked = root.optBoolean("linked", false);
    }

    private static JSONObject read(File file) {
        if (file != null && file.isFile()) {
            try {
                return new JSONObject(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            } catch (IOException | RuntimeException e) {
                Logger.error("Could not read " + file + ", so the forum's to-server groups start again from the server's: " + e.getMessage());
            }
        }
        return new JSONObject();
    }

    private static String key(String group) {
        return group.toLowerCase(Locale.ROOT);
    }

    /** Whether the forum may still have linked groups from this server. */
    synchronized boolean isLinked() {
        return linked;
    }

    synchronized void setLinked(boolean linked) {
        if (this.linked == linked) return;
        this.linked = linked;
        save();
    }

    /** Whether the forum has the player in the group, or null if not known yet. */
    synchronized Boolean get(UUID id, String group) {
        JSONObject player = players.optJSONObject(id.toString());
        if (player == null) return null;
        JSONObject groups = player.optJSONObject("groups");
        if (groups == null || !groups.has(key(group))) return null;
        return groups.optBoolean(key(group));
    }

    /** Records what the forum has, and saves it if it changed. */
    synchronized void set(UUID id, String name, String group, boolean member) {
        JSONObject player = players.optJSONObject(id.toString());
        if (player == null) {
            player = new JSONObject();
            players.put(id.toString(), player);
        }
        JSONObject groups = player.optJSONObject("groups");
        if (groups == null) {
            groups = new JSONObject();
            player.put("groups", groups);
        }

        boolean changed = !groups.has(key(group)) || groups.optBoolean(key(group)) != member
                || (name != null && !name.equals(player.optString("name", null)));
        if (!changed) return;

        groups.put(key(group), member);
        if (name != null && !name.isEmpty()) player.put("name", name);
        save();
    }

    /** Forgets every group but these, such as those no longer to-server. */
    synchronized void retain(java.util.Collection<String> groups) {
        java.util.Set<String> keep = new java.util.HashSet<>();
        for (String group : groups) keep.add(key(group));

        boolean changed = false;
        for (String id : new java.util.ArrayList<>(players.keySet())) {
            JSONObject player = players.optJSONObject(id);
            JSONObject kept = player == null ? null : player.optJSONObject("groups");
            if (kept != null) {
                for (String group : new java.util.ArrayList<>(kept.keySet())) {
                    if (!keep.contains(group)) {
                        kept.remove(group);
                        changed = true;
                    }
                }
            }
            if (kept == null || kept.isEmpty()) {
                players.remove(id);
                changed = true;
            }
        }
        if (changed) save();
    }

    /** What is kept for the group: each player's id, with their name and whether the forum has them in it. */
    synchronized Map<UUID, Map.Entry<String, Boolean>> all(String group) {
        Map<UUID, Map.Entry<String, Boolean>> found = new LinkedHashMap<>();
        for (String id : players.keySet()) {
            JSONObject player = players.optJSONObject(id);
            JSONObject groups = player == null ? null : player.optJSONObject("groups");
            if (groups == null || !groups.has(key(group))) continue;
            try {
                found.put(UUID.fromString(id), new java.util.AbstractMap.SimpleEntry<>(player.optString("name", ""), groups.optBoolean(key(group))));
            } catch (IllegalArgumentException ignored) {}
        }
        return found;
    }

    private void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
            JSONObject root = new JSONObject();
            root.put("linked", linked);
            root.put("players", players);
            File temp = new File(file.getPath() + ".tmp");
            Files.write(temp.toPath(), root.toString(2).getBytes(StandardCharsets.UTF_8));
            Files.move(temp.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            Logger.error("Could not save " + file + ": " + e.getMessage());
        }
    }
}
