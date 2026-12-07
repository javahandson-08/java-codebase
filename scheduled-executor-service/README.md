# ScheduledExecutorService in Java

Runnable code for the article [ScheduledExecutorService in Java](https://javahandson.com/scheduledexecutorservice-in-java/) on javahandson.com.

Each example from the article is one method here, built around small HR jobs: a welcome mail for a new joiner, a daily salary report at 09:00, a salary sync, a heartbeat. Every method has a test. The code compiles with `--release 8`, so it uses only Java 8 APIs.

## Run it

```bash
mvn test                                   # 22 tests
mvn -q compile
java -cp target/classes com.example.scheduler.SchedulerDemo
```

You need JDK 8 or newer and Maven. Tested on JDK 25 with Maven 3.9.

## What's inside

| File | What it shows |
|---|---|
| [`SchedulerExamples.java`](src/main/java/com/example/scheduler/SchedulerExamples.java) | `schedule` with a Runnable and a Callable, `getDelay`, fixed rate vs fixed delay, no overlapping runs, the initial delay for a daily 09:00 job, stopping after a time limit or after N runs, graceful shutdown |
| [`SchedulingMistakes.java`](src/main/java/com/example/scheduler/SchedulingMistakes.java) | Four mistakes that compile fine: an exception that silently stops a repeating task, `get()` on a periodic future, a delayed task that still runs after `shutdown()`, cancelled tasks that stay in the queue |
| [`SafeRunnable.java`](src/main/java/com/example/scheduler/SafeRunnable.java) | Wraps a task so an exception is reported and the schedule keeps going |
| [`TimerComparison.java`](src/main/java/com/example/scheduler/TimerComparison.java) | One failing task kills a `java.util.Timer`. On a scheduler, the other tasks keep running |
| [`NamedThreadFactory.java`](src/main/java/com/example/scheduler/NamedThreadFactory.java) | Thread names like `hr-jobs-1` instead of `pool-3-thread-1` |
| [`SchedulerDemo.java`](src/main/java/com/example/scheduler/SchedulerDemo.java) | Runs everything and prints the output below |
| [`SchedulerExamplesTest.java`](src/test/java/com/example/scheduler/SchedulerExamplesTest.java) | 14 tests. Timing checks use wide margins, so they test the shape of the schedule, not exact milliseconds |
| [`SchedulingMistakesTest.java`](src/test/java/com/example/scheduler/SchedulingMistakesTest.java) | 8 tests that show what each mistake really does, plus the Timer comparison |

## Demo output

Timings vary by a few milliseconds from run to run.

```
Salary by department: {Finance=85000, HR=102000, IT=142000}

1. schedule(Runnable): Welcome mail sent to Meera on hr-jobs-1
2. schedule(Callable): salary bill = 329000
3. getDelay right after scheduling 5000 ms: 4999 ms
4a. Fixed rate 100 ms, task 30 ms, starts:  [0, 100, 202, 300, 401] gaps [100, 102, 98, 101]
4b. Fixed delay 100 ms, task 30 ms, starts: [0, 130, 261, 393, 525] gaps [130, 131, 132, 132]
4c. Fixed rate 100 ms, task 150 ms, starts:  [0, 150, 301, 452, 603] gaps [150, 151, 151, 151]
4d. Fixed delay 100 ms, task 150 ms, starts: [0, 252, 503, 754, 1012] gaps [252, 251, 251, 258]
5. Max copies running at once (pool of 4, task slower than period): 1
6. Daily report at 09:00, now 08:15 -> first run in PT45M; now 18:15 -> PT14H45M
7. Heartbeat every 50 ms, stopped after 230 ms: ran 5 times
8. Reminder that cancels itself after 3 runs: ran 3 times

Mistake 1: task threw on run 3, runs after waiting: 3, future done: true, hidden cause: IllegalStateException: Employee 104 has no department
Fix 1: [run 1 ok, run 2 ok, run 3 failed: Employee 104 has no department, run 4 ok, run 5 ok]
Mistake 2: get() on a periodic future still waiting after 300 ms: true
Mistake 3: delayed mail sent after shutdown(): true
Fix 3: with setExecuteExistingDelayedTasksAfterShutdownPolicy(false): false
Mistake 4: queue size after cancelling 1000 reminders: 1000; with setRemoveOnCancelPolicy(true): 0

Exception in thread "payroll-timer" java.lang.IllegalStateException: payroll export failed
	at com.example.scheduler.TimerComparison.lambda$timerDiesAfterOneException$1(TimerComparison.java:27)
	...
Timer: after one task threw, schedule() says: "Timer already cancelled."
Scheduler: after one task threw, heartbeat still ran 16 times in 300 ms

9. Shut down cleanly: hr-jobs=true, salary-report=true
```

Things to notice in the output:

- **4a vs 4b:** with a fast task, fixed rate starts a run every 100 ms. Fixed delay waits 100 ms *after* each run ends, so the gap becomes 130 ms (30 ms of work plus the 100 ms delay).
- **4c vs 4d:** with a task slower than the period, fixed rate runs back to back with no rest (gap = 150 ms, the task time). Runs never overlap. Fixed delay still rests 100 ms between runs (gap = 250 ms).
- **Line 5:** even with 4 threads free, a repeating task never runs alongside itself.
- **Mistake 1:** nothing is printed when the task fails. The schedule simply stops, and the only trace of the exception is inside the `ScheduledFuture`.
- **Timer:** the stack trace comes from the Timer's own thread as it dies. After that, the Timer refuses new tasks.

## Try it yourself

- Add a `Student` attendance reminder that runs every 10 minutes between 09:00 and 17:00 only.
- Make `scheduleDailyReport` handle daylight saving time: schedule one run at a time with `schedule()` and recompute the delay with `delayUntil` after each run, instead of a fixed 24-hour period.
- Change `SafeRunnable` to count failures and cancel the task after 3 failures in a row.
