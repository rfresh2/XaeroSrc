package xaero.src.pipeline.repo;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.URIish;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;

public final class GitRepoWriter {
    private static final Logger log = LoggerFactory.getLogger(GitRepoWriter.class);
    private final Path repoDir;
    private final Git git;

    public GitRepoWriter(Path repoDir) throws IOException {
        this.repoDir = repoDir;
        Files.createDirectories(repoDir);
        Repository repository = new FileRepositoryBuilder()
                .setGitDir(repoDir.resolve(".git").toFile())
                .setWorkTree(repoDir.toFile())
                .build();
        if (!repository.getObjectDatabase().exists()) {
            repository.create(false);
            RefUpdate head = repository.updateRef(Constants.HEAD);
            head.link(Constants.R_HEADS + "main");
        }
        this.git = new Git(repository);
    }

    public void addOrigin(URIish url) throws GitAPIException {
        git.remoteAdd().setName(Constants.DEFAULT_REMOTE_NAME).setUri(url).call();
    }

    public void checkoutBranch(String branchName, ObjectId startPoint) throws GitAPIException, IOException {
        Repository repo = git.getRepository();
        Ref existing = repo.exactRef(Constants.R_HEADS + branchName);
        if (existing == null) {
            if (startPoint == null) {
                // Initialize an empty commit to use as start point
                PersonIdent ident = new PersonIdent("xaero", "xaero@local", Instant.now(), ZoneId.systemDefault());
                git.commit()
                    .setAuthor(ident)
                    .setCommitter(ident)
                    .setMessage("init")
                    .setAllowEmpty(true)
                    .setSign(false)
                    .call();
                startPoint = resolve("HEAD");
            }
            log.info("git create branch {} from {}", branchName, startPoint.getName());
            git.checkout()
                    .setName(branchName)
                    .setCreateBranch(true)
                    .setStartPoint(startPoint.getName())
                    .call();
        } else {
            log.debug("git checkout branch {}", branchName);
            git.checkout().setName(branchName).call();
        }
    }

    public ObjectId resolve(String ref) throws IOException {
        return git.getRepository().resolve(ref);
    }

    public void clearWorkingTree() throws IOException {
        log.debug("git clear working tree {}", repoDir);
        Path gitDir = repoDir.resolve(".git");
        try (var stream = Files.walk(repoDir)) {
            stream.filter(path -> !path.equals(repoDir))
                    .filter(path -> !path.startsWith(gitDir))
                    .sorted((a, b) -> {
                        int cmp = Integer.compare(b.toString().length(), a.toString().length());
                        if (cmp != 0) return cmp;
                        return b.toString().compareTo(a.toString());
                    })
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
    }

    public void copyFrom(Path sourceDir) throws IOException {
        log.debug("git copy from {}", sourceDir);
        try (var stream = Files.walk(sourceDir)) {
            stream.forEach(src -> {
                if (Files.isDirectory(src)) {
                    return;
                }
                Path rel = sourceDir.relativize(src);
                Path dest = repoDir.resolve(rel.toString());
                try {
                    Files.createDirectories(dest.getParent());
                    Files.copy(src, dest, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    public void commitAll(String message) throws GitAPIException {
        commitAll(message, null);
    }

    public void commitAll(String message, Instant commitTime) throws GitAPIException {
        log.info("git commit {}", message);
        git.add().addFilepattern(".").setAll(true).call();
        Instant time = commitTime == null ? Instant.now() : commitTime;
        PersonIdent ident = new PersonIdent("xaero", "xaero@local", time, ZoneId.systemDefault());
        git.commit()
                .setMessage(message)
                .setAuthor(ident)
                .setCommitter(ident)
                .setSign(false)
                .call();
    }

    public void setBranchHead(String branchName, ObjectId commitId) throws IOException {
        Repository repo = git.getRepository();
        String refName = Constants.R_HEADS + branchName;
        RefUpdate update = repo.updateRef(refName);
        update.setNewObjectId(commitId);
        update.setForceUpdate(true);
        update.update();
        log.debug("git set branch {} -> {}", branchName, commitId.getName());
    }

    public void close() {
        git.close();
    }
}
