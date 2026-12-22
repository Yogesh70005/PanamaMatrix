package com.panamamatrix.ingestion;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public final class OffHeapTickBuffer implements AutoCloseable {

    private static final long RECORD_BYTES = 32;
    private static final long TIMESTAMP_OFFSET = 0;
    private static final long INSTRUMENT_ID_OFFSET = 8;
    private static final long BID_OFFSET = 16;
    private static final long ASK_OFFSET = 24;

    private final Arena arena;
    private final MemorySegment segment;
    private final int capacity;

    public OffHeapTickBuffer(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero");
        }

        Arena allocatedArena = Arena.ofShared();
        try {
            this.segment = allocatedArena.allocate((long) capacity * RECORD_BYTES,
                    Long.BYTES);
        } catch (RuntimeException | Error failure) {
            try {
                allocatedArena.close();
            } catch (RuntimeException | Error closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
        this.arena = allocatedArena;
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public void write(int index, long timestamp, int instrumentId, double bid, double ask) {
        long offset = recordOffset(index);
        segment.set(ValueLayout.JAVA_LONG, offset + TIMESTAMP_OFFSET, timestamp);
        segment.set(ValueLayout.JAVA_INT, offset + INSTRUMENT_ID_OFFSET, instrumentId);
        segment.set(ValueLayout.JAVA_DOUBLE, offset + BID_OFFSET, bid);
        segment.set(ValueLayout.JAVA_DOUBLE, offset + ASK_OFFSET, ask);
    }

    public long timestampAt(int index) {
        return segment.get(ValueLayout.JAVA_LONG, recordOffset(index) + TIMESTAMP_OFFSET);
    }

    public int instrumentIdAt(int index) {
        return segment.get(ValueLayout.JAVA_INT, recordOffset(index) + INSTRUMENT_ID_OFFSET);
    }

    public double bidAt(int index) {
        return segment.get(ValueLayout.JAVA_DOUBLE, recordOffset(index) + BID_OFFSET);
    }

    public double askAt(int index) {
        return segment.get(ValueLayout.JAVA_DOUBLE, recordOffset(index) + ASK_OFFSET);
    }

    private long recordOffset(int index) {
        if (!arena.scope().isAlive()) {
            throw new IllegalStateException("Tick buffer has been closed");
        }
        if (index < 0 || index >= capacity) {
            throw new IndexOutOfBoundsException("Invalid tick index: " + index);
        }
        return (long) index * RECORD_BYTES;
    }

    @Override
    public void close() {
        if (arena.scope().isAlive()) {
            arena.close();
        }
    }
}
