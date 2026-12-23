package com.radiofreederp.nodebbintegration.commands;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinkCooldownTest {

    private long now = 1000;
    private final LinkCooldown cooldown = new LinkCooldown(() -> now);

    @Test
    void onceInFiveSecondsPerPlayer() {
        assertTrue(cooldown.start("steve"));
        cooldown.done("steve");
        assertFalse(cooldown.start("steve"));
        assertTrue(cooldown.start("alex"));

        now += LinkCooldown.INTERVAL - 1;
        assertFalse(cooldown.start("steve"));
        now += 1;
        assertTrue(cooldown.start("steve"));
    }

    @Test
    void refusedUsesDontExtendTheWait() {
        cooldown.start("steve");
        cooldown.done("steve");
        for (int i = 0; i < 4; i++) {
            now += 1000;
            assertFalse(cooldown.start("steve"));
        }
        now += 1000;
        assertTrue(cooldown.start("steve"));
    }

    @Test
    void anUnansweredRequestExpires() {
        cooldown.start("steve");
        now += LinkCooldown.PENDING - 1;
        assertFalse(cooldown.start("steve"));
        now += 1;
        assertTrue(cooldown.start("steve"));
    }

    @Test
    void aLostConnectionEndsEveryRequest() {
        cooldown.start("steve");
        now += LinkCooldown.INTERVAL;
        assertFalse(cooldown.start("steve"));
        cooldown.allDone();
        assertTrue(cooldown.start("steve"));
    }

    @Test
    void anAnswerForNobodyIsIgnored() {
        cooldown.done("steve");
        assertTrue(cooldown.start("steve"));
    }

    @Test
    void forgetsOldPlayersOnceThereAreMany() {
        for (int i = 0; i < LinkCooldown.MAX_ENTRIES; i++) {
            cooldown.start("old" + i);
            if (i > 0) cooldown.done("old" + i);
        }
        now += LinkCooldown.INTERVAL;
        assertTrue(cooldown.start("steve"));
        // old0 still waits for its answer.
        assertEquals(2, cooldown.size());
        assertFalse(cooldown.start("old0"));
    }

    @Test
    void onlyOneOfManyThreadsStarts() throws InterruptedException {
        AtomicInteger started = new AtomicInteger();
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) if (cooldown.start("steve")) started.incrementAndGet();
            });
            threads[i].start();
        }
        for (Thread thread : threads) thread.join();
        assertEquals(1, started.get());
    }
}
