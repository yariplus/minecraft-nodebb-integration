package com.radiofreederp.nodebbintegration;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.plugin.PluginManager;
import net.md_5.bungee.chat.ComponentSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sends BungeeCord's /alert and /alertraw to the forum's chat as broadcasts.
 *
 * BungeeCord has no event for commands from its console, so the commands of
 * its cmd_alert module are wrapped: the wrapper runs the original, then sends
 * the message. They are put back when the plugin is disabled.
 */
final class AlertForwarding {

    private static final String MODULE = "cmd_alert";

    private final List<Command> originals = new ArrayList<>();
    private final List<Command> wrappers = new ArrayList<>();

    void enable(Plugin plugin) {
        PluginManager manager = ProxyServer.getInstance().getPluginManager();

        for (Map.Entry<String, Command> entry : new ArrayList<>(manager.getCommands())) {
            Command command = entry.getValue();
            if (!entry.getKey().equals(command.getName())) continue; // An alias of a command seen once.

            String name = command.getName().toLowerCase(Locale.ROOT);
            if (!name.equals("alert") && !name.equals("alertraw")) continue;
            if (command instanceof Forwarding) continue;

            Command wrapper = new Forwarding(command, name.equals("alertraw"));
            manager.unregisterCommand(command);
            manager.registerCommand(plugin, wrapper);

            originals.add(command);
            wrappers.add(wrapper);
        }
    }

    void disable() {
        PluginManager manager = ProxyServer.getInstance().getPluginManager();
        Plugin module = manager.getPlugin(MODULE);

        for (Command wrapper : wrappers) manager.unregisterCommand(wrapper);
        if (module != null) for (Command original : originals) manager.registerCommand(module, original);

        wrappers.clear();
        originals.clear();
    }

    private static final class Forwarding extends Command {
        private final Command original;
        private final boolean raw;

        Forwarding(Command original, boolean raw) {
            super(original.getName(), original.getPermission(), original.getAliases());
            setPermissionMessage(original.getPermissionMessage());
            this.original = original;
            this.raw = raw;
        }

        @Override
        public boolean hasPermission(CommandSender sender) {
            return original.hasPermission(sender);
        }

        @Override
        public void execute(CommandSender sender, String[] args) {
            original.execute(sender, args);
            if (args.length == 0) return;

            String message = raw ? rawMessage(String.join(" ", args)) : alertMessage(String.join(" ", args));
            if (message != null) MinecraftServerEvents.onBroadcast("Server", message);
        }

        // As /alert shows it: "&h" first hides its prefix, & starts a colour code.
        private static String alertMessage(String text) {
            if (text.toLowerCase(Locale.ROOT).startsWith("&h")) text = text.substring(2);
            return ChatColor.translateAlternateColorCodes('&', text);
        }

        // /alertraw takes chat JSON. Text /alertraw could not read was not shown either.
        private static String rawMessage(String json) {
            try {
                BaseComponent[] components = ComponentSerializer.parse(json);
                return components == null ? null : BaseComponent.toLegacyText(components);
            } catch (RuntimeException e) {
                return null;
            }
        }
    }
}
