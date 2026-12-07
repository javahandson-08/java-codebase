package com.example.scheduler;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Every ScheduledExecutorService example from the article, one method each.
 * The scheduler is passed in, so the caller (demo or test) owns it and shuts it down.
 */
public final class SchedulerExamples {

    private SchedulerExamples() {
    }

    /** 1. schedule(Runnable): send a welcome mail to a new joiner after a delay. */
    public static String sendWelcomeMailLater(ScheduledExecutorService scheduler, String name, long delayMillis)
            throws Exception {
        AtomicReference<String> sent = new AtomicReference<>();
        ScheduledFuture<?> future = scheduler.schedule(
                () -> sent.set("Welcome mail sent to " + name + " on " + Thread.currentThread().getName()),
                delayMillis, TimeUnit.MILLISECONDS);
        future.get(); // a Runnable has no result, get() just waits and returns null
        return sent.get();
    }

    /** 2. schedule(Callable): work out the monthly salary bill later and get the result back. */
    public static int salaryBillLater(ScheduledExecutorService scheduler, long delayMillis) throws Exception {
        Callable<Integer> bill = () -> SalaryReport.totalSalary(EmployeeData.employees());
        ScheduledFuture<Integer> future = scheduler.schedule(bill, delayMillis, TimeUnit.MILLISECONDS);
        return future.get();
    }

    /** 3. ScheduledFuture.getDelay(): how long until the task runs. Cancelled before it ever runs. */
    public static long remainingDelayMillis(ScheduledExecutorService scheduler, long delayMillis) {
        ScheduledFuture<?> future = scheduler.schedule(() -> { }, delayMillis, TimeUnit.MILLISECONDS);
        long remaining = future.getDelay(TimeUnit.MILLISECONDS);
        future.cancel(false);
        return remaining;
    }

    /**
     * 4. Fixed rate vs fixed delay. Runs a task that takes {@code taskMillis} on the given schedule
     * and returns the start time of each run, in milliseconds from the first run.
     */
    public static List<Long> startTimes(ScheduledExecutorService scheduler, boolean fixedRate,
                                        long periodMillis, long taskMillis, int runs) throws InterruptedException {
        List<Long> starts = Collections.synchronizedList(new ArrayList<Long>());
        CountDownLatch done = new CountDownLatch(runs);
        Runnable task = () -> {
            starts.add(System.nanoTime());
            sleep(taskMillis);
            done.countDown();
        };
        ScheduledFuture<?> future = fixedRate
                ? scheduler.scheduleAtFixedRate(task, 0, periodMillis, TimeUnit.MILLISECONDS)
                : scheduler.scheduleWithFixedDelay(task, 0, periodMillis, TimeUnit.MILLISECONDS);
        done.await(10, TimeUnit.SECONDS);
        future.cancel(false);

        List<Long> offsets = new ArrayList<>();
        synchronized (starts) {
            long first = starts.get(0);
            for (int i = 0; i < runs; i++) {
                offsets.add(TimeUnit.NANOSECONDS.toMillis(starts.get(i) - first));
            }
        }
        return offsets;
    }

    /** Gaps between consecutive start times, e.g. [0, 150, 300] gives [150, 150]. */
    public static List<Long> gaps(List<Long> startTimes) {
        List<Long> gaps = new ArrayList<>();
        for (int i = 1; i < startTimes.size(); i++) {
            gaps.add(startTimes.get(i) - startTimes.get(i - 1));
        }
        return gaps;
    }

    /**
     * 5. A repeating task never runs alongside itself, even on a pool with spare threads.
     * Returns the highest number of copies of the task that were running at the same moment.
     */
    public static int maxConcurrentRuns(ScheduledExecutorService scheduler, long periodMillis, long taskMillis,
                                        int runs) throws InterruptedException {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger max = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(runs);
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            int now = running.incrementAndGet();
            max.accumulateAndGet(now, Math::max);
            sleep(taskMillis);
            running.decrementAndGet();
            done.countDown();
        }, 0, periodMillis, TimeUnit.MILLISECONDS);
        done.await(10, TimeUnit.SECONDS);
        future.cancel(false);
        return max.get();
    }

    /**
     * 6. The initial delay for a daily job, e.g. the salary report at 09:00.
     * If 09:00 has already passed today, the next run is tomorrow at 09:00.
     */
    public static Duration delayUntil(LocalTime runAt, ZonedDateTime now) {
        ZonedDateTime next = now.with(runAt).withNano(0);
        if (!next.isAfter(now)) {
            next = next.plusDays(1);
        }
        return Duration.between(now, next);
    }

    /** Schedules the daily salary report: first run at {@code runAt}, then every 24 hours. */
    public static ScheduledFuture<?> scheduleDailyReport(ScheduledExecutorService scheduler, LocalTime runAt,
                                                         ZonedDateTime now, Runnable report) {
        long initialDelay = delayUntil(runAt, now).toMillis();
        return scheduler.scheduleAtFixedRate(report, initialDelay, TimeUnit.DAYS.toMillis(1), TimeUnit.MILLISECONDS);
    }

    /**
     * 7. Stop a repeating task after a time limit: a second, one-shot task cancels it.
     * Returns how many times the repeating task ran.
     */
    public static int runForAtMost(ScheduledExecutorService scheduler, long periodMillis, long limitMillis)
            throws Exception {
        AtomicInteger runs = new AtomicInteger();
        ScheduledFuture<?> heartbeat = scheduler.scheduleAtFixedRate(
                runs::incrementAndGet, 0, periodMillis, TimeUnit.MILLISECONDS);
        ScheduledFuture<?> stopper = scheduler.schedule(
                () -> heartbeat.cancel(false), limitMillis, TimeUnit.MILLISECONDS);
        stopper.get();
        return runs.get();
    }

    /**
     * 8. Stop after a number of runs: the task counts itself and cancels its own future.
     * Returns the final count.
     */
    public static int runTimes(ScheduledExecutorService scheduler, int times, long periodMillis) throws Exception {
        AtomicInteger runs = new AtomicInteger();
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<ScheduledFuture<?>> self = new AtomicReference<>();
        // The future is not known until scheduleAtFixedRate returns, so the task reads it from a holder.
        // An initial delay of one period gives us time to store it before the first run.
        self.set(scheduler.scheduleAtFixedRate(() -> {
            if (runs.incrementAndGet() == times) {
                self.get().cancel(false);
                finished.countDown();
            }
        }, periodMillis, periodMillis, TimeUnit.MILLISECONDS));
        finished.await(10, TimeUnit.SECONDS);
        return runs.get();
    }

    /**
     * 9. Shut down the whole scheduler: stop taking new tasks, wait for running ones,
     * and force it if they don't finish in time. Returns true if it stopped cleanly.
     */
    public static boolean shutdownGracefully(ExecutorService executor, long timeoutMillis) {
        executor.shutdown();
        try {
            if (executor.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS)) {
                return true;
            }
            executor.shutdownNow(); // interrupts the running tasks
            executor.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS);
            return false;
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            return false;
        }
    }

    static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
