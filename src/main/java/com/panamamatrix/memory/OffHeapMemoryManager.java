
package com.panamamatrix.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;

/**
 * Manages off-heap memory allocation and lifecycle.
 *
 * All allocated memory is owned by this manager's Arena.
 */
public final class OffHeapMemoryManager implements AutoCloseable {

    private final Arena arena;
    private boolean closed;

    public OffHeapMemoryManager() {
        this.arena = Arena.ofShared();
        this.closed = false;
    }

    /**
     * Allocates an off-heap memory block.
     *
     * @param size allocation size in bytes
     * @return allocated MemoryBlock
     */
    public synchronized MemoryBlock allocate(long size) {
        ensureOpen();

        if (size <= 0) {
            throw new IllegalArgumentException(
                    "Memory size must be greater than zero"
            );
        }

        MemorySegment segment = arena.allocate(size);

        return new MemoryBlock(segment);
    }

    /**
     * Returns whether the manager is still open.
     */
    public synchronized boolean isOpen() {
        return !closed && arena.scope().isAlive();
    }

    /**
     * Releases all memory allocated by this manager.
     */
    @Override
    public synchronized void close() {
        if (!closed) {
            arena.close();
            closed = true;
        }
    }

    private void ensureOpen() {
        if (!isOpen()) {
            throw new IllegalStateException(
                    "Off-heap memory manager is already closed"
            );
        }
    }
}
