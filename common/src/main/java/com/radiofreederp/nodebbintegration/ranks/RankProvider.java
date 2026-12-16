package com.radiofreederp.nodebbintegration.ranks;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * The permission groups (ranks) of a server, from whichever permissions
 * plugin it has: LuckPerms on any platform, or Vault or Sponge's permission
 * service when LuckPerms is not installed.
 *
 * Calls may block, on a database for example, so {@link GroupSync} makes them
 * off the server's main thread unless {@link #needsMainThread()} says not to.
 */
public interface RankProvider {

    /** A player in a group. */
    final class Member {
        public final UUID id;
        public final String name;

        public Member(UUID id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    /** What the server owner would call it, for messages: "LuckPerms", "Vault". */
    String getName();

    /** Whether calls must be made on the server's main thread. */
    default boolean needsMainThread() { return false; }

    /** Every group's name. */
    List<String> getGroups();

    /** The group's prefix, with its color codes, or null if it has none. */
    String getGroupPrefix(String group);

    /** The group's weight, higher ranking higher, or 0. */
    default int getGroupWeight(String group) { return 0; }

    /** The groups the player is in directly, not those they inherit. Empty if unknown. */
    List<String> getPlayerGroups(UUID id, String name);

    /**
     * Every group the player is in, directly or through another group, or
     * null if the permissions plugin can't tell. For linked groups with
     * {@code inherited: true}.
     */
    default List<String> getInheritedPlayerGroups(UUID id, String name) { return null; }

    /**
     * Puts the player in the group, or takes them out of it, for every world
     * and server. Returns false if the permissions plugin refused.
     */
    boolean setPlayerGroup(UUID id, String name, String group, boolean member);

    /** The players in each of these groups, whether or not they are online. */
    Map<String, List<Member>> getMembers(Collection<String> groups);

    /**
     * Calls {@code onChange} with a player's id and name whenever the groups
     * they are in directly change, if the permissions plugin can tell. Where
     * it can also tell when a group's own parents change, it calls it for
     * each player in that group or in a group that inherits it.
     *
     * @return whether it will
     */
    default boolean listen(BiConsumer<UUID, String> onChange) {
        return false;
    }

    /** Stops listening for changes. */
    default void close() {}
}
