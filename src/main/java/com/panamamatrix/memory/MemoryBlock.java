
package com.panamamatrix.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Objects;

/**
 * Represents an independently manageable off-heap memory block.
 */
public final class MemoryBlock implements AutoCloseable {

    private final Arena arena;
    private final MemorySegment segment;

    MemoryBlock(Arena arena, MemorySegment segment) {
        this.arena = Objects.requireNonNull(arena, "Arena cannot be null");
        this.segment = Objects.requireNonNull(segment, "Memory segment cannot be null");
    }

    public long size() {
        return segment.byteSize();
    }

    public boolean isAlive() {
        return arena.scope().isAlive();
    }

    public synchronized byte getByte(long offset) {
        checkBounds(offset, Byte.BYTES);
        return segment.get(ValueLayout.JAVA_BYTE, offset);
    }

    public synchronized void putByte(long offset, byte value) {
        checkBounds(offset, Byte.BYTES);
        segment.set(ValueLayout.JAVA_BYTE, offset, value);
    }

    public synchronized int getInt(long offset) {
        checkBounds(offset, Integer.BYTES);
        return segment.get(ValueLayout.JAVA_INT, offset);
    }

    public synchronized void putInt(long offset, int value) {
        checkBounds(offset, Integer.BYTES);
        segment.set(ValueLayout.JAVA_INT, offset, value);
    }

    public synchronized double getDouble(long offset) {
        checkBounds(offset, Double.BYTES);
        return segment.get(ValueLayout.JAVA_DOUBLE, offset);
    }

    public synchronized void putDouble(long offset, double value) {
        checkBounds(offset, Double.BYTES);
        segment.set(ValueLayout.JAVA_DOUBLE, offset, value);
    }

    private void checkBounds(long offset, long bytes) {
        if (!isAlive()) {
            throw new IllegalStateException("Memory block has already been released");
        }

        if (offset < 0 || offset > segment.byteSize() - bytes) {
            throw new IndexOutOfBoundsException(
                    "Invalid memory access: offset=" + offset
            );
        }
    }

    @Override
    public synchronized void close() {
        if (isAlive()) {
            arena.close();
        }
    }
}
