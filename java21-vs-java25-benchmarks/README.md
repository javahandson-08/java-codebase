# Java 21 vs Java 25 benchmarks

Runnable benchmarks behind the article [Java 21 vs Java 25: What Changed Between the LTS Releases](https://javahandson.com/java-25-vs-java-21-key-differences/).

The same code runs on JDK 21 and JDK 25 on one machine, and the script reports the difference.

| Benchmark | Code | What it shows | JEPs |
|---|---|---|---|
| Virtual thread pinning | `benchmarks/pinning/PinningBenchmark.java` | 5,000 virtual threads each block 20 ms inside `synchronized`, with `ReentrantLock` as a control. Java 21 pins the carrier thread; Java 25 doesn't. | [491](https://openjdk.org/jeps/491) |
| Heap per object | `benchmarks/heap/ObjectHeapBenchmark.java` | Heap retained by 10 million `record Point(int x, int y)` objects on Java 21, Java 25, and Java 25 with `-XX:+UseCompactObjectHeaders`. | [519](https://openjdk.org/jeps/519) |
| Spring Boot startup | `benchmarks/startup/` (Spring Boot 4.2 web app) | Process start until the context is ready: Java 21, Java 21 + AppCDS, Java 25, Java 25 + AOT cache. The same jar is used every time (compiled with `--release 21`). | [483](https://openjdk.org/jeps/483), [514](https://openjdk.org/jeps/514), [515](https://openjdk.org/jeps/515) |
| Upgrade checks | `benchmarks/upgrade-check/UpgradeBreakers.java` + `jdeps` | `sun.misc.Unsafe` memory-access warnings, the permanently disabled Security Manager, and JDK-internal API use in dependencies. | [471](https://openjdk.org/jeps/471), [498](https://openjdk.org/jeps/498), [486](https://openjdk.org/jeps/486) |

Results from one run are in [RESULTS.md](RESULTS.md).

## Requirements
- JDK 21 and JDK 25
- Maven 3.9+ on the PATH, for the Spring Boot app
- Windows PowerShell 5.1 or PowerShell 7, for the run script. The benchmarks are plain Java, so you can also run them by hand on any OS (see below).

The script finds both JDKs automatically. It looks for a JDK whose `release` file says 21 or 25 under `C:\Program Files\Java`, Eclipse Adoptium, Microsoft, Amazon Corretto, Zulu, BellSoft, and `~\.jdks`. To use other locations, set `$JDK21_HOME` and `$JDK25_HOME` in `config.ps1`.

## Run everything
```powershell
powershell -ExecutionPolicy Bypass -File .\run-all.ps1
```
- A full run takes about 5-8 minutes.
- To run one benchmark: `.\run-all.ps1 -Only pinning` (or `heap`, `startup`, `upgrade`). You can list several, and add `-SkipBuild` to reuse the built jar.
- Run counts, task counts and heap size are set in `config.ps1`.

Each run writes `results/<timestamp>/`:
- `summary.md`: result tables, the test environment, and the upgrade-check output
- `pinning.csv`, `heap.csv`, `startup.csv`: raw numbers
- `*.log`: the full output of every JVM run

## Run by hand (any OS)
The single-file benchmarks need no build. They use the source launcher:
```bash
java PinningBenchmark.java 5000 20 3          # tasks, sleep ms, rounds
java -Xms2g -Xmx2g ObjectHeapBenchmark.java 10000000
java -Xms2g -Xmx2g -XX:+UseCompactObjectHeaders ObjectHeapBenchmark.java 10000000   # JDK 25
java UpgradeBreakers.java
```

Spring Boot startup with the AOT cache (JDK 25):
```bash
cd benchmarks/startup && mvn -q package
java -Djarmode=tools -jar target/startup-bench.jar extract --destination target/extracted
cd target/extracted
java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar startup-bench.jar   # training run
java -XX:AOTCache=app.aot -Dspring.context.exit=onRefresh -jar startup-bench.jar         # measured run
```

## For fair numbers
- Plug in the laptop and use the highest-performance power mode.
- Close heavy background apps.
- Run the suite twice and use the second run, so the disk cache is warm.

## Caveats
- **Startup** is whole-process wall-clock time with `-Dspring.context.exit=onRefresh`, which stops the app once its context has refreshed. It is a fair A/B comparison on one machine, not a production benchmark.
- **AppCDS on Java 21** is included because it was Java 21's best startup option. Comparing Java 25 + AOT cache against plain Java 21 alone would overstate the gain.
- **Heap**: bytes per object is approximate. The array of references is subtracted, and the GC is asked to run before each measurement.
- **Pinning**: the Java 21 number scales with core count, roughly `tasks / cores x sleep`.
- **CDS/AOT archives** (`*.jsa`, `*.aot`) are written read-only by the JVM. The script clears that flag before cleaning.
