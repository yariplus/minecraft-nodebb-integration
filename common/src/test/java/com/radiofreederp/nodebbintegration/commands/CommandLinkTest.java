package com.radiofreederp.nodebbintegration.commands;

import com.radiofreederp.nodebbintegration.MinecraftServerCommon;
import com.radiofreederp.nodebbintegration.NodeBBIntegrationPlugin;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages;
import com.radiofreederp.nodebbintegration.configuration.PluginMessages.Message;
import com.radiofreederp.nodebbintegration.utils.NBBPlugin;
import io.socket.client.Ack;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandLinkTest {

    private final List<String> shown = new ArrayList<>();
    private final List<Ack> asked = new ArrayList<>();
    private long now = 1000;
    private boolean disconnected = false;
    private boolean full = false;
    private NodeBBIntegrationPlugin before;
    private CommandLink command;

    @BeforeEach
    void setUp() {
        before = NBBPlugin.instance;
        NBBPlugin.instance = new TestPlugin();
        command = new CommandLink(new LinkCooldown(() -> now)) {
            @Override boolean disconnected() { return disconnected; }
            @Override boolean emit(JSONObject data, Ack ack) {
                if (full) return false;
                asked.add(ack);
                return true;
            }
        };
    }

    @AfterEach
    void tearDown() { NBBPlugin.instance = before; }

    // What the player is shown for one /link.
    private List<String> link() {
        shown.clear();
        command.doCommand("steve", null, "steve-id", "Steve");
        return new ArrayList<>(shown);
    }

    private static String text(Message message) { return PluginMessages.get(message).get(0); }

    @Test
    void repeatingItAsksTheForumOnce() {
        assertEquals(List.of(text(Message.LINKING)), link());
        for (int i = 0; i < 100; i++) {
            now += 100;
            assertEquals(List.of(text(Message.LINK_WAIT)), link());
        }
        assertEquals(1, asked.size());
    }

    @Test
    void anErrorIsShownAndEndsTheRequest() {
        String error = "This server can't link players to the forum. Use /link on another server, or ask a forum admin.";
        link();
        shown.clear();
        asked.get(0).call(new JSONObject().put("message", error));
        assertEquals(List.of(error), shown);

        assertEquals(List.of(text(Message.LINK_WAIT)), link());
        now += LinkCooldown.INTERVAL;
        assertEquals(List.of(text(Message.LINKING)), link());
        assertEquals(2, asked.size());
    }

    @Test
    void aDroppedRequestIsToldAndEnds() {
        full = true;
        assertEquals(List.of(text(Message.LINKING), text(Message.LINK_WAIT)), link());
        full = false;
        now += LinkCooldown.INTERVAL;
        assertEquals(List.of(text(Message.LINKING)), link());
    }

    @Test
    void whileDisconnectedNothingIsCounted() {
        disconnected = true;
        assertEquals(List.of(text(Message.DISCONNECTED)), link());
        disconnected = false;
        assertEquals(List.of(text(Message.LINKING)), link());
    }

    @Test
    void anOlderForumSendsNoLinkedUsers() {
        assertEquals(List.of(), CommandLink.linkedUsers(new JSONObject("{\"key\":\"abc\"}")));
    }

    @Test
    void readsTheLinkedUsersNames() {
        JSONObject result = new JSONObject("{\"key\":\"abc\",\"linked\":[\"yariplus\",\"\",\"alice\"],\"linkAnother\":false}");
        assertEquals(List.of("yariplus", "alice"), CommandLink.linkedUsers(result));
    }

    @Test
    void aPlayerLinkedToNoOneHasAnEmptyList() {
        assertEquals(List.of(), CommandLink.linkedUsers(new JSONObject("{\"key\":\"abc\",\"linked\":[]}")));
    }

    private class TestPlugin implements NodeBBIntegrationPlugin {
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

    private class TestServer extends MinecraftServerCommon {
        @Override public void sendMessage(Object receiver, String message) { shown.add(message); }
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
