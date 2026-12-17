package top.nontage.jvmcontext;

import java.lang.instrument.Instrumentation;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.jar.*;

public class JvmContext {
    private static Instrumentation instrumentation;
    private static boolean isNativeLoaded = false;
    private static final String PROP_KEY = "top.nontage.jvmcontext.inst";

    public static Instrumentation getInstrumentation() {
        if (instrumentation != null) return instrumentation;

        instrumentation = (Instrumentation) System.getProperties().get(PROP_KEY);
        if (instrumentation != null) {
            System.getProperties().remove(PROP_KEY);
            return instrumentation;
        }

        synchronized (JvmContext.class) {
            instrumentation = (Instrumentation) System.getProperties().get(PROP_KEY);
            if (instrumentation != null) {
                System.getProperties().remove(PROP_KEY);
                return instrumentation;
            }

            try {
                if (!isNativeLoaded) {
                    loadNativeLibrary();
                }

                File agentJar = createTemporaryAgentJar();
                try {
                    int result = forceLoadAgent(agentJar.getAbsolutePath());
                    if (result != 0) throw new RuntimeException("Native forceLoadAgent failed: " + result);

                    long start = System.currentTimeMillis();
                    while (System.currentTimeMillis() - start < 5000) {
                        instrumentation = (Instrumentation) System.getProperties().remove(PROP_KEY);
                        if (instrumentation != null) {
                            return instrumentation;
                        }
                        Thread.sleep(50);
                    }
                    throw new RuntimeException("Timeout waiting for Agent initialization.");
                } finally {
                    if (agentJar.exists()) {
                        agentJar.delete();
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to force load instrumentation", e);
            }
        }
    }

    private static File createTemporaryAgentJar() throws IOException {
        File tempJar = File.createTempFile("jvm_agent_proxy", ".jar");

        Manifest manifest = new Manifest();
        Attributes attrs = manifest.getMainAttributes();
        attrs.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        attrs.put(new Attributes.Name("Agent-Class"), AgentProxy.class.getName());
        attrs.put(new Attributes.Name("Can-Retransform-Classes"), "true");
        attrs.put(new Attributes.Name("Can-Redefine-Classes"), "true");

        try (FileOutputStream fos = new FileOutputStream(tempJar);
             JarOutputStream jos = new JarOutputStream(fos, manifest)) {

            String className = AgentProxy.class.getName().replace('.', '/') + ".class";
            jos.putNextEntry(new JarEntry(className));

            try (InputStream is = JvmContext.class.getClassLoader().getResourceAsStream(className)) {
                if (is == null) throw new IOException("Cannot find bytecode for " + className);
                byte[] buffer = new byte[8192];
                int n;
                while ((n = is.read(buffer)) != -1) {
                    jos.write(buffer, 0, n);
                }
            }
            jos.closeEntry();
            jos.finish();
            fos.getFD().sync();
        }
        return tempJar;
    }

    public static class AgentProxy {
        public static void agentmain(String args, Instrumentation inst) {
            System.getProperties().put(PROP_KEY, inst);
        }
    }

    private static native int forceLoadAgent(String jarPath);

    private static native void setDebugMode(boolean debug);

    public static void enableDebug(boolean enable) {
        // A native method: the library must be loaded before it can be called.
        loadNativeLibrary();
        setDebugMode(enable);
    }

    /**
     * Returns the resource folder holding the native library for a platform, or {@code null} when none is
     * bundled for it.
     *
     * @param osName the {@code os.name} system property
     * @param osArch the {@code os.arch} system property
     * @return {@code win32-x86-64}, {@code linux-x86-64}, {@code darwin-aarch64}, or {@code null}
     */
    static String nativeFolder(String osName, String osArch) {
        String os = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
        String arch = osArch == null ? "" : osArch.toLowerCase(Locale.ROOT);
        boolean x64 = arch.equals("amd64") || arch.equals("x86_64");
        boolean arm64 = arch.equals("aarch64") || arch.equals("arm64");
        if (os.contains("win")) return x64 ? "win32-x86-64" : null;
        if (os.contains("mac") || os.contains("darwin")) return arm64 ? "darwin-aarch64" : null;
        if (os.contains("linux")) return x64 ? "linux-x86-64" : null;
        return null;
    }

    private static String nativeExtension(String folder) {
        if (folder.startsWith("win32")) return ".dll";
        if (folder.startsWith("darwin")) return ".dylib";
        return ".so";
    }

    private static synchronized void loadNativeLibrary() {
        if (isNativeLoaded) return;
        String osName = System.getProperty("os.name");
        String osArch = System.getProperty("os.arch");
        String folder = nativeFolder(osName, osArch);
        if (folder == null) {
            throw new UnsupportedOperationException("JvmContext has no native library for " + osName + " / " + osArch
                    + "; supported platforms: Windows x86-64, Linux x86-64, macOS arm64 (Apple Silicon)");
        }
        String ext = nativeExtension(folder);
        deleteStaleCopies(ext);

        String resourcePath = "/" + folder + "/libJvmContext" + ext;
        try (InputStream in = JvmContext.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Native library " + resourcePath + " is missing from the JvmContext jar");
            }
            File tempLib = File.createTempFile("jvm_ctx_native_", ext);
            tempLib.deleteOnExit();
            Files.copy(in, tempLib.toPath(), StandardCopyOption.REPLACE_EXISTING);
            System.load(tempLib.getAbsolutePath());
            isNativeLoaded = true;
        } catch (IOException | UnsatisfiedLinkError e) {
            throw new IllegalStateException("Failed to load the JvmContext native library " + resourcePath + ": " + e, e);
        }
    }

    /**
     * Removes copies of the native library left in the temp directory by earlier JVMs. A copy still in use
     * by a running JVM cannot be deleted on Windows and stays; recent copies are skipped so that a JVM
     * starting at the same time does not lose its copy between writing and loading it.
     */
    private static void deleteStaleCopies(String ext) {
        File tempDir = new File(System.getProperty("java.io.tmpdir"));
        long cutoff = System.currentTimeMillis() - 60_000L;
        File[] oldLibs = tempDir.listFiles((dir, name) -> name.startsWith("jvm_ctx_native_") && name.endsWith(ext)
                && new File(dir, name).lastModified() < cutoff);
        if (oldLibs != null) {
            for (File old : oldLibs) {
                // noinspection ResultOfMethodCallIgnored
                old.delete();
            }
        }
    }
}
