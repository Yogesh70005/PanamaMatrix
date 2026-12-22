# PanamaMatrix

PanamaMatrix is a Java pricing-engine project with bounded off-heap memory,
Black-Scholes call Greeks, and a SIMD call-payoff path. The current build is
configured for Java 24 and uses the finalized Foreign Function & Memory API
and the incubating Vector API.

## Requirements

- JDK 24 (the project compiles with `maven.compiler.release=24`)
- Maven 3.9+
- `jdk.incubator.vector` enabled at compile and test runtime
- Native access enabled for FFM/native interop tests

Java 21 cannot compile the finalized `java.lang.foreign` APIs used here. On
JDK 24, generational ZGC is enabled by `-XX:+UseZGC`; the separate
`-XX:+ZGenerational` option was removed in JDK 24.

## Build and test

```powershell
mvn clean test
mvn clean verify
```

Surefire automatically starts tests with:

```text
--add-modules jdk.incubator.vector
--enable-native-access=ALL-UNNAMED
-XX:+UseZGC
```

The compiler also receives `--add-modules jdk.incubator.vector`. The build
produces the runnable shaded JMH jar at `target/benchmarks.jar`.

## Run the SIMD benchmark

```powershell
mvn -DskipTests package
java --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED `
  -jar target/benchmarks.jar '.*SimdComparisonBenchmark.*' `
  -wi 5 -i 10 -w 1s -r 1s -f 1 `
  -jvmArgs '--add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED'
```

The benchmark compares an array-based scalar call-payoff loop with direct
off-heap `MemorySegment` loads/stores and `FloatVector.SPECIES_256`. Results are
host- and JVM-dependent; see [the final benchmark report](docs/final-benchmark-report.md)
for the measured run recorded during this work.

## ZGC and JFR profiling

On Windows, run `scripts\run-zgc.bat`; on a POSIX shell, run
`sh scripts/run-zgc.sh`. Both build the benchmark jar, run the same pricing
workload under ZGC, write GC logs to the console, and create
`target/panamamatrix-zgc.jfr`. JDK 24 and later use generational ZGC by default;
the scripts add `-XX:+ZGenerational` only on JDK versions where that option
exists.

## Architecture

- `com.panamamatrix.core`: pricing-engine contracts and model dispatch.
- `com.panamamatrix.memory`: independently owned FFM allocations with checked
  access and deterministic release.
- `com.panamamatrix.ingestion`: fixed-record off-heap market-tick buffer.
- `com.panamamatrix.quantitative`: off-heap SIMD call payoffs and batched
  Black-Scholes call Greeks.
- `com.panamamatrix.benchmark`: JMH scalar-versus-off-heap-SIMD workload.

The tick writer accepts primitive fields and stores fixed-size records directly
in native memory. Greek outputs are checked against scalar analytical
Black-Scholes formulas. Native interop tests resolve the platform C runtime's
`memcpy` and copy between live off-heap segments.
