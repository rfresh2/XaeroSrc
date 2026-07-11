package xaero.src.pipeline.repo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class GradleTemplateWriter {
    private final Path templateRoot;

    public GradleTemplateWriter(Path templateRoot) {
        this.templateRoot = templateRoot;
    }

    public void writeTo(Path outputRoot, Map<String, String> values) throws IOException {
        List<Path> sources;
        try (var stream = Files.walk(templateRoot)) {
            sources = stream.filter(Files::isRegularFile)
                    .sorted(Comparator.naturalOrder())
                    .toList();
        }

        for (var source : sources) {
            var relativePath = templateRoot.relativize(source);
            if ("gitignore".equals(relativePath.getFileName().toString())) {
                relativePath = relativePath.resolveSibling(".gitignore");
            }
            var target = outputRoot.resolve(relativePath);
            Files.createDirectories(target.getParent());
            if (isBinary(source)) {
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            } else {
                copyTemplate(target, source, values);
            }
            if (Files.isExecutable(source)) {
                target.toFile().setExecutable(true, false);
            }
        }
    }

    private static boolean isBinary(Path source) {
        return source.getFileName().toString().endsWith(".jar");
    }

    private void copyTemplate(Path target, Path source, Map<String, String> values) throws IOException {
        String content = Files.readString(source, StandardCharsets.UTF_8);
        for (Map.Entry<String, String> entry : values.entrySet()) {
            content = content.replace("${" + entry.getKey() + "}", entry.getValue());
        }
        Files.createDirectories(target.getParent());
        Files.writeString(target, content, StandardCharsets.UTF_8);
    }
}
