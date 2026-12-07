package com.example.scheduler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Four ScheduledExecutorService mistakes that compile fine, and the fix for each one.
 */
public final class SchedulingMistakes {

    private SchedulingMistakes() {
    }

    /** What happened to a repeating task that threw an exception. */
    public static final class FailedTaskResult {
        public final int runsBeforeFailure;
        public final int runsAfterWaiting;
        public final boolean futureDone;
        public final String hiddenCause;

        FailedTaskResult(int runsBeforeFailure, int runsAfterWaiting, boolean futureDone, String hiddenCause) {
            this.runsBeforeFailure = runsBeforeFailure;
            this.runsAfterWaiting = runsAfterWaiting;
            this.futureDone = futureDone;
            this.hiddenCause = hiddenCause;
        }
    }

    /**
     * Mistake 1: an exception in a repeating task stops it for good, and nothing is printed.
     * The salary sync fails on its 3rd run (an employee record with no department).
     * The only place the exception survives is inside the ScheduledFuture.
     */
    public static FailedTaskResult exceptionStopsTheSchedule(ScheduledExecutorService scheduler, long periodMillis)
            throws InterruptedException {
        AtomicInteger runs = new AtomicInteger();
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            if (runs.incrementAndGet() == 3) {
                throw new IllegalStateException("Employee 104 has no department");
            }
        }, 0, periodMillis, TimeUnit.MILLISECONDS);

        String cause;
        try {
            future.get(5, TimeUnit.SECONDS); // returns only because the task failed
            cause = "no exception";
        } catch (ExecutionException e) {
            cause = e.getCause().getClass().getSimpleName() + ": " + e.getCause().getMessage();
        } catch (TimeoutException e) {
            cause = "still running";
        }
        int before = runs.get();
        Thread.sleep(periodMillis * 5); // give it time to run again (it won't)
        return new FailedTaskResult(before, runs.get(), future.isDone(), cause);
    }

    /**
     * Fix 1: wrap the task so every exception is caught inside it. Returns the run count
     * and the errors that were reported, after the task has run {@code runs} times.
     */
    public static List<String> safeTaskKeepsRunning(ScheduledExecutorService scheduler, long periodMillis, int runs)
            throws InterruptedException {
        List<String> log = new ArrayList<>();
        AtomicInteger count = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(runs);
        Runnable sync = () -> {
            int run = count.incrementAndGet();
            if (run == 3) {
                throw new IllegalStateException("Employee 104 has no department");
            }
            synchronized (log) {
                log.add("run " + run + " ok");
            }
        };
        Runnable safeSync = SafeRunnable.wrap(sync, e -> {
            synchronized (log) {
                log.add("run " + count.get() + " failed: " + e.getMessage());
            }
        });
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            safeSync.run();
            done.countDown();
        }, 0, periodMillis, TimeUnit.MILLISECONDS);
        done.await(5, TimeUnit.SECONDS);
        future.cancel(false);
        synchronized (log) {
            return new ArrayList<>(log.subList(0, runs));
        }
    }

    /**
     * Mistake 2: calling get() on a repeating task's future to "wait for it". A periodic task
     * never completes normally, so get() blocks until it is cancelled or fails.
     * Returns true if get() was still waiting when the timeout hit.
     */
    public static boolean getOnPeriodicTaskBlocks(ScheduledExecutorService scheduler, long waitMillis)
            throws InterruptedException, ExecutionException {
        ScheduledFuture<?> heartbeat = scheduler.scheduleAtFixedRate(() -> { }, 0, 20, TimeUnit.MILLISECONDS);
        try {
            heartbeat.get(waitMillis, TimeUnit.MILLISECONDS); // without a timeout this line never returns
            return false;
        } catch (TimeoutException e) {
            return true;
        } finally {
            heartbeat.cancel(false);
        }
    }

    /**
     * Mistake 3: expecting shutdown() to drop a delayed one-shot task. By default it still runs:
     * shutdown() cancels repeating tasks but lets already-scheduled delayed tasks fire.
     * Returns true if the "salary credited" mail was sent after shutdown().
     */
    public static boolean delayedTaskRunsAfterShutdown() throws InterruptedException {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("mailer"));
        AtomicBoolean sent = new AtomicBoolean();
        scheduler.schedule(() -> sent.set(true), 100, TimeUnit.MILLISECONDS);
        scheduler.shutdown();
        scheduler.awaitTermination(5, TimeUnit.SECONDS);
        return sent.get();
    }

    /** Fix 3: turn off the "run delayed tasks after shutdown" policy (or call shutdownNow()). */
    public static boolean delayedTaskDroppedWithPolicy() throws InterruptedException {
        ScheduledThreadPoolExecutor scheduler = new ScheduledThreadPoolExecutor(1, new NamedThreadFactory("mailer"));
        scheduler.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
        AtomicBoolean sent = new AtomicBoolean();
        scheduler.schedule(() -> sent.set(true), 100, TimeUnit.MILLISECONDS);
        scheduler.shutdown();
        scheduler.awaitTermination(5, TimeUnit.SECONDS);
        return sent.get();
    }

    /**
     * Mistake 4: cancel() leaves the task in the queue. With a long delay, many cancelled tasks
     * pile up until their time comes. Returns the queue size after cancelling, without and with
     * setRemoveOnCancelPolicy(true).
     */
    public static int[] cancelledTasksStayQueued(int tasks) {
        int[] sizes = new int[2];
        for (int i = 0; i < 2; i++) {
            ScheduledThreadPoolExecutor scheduler = new ScheduledThreadPoolExecutor(1, new NamedThreadFactory("reminder"));
            scheduler.setRemoveOnCancelPolicy(i == 1);
            for (int t = 0; t < tasks; t++) {
                // e.g. a "submit your timesheet" reminder per employee, cancelled once they submit
                scheduler.schedule(() -> { }, 1, TimeUnit.HOURS).cancel(false);
            }
            sizes[i] = scheduler.getQueue().size();
            scheduler.shutdownNow();
        }
        return sizes;
    }
}
