package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.NodeBBIntegrationBukkit;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Optional access to Vault. Nothing here refers to Vault's own classes, so
 * the plugin still loads on servers without Vault. See {@link VaultAccess}.
 */
public final class VaultHook
{
    private VaultHook() {}

    private static final String[] NONE = new String[0];

    private static boolean hasChat = false;
    private static boolean hasPermission = false;

    public static void hook(NodeBBIntegrationBukkit plugin)
    {
        hasChat = false;
        hasPermission = false;

        if (Bukkit.getPluginManager().getPlugin("Vault") == null) {
            Logger.log("Vault was not found, player prefixes and groups will not be sent.");
            return;
        }

        try {
            hasChat = VaultAccess.setupChat(plugin);
            hasPermission = VaultAccess.setupPermissions(plugin);
        } catch (Throwable e) {
            Logger.error("Could not hook into Vault: " + e);
            return;
        }

        if (hasChat)       Logger.log("Hooked into Vault Chat.");
        if (hasPermission) Logger.log("Hooked into Vault Permissions.");
    }

    public static boolean hasChat() { return hasChat; }
    public static boolean hasPermission() { return hasPermission; }

    // Permission plugins may not support every lookup, so every call may fail.

    public static String getPrimaryGroup(Player player) {
        if (!hasChat) return null;
        try { return VaultAccess.chat.getPrimaryGroup(player); } catch (Exception e) { return null; }
    }

    public static String getPlayerPrefix(Player player) {
        if (!hasChat) return null;
        try { return VaultAccess.chat.getPlayerPrefix(player); } catch (Exception e) { return null; }
    }

    public static String getPlayerSuffix(Player player) {
        if (!hasChat) return null;
        try { return VaultAccess.chat.getPlayerSuffix(player); } catch (Exception e) { return null; }
    }

    public static boolean hasGroupSupport() {
        if (!hasPermission) return false;
        try { return VaultAccess.permission.hasGroupSupport(); } catch (Exception e) { return false; }
    }

    /** The permissions plugin behind Vault, such as "GroupManager". */
    public static String getPermissionPluginName() {
        try { return VaultAccess.permission.getName(); } catch (Exception e) { return null; }
    }

    public static String[] getGroups() {
        if (!hasGroupSupport()) return NONE;
        try {
            String[] groups = VaultAccess.permission.getGroups();
            return groups == null ? NONE : groups;
        } catch (Exception e) { return NONE; }
    }

    public static String getGroupPrefix(String world, String group) {
        if (!hasChat) return null;
        try { return VaultAccess.chat.getGroupPrefix(world, group); } catch (Exception e) { return null; }
    }

    // In every world: a null world is global to Vault.
    /**
     * Puts a player in a group or takes them out, in every world if the
     * permissions plugin can, else in the given world. GroupManager can do
     * every world only for players who are online, as it looks up the world
     * they are in.
     */
    public static boolean setPlayerGroup(String world, OfflinePlayer player, String group, boolean member) {
        if (!hasGroupSupport()) return false;
        if (change(null, player, group, member)) return true;
        return world != null && change(world, player, group, member);
    }

    private static boolean change(String world, OfflinePlayer player, String group, boolean member) {
        try {
            return member
                    ? VaultAccess.permission.playerAddGroup(world, player, group)
                    : VaultAccess.permission.playerRemoveGroup(world, player, group);
        } catch (Exception e) { return false; }
    }

    /**
     * Whether the player is in the group, as the permissions plugin counts
     * it: LuckPerms, PermissionsEx and GroupManager count groups the player
     * inherits.
     */
    public static boolean playerInGroup(String world, OfflinePlayer player, String group) {
        if (!hasGroupSupport()) return false;
        try { return VaultAccess.permission.playerInGroup(world, player, group); } catch (Exception e) { return false; }
    }

    public static String[] getPlayerGroups(String world, OfflinePlayer player) {
        if (!hasGroupSupport()) return NONE;
        try {
            String[] groups = VaultAccess.permission.getPlayerGroups(world, player);
            return groups == null ? NONE : groups;
        } catch (Exception e) { return NONE; }
    }
}
