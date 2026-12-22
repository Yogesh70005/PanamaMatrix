package com.panamamatrix.benchmark;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.concurrent.TimeUnit;

import com.panamamatrix.quantitative.OffHeapSimdPricer;
import jdk.incubator.vector.FloatVector;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Fork(1)
public class SimdComparisonBenchmark {

    private static final int CONTRACT_COUNT = 100_000;
    private static final int VECTOR_ALIGNMENT = FloatVector.SPECIES_256.vectorByteSize();

    private final float[] underlyingPrices = new float[CONTRACT_COUNT];
    private final float[] strikePrices = new float[CONTRACT_COUNT];
    private final float[] scalarPayoffs = new float[CONTRACT_COUNT];
    private Arena arena;
    private MemorySegment offHeapUnderlying;
    private MemorySegment offHeapStrikes;
    private MemorySegment offHeapPayoffs;

    @Setup(Level.Trial)
    public void setUp() {
        arena = Arena.ofConfined();
        long bytes = (long) CONTRACT_COUNT * Float.BYTES;
        offHeapUnderlying = arena.allocate(bytes, VECTOR_ALIGNMENT);
        offHeapStrikes = arena.allocate(bytes, VECTOR_ALIGNMENT);
        offHeapPayoffs = arena.allocate(bytes, VECTOR_ALIGNMENT);

        for (int i = 0; i < CONTRACT_COUNT; i++) {
            float underlying = 50.0f + (i % 10_000) * 0.01f;
            float strike = 75.0f + (i % 2_500) * 0.02f;
            underlyingPrices[i] = underlying;
            strikePrices[i] = strike;
            offHeapUnderlying.setAtIndex(ValueLayout.JAVA_FLOAT, i, underlying);
            offHeapStrikes.setAtIndex(ValueLayout.JAVA_FLOAT, i, strike);
        }
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        arena.close();
    }

    @Benchmark
    public double scalarArrayPricing() {
        double total = 0.0;
        for (int i = 0; i < CONTRACT_COUNT; i++) {
            float payoff = Math.max(underlyingPrices[i] - strikePrices[i], 0.0f);
            scalarPayoffs[i] = payoff;
            total += payoff;
        }
        return total;
    }

    @Benchmark
    public double offHeapVectorPricing() {
        return OffHeapSimdPricer.priceCallPayoffs(
                offHeapUnderlying, offHeapStrikes, offHeapPayoffs, CONTRACT_COUNT);
    }
}
