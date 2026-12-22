
package com.panamamatrix.memory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OffHeapMemoryManagerTest {

    @Test
    void shouldAllocateMemorySuccessfully() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            MemoryBlock block = manager.allocate(32);

            assertEquals(32, block.size());
            assertTrue(block.isAlive());
            assertTrue(manager.isOpen());
        }
    }

    @Test
    void shouldReadAndWriteMemoryValues() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            MemoryBlock block = manager.allocate(32);

            block.putByte(0, (byte) 10);
            block.putInt(4, 100);
            block.putDouble(8, 99.99);

            assertEquals(10, block.getByte(0));
            assertEquals(100, block.getInt(4));
            assertEquals(99.99, block.getDouble(8), 0.0001);
        }
    }

    @Test
    void shouldRejectInvalidAllocationSizes() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            assertThrows(IllegalArgumentException.class,
                    () -> manager.allocate(0));

            assertThrows(IllegalArgumentException.class,
                    () -> manager.allocate(-10));
        }
    }

    @Test
    void shouldRejectOutOfBoundsAccess() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            MemoryBlock block = manager.allocate(16);

            assertThrows(IndexOutOfBoundsException.class,
                    () -> block.getInt(14));

            assertThrows(IndexOutOfBoundsException.class,
                    () -> block.putByte(-1, (byte) 1));
        }
    }

    @Test
    void shouldReleaseMemoryWhenManagerCloses() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock block = manager.allocate(16);

        manager.close();

        assertFalse(manager.isOpen());
        assertFalse(block.isAlive());

        assertThrows(IllegalStateException.class,
                () -> block.getInt(0));
        assertThrows(IllegalStateException.class,
                manager::getActiveBlockCount);
    }

    @Test
    void shouldRejectAllocationAfterClose() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        manager.close();

        assertThrows(IllegalStateException.class,
                () -> manager.allocate(16));
    }

    @Test
    void shouldAllowMultipleCloseCalls() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();

        assertDoesNotThrow(() -> {
            manager.close();
            manager.close();
        });
    }

    @Test
    void shouldReleaseIndividualMemoryBlock() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock block = manager.allocate(32);

        assertEquals(1, manager.getActiveBlockCount());

        manager.release(block);

        assertFalse(block.isAlive());
        assertEquals(0, manager.getActiveBlockCount());
        assertThrows(
                IllegalArgumentException.class,
                () -> manager.release(block)
        );

        manager.close();
    }

    @Test
    void shouldAllowDirectMemoryBlockClose() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock block = manager.allocate(16);

        block.close();

        assertFalse(block.isAlive());
        assertThrows(
                IllegalArgumentException.class,
                () -> manager.release(block)
        );
        assertEquals(0, manager.getActiveBlockCount());
        assertDoesNotThrow(block::close);

        manager.close();
    }

    @Test
    void shouldRejectAccessAfterIndividualRelease() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock block = manager.allocate(16);

        manager.release(block);

        assertThrows(
                IllegalStateException.class,
                () -> block.getByte(0)
        );

        assertThrows(
                IllegalStateException.class,
                () -> block.putInt(0, 100)
        );

        manager.close();
    }

    @Test
    void shouldRejectReleasingUnmanagedBlock() {
        OffHeapMemoryManager firstManager = new OffHeapMemoryManager();
        OffHeapMemoryManager secondManager = new OffHeapMemoryManager();

        MemoryBlock block = firstManager.allocate(16);

        assertThrows(
                IllegalArgumentException.class,
                () -> secondManager.release(block)
        );

        assertEquals(1, firstManager.getActiveBlockCount());

        firstManager.close();
        secondManager.close();
    }

    @Test
    void shouldRejectNullMemoryBlockRelease() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();

        assertThrows(
                IllegalArgumentException.class,
                () -> manager.release(null)
        );

        manager.close();
    }

    @Test
    void shouldRejectReleaseAfterManagerClose() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock block = manager.allocate(16);

        manager.close();

        assertFalse(block.isAlive());

        assertThrows(
                IllegalStateException.class,
                () -> manager.release(block)
        );
    }

    @Test
    void shouldTrackMultipleIndependentMemoryBlocks() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            MemoryBlock first = manager.allocate(16);
            MemoryBlock second = manager.allocate(32);

            assertEquals(2, manager.getActiveBlockCount());
            assertTrue(first.isAlive());
            assertTrue(second.isAlive());

            manager.release(first);

            assertFalse(first.isAlive());
            assertTrue(second.isAlive());
            assertEquals(1, manager.getActiveBlockCount());
        }
    }

    @Test
    void shouldRemoveDirectlyClosedBlockFromActiveCount() {
        try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
            MemoryBlock block = manager.allocate(16);

            block.close();
            block.close();

            assertFalse(block.isAlive());
            assertEquals(0, manager.getActiveBlockCount());
        }
    }

    @Test
    void shouldCleanUpRemainingBlocksWhenManagerCloses() {
        OffHeapMemoryManager manager = new OffHeapMemoryManager();
        MemoryBlock first = manager.allocate(16);
        MemoryBlock second = manager.allocate(32);

        manager.close();

        assertFalse(first.isAlive());
        assertFalse(second.isAlive());
        assertFalse(manager.isOpen());
    }
}
