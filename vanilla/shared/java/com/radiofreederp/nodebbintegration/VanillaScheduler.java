package com.radiofreederp.nodebbintegration;

import net.minecraft.server.MinecraftServer;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * Runs the shared code's tasks for every mod loader, none of which has a
 * scheduler. Time is counted in real time, and tasks for the server thread
 * are handed to it with execute(), not run from its tick: since Minecraft
 * 1.21.2 a server with nobody on it stops ticking (pause-when-empty-seconds),
 * but it still runs what it is handed.
 */
final class VanillaScheduler {

    // The shared code counts time in Minecraft ticks, 20 a second.
    private static final long MILLIS_PER_TICK = 50;

    // Logs a task that failed, with what it threw.
    private final BiConsumer<String, Throwable> onError;

    private volatile MinecraftServer server;
    private volatile ScheduledExecutorService async;

    VanillaScheduler(BiConsumer<String, Throwable> onError) {
        this.onError = onError;
    }

    void start(MinecraftServer running) {
        server = running;
        async = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "NodeBB Integration");
            thread.setDaemon(true);
            return thread;
        });
    }

    void stop() {
        server = null;

        ScheduledExecutorService running = async;
        async = null;
        if (running != null) running.shutdownNow();
    }

    void runTaskAsynchronously(Runnable task) {
        ScheduledExecutorService running = async;
        if (running != null) running.execute(() -> run(task));
    }

    void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        ScheduledExecutorService running = async;
        if (running != null) running.scheduleAtFixedRate(() -> run(task), millis(delay), millis(Math.max(1, interval)), TimeUnit.MILLISECONDS);
    }

    // Runs at once when called from the server thread, otherwise as soon as the server gets to it.
    void runTask(Runnable task) {
        MinecraftServer running = server;
        // A stopped server would run it here, on the calling thread.
        if (running != null && running.isRunning()) running.execute(() -> run(task));
    }

    void runTaskTimer(Runnable task, int delay, int interval) {
        ScheduledExecutorService running = async;
        if (running != null) running.scheduleAtFixedRate(() -> runTask(task), millis(delay), millis(Math.max(1, interval)), TimeUnit.MILLISECONDS);
    }

    private static long millis(int ticks) {
        return ticks * MILLIS_PER_TICK;
    }

    // A task that throws is logged; on a timer, it still runs the next time.
    private void run(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            onError.accept("A NodeBB Integration task failed", e);
        }
    }
}
