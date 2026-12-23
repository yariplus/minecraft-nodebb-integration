package com.radiofreederp.nodebbintegration.configuration;

import com.radiofreederp.nodebbintegration.LinkRequirement;
import com.radiofreederp.nodebbintegration.ranks.LinkedGroup;
import com.radiofreederp.nodebbintegration.utils.ForumURL;
import com.radiofreederp.nodebbintegration.utils.InstanceId;
import com.radiofreederp.nodebbintegration.utils.Logger;
import com.radiofreederp.nodebbintegration.utils.PrivateFile;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.MarkedYAMLException;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the settings in settings.yml inside the plugin's data folder.
 * Used by every platform, so the file looks the same everywhere.
 */
public class YamlPluginConfig extends PluginConfig {

	private static final String SECTION = "General";

	private static final String KEY_FORUM_URL = ConfigKey.FORUMURL.getKey();
	private static final String KEY_FORUM_NAME = ConfigKey.FORUMNAME.getKey();
	private static final String KEY_FORUM_API_KEY = ConfigKey.FORUMAPIKEY.getKey();
	private static final String KEY_SOCKET_ADDRESS = ConfigKey.SOCKETADDRESS.getKey();
	private static final String KEY_SOCKET_TRANSPORTS = ConfigKey.SOCKETTRANSPORTS.getKey();
	private static final String KEY_SOCKET_NAMESPACE = ConfigKey.SOCKETNAMESPACE.getKey();
	private static final String KEY_ROLE = "Role";
	private static final String KEY_INSTANCE_ID = "Instance ID";
	private static final String KEY_SERVER_NAME = "Server Name";
	private static final String KEY_FORWARD_LIMITED_CHAT = "Forward Limited Chat";
	private static final String KEY_PROXY_CHAT = "Proxy Chat";
	private static final String KEY_BROADCASTS = "Broadcasts";
	private static final String KEY_PLACEHOLDERS = "Placeholders";
	private static final String KEY_LINKED_GROUPS = "Linked Groups";
	private static final String KEY_REQUIRE_LINKING = "Require Linking";
	private static final String KEY_LINKING_GRACE_DAYS = "Linking Grace Days";
	private static final String KEY_UNLINKED_COMMANDS = "Commands While Unlinked";

	// Set by init(), which the parent constructor calls. Don't give these initial values here.
	private File settingsFile;
	private String instanceId;
	private Map<String, Object> settings;
	private List<LinkedGroup> linkedGroups;

	/**
	 * @param dataFolder The plugin's own folder, created if needed.
	 */
	public YamlPluginConfig(File dataFolder) {
		super(dataFolder);
	}

	@Override
	public void init(Object... args) {
		instanceId = null;
		if (args.length > 0 && args[0] instanceof File) settingsFile = new File((File) args[0], "settings.yml");

		settings = new LinkedHashMap<>();

		// Read what is on disk.
		if (settingsFile.isFile()) {
			try (Reader reader = Files.newBufferedReader(settingsFile.toPath(), StandardCharsets.UTF_8)) {
				Object root = new Yaml().load(reader);
				if (root instanceof Map) {
					Object section = ((Map<?, ?>) root).get(SECTION);
					if (section instanceof Map) {
						for (Map.Entry<?, ?> entry : ((Map<?, ?>) section).entrySet()) {
							settings.put(String.valueOf(entry.getKey()), entry.getValue());
						}
					}
				}
			} catch (IOException e) {
				Logger.error("Could not read " + settingsFile + ": " + e.getMessage());
			} catch (RuntimeException e) {
				Logger.error("Could not read " + settingsFile + ": " + describe(e));
			}
		}

		// Fill in anything missing, in a fixed order.
		Map<String, Object> complete = new LinkedHashMap<>();
		complete.put(KEY_FORUM_URL, getString(KEY_FORUM_URL, defForumUrl));
		complete.put(KEY_FORUM_NAME, getString(KEY_FORUM_NAME, defForumName));
		complete.put(KEY_FORUM_API_KEY, getString(KEY_FORUM_API_KEY, defForumAPIKey));
		complete.put(KEY_SOCKET_ADDRESS, getString(KEY_SOCKET_ADDRESS, defSocketAddress));
		complete.put(KEY_SOCKET_TRANSPORTS, getSocketTransports());
		complete.put(KEY_SOCKET_NAMESPACE, getString(KEY_SOCKET_NAMESPACE, defSocketNamespace));
		complete.put(KEY_ROLE, getRole().getName());
		complete.put(KEY_INSTANCE_ID, getString(KEY_INSTANCE_ID, ""));
		complete.put(KEY_SERVER_NAME, getString(KEY_SERVER_NAME, ""));
		complete.put(KEY_FORWARD_LIMITED_CHAT, getForwardLimitedChat());
		complete.put(KEY_PROXY_CHAT, getProxyChat());
		complete.put(KEY_BROADCASTS, getBroadcasts());
		complete.put(KEY_PLACEHOLDERS, getPlaceholders());
		// Kept as written, options and all.
		Object linked = settings.get(KEY_LINKED_GROUPS);
		complete.put(KEY_LINKED_GROUPS, linked instanceof List ? linked : new ArrayList<>());
		complete.put(KEY_REQUIRE_LINKING, getRequireLinking().getName());
		double graceDays = getLinkingGraceDays();
		complete.put(KEY_LINKING_GRACE_DAYS, graceDays == Math.rint(graceDays) ? (Object) (long) graceDays : (Object) graceDays);
		complete.put(KEY_UNLINKED_COMMANDS, getUnlinkedCommands());
		settings = complete;

		List<String> problems = new ArrayList<>();
		linkedGroups = LinkedGroup.parse(linked, problems);
		for (String problem : problems) Logger.notice(problem);

		save();

		File folder = settingsFile.getAbsoluteFile().getParentFile();
		PluginMessages.load(folder);
		LinkRequirement.load(folder);
	}

