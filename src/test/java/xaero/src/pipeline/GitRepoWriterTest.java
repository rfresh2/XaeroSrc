package xaero.src.pipeline;

import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.junit.jupiter.api.Test;
import xaero.src.pipeline.repo.GitRepoWriter;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GitRepoWriterTest {

    @Test
    public void writesCommitToBranch() throws Exception {
        Path base = Path.of("build", "tmp", "git-writer-test");
        if (Files.exists(base)) {
            try (var stream = Files.walk(base)) {
                stream.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }
        Files.createDirectories(base);
        Path repoDir = base.resolve("repo");
        Path staging = base.resolve("staging");
        Files.createDirectories(staging);

        Files.writeString(staging.resolve("README.md"), "hello\n");

        GitRepoWriter writer = new GitRepoWriter(repoDir);
        ObjectId head = writer.resolve("HEAD");
        if (head == null) {
            // initial commit baseline
            writer.clearWorkingTree();
            writer.copyFrom(staging);
            writer.commitAll("init");
            head = writer.resolve("HEAD");
        }

        writer.checkoutBranch("mc-1.20.1", head);
        writer.clearWorkingTree();
        writer.copyFrom(staging);
        writer.commitAll("test commit");

        ObjectId branchHead = writer.resolve(Constants.R_HEADS + "mc-1.20.1");
        assertNotNull(branchHead);
        assertTrue(Files.exists(repoDir.resolve("README.md")));
        writer.close();
    }
}
