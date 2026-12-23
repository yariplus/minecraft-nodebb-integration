package com.radiofreederp.nodebbintegration.socketio;

import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmitQueueTest {

    private long now = 1000;
    private final EmitQueue queue = new EmitQueue(() -> now);
    private final List<String> sent = new ArrayList<>();

    // NodeBB's src/middleware/ratelimit.js, for a guest.
    private int calls = 0;
    private long elapsed = 0;
    private long lastCall = -1;
    private boolean flooded = false;

    private void receive(String label) {
        sent.add(label);
        if (lastCall < 0) lastCall = now;
        calls++;
        elapsed += now - lastCall;
        if (calls > 100 && elapsed < 10000) flooded = true;
        if (elapsed >= 10000) {
            elapsed = 0;
            calls = 0;
        }
        lastCall = now;
    }

    private boolean add(String event, String label) {
        return queue.add(event, new JSONObject().put("id", label), () -> receive(label));
    }

    @Test
    void aBurstOfJoinsStaysUnderTheLimitAndAllArrive() {
        for (int second = 0; second < 90; second++) {
            if (second == 3) {
                for (int i = 0; i < 100; i++) {
                    add(ESocketEvent.PLAYER_JOIN, "join" + i);
                    add(ESocketEvent.FORUM_RANK_MEMBERS, "members" + i);
                    add(ESocketEvent.PLAYER_RANKS, "ranks" + i);
                }
            }
            queue.flush();
            assertTrue(add(ESocketEvent.SERVER_PING, "ping"), "a ping is never held up by other events");
            now += 1000;
        }

        assertFalse(flooded);
        assertEquals(90, Collections.frequency(sent, "ping"));
        assertEquals(390, sent.size());

        // In order, whether they waited or not.
        List<String> joins = new ArrayList<>(sent);
        joins.removeIf(label -> !label.startsWith("join"));
        for (int i = 0; i < 100; i++) assertEquals("join" + i, joins.get(i));
    }

    @Test
    void joinsGoBeforeChatAndGroupsThatWait() {
        for (int i = 0; i < EmitQueue.MAX_EVENTS; i++) add(ESocketEvent.PLAYER_QUIT, "quit");
        add(ESocketEvent.PLAYER_CHAT_EVENT, "chat");
        add(ESocketEvent.PLAYER_JOIN, "join");
        assertEquals(EmitQueue.MAX_EVENTS, sent.size());

        now += EmitQueue.WINDOW + 1;
        queue.flush();
        assertEquals(List.of("join", "chat"), sent.subList(EmitQueue.MAX_EVENTS, sent.size()));
    }

    @Test
    void dropsEventsWhenTooManyWait() {
        for (int i = 0; i < EmitQueue.MAX_EVENTS + EmitQueue.MAX_WAITING; i++) assertTrue(add(ESocketEvent.PLAYER_CHAT_EVENT, "chat"));
        assertFalse(add(ESocketEvent.PLAYER_CHAT_EVENT, "chat"));
        assertTrue(add(ESocketEvent.PLAYER_QUIT, "quit"));
    }

    @Test
    void droppingIsReportedOncePerConnection() {
        assertTrue(queue.isFirstDrop());
        assertFalse(queue.isFirstDrop());
        queue.reset();
        assertTrue(queue.isFirstDrop());
    }

    @Test
    void aNewConnectionStartsOver() {
        for (int i = 0; i < EmitQueue.MAX_EVENTS + 5; i++) add(ESocketEvent.PLAYER_QUIT, "old");
        queue.reset();
        sent.clear();

        add(ESocketEvent.PLAYER_QUIT, "new");
        assertEquals(List.of("new"), sent);
    }

    @Test
    void whatWaitsCanBeTaken() {
        for (int i = 0; i < EmitQueue.MAX_EVENTS; i++) add(ESocketEvent.PLAYER_CHAT_EVENT, "chat");
        add(ESocketEvent.PLAYER_QUIT, "steve");

        List<EmitQueue.Entry> taken = queue.takeWaiting();
        assertEquals(1, taken.size());
        assertEquals(ESocketEvent.PLAYER_QUIT, taken.get(0).event);
        assertEquals("steve", taken.get(0).data.getString("id"));
        assertTrue(queue.takeWaiting().isEmpty());
    }

    @Test
    void aStopNamesThePlayers() {
        List<JSONObject> stops = SocketIOClient.stopEvents("key", "instance", List.of("a", "b"));
        assertEquals(1, stops.size());
        assertEquals("instance", stops.get(0).getString("instance"));
        assertEquals("[\"a\",\"b\"]", stops.get(0).getJSONArray("players").toString());

        stops = SocketIOClient.stopEvents("key", "instance", List.of());
        assertEquals(1, stops.size());
        assertFalse(stops.get(0).has("players"));

        stops = SocketIOClient.stopEvents("key", "instance", Collections.nCopies(1001, "a"));
        assertEquals(2, stops.size());
        assertEquals(1000, stops.get(0).getJSONArray("players").length());
        assertEquals(1, stops.get(1).getJSONArray("players").length());
    }
}
