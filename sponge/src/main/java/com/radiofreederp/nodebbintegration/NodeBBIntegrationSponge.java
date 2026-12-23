package com.radiofreederp.nodebbintegration;

import com.google.inject.Inject;
import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Afk;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import com.radiofreederp.nodebbintegration.utils.WebChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.spongepowered.api.Server;
import org.spongepowered.api.Sponge;
import org.spongepowered.api.command.Command;
import org.spongepowered.api.command.CommandResult;
import org.spongepowered.api.command.parameter.Parameter;
import org.spongepowered.api.config.ConfigDir;
import org.spongepowered.api.entity.living.player.server.ServerPlayer;
import org.spongepowered.api.event.Listener;
import org.spongepowered.api.event.Order;
import org.spongepowered.api.event.command.ExecuteCommandEvent;
import org.spongepowered.api.event.entity.MoveEntityEvent;
import org.spongepowered.api.event.entity.RotateEntityEvent;
import org.spongepowered.api.event.lifecycle.RegisterCommandEvent;
import org.spongepowered.api.event.lifecycle.StartedEngineEvent;
import org.spongepowered.api.event.lifecycle.StoppingEngineEvent;
import org.spongepowered.api.event.message.PlayerChatEvent;
import org.spongepowered.api.event.network.ServerSideConnectionEvent;
import org.spongepowered.api.scheduler.Task;
import org.spongepowered.api.util.Ticks;
import org.spongepowered.plugin.PluginContainer;
import org.spongepowered.plugin.builtin.jvm.Plugin;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Collection;
import java.util.Locale;
import java.util.logging.Level;
import java.util.stream.Collectors;

@Plugin(NBBPlugin.ID)
public class NodeBBIntegrationSponge implements NodeBBIntegrationPlugin {

    // The shared code counts time in Minecraft ticks.
    private static final long MILLIS_PER_TICK = 50;

    private final PluginContainer container;
    private final org.apache.logging.log4j.Logger logger;
    private final Path configDir;
    private final SpongeServer minecraftServer;

    @Inject
    public NodeBBIntegrationSponge(PluginContainer container, org.apache.logging.log4j.Logger logger, @ConfigDir(sharedRoot = false) Path configDir) {
        this.container = container;
        this.logger = logger;
        this.configDir = configDir;
        this.minecraftServer = new SpongeServer(this);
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

    @Override
    public void runTaskAsynchronously(Runnable task) {
        Sponge.asyncScheduler().submit(Task.builder().plugin(container).execute(task).build());
    }

    // The async scheduler counts real time, not ticks.
    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        Sponge.asyncScheduler().submit(Task.builder().plugin(container).execute(task)
            .delay(Duration.ofMillis(delay * MILLIS_PER_TICK))
            .interval(Duration.ofMillis(interval * MILLIS_PER_TICK))
            .build());
    }

    @Override
    public void runTask(Runnable task) {
        Sponge.server().scheduler().submit(Task.builder().plugin(container).execute(task).build());
    }

    @Override
    public void runTaskTimer(Runnable task, int delay, int interval) {
        Sponge.server().scheduler().submit(Task.builder().plugin(container).execute(task)
            .delay(Ticks.of(delay))
            .interval(Ticks.of(interval))
            .build());
    }

    @Override
    public void initTaskTick() {
        new TaskStatus(this);
        new TaskPing(this);
        runTaskTimer(() -> {
            for (ServerPlayer player : Sponge.server().onlinePlayers()) seen(player);
        }, 20, 20);
    }

    // Tells the forum if a player vanished or returned.
    private void seen(ServerPlayer player) {
        MinecraftServerEvents.onPlayerSeen(player.uniqueId().toString(), SpongeServer.isVanished(player), () -> minecraftServer.getPlayerJSON(player));
    }

    @Override
    public void eventWebChat(Object... args) {
        final WebChat chat = WebChat.parse(args);
        if (chat == null) return;

        // Socket events arrive on the socket's own thread.
        runTask(() -> Sponge.server().broadcastAudience().sendMessage(Component.text("[")
            .append(Component.text("WEB", NamedTextColor.GOLD))
            .append(Component.text("] <" + chat.name + "> " + chat.message))));
    }

