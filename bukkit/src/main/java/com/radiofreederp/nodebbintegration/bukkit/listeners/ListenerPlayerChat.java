package com.radiofreederp.nodebbintegration.bukkit.listeners;

import com.radiofreederp.nodebbintegration.ChatAudience;
import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationBukkit;
import com.radiofreederp.nodebbintegration.bukkit.hooks.PaperChatHook;
import com.radiofreederp.nodebbintegration.listeners.ListenerNodeBBIntegration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ListenerPlayerChat extends ListenerNodeBBIntegration implements Listener {

    public ListenerPlayerChat(NodeBBIntegrationBukkit plugin) { super(plugin); }

    /**
     * Listens to Paper's chat event, or to Bukkit's where there is no such
     * event. Never to both: Paper raises Bukkit's first, before plugins that
     * use Paper's event had their say, and the chat would be sent twice.
     */
    public static void register(NodeBBIntegrationBukkit plugin) {
        if (PaperChatHook.isPresent()) PaperChatHook.hook(plugin);
        else Bukkit.getPluginManager().registerEvents(new ListenerPlayerChat(plugin), plugin);
    }

    // Monitor, so that we only see chat that no other plugin cancelled.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        onChat(event.getPlayer(), event.getMessage(), ids(event.getRecipients()));
    }

    /**
     * Chat plugins limit a message, such as to a channel, by taking players
     * off its recipients. The recipients are the players' ids, as a plugin
     * may have replaced the players with objects of its own.
     */
    public static void onChat(Player player, String message, Set<UUID> recipients) {
        if (!ChatAudience.forwardsChat(ids(Bukkit.getOnlinePlayers()), recipients)) return;

        MinecraftServerEvents.onPlayerChat(player.getUniqueId().toString(), player.getName(), message);
    }

    private static Set<UUID> ids(Collection<? extends Player> players) {
        Set<UUID> ids = new HashSet<>();
        for (Player player : players) ids.add(player.getUniqueId());
        return ids;
    }
}
