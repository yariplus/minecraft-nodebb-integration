package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.bukkit.listeners.ListenerPlayerChat;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collection;

/**
 * Reads chat from Paper's own chat event, which comes after Bukkit's and
 * carries over what plugins did to that one. It is found by name, as the
 * plugin is built against Spigot, which doesn't have it.
 */
public final class PaperChatHook implements Listener
{
    private PaperChatHook() {}

    private static final String EVENT_CLASS = "io.papermc.paper.event.player.AsyncChatEvent";
    private static final String COMPONENT_CLASS = "net.kyori.adventure.text.Component";
    private static final String SERIALIZER_CLASS = "net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer";

    // The server's own classes, not a copy some plugin brings along.
    private static Class<?> find(String name) throws ClassNotFoundException
    {
        return Class.forName(name, true, Event.class.getClassLoader());
    }

    public static boolean isPresent()
    {
        try {
            find(EVENT_CLASS);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    public static void hook(Plugin plugin)
    {
        try {
            Class<? extends Event> type = find(EVENT_CLASS).asSubclass(Event.class);
            final Method getMessage = type.getMethod("message");
            final Method getViewers = type.getMethod("viewers");

            // The text as Bukkit's event has it, with § colour codes.
            Class<?> serializerType = find(SERIALIZER_CLASS);
            final Object serializer = serializerType.getMethod("legacySection").invoke(null);
            final Method serialize = serializerType.getMethod("serialize", find(COMPONENT_CLASS));

            // Last and only if not cancelled, so that we see what the other plugins made of it.
            Bukkit.getPluginManager().registerEvent(type, new PaperChatHook(), EventPriority.MONITOR, (listener, event) -> {
                if (!type.isInstance(event)) return;

                try {
                    // The viewers can include the console, which is no player and doesn't matter.
                    ListenerPlayerChat.onChat(((PlayerEvent) event).getPlayer(),
                        (String) serialize.invoke(serializer, getMessage.invoke(event)),
                        (Collection<?>) getViewers.invoke(event));
                } catch (ReflectiveOperationException e) {
                    Logger.error("Could not read a chat message: " + e);
                }
            }, plugin, true);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            // Bukkit's event would send messages that plugins limit on Paper's, so send none.
            Logger.error("Could not listen to Paper's chat, so chat is not sent to the forum: " + e);
        }
    }
}
