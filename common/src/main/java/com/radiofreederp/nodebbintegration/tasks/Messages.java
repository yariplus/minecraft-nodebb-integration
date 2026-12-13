package com.radiofreederp.nodebbintegration.tasks;

public final class Messages {
	private Messages () {}

	public static String SOCKETIO_DOMAIN_GET = "The websocket domain is set to %live%";
	public static String SOCKETIO_DOMAIN_SET = "Set the websocket domain to %live%";

	public static String SOCKETIO_TRANSPORTS_GET = "Websocket transports are %transports%";
	public static String SOCKETIO_TRANSPORTS_ADD = "Added websocket transport %transport%";
	public static String SOCKETIO_TRANSPORTS_REM = "Removed websocket transport %transport%";

	public static String SOCKETIO_NAMESPACE_GET = "Websocket namespace is %namespace%";
	public static String SOCKETIO_NAMESPACE_SET = "Websocket namespace is %namespace%";

	public static String[] HELP = {
	  "&f[&6NodeBB Integration&f]",
	  "&4=&c=&6=&e=&a=&3=&b=&9=&1=&d=&5=&4=&c=&6=&e=&a=&2=&3=&b=",
	  "&fCommands:",
	  "&e/nodebb reload &r- Reloads config from disk and reconnects to the forum.",
	  "&e/nodebb url [url] &r- Get or set the forum url.",
	  "&e/nodebb key [key] &r- Get or set the forum API key.",
	  "&e/nodebb name [name] &r- Get or set the forum name.",
	  "&e/nodebb socket [address] &r- Get or set the socket.io address.",
	  "&e/nodebb role [standalone|proxy|backend] &r- Get or set what this server reports.",
	  "&e/nodebb settings &r- View all settings values.",
	  "&e/nodebb reset &r- Return all settings values to defaults.",
	  "&e/nodebb syncgroups &r- Send permission groups and their members to the forum.",
	  "&e/nodebb debug &r- Toggle verbose logging."
	};

	public static String LINK = "Click the link below to link your player to the forum.";
	public static String REGISTER = "Registering your player on %forumname% (%forumurl%&r)";
	public static String DISCONNECTED = "Sorry! The server isn't currently connected to the forum.";

	public static String[] HELP_REGISTER = {
	  "To link your player using a player key from %forumname%,",
	  "use the command /register [key]",
	  "If you don't have a key, use /link instead."
	};

	public static String REGISTER_SUCCESS = "Success! Registered your player on %forumname%";

	public static String FAIL_KEY = "That player key is not valid.";
	public static String FAIL_DB = "Error on forum. Please inform an administrator.";
	public static String FAIL_RES = "Internal error. Please inform an administrator.";
	public static String FAIL_DATA = "Data error. Please inform an administrator.";
	public static String FAIL_PARSE = "Parsing error. Please inform an administrator.";
}
