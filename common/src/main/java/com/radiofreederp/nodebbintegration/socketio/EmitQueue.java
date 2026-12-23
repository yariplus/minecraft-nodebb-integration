package com.radiofreederp.nodebbintegration.socketio;

import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * Keeps the events sent to the forum under NodeBB's flood limit: it cuts a
 * connection that sends more than 100 events within ten seconds. Events over
 * the limit wait here, and are sent as {@link #flush} finds room for them.
 */
final class EmitQueue {

    static final long WINDOW = 10000;
    // Together well under NodeBB's 100, for events that arrive closer together
    // than they were sent, and for the stop, which is sent without waiting.
    static final int MAX_EVENTS = 75;
    static final int MAX_PINGS = 12;
    // Of each kind. More only wait when the server keeps sending over the limit.
    static final int MAX_WAITING = 1000;

    static final class Entry {
        final String event;
        final JSONObject data;
        private final Runnable send;

        private Entry(String event, JSONObject data, Runnable send) {
            this.event = event;
            this.data = data;
            this.send = send;
        }
    }

    private final LongSupplier clock;

    // When the events of the last ten seconds were sent. Pings have their own
    // share, so that a burst doesn't make the server look offline.
    private final Deque<Long> sentEvents = new ArrayDeque<>();
    private final Deque<Long> sentPings = new ArrayDeque<>();

    // Sent in order, those that can wait after all the others.
    private final Deque<Entry> waiting = new ArrayDeque<>();
    private final Deque<Entry> canWait = new ArrayDeque<>();

    private boolean dropped = false;

    /** @param clock The time in milliseconds, which never goes back. */
    EmitQueue(LongSupplier clock) {
        this.clock = clock;
    }

    // Chat, and the groups of players who joined: a player who joins in a
    // burst learns whether they are linked before everyone's groups are sent.
    private static boolean canWait(String event) {
        return ESocketEvent.PLAYER_CHAT_EVENT.equals(event)
            || ESocketEvent.FORUM_RANK_MEMBERS.equals(event)
            || ESocketEvent.PLAYER_RANKS.equals(event);
    }

    /**
     * Sends the event now if there is room, or else keeps it for later.
     * Returns false if it was dropped: a ping, which is worth nothing late,
     * or any event when too many wait already.
     */
    synchronized boolean add(String event, JSONObject data, Runnable send) {
        if (ESocketEvent.SERVER_PING.equals(event)) {
            if (!hasRoom(sentPings, MAX_PINGS)) return false;
            sentPings.add(clock.getAsLong());
            send.run();
            return true;
        }

        Deque<Entry> queue = canWait(event) ? canWait : waiting;
        if (queue.size() >= MAX_WAITING) return false;

        queue.add(new Entry(event, data, send));
        flush();
        return true;
    }

    /** True once per connection, for telling the server's owner that events are dropped. */
    synchronized boolean isFirstDrop() {
        boolean first = !dropped;
        dropped = true;
        return first;
    }

    /** Sends the waiting events there is room for. */
    synchronized void flush() {
        while (hasRoom(sentEvents, MAX_EVENTS)) {
            Entry next = waiting.isEmpty() ? canWait.poll() : waiting.poll();
            if (next == null) return;

            sentEvents.add(clock.getAsLong());
            next.send.run();
        }
    }

    /** For a new connection, which NodeBB counts from zero. Forgets what waited for the last one. */
    synchronized void reset() {
        sentEvents.clear();
        sentPings.clear();
        dropped = false;
        waiting.clear();
        canWait.clear();
    }

    /** The events still waiting, which are no longer sent from here. */
    synchronized List<Entry> takeWaiting() {
        List<Entry> taken = new ArrayList<>(waiting);
        taken.addAll(canWait);
        waiting.clear();
        canWait.clear();
        return taken;
    }

    private boolean hasRoom(Deque<Long> sent, int max) {
        long now = clock.getAsLong();
        while (!sent.isEmpty() && now - sent.peek() > WINDOW) sent.poll();
        return sent.size() < max;
    }
}
