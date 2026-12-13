package com.radiofreederp.nodebbintegration.bukkit.hooks;

import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Holds the Vault services. Only {@link VaultHook} may touch this class, and
 * only after it has checked that Vault is installed.
 */
final class VaultAccess
{
    private VaultAccess() {}

    static Permission permission = null;
    static Chat chat = null;

    static boolean setupPermissions(JavaPlugin plugin)
    {
        RegisteredServiceProvider<Permission> provider = plugin.getServer().getServicesManager().getRegistration(Permission.class);
        permission = provider == null ? null : provider.getProvider();
        return permission != null;
    }

    static boolean setupChat(JavaPlugin plugin)
    {
        RegisteredServiceProvider<Chat> provider = plugin.getServer().getServicesManager().getRegistration(Chat.class);
        chat = provider == null ? null : provider.getProvider();
        return chat != null;
    }
}
