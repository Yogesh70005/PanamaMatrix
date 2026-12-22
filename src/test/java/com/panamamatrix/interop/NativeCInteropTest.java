package com.panamamatrix.interop;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class NativeCInteropTest {

    @Test
    void nativeMemcpyCopiesBetweenLiveOffHeapSegments() throws Throwable {
        try (Arena arena = Arena.ofConfined()) {
            SymbolLookup cRuntime = SymbolLookup.libraryLookup(cRuntimeLibrary(), arena);
            MemorySegment memcpyAddress = cRuntime.find("memcpy")
                    .orElseThrow(() -> new UnsatisfiedLinkError(
                            "C runtime does not export memcpy"));

            MethodHandle memcpy = Linker.nativeLinker().downcallHandle(
                    memcpyAddress,
                    FunctionDescriptor.of(
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.ADDRESS,
                            ValueLayout.JAVA_LONG));

            MemorySegment source = arena.allocate(ValueLayout.JAVA_LONG);
            MemorySegment destination = arena.allocate(ValueLayout.JAVA_LONG);
            long expected = 0x1020304050607080L;
            source.set(ValueLayout.JAVA_LONG, 0, expected);

            MemorySegment returned = (MemorySegment) memcpy.invokeExact(
                    destination, source, (long) Long.BYTES);

            assertNotNull(returned);
            assertEquals(expected, destination.get(ValueLayout.JAVA_LONG, 0));
            assertEquals(destination.address(), returned.address());
        }
    }

    private static String cRuntimeLibrary() {
        String operatingSystem = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        if (operatingSystem.startsWith("windows")) {
            return "msvcrt.dll";
        }
        if (operatingSystem.startsWith("mac")) {
            return "/usr/lib/libSystem.B.dylib";
        }
        if (operatingSystem.startsWith("linux")) {
            return "libc.so.6";
        }
        throw new UnsupportedOperationException(
                "No C runtime library configured for " + operatingSystem);
    }
}
