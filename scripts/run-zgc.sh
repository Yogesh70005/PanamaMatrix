#!/usr/bin/env sh
set -eu

cd "$(dirname "$0")/.."
mvn -q -DskipTests package

java \
  --add-modules jdk.incubator.vector \
  --enable-native-access=ALL-UNNAMED \
  -XX:+UseZGC \
  -Xlog:gc* \
  -XX:StartFlightRecording=filename=target/panamamatrix-zgc.jfr,dumponexit=true \
  -jar target/benchmarks.jar \
  '.*SimdComparisonBenchmark.*' \
  -f 0 -wi 2 -i 3 -w 1s -r 1s
