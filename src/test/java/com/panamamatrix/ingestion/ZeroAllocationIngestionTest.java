package com.panamamatrix.ingestion;

import java.lang.management.ManagementFactory;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ZeroAllocationIngestionTest {

    private static final int TICK_COUNT = 10_000;

    @Test
    void warmedTickWritesUseOffHeapStorageWithoutPerWriteHeapAllocation() {
        java.lang.management.ThreadMXBean standardBean =
                ManagementFactory.getThreadMXBean();
        Assumptions.assumeTrue(standardBean instanceof com.sun.management.ThreadMXBean,
                "Per-thread allocation counters are unavailable");
        com.sun.management.ThreadMXBean allocationBean =
                (com.sun.management.ThreadMXBean) standardBean;
        Assumptions.assumeTrue(allocationBean.isThreadAllocatedMemorySupported(),
                "Per-thread allocation counters are unsupported");
        if (!allocationBean.isThreadAllocatedMemoryEnabled()) {
            allocationBean.setThreadAllocatedMemoryEnabled(true);
        }

        long threadId = Thread.currentThread().threadId();
        try (OffHeapTickBuffer buffer = new OffHeapTickBuffer(TICK_COUNT)) {
            for (int i = 0; i < TICK_COUNT; i++) {
                buffer.write(i, i, i % 128, 100.0 + i, 100.5 + i);
            }

            long allocatedBefore = allocationBean.getThreadAllocatedBytes(threadId);
            for (int i = 0; i < TICK_COUNT; i++) {
                buffer.write(i, i + 1L, i % 128, 101.0 + i, 101.5 + i);
            }
            long allocatedAfter = allocationBean.getThreadAllocatedBytes(threadId);

            assertEquals(0L, allocatedAfter - allocatedBefore,
                    "Warmed direct tick writes should allocate no Java heap bytes");
            assertEquals(TICK_COUNT, buffer.timestampAt(TICK_COUNT - 1));
            assertEquals((TICK_COUNT - 1) % 128,
                    buffer.instrumentIdAt(TICK_COUNT - 1));
            assertEquals(101.0 + TICK_COUNT - 1,
                    buffer.bidAt(TICK_COUNT - 1));
            assertEquals(101.5 + TICK_COUNT - 1,
                    buffer.askAt(TICK_COUNT - 1));
        }
    }
}
