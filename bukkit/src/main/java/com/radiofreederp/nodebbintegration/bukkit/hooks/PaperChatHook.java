package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.bukkit.listeners.ListenerPlayerChat;
import com.radiofreederp.nodebbintegration.utils.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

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
    private static final String AUDIENCE_CLASS = "net.kyori.adventure.audience.Audience";
    private static final String POINTER_CLASS = "net.kyori.adventure.pointer.Pointer";
    private static final String IDENTITY_CLASS = "net.kyori.adventure.identity.Identity";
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

            // The viewers as a chat plugin leaves them. CarbonChat puts in objects of
            // its own that pass messages on to a player, so look for the players
            // behind them, and tell them by their id.
            Class<?> audienceType = find(AUDIENCE_CLASS);
            final Method forEachAudience = audienceType.getMethod("forEachAudience", Consumer.class);
            final Method getPointer = audienceType.getMethod("get", find(POINTER_CLASS));
            final Object uuidPointer = find(IDENTITY_CLASS).getField("UUID").get(null);

            // Last and only if not cancelled, so that we see what the other plugins made of it.
            Bukkit.getPluginManager().registerEvent(type, new PaperChatHook(), EventPriority.MONITOR, (listener, event) -> {
                if (!type.isInstance(event)) return;

                try {
                    List<Object> viewers = new ArrayList<>();
                    Consumer<Object> add = viewers::add;
                    for (Object viewer : (Collection<?>) getViewers.invoke(event)) forEachAudience.invoke(viewer, add);

                    // The viewers can include the console, which has no id and doesn't matter.
                    Set<UUID> ids = new HashSet<>();
                    for (Object viewer : viewers) {
                        Object id = viewer instanceof Player
                            ? ((Player) viewer).getUniqueId()
                            : ((Optional<?>) getPointer.invoke(viewer, uuidPointer)).orElse(null);
                        if (id instanceof UUID) ids.add((UUID) id);
                    }

                    ListenerPlayerChat.onChat(((PlayerEvent) event).getPlayer(),
                        (String) serialize.invoke(serializer, getMessage.invoke(event)), ids);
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
