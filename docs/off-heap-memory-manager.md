# Off-Heap Memory Manager

The `com.panamamatrix.memory` package provides bounded, manually managed memory
using the finalized Java 24 Foreign Function & Memory (FFM) API.

## Components

- `OffHeapMemoryManager` allocates and tracks `MemoryBlock` instances.
- Each block owns a shared `Arena` and its `MemorySegment`, so blocks can be
  released independently.
- `MemoryBlock` exposes byte-offset accessors for `byte`, `int`, and `double`
  values. `size()` reports the allocation size in bytes.

Off-heap allocations are outside the garbage-collected Java heap, but still
consume system memory. Large allocations may fail when native memory is
unavailable.

## Lifecycle and safety

Allocate with a positive byte size. The manager rejects allocation after close,
and each access checks that the complete value is within the segment bounds.
Accessing a released block throws `IllegalStateException`; invalid offsets throw
`IndexOutOfBoundsException`.

Call `release(block)` to close one block. The manager rejects null, unmanaged,
and already released blocks. Calling `block.close()` directly is supported;
closed blocks are removed from the manager's active count when it is queried.
Closing the manager releases all remaining blocks. Both block and manager close
operations are idempotent.

The manager synchronizes allocation, release, count, and close operations.
All `MemoryBlock` read, write, and close operations are synchronized, so a read
or write cannot overlap with closing the same block. The same block remains
safe to share across threads while it is alive. `OffHeapMemoryManager`
operations are also synchronized. Callers should still assign a clear owner for
each allocation and avoid application-level concurrent logic outside the
memory API.

## Example

```java
import com.panamamatrix.memory.MemoryBlock;
import com.panamamatrix.memory.OffHeapMemoryManager;

try (OffHeapMemoryManager manager = new OffHeapMemoryManager()) {
    MemoryBlock block = manager.allocate(Double.BYTES);
    block.putDouble(0, 12.5);
    double value = block.getDouble(0);
    manager.release(block);
}
```

Use try-with-resources for the manager so every block that remains active is
released even if the calling code exits exceptionally.

## Build and tests

Use JDK 24 and run from the project root:

```powershell
mvn clean test
mvn clean verify
```

The project uses JUnit 5 and the finalized FFM API; Java preview flags are not
required. Maven passes `--add-modules jdk.incubator.vector` to the compiler and
starts Surefire with `--add-modules jdk.incubator.vector`,
`--enable-native-access=ALL-UNNAMED`, and `-XX:+UseZGC`.

JDK 24 makes ZGC generational by default and no longer accepts
`-XX:+ZGenerational`. The profiling scripts account for this difference.
