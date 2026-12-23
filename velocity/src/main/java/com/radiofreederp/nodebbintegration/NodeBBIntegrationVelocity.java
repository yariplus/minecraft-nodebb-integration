package com.radiofreederp.nodebbintegration;

import com.google.inject.Inject;
import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.json.JSONObject;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

@Plugin(
    id = NBBPlugin.ID,
    name = NBBPlugin.NAME,
    version = NBBPlugin.VERSION,
    description = "Connects the proxy to a NodeBB forum running Minecraft Integration.",
    url = "https://github.com/yariplus/minecraft-nodebb-integration",
    authors = {"yariplus"},
    // Loaded first if installed, for its placeholders.
    dependencies = {
        @Dependency(id = "miniplaceholders", optional = true),
        // RedisBungee, now named ValioBungee, for the players on every proxy of a network.
        @Dependency(id = "redisbungee", optional = true)
    }
)
public class NodeBBIntegrationVelocity implements NodeBBIntegrationPlugin {

    // The shared code counts time in Minecraft ticks.
    private static final long MILLIS_PER_TICK = 50;

    private final ProxyServer proxy;
    private final org.slf4j.Logger logger;
    private final Path dataDirectory;
    private final VelocityServer minecraftServer;

    @Inject
    public NodeBBIntegrationVelocity(ProxyServer proxy, org.slf4j.Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
        this.minecraftServer = new VelocityServer(proxy);
    }

    @Override
    public MinecraftServerCommon getMinecraftServer() {
        return minecraftServer;
    }

    @Override
    public void log(String message, Level level) {
        if (level.intValue() >= Level.SEVERE.intValue()) logger.error(message);
        else if (level.intValue() >= Level.WARNING.intValue()) logger.warn(message);
        else logger.info(message);
    }

    // A proxy has no main thread, every task runs on the scheduler's threads.
    @Override
    public void runTaskAsynchronously(Runnable task) {
        proxy.getScheduler().buildTask(this, task).schedule();
    }

    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        proxy.getScheduler().buildTask(this, task)
            .delay(delay * MILLIS_PER_TICK, TimeUnit.MILLISECONDS)
            .repeat(interval * MILLIS_PER_TICK, TimeUnit.MILLISECONDS)
            .schedule();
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

        proxy.sendMessage(Component.text("[")
            .append(Component.text("WEB", NamedTextColor.GOLD))
            .append(Component.text("] <" + name + "> " + message)));
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        // Set static instance.
        NBBPlugin.instance = this;

        // Start logger.
        Logger.init(this);

        // Loads config and updates if necessary.
        new YamlPluginConfig(dataDirectory.toFile());

        // Start the socket client.
        SocketIOClient.create(this);

        // Send the status and ping on a timer.
        initTaskTick();

        // Register commands.
        CommandManager commands = proxy.getCommandManager();
        commands.register(commands.metaBuilder("nodebb").plugin(this).build(), new NodeBBCommand());
        commands.register(commands.metaBuilder("link").plugin(this).build(), new LinkCommand());

        MinecraftServerEvents.noticeProxyChat();

        PluginConfig.setDebug(false);
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        // Try to close the connection gracefully.
        SocketIOClient.close();
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        MinecraftServerEvents.onPlayerJoin(event.getPlayer(), minecraftServer.getPlayerJSON(event.getPlayer()));
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        // Only players that finished logging in were reported as joined.
        DisconnectEvent.LoginStatus status = event.getLoginStatus();
        if (status != DisconnectEvent.LoginStatus.SUCCESSFUL_LOGIN && status != DisconnectEvent.LoginStatus.PRE_SERVER_JOIN) return;

        MinecraftServerEvents.onPlayerQuit(event.getPlayer(), minecraftServer.getPlayerJSON(event.getPlayer()));
    }

    // Velocity has no broadcast command of its own. Those of the common
    // broadcast plugins are sent to the forum's chat, if the sender may run
    // them. Last, so that only commands no other plugin denied are sent.
    private static final Set<String> BROADCAST_COMMANDS = Set.of("alert", "broadcast");

    @Subscribe(order = PostOrder.LAST)
    public void onCommand(CommandExecuteEvent event) {
        if (!event.getResult().isAllowed()) return;

        String command = event.getResult().getCommand().orElse(event.getCommand()).trim();
        String[] parts = command.split(" ", 2);
        String alias = parts[0].toLowerCase(Locale.ROOT);

        if (!BROADCAST_COMMANDS.contains(alias) || parts.length < 2 || parts[1].isBlank()) return;
        if (!proxy.getCommandManager().hasCommand(alias, event.getCommandSource())) return;

        // These plugins mostly take MiniMessage, whose tags the forum would show as text.
        MinecraftServerEvents.onBroadcast("Server", MiniMessage.miniMessage().stripTags(parts[1].trim()));
    }

    // Chat is only read here. Changing or cancelling signed chat on a proxy disconnects the player.
    // Last, so that only chat no other plugin denied is sent, as they changed it.
    @Subscribe(order = PostOrder.LAST)
    public void onPlayerChat(PlayerChatEvent event) {
        if (!event.getResult().isAllowed()) return;

        String message = event.getResult().getMessage().orElse(event.getMessage());
        MinecraftServerEvents.onProxyChat(event.getPlayer().getUniqueId().toString(), event.getPlayer().getUsername(), message);
    }

    private static final class NodeBBCommand extends CommandNodeBB implements SimpleCommand {
        @Override
        public void execute(Invocation invocation) {
            String[] args = invocation.arguments();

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

            doCommand(invocation.source(), action, option, value);
        }

        @Override
        public boolean hasPermission(Invocation invocation) {
            return invocation.source().hasPermission(VelocityServer.ADMIN_PERMISSION);
        }
    }

    private static final class LinkCommand extends CommandLink implements SimpleCommand {
        @Override
        public void execute(Invocation invocation) {
            CommandSource source = invocation.source();

            // Sender needs to be a player.
            if (!(source instanceof Player)) {
                source.sendMessage(Component.text("Command needs to be run by a player."));
                return;
            }

            Player player = (Player) source;

            doCommand(player, null, player.getUniqueId().toString(), player.getUsername());
        }
    }
}
