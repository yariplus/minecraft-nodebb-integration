package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.regex.Pattern;

/**
 * Sends Dynmap's web chat to the forum's chat as broadcasts from "Dynmap".
 *
 * Dynmap's event is found by name, so the plugin builds and loads without
 * Dynmap. Dynmap then broadcasts the message in game itself, which
 * {@link #isWebChatEcho} lets the broadcast listener skip, so that it reaches
 * the forum once.
 */
public final class DynmapHook implements Listener
{
    private DynmapHook() {}

    private static final String EVENT_CLASS = "org.dynmap.DynmapWebChatEvent";

    // Without a login, Dynmap names web chatters by their address. Those are
    // not sent to a public forum.
    private static final Pattern ADDRESS = Pattern.compile("[0-9.]+|[0-9a-fA-F:]*:[0-9a-fA-F:.]*");

    // The message Dynmap is about to broadcast in game, and when.
    private static String echo = null;
    private static long echoTime = 0;

    public static void hook(Plugin plugin)
    {
        Plugin dynmap = Bukkit.getPluginManager().getPlugin("dynmap");
        if (dynmap == null) return;

        try {
            Class<?> type = Class.forName(EVENT_CLASS, true, dynmap.getClass().getClassLoader());
            if (!Event.class.isAssignableFrom(type)) return;

            final Method getName = type.getMethod("getName");
            final Method getMessage = type.getMethod("getMessage");
            final Method isProcessed = type.getMethod("isProcessed");

            @SuppressWarnings("unchecked")
            Class<? extends Event> eventType = (Class<? extends Event>) type;

            // Last and only if not cancelled: Dynmap shows web chat in game
            // only when no other plugin cancelled or handled it.
            Bukkit.getPluginManager().registerEvent(eventType, new DynmapHook(), EventPriority.MONITOR, (listener, event) -> {
                if (!type.isInstance(event)) return;

                try {
                    if ((Boolean) isProcessed.invoke(event)) return;

                    String name = (String) getName.invoke(event);
                    String message = (String) getMessage.invoke(event);
                    if (message == null || message.trim().isEmpty()) return;

                    echo = message;
                    echoTime = System.currentTimeMillis();

                    // A request without a name reaches us as the text "null".
                    boolean anonymous = name == null || name.trim().isEmpty() || name.trim().equals("null")
                        || ADDRESS.matcher(name.trim()).matches();
                    MinecraftServerEvents.onBroadcast("Dynmap", anonymous ? message : name.trim() + ": " + message);
                } catch (ReflectiveOperationException e) {
                    Logger.error("Could not read a Dynmap web chat message: " + e);
                }
            }, plugin, true);

            Logger.log("Hooked into Dynmap web chat.");
        } catch (ReflectiveOperationException | LinkageError e) {
            Logger.error("Could not hook into Dynmap web chat: " + e);
        }
    }

    /**
     * Whether an in-game broadcast is Dynmap showing the web chat message
     * that was just sent to the forum. Dynmap broadcasts it right after its
     * event, on the same tick.
     */
    public static boolean isWebChatEcho(String broadcast)
    {
        if (echo == null) return false;

        boolean recent = System.currentTimeMillis() - echoTime < 1000;
        boolean matches = broadcast != null && broadcast.contains(echo);

        if (!recent || matches) echo = null;
        return recent && matches;
    }
}
