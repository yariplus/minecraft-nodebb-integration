package com.radiofreederp.nodebbintegration.socketio;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The errors the forum answered each event with since that event last succeeded.
 * Kept for each event: the forum may refuse some players' joins while it answers every ping.
 */
final class RepeatedErrors {

    private final Map<String, Set<String>> reported = new ConcurrentHashMap<>();

    /** True the first time the event fails with this error since it last succeeded. */
    boolean isNew(String event, String error) {
        return reported.computeIfAbsent(event, e -> ConcurrentHashMap.newKeySet()).add(error);
    }

    void succeeded(String event) {
        reported.remove(event);
    }
}
