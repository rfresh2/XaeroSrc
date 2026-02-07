package xaero.src.pipeline;

import net.fabricmc.loom.util.FileSystemUtil;
import org.junit.jupiter.api.Test;
import xaero.src.pipeline.decompile.DecompiledMerger;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class DecompiledMergerTest {

    @Test
    public void mergesJarContentsIntoDirectory() throws Exception {
        Path base = Path.of("build", "tmp", "merge-test");
        Files.createDirectories(base);

        Path jarA = base.resolve("a.jar");
        Path jarB = base.resolve("b.jar");
        Path output = base.resolve("merged");

        writeJarWithFile(jarA, "a/A.java", "class A {}\n");
        writeJarWithFile(jarB, "b/B.java", "class B {}\n");

        DecompiledMerger merger = new DecompiledMerger();
        merger.mergeToGradleProject(output, List.of(jarA, jarB));

        assertTrue(Files.exists(output.resolve("src/main/java/a/A.java")));
        assertTrue(Files.exists(output.resolve("src/main/java/b/B.java")));
    }

    private static void writeJarWithFile(Path jarPath, String entry, String content) throws Exception {
        Files.deleteIfExists(jarPath);
        Files.createDirectories(jarPath.getParent());
        try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jarPath, true)) {
            Path root = fs.get().getRootDirectories().iterator().next();
            Path out = root.resolve(entry);
            Files.createDirectories(out.getParent());
            try (OutputStream os = Files.newOutputStream(out)) {
                os.write(content.getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
