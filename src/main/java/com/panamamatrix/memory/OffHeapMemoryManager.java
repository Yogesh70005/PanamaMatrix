
package com.panamamatrix.memory;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.HashSet;
import java.util.Set;

public final class OffHeapMemoryManager implements AutoCloseable {

    private final Set<MemoryBlock> memoryBlocks = new HashSet<>();
    private boolean closed;

    public synchronized MemoryBlock allocate(long size) {
        ensureOpen();

        if (size <= 0) {
            throw new IllegalArgumentException(
                    "Memory size must be greater than zero"
            );
        }

        Arena blockArena = Arena.ofShared();

        try {
            MemorySegment segment = blockArena.allocate(size);
            MemoryBlock block = new MemoryBlock(blockArena, segment);
            memoryBlocks.add(block);
            return block;

        } catch (RuntimeException | Error exception) {
            try {
                blockArena.close();
            } catch (RuntimeException | Error closeException) {
                exception.addSuppressed(closeException);
            }
            throw exception;
        }
    }

    public synchronized void release(MemoryBlock block) {
        ensureOpen();

        if (block == null) {
            throw new IllegalArgumentException(
                    "Memory block cannot be null"
            );
        }

        if (!memoryBlocks.remove(block)) {
            throw new IllegalArgumentException(
                    "Memory block is not managed by this manager"
            );
        }

        block.close();
    }

    public synchronized int getActiveBlockCount() {
        memoryBlocks.removeIf(block -> !block.isAlive());
        return memoryBlocks.size();
    }

    public synchronized boolean isOpen() {
        return !closed;
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }

        closed = true;

        RuntimeException failure = null;

        for (MemoryBlock block : memoryBlocks) {
            try {
                block.close();
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = new IllegalStateException(
                            "One or more memory blocks could not be released"
                    );
                }
                failure.addSuppressed(exception);
            }
        }

        memoryBlocks.clear();

        if (failure != null) {
            throw failure;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException(
                    "Off-heap memory manager is already closed"
            );
        }
    }
}
