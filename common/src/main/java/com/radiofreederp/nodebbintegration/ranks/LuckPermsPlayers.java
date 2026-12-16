package com.radiofreederp.nodebbintegration.ranks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.UUID;

/**
 * An online player's prefix, primary group and groups from LuckPerms, in the
 * player's current contexts, as Bukkit sends them through Vault.
 *
 * Load this class only once LuckPerms' classes are known to be there:
 * {@link PlayerRanks} checks first.
 */
final class LuckPermsPlayers {
    private LuckPermsPlayers() {}

    private static QueryOptions queryOptions(LuckPerms luckPerms, User user) {
        return luckPerms.getContextManager().getQueryOptions(user)
                .orElseGet(() -> luckPerms.getContextManager().getStaticQueryOptions());
    }

    static String getPrefix(UUID id) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        // Loaded while the player is online, else null.
        User user = luckPerms.getUserManager().getUser(id);
        if (user == null) return null;
        return user.getCachedData().getMetaData(queryOptions(luckPerms, user)).getPrefix();
    }

    static void addTo(JSONObject player, UUID id) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        // Loaded while the player is online, else null.
        User user = luckPerms.getUserManager().getUser(id);
        if (user == null) return;

        QueryOptions options = queryOptions(luckPerms, user);

        String prefix = user.getCachedData().getMetaData(options).getPrefix();
        if (prefix != null) player.put("prefix", prefix);

        String suffix = user.getCachedData().getMetaData(options).getSuffix();
        if (suffix != null) player.put("suffix", suffix);

        player.put("primaryGroup", user.getPrimaryGroup());

        // Every group the player is in, directly or through inheritance, as
        // Vault's LuckPerms support gives them on Bukkit.
        JSONArray groups = new JSONArray();
        for (Group group : user.getInheritedGroups(options)) groups.put(group.getName());
        player.put("groups", groups);
    }
}
