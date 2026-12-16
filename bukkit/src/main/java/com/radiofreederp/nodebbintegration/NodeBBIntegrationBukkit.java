package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.bukkit.commands.CommandLinkBukkit;
import com.radiofreederp.nodebbintegration.bukkit.commands.CommandNodeBBBukkit;
import com.radiofreederp.nodebbintegration.bukkit.commands.CommandRegisterBukkit;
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
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.plugin.java.JavaPlugin;
import org.json.JSONObject;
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

    @Override
    public void initTaskTick() {
        new TaskStatus(this);
        new TaskPing(this);
    }

    @Override
    public void eventWebChat(Object... args) {
        // Interpret message.
        if (args.length == 0 || !(args[0] instanceof JSONObject)) return;

        final String name = ((JSONObject)args[0]).optString("name", "");
        final String message = ((JSONObject)args[0]).optString("message", "");
        if (name.isEmpty() || message.isEmpty()) return;

        // Socket events arrive on the socket's own thread.
        runTask(() -> Bukkit.broadcastMessage("[" + ChatColor.GOLD + "WEB" + ChatColor.RESET + "] <" + name + "> " + message));
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        Logger.log("Got eventGetPlayerVotes");

        // Interpret message.
        // TODO: Should be an error object.
        if (req.length == 0 || req[0] == null) return;

        Logger.log("Compiling votes...");
        //JSONObject res = getPluginConfig().getPlayerVotes((JSONObject)req[0]);

        Logger.log("Sending votes...");
        //SocketIOClient.emit("PlayerVotes", res, cb -> {});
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
        getServer().getPluginManager().registerEvents(new ListenerPlayerChat(this), this);
        getServer().getPluginManager().registerEvents(new ListenerServerListPing(this), this);
        getServer().getPluginManager().registerEvents(new ListenerBroadcast(), this);
        getServer().getPluginManager().registerEvents(new ListenerLinkRequirement(), this);
        AfkHook.register(this);
        DynmapHook.hook(this);

        // Register commands.
        this.getCommand("nodebb").setExecutor(new CommandNodeBBBukkit());
        this.getCommand("register").setExecutor(new CommandRegisterBukkit());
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
