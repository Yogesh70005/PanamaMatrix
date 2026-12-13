
package com.panamamatrix.memory;

import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Objects;

/**
 * Represents a safely accessible block of off-heap memory.
 */
public final class MemoryBlock {

    private final MemorySegment segment;

    MemoryBlock(MemorySegment segment) {
        this.segment = Objects.requireNonNull(
                segment, "Memory segment cannot be null"
        );
    }

    /**
     * Returns the allocated memory size in bytes.
     */
    public long size() {
        return segment.byteSize();
    }

    /**
     * Checks whether the underlying memory is still alive.
     */
    public boolean isAlive() {
        return segment.scope().isAlive();
    }

    public byte getByte(long offset) {
        checkBounds(offset, Byte.BYTES);
        return segment.get(ValueLayout.JAVA_BYTE, offset);
    }

    public void putByte(long offset, byte value) {
        checkBounds(offset, Byte.BYTES);
        segment.set(ValueLayout.JAVA_BYTE, offset, value);
    }

    public int getInt(long offset) {
        checkBounds(offset, Integer.BYTES);
        return segment.get(ValueLayout.JAVA_INT, offset);
    }

    public void putInt(long offset, int value) {
        checkBounds(offset, Integer.BYTES);
        segment.set(ValueLayout.JAVA_INT, offset, value);
    }

    public double getDouble(long offset) {
        checkBounds(offset, Double.BYTES);
        return segment.get(ValueLayout.JAVA_DOUBLE, offset);
    }

    public void putDouble(long offset, double value) {
        checkBounds(offset, Double.BYTES);
        segment.set(ValueLayout.JAVA_DOUBLE, offset, value);
    }

    private void checkBounds(long offset, long bytes) {
        if (offset < 0 || offset > segment.byteSize() - bytes) {
            throw new IndexOutOfBoundsException(
                    "Invalid memory access: offset=" + offset
            );
        }
    }
}
