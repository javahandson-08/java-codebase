# Results: one run, 30 Nov 2026

**Machine:** Windows 11, Intel Core i7-10750H (6 cores / 12 threads), 16 GB RAM, plugged in, best-performance power mode.
**JDKs:** Oracle JDK 21.0.12.1 (build 21.0.12.1+1-LTS-4) and Oracle JDK 25.0.4 (build 25.0.4+7-LTS-189).
**Method:** numbers come from the second of two full runs of `run-all.ps1` with the default `config.ps1`. Each figure is a median.

## Virtual thread pinning (JEP 491)
5,000 virtual threads; each sleeps 20 ms while holding its own lock.

| Lock type | Java 21 | Java 25 |
|---|---|---|
| `synchronized` | 12,985 ms | 29 ms |
| `ReentrantLock` | 42 ms | 25 ms |

On Java 21, a virtual thread blocked inside `synchronized` pins its carrier, so only 12 tasks (the number of hardware threads) can sleep at a time. On Java 25 they all sleep in parallel.

## Heap: compact object headers (JEP 519)
Heap retained by 10,000,000 `record Point(int x, int y)` objects, with `-Xms2g -Xmx2g -XX:+UseG1GC`.

| JVM | Retained heap | Bytes per object |
|---|---|---|
| Java 21 | 267.9 MB | 24.1 |
| Java 25 (default) | 268.0 MB | 24.1 |
| Java 25 + `-XX:+UseCompactObjectHeaders` | 191.6 MB | 16.1 |

Compact headers save 8 bytes per object here, which is 28.5% less heap.

## Spring Boot 4.2 startup (JEPs 483, 514, 515)
10 runs per variant, whole-process time until the context is ready.

| JVM | Median | Fastest | Slowest | vs Java 21 |
|---|---|---|---|---|
| Java 21 | 1,756 ms | 1,675 ms | 2,050 ms | — |
| Java 21 + AppCDS | 1,141 ms | 1,108 ms | 1,243 ms | −35.0% |
| Java 25 | 1,700 ms | 1,656 ms | 1,806 ms | −3.2% |
| Java 25 + AOT cache | 906 ms | 892 ms | 935 ms | −48.4% |

Plain Java 25 is only slightly faster than Java 21. The AOT cache nearly halves startup, and it beats Java 21's AppCDS by about 20%.

## Upgrade checks
- **`sun.misc.Unsafe::allocateMemory`:** silent on Java 21. On Java 25 it prints `WARNING: A terminally deprecated method in sun.misc.Unsafe has been called` (JEP 498).
- **`System.setSecurityManager`:** on Java 21 it throws by default, but works with `-Djava.security.manager=allow`. On Java 25 it always throws `UnsupportedOperationException: Setting a Security Manager is not supported`, and with `-Djava.security.manager=allow` the JVM refuses to start (JEP 486).
- **`jdeps --jdk-internals` on the Spring Boot app:** flags `sun.misc.Unsafe` use in Spring Core 7.1 (its bundled Objenesis), yet the app printed no warnings on Java 25. jdeps lists *possible* use; the runtime warning appears only when a deprecated memory-access method is actually called.
