package com.radiofreederp.nodebbintegration;

import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import com.sun.net.httpserver.HttpServer;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;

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
        assertEquals(List.of("link"), config.getUnlinkedCommands());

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
        assertFalse(LinkRequirement.isAllowedCommand("spawnx abc"));
        assertFalse(LinkRequirement.isAllowedCommand("linkx"));
        assertFalse(LinkRequirement.isAllowedCommand(null));
    }

    @Test
    void refusesOtherPluginsCommandsOfTheSameName(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("settings.yml"),
            "General:\n  Commands While Unlinked:\n  - link\n  - spawn\n  - /Essentials:Home\n",
            StandardCharsets.UTF_8);
        new YamlPluginConfig(dir.toFile());

        assertFalse(LinkRequirement.isAllowedCommand("/otherplugin:link"));
        assertFalse(LinkRequirement.isAllowedCommand("/otherplugin:spawn"));
        assertFalse(LinkRequirement.isAllowedCommand("/otherplugin:nodebbintegration:link"));
        assertFalse(LinkRequirement.isAllowedCommand("/:link"));
        assertTrue(LinkRequirement.isAllowedCommand("/NodeBBIntegration:link"));

        // Listed with a namespace: that command, and not others of its name.
        assertTrue(LinkRequirement.isAllowedCommand("/essentials:home base"));
        assertFalse(LinkRequirement.isAllowedCommand("/home"));
        assertFalse(LinkRequirement.isAllowedCommand("/otherplugin:home"));
        assertFalse(LinkRequirement.isAllowedCommand("/nodebbintegration:essentials:home"));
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

    // The address in settings.yml as people type it: no scheme, no trailing slash.
    @Test
    void asksTheForumAtAnAddressWithoutAScheme(@TempDir Path dir) throws IOException {
        List<String> asked = new CopyOnWriteArrayList<>();
        HttpServer forum = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        forum.createContext("/", exchange -> {
            asked.add(exchange.getRequestURI().getPath());
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        forum.start();

        NodeBBIntegrationPlugin before = NBBPlugin.instance;
        UUID id = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
        try {
            Files.writeString(dir.resolve("settings.yml"),
                "General:\n  Forum URL: localhost:" + forum.getAddress().getPort() + "\n  Require Linking: strict\n",
                StandardCharsets.UTF_8);
            new YamlPluginConfig(dir.toFile());
            NBBPlugin.instance = new TestPlugin();

            LinkRequirement.onPlayerJoin("player", id, false);

            assertEquals(List.of("/api/minecraft-integration/users/uuid/069a79f444e94726a5befca90e38aaf5"), asked);
            assertTrue(LinkRequirement.isRestricted(id));
        } finally {
            LinkRequirement.onPlayerQuit(id);
            NBBPlugin.instance = before;
            forum.stop(0);
        }
    }

    // Runs tasks at once, and timers never.
    private static class TestPlugin implements NodeBBIntegrationPlugin {
        private final MinecraftServerCommon server = new TestServer();

        @Override public MinecraftServerCommon getMinecraftServer() { return server; }
        @Override public void log(String message, Level level) {}
        @Override public void runTaskAsynchronously(Runnable task) { task.run(); }
        @Override public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {}
        @Override public void runTask(Runnable task) { task.run(); }
        @Override public void runTaskTimer(Runnable task, int delay, int interval) {}
        @Override public void initTaskTick() {}
        @Override public void eventWebChat(Object... args) {}
    }

    private static class TestServer extends MinecraftServerCommon {
        @Override public void sendMessage(Object receiver, String message) {}
        @Override public void sendConsoleMessage(String message) {}
        @Override public void sendMessageToOps(String message) {}
        @Override public String translateColors(String string) { return string; }
        @Override public String removeColors(String string) { return string; }
        @Override public ArrayList<JSONObject> getPlayerList() { return new ArrayList<>(); }
        @Override public ArrayList<JSONObject> getPluginList() { return new ArrayList<>(); }
        @Override public JSONObject getPlayerJSON(Object player) { return new JSONObject(); }
        @Override public String getVersion() { return ""; }
        @Override public String getServerName() { return ""; }
        @Override public String getMotd() { return ""; }
        @Override public int getOnlinePlayers() { return 0; }
        @Override public int getMaxPlayers() { return 0; }
    }
}
