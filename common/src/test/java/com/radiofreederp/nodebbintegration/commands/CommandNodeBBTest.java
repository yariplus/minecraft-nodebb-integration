package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.MinecraftServerCommon;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationPlugin;
import com.radiofreederp.nodebbintegration.configuration.PluginConfig;
import com.radiofreederp.nodebbintegration.configuration.YamlPluginConfig;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandNodeBBTest {

    private static final String KEY = "01234567-89ab-4cde-8f01-23456789cdef";

    private final List<String> replies = new ArrayList<>();
    private final ByteArrayOutputStream log = new ByteArrayOutputStream();
    private final PrintStream err = System.err;
    private final NodeBBIntegrationPlugin before = NBBPlugin.instance;

    private YamlPluginConfig config;
    private CommandNodeBB command;

    @BeforeEach
    void start(@TempDir Path dir) throws Exception {
        config = new YamlPluginConfig(dir.toFile());
        NBBPlugin.instance = new TestPlugin();
        command = new CommandNodeBB();
        PluginConfig.setDebug(true);
        // Without a plugin, the log goes here.
        System.setErr(new PrintStream(log, true, "UTF-8"));
    }

    @AfterEach
    void stop() {
        System.setErr(err);
        PluginConfig.setDebug(false);
        NBBPlugin.instance = before;
    }

    private String replies() {
        String text = String.join("\n", replies);
        replies.clear();
        return text;
    }

    @Test
    void theKeyIsNeverShownOrLogged() throws Exception {
        command.doCommand(null, "set", "key", KEY);
        assertEquals(KEY, config.getForumAPIKey());
        assertEquals("Set new API key: ****cdef", replies());

        command.doCommand(null, "get", "key", null);
        assertEquals("Forum API Key is ****cdef", replies());

        command.doCommand(null, "get", "settings", null);
        String settings = replies();
        assertTrue(settings.contains("Forum API Key is ****cdef"), settings);
        assertFalse(settings.contains(KEY));

        String logged = log.toString("UTF-8");
        assertTrue(logged.contains("Set a new API key."), logged);
        assertFalse(logged.contains("cdef"), logged);
    }

    @Test
    void theDefaultKeyIsNotSet() {
        command.doCommand(null, "get", "key", null);
        assertEquals("Forum API Key is not set", replies());
    }

    @Test
    void warnsOfInsecureAddresses() {
        String warning = "unencrypted";

        command.doCommand(null, "set", "url", "http://forum.mysite.com");
        assertEquals("http://forum.mysite.com/", config.getForumURL());
        assertTrue(replies().contains(warning));
        command.doCommand(null, "get", "url", null);
        assertTrue(replies().contains(warning));

        // The key goes to the socket.io address, whatever the forum's is.
        command.doCommand(null, "set", "socket", "https://live.mysite.com");
        assertFalse(replies().contains(warning));
        command.doCommand(null, "set", "socket", "ws://live.mysite.com");
        assertTrue(replies().contains(warning));

        command.doCommand(null, "set", "url", "forum.mysite.com");
        assertFalse(replies().contains(warning));
        command.doCommand(null, "set", "url", "http://localhost:4567");
        assertFalse(replies().contains(warning));
    }

    private class TestPlugin implements NodeBBIntegrationPlugin {
        private final MinecraftServerCommon server = new TestServer();

        @Override public MinecraftServerCommon getMinecraftServer() { return server; }
        @Override public void log(String message, Level level) {}
        @Override public void runTaskAsynchronously(Runnable task) {}
        @Override public void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {}
        @Override public void runTask(Runnable task) {}
        @Override public void runTaskTimer(Runnable task, int delay, int interval) {}
        @Override public void initTaskTick() {}
        @Override public void eventWebChat(Object... args) {}
    }

    private class TestServer extends MinecraftServerCommon {
        @Override public void sendMessage(Object receiver, String message) { replies.add(message); }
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
