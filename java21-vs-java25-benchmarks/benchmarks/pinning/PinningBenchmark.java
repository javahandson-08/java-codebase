import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Virtual thread pinning: Java 21 vs Java 25.
 *
 * Each task holds its own lock while it sleeps (a stand-in for blocking I/O such as a JDBC call).
 *  - "synchronized": on Java 21 the virtual thread is PINNED to its carrier while it sleeps inside
 *    synchronized, so only ~N tasks (N = CPU cores) can make progress at once. JEP 491 (JDK 24)
 *    removed that limitation, so on Java 25 all tasks sleep in parallel.
 *  - "reentrantlock": the control case. ReentrantLock never pinned, so it should be fast on both.
 *
 * Run with the source launcher (no compile step):
 *   java PinningBenchmark.java [tasks] [sleepMs] [rounds]
 */
public class PinningBenchmark {

    public static void main(String[] args) throws Exception {
        int tasks = args.length > 0 ? Integer.parseInt(args[0]) : 5_000;
        int sleepMs = args.length > 1 ? Integer.parseInt(args[1]) : 20;
        int rounds = args.length > 2 ? Integer.parseInt(args[2]) : 3;
        int cores = Runtime.getRuntime().availableProcessors();

        System.out.printf("Java %s | %d tasks | %d ms blocking per task | %d cores | %d rounds%n",
                Runtime.version(), tasks, sleepMs, cores, rounds);
        System.out.printf("Lower bound if fully parallel: ~%d ms. If pinned: ~%d ms.%n",
                sleepMs, (long) Math.ceil((double) tasks / cores) * sleepMs);

        // Warm-up so class loading and JIT don't count against the first measured round.
        run("synchronized", 500, 1);
        run("reentrantlock", 500, 1);

        for (String mode : new String[] {"synchronized", "reentrantlock"}) {
            for (int r = 1; r <= rounds; r++) {
                long ms = run(mode, tasks, sleepMs);
                // Machine-readable line, picked up by run-all.ps1
                System.out.printf("RESULT,%s,%s,%d,%d,%d,%d,%d%n",
                        Runtime.version().feature(), mode, tasks, sleepMs, cores, r, ms);
            }
        }
    }

    private static long run(String mode, int tasks, int sleepMs) throws Exception {
        long start = System.nanoTime();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < tasks; i++) {
                if (mode.equals("synchronized")) {
                    Object lock = new Object();
                    executor.submit(() -> {
                        synchronized (lock) {
                            sleep(sleepMs);
                        }
                    });
                } else {
                    ReentrantLock lock = new ReentrantLock();
                    executor.submit(() -> {
                        lock.lock();
                        try {
                            sleep(sleepMs);
                        } finally {
                            lock.unlock();
                        }
                    });
                }
            }
        } // close() waits for every task to finish
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static void sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