	// Where the YAML is wrong. The parser's own message quotes the file, which may show the API key.
	private static String describe(RuntimeException e) {
		if (e instanceof MarkedYAMLException && ((MarkedYAMLException) e).getProblemMark() != null) {
			return "it is not valid YAML at line " + (((MarkedYAMLException) e).getProblemMark().getLine() + 1) + ".";
		}
		return "it is not valid YAML (" + e.getClass().getSimpleName() + ").";
	}

	// Save configuration to disk.
	@Override
	public void save() {
		DumperOptions options = new DumperOptions();
		options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
		options.setIndent(2);

		Map<String, Object> root = new LinkedHashMap<>();
		root.put(SECTION, settings);

		try {
			Files.createDirectories(settingsFile.getParentFile().toPath());
			PrivateFile.prepare(settingsFile.toPath());
			try (Writer writer = Files.newBufferedWriter(settingsFile.toPath(), StandardCharsets.UTF_8)) {
				new Yaml(options).dump(root, writer);
			}
		} catch (IOException e) {
			Logger.error("Could not save settings to " + settingsFile + ": " + e.getMessage());
		}
	}

	// Reload configuration from disk.
	@Override
	public void reload() {
		init();
	}

	private String getString(String key, String def) {
		Object value = settings.get(key);
		return value == null ? def : String.valueOf(value);
	}

	// Anything but true reads as false, so that a typo sends less, not more.
	private boolean getBoolean(String key, boolean def) {
		return Boolean.parseBoolean(getString(key, String.valueOf(def)).trim());
	}

	// The file keeps the address as it was typed.
	@Override public String getForumURL() { return ForumURL.format(getString(KEY_FORUM_URL, defForumUrl)); }
	@Override public String getForumName() { return getString(KEY_FORUM_NAME, defForumName); }
	@Override public String getForumAPIKey() { return getString(KEY_FORUM_API_KEY, defForumAPIKey); }

	@Override public String getSocketAddress() { return getString(KEY_SOCKET_ADDRESS, defSocketAddress); }
	@Override public String getSocketNamespace() { return getString(KEY_SOCKET_NAMESPACE, defSocketNamespace); }
	@Override public List<String> getSocketTransports() {
		List<String> transports = new ArrayList<>();
		Object value = settings.get(KEY_SOCKET_TRANSPORTS);
		if (value instanceof List) {
			for (Object transport : (List<?>) value) transports.add(String.valueOf(transport));
		}
		return transports.isEmpty() ? new ArrayList<>(defSocketTransports) : transports;
	}

