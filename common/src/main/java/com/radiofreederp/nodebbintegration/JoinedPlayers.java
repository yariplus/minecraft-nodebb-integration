package com.radiofreederp.nodebbintegration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The ids of the players the forum lists for this server: those reported as
 * joined, or named in the last status, and not yet reported as quit.
 */
final class JoinedPlayers {

    private final Set<String> joined = new HashSet<>();

    // Who joined or quit since the status being built began. Its player list
    // may be older than that, so it doesn't decide about them.
    private final Set<String> changed = new HashSet<>();

    synchronized void join(String id) {
        if (id.isEmpty()) return;
        joined.add(id);
        changed.add(id);
    }

    /** Returns whether the forum lists the player, so that it has to be told. */
    synchronized boolean quit(String id) {
        changed.add(id);
        return joined.remove(id);
    }

    /** Returns the players, forgotten as they are returned. */
    synchronized List<String> take() {
        List<String> players = new ArrayList<>(joined);
        joined.clear();
        return players;
    }

    /** Called before a status's player list is read. */
    synchronized void statusStarted() {
        changed.clear();
    }

    /** Called with the players of the status that was sent, which replace those the forum lists. */
    synchronized void statusSent(Collection<String> listed) {
        joined.removeIf(id -> !listed.contains(id) && !changed.contains(id));
        for (String id : listed) {
            if (!id.isEmpty() && !changed.contains(id)) joined.add(id);
        }
        changed.clear();
    }
}
