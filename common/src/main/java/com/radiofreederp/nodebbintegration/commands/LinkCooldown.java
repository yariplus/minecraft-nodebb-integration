package com.radiofreederp.nodebbintegration.commands;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Limits how often each player may ask the forum for a link. Everyone can use
 * /link, and its requests share the forum connection with joins and chat, so
 * a player repeating it would hold those up.
 */
final class LinkCooldown {

    // At most one request per player in this time.
    static final long INTERVAL = 5000;
    // How long an unanswered request keeps the player from asking again.
    static final long PENDING = 30000;
    // Old entries are removed once there are more than this.
    static final int MAX_ENTRIES = 1000;

    private static final class Entry {
        final long asked;
        boolean pending = true;

        Entry(long asked) { this.asked = asked; }

        boolean blocks(long now) { return now - asked < (pending ? PENDING : INTERVAL); }
    }

    private final LongSupplier clock;
    private final Map<String, Entry> entries = new HashMap<>();

    /** @param clock The time in milliseconds, which never goes back. */
    LinkCooldown(LongSupplier clock) {
        this.clock = clock;
    }

    /** True if the player may ask now, which counts as asking. */
    synchronized boolean start(String id) {
        long now = clock.getAsLong();

        Entry last = entries.get(id);
        if (last != null && last.blocks(now)) return false;

        if (entries.size() >= MAX_ENTRIES) entries.values().removeIf(entry -> !entry.blocks(now));
        entries.put(id, new Entry(now));
        return true;
    }

    /** The player's request was answered, or never sent. */
    synchronized void done(String id) {
        Entry last = entries.get(id);
        if (last != null) last.pending = false;
    }

    /** No request will be answered any more, as their connection is gone. */
    synchronized void allDone() {
        for (Entry entry : entries.values()) entry.pending = false;
    }

    synchronized int size() { return entries.size(); }
}
