package com.radiofreederp.nodebbintegration.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForumAddressTest {

    @Test
    void anAddressTypedIntoTheFileIsReadAsAFullUrl(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("settings.yml"), "General:\n  Forum URL: forum.mysite.com\n", StandardCharsets.UTF_8);
        assertEquals("https://forum.mysite.com/", new YamlPluginConfig(dir.toFile()).getForumURL());

        // The file is left as it was typed.
        assertTrue(Files.readString(dir.resolve("settings.yml")).contains("Forum URL: forum.mysite.com\n"));
    }

    @Test
    void theDefaultStaysTheDefault(@TempDir Path dir) {
        assertEquals(PluginConfig.defForumUrl, new YamlPluginConfig(dir.toFile()).getForumURL());
    }
}
