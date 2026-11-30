# ---------------------------------------------------------------------------
# Benchmark settings. Edit the JDK paths if auto-detection picks the wrong one.
# ---------------------------------------------------------------------------

# Leave empty to auto-detect (searches C:\Program Files\Java, Eclipse Adoptium,
# Microsoft, Amazon Corretto, Zulu and ~\.jdks for a JDK whose release file says 21 / 25).
$JDK21_HOME = ""
$JDK25_HOME = ""

# Startup benchmark: measured runs per variant (after 1 discarded warm-up run).
$STARTUP_RUNS = 10
# Also measure Java 21 with AppCDS (its best pre-AOT option) so the comparison is fair.
$INCLUDE_JDK21_CDS = $true

# Virtual thread pinning benchmark.
$PINNING_TASKS    = 5000
$PINNING_SLEEP_MS = 20
$PINNING_ROUNDS   = 3

# Heap benchmark: number of small objects to allocate, and how many repeats per variant.
$HEAP_OBJECTS = 10000000
$HEAP_REPEATS = 3
$HEAP_XMX     = "2g"
