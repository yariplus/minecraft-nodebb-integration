package com.radiofreederp.nodebbintegration.configuration;

import com.radiofreederp.nodebbintegration.utils.Logger;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The messages players see, kept in messages.yml beside settings.yml.
 *
 * The defaults each message was last written from are kept in
 * messages-defaults.yml. A message still the same as its old default was never
 * changed, so it takes the new default when an update changes it. A message
 * that was changed is kept.
 */
public final class PluginMessages {
	private PluginMessages() {}

	public static final String FILE = "messages.yml";
	public static final String DEFAULTS_FILE = "messages-defaults.yml";

	private static final String SECTION = "Messages";

	private static final String HEADER =
		"# The messages players see. Use & for colors, such as &b for aqua.\n" +
		"# A list is sent one line at a time. An empty list ([]) sends nothing.\n" +
		"# Edit them here and use /nodebb reload, or in game with /nodebb messages.\n" +
		"# A message you leave as it is takes the new default when an update changes it.\n";

	private static final String DEFAULTS_HEADER =
		"# The defaults messages.yml was written from, to tell your changes apart\n" +
		"# from messages an update may change. Don't edit this file.\n";

	public enum Message {
		DISCONNECTED("disconnected", "Sorry! The server isn't currently connected to the forum."),
		LINKING("linking", "Linking..."),
		LINK_WAIT("link-wait", "Please wait a few seconds before using /link again."),
		LINK("link", "Click the link below to link your player to the forum."),
		ALREADY_LINKED("already-linked", new String[] {"%users%"}, "Your player is already linked to %users% on %forumname%."),
		LINK_ANOTHER("link-another", "To link it to another forum account as well, click the link below."),
		UNLINK_FIRST("unlink-first", "To link it to another forum account, unlink it on the forum first: %forumurl%"),
		FAIL_RESPONSE("fail-response", "Internal error. Please inform an administrator."),
		JOIN_LINKED("join-linked", "Thanks for linking your player to %forumname%"),
		JOIN_UNLINKED("join-unlinked", "Use /link to connect your player to your account at %forumurl%"),
		NOTIFICATION("notification", new String[] {"%message%"}, "&b%message%"),
		LINK_REQUIRED_SOON("link-required-soon", new String[] {"%time%"},
			"&eLink your player to %forumname% within %time% to keep playing here.",
			"&eUse /link to link it."),
		LINK_REQUIRED("link-required",
			"&cLink your player to %forumname% to play here. You can still chat.",
			"&cUse /link to link it."),
		LINK_REQUIRED_DONE("link-required-done", "&aThanks for linking your player! You're free to play.");

		private final String key;
		private final List<String> placeholders;
		private final List<String> defaults;

		Message(String key, String... defaults) {
			this(key, new String[0], defaults);
		}

		Message(String key, String[] placeholders, String... defaults) {
			this.key = key;
			List<String> all = new ArrayList<>(Arrays.asList("%forumname%", "%forumurl%"));
			all.addAll(Arrays.asList(placeholders));
			this.placeholders = Collections.unmodifiableList(all);
			this.defaults = Collections.unmodifiableList(Arrays.asList(defaults));
		}

		public String getKey() { return key; }
		public List<String> getPlaceholders() { return placeholders; }
		public List<String> getDefaults() { return defaults; }

		/** Returns null if no message has this name. */
		public static Message fromKey(String key) {
			if (key == null) return null;
			String wanted = key.trim().toLowerCase(Locale.ROOT);
			for (Message message : values()) {
				if (message.key.equals(wanted)) return message;
			}
			return null;
		}
	}

	// Replaced whole, as socket callbacks read it from their own thread.
	private static volatile Map<Message, List<String>> messages = defaults();
	private static File folder;

	private static Map<Message, List<String>> defaults() {
		Map<Message, List<String>> map = new EnumMap<>(Message.class);
		for (Message message : Message.values()) map.put(message, message.getDefaults());
		return map;
	}

	/**
	 * Reads the messages from the folder, fills in and updates defaults, and
	 * writes them back.
	 */
	public static synchronized void load(File dataFolder) {
		folder = dataFolder;

		Map<String, List<String>> saved = read(new File(folder, FILE));
		Map<String, List<String>> oldDefaults = read(new File(folder, DEFAULTS_FILE));

		// Don't write over a file that could not be read: use the defaults until it is fixed.
		boolean unreadable = saved == null;
		if (unreadable) saved = new LinkedHashMap<>();
		if (oldDefaults == null) oldDefaults = new LinkedHashMap<>();

		Map<Message, List<String>> loaded = new EnumMap<>(Message.class);
		for (Message message : Message.values()) {
			List<String> text = saved.get(message.getKey());
			List<String> oldDefault = oldDefaults.get(message.getKey());

			if (text == null || text.equals(oldDefault)) {
				// Missing, or never changed: use the current default.
				text = message.getDefaults();
			} else if (oldDefault != null && !oldDefault.equals(message.getDefaults())) {
				Logger.notice("The default for the message " + message.getKey() + " has changed, and yours was kept. Use /nodebb messages " + message.getKey() + " reset to use the new one.");
			}

			loaded.put(message, text);
		}

		for (String key : saved.keySet()) {
			if (Message.fromKey(key) == null) Logger.notice("There is no message named " + key + " in " + FILE + ". It was left out.");
		}

		messages = loaded;
		if (unreadable) {
			Logger.notice("Using the default messages until " + FILE + " is fixed. Use /nodebb reload after fixing it.");
			folder = null;
		} else {
			save();
		}
	}

