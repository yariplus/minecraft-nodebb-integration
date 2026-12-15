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
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.json.JSONObject;

import java.io.File;
import java.util.logging.Level;

/**
 * NodeBB Integration as a MinecraftForge mod for Minecraft 1.7.10, for
 * dedicated servers. Players need nothing installed. The same mod as the one
 * for 1.12.2, in the names Forge 1.7.10 has.
 */
@Mod(modid = NBBPlugin.ID, name = "NodeBB Integration", version = BuildInfo.VERSION, acceptableRemoteVersions = "*")
public class NodeBBIntegrationForge implements NodeBBIntegrationPlugin {

    private static final org.apache.logging.log4j.Logger LOGGER = LogManager.getLogger("NodeBB Integration");

    private final ForgeServer minecraftServer = new ForgeServer(this);

    private final TickScheduler scheduler = new TickScheduler(LOGGER::error);

    private File configDir;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configDir = event.getModConfigurationDirectory();
        // Forge's events and FML's are on separate buses.
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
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

            IChatComponent web = new ChatComponentText("WEB");
            web.getChatStyle().setColor(EnumChatFormatting.GOLD);
            IChatComponent text = new ChatComponentText("[").appendSibling(web).appendText("] <" + name + "> " + message);
            server.getConfigurationManager().sendChatMsg(text);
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
        EntityPlayerMP player = event.player;
        MinecraftServerEvents.onPlayerChat(player.getUniqueID().toString(), player.getCommandSenderName(), event.message);
    }

    // /say is sent to the forum's chat. The event comes before the command
    // runs, once the game has found the command and checked that the sender may run it.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCommand(CommandEvent event) {
        if (!event.command.getCommandName().equals("say")) return;

        String text = String.join(" ", event.parameters).trim();
        if (text.isEmpty()) return;

        ICommandSender sender = event.sender;
        String name = sender instanceof EntityPlayerMP ? sender.getCommandSenderName() : "Server";
        MinecraftServerEvents.onBroadcast(name, text);
    }

    // /nodebb, for operators and the console.
    private static class NodeBBCommand extends CommandBase {

        // Forge 1.7.10's CommandBase leaves this to each command.
        public int compareTo(Object other) {
            return getCommandName().compareTo(((ICommand) other).getCommandName());
        }

        @Override
        public String getCommandName() {
            return "nodebb";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/nodebb [option] [value]";
        }

        // Operator level 2, as for /say and other game master commands.
        @Override
        public int getRequiredPermissionLevel() {
            return 2;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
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

        // Forge 1.7.10's CommandBase leaves this to each command.
        public int compareTo(Object other) {
            return getCommandName().compareTo(((ICommand) other).getCommandName());
        }

        @Override
        public String getCommandName() {
            return "link";
        }

        @Override
        public String getCommandUsage(ICommandSender sender) {
            return "/link";
        }

        @Override
        public boolean canCommandSenderUseCommand(ICommandSender sender) {
            return true;
        }

        @Override
        public void processCommand(ICommandSender sender, String[] args) {
            EntityPlayerMP player = getCommandSenderAsPlayer(sender);
            new CommandLink().doCommand(player, null, player.getUniqueID().toString(), player.getCommandSenderName());
        }
    }
}
