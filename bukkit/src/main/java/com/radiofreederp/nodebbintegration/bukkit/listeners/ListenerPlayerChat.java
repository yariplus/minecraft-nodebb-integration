package com.radiofreederp.nodebbintegration.bukkit.listeners;

import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationBukkit;
import com.radiofreederp.nodebbintegration.listeners.ListenerNodeBBIntegration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ListenerPlayerChat extends ListenerNodeBBIntegration implements Listener {

    public ListenerPlayerChat(NodeBBIntegrationBukkit plugin) { super(plugin); }

    // Monitor, so that we only see chat that no other plugin cancelled.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        MinecraftServerEvents.onPlayerChat(event.getPlayer().getUniqueId().toString(), event.getPlayer().getName(), event.getMessage());
    }
}
