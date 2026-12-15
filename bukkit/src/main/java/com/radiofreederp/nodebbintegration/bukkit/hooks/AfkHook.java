package com.radiofreederp.nodebbintegration.bukkit.hooks;

import com.radiofreederp.nodebbintegration.utils.Afk;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Whether a player is away from the keyboard. A player is away when an AFK plugin says so
 * (Essentials' /afk or auto-afk, CMI, or Purpur's own AFK), or after 5 minutes without moving,
 * looking around, chatting or running a command. Paper keeps that idle time. On Spigot, which
 * does not, the listener here keeps it.
 *
 * The plugins are reached by reflection, so that none of them is needed to build or run.
 */
public final class AfkHook implements Listener {

    private static Method paperIdleDuration;
    private static Method purpurIsAfk;

    private static boolean pluginsLookedUp = false;
    private static Plugin essentials;
    private static Method essentialsGetUser;
    private static Method essentialsIsAfk;
    private static Plugin cmi;
    private static Object cmiPlayerManager;
    private static Method cmiGetUser;
    private static Method cmiIsAfk;

    /** Starts keeping each player's last action, when the server does not. */
    public static void register(Plugin plugin) {
        try {
            paperIdleDuration = Player.class.getMethod("getIdleDuration");
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        try {
            purpurIsAfk = Player.class.getMethod("isAfk");
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        if (paperIdleDuration == null) Bukkit.getPluginManager().registerEvents(new AfkHook(), plugin);
    }

    // Looked up once every plugin has loaded.
    private static void lookupPlugins() {
        pluginsLookedUp = true;

        try {
            Plugin plugin = Bukkit.getPluginManager().getPlugin("Essentials");
            if (plugin != null) {
                essentialsGetUser = plugin.getClass().getMethod("getUser", Player.class);
                essentialsIsAfk = essentialsGetUser.getReturnType().getMethod("isAfk");
                essentials = plugin;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}

        try {
            Plugin plugin = Bukkit.getPluginManager().getPlugin("CMI");
            if (plugin != null) {
                Class<?> cmiClass = Class.forName("com.Zrips.CMI.CMI", true, plugin.getClass().getClassLoader());
                Object instance = cmiClass.getMethod("getInstance").invoke(null);
                cmiPlayerManager = cmiClass.getMethod("getPlayerManager").invoke(instance);
                cmiGetUser = cmiPlayerManager.getClass().getMethod("getUser", Player.class);
                cmiIsAfk = cmiGetUser.getReturnType().getMethod("isAfk");
                cmi = plugin;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }

    public static boolean isAfk(Player player) {
        if (!pluginsLookedUp) lookupPlugins();

        if (essentials != null && essentials.isEnabled() && userIsAfk(essentials, essentialsGetUser, essentialsIsAfk, player)) return true;
        if (cmi != null && cmi.isEnabled() && userIsAfk(cmiPlayerManager, cmiGetUser, cmiIsAfk, player)) return true;
        if (purpurIsAfk != null && invokeBoolean(purpurIsAfk, player)) return true;

        if (paperIdleDuration == null) return Afk.isAfk(player.getUniqueId());

        try {
            return Afk.isIdleTooLong(((Duration) paperIdleDuration.invoke(player)).toMillis());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static boolean userIsAfk(Object manager, Method getUser, Method isAfk, Player player) {
        try {
            Object user = getUser.invoke(manager, player);
            return user != null && invokeBoolean(isAfk, user);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static boolean invokeBoolean(Method method, Object target) {
        try {
            return Boolean.TRUE.equals(method.invoke(target));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    // Spigot only, without Paper's idle time.

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Afk.active(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Afk.forget(event.getPlayer().getUniqueId());
    }

    // Fired when a player moves or looks around.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Afk.active(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Afk.active(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Afk.active(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        Afk.active(event.getPlayer().getUniqueId());
    }
}