	/**
	 * The message's lines, with its placeholders filled in. The values are shown
	 * as they are: only the message itself, and the forum's name and address
	 * from the settings, may use & color codes.
	 */
	public static List<String> get(Message message, Map<String, String> vars) {
		PluginConfig config = PluginConfig.instance;
		List<String> lines = new ArrayList<>();
		for (String line : messages.get(message)) {
			if (config != null) {
				line = line.replace("%forumname%", config.getForumName()).replace("%forumurl%", config.getForumURL());
			}
			if (vars != null) {
				for (Map.Entry<String, String> entry : vars.entrySet()) line = insert(line, entry.getKey(), entry.getValue());
			}
			lines.add(line);
		}
		return lines;
	}

	public static List<String> get(Message message) {
		return get(message, null);
	}

	/**
	 * Text from the forum, such as an error, to send in a message without its
	 * & characters starting color codes.
	 */
	public static String literal(String text) {
		return literal(text, "&r");
	}

	// Servers have no way to escape a &, but one followed by another code is shown.
	// Following it with the codes already in effect leaves the text's look as it was.
	// The game itself reads § codes, which can't be shown, so the sign is left out.
	private static String literal(String text, String format) {
		return text.replace("§", "").replace("&", "&" + format);
	}

	private static String insert(String line, String placeholder, String value) {
		StringBuilder result = new StringBuilder();
		int from = 0;
		for (int at; (at = line.indexOf(placeholder, from)) >= 0; from = at + placeholder.length()) {
			result.append(line, from, at).append(literal(value, formatAt(line, at)));
		}
		return result.append(line.substring(from)).toString();
	}

	// The & codes in effect at this place in the line. Every message starts from a reset.
	private static String formatAt(String line, int end) {
		String format = "&r";
		for (int i = 0; i + 1 < end; i++) {
			if (line.charAt(i) != '&') continue;
			char code = Character.toLowerCase(line.charAt(i + 1));
			if ("0123456789abcdefr".indexOf(code) >= 0) {
				format = "&" + code; // A color also ends bold and the like.
			} else if ("klmno".indexOf(code) >= 0) {
				format += "&" + code;
			}
		}
		return format;
	}

	/** The message's lines as written, without placeholders filled in. */
	public static List<String> getRaw(Message message) {
		return messages.get(message);
	}

	public static boolean isChanged(Message message) {
		return !messages.get(message).equals(message.getDefaults());
	}

	/** Sets the message's lines and saves them. An empty list sends nothing. */
	public static synchronized void set(Message message, List<String> lines) {
		Map<Message, List<String>> changed = new EnumMap<>(messages);
		changed.put(message, Collections.unmodifiableList(new ArrayList<>(lines)));
		messages = changed;
		save();
	}

	public static synchronized void reset(Message message) {
		set(message, message.getDefaults());
	}

	public static synchronized void resetAll() {
		messages = defaults();
		save();
	}

	private static void save() {
		if (folder == null) return;

		Map<String, Object> current = new LinkedHashMap<>();
		Map<String, Object> defaults = new LinkedHashMap<>();
		for (Message message : Message.values()) {
			current.put(message.getKey(), toYaml(messages.get(message)));
			defaults.put(message.getKey(), toYaml(message.getDefaults()));
		}

		write(new File(folder, FILE), HEADER, current);
		write(new File(folder, DEFAULTS_FILE), DEFAULTS_HEADER, defaults);
	}

	// A single line is written as text, anything else as a list.
	private static Object toYaml(List<String> lines) {
		return lines.size() == 1 ? lines.get(0) : new ArrayList<>(lines);
	}

	private static void write(File file, String header, Map<String, Object> section) {
		DumperOptions options = new DumperOptions();
		options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
		options.setIndent(2);
		options.setWidth(Integer.MAX_VALUE);

		Map<String, Object> root = new LinkedHashMap<>();
		root.put(SECTION, section);

		try {
			Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
			try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
				writer.write(header);
				new Yaml(options).dump(root, writer);
			}
		} catch (IOException e) {
			Logger.error("Could not save messages to " + file + ": " + e.getMessage());
		}
	}

	// Returns null if the file could not be read.
	private static Map<String, List<String>> read(File file) {
		Map<String, List<String>> result = new LinkedHashMap<>();
		if (!file.isFile()) return result;

		try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
			Object root = new Yaml().load(reader);
			if (!(root instanceof Map)) return result;

			Object section = ((Map<?, ?>) root).get(SECTION);
			if (!(section instanceof Map)) return result;

			for (Map.Entry<?, ?> entry : ((Map<?, ?>) section).entrySet()) {
				String key = String.valueOf(entry.getKey()).trim().toLowerCase(Locale.ROOT);
				Object value = entry.getValue();
				List<String> lines = new ArrayList<>();
				if (value instanceof List) {
					for (Object line : (List<?>) value) lines.add(line == null ? "" : String.valueOf(line));
				} else if (value != null) {
					lines.add(String.valueOf(value));
				}
				result.put(key, Collections.unmodifiableList(lines));
			}
		} catch (IOException | RuntimeException e) {
			Logger.error("Could not read " + file + ": " + e.getMessage());
			return null;
		}

		return result;
	}
}
