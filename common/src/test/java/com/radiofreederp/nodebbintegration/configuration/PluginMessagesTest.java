package com.radiofreederp.nodebbintegration.configuration;

import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginMessagesTest {

    @AfterEach
    void resetDefaults(@TempDir Path dir) {
        // Leave the shared state as other tests expect it, without touching their folders.
        PluginMessages.load(dir.toFile());
        PluginMessages.resetAll();
    }

    private static void write(Path file, String text) throws IOException {
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    @Test
    void writesEveryMessageApartFromTheSettings(@TempDir Path dir) throws IOException {
        new YamlPluginConfig(dir.toFile());

        String messages = Files.readString(dir.resolve(PluginMessages.FILE));
        for (Message message : Message.values()) assertTrue(messages.contains(message.getKey() + ":"), message.getKey());
        assertFalse(Files.readString(dir.resolve("settings.yml")).contains("disconnected"));
        assertTrue(Files.isRegularFile(dir.resolve(PluginMessages.DEFAULTS_FILE)));
    }

    @Test
    void keepsChangesAndReadsLists(@TempDir Path dir) throws IOException {
        write(dir.resolve(PluginMessages.FILE), "Messages:\n  linking: \"&aOne moment\"\n  link-required:\n  - first\n  - second\n  join-linked: []\n");
        PluginMessages.load(dir.toFile());

        assertEquals(List.of("&aOne moment"), PluginMessages.getRaw(Message.LINKING));
        assertEquals(List.of("first", "second"), PluginMessages.getRaw(Message.LINK_REQUIRED));
        assertEquals(List.of(), PluginMessages.getRaw(Message.JOIN_LINKED));
        assertTrue(PluginMessages.isChanged(Message.LINKING));
        // Missing ones take their defaults.
        assertEquals(Message.LINK.getDefaults(), PluginMessages.getRaw(Message.LINK));

        // The same after loading again.
        PluginMessages.load(dir.toFile());
        assertEquals(List.of("first", "second"), PluginMessages.getRaw(Message.LINK_REQUIRED));
        assertEquals(List.of(), PluginMessages.getRaw(Message.JOIN_LINKED));
    }

    @Test
    void unchangedMessagesTakeNewDefaults(@TempDir Path dir) throws IOException {
        // Written by an older version whose defaults were different.
        write(dir.resolve(PluginMessages.DEFAULTS_FILE), "Messages:\n  linking: Old linking\n  link: Old link\n");
        write(dir.resolve(PluginMessages.FILE), "Messages:\n  linking: Old linking\n  link: My own link text\n");
        PluginMessages.load(dir.toFile());

        assertEquals(Message.LINKING.getDefaults(), PluginMessages.getRaw(Message.LINKING));
        assertEquals(List.of("My own link text"), PluginMessages.getRaw(Message.LINK));
        // The defaults on record are now the current ones.
        assertTrue(Files.readString(dir.resolve(PluginMessages.DEFAULTS_FILE)).contains(Message.LINKING.getDefaults().get(0)));
    }

    @Test
    void setAndResetAreSaved(@TempDir Path dir) throws IOException {
        PluginMessages.load(dir.toFile());

        PluginMessages.set(Message.DISCONNECTED, Arrays.asList("Offline", "&cTry later"));
        PluginMessages.load(dir.toFile());
        assertEquals(List.of("Offline", "&cTry later"), PluginMessages.getRaw(Message.DISCONNECTED));

        PluginMessages.reset(Message.DISCONNECTED);
        PluginMessages.load(dir.toFile());
        assertFalse(PluginMessages.isChanged(Message.DISCONNECTED));
    }

    @Test
    void fillsInPlaceholders(@TempDir Path dir) {
        new YamlPluginConfig(dir.toFile());
        PluginConfig.instance.setForumName("Test Forum");

        assertEquals(List.of("Thanks for linking your player to Test Forum"), PluginMessages.get(Message.JOIN_LINKED));
        assertEquals(List.of("&bHi %forumname%"), PluginMessages.get(Message.NOTIFICATION, Collections.singletonMap("%message%", "Hi %forumname%")));
    }

    // As the platforms do it: & followed by a code becomes §.
    private static String sent(String text) {
        return text.replaceAll("(?i)&([0-9a-fk-orx])", "§$1");
    }

    private static String notification(String template, String value) {
        PluginMessages.set(Message.NOTIFICATION, List.of(template));
        return sent(PluginMessages.get(Message.NOTIFICATION, Collections.singletonMap("%message%", value)).get(0));
    }

    @Test
    void valuesCannotUseColorCodes(@TempDir Path dir) {
        PluginMessages.load(dir.toFile());

        // The codes in effect are repeated after the &, so it is shown and the look is kept.
        assertEquals("§b&§bkSecret", notification("&b%message%", "&kSecret"));
        assertEquals("§b§o§e§lR&§e§lD: done", notification("&b&o&e&l%message%: done", "R&D"));
        assertEquals("&§rkA &§rkA", notification("%message% %message%", "&kA"));
        // A & at the end does not join with the text after it.
        assertEquals("§BQ&§babc", notification("&B%message%abc", "Q&"));
        assertEquals("§bkSecret", notification("&b%message%", "§kSecret"));
        assertEquals("§bPlain", notification("&b%message%", "Plain"));
    }

    @Test
    void literalTextCannotUseColorCodes() {
        assertEquals("&§rkSecret &§r&§r4", sent(PluginMessages.literal("&kSecret &§&4")));
    }

    @Test
    void doesNotWriteOverAFileItCannotRead(@TempDir Path dir) throws IOException {
        String broken = "Messages:\n  linking: [unclosed\n";
        write(dir.resolve(PluginMessages.FILE), broken);
        PluginMessages.load(dir.toFile());

        assertEquals(Message.LINKING.getDefaults(), PluginMessages.getRaw(Message.LINKING));
        assertEquals(broken, Files.readString(dir.resolve(PluginMessages.FILE)));
    }
}
