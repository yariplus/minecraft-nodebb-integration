package com.radiofreederp.nodebbintegration.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstanceIdTest {

    private static String idIn(Path folder) {
        return new YamlPluginConfig(folder.toFile()).getInstanceId();
    }

    @Test
    void madeFromTheFolderAndStaysTheSame(@TempDir Path dir) throws IOException {
        Path a = Files.createDirectories(dir.resolve("proxy-a"));
        Path b = Files.createDirectories(dir.resolve("proxy-b"));

        String id = idIn(a);
        assertTrue(id.matches("[0-9a-f]{16}"), id);
        // The same after a restart, different for another proxy's folder.
        assertEquals(id, idIn(a));
        assertNotEquals(id, idIn(b));
    }

    @Test
    void theSettingWins(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("settings.yml"), "General:\n  Instance ID: lobby-proxy-1\n", StandardCharsets.UTF_8);
        assertEquals("lobby-proxy-1", idIn(dir));

        // Written back with the other settings.
        assertTrue(Files.readString(dir.resolve("settings.yml")).contains("Instance ID: lobby-proxy-1"));
    }

    @Test
    void anEmptySettingIsWrittenForOwnersToFillIn(@TempDir Path dir) throws IOException {
        idIn(dir);
        assertTrue(Files.readString(dir.resolve("settings.yml")).contains("Instance ID: ''"));
    }
}
