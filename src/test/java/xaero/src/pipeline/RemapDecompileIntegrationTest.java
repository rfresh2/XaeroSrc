package xaero.src.pipeline;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import xaero.src.pipeline.decompile.Decompiler;
import xaero.src.pipeline.remap.Remapper;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class RemapDecompileIntegrationTest {

    @Test
    @Tag("integration")
    public void remapsThenDecompilesToJavaSource() throws Exception {
        Path base = Path.of("build", "tmp", "remap-decompile-test");
        Files.createDirectories(base);
        Path inputJar = base.resolve("input.jar");
        Path mappings = base.resolve("mappings.tiny");
        Path remappedJar = base.resolve("remapped.jar");
        Path decompiledJar = base.resolve("decompiled.jar");

        writeDummyClassJar(inputJar, "a/A");
        writeTinyMapping(mappings, "a/A", "net/example/Example");

        Remapper remapper = new Remapper();
        remapper.remapJar(inputJar, remappedJar, mappings, Collections.emptyList());

        Decompiler decompiler = new Decompiler();
        decompiler.decompileJar(remappedJar, decompiledJar, Collections.emptyList(), null);

        boolean hasJava = false;
        try (JarFile jar = new JarFile(decompiledJar.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.getName().endsWith(".java")) {
                    hasJava = true;
                    break;
                }
            }
        }
        assertTrue(hasJava);
    }

    private static void writeTinyMapping(Path file, String from, String to) throws Exception {
        String content = "tiny\t2\t0\tintermediary\tnamed\n" +
                "c\t" + from + "\t" + to + "\n";
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private static void writeDummyClassJar(Path jarPath, String internalName) throws Exception {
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
