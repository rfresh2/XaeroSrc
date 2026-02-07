package xaero.src.pipeline.download;

import java.nio.file.Path;

public record MinecraftArtifacts(String mcVersion, Path clientJar, Path librariesDir, int javaMajor) {}
