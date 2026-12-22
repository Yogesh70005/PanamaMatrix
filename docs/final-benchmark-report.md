# Final test and benchmark report

**Date:** 2026-12-22
**Environment:** Temurin OpenJDK 24.0.2, Windows 11 x64, Maven 3.9.11
**Benchmark:** JMH 1.37, one thread, one fork, 5 x 1 s warmup, 10 x 1 s
measurement, `Mode.AverageTime`

## Test results

`mvn clean verify` completed successfully:

| Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| Core pricing engine | 3 | 0 | 0 | 0 |
| Off-heap manager | 16 | 0 | 0 | 0 |
| Confined Arena lifecycle and heap check | 2 | 0 | 0 | 0 |
| SIMD accuracy (100,003 values) | 1 | 0 | 0 | 0 |
| Panama C interop | 1 | 0 | 0 | 0 |
| Tick ingestion allocation check | 1 | 0 | 0 | 0 |
| Black-Scholes Greeks validation | 1 | 0 | 0 | 0 |
| **Total** | **25** | **0** | **0** | **0** |

The direct Arena test observed `scope().isAlive()` become false after close,
and subsequent segment access threw `IllegalStateException`. The native
allocation heap check passed. The tick test measured zero thread-allocated
bytes for 10,000 warmed writes.

## Scalar versus SIMD latency

| JMH benchmark | Average time / 100,000 contracts | 99.9% error |
|---|---:|---:|
| Scalar Java array pricing | 45.441 µs | ±0.320 µs |
| Off-heap Panama + 256-bit SIMD | 23.607 µs | ±0.709 µs |

Observed ratio: **1.93x** in favor of the off-heap SIMD method on this run.
This result does **not** meet the requested 4x–8x target. The target is not a
portable guarantee; the observed value depends on CPU, JVM, vector lowering,
and workload. The measurement compares array scalar reads/writes with direct
native-segment vector reads/writes, and should be rerun on the deployment
hardware before drawing production conclusions.

Reproduce the measurement with:

```powershell
mvn -DskipTests package
java --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED `
  -jar target/benchmarks.jar '.*SimdComparisonBenchmark.*' `
  -wi 5 -i 10 -w 1s -r 1s -f 1 `
  -jvmArgs '--add-modules=jdk.incubator.vector --enable-native-access=ALL-UNNAMED'
```

## ZGC and JFR

`scripts/run-zgc.bat` and `scripts/run-zgc.sh` launch the same benchmark
workload with ZGC, GC logging (`-Xlog:gc*`), and a JFR recording at
`target/panamamatrix-zgc.jfr`. On JDK 24, generational ZGC is the default and
`-XX:+ZGenerational` has been removed. The verified 10-second recording
contained no garbage-collection or GC-pause events. No sub-millisecond
GC-pause claim is made: the run had no pause to measure and cannot establish a
pause-time bound.
