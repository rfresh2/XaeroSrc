package xaero.src.pipeline.decompile;

import net.fabricmc.loom.util.FileSystemUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DecompiledMerger {
    private static final Logger log = LoggerFactory.getLogger(DecompiledMerger.class);

    public void mergeToGradleProject(Path outputRoot, List<Path> decompiledJars) throws IOException {
        log.info("merge decompiled sources -> {}", outputRoot);
        Path javaRoot = outputRoot.resolve("src/main/java");
        Path resourcesRoot = outputRoot.resolve("src/main/resources");
        Files.createDirectories(javaRoot);
        Files.createDirectories(resourcesRoot);

        for (Path jar : decompiledJars) {
            if (jar == null) {
                continue;
            }
            try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jar, false)) {
                Path root = fs.get().getRootDirectories().iterator().next();
                copyTree(root, javaRoot, resourcesRoot);
            }
        }
    }

    public void copyResourcesFromJars(Path resourcesRoot, List<Path> sourceJars) throws IOException {
        log.info("copy jar resources -> {}", resourcesRoot);
        Files.createDirectories(resourcesRoot);
        for (Path jar : sourceJars) {
            if (jar == null) {
                continue;
            }
            try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jar, false)) {
                Path root = fs.get().getRootDirectories().iterator().next();
                copyResources(root, resourcesRoot);
            }
        }
    }

    private void copyTree(Path sourceRoot, Path javaRoot, Path resourcesRoot) throws IOException {
        List<Path> paths = new ArrayList<>();
        try (var stream = Files.walk(sourceRoot)) {
            stream.forEach(paths::add);
        }
        paths.sort(Comparator.naturalOrder());

        for (Path src : paths) {
            if (Files.isDirectory(src)) {
                continue;
            }
            Path rel = sourceRoot.relativize(src);
            String relStr = rel.toString();
            Path destRoot = relStr.endsWith(".java") ? javaRoot : resourcesRoot;
            Path dest = destRoot.resolve(relStr);
            Files.createDirectories(dest.getParent());
            Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void copyResources(Path sourceRoot, Path resourcesRoot) throws IOException {
        List<Path> paths = new ArrayList<>();
        try (var stream = Files.walk(sourceRoot)) {
            stream.forEach(paths::add);
        }
        paths.sort(Comparator.naturalOrder());

        for (Path src : paths) {
            if (Files.isDirectory(src)) {
                continue;
            }
            Path rel = sourceRoot.relativize(src);
            String relStr = rel.toString();
            if (relStr.endsWith(".class")) {
                continue;
            }
            if (relStr.startsWith("META-INF/jars/") || relStr.startsWith("META-INF\\jars\\")) {
                continue;
            }
            Path dest = resourcesRoot.resolve(relStr);
            Files.createDirectories(dest.getParent());
            Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