    @Listener
    public void onServerStarted(StartedEngineEvent<Server> event) {
        // Set static instance.
        NBBPlugin.instance = this;

        // Start logger.
        Logger.init(this);

        // Loads config and updates if necessary.
        new YamlPluginConfig(configDir.toFile());

        // Start the socket client.
        SocketIOClient.create(this);

        // Send the status and ping on a timer.
        initTaskTick();

        // Holds back unlinked players when Require Linking is on.
        Sponge.eventManager().registerListeners(container, new SpongeLinkRequirement());

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    @Listener
    public void onServerStopping(StoppingEngineEvent<Server> event) {
        // Try to close the connection gracefully.
        SocketIOClient.close();
    }

    @Listener
    public void onRegisterCommands(RegisterCommandEvent<Command.Parameterized> event) {
        Parameter.Value<String> args = Parameter.remainingJoinedStrings().key("args").optional().build();

        event.register(container, Command.builder()
            .shortDescription(Component.text("NodeBB Integration parent command."))
            .permission(SpongeServer.ADMIN_PERMISSION)
            .addParameter(args)
            .executor(context -> {
                String[] words = context.one(args).map(String::trim).filter(s -> !s.isEmpty()).map(s -> s.split(" ", 2)).orElse(new String[0]);

                // Everything after the option is the value, so names can have spaces.
                String action = words.length == 0 ? "help" : words.length == 1 ? "get" : "set";
                String option = words.length > 0 ? words[0] : null;
                String value = words.length > 1 ? words[1] : null;

                new CommandNodeBB().doCommand(context.cause().audience(), action, option, value);
                return CommandResult.success();
            })
            .build(), "nodebb");

        event.register(container, Command.builder()
            .shortDescription(Component.text("Get a link that connects your player to your forum account."))
            .executor(context -> {
                // Sender needs to be a player.
                if (!(context.cause().root() instanceof ServerPlayer)) {
                    return CommandResult.error(Component.text("Command needs to be run by a player."));
                }

                ServerPlayer player = (ServerPlayer) context.cause().root();

                new CommandLink().doCommand(player, null, player.uniqueId().toString(), player.name());
                return CommandResult.success();
            })
            .build(), "link");
    }

    @Listener
    public void onPlayerJoin(ServerSideConnectionEvent.Join event) {
        Afk.active(event.player().uniqueId());

        // A vanished player joins, to the forum, when they show themselves.
        if (SpongeServer.isVanished(event.player())) {
            seen(event.player());
            return;
        }

        MinecraftServerEvents.onPlayerJoin(event.player(), minecraftServer.getPlayerJSON(event.player()));
    }

    @Listener
    public void onPlayerLeave(ServerSideConnectionEvent.Leave event) {
        MinecraftServerEvents.onPlayerQuit(event.player(), minecraftServer.getPlayerJSON(event.player()));
        Afk.forget(event.player().uniqueId());
    }

    // Sponge keeps no idle time, so each player's last move, look, chat or command is kept here.
    @Listener(order = Order.POST)
    public void onPlayerMove(MoveEntityEvent event) {
        if (event.entity() instanceof ServerPlayer) Afk.active(event.entity().uniqueId());
    }

    @Listener(order = Order.POST)
    public void onPlayerRotate(RotateEntityEvent event) {
        if (event.entity() instanceof ServerPlayer) Afk.active(event.entity().uniqueId());
    }

    @Listener(order = Order.POST)
    public void onPlayerCommand(ExecuteCommandEvent.Pre event) {
        Object source = event.commandCause().root();
        if (source instanceof ServerPlayer) Afk.active(((ServerPlayer) source).uniqueId());
    }

    // /say is sent to the forum's chat once it has run.
    @Listener(order = Order.POST)
    public void onCommand(ExecuteCommandEvent.Post event) {
        String command = event.command().toLowerCase(Locale.ROOT);
        if (!command.equals("say") && !command.equals("minecraft:say")) return;
        if (!event.result().isSuccess() || event.arguments().trim().isEmpty()) return;

        Object source = event.commandCause().root();
        String name = source instanceof ServerPlayer ? ((ServerPlayer) source).name() : "Server";

        MinecraftServerEvents.onBroadcast(name, event.arguments().trim());
    }

    // Last, so that we only see chat that no other plugin cancelled or limited.
    @Listener(order = Order.POST)
    public void onPlayerChat(PlayerChatEvent.Submit event) {
        event.player().ifPresent(player -> Afk.active(player.uniqueId()));

        // A plugin limits a message, such as to a channel, with a filter.
        Collection<ServerPlayer> online = Sponge.server().onlinePlayers();
        Collection<ServerPlayer> recipients = event.filter()
            .<Collection<ServerPlayer>>map(filter -> online.stream().filter(filter).collect(Collectors.toSet()))
            .orElse(online);
        if (!ChatAudience.forwardsChat(online, recipients)) return;

        event.player().ifPresent(player -> MinecraftServerEvents.onPlayerChat(
            player.uniqueId().toString(),
            player.name(),
            PlainTextComponentSerializer.plainText().serialize(event.message())));
    }
}
