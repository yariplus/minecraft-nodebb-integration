package com.radiofreederp.nodebbintegration.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SettingsFileTest {

    private static final String KEY = "01234567-89ab-4cde-8f01-23456789cdef";

    private static void assumePosix() {
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
    }

    private static String permissions(Path file) throws IOException {
        return PosixFilePermissions.toString(Files.getPosixFilePermissions(file));
    }

    private static Path existing(Path dir, String permissions) throws IOException {
        Path file = dir.resolve("settings.yml");
        Files.writeString(file, "General:\n  Forum API Key: " + KEY + "\n", StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString(permissions));
        return file;
    }

    @Test
    void aNewFileIsForItsOwner(@TempDir Path dir) throws IOException {
        assumePosix();
        YamlPluginConfig config = new YamlPluginConfig(dir.resolve("plugin").toFile());
        Path file = dir.resolve("plugin/settings.yml");
        assertEquals("rw-------", permissions(file));

        config.setForumAPIKey(KEY);
        config.save();
        assertEquals("rw-------", permissions(file));
        assertTrue(Files.readString(file).contains(KEY));
    }

    @Test
    void anExistingFileKeepsItsGroup(@TempDir Path dir) throws IOException {
        assumePosix();
        Path file = existing(dir, "rw-rw-r--");
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());
        assertEquals("rw-rw----", permissions(file));
        assertEquals(KEY, config.getForumAPIKey());

        // Opened up again while the server runs.
        Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-r--rw-"));
        config.reload();
        assertEquals("rw-r-----", permissions(file));
        assertTrue(Files.readString(file).contains(KEY));
    }

    // Many panels link the settings to a folder of their own.
    @Test
    void aLinkIsFollowed(@TempDir Path dir) throws IOException {
        assumePosix();
        Path real = existing(Files.createDirectory(dir.resolve("real")), "rw-r--r--");
        Path link = Files.createSymbolicLink(Files.createDirectory(dir.resolve("plugin")).resolve("settings.yml"), real);
        new YamlPluginConfig(link.getParent().toFile());

        assertTrue(Files.isSymbolicLink(link));
        assertEquals("rw-r-----", permissions(real));
        assertTrue(Files.readString(real).contains(KEY));
    }

    @Test
    void invalidYamlIsReportedWithoutTheKey(@TempDir Path dir) throws IOException {
        // An unclosed quote, a reference, a tag and a date that isn't one.
        for (String value : new String[] {"\"" + KEY, "*" + KEY, "!" + KEY + " x", "2026-99-99 # " + KEY}) {
            Path folder = Files.createTempDirectory(dir, "plugin");
            Files.writeString(folder.resolve("settings.yml"), "General:\n  Forum API Key: " + value + "\n  Role: [\n", StandardCharsets.UTF_8);

            PrintStream before = System.err;
            ByteArrayOutputStream log = new ByteArrayOutputStream();
            System.setErr(new PrintStream(log, true, "UTF-8"));
            try {
                new YamlPluginConfig(folder.toFile());
            } finally {
                System.setErr(before);
            }

            String text = log.toString("UTF-8");
            assertTrue(text.contains("not valid YAML at line"), text);
            assertFalse(text.contains(KEY.substring(0, 8)), text);
        }
    }
}
