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

    // Online players who are vanished, so that their return is noticed.
    private final Set<String> hidden = new HashSet<>();

    // Who quit while a status that names them was being built: it was sent
    // after the quit and listed them again.
    private final Set<String> listedAgain = new HashSet<>();

    synchronized void join(String id) {
        if (id.isEmpty()) return;
        listedAgain.remove(id);
        joined.add(id);
        changed.add(id);
    }

    /** Returns whether the forum lists the player, so that it has to be told. */
    synchronized boolean quit(String id) {
        changed.add(id);
        hidden.remove(id);
        return joined.remove(id);
    }

    /** Called for an online player who is vanished. Returns whether the forum lists them, so that it has to be told. */
    synchronized boolean hide(String id) {
        boolean listed = joined.contains(id) && quit(id);
        hidden.add(id);
        return listedAgain.remove(id) || listed;
    }

    /** Called for an online player who isn't vanished. Returns whether they were, and the forum has to be told. */
    synchronized boolean show(String id) {
        if (!hidden.remove(id) || joined.contains(id)) return false;
        join(id);
        return true;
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
        listedAgain.clear();
        joined.removeIf(id -> !listed.contains(id) && !changed.contains(id));
        for (String id : listed) {
            if (id.isEmpty() || joined.contains(id)) continue;
            if (changed.contains(id)) listedAgain.add(id);
            else joined.add(id);
        }
        changed.clear();
    }
}
