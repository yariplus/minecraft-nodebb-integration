package com.radiofreederp.nodebbintegration;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;

/**
 * Runs the shared code's tasks for Forge 1.7.10 and 1.12.2, which have no
 * scheduler of their own. Tasks for the server thread wait for its next
 * tick, which the mod passes on from Forge's tick event. Servers this old
 * tick even with nobody on them.
 */
final class TickScheduler {

    // The shared code counts time in Minecraft ticks, 20 a second.
    private static final long MILLIS_PER_TICK = 50;

    private final BiConsumer<String, Throwable> onError;
    private final Queue<Runnable> serverTasks = new ConcurrentLinkedQueue<>();

    private volatile Thread serverThread;
    private volatile ScheduledExecutorService async;

    TickScheduler(BiConsumer<String, Throwable> onError) {
        this.onError = onError;
    }

    void start() {
        async = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "NodeBB Integration");
            thread.setDaemon(true);
            return thread;
        });
    }

    void stop() {
        serverThread = null;
        serverTasks.clear();

        ScheduledExecutorService running = async;
        async = null;
        if (running != null) running.shutdownNow();
    }

    // Called by the mod on each server tick, from the server thread.
    void tick() {
        serverThread = Thread.currentThread();

        Runnable task;
        while ((task = serverTasks.poll()) != null) run(task);
    }

    boolean onServerThread() {
        return Thread.currentThread() == serverThread;
    }

    void runTaskAsynchronously(Runnable task) {
        ScheduledExecutorService running = async;
        if (running != null) running.execute(() -> run(task));
    }

    void runTaskTimerAsynchronously(Runnable task, int delay, int interval) {
        ScheduledExecutorService running = async;
        if (running != null) running.scheduleAtFixedRate(() -> run(task), millis(delay), millis(Math.max(1, interval)), TimeUnit.MILLISECONDS);
    }

    // Runs at once when called from the server thread, otherwise on its next tick.
    void runTask(Runnable task) {
        if (async == null) return;
        if (onServerThread()) run(task);
        else serverTasks.add(task);
    }

    void runTaskTimer(Runnable task, int delay, int interval) {
        ScheduledExecutorService running = async;
        if (running != null) running.scheduleAtFixedRate(() -> serverTasks.add(task), millis(delay), millis(Math.max(1, interval)), TimeUnit.MILLISECONDS);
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
