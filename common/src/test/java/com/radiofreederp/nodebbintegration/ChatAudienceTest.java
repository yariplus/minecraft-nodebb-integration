package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatAudienceTest {

    private static final Set<String> STAFF = Set.of("admin", "owner");

    @Test
    void onlyAMessageEveryoneGetsIsForEveryone() {
        assertTrue(ChatAudience.isEveryone(List.of("admin", "bob"), Set.of("bob", "admin")));
        assertFalse(ChatAudience.isEveryone(List.of("admin", "bob"), Set.of("admin")));
        assertFalse(ChatAudience.isEveryone(List.of("bob"), Set.of()));
        assertFalse(ChatAudience.isEveryone(List.of(), Set.of("CONSOLE")));
    }

    @Test
    void theConsoleDoesNotStandInForAPlayer() {
        assertTrue(ChatAudience.isEveryone(List.of("admin", "bob"), Set.of("bob", "admin", "CONSOLE")));
        assertFalse(ChatAudience.isEveryone(List.of("admin", "bob"), Set.of("admin", "CONSOLE")));
    }

    @Test
    void aBroadcastNeedsAReaderWhoIsNotStaff() {
        assertTrue(ChatAudience.isPublicBroadcast(List.of("admin", "bob"), Set.of("admin", "bob", "CONSOLE"), STAFF::contains));
        assertFalse(ChatAudience.isPublicBroadcast(List.of("admin", "bob"), Set.of("admin"), STAFF::contains));
        assertFalse(ChatAudience.isPublicBroadcast(List.of("admin", "owner"), Set.of("admin", "owner"), STAFF::contains));
        assertFalse(ChatAudience.isPublicBroadcast(List.of(), Set.of("CONSOLE"), STAFF::contains));
    }

    @Test
    void limitedChatIsOnlySentIfTurnedOn(@TempDir Path dir) throws IOException {
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());
        assertFalse(ChatAudience.forwardsChat(List.of("admin", "bob"), Set.of("admin")));
        assertTrue(ChatAudience.forwardsChat(List.of("admin", "bob"), Set.of("admin", "bob")));

        Files.writeString(dir.resolve("settings.yml"), "General:\n  Forward Limited Chat: true\n", StandardCharsets.UTF_8);
        config.reload();
        assertTrue(ChatAudience.forwardsChat(List.of("admin", "bob"), Set.of("admin")));
    }

    @Test
    void theSettingsAreWrittenAndATypoSendsLess(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("settings.yml");
        YamlPluginConfig config = new YamlPluginConfig(dir.toFile());
        assertFalse(config.getForwardLimitedChat());
        assertFalse(config.getProxyChat());
        assertTrue(config.getBroadcasts());
        String written = Files.readString(file);
        assertTrue(written.contains("Forward Limited Chat: false\n") && written.contains("Proxy Chat: false\n") && written.contains("Broadcasts: true\n"));

        Files.writeString(file, "General:\n  Forward Limited Chat: ture\n  Proxy Chat: 'True'\n  Broadcasts: flase\n", StandardCharsets.UTF_8);
        config.reload();
        assertEquals(List.of(false, true, false), List.of(config.getForwardLimitedChat(), config.getProxyChat(), config.getBroadcasts()));
    }
}
