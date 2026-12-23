package com.radiofreederp.nodebbintegration.bukkit.listeners;

import com.radiofreederp.nodebbintegration.BukkitServer;
import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationBukkit;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class ListenerPlayerJoin implements Listener {

    private NodeBBIntegrationBukkit plugin;

    public ListenerPlayerJoin(NodeBBIntegrationPlugin plugin) {
        this.plugin = (NodeBBIntegrationBukkit)plugin;
    }

    // Last, once a vanish plugin has marked a player who joins vanished.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {

        // A vanished player joins, to the forum, when they show themselves.
        if (BukkitServer.isVanished(event.getPlayer())) {
            plugin.seen(event.getPlayer());
            return;
        }

        MinecraftServerEvents.onPlayerJoin(event.getPlayer(), plugin.getMinecraftServer().getPlayerJSON(event.getPlayer()));
    }
}
