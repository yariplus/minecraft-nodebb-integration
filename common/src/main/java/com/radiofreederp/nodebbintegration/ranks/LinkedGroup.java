package com.radiofreederp.nodebbintegration.ranks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One entry of "Linked Groups" in the settings: a permission group kept in
 * step with the forum group of the same name, and how.
 *
 * An entry is either a plain name, for a group that counts only when the
 * player is in it directly and goes from the server to the forum only:
 *
 * <pre>
 * Linked Groups:
 * - builder
 * </pre>
 *
 * or a map with options, in either of these forms:
 *
 * <pre>
 * Linked Groups:
 * - name: vip
 *   inherited: true
 *   direction: both
 * - staff: {direction: to-server}
 * </pre>
 */
public final class LinkedGroup {

    /**
     * Which way changes to a linked group go. Both {@link #BOTH} and
     * {@link #TO_SERVER} turn on back sync: players the forum has in the
     * group are put in it on the server, including those who were in the
     * forum group before they linked or before the group was linked.
     */
    public enum Direction {
        /** Server changes reach the forum, and forum changes are made on the server (back sync). */
        BOTH("both"),
        /** The default: only server changes reach the forum, which mirrors the server. Forum changes are refused. */
        TO_FORUM("to-forum"),
        /** Only forum changes are made on the server (back sync). The forum's group stays as the forum has it. */
        TO_SERVER("to-server");

        private final String key;

        Direction(String key) {
            this.key = key;
        }

        public String getKey() { return key; }

        /** {@code both}, {@code to-forum} or {@code to-server}, without regard to case, or null. */
        public static Direction fromKey(String key) {
            if (key == null) return null;
            String normal = key.trim().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
            for (Direction direction : values()) if (direction.key.equals(normal)) return direction;
            return null;
        }
    }

    public final String name;
    /** Whether the group counts when the player only inherits it. */
    public final boolean inherited;
    public final Direction direction;

    public LinkedGroup(String name, boolean inherited, Direction direction) {
        this.name = name;
        this.inherited = inherited;
        this.direction = direction;
    }

    /** As the server owner wrote it, but with another name: the permissions plugin's spelling. */
    public LinkedGroup named(String name) {
        return new LinkedGroup(name, inherited, direction);
    }

    /** Whether the server's changes reach the forum. */
    public boolean toForum() { return direction != Direction.TO_SERVER; }

    /** Whether the forum's changes are made on the server. */
    public boolean toServer() { return direction != Direction.TO_FORUM; }

    /** Whether this has any option set, so it can't be written as a plain name. */
    public boolean hasOptions() { return inherited || direction != Direction.TO_FORUM; }

    @Override
    public String toString() {
        return hasOptions() ? name + " {inherited: " + inherited + ", direction: " + direction.key + "}" : name;
    }

    /**
     * Reads the "Linked Groups" list. Entries that can't be read are left
     * out, or read with the options that could be, and each problem is added
     * to {@code problems}, for the console. A group listed twice counts once,
     * as first listed, without regard to case.
     */
    public static List<LinkedGroup> parse(Object value, List<String> problems) {
        List<LinkedGroup> groups = new ArrayList<>();
        if (value == null) return groups;
        if (!(value instanceof List)) {
            problems.add("Linked Groups should be a list. It was left out.");
            return groups;
        }

        for (Object entry : (List<?>) value) {
            LinkedGroup group = parseEntry(entry, problems);
            if (group == null) continue;

            boolean seen = false;
            for (LinkedGroup other : groups) seen |= other.name.equalsIgnoreCase(group.name);
            if (seen) {
                problems.add("Linked group \"" + group.name + "\" is listed more than once. Only the first counts.");
            } else {
                groups.add(group);
            }
        }

        return groups;
    }

    private static LinkedGroup parseEntry(Object entry, List<String> problems) {
        if (entry == null) return null;

        if (!(entry instanceof Map)) {
            if (entry instanceof List) {
                problems.add("A linked group can't be a list: " + entry + ". It was left out.");
                return null;
            }
            String name = String.valueOf(entry).trim();
            return name.isEmpty() ? null : new LinkedGroup(name, false, Direction.TO_FORUM);
        }

        Map<?, ?> map = (Map<?, ?>) entry;
        Object name = map.get("name");
        Map<?, ?> options = map;

        // "- vip: {inherited: true}", or "- vip:" with nothing after it.
        if (name == null && map.size() == 1) {
            Map.Entry<?, ?> only = map.entrySet().iterator().next();
            if (only.getValue() == null || only.getValue() instanceof Map) {
                name = only.getKey();
                options = only.getValue() == null ? java.util.Collections.emptyMap() : (Map<?, ?>) only.getValue();
            }
        }

        if (name == null || name instanceof Map || name instanceof List || String.valueOf(name).trim().isEmpty()) {
            problems.add("A linked group has no name: " + entry + ". It was left out.");
            return null;
        }
        String groupName = String.valueOf(name).trim();

        boolean inherited = false;
        Object inheritedValue = options.get("inherited");
        if (inheritedValue instanceof Boolean) {
            inherited = (Boolean) inheritedValue;
        } else if (inheritedValue != null) {
            String text = String.valueOf(inheritedValue).trim().toLowerCase(Locale.ROOT);
            if (text.equals("true") || text.equals("yes")) {
                inherited = true;
            } else if (!text.equals("false") && !text.equals("no")) {
                problems.add("Linked group \"" + groupName + "\": inherited should be true or false, not \"" + inheritedValue + "\". Using false.");
            }
        }

        Direction direction = Direction.TO_FORUM;
        Object directionValue = options.get("direction");
        if (directionValue != null) {
            Direction found = Direction.fromKey(String.valueOf(directionValue));
            if (found == null) {
                // Changes going nowhere, or the wrong way, would be worse than
                // leaving the group out until the setting is fixed.
                problems.add("Linked group \"" + groupName + "\": direction should be both, to-forum or to-server, not \"" + directionValue + "\". It was left out.");
                return null;
            }
            direction = found;
        }

        for (Object key : options.keySet()) {
            String option = String.valueOf(key);
            if (options == map && option.equals("name")) continue;
            if (!option.equals("inherited") && !option.equals("direction")) {
                problems.add("Linked group \"" + groupName + "\": unknown option \"" + option + "\" was ignored.");
            }
        }

        return new LinkedGroup(groupName, inherited, direction);
    }
}
