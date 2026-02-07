package xaero.src.pipeline;

import java.nio.file.Path;

public final class ArtifactPaths {
    private final Path root;

    public ArtifactPaths(Path root) {
        this.root = root;
    }

    public Path root() {
        return root;
    }

    public Path mcDir() {
        return root.resolve("mc");
    }

    public Path librariesDir() {
        return root.resolve("libs");
    }

    public Path mappingsDir() {
        return root.resolve("mappings");
    }

    public Path modsDir() {
        return root.resolve("mods");
    }

    public Path remappedDir() {
        return root.resolve("remapped");
    }

    public Path decompiledDir() {
        return root.resolve("decompiled");
    }
}
