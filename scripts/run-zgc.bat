@echo off
setlocal
cd /d "%~dp0.."

call mvn -q -DskipTests package
if errorlevel 1 exit /b 1
echo Benchmark jar ready: target\benchmarks.jar

rem JDK 24+ enables generational ZGC by default; -XX:+ZGenerational was removed.
echo Starting JMH workload with ZGC and JFR...
java --add-modules jdk.incubator.vector --enable-native-access=ALL-UNNAMED -XX:+UseZGC -Xlog:gc* "-XX:StartFlightRecording=filename=target/panamamatrix-zgc.jfr,dumponexit=true" -jar target/benchmarks.jar ".*SimdComparisonBenchmark.*" -f 0 -wi 2 -i 3 -w 1s -r 1s
echo JMH exit code: %errorlevel%
exit /b %errorlevel%
