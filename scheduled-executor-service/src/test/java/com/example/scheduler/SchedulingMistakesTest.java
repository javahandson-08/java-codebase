package com.example.scheduler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingMistakesTest {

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
    void exceptionSilentlyStopsTheRepeatingTask() throws Exception {
        SchedulingMistakes.FailedTaskResult result = SchedulingMistakes.exceptionStopsTheSchedule(scheduler, 30);

        assertEquals(3, result.runsBeforeFailure);
        assertEquals(3, result.runsAfterWaiting, "no more runs after the exception");
        assertTrue(result.futureDone);
        assertEquals("IllegalStateException: Employee 104 has no department", result.hiddenCause);
    }

    @Test
    void wrappedTaskReportsTheErrorAndKeepsRunning() throws Exception {
        List<String> log = SchedulingMistakes.safeTaskKeepsRunning(scheduler, 20, 5);
        assertEquals(Arrays.asList(
                "run 1 ok", "run 2 ok", "run 3 failed: Employee 104 has no department", "run 4 ok", "run 5 ok"), log);
    }

    @Test
    void getOnAPeriodicFutureNeverReturnsOnItsOwn() throws Exception {
        assertTrue(SchedulingMistakes.getOnPeriodicTaskBlocks(scheduler, 200));
    }

    @Test
    void shutdownStillRunsDelayedTasksByDefault() throws Exception {
        assertTrue(SchedulingMistakes.delayedTaskRunsAfterShutdown());
    }

    @Test
    void policyDropsDelayedTasksOnShutdown() throws Exception {
        assertFalse(SchedulingMistakes.delayedTaskDroppedWithPolicy());
    }

    @Test
    void cancelledTasksStayInTheQueueUnlessRemoveOnCancelIsSet() {
        assertArrayEquals(new int[] {1000, 0}, SchedulingMistakes.cancelledTasksStayQueued(1000));
    }

    @Test
    void timerDiesWhenOneTaskThrows() throws Exception {
        assertEquals("Timer already cancelled.", TimerComparison.timerDiesAfterOneException());
    }

    @Test
    void schedulerKeepsOtherTasksAliveWhenOneThrows() throws Exception {
        int heartbeats = TimerComparison.schedulerSurvivesOneException(scheduler, 300);
        assertTrue(heartbeats >= 8, "heartbeat ran " + heartbeats + " times"); // about 15 at one per 20 ms
    }
}
