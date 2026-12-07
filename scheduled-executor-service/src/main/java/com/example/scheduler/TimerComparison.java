package com.example.scheduler;

import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Why ScheduledExecutorService replaced java.util.Timer: one failing task kills a Timer and
 * every other task on it, while a scheduler only loses the task that failed.
 */
public final class TimerComparison {

    private TimerComparison() {
    }

    /**
     * A Timer runs a heartbeat and a payroll export. The export throws, the Timer thread dies,
     * and the next schedule() call fails. Returns that failure's message.
     */
    public static String timerDiesAfterOneException() throws InterruptedException {
        Timer timer = new Timer("payroll-timer");
        timer.scheduleAtFixedRate(task(() -> { }), 0, 20);
        timer.schedule(task(() -> {
            throw new IllegalStateException("payroll export failed");
        }), 50);

        // Keep trying to add a task; once the Timer thread is dead, schedule() throws.
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            try {
                timer.schedule(task(() -> { }), 1000);
            } catch (IllegalStateException e) {
                return e.getMessage();
            }
            Thread.sleep(20);
        }
        timer.cancel();
        return "timer still alive";
    }

    /**
     * The same two jobs on a ScheduledExecutorService: the export fails, the heartbeat keeps
     * running. Returns the heartbeat count after {@code waitMillis}.
     */
    public static int schedulerSurvivesOneException(ScheduledExecutorService scheduler, long waitMillis)
            throws InterruptedException {
        AtomicInteger heartbeats = new AtomicInteger();
        ScheduledFuture<?> heartbeat = scheduler.scheduleAtFixedRate(
                heartbeats::incrementAndGet, 0, 20, TimeUnit.MILLISECONDS);
        scheduler.schedule(() -> {
            throw new IllegalStateException("payroll export failed");
        }, 50, TimeUnit.MILLISECONDS);
        Thread.sleep(waitMillis);
        heartbeat.cancel(false);
        return heartbeats.get();
    }

    private static TimerTask task(Runnable body) {
        return new TimerTask() {
            @Override
            public void run() {
                body.run();
            }
        };
    }
}
