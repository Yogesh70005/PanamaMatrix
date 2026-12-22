package com.panamamatrix.simd;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import com.panamamatrix.quantitative.OffHeapSimdPricer;
import jdk.incubator.vector.FloatVector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimdVectorAccuracyTest {

    private static final int CONTRACT_COUNT = 100_003;
    private static final float DELTA = 1.0e-4f;

    @Test
    void offHeapVectorCallPayoffsMatchScalarBaselineIncludingTail() {
        long segmentBytes = (long) CONTRACT_COUNT * Float.BYTES;
        long vectorAlignment = FloatVector.SPECIES_256.vectorByteSize();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment underlyingPrices = arena.allocate(segmentBytes, vectorAlignment);
            MemorySegment strikePrices = arena.allocate(segmentBytes, vectorAlignment);
            MemorySegment payoffs = arena.allocate(segmentBytes, vectorAlignment);
            double scalarTotal = 0.0;

            for (int i = 0; i < CONTRACT_COUNT; i++) {
                float underlying = 50.0f + (i % 10_000) * 0.01f;
                float strike = 75.0f + (i % 2_500) * 0.02f;
                underlyingPrices.setAtIndex(ValueLayout.JAVA_FLOAT, i, underlying);
                strikePrices.setAtIndex(ValueLayout.JAVA_FLOAT, i, strike);
                scalarTotal += Math.max(underlying - strike, 0.0f);
            }

            double vectorTotal = OffHeapSimdPricer.priceCallPayoffs(
                    underlyingPrices, strikePrices, payoffs, CONTRACT_COUNT);

            assertEquals(8, FloatVector.SPECIES_256.length());
            for (int i = 0; i < CONTRACT_COUNT; i++) {
                float underlying = underlyingPrices.getAtIndex(ValueLayout.JAVA_FLOAT, i);
                float strike = strikePrices.getAtIndex(ValueLayout.JAVA_FLOAT, i);
                float expected = Math.max(underlying - strike, 0.0f);
                assertEquals(expected, payoffs.getAtIndex(ValueLayout.JAVA_FLOAT, i), DELTA,
                        "Payoff mismatch at contract " + i);
            }
            assertEquals(scalarTotal, vectorTotal, 0.1);
        }
    }
}
