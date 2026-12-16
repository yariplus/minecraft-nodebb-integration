package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.ranks.RankProvider;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ranks through Vault, when LuckPerms is not installed. Vault does not say
 * when a player's groups change, so the forum hears of it when they join, or
 * from "/nodebb syncgroups".
 */
public final class VaultRanks implements RankProvider {

    @Override
    public String getName() {
        String plugin = VaultHook.getPermissionPluginName();
        return plugin == null ? "Vault" : plugin + " (through Vault)";
    }

    // Many permissions plugins behind Vault are not thread-safe.
    @Override public boolean needsMainThread() { return true; }

    // Groups are looked up in the main world, as the forum's prefixes are.
    private static String world() {
        return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0).getName();
    }

    @Override
    public List<String> getGroups() {
        return new ArrayList<>(Arrays.asList(VaultHook.getGroups()));
    }

    @Override
    public String getGroupPrefix(String group) {
        return VaultHook.getGroupPrefix(world(), group);
    }

    @Override
    public List<String> getPlayerGroups(UUID id, String name) {
        return new ArrayList<>(Arrays.asList(VaultHook.getPlayerGroups(world(), Bukkit.getOfflinePlayer(id))));
    }

    // Vault has no call for it: ask, group by group, whether the player is in
    // it, which counts inherited groups where the permissions plugin does.
    @Override
    public List<String> getInheritedPlayerGroups(UUID id, String name) {
        String world = world();
        OfflinePlayer player = Bukkit.getOfflinePlayer(id);

        List<String> groups = new ArrayList<>();
        for (String group : VaultHook.getGroups()) {
            if (VaultHook.playerInGroup(world, player, group)) groups.add(group);
        }
        return groups;
    }

    @Override
    public boolean setPlayerGroup(UUID id, String name, String group, boolean member) {
        return VaultHook.setPlayerGroup(world(), Bukkit.getOfflinePlayer(id), group, member);
    }

    @Override
    public Map<String, List<Member>> getMembers(Collection<String> groups) {
        Map<String, List<Member>> members = new LinkedHashMap<>();
        for (String group : groups) members.put(group, new ArrayList<>());

        String world = world();
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
            if (player.getName() == null) continue;

            for (String group : VaultHook.getPlayerGroups(world, player)) {
                List<Member> list = members.get(group);
                if (list != null) list.add(new Member(player.getUniqueId(), player.getName()));
            }
        }

        return members;
    }
}