	// Made from the machine and folder, unless set: a container that is
	// recreated gets a new machine name, so give it one that stays.
	@Override public String getInstanceId() {
		if (instanceId != null) return instanceId;

		String configured = getString(KEY_INSTANCE_ID, "").trim();
		if (configured.matches("[A-Za-z0-9_.:-]{1,64}")) {
			instanceId = configured;
		} else {
			if (!configured.isEmpty()) Logger.notice("Instance ID may only use letters, digits and _ . : -, up to 64 of them. Using one made from this machine instead.");
			instanceId = InstanceId.of(settingsFile.getAbsoluteFile().getParent());
		}

		return instanceId;
	}

	@Override public Role getRole() {
		Role role = Role.fromName(getString(KEY_ROLE, null));
		return role == null ? Role.STANDALONE : role;
	}

	// The socket address follows the forum address unless it was set apart from it.
	@Override public void setForumURL(String url) { settings.put(KEY_FORUM_URL, url); settings.put(KEY_SOCKET_ADDRESS, url); }
	@Override public void setForumName(String name) { settings.put(KEY_FORUM_NAME, name); }
	@Override public void setForumAPIKey(String key) { settings.put(KEY_FORUM_API_KEY, key); }

	@Override public void setSocketAddress(String url) { settings.put(KEY_SOCKET_ADDRESS, url); }
	@Override public void setSocketTransports(List<String> transports) { settings.put(KEY_SOCKET_TRANSPORTS, new ArrayList<>(transports)); }
	@Override public void setSocketNamespace(String name) { settings.put(KEY_SOCKET_NAMESPACE, name); }

	@Override public void setRole(Role role) { settings.put(KEY_ROLE, role.getName()); }

	// The forum takes up to 64 characters, as with the servers a proxy lists.
	@Override public String getProxyServerName() {
		String name = getString(KEY_SERVER_NAME, "").trim();
		return name.length() > 64 ? name.substring(0, 64) : name;
	}
	@Override public void setProxyServerName(String name) { settings.put(KEY_SERVER_NAME, name == null ? "" : name.trim()); }

	@Override public boolean getForwardLimitedChat() { return getBoolean(KEY_FORWARD_LIMITED_CHAT, false); }
	@Override public boolean getProxyChat() { return getBoolean(KEY_PROXY_CHAT, false); }
	@Override public boolean getBroadcasts() { return getBoolean(KEY_BROADCASTS, true); }

	@Override public List<String> getPlaceholders() {
		List<String> names = new ArrayList<>();
		Object value = settings.get(KEY_PLACEHOLDERS);
		if (value instanceof List) {
			for (Object name : (List<?>) value) if (name != null) names.add(String.valueOf(name));
		}
		return names;
	}

	@Override public List<LinkedGroup> getLinkedGroups() {
		return linkedGroups == null ? new ArrayList<>() : new ArrayList<>(linkedGroups);
	}

	@Override public File getDataFolder() {
		return settingsFile == null ? null : settingsFile.getAbsoluteFile().getParentFile();
	}

	// Off unless set to nice or strict. Anything else is reported and read as off.
	@Override public LinkRequirement.Mode getRequireLinking() {
		String value = getString(KEY_REQUIRE_LINKING, "off");
		LinkRequirement.Mode mode = LinkRequirement.Mode.fromName(value);
		if (mode == null) {
			if (!value.equals(warnedRequireLinking)) Logger.notice("Require Linking should be off, nice or strict, not \"" + value + "\". It is off.");
			warnedRequireLinking = value;
			return LinkRequirement.Mode.OFF;
		}
		return mode;
	}
	private String warnedRequireLinking;

	@Override public double getLinkingGraceDays() {
		Object value = settings.get(KEY_LINKING_GRACE_DAYS);
		if (value instanceof Number && ((Number) value).doubleValue() >= 0) return ((Number) value).doubleValue();
		if (value != null) {
			try {
				double days = Double.parseDouble(String.valueOf(value).trim());
				if (days >= 0) return days;
			} catch (NumberFormatException ignored) {}
		}
		return defLinkingGraceDays;
	}

	@Override public List<String> getUnlinkedCommands() {
		Object value = settings.get(KEY_UNLINKED_COMMANDS);
		if (!(value instanceof List)) return super.getUnlinkedCommands();
		List<String> names = new ArrayList<>();
		for (Object name : (List<?>) value) if (name != null && !String.valueOf(name).trim().isEmpty()) names.add(String.valueOf(name).trim());
		return names;
	}

	@Override
	public String getSocketTransportsAsString() {
		return "[" + String.join(",", getSocketTransports()) + "]";
	}
}
