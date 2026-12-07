package com.example.scheduler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Timing tests use wide margins (tens of milliseconds) so they pass on a busy CI machine.
 * They check the shape of the schedule, not exact millisecond values.
 */
class SchedulerExamplesTest {

    private ScheduledExecutorService scheduler;

    @BeforeEach
    void setUp() {
        scheduler = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("hr-jobs"));
    }

    @AfterEach
    void tearDown() {
        SchedulerExamples.shutdownGracefully(scheduler, 2000);
    }

    @Test
    void salaryReportGroupsByDepartment() {
        Map<String, Integer> report = SalaryReport.salaryByDepartment(EmployeeData.employees());
        assertEquals("{Finance=85000, HR=102000, IT=142000}", report.toString());
    }

    @Test
    void runnableRunsLaterOnTheNamedThread() throws Exception {
        long start = System.nanoTime();
        String result = SchedulerExamples.sendWelcomeMailLater(scheduler, "Meera", 150);
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertEquals("Welcome mail sent to Meera on hr-jobs-1", result);
        assertTrue(elapsed >= 140, "ran after " + elapsed + " ms");
    }

    @Test
    void callableReturnsItsResultThroughTheFuture() throws Exception {
        assertEquals(329000, SchedulerExamples.salaryBillLater(scheduler, 50));
    }

    @Test
    void getDelayCountsDown() {
        long remaining = SchedulerExamples.remainingDelayMillis(scheduler, 5000);
        assertTrue(remaining > 4800 && remaining <= 5000, "remaining " + remaining);
    }

    @Test
    void fixedRateKeepsTheBeatWhenTheTaskIsFast() throws Exception {
        List<Long> gaps = SchedulerExamples.gaps(SchedulerExamples.startTimes(scheduler, true, 100, 30, 4));
        for (long gap : gaps) {
            assertTrue(gap >= 80 && gap < 125, "fixed rate gap " + gap + " in " + gaps);
        }
    }

    @Test
    void fixedDelayAddsTheTaskTimeToTheGap() throws Exception {
        List<Long> gaps = SchedulerExamples.gaps(SchedulerExamples.startTimes(scheduler, false, 100, 30, 4));
        for (long gap : gaps) {
            assertTrue(gap >= 125, "fixed delay gap " + gap + " in " + gaps); // about 130 = 30 + 100
        }
    }

    @Test
    void slowTaskOnFixedRateRunsBackToBack() throws Exception {
        List<Long> rate = SchedulerExamples.gaps(SchedulerExamples.startTimes(scheduler, true, 100, 150, 4));
        List<Long> delay = SchedulerExamples.gaps(SchedulerExamples.startTimes(scheduler, false, 100, 150, 4));
        for (long gap : rate) {
            assertTrue(gap >= 145 && gap < 220, "fixed rate gap " + gap + " in " + rate);  // about 150: no rest at all
        }
        for (long gap : delay) {
            assertTrue(gap >= 240, "fixed delay gap " + gap + " in " + delay);           // about 250 = 150 + 100
        }
    }

    @Test
    void repeatingTaskNeverOverlapsItselfEvenWithSpareThreads() throws Exception {
        ScheduledExecutorService pool = Executors.newScheduledThreadPool(4);
        try {
            assertEquals(1, SchedulerExamples.maxConcurrentRuns(pool, 30, 80, 4));
        } finally {
            SchedulerExamples.shutdownGracefully(pool, 2000);
        }
    }

    @Test
    void dailyJobStartsTodayOrTomorrow() {
        ZoneId india = ZoneId.of("Asia/Kolkata");
        ZonedDateTime morning = ZonedDateTime.of(2026, 12, 7, 8, 15, 0, 0, india);
        ZonedDateTime evening = ZonedDateTime.of(2026, 12, 7, 18, 15, 0, 0, india);
        ZonedDateTime exactly = ZonedDateTime.of(2026, 12, 7, 9, 0, 0, 0, india);

        assertEquals(Duration.ofMinutes(45), SchedulerExamples.delayUntil(LocalTime.of(9, 0), morning));
        assertEquals(Duration.ofHours(14).plusMinutes(45), SchedulerExamples.delayUntil(LocalTime.of(9, 0), evening));
        assertEquals(Duration.ofHours(24), SchedulerExamples.delayUntil(LocalTime.of(9, 0), exactly));
    }

    @Test
    void dailyReportIsQueuedWithTheRightFirstDelay() {
        ZonedDateTime morning = ZonedDateTime.of(2026, 12, 7, 8, 15, 0, 0, ZoneId.of("Asia/Kolkata"));
        ScheduledFuture<?> report = SchedulerExamples.scheduleDailyReport(scheduler, LocalTime.of(9, 0), morning, () -> { });
        long minutes = report.getDelay(TimeUnit.MINUTES);
        report.cancel(false);
        assertTrue(minutes == 44 || minutes == 45, "first run in " + minutes + " min");
    }

    @Test
    void timeLimitStopsTheHeartbeat() throws Exception {
        int runs = SchedulerExamples.runForAtMost(scheduler, 50, 230); // runs at 0, 50, 100, 150, 200
        assertTrue(runs >= 3 && runs <= 6, "ran " + runs + " times");
    }

    @Test
    void taskCanCancelItselfAfterNRuns() throws Exception {
        assertEquals(3, SchedulerExamples.runTimes(scheduler, 3, 30));
    }

    @Test
    void shutdownGracefullyWaitsForTheRunningTask() {
        ScheduledExecutorService pool = Executors.newScheduledThreadPool(1);
        pool.schedule(() -> SchedulerExamples.sleep(100), 0, TimeUnit.MILLISECONDS);
        SchedulerExamples.sleep(20);
        assertTrue(SchedulerExamples.shutdownGracefully(pool, 2000));
        assertTrue(pool.isTerminated());
    }

    @Test
    void shutdownGracefullyForcesATaskThatTakesTooLong() {
        ScheduledExecutorService pool = Executors.newScheduledThreadPool(1);
        pool.schedule(() -> SchedulerExamples.sleep(10_000), 0, TimeUnit.MILLISECONDS);
        SchedulerExamples.sleep(20);
        assertFalse(SchedulerExamples.shutdownGracefully(pool, 200)); // sleep() is interrupted by shutdownNow()
        assertTrue(pool.isTerminated());
    }
}
