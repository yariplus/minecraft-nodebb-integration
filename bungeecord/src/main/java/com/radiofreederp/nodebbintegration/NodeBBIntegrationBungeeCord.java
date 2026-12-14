package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class NodeBBIntegrationBungeeCord extends Plugin implements NodeBBIntegrationPlugin, Listener {

    // /alert and /alertraw, sent to the forum's chat.
    private final AlertForwarding alerts = new AlertForwarding();

    // The shared code counts time in Minecraft ticks.
    private static final long MILLIS_PER_TICK = 50;

    private final BungeeCordServer minecraftServer = new BungeeCordServer();

    @Override
    public MinecraftServerCommon getMinecraftServer() {
        return minecraftServer;
    }

    @Override
    public void log(String message, Level level) {
        getLogger().log(level, message);
    }

    // A proxy has no main thread, every task runs on the scheduler's threads.
    @Override
    public void runTaskAsynchronously(Runnable task) {
        getProxy().getScheduler().runAsync(this, task);
    }

    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        getProxy().getScheduler().schedule(this, task, delay * MILLIS_PER_TICK, interval * MILLIS_PER_TICK, TimeUnit.MILLISECONDS);
    }

    @Override
    public void runTask(Runnable task) {
        runTaskAsynchronously(task);
    }

    @Override
    public void runTaskTimer(Runnable task, int delay, int interval) {
        runTaskTimerAsynchronously(task, delay, interval);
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

        final String name = ((JSONObject) args[0]).optString("name", "");
        final String message = ((JSONObject) args[0]).optString("message", "");
        if (name.isEmpty() || message.isEmpty()) return;

        getProxy().broadcast(TextComponent.fromLegacy("[" + ChatColor.GOLD + "WEB" + ChatColor.RESET + "] <" + name + "> " + message));
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        // Votes are not tracked on a proxy.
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

        // Send the status and ping on a timer.
        initTaskTick();

        // Register listeners and commands.
        getProxy().getPluginManager().registerListener(this, this);
        getProxy().getPluginManager().registerCommand(this, new NodeBBCommand());
        getProxy().getPluginManager().registerCommand(this, new LinkCommand());
        alerts.enable(this);

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    @Override
    public void onDisable() {
        alerts.disable();

        // Try to close the connection gracefully.
        SocketIOClient.close();
    }

    @EventHandler
    public void onPostLogin(PostLoginEvent event) {
        MinecraftServerEvents.onPlayerJoin(event.getPlayer(), minecraftServer.getPlayerJSON(event.getPlayer()));
    }

    @EventHandler
    public void onDisconnect(PlayerDisconnectEvent event) {
        MinecraftServerEvents.onPlayerQuit(event.getPlayer(), minecraftServer.getPlayerJSON(event.getPlayer()));
    }

    // Last, so that we only see chat that no other plugin cancelled. Chat is only read here.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(ChatEvent event) {
        if (event.isCancelled() || event.isCommand()) return;
        if (!(event.getSender() instanceof ProxiedPlayer)) return;

        ProxiedPlayer player = (ProxiedPlayer) event.getSender();
        MinecraftServerEvents.onPlayerChat(player.getUniqueId().toString(), player.getName(), event.getMessage());
    }

    private static final class NodeBBCommand extends Command {
        private final CommandNodeBB command = new CommandNodeBB();

        NodeBBCommand() {
            super("nodebb", BungeeCordServer.ADMIN_PERMISSION);
        }

        @Override
        public void execute(CommandSender sender, String[] args) {
            String action;
            String option = null;
            String value = null;

            if (args.length == 0) {
                action = "help";
            } else if (args.length == 1) {
                action = "get";
                option = args[0];
            } else {
                action = "set";
                option = args[0];
                // Everything after the option is the value, so names can have spaces.
                value = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            }

            command.doCommand(sender, action, option, value);
        }
    }

    private static final class LinkCommand extends Command {
        private final CommandLink command = new CommandLink();

        LinkCommand() {
            super("link");
        }

        @Override
        public void execute(CommandSender sender, String[] args) {
            // Sender needs to be a player.
            if (!(sender instanceof ProxiedPlayer)) {
                sender.sendMessage(TextComponent.fromLegacy("Command needs to be run by a player."));
                return;
            }

            ProxiedPlayer player = (ProxiedPlayer) sender;

            command.doCommand(player, null, player.getUniqueId().toString(), player.getName());
        }
    }
}
