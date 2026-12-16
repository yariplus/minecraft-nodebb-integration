package com.radiofreederp.nodebbintegration.configuration;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public abstract class PluginConfig implements IPluginConfig {
	public PluginConfig(Object... args) {
		instance = this;
		init(args);
	}

	public static PluginConfig instance;

	// Config variables and defaults.
	public static String defForumUrl = "https://forum.example.com/";
	public static String defForumName = "Example Forum";
	public static String defForumAPIKey = "SECRETPASSWORD";

	public static String defSocketAddress = "";
	public static List<String> defSocketTransports = Arrays.asList("polling", "websocket");
	public static String defSocketNamespace = "plugins.MinecraftIntegration";

	JSONObject players = new JSONObject();

	private static boolean debug = false;

	public static JSONObject getPlayer(JSONObject req) {
		JSONObject res = new JSONObject();

			//final String name = playerName;

			//res.put("key", getForumAPIKey());
			//res.put("name", name);

			//if (playerData.isConfigurationSection(name + ".voted"))
			//{
				//HashMap<String,Object> vm = (HashMap<String,Object>)playerData.getConfigurationSection(name + ".voted").getValues(false);
				//res.put("votes", vm);
			//}

		return res;
	}

	public static JSONObject getPlayerVotes(JSONObject req) {
		////if (playerData == null) reload();

		JSONObject res = new JSONObject();

		try {
			final String name = req.getString("name");

			//res.put("key", getForumAPIKey());
			res.put("name", name);

			//if (playerData.isConfigurationSection(name + ".voted"))
			//{
			//	HashMap<String,Object> vm = (HashMap<String,Object>)playerData.getConfigurationSection(name + ".voted").getValues(false);
			//	res.put("votes", vm);
			//}
		}
		catch (JSONException e)
		{
			e.printStackTrace();
		}

		return res;
	}

	public static boolean getDebug() { return debug; }

	// Platforms without a role setting report everything.
	public Role getRole() { return Role.STANDALONE; }
	public void setRole(Role role) {}

	// Tells this instance apart from others using the same API key. Without a
	// settings folder to make it from, it lasts until the next restart.
	private static final String RUN_ID = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
	public String getInstanceId() { return RUN_ID; }

	// A backend server's name on its proxy, such as lobby, for the forum to
	// show its details beside that server. Empty if not set.
	public String getProxyServerName() { return ""; }
	public void setProxyServerName(String name) {}

	// Names of placeholders to resolve and send in the status, without the percent signs.
	public List<String> getPlaceholders() { return new ArrayList<>(); }

	// Permission groups kept in step with the forum's groups of the same
	// names, each with how. None at first: a forum admin can give a player
	// any of these, so the server owner chooses them.
	public List<com.radiofreederp.nodebbintegration.ranks.LinkedGroup> getLinkedGroups() { return new ArrayList<>(); }

	// The plugin's own folder, for files it keeps besides the settings, or null.
	public java.io.File getDataFolder() { return null; }

	// Whether players must link their player to a forum account to play.
	// Off at first.
	public com.radiofreederp.nodebbintegration.LinkRequirement.Mode getRequireLinking() {
		return com.radiofreederp.nodebbintegration.LinkRequirement.Mode.OFF;
	}

	// In nice mode, how long an unlinked player may play from their first join.
	public static double defLinkingGraceDays = 7;
	public double getLinkingGraceDays() { return defLinkingGraceDays; }

	// The commands an unlinked player may still run once restricted.
	public static List<String> defUnlinkedCommands = Arrays.asList("link", "register");
	public List<String> getUnlinkedCommands() { return new ArrayList<>(defUnlinkedCommands); }

	public static JSONObject setPlayerVotes(JSONObject req) {
		return new JSONObject();
	}

	public static void setDebug(boolean _debug) { debug = _debug; }

	public void reset () {
		setForumURL(defForumUrl);
		setForumName(defForumName);
		setForumAPIKey(defForumAPIKey);
		setSocketAddress(defSocketAddress);
		setSocketNamespace(defSocketNamespace);
		setSocketTransports(defSocketTransports);
		save();
	}

	public enum ConfigKey {
		FORUMURL("Forum URL"),
		FORUMNAME("Forum Name"),
		FORUMAPIKEY("Forum API Key"),

		SOCKETADDRESS("SocketIO Address"),
		SOCKETTRANSPORTS("SocketIO Transports"),
		SOCKETNAMESPACE("SocketIO Namespace");

		private ConfigCategory category;
		private String key;
		private String comment;

		public String getCategory() {
			return category.getName();
		}
		public String getKey() {
			return key;
		}
		public String getComment() {
			return comment;
		}

		ConfigKey(String key) {
			this.category = ConfigCategory.GENERAL;
			this.key = key;
			this.comment = "";
		}

		ConfigKey(String key, String comment) {
			this.category = ConfigCategory.GENERAL;
			this.key = key;
			this.comment = comment;
		}

		ConfigKey(ConfigCategory category, String key) {
			this.category = category;
			this.key = key;
			this.comment = "";
		}

		ConfigKey(ConfigCategory category, String key, String comment) {
			this.category = category;
			this.key = key;
			this.comment = comment;
		}
	}

	private enum ConfigCategory {
		GENERAL("General");

		public String getName() {
			return name;
		}

		private String name;

		ConfigCategory(String name) {
			this.name = name;
		}
	}
}
