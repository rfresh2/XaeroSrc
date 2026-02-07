package xaero.src.pipeline.repo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public final class GradleTemplateWriter {
    private final Path templateRoot;

    public GradleTemplateWriter(Path templateRoot) {
        this.templateRoot = templateRoot;
    }

    public void writeTo(Path outputRoot, Map<String, String> values) throws IOException {
        copyTemplate(outputRoot.resolve("settings.gradle.kts"), templateRoot.resolve("settings.gradle.kts"), values);
        copyTemplate(outputRoot.resolve("build.gradle.kts"), templateRoot.resolve("build.gradle.kts"), values);
        copyTemplate(outputRoot.resolve("gradle.properties"), templateRoot.resolve("gradle.properties"), values);

        Files.copy(templateRoot.resolve("gradlew"), outputRoot.resolve("gradlew"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(templateRoot.resolve("gradlew.bat"), outputRoot.resolve("gradlew.bat"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(templateRoot.resolve("gitignore"), outputRoot.resolve(".gitignore"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        Path gradleDir = outputRoot.resolve("gradle");
        Files.createDirectories(gradleDir);
        Files.copy(templateRoot.resolve("gradle/gradle-daemon-jvm.properties"), gradleDir.resolve("gradle-daemon-jvm.properties"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);

        Path wrapperDir = gradleDir.resolve("wrapper");
        Files.createDirectories(wrapperDir);
        Files.copy(templateRoot.resolve("gradle/wrapper/gradle-wrapper.properties"), wrapperDir.resolve("gradle-wrapper.properties"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(templateRoot.resolve("gradle/wrapper/gradle-wrapper.jar"), wrapperDir.resolve("gradle-wrapper.jar"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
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
