package xaero.src.pipeline.decompile;

import org.jetbrains.java.decompiler.main.extern.IResultSaver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.Manifest;

public final class FFResultSaver implements IResultSaver {
    private final Path root;

    public FFResultSaver(Path root) {
        this.root = root;
    }

    @Override
    public void saveFolder(String path) {
        // No-op: jar file system handles directories implicitly
    }

    @Override
    public void copyFile(String source, String path, String entryName) {
        // Not used for our flow
    }

    @Override
    public void saveClassFile(String path, String qualifiedName, String entryName, String content, int[] mapping) {
        Path out = root.resolve(path).resolve(entryName);
        try {
            Files.createDirectories(out.getParent());
            Files.writeString(out, content);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void createArchive(String path, String archiveName, Manifest manifest) {
        // No-op: using zip filesystem directly
    }

    @Override
    public void saveDirEntry(String path, String archiveName, String entryName) {
        // No-op
    }

    @Override
    public void copyEntry(String source, String path, String archiveName, String entryName) {
        // Not used
    }

    @Override
    public void saveClassEntry(String path, String archiveName, String qualifiedName, String entryName, String content) {
        saveClassFile(path, qualifiedName, entryName, content, null);
    }

    @Override
    public void closeArchive(String path, String archiveName) {
        // No-op
    }
}
