package xaero.src.pipeline.download;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class XaerolibBundledResolverTest {

    @Test
    public void picksHighestBundledVersion() throws Exception {
        Path base = Path.of("build", "tmp", "xaerolib-bundled-test");
        Files.createDirectories(base);

        byte[] xaerolib_1_0_44 = buildDummyJarBytes("dummy.txt", "old");
        byte[] xaerolib_1_0_45 = buildDummyJarBytes("dummy.txt", "new");

        Path minimap = base.resolve("minimap.jar");
        Path worldmap = base.resolve("worldmap.jar");

        writeJarWithBundled(minimap, "xaerolib-fabric-1.20.1-1.0.44.jar", xaerolib_1_0_44);
        writeJarWithBundled(worldmap, "xaerolib-fabric-1.20.1-1.0.45.jar", xaerolib_1_0_45);

        XaerolibBundledResolver.Resolution resolution = XaerolibBundledResolver.resolve(
                List.of(minimap, worldmap),
                base.resolve("out")
        );

        assertNotNull(resolution);
        assertEquals("1.0.45", resolution.version());
        assertTrue(Files.exists(resolution.jarPath()));
    }

    private static void writeJarWithBundled(Path jarPath, String bundledName, byte[] bundledBytes) throws Exception {
        Files.deleteIfExists(jarPath);
        Files.createDirectories(jarPath.getParent());

        try (var os = Files.newOutputStream(jarPath);
             var jarOut = new JarOutputStream(os)) {
            JarEntry entry = new JarEntry("META-INF/jars/" + bundledName);
            jarOut.putNextEntry(entry);
            jarOut.write(bundledBytes);
            jarOut.closeEntry();
        }
    }

    private static byte[] buildDummyJarBytes(String entryName, String contents) throws Exception {
        Path temp = Files.createTempFile("xaerolib-bundled", ".jar");
        try (var os = Files.newOutputStream(temp);
             var jarOut = new JarOutputStream(os)) {
            JarEntry entry = new JarEntry(entryName);
            jarOut.putNextEntry(entry);
            jarOut.write(contents.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jarOut.closeEntry();
        }
        byte[] bytes = Files.readAllBytes(temp);
        Files.deleteIfExists(temp);
        return bytes;
    }
}
