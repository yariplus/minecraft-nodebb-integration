package com.radiofreederp.nodebbintegration.utils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Whether a player is away from the keyboard, sent to the forum as the "afk" field of each player.
 * A player who has not moved, chatted or run a command for AFK_MILLIS is away, unless an AFK
 * plugin such as Essentials says otherwise.
 */
public final class Afk {
    private Afk() {}

    public static final long AFK_MILLIS = 5 * 60 * 1000L;

    public static boolean isIdleTooLong(long idleMillis) {
        return idleMillis >= AFK_MILLIS;
    }

    // Platforms that do not keep each player's last action keep it here.
    private static final Map<UUID, Long> lastActive = new ConcurrentHashMap<>();

    public static void active(UUID id) {
        lastActive.put(id, System.currentTimeMillis());
    }

    public static void forget(UUID id) {
        lastActive.remove(id);
    }

    public static boolean isAfk(UUID id) {
        Long last = lastActive.get(id);
        return last != null && isIdleTooLong(System.currentTimeMillis() - last);
    }
}
