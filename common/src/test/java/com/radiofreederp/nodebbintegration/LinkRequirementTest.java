package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkRequirementTest {

    @Test
    void isOffUnlessSet(@TempDir Path dir) throws IOException {
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());

        assertEquals(LinkRequirement.Mode.OFF, config.getRequireLinking());
        assertEquals(7, config.getLinkingGraceDays());
        assertEquals(List.of("link", "register"), config.getUnlinkedCommands());

        String settings = Files.readString(dir.resolve("settings.yml"));
        assertTrue(settings.contains("Require Linking: 'off'") || settings.contains("Require Linking: off"), settings);
        assertTrue(settings.contains("Linking Grace Days: 7\n"), settings);
    }

    @Test
    void readsTheSettings(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("settings.yml"),
            "General:\n  Require Linking: Nice\n  Linking Grace Days: 0.5\n  Commands While Unlinked:\n  - /link\n  - spawn\n",
            StandardCharsets.UTF_8);
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());

        assertEquals(LinkRequirement.Mode.NICE, config.getRequireLinking());
        assertEquals(0.5, config.getLinkingGraceDays());

        assertTrue(LinkRequirement.isAllowedCommand("/link"));
        assertTrue(LinkRequirement.isAllowedCommand("LINK"));
        assertTrue(LinkRequirement.isAllowedCommand("nodebbintegration:link"));
        assertTrue(LinkRequirement.isAllowedCommand("spawn now"));
        assertFalse(LinkRequirement.isAllowedCommand("register abc"));
        assertFalse(LinkRequirement.isAllowedCommand("linkx"));
        assertFalse(LinkRequirement.isAllowedCommand(null));
    }

    @Test
    void readsAnUnknownModeAsOff(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("settings.yml"), "General:\n  Require Linking: rude\n  Linking Grace Days: -1\n", StandardCharsets.UTF_8);
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());

        assertEquals(LinkRequirement.Mode.OFF, config.getRequireLinking());
        assertEquals(7, config.getLinkingGraceDays());
        assertNull(LinkRequirement.Mode.fromName("rude"));
        assertEquals(LinkRequirement.Mode.STRICT, LinkRequirement.Mode.fromName(" strict "));
    }

    @Test
    void describesTimeLeft() {
        long minute = 60_000;
        assertEquals("1 minute", LinkRequirement.describe(1000));
        assertEquals("90 minutes", LinkRequirement.describe(90 * minute));
        assertEquals("5 hours", LinkRequirement.describe(5 * 60 * minute));
        assertEquals("47 hours", LinkRequirement.describe(47 * 60 * minute));
        assertEquals("7 days", LinkRequirement.describe(7 * 24 * 60 * minute));
    }
}
