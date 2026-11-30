import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;

/**
 * Heap used by many small objects: Java 21 vs Java 25 vs Java 25 with compact object headers.
 *
 * A Point(int x, int y) record has 8 bytes of fields.
 *  - Normal object header on 64-bit HotSpot (compressed class pointers): 12 bytes -> 24 bytes per object after 8-byte alignment.
 *  - With -XX:+UseCompactObjectHeaders (JEP 519, a product flag in JDK 25): 8-byte header -> 16 bytes per object.
 * So the expected saving for this shape is about a third of the object memory.
 *
 * Run with the source launcher:
 *   java -Xms2g -Xmx2g ObjectHeapBenchmark.java [objectCount]
 *   java -Xms2g -Xmx2g -XX:+UseCompactObjectHeaders ObjectHeapBenchmark.java [objectCount]   (JDK 25 only)
 */
public class ObjectHeapBenchmark {

    record Point(int x, int y) { }

    public static void main(String[] args) throws Exception {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 10_000_000;
        boolean coh = ManagementFactory.getRuntimeMXBean().getInputArguments()
                .stream().anyMatch(a -> a.contains("+UseCompactObjectHeaders"));

        long before = usedAfterGc();
        Point[] points = new Point[count];
        for (int i = 0; i < count; i++) {
            points[i] = new Point(i, -i);
        }
        long after = usedAfterGc();

        long arrayBytes = 16L + 4L * count; // approx: array header + compressed references
        long retained = after - before;
        double bytesPerObject = (double) (retained - arrayBytes) / count;

        System.out.printf("Java %s | compact headers: %s | %,d objects%n", Runtime.version(), coh, count);
        System.out.printf("Retained heap: %,.1f MB (array of references ~%,.1f MB)%n",
                retained / 1_048_576.0, arrayBytes / 1_048_576.0);
        System.out.printf("Approx bytes per Point: %.1f%n", bytesPerObject);
        System.out.printf("RESULT,%s,%s,%d,%d,%.1f%n",
                Runtime.version().feature(), coh ? "compact-headers" : "default", count, retained, bytesPerObject);

        // Keep the array reachable until after the measurement.
        if (points[count - 1].x() == Integer.MIN_VALUE) System.out.println();
    }

    private static long usedAfterGc() throws InterruptedException {
        MemoryMXBean mem = ManagementFactory.getMemoryMXBean();
        for (int i = 0; i < 4; i++) {
            System.gc();
            Thread.sleep(200);
        }
        return mem.getHeapMemoryUsage().getUsed();
    }
}
