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
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.json.JSONObject;
import org.slf4j.LoggerFactory;

import java.util.logging.Level;

/**
 * NodeBB Integration as a Fabric mod, for dedicated servers. Players need
 * nothing installed: the mod adds no blocks, items or other synced content.
 * Fabric API is required. What differs between Fabric API versions is in
 * FabricEvents.
 */
public class NodeBBIntegrationFabric implements DedicatedServerModInitializer, NodeBBIntegrationPlugin {

    private static final org.slf4j.Logger LOGGER = LoggerFactory.getLogger("NodeBB Integration");

    private final FabricServer minecraftServer = new FabricServer(this);

    private final VanillaScheduler scheduler = new VanillaScheduler(LOGGER::error);

    @Override
    public void onInitializeServer() {
        ServerLifecycleEvents.SERVER_STARTING.register(FabricServer::setServer);
        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onPlayerJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onPlayerLeave(handler.getPlayer()));
        FabricEvents.listen(this);
        FabricLinkRequirement.listen();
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
        scheduler.runTaskAsynchronously(task);
    }

    @Override
    public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        scheduler.runTaskTimerAsynchronously(task, delay, interval);
    }

    @Override
    public void runTask(Runnable task) {
        scheduler.runTask(task);
    }

    @Override
    public void runTaskTimer(Runnable task, int delay, int interval) {
        scheduler.runTaskTimer(task, delay, interval);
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

            Component text = Vanilla.literal("[")
                .append(Vanilla.literal("WEB").withStyle(ChatFormatting.GOLD))
                .append(Vanilla.literal("] <" + name + "> " + message));
            Vanilla.broadcast(server, text);
        });
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        // Votes are not tracked on Fabric.
    }

    private void onServerStarted(MinecraftServer server) {
        NBBPlugin.instance = this;
        Logger.init(this);

        scheduler.start(server);

        // Loads config and updates if necessary.
        new YamlPluginConfig(FabricLoader.getInstance().getConfigDir().resolve(NBBPlugin.ID).toFile());

        SocketIOClient.create(this);
        initTaskTick();
        minecraftServer.startLinkGuard();

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    private void onServerStopping(MinecraftServer server) {
        SocketIOClient.close();

        scheduler.stop();

        FabricServer.setServer(null);
    }

    void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nodebb")
            .requires(Vanilla.admin())
            .executes(context -> nodebb(context, ""))
            .then(Commands.argument("args", Vanilla.greedyString())
                .executes(context -> nodebb(context, Vanilla.getString(context, "args")))));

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
        minecraftServer.onLinkJoin(player);
    }

    private void onPlayerLeave(ServerPlayer player) {
        MinecraftServerEvents.onPlayerQuit(player, minecraftServer.getPlayerJSON(player));
        minecraftServer.onLinkQuit(player);
    }
}
