package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.json.JSONObject;
import org.slf4j.LoggerFactory;

import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * NodeBB Integration as a Fabric mod, for dedicated servers. Players need
 * nothing installed: the mod adds no blocks, items or other synced content.
 * Fabric API is required.
 */
public class NodeBBIntegrationFabric implements DedicatedServerModInitializer, NodeBBIntegrationPlugin {

    // The shared code counts time in Minecraft ticks.
    private static final long MILLIS_PER_TICK = 50;

    private static final org.slf4j.Logger LOGGER = LoggerFactory.getLogger("NodeBB Integration");

    private final FabricServer minecraftServer = new FabricServer(this);

    // Fabric has no scheduler. Tasks for the server thread run from its tick.
    private final Queue<Runnable> nextTick = new ConcurrentLinkedQueue<>();
    private final List<Timer> timers = new CopyOnWriteArrayList<>();
    private ScheduledExecutorService async;

    private static final class Timer {
        final Runnable task;
        final int interval;
        int wait;

        Timer(Runnable task, int delay, int interval) {
            this.task = task;
            this.wait = delay;
            this.interval = interval;
        }
    }

    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTING.register(FabricServer::setServer);
        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onPlayerJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onPlayerLeave(handler.getPlayer()));
        // These are not called for chat or commands that another mod blocked.
        ServerMessageEvents.CHAT_MESSAGE.register(this::onChat);
        ServerMessageEvents.COMMAND_MESSAGE.register(this::onCommandMessage);
    }

    @Override
    public MinecraftServerCommon getMinecraftServer() {
        return minecraftServer;
    }

    @Override
    public void log(String message, Level level) {
        if (level.intValue() >= Level.SEVERE.intValue()) LOGGER.error(message);
        else if (level.intValue() >= Level.WARNING.intValue()) LOGGER.warn(message);
        else LOGGER.info(message);
    }

    @Override
    public void runTaskAsynchronously(Runnable task) {
        if (async != null) async.execute(task);
    }

    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        if (async != null) async.scheduleAtFixedRate(task, delay * MILLIS_PER_TICK, interval * MILLIS_PER_TICK, TimeUnit.MILLISECONDS);
    }

    @Override
    public void runTask(Runnable task) {
        nextTick.add(task);
    }

    @Override
    public void runTaskTimer(Runnable task, int delay, int interval) {
        timers.add(new Timer(task, delay, interval));
    }

    @Override
    public void initTaskTick() {
        new TaskStatus(this);
        new TaskPing(this);
    }

    @Override
    public void eventWebChat(Object... args) {
        if (args.length == 0 || !(args[0] instanceof JSONObject)) return;

        final String name = ((JSONObject) args[0]).optString("name", "");
        final String message = ((JSONObject) args[0]).optString("message", "");
        if (name.isEmpty() || message.isEmpty()) return;

        // Socket events arrive on the socket's own thread.
        runTask(() -> {
            MinecraftServer server = FabricServer.server();
            if (server == null) return;

            Component text = Component.literal("[")
                .append(Component.literal("WEB").withStyle(ChatFormatting.GOLD))
                .append(Component.literal("] <" + name + "> " + message));
            server.getPlayerList().broadcastSystemMessage(text, false);
        });
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        // Votes are not tracked on Fabric.
    }

    private void onServerStarted(MinecraftServer server) {
        NBBPlugin.instance = this;
        Logger.init(this);

        async = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "NodeBB Integration");
            thread.setDaemon(true);
            return thread;
        });

        // Loads config and updates if necessary.
        new YamlPluginConfig(FabricLoader.getInstance().getConfigDir().resolve(NBBPlugin.ID).toFile());

        SocketIOClient.create(this);
        initTaskTick();

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    private void onServerStopping(MinecraftServer server) {
        SocketIOClient.close();

        timers.clear();
        nextTick.clear();
        if (async != null) async.shutdownNow();
        async = null;

        FabricServer.setServer(null);
    }

    private void onServerTick(MinecraftServer server) {
        Runnable task;
        while ((task = nextTick.poll()) != null) run(task);

        for (Iterator<Timer> it = timers.iterator(); it.hasNext(); ) {
            Timer timer = it.next();
            if (--timer.wait > 0) continue;

            timer.wait = Math.max(1, timer.interval);
            run(timer.task);
        }
    }

    private static void run(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            LOGGER.error("A NodeBB Integration task failed", e);
        }
    }

    private void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nodebb")
            // Minecraft 26 accepts only its own permission checks here, and fails to start with any other.
            .requires(Commands.hasPermission(FabricServer.ADMIN))
            .executes(context -> nodebb(context, ""))
            .then(Commands.argument("args", FabricArguments.greedyString())
                .executes(context -> nodebb(context, FabricArguments.getString(context, "args")))));

        dispatcher.register(Commands.literal("link")
            .executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                new CommandLink().doCommand(player, null, player.getUUID().toString(), player.getName().getString());
                return 1;
            }));
    }

    private static int nodebb(CommandContext<CommandSourceStack> context, String args) {
        String[] words = args.trim().isEmpty() ? new String[0] : args.trim().split(" ", 2);

        // Everything after the option is the value, so names can have spaces.
        String action = words.length == 0 ? "help" : words.length == 1 ? "get" : "set";
        String option = words.length > 0 ? words[0] : null;
        String value = words.length > 1 ? words[1] : null;

        new CommandNodeBB().doCommand(context.getSource(), action, option, value);
        return 1;
    }

    private void onPlayerJoin(ServerPlayer player) {
        MinecraftServerEvents.onPlayerJoin(player, minecraftServer.getPlayerJSON(player));
    }

    private void onPlayerLeave(ServerPlayer player) {
        MinecraftServerEvents.onPlayerQuit(player, minecraftServer.getPlayerJSON(player));
    }

    // A player's /say and /me come here too, after onCommandMessage. Only
    // plain chat is sent from here, so that a /say reaches the forum once.
    private void onChat(PlayerChatMessage message, ServerPlayer player, ChatType.Bound params) {
        if (!params.chatType().is(ChatType.CHAT)) return;

        MinecraftServerEvents.onPlayerChat(player.getUUID().toString(), player.getName().getString(), message.signedContent());
    }

    // /say is sent to the forum's chat, from players and the console alike.
    private void onCommandMessage(PlayerChatMessage message, CommandSourceStack source, ChatType.Bound params) {
        if (!params.chatType().is(ChatType.SAY_COMMAND)) return;

        String text = message.decoratedContent().getString().trim();
        if (text.isEmpty()) return;

        String name = source.getEntity() instanceof ServerPlayer player ? player.getName().getString() : "Server";
        MinecraftServerEvents.onBroadcast(name, text);
    }
}
