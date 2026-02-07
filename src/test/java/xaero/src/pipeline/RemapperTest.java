package xaero.src.pipeline;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import xaero.src.pipeline.remap.Remapper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RemapperTest {

    @Test
    public void remapsClassNameUsingTinyMappings() throws Exception {
        Path tmp = Files.createTempDirectory("xaero-remap-test");
        Path inputJar = tmp.resolve("input.jar");
        Path outputJar = tmp.resolve("output.jar");
        Path mappings = tmp.resolve("mappings.tiny");

        writeDummyClassJar(inputJar, "a/A");
        writeTinyMapping(mappings, "a/A", "net/example/Example");

        Remapper remapper = new Remapper();
        remapper.remapJar(inputJar, outputJar, mappings, Collections.emptyList());

        try (JarFile jar = new JarFile(outputJar.toFile())) {
            assertTrue(jar.getEntry("net/example/Example.class") != null);
            assertFalse(jar.getEntry("a/A.class") != null);
        }
    }

    private static void writeTinyMapping(Path file, String from, String to) throws IOException {
        String content = "tiny\t2\t0\tintermediary\tnamed\n" +
                "c\t" + from + "\t" + to + "\n";
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static void writeDummyClassJar(Path jarPath, String internalName) throws IOException {
        Files.deleteIfExists(jarPath);
        Files.createDirectories(jarPath.getParent());

        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, "java/lang/Object", null);
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();

        try (OutputStream out = Files.newOutputStream(jarPath);
             JarOutputStream jarOut = new JarOutputStream(out)) {
            JarEntry entry = new JarEntry(internalName + ".class");
            jarOut.putNextEntry(entry);
            jarOut.write(bytes);
            jarOut.closeEntry();
        }
    }
}
