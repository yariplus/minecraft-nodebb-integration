package com.radiofreederp.nodebbintegration.bukkit.hooks;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.OfflinePlayer;

/**
 * Calls PlaceholderAPI. Only {@link PlaceholderHook} may touch this class, and
 * only after it has checked that PlaceholderAPI is enabled.
 */
final class PlaceholderAccess
{
    private PlaceholderAccess() {}

    static String resolve(String name)
    {
        String placeholder = "%" + name + "%";
        String value = PlaceholderAPI.setPlaceholders((OfflinePlayer) null, placeholder);

        // PlaceholderAPI leaves placeholders it doesn't know as they are.
        return value == null || value.equals(placeholder) ? null : value;
    }
}
