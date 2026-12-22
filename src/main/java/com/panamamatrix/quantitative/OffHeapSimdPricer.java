package com.panamamatrix.quantitative;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteOrder;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

public final class OffHeapSimdPricer {

    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_256;
    private static final ByteOrder NATIVE_ORDER = ByteOrder.nativeOrder();

    private OffHeapSimdPricer() {
    }

    public static double priceCallPayoffs(
            MemorySegment underlyingPrices,
            MemorySegment strikePrices,
            MemorySegment payoffs,
            int contractCount) {
        if (underlyingPrices == null || strikePrices == null || payoffs == null) {
            throw new IllegalArgumentException("Memory segments cannot be null");
        }
        if (contractCount < 0) {
            throw new IllegalArgumentException("Contract count cannot be negative");
        }

        long requiredBytes = (long) contractCount * Float.BYTES;
        if (underlyingPrices.byteSize() < requiredBytes
                || strikePrices.byteSize() < requiredBytes
                || payoffs.byteSize() < requiredBytes) {
            throw new IllegalArgumentException(
                    "Memory segments are smaller than the contract count requires");
        }

        int vectorBound = SPECIES.loopBound(contractCount);
        FloatVector zero = FloatVector.zero(SPECIES);
        double total = 0.0;
        for (int i = 0; i < vectorBound; i += SPECIES.length()) {
            long byteOffset = (long) i * Float.BYTES;
            FloatVector underlying = FloatVector.fromMemorySegment(
                    SPECIES, underlyingPrices, byteOffset, NATIVE_ORDER);
            FloatVector strike = FloatVector.fromMemorySegment(
                    SPECIES, strikePrices, byteOffset, NATIVE_ORDER);
            FloatVector payoff = underlying.sub(strike)
                    .lanewise(VectorOperators.MAX, zero);
            payoff.intoMemorySegment(payoffs, byteOffset, NATIVE_ORDER);
            total += payoff.reduceLanes(VectorOperators.ADD);
        }

        for (int i = vectorBound; i < contractCount; i++) {
            long byteOffset = (long) i * Float.BYTES;
            float payoff = Math.max(
                    underlyingPrices.get(ValueLayout.JAVA_FLOAT, byteOffset)
                            - strikePrices.get(ValueLayout.JAVA_FLOAT, byteOffset),
                    0.0f);
            payoffs.set(ValueLayout.JAVA_FLOAT, byteOffset, payoff);
            total += payoff;
        }
        return total;
    }
}
