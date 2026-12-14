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

    /** The placeholder's value for the server, not a player, or null if it can't be resolved. */
    public static String resolve(String name)
    {
        // Without it, only the built-in placeholders are sent.
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return null;

        try {
            return PlaceholderAccess.resolve(name);
        } catch (Throwable e) {
            Logger.log("Could not resolve placeholder " + name + ": " + e);
            return null;
        }
    }
}
