package com.radiofreederp.nodebbintegration.utils;

import org.json.JSONObject;

import java.util.regex.Pattern;

/**
 * A chat message from the forum's website, as plain text. Anyone on the forum
 * may write it, so it can't color itself or start a line of its own.
 */
public final class WebChat {

    // The game reads § codes even in plain text. A § without a code goes too:
    // it could form one with what follows it once another code is removed.
    private static final Pattern FORMAT_CODES = Pattern.compile("\u00A7[0-9A-FK-ORXa-fk-orx]?");
    // Also Unicode's own line and paragraph separators.
    private static final Pattern CONTROLS = Pattern.compile("[\\x00-\\x1F\\x7F-\\x9F\\u2028\\u2029]");

    public final String name;
    public final String message;

    private WebChat(String name, String message) {
        this.name = name;
        this.message = message;
    }

    /** Reads an eventWebChat's {name, message}, or returns null if it has nothing to show. */
    public static WebChat parse(Object... args) {
        if (args == null || args.length == 0 || !(args[0] instanceof JSONObject)) return null;

        JSONObject data = (JSONObject) args[0];
        String name = clean(data.optString("name", ""));
        String message = clean(data.optString("message", ""));
        if (name.trim().isEmpty() || message.trim().isEmpty()) return null;

        return new WebChat(name, message);
    }

    private static String clean(String text) {
        return CONTROLS.matcher(FORMAT_CODES.matcher(text).replaceAll("")).replaceAll(" ");
    }
}
