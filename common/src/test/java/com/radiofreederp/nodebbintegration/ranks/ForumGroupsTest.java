package com.radiofreederp.nodebbintegration.ranks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForumGroupsTest {

    private static final UUID NOTCH = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @TempDir
    Path dir;

    @Test
    void aServerThatNeverLinkedGroupsHasNoneToClear() {
        ForumGroups groups = new ForumGroups(dir.toFile());
        groups.retain(List.of());
        assertFalse(groups.isLinked());
        assertFalse(Files.exists(dir.resolve("linked-groups.json")));
    }

    @Test
    void remembersAcrossRestartsThatTheForumHasLinkedGroups() {
        new ForumGroups(dir.toFile()).setLinked(true);

        ForumGroups restarted = new ForumGroups(dir.toFile());
        assertTrue(restarted.isLinked());
        // Emptying the list forgets the players, not that the forum must be told.
        restarted.set(NOTCH, "Notch", "vip", true);
        restarted.retain(List.of());
        assertTrue(new ForumGroups(dir.toFile()).isLinked());

        restarted.setLinked(false);
        assertFalse(new ForumGroups(dir.toFile()).isLinked());
    }

    @Test
    void readsAFileFromBeforeLinkedWasKept() throws IOException {
        Files.writeString(dir.resolve("linked-groups.json"),
            "{\"players\": {\"" + NOTCH + "\": {\"name\": \"Notch\", \"groups\": {\"vip\": true}}}}");

        ForumGroups groups = new ForumGroups(dir.toFile());
        assertFalse(groups.isLinked());
        assertEquals(Boolean.TRUE, groups.get(NOTCH, "vip"));
    }
}
