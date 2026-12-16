package com.radiofreederp.nodebbintegration.ranks;

import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkedGroupTest {

    private final List<String> problems = new ArrayList<>();

    private List<LinkedGroup> parse(String yaml) {
        return LinkedGroup.parse(new Yaml().load(yaml), problems);
    }

    private static void assertGroup(LinkedGroup group, String name, boolean inherited, LinkedGroup.Direction direction) {
        assertEquals(name, group.name);
        assertEquals(inherited, group.inherited, name + " inherited");
        assertEquals(direction, group.direction, name + " direction");
    }

    @Test
    void plainNamesOnlyGoToTheForum() {
        List<LinkedGroup> groups = parse("- vip\n- builder\n");

        assertEquals(2, groups.size());
        assertGroup(groups.get(0), "vip", false, LinkedGroup.Direction.TO_FORUM);
        assertGroup(groups.get(1), "builder", false, LinkedGroup.Direction.TO_FORUM);
        assertTrue(groups.get(0).toForum());
        // No back sync unless asked for.
        assertFalse(groups.get(0).toServer());
        assertFalse(groups.get(0).hasOptions());
        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void mapsWithANameAndOptions() {
        List<LinkedGroup> groups = parse(
                "- name: vip\n  inherited: true\n  direction: to-forum\n" +
                "- {name: staff, direction: to-server}\n" +
                "- name: builder\n");

        assertGroup(groups.get(0), "vip", true, LinkedGroup.Direction.TO_FORUM);
        assertTrue(groups.get(0).toForum());
        assertFalse(groups.get(0).toServer());
        assertGroup(groups.get(1), "staff", false, LinkedGroup.Direction.TO_SERVER);
        assertFalse(groups.get(1).toForum());
        assertTrue(groups.get(1).toServer());
        assertGroup(groups.get(2), "builder", false, LinkedGroup.Direction.TO_FORUM);
        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void bothTurnsOnBackSync() {
        LinkedGroup group = parse("- {name: vip, direction: both}\n").get(0);

        assertTrue(group.toForum());
        assertTrue(group.toServer());
        assertTrue(group.hasOptions());
    }

    @Test
    void theNameAsTheKey() {
        List<LinkedGroup> groups = parse("- vip: {inherited: true}\n- builder:\n- admin:\n    direction: both\n");

        assertGroup(groups.get(0), "vip", true, LinkedGroup.Direction.TO_FORUM);
        assertGroup(groups.get(1), "builder", false, LinkedGroup.Direction.TO_FORUM);
        assertGroup(groups.get(2), "admin", false, LinkedGroup.Direction.BOTH);
        assertTrue(problems.isEmpty(), problems.toString());
    }

    @Test
    void directionsAreReadLoosely() {
        assertEquals(LinkedGroup.Direction.TO_FORUM, LinkedGroup.Direction.fromKey("TO_FORUM"));
        assertEquals(LinkedGroup.Direction.TO_SERVER, LinkedGroup.Direction.fromKey(" To-Server "));
        assertEquals(LinkedGroup.Direction.BOTH, LinkedGroup.Direction.fromKey("both"));
        assertNull(LinkedGroup.Direction.fromKey("sideways"));
        assertNull(LinkedGroup.Direction.fromKey(null));
    }

    @Test
    void inheritedAsText() {
        List<LinkedGroup> groups = parse("- {name: a, inherited: 'yes'}\n- {name: b, inherited: 'false'}\n- {name: c, inherited: maybe}\n");

        assertTrue(groups.get(0).inherited);
        assertFalse(groups.get(1).inherited);
        assertFalse(groups.get(2).inherited);
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("maybe"));
    }

    @Test
    void anUnknownDirectionLeavesTheGroupOut() {
        List<LinkedGroup> groups = parse("- {name: vip, direction: sideways}\n- builder\n");

        assertEquals(1, groups.size());
        assertEquals("builder", groups.get(0).name);
        assertEquals(1, problems.size());
        assertTrue(problems.get(0).contains("sideways"));
    }

    @Test
    void entriesWithoutANameAreLeftOut() {
        List<LinkedGroup> groups = parse("- {inherited: true}\n- ''\n- null\n- [a, b]\n- {name: ''}\n- ok\n");

        assertEquals(1, groups.size());
        assertEquals("ok", groups.get(0).name);
        // The empty and null entries are skipped silently, as before.
        assertEquals(3, problems.size(), problems.toString());
    }

    @Test
    void unknownOptionsAreReported() {
        List<LinkedGroup> groups = parse("- {name: vip, inherit: true}\n");

        assertGroup(groups.get(0), "vip", false, LinkedGroup.Direction.TO_FORUM);
        assertEquals(1, problems.size());
        assertTrue(problems.get(0).contains("inherit"));
    }

    @Test
    void aGroupListedTwiceCountsOnceAsFirstListed() {
        List<LinkedGroup> groups = parse("- {name: vip, direction: to-forum}\n- VIP\n");

        assertEquals(1, groups.size());
        assertGroup(groups.get(0), "vip", false, LinkedGroup.Direction.TO_FORUM);
        assertEquals(1, problems.size());
    }

    @Test
    void notAList() {
        assertTrue(LinkedGroup.parse(null, problems).isEmpty());
        assertTrue(problems.isEmpty());
        assertTrue(LinkedGroup.parse("vip", problems).isEmpty());
        assertEquals(1, problems.size());
    }

    @Test
    void namesAndNumbersAsText() {
        List<LinkedGroup> groups = parse("- 42\n- ' padded '\n");

        assertEquals("42", groups.get(0).name);
        assertEquals("padded", groups.get(1).name);
    }

    @Test
    void readFromSettingsAndKeptAsWritten(@TempDir Path dir) throws IOException {
        String linked = "  Linked Groups:\n  - builder\n  - name: vip\n    inherited: true\n    direction: to-forum\n";
        Files.write(dir.resolve("settings.yml"), ("General:\n" + linked).getBytes(StandardCharsets.UTF_8));

        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());
        List<LinkedGroup> groups = config.getLinkedGroups();

        assertEquals(2, groups.size());
        assertGroup(groups.get(0), "builder", false, LinkedGroup.Direction.TO_FORUM);
        assertGroup(groups.get(1), "vip", true, LinkedGroup.Direction.TO_FORUM);
        assertEquals(dir.toFile().getAbsoluteFile(), config.getDataFolder());

        // Saving the settings keeps the options.
        String saved = new String(Files.readAllBytes(dir.resolve("settings.yml")), StandardCharsets.UTF_8);
        assertTrue(saved.contains(linked), saved);
    }

    @Test
    void noneAtFirst(@TempDir Path dir) throws IOException {
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());

        assertTrue(config.getLinkedGroups().isEmpty());
        String saved = new String(Files.readAllBytes(dir.resolve("settings.yml")), StandardCharsets.UTF_8);
        assertTrue(saved.contains("Linked Groups: []"), saved);
    }

    @Test
    void forumGroupsAreKeptAcrossRestarts(@TempDir Path dir) {
        UUID id = UUID.randomUUID();

        ForumGroups kept = new ForumGroups(dir.toFile());
        assertNull(kept.get(id, "staff"));
        kept.set(id, "Notch", "Staff", true);
        kept.set(id, "Notch", "other", false);

        ForumGroups again = new ForumGroups(dir.toFile());
        assertEquals(Boolean.TRUE, again.get(id, "STAFF"));
        assertEquals(Boolean.FALSE, again.get(id, "other"));
        assertEquals("Notch", again.all("staff").get(id).getKey());

        // Groups no longer to-server are forgotten.
        again.retain(java.util.Collections.singletonList("staff"));
        assertNull(new ForumGroups(dir.toFile()).get(id, "other"));
        assertEquals(Boolean.TRUE, new ForumGroups(dir.toFile()).get(id, "staff"));

        again.retain(new ArrayList<>());
        assertNull(new ForumGroups(dir.toFile()).get(id, "staff"));
    }
}
