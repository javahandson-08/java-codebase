package com.example.scheduler;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/** Runs every example and prints what happened. Timings vary a few milliseconds per run. */
public class SchedulerDemo {

    public static void main(String[] args) throws Exception {
        ScheduledExecutorService single = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("hr-jobs"));
        ScheduledExecutorService pool = Executors.newScheduledThreadPool(4, new NamedThreadFactory("salary-report"));
        try {
            System.out.println("Salary by department: " + SalaryReport.salaryByDepartment(EmployeeData.employees()));
            System.out.println();

            System.out.println("1. schedule(Runnable): " + SchedulerExamples.sendWelcomeMailLater(single, "Meera", 200));
            System.out.println("2. schedule(Callable): salary bill = " + SchedulerExamples.salaryBillLater(single, 100));
            System.out.println("3. getDelay right after scheduling 5000 ms: "
                    + SchedulerExamples.remainingDelayMillis(single, 5000) + " ms");

            List<Long> rate = SchedulerExamples.startTimes(single, true, 100, 30, 5);
            List<Long> delay = SchedulerExamples.startTimes(single, false, 100, 30, 5);
            System.out.println("4a. Fixed rate 100 ms, task 30 ms, starts:  " + rate + " gaps " + SchedulerExamples.gaps(rate));
            System.out.println("4b. Fixed delay 100 ms, task 30 ms, starts: " + delay + " gaps " + SchedulerExamples.gaps(delay));

            List<Long> slowRate = SchedulerExamples.startTimes(single, true, 100, 150, 5);
            List<Long> slowDelay = SchedulerExamples.startTimes(single, false, 100, 150, 5);
            System.out.println("4c. Fixed rate 100 ms, task 150 ms, starts:  " + slowRate + " gaps " + SchedulerExamples.gaps(slowRate));
            System.out.println("4d. Fixed delay 100 ms, task 150 ms, starts: " + slowDelay + " gaps " + SchedulerExamples.gaps(slowDelay));

            System.out.println("5. Max copies running at once (pool of 4, task slower than period): "
                    + SchedulerExamples.maxConcurrentRuns(pool, 50, 120, 4));

            ZonedDateTime morning = ZonedDateTime.of(2026, 12, 7, 8, 15, 0, 0, ZoneId.of("Asia/Kolkata"));
            ZonedDateTime evening = morning.withHour(18);
            System.out.println("6. Daily report at 09:00, now 08:15 -> first run in "
                    + SchedulerExamples.delayUntil(LocalTime.of(9, 0), morning)
                    + "; now 18:15 -> " + SchedulerExamples.delayUntil(LocalTime.of(9, 0), evening));

            System.out.println("7. Heartbeat every 50 ms, stopped after 230 ms: ran "
                    + SchedulerExamples.runForAtMost(single, 50, 230) + " times");
            System.out.println("8. Reminder that cancels itself after 3 runs: ran "
                    + SchedulerExamples.runTimes(single, 3, 30) + " times");

            System.out.println();
            SchedulingMistakes.FailedTaskResult failed = SchedulingMistakes.exceptionStopsTheSchedule(single, 50);
            System.out.println("Mistake 1: task threw on run " + failed.runsBeforeFailure
                    + ", runs after waiting: " + failed.runsAfterWaiting
                    + ", future done: " + failed.futureDone
                    + ", hidden cause: " + failed.hiddenCause);
            System.out.println("Fix 1: " + SchedulingMistakes.safeTaskKeepsRunning(single, 30, 5));
            System.out.println("Mistake 2: get() on a periodic future still waiting after 300 ms: "
                    + SchedulingMistakes.getOnPeriodicTaskBlocks(single, 300));
            System.out.println("Mistake 3: delayed mail sent after shutdown(): "
                    + SchedulingMistakes.delayedTaskRunsAfterShutdown());
            System.out.println("Fix 3: with setExecuteExistingDelayedTasksAfterShutdownPolicy(false): "
                    + SchedulingMistakes.delayedTaskDroppedWithPolicy());
            int[] queued = SchedulingMistakes.cancelledTasksStayQueued(1000);
            System.out.println("Mistake 4: queue size after cancelling 1000 reminders: " + queued[0]
                    + "; with setRemoveOnCancelPolicy(true): " + queued[1]);

            System.out.println();
            System.out.println("Timer: after one task threw, schedule() says: \"" + TimerComparison.timerDiesAfterOneException() + "\"");
            System.out.println("Scheduler: after one task threw, heartbeat still ran "
                    + TimerComparison.schedulerSurvivesOneException(single, 300) + " times in 300 ms");
        } finally {
            System.out.println();
            System.out.println("9. Shut down cleanly: hr-jobs=" + SchedulerExamples.shutdownGracefully(single, 2000)
                    + ", salary-report=" + SchedulerExamples.shutdownGracefully(pool, 2000));
        }
    }
}
