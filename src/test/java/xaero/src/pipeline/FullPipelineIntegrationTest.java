package xaero.src.pipeline;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import xaero.src.config.Config;
import xaero.src.model.NodeChain;
import xaero.src.model.NodeSpec;
import xaero.src.modrinth.ModrinthClient;
import xaero.src.modrinth.ModrinthGraphBuilder;
import xaero.src.modrinth.ModrinthVersion;
import xaero.src.pipeline.download.Downloader;
import xaero.src.pipeline.download.HttpClientUtil;
import xaero.src.pipeline.download.ModDownloader;
import xaero.src.pipeline.download.XaerolibBundledResolver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

public class FullPipelineIntegrationTest {

    @BeforeEach
    public void cleanOutputDirs() throws Exception {
        deleteTree(Path.of("build", "tmp", "full-pipeline-output"));
        deleteTree(Path.of("build", "tmp", "full-pipeline-output-two"));
        deleteTree(Path.of("build", "tmp", "full-pipeline-with-branching"));
        deleteTree(Path.of("build", "tmp", "full-pipeline-modrinth-cache"));
        deleteTree(Path.of("build", "staging"));
        deleteTree(Path.of("build", "artifacts"));
    }

    @Test
    @Tag("integration")
    public void runsFullPipelineWithRealDownloads() {
        assumeNetworkTestsEnabled();
        Config config = new Config(Path.of("build", "tmp", "full-pipeline-output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");

        NodeSpec node = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.40.8")
                .minimapVersion("25.3.7")
                .xaerolibVersion("1.1.0")
                .build();
        config.addNode(node);

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();

        Path repoDir = config.outputDir();
        assertTrue(repoDir.resolve(".git").toFile().exists());
        assertTrue(repoDir.resolve("src/main/java").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources/fabric.mod.json").toFile().exists());
    }

    @Test
    @Tag("integration")
    public void runsFullPipelineWithTwoRealNodes() {
        assumeNetworkTestsEnabled();
        Config config = new Config(Path.of("build", "tmp", "full-pipeline-output-two"));
        config.putFabricApiVersion("1.20.1", "0.92.7");

        NodeSpec node1 = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.40.8")
                .minimapVersion("25.3.7")
                .xaerolibVersion("1.1.0")
                .build();
        config.addNode(node1);

        config.addNode(NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.40.10")
                .minimapVersion("25.3.9")
                .xaerolibVersion("1.1.0")
                .parent(node1)
                .build());

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();

        Path repoDir = config.outputDir();
        assertTrue(repoDir.resolve(".git").toFile().exists());
        assertTrue(repoDir.resolve("src/main/java").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources/fabric.mod.json").toFile().exists());
    }

    @Test
    @Tag("integration")
    public void runsFullPipelineWithBranching() {
        assumeNetworkTestsEnabled();
        Config config = new Config(Path.of("build", "tmp", "full-pipeline-with-branching"));
        config.putFabricApiVersion("1.19.2", "0.77.0");
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");
        config.putFabricApiVersion("1.21.1", "0.116.8");
        config.putFabricApiVersion("1.21.4", "0.119.4");
        config.putFabricApiVersion("1.21.5", "0.128.2");
        config.putFabricApiVersion("1.21.8", "0.136.1");
        config.putFabricApiVersion("1.21.10", "0.138.4");
        config.putFabricApiVersion("1.21.11", "0.141.3");

        NodeChain mc_1_21_1 = NodeChain.builder()
            .node(b -> b
                .mcVersion("1.21.1")
                .worldmapVersion("1.38.8")
                .minimapVersion("24.2.1"))
            .build();
        NodeChain mc_1_20_4 = NodeChain.builder()
            .thenBranch(mc_1_21_1) // parent should be node below
            .node(b -> b
                .mcVersion("1.20.4")
                .worldmapVersion("1.37.5")
                .minimapVersion("23.9.5"))
            .node(b -> b
                .mcVersion("1.20.4")
                .worldmapVersion("1.37.4")
                .minimapVersion("23.9.4")
            )
            .build();

        NodeChain mc_1_20_1 = NodeChain.builder()
            .node(b -> b
                .mcVersion("1.20.1")
                .worldmapVersion("1.37.8")
                .minimapVersion("23.9.7"))
            .node(b -> b
                .mcVersion("1.20.1")
                .worldmapVersion("1.37.7")
                .minimapVersion("23.9.7")
            )
            .thenBranch(mc_1_20_4)
            .then(b -> b
                .mcVersion("1.20.1")
                .worldmapVersion("1.37.2")
                .minimapVersion("23.9.3"))
            .build();

        config.addChain(mc_1_20_1);

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();

        Path repoDir = config.outputDir();
        assertTrue(repoDir.resolve(".git").toFile().exists());
        assertTrue(repoDir.resolve("src/main/java").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources/fabric.mod.json").toFile().exists());

        // todo: validate git tree
        //  we should have 3 branches for each mc version
        //  1.20.4 should branch off the MC 1.20.1 + worldmap 1.37.7 + minimap 23.9.7 commit
        //  1.21.1 should branch off MC 1.20.4 + worldmap 1.37.5 + minimap 23.9.5 commit
        try (var git = org.eclipse.jgit.api.Git.open(repoDir.toFile())) {
            var repo = git.getRepository();
            var branches = git.branchList().setListMode(org.eclipse.jgit.api.ListBranchCommand.ListMode.ALL).call();
            long mcBranches = branches.stream().filter(ref -> ref.getName().startsWith("refs/heads/mc-")).count();
            org.junit.jupiter.api.Assertions.assertTrue(mcBranches >= 3);

            var mc1201Head = repo.resolve("refs/heads/mc-1.20.1");
            var mc1204Head = repo.resolve("refs/heads/mc-1.20.4");
            var mc1211Head = repo.resolve("refs/heads/mc-1.21.1");
            org.junit.jupiter.api.Assertions.assertNotNull(mc1201Head);
            org.junit.jupiter.api.Assertions.assertNotNull(mc1204Head);
            org.junit.jupiter.api.Assertions.assertNotNull(mc1211Head);

            org.eclipse.jgit.revwalk.RevCommit target1201 = null;
            try (var walk = new org.eclipse.jgit.revwalk.RevWalk(repo)) {
                var head1201 = walk.parseCommit(mc1201Head);
                walk.markStart(head1201);
                for (var commit : walk) {
                    if (commit.getFullMessage().contains("worldmap 1.37.7") && commit.getFullMessage().contains("minimap 23.9.7")) {
                        target1201 = commit;
                        break;
                    }
                }
            }
            org.junit.jupiter.api.Assertions.assertNotNull(target1201);

            try (var walk = new org.eclipse.jgit.revwalk.RevWalk(repo)) {
                var head1204 = walk.parseCommit(mc1204Head);
                var head1211 = walk.parseCommit(mc1211Head);
                var ancestor1201 = walk.parseCommit(target1201);

                org.junit.jupiter.api.Assertions.assertTrue(walk.isMergedInto(ancestor1201, head1204));

                org.eclipse.jgit.revwalk.RevCommit target1204 = null;
                walk.reset();
                walk.markStart(head1204);
                for (var commit : walk) {
                    if (commit.getFullMessage().contains("worldmap 1.37.5") && commit.getFullMessage().contains("minimap 23.9.5")) {
                        target1204 = commit;
                        break;
                    }
                }
                org.junit.jupiter.api.Assertions.assertNotNull(target1204);
                var ancestor1204 = walk.parseCommit(target1204);
                org.junit.jupiter.api.Assertions.assertTrue(walk.isMergedInto(ancestor1204, head1211));
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    @Test
    @Tag("integration")
    public void extractsBundledXaerolibFromKnownCombo() throws Exception {
        assumeNetworkTestsEnabled();
        Path base = Path.of("build", "tmp", "xaerolib-bundled-real");
        Files.createDirectories(base);

        NodeSpec node = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.40.10")
                .minimapVersion("25.3.9")
                .build();

        ArtifactPaths artifacts = new ArtifactPaths(base.resolve("artifacts"));
        HttpClientUtil http = new HttpClientUtil("XaeroSrc/1.0", System.getenv("XAERO_API_TOKEN"));
        Downloader downloader = new Downloader(http);
        ModDownloader modDownloader = new ModDownloader(downloader);
        modDownloader.download(node, artifacts);

        XaerolibBundledResolver.Resolution resolution = XaerolibBundledResolver.resolve(
                List.of(
                        artifacts.modsDir().resolve("minimap").resolve(node.mcVersion() + "-" + node.minimapVersion() + ".jar"),
                        artifacts.modsDir().resolve("worldmap").resolve(node.mcVersion() + "-" + node.worldmapVersion() + ".jar")
                ),
                artifacts.modsDir().resolve("xaerolib")
        );

        assertTrue(resolution != null);
        assertTrue(Files.exists(resolution.jarPath()));
        org.junit.jupiter.api.Assertions.assertEquals("1.1.0", resolution.version());
    }

    @Test
    @Tag("integration")
    public void runsPipelineFromCachedModrinthVersions() throws Exception {
        assumeNetworkTestsEnabled();
        Path base = Path.of("build", "tmp", "full-pipeline-modrinth-cache");
        Path cacheDir = base.resolve("modrinth-cache");
        writeModrinthCache(cacheDir, "xaeros-world-map", "/pipeline/cached-modrinth-integ-test/worldmap.json");
        writeModrinthCache(cacheDir, "xaeros-minimap", "/pipeline/cached-modrinth-integ-test/minimap.json");

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");

        HttpClientUtil http = new HttpClientUtil("XaeroSrc/1.0", System.getenv("XAERO_API_TOKEN"));
        ModrinthClient modrinth = new ModrinthClient(http, cacheDir);
        ModrinthVersion[] worldmap = modrinth.fetchProjectVersions("xaeros-world-map", ModrinthClient.CachePolicy.REQUIRE_CACHE);
        ModrinthVersion[] minimap = modrinth.fetchProjectVersions("xaeros-minimap", ModrinthClient.CachePolicy.REQUIRE_CACHE);

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.20.1", "1.20.4"));
        for (NodeSpec node : nodes) {
            config.addNode(node);
        }

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();

        Path repoDir = config.outputDir();
        assertTrue(repoDir.resolve(".git").toFile().exists());
        assertTrue(repoDir.resolve("src/main/java").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources").toFile().exists());
        assertTrue(repoDir.resolve("src/main/resources/fabric.mod.json").toFile().exists());
    }

    @Test
    @Tag("integration")
    public void commitsUseModrinthPairedTime() throws Exception {
        assumeNetworkTestsEnabled();
        Path base = Path.of("build", "tmp", "full-pipeline-modrinth-commit-time");
        Path cacheDir = base.resolve("modrinth-cache");
        writeModrinthCache(cacheDir, "xaeros-world-map", "/modrinth/worldmap.json");
        writeModrinthCache(cacheDir, "xaeros-minimap", "/modrinth/minimap.json");

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");

        HttpClientUtil http = new HttpClientUtil("XaeroSrc/1.0", System.getenv("XAERO_API_TOKEN"));
        ModrinthClient modrinth = new ModrinthClient(http, cacheDir);
        ModrinthVersion[] worldmap = modrinth.fetchProjectVersions("xaeros-world-map", ModrinthClient.CachePolicy.REQUIRE_CACHE);
        ModrinthVersion[] minimap = modrinth.fetchProjectVersions("xaeros-minimap", ModrinthClient.CachePolicy.REQUIRE_CACHE);

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.20.1"));
        for (NodeSpec node : nodes) {
            config.addNode(node);
        }

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();

        NodeSpec lastNode = nodes.get(nodes.size() - 1);
        try (var git = org.eclipse.jgit.api.Git.open(config.outputDir().toFile())) {
            var head = git.getRepository().resolve("HEAD");
            var commit = git.getRepository().parseCommit(head);
            long commitSeconds = commit.getCommitTime();
            long expectedSeconds = lastNode.commitTime().getEpochSecond();
            org.junit.jupiter.api.Assertions.assertEquals(expectedSeconds, commitSeconds);
        }
    }

    private static void deleteTree(Path root) throws Exception {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            stream.sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
    }

    private static void assumeNetworkTestsEnabled() {
        String env = System.getenv("XAEROSRC_RUN_NETWORK_TESTS");
        String prop = System.getProperty("xaerosrc.runNetworkTests");
        assumeTrue("true".equalsIgnoreCase(env) || "true".equalsIgnoreCase(prop));
    }

    private static void writeModrinthCache(Path cacheRoot, String slug, String resource) throws Exception {
        Path target = cacheRoot.resolve(slug).resolve("versions.json");
        Files.createDirectories(target.getParent());
        try (var stream = FullPipelineIntegrationTest.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Missing resource " + resource);
            }
            Files.copy(stream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
