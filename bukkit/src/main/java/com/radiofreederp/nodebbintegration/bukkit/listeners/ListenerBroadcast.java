package com.radiofreederp.nodebbintegration.bukkit.listeners;

import com.radiofreederp.nodebbintegration.ChatAudience;
import com.radiofreederp.nodebbintegration.MinecraftServerEvents;
import com.radiofreederp.nodebbintegration.bukkit.hooks.DynmapHook;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.BroadcastMessageEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Locale;
import java.util.Set;

/**
 * Sends /say and plugins' broadcasts to the forum's chat.
 */
public class ListenerBroadcast implements Listener {

    private static final String SAY_PERMISSION = "minecraft.command.say";
    private static final String ADMIN_PERMISSION = "nodebb.admin";

    // Whether the server is showing the forum's web chat. Main thread only.
    private static boolean showingWebChat = false;

    /**
     * Shows a web chat message to everyone in game, without sending it back
     * to the forum it came from. Must be called on the main thread, where the
     * server raises the broadcast's event before broadcastMessage returns.
     */
    public static void broadcastWebChat(String message) {
        showingWebChat = true;
        try {
            Bukkit.broadcastMessage(message);
        } finally {
            showingWebChat = false;
        }
    }

    // A plugin's message to everyone, such as an announcement.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroadcast(BroadcastMessageEvent event) {
        // The forum's own web chat. An asynchronous broadcast is another
        // plugin's, even if it comes while web chat is being shown.
        if (!event.isAsynchronous() && showingWebChat) return;

        if (!isToEveryone(event.getRecipients())) return;

        // Dynmap's web chat, which DynmapHook already sent.
        if (DynmapHook.isWebChatEcho(event.getMessage())) return;

        MinecraftServerEvents.onBroadcast("Server", event.getMessage());
    }

    /**
     * Broadcasts can be limited to players with a permission, such as admin
     * notices, and those must not reach a public forum. The event doesn't say
     * which permission was used, so only send one that reached every player,
     * one of them neither an operator nor a forum admin: with only staff
     * online, a staff notice reaches every player too.
     */
    private static boolean isToEveryone(Set<CommandSender> recipients) {
        return ChatAudience.<Player>isPublicBroadcast(Bukkit.getOnlinePlayers(), recipients,
            player -> player.isOp() || player.hasPermission(ADMIN_PERMISSION));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        String message = getSayMessage(event.getCommand());
        if (message != null) MinecraftServerEvents.onBroadcast("Server", message);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String message = getSayMessage(event.getMessage());
        if (message == null || !event.getPlayer().hasPermission(SAY_PERMISSION)) return;

        MinecraftServerEvents.onBroadcast(event.getPlayer().getName(), message);
    }

    // The text of a /say command, or null for any other command.
    private static String getSayMessage(String command) {
        command = command.trim();
        if (command.startsWith("/")) command = command.substring(1);

        String[] parts = command.split(" ", 2);
        String label = parts[0].toLowerCase(Locale.ROOT);
        if (!label.equals("say") && !label.equals("minecraft:say")) return null;

        return parts.length > 1 && !parts[1].trim().isEmpty() ? parts[1].trim() : null;
    }
}
