package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.bukkit.commands.CommandLinkBukkit;
import com.radiofreederp.nodebbintegration.bukkit.commands.CommandNodeBBBukkit;
import com.radiofreederp.nodebbintegration.bukkit.hooks.AfkHook;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.bukkit.hooks.DynmapHook;
import com.radiofreederp.nodebbintegration.bukkit.hooks.VaultHook;
import com.radiofreederp.nodebbintegration.bukkit.listeners.*;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import com.radiofreederp.nodebbintegration.utils.WebChat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.logging.Level;

public class NodeBBIntegrationBukkit extends JavaPlugin implements NodeBBIntegrationPlugin {

    private MinecraftServerCommon minecraftServer = new BukkitServer(this);
    @Override
    public MinecraftServerCommon getMinecraftServer() {
        return minecraftServer;
    }

    @Override
    public void log(String message, Level level) {
        getLogger().log(level, message);
    }

    @Override
    public void runTaskAsynchronously(Runnable task) {
        Bukkit.getScheduler().runTaskAsynchronously(this, task);
    }

    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, task, delay, interval);
    }

    @Override
    public void runTask(Runnable task) {
        Bukkit.getScheduler().runTask(this, task);
    }

	@Override
	public void runTaskTimer(Runnable task, int delay, int interval) {
		Bukkit.getScheduler().runTaskTimer(this, task, delay, interval);
	}

    /** Tells the forum if a player vanished or returned. */
    public void seen(Player player) {
        MinecraftServerEvents.onPlayerSeen(player.getUniqueId().toString(), BukkitServer.isVanished(player), () -> minecraftServer.getPlayerJSON(player));
    }

    @Override
    public void initTaskTick() {
        new TaskStatus(this);
        new TaskPing(this);
        runTaskTimer(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) seen(player);
        }, 20, 20);
    }

    @Override
    public void eventWebChat(Object... args) {
        final WebChat chat = WebChat.parse(args);
        if (chat == null) return;

        // Socket events arrive on the socket's own thread.
        runTask(() -> ListenerBroadcast.broadcastWebChat("[" + ChatColor.GOLD + "WEB" + ChatColor.RESET + "] <" + chat.name + "> " + chat.message));
    }

    @Override
    public void onEnable() {
        // Set static instance.
        NBBPlugin.instance = this;

        // Start logger.
        Logger.init(this);

        // Loads config and updates if necessary.
        new YamlPluginConfig(getDataFolder());

        // Start the socket client.
        SocketIOClient.create(this);

        // Monitor the TPS.
        initTaskTick();

        // Initialize NBBPlugin Hooks
        VaultHook.hook(this);

        // Register listeners.
        getServer().getPluginManager().registerEvents(new ListenerPlayerJoin(this), this);
        getServer().getPluginManager().registerEvents(new ListenerPlayerQuit(this), this);
        ListenerPlayerChat.register(this);
        getServer().getPluginManager().registerEvents(new ListenerServerListPing(this), this);
        getServer().getPluginManager().registerEvents(new ListenerBroadcast(), this);
        getServer().getPluginManager().registerEvents(new ListenerLinkRequirement(), this);
        AfkHook.register(this);
        DynmapHook.hook(this);

        // Register commands.
        this.getCommand("nodebb").setExecutor(new CommandNodeBBBukkit());
        this.getCommand("link").setExecutor(new CommandLinkBukkit());

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    @Override
    public void onDisable() {
        try {
            // Try to close the connection gracefully.
            SocketIOClient.close();
        } catch (Exception e) {
            // Any error doesn't matter.
        }
    }
}
