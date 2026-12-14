package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.utils.Logger;
import org.bukkit.Bukkit;

/**
 * Optional access to PlaceholderAPI. Nothing here refers to PlaceholderAPI's
 * own classes, so the plugin still loads on servers without it. See
 * {@link PlaceholderAccess}.
 */
public final class PlaceholderHook
{
    private PlaceholderHook() {}

    // Whether the missing plugin was already reported, so it is said once.
    private static boolean warned = false;

    /** The placeholder's value for the server, not a player, or null if it can't be resolved. */
    public static String resolve(String name)
    {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            if (!warned) {
                warned = true;
                Logger.error("Placeholders are set in settings.yml, but PlaceholderAPI is not installed.");
            }
            return null;
        }

        try {
            return PlaceholderAccess.resolve(name);
        } catch (Throwable e) {
            Logger.log("Could not resolve placeholder " + name + ": " + e);
            return null;
        }
    }
}
