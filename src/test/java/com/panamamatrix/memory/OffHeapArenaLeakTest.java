package com.panamamatrix.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OffHeapArenaLeakTest {

    @Test
    void confinedArenaProvidesAlignedBoundsCheckedMemoryAndInvalidatesOnClose() {
        MemorySegment segment;
        try (Arena arena = Arena.ofConfined()) {
            segment = arena.allocate(32, Long.BYTES);

            assertEquals(0, segment.address() % Long.BYTES);
            segment.set(ValueLayout.JAVA_LONG, 8, 0x1020304050607080L);
            assertEquals(0x1020304050607080L,
                    segment.get(ValueLayout.JAVA_LONG, 8));
            assertThrows(IndexOutOfBoundsException.class,
                    () -> segment.get(ValueLayout.JAVA_LONG, 32));
            assertTrue(segment.scope().isAlive());
        }

        assertFalse(segment.scope().isAlive());
        assertThrows(IllegalStateException.class,
                () -> segment.get(ValueLayout.JAVA_LONG, 8));
    }

    @Test
    void largeNativeAllocationDoesNotBecomeAComparableHeapAllocation() {
        long allocationSize = 16L * 1024 * 1024;
        MemorySegment segment;
        try (Arena arena = Arena.ofConfined()) {
            long heapBefore = usedHeapBytes();
            segment = arena.allocate(allocationSize);
            segment.set(ValueLayout.JAVA_BYTE, allocationSize - 1, (byte) 1);
            long heapAfter = usedHeapBytes();

            assertTrue(heapAfter - heapBefore < allocationSize,
                    "Heap usage grew by " + (heapAfter - heapBefore)
                            + " bytes for a " + allocationSize + " byte native allocation");
        }
        assertFalse(segment.scope().isAlive());
    }

    private static long usedHeapBytes() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }
}
