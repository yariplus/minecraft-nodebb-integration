package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.commands.CommandLink;
import com.radiofreederp.nodebbintegration.commands.CommandNodeBB;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.tasks.TaskPing;
import com.radiofreederp.nodebbintegration.tasks.TaskStatus;
import com.radiofreederp.nodebbintegration.utils.BuildInfo;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.json.JSONObject;

import java.io.File;
import java.util.logging.Level;

/**
 * NodeBB Integration as a MinecraftForge mod for Minecraft 1.12.2, for
 * dedicated servers. Players need nothing installed. Forge 1.12.2 has
 * neither Brigadier nor Mojang's names, so this mod is written for it
 * alone; the mod for 1.7.10 is the same in that version's names.
 */
@Mod(modid = NBBPlugin.ID, name = "NodeBB Integration", version = BuildInfo.VERSION, serverSideOnly = true, acceptableRemoteVersions = "*")
public class NodeBBIntegrationForge implements NodeBBIntegrationPlugin {

    private static final org.apache.logging.log4j.Logger LOGGER = LogManager.getLogger("NodeBB Integration");

    private final ForgeServer minecraftServer = new ForgeServer(this);

    private final TickScheduler scheduler = new TickScheduler(LOGGER::error);

    private File configDir;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDir = event.getModConfigurationDirectory();
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new NodeBBCommand());
        event.registerServerCommand(new LinkCommand());
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        NBBPlugin.instance = this;
        Logger.init(this);

        scheduler.start();

        // Loads config and updates if necessary.
        new YamlPluginConfig(new File(configDir, NBBPlugin.ID));

        SocketIOClient.create(this);
        initTaskTick();

        // Turn off debug messages after setup.
        PluginConfig.setDebug(false);
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        SocketIOClient.close();

        scheduler.stop();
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

    boolean onServerThread() {
        return scheduler.onServerThread();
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

            ITextComponent web = new TextComponentString("WEB");
            web.getStyle().setColor(TextFormatting.GOLD);
            ITextComponent text = new TextComponentString("[").appendSibling(web).appendText("] <" + name + "> " + message);
            server.getPlayerList().sendMessage(text);
        });
    }

    @Override
    public void eventGetPlayerVotes(Object... req) {
        // Votes are not tracked on Forge.
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) scheduler.tick();
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) MinecraftServerEvents.onPlayerJoin(event.player, minecraftServer.getPlayerJSON(event.player));
    }

    @SubscribeEvent
    public void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) MinecraftServerEvents.onPlayerQuit(event.player, minecraftServer.getPlayerJSON(event.player));
    }

    // Last, and not if cancelled, so that only chat that goes ahead is sent.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ServerChatEvent event) {
        EntityPlayerMP player = event.getPlayer();
        MinecraftServerEvents.onPlayerChat(player.getUniqueID().toString(), player.getName(), event.getMessage());
    }

    // /say is sent to the forum's chat. The event comes before the command
    // runs, once the game has found the command and checked that the sender may run it.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCommand(CommandEvent event) {
        if (!event.getCommand().getName().equals("say")) return;

        String text = String.join(" ", event.getParameters()).trim();
        if (text.isEmpty()) return;

        ICommandSender sender = event.getSender();
        String name = sender.getCommandSenderEntity() instanceof EntityPlayerMP ? sender.getName() : "Server";
        MinecraftServerEvents.onBroadcast(name, text);
    }

    // /nodebb, for operators and the console.
    private static class NodeBBCommand extends CommandBase {

        @Override
        public String getName() {
            return "nodebb";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/nodebb [option] [value]";
        }

        // Operator level 2, as for /say and other game master commands.
        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
            String joined = String.join(" ", args).trim();
            String[] words = joined.isEmpty() ? new String[0] : joined.split(" ", 2);

            // Everything after the option is the value, so names can have spaces.
            String action = words.length == 0 ? "help" : words.length == 1 ? "get" : "set";
            String option = words.length > 0 ? words[0] : null;
            String value = words.length > 1 ? words[1] : null;

            new CommandNodeBB().doCommand(sender, action, option, value);
        }
    }

    // /link, for every player.
    private static class LinkCommand extends CommandBase {

        @Override
        public String getName() {
            return "link";
        }

        @Override
        public String getUsage(ICommandSender sender) {
            return "/link";
        }

        @Override
        public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
            return true;
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            new CommandLink().doCommand(player, null, player.getUniqueID().toString(), player.getName());
        }
    }
}
