package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.configuration.Role;
import com.radiofreederp.nodebbintegration.ranks.GroupSync;
import com.radiofreederp.nodebbintegration.socketio.ESocketEvent;
import com.radiofreederp.nodebbintegration.socketio.SocketIOClient;
import com.radiofreederp.nodebbintegration.utils.ApiKey;
import com.radiofreederp.nodebbintegration.utils.ForumURL;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CommandNodeBB extends MinecraftCommand {

    private static final String[] HELP = {
        "&f[&6NodeBB Integration&f]",
        "&4=&c=&6=&e=&a=&3=&b=&9=&1=&d=&5=&4=&c=&6=&e=&a=&2=&3=&b=",
        "&fCommands:",
        "&e/nodebb reload &r- Reloads settings and messages from disk and reconnects to the forum.",
        "&e/nodebb url [url] &r- Get or set the forum url.",
        "&e/nodebb key [key] &r- Get or set the forum API key.",
        "&e/nodebb name [name] &r- Get or set the forum name.",
        "&e/nodebb socket [address] &r- Get or set the socket.io address.",
        "&e/nodebb role [standalone|proxy|backend] &r- Get or set what this server reports.",
        "&e/nodebb servername [name|none] &r- Get or set a backend server's name on its proxy.",
        "&e/nodebb settings &r- View all settings values.",
        "&e/nodebb reset &r- Return all settings values to defaults.",
        "&e/nodebb messages &r- List, view and edit the messages players see.",
        "&e/nodebb syncgroups &r- Send permission groups and their members to the forum.",
        "&e/nodebb debug &r- Toggle verbose logging."
    };

    // Options that only show or do something, so a value after them is a mistake.
    private static final String[] GET_ONLY = {"reload", "syncgroups", "debug", "settings", "transports", "reset"};

    private static final String[] MESSAGES_HELP = {
        "&e/nodebb messages [name] &r- View a message.",
        "&e/nodebb messages [name] [text] &r- Change it. Use \\n between lines.",
        "&e/nodebb messages [name] none &r- Send nothing in its place.",
        "&e/nodebb messages [name] reset &r- Return it to its default.",
        "&e/nodebb messages reset &r- Return every message to its default."
    };

    public CommandNodeBB() {
        super();
    }

    @Override
    public boolean doCommand(Object sender, String action, String option, String value) {
        // The messages editor takes everything after its name.
        if ("messages".equalsIgnoreCase(option)) {
            messages(sender, value);
            return true;
        }

        switch (action) {
            default:
            case "help":
                help(sender);
                break;
            case "get":
                switch (option) {
                    case "reload":
                        config.reload();
                        server.sendMessage(sender, "Reloaded settings and messages.");
                        server.sendConsoleMessage("Reloaded settings and messages.");

                        // Reconnect socket client with new settings.
                        SocketIOClient.connect();
                        break;
                    case "syncgroups":
                        // Sync Players
                        if (SocketIOClient.disconnected()) {
                            server.sendMessage(sender, Message.DISCONNECTED);
                            break;
                        }
                        if (GroupSync.getProvider() == null) {
                            server.sendMessage(sender, "There is no permissions plugin to get groups from.");
                            break;
                        }
                        GroupSync.withGroupsWithMembers(groups -> SocketIOClient.emit(ESocketEvent.RANKS_WITH_MEMBERS, groups, args -> {
                            String error = SocketIOClient.getError(args);
                            if (error == null) {
                                server.sendMessage(sender, "Sent groups to the forum.");
                            } else if (error.contains("invalid-event")) {
                                server.sendMessage(sender, "This forum's Minecraft Integration version does not accept group syncing.");
                            } else {
                                server.sendMessage(sender, "The forum could not sync groups: " + PluginMessages.literal(error));
                            }
                        }));
                        break;
                    case "debug":
                        PluginConfig.setDebug(!PluginConfig.getDebug());
                        if (PluginConfig.getDebug()) {
                            server.sendMessage(sender, "Turned on verbose logging.");
                            server.sendMessage(sender, "Post bugs to https://github.com/yariplus/minecraft-nodebb-integration/issues");
                        } else {
                            server.sendMessage(sender, "Turned off verbose logging.");
                        }
                        break;
                    case "settings":
                        if (SocketIOClient.connected()) {
                            server.sendMessage(sender, "The server is currently &aCONNECTED to the forum.");
                        } else {
                            server.sendMessage(sender, "The server is currently &4DISCONNECTED from the forum.");
                        }
                        server.sendMessage(sender, "Plugin version is " + NBBPlugin.VERSION);
                        server.sendMessage(sender, "Forum Name is " + config.getForumName());
                        server.sendMessage(sender, "Forum URL is " + config.getForumURL());
                        server.sendMessage(sender, "Forum API Key is " + apiKey(config.getForumAPIKey()));
                        server.sendMessage(sender, "socket.io address is " + config.getSocketAddress());
                        warnIfInsecure(sender);
                        server.sendMessage(sender, "socket.io namespace is " + config.getSocketNamespace());
                        server.sendMessage(sender, "socket.io transports is " + config.getSocketTransportsAsString());
                        server.sendMessage(sender, "Role is " + config.getRole().getName());
                        server.sendMessage(sender, "Server Name is " + serverName(config.getProxyServerName()));
                        break;
                    case "role":
                        server.sendMessage(sender, "Role is " + config.getRole().getName());
                        break;
                    case "servername":
                        server.sendMessage(sender, "Server Name is " + serverName(config.getProxyServerName()));
                        break;
                    case "name":
                        server.sendMessage(sender, "Forum Name is " + config.getForumName());
                        break;
                    case "url":
                        server.sendMessage(sender, "Forum URL is " + config.getForumURL());
                        warnIfInsecure(sender);
                        break;
                    case "key":
                        server.sendMessage(sender, "Forum API Key is " + apiKey(config.getForumAPIKey()));
                        break;
                    case "live":
					case "siourl":
					case "socketurl":
					case "socket":
						server.sendMessage(sender, "socket.io address is " + config.getSocketAddress());
                        warnIfInsecure(sender);
                        break;
					case "namespace":
						server.sendMessage(sender, "socket.io namespace is " + config.getSocketNamespace());
						break;
					case "transports":
						server.sendMessage(sender, "socket.io transports is " + config.getSocketTransportsAsString());
						break;
                    case "reset":
                        config.reset();
                        server.sendMessage(sender, "Set settings to defaults.");
                        server.sendConsoleMessage("Set settings to defaults.");
                        break;
                    case "help":
                        help(sender);
                        break;
                    default:
                        unknown(sender, option, false);
                        break;
                }
                break;
            case "set":
                switch (option) {
                    case "name":
                        config.setForumName(value);
                        server.sendMessage(sender, "Set forum name to " + value);
                        Logger.log("Set forum name to " + value);
                        config.save();
                        break;
                    case "url":
                        value = ForumURL.format(value);
                        config.setForumURL(value);
                        config.setSocketAddress(value);
                        server.sendMessage(sender, "Set forum url to " + value);
                        warnIfInsecure(sender);
                        Logger.log("Set forum url to " + value);
                        config.save();
                        SocketIOClient.connect();
                        break;
                    case "key":
                        config.setForumAPIKey(value);
                        server.sendMessage(sender, "Set new API key: " + apiKey(value));
                        Logger.log("Set a new API key.");
                        config.save();
                        SocketIOClient.connect();
                        break;
                    case "live":
                    case "siourl":
                    case "socketurl":
                    case "socket":
                        value = ForumURL.format(value);
                        config.setSocketAddress(value);
                        server.sendMessage(sender, "Set socket.io address to " + value);
                        warnIfInsecure(sender);
                        Logger.log("Set socket.io address to " + value);
                        config.save();
                        SocketIOClient.connect();
                        break;
                    case "role":
                        Role role = Role.fromName(value);
                        if (role == null) {
                            server.sendMessage(sender, "Role must be standalone, proxy or backend.");
                            break;
                        }
                        config.setRole(role);
                        server.sendMessage(sender, "Set role to " + role.getName());
                        Logger.log("Set role to " + role.getName());
                        config.save();
                        break;
                    case "servername":
                        String name = "none".equalsIgnoreCase(value.trim()) ? "" : value.trim();
                        if (name.length() > 64) {
                            server.sendMessage(sender, "Server Name may be up to 64 characters.");
                            break;
                        }
                        config.setProxyServerName(name);
                        server.sendMessage(sender, "Set Server Name to " + serverName(name));
                        Logger.log("Set Server Name to " + serverName(name));
                        config.save();
                        break;
                    case "namespace":
                        config.setSocketNamespace(value);
                        server.sendMessage(sender, "Set new Socket Namespace: " + value);
                        Logger.log("Set new Socket Namespace: " + value);
                        config.save();
                        break;
                    case "help":
                        help(sender);
                        break;
                    default:
                        unknown(sender, option, true);
                        break;
                }
                break;
        }

        return true;
    }

    private static String apiKey(String key) {
        return key == null || key.isEmpty() || key.equals(PluginConfig.defForumAPIKey) ? "not set" : ApiKey.mask(key);
    }

    private void warnIfInsecure(Object sender) {
        String address = SocketIOClient.getAddress();
        if (ForumURL.isInsecure(address)) server.sendMessage(sender, "&e" + ForumURL.insecureWarning(address));
    }

    private static String serverName(String name) {
        return name.isEmpty() ? "not set" : name;
    }

    private void help(Object sender) {
        server.sendMessage(sender, Arrays.asList(HELP));
    }

    // Says what was wrong before listing the commands.
    private void unknown(Object sender, String option, boolean withValue) {
        boolean readOnly = Arrays.asList(GET_ONLY).contains(option.toLowerCase(java.util.Locale.ROOT));
        if (withValue && readOnly) {
            server.sendMessage(sender, "&c/nodebb " + option + " doesn't take a value.");
        } else {
            server.sendMessage(sender, "&cThere is no /nodebb " + option + ".");
        }
        help(sender);
    }

    /** The in-game editor for messages.yml. */
    private void messages(Object sender, String value) {
        String[] words = value == null || value.trim().isEmpty() ? new String[0] : value.trim().split(" ", 2);

        if (words.length == 0) {
            server.sendMessage(sender, "&fMessages, &echanged&f ones in yellow:");
            List<String> names = new ArrayList<>();
            for (Message message : Message.values()) {
                names.add((PluginMessages.isChanged(message) ? "&e" : "&7") + message.getKey());
            }
            server.sendMessage(sender, String.join("&f, ", names));
            server.sendMessage(sender, Arrays.asList(MESSAGES_HELP));
            return;
        }

        if (words.length == 1 && words[0].equalsIgnoreCase("reset")) {
            PluginMessages.resetAll();
            server.sendMessage(sender, "Set every message to its default.");
            Logger.log("Set every message to its default.");
            return;
        }

        Message message = Message.fromKey(words[0]);
        if (message == null) {
            server.sendMessage(sender, "There is no message named " + words[0] + ". Use /nodebb messages to list them.");
            return;
        }

        if (words.length == 1) {
            showMessage(sender, message);
            return;
        }

        String text = words[1];
        if (text.equalsIgnoreCase("reset")) {
            PluginMessages.reset(message);
            server.sendMessage(sender, "Set " + message.getKey() + " to its default.");
        } else if (text.equalsIgnoreCase("none")) {
            PluginMessages.set(message, new ArrayList<>());
            server.sendMessage(sender, "Set " + message.getKey() + " to send nothing.");
        } else {
            PluginMessages.set(message, Arrays.asList(text.split("\\\\n", -1)));
            server.sendMessage(sender, "Changed " + message.getKey() + ".");
        }
        Logger.log("Changed the message " + message.getKey() + ".");
        showMessage(sender, message);
    }

    private void showMessage(Object sender, Message message) {
        List<String> lines = PluginMessages.getRaw(message);

        server.sendMessage(sender, "&f" + message.getKey() + (PluginMessages.isChanged(message) ? " &e(changed)" : " &7(default)") + "&f, as written:");
        if (lines.isEmpty()) server.sendMessage(sender, "&7(sends nothing)");
        for (String line : lines) server.sendMessage(sender, "&r" + showCodes(line));

        server.sendMessage(sender, "&fAs sent:");
        server.sendMessage(sender, PluginMessages.get(message));

        server.sendMessage(sender, "&fPlaceholders: &7" + String.join(" ", message.getPlaceholders()));
    }

    // Shows & codes as written instead of as colors: "&r&&r" is sent as a plain "&".
    private static String showCodes(String line) {
        return line.replace("&", "&r&&r");
    }
}
