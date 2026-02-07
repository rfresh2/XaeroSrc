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

public class DecompiledMergerLayoutTest {

    @Test
    public void writesJavaAndResourcesToGradleLayout() throws Exception {
        Path base = Path.of("build", "tmp", "merge-layout-test");
        Files.createDirectories(base);

        Path jar = base.resolve("input.jar");
        Path output = base.resolve("output");

        writeJarWithEntries(jar);

        DecompiledMerger merger = new DecompiledMerger();
        merger.mergeToGradleProject(output, List.of(jar));

        assertTrue(Files.exists(output.resolve("src/main/java/example/Foo.java")));
        assertTrue(Files.exists(output.resolve("src/main/resources/fabric.mod.json")));
        assertTrue(Files.exists(output.resolve("src/main/resources/assets/test/icon.png")));
    }

    private static void writeJarWithEntries(Path jarPath) throws Exception {
        Files.deleteIfExists(jarPath);
        Files.createDirectories(jarPath.getParent());
        try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jarPath, true)) {
            Path root = fs.get().getRootDirectories().iterator().next();
            Path javaFile = root.resolve("example/Foo.java");
            Files.createDirectories(javaFile.getParent());
            Files.writeString(javaFile, "package example; class Foo {}\n", StandardCharsets.UTF_8);

            Path modJson = root.resolve("fabric.mod.json");
            Files.writeString(modJson, "{}\n", StandardCharsets.UTF_8);

            Path asset = root.resolve("assets/test/icon.png");
            Files.createDirectories(asset.getParent());
            try (OutputStream os = Files.newOutputStream(asset)) {
                os.write(new byte[]{0, 1, 2});
            }
        }
    }
}
