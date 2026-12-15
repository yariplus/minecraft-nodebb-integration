package com.radiofreederp.nodebbintegration;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.json.JSONObject;

import java.util.logging.Level;

/**
 * NodeBB Integration as a MinecraftForge mod, for dedicated servers. Players
 * need nothing installed: the mod adds no blocks, items or other synced
 * content. The same mod as the NeoForge one, written for Forge's events.
 * What differs between Forge versions is in ForgeLoader and ForgeCommands.
 */
@Mod(NBBPlugin.ID)
public class NodeBBIntegrationForge implements NodeBBIntegrationPlugin {

    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    private final ForgeServer minecraftServer = new ForgeServer(this);

    private final VanillaScheduler scheduler = new VanillaScheduler(LOGGER);

    public NodeBBIntegrationForge() {
        // Forge loads a mod on clients too, where there is no server of ours to connect.
        if (!FMLEnvironment.dist.isDedicatedServer()) return;

        ForgeLoader.listen(this);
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
            MinecraftServer server = ForgeServer.server();
            if (server == null) return;

            Component text = Component.literal("[")
                .append(Component.literal("WEB").withStyle(ChatFormatting.GOLD))
                .append(Component.literal("] <" + name + "> " + message));
            server.getPlayerList().broadcastSystemMessage(text, false);
        });
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        // Votes are not tracked on Forge.
    }

    void onServerStarted(ServerStartedEvent event) {
        NBBPlugin.instance = this;
        Logger.init(this);

        scheduler.start(event.getServer());

        // Loads config and updates if necessary.
        new YamlPluginConfig(FMLPaths.CONFIGDIR.get().resolve(NBBPlugin.ID).toFile());

        SocketIOClient.create(this);
        initTaskTick();

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    void onServerStopping(ServerStoppingEvent event) {
        SocketIOClient.close();

        scheduler.stop();
    }

    void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nodebb")
            .requires(Vanilla.admin())
            .executes(context -> nodebb(context, ""))
            .then(Commands.argument("args", Vanilla.greedyString())
                .executes(context -> nodebb(context, Vanilla.getString(context, "args")))));

        event.getDispatcher().register(Commands.literal("link")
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

    void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServerEvents.onPlayerJoin(player, minecraftServer.getPlayerJSON(player));
        }
    }

    void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MinecraftServerEvents.onPlayerQuit(player, minecraftServer.getPlayerJSON(player));
        }
    }

    void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        MinecraftServerEvents.onPlayerChat(player.getUUID().toString(), player.getName().getString(), event.getRawText());
    }
}
