package top.nontage.jvmcontext;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class NativeFolderTest {

    @Test
    public void supportedPlatforms() {
        assertEquals("win32-x86-64", JvmContext.nativeFolder("Windows 11", "amd64"));
        assertEquals("linux-x86-64", JvmContext.nativeFolder("Linux", "amd64"));
        assertEquals("linux-x86-64", JvmContext.nativeFolder("Linux", "x86_64"));
        assertEquals("darwin-aarch64", JvmContext.nativeFolder("Mac OS X", "aarch64"));
    }

    @Test
    public void platformsWithoutANativeLibrary() {
        assertNull(JvmContext.nativeFolder("Mac OS X", "x86_64"), "Intel Macs: the bundled dylib is arm64 only");
        assertNull(JvmContext.nativeFolder("Linux", "aarch64"));
        assertNull(JvmContext.nativeFolder("Windows 11", "x86"));
        assertNull(JvmContext.nativeFolder("FreeBSD", "amd64"));
    }

    @Test
    public void everySupportedPlatformShipsItsLibrary() {
        assertEquals(true, JvmContext.class.getResource("/win32-x86-64/libJvmContext.dll") != null);
        assertEquals(true, JvmContext.class.getResource("/linux-x86-64/libJvmContext.so") != null);
        assertEquals(true, JvmContext.class.getResource("/darwin-aarch64/libJvmContext.dylib") != null);
    }
}
