package com.radiofreederp.nodebbintegration.configuration;

import java.util.Locale;

/**
 * What this instance reports to the forum. Only matters when a proxy and the
 * servers behind it use the same forum API key, where each event would
 * otherwise arrive twice and their status reports would replace each other.
 */
public enum Role {
    /** The only instance using its API key. Reports everything. */
    STANDALONE(true, true, true),

    /** A proxy whose servers share its API key. Reports who is online, leaves chat to the servers. */
    PROXY(true, false, true),

    /**
     * A server behind a proxy that shares its API key. Reports chat, and what
     * the proxy can't know (TPS, world, scoreboards, placeholders, plugins)
     * in a partial status. Leaves the rest to the proxy.
     */
    BACKEND(false, true, false);

    private final boolean sendsJoinQuit;
    private final boolean sendsChat;
    private final boolean sendsStatus;

    Role(boolean sendsJoinQuit, boolean sendsChat, boolean sendsStatus) {
        this.sendsJoinQuit = sendsJoinQuit;
        this.sendsChat = sendsChat;
        this.sendsStatus = sendsStatus;
    }

    public boolean sendsJoinQuit() { return sendsJoinQuit; }
    public boolean sendsChat() { return sendsChat; }
    /** The status report and the ping that keeps the server shown as online. */
    public boolean sendsStatus() { return sendsStatus; }
    /** The partial status that leaves the players, limit, MOTD and the like to the proxy. */
    public boolean sendsBackendStatus() { return this == BACKEND; }
    /**
     * Web chat and forum notifications. The forum sends them to every instance
     * using the API key, so behind a proxy that shares it, only the proxy shows them.
     */
    public boolean showsForumMessages() { return this != BACKEND; }

    public String getName() { return name().toLowerCase(Locale.ROOT); }

    /** Returns null if the name is not a role. */
    public static Role fromName(String name) {
        if (name == null) return null;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
