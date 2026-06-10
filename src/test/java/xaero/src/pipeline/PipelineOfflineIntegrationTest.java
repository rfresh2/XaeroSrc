package xaero.src.pipeline;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import xaero.src.config.Config;
import xaero.src.model.NodeChain;
import xaero.src.model.NodeSpec;
import xaero.src.pipeline.download.ModUrls;
import xaero.src.pipeline.download.MojangMetadata;
import xaero.src.pipeline.download.MojangMetadataSource;
import xaero.src.testutil.InMemoryDownloader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PipelineOfflineIntegrationTest {

    @Test
    @Tag("integration")
    public void runsPipelineWithStubbedDownloads() throws Exception {
        Path base = Path.of("build", "tmp", "pipeline-offline");
        Files.createDirectories(base);

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");

        NodeSpec node = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.0")
                .minimapVersion("1.0")
                .worldmapUrl("https://example.test/worldmap.jar")
                .minimapUrl("https://example.test/minimap.jar")
                .build();
        config.addNode(node);

        InMemoryDownloader downloader = new InMemoryDownloader();
        Path artifacts = prepareTestArtifacts(Path.of("build", "tmp", "test-artifacts-offline"));
        registerNodeDownloads(downloader, node, artifacts);

        MojangMetadataSource metadataSource = buildMetadataSource(Map.of("1.20.1", "https://example.test/1.20.1.json"));
        registerMcArtifacts(downloader, artifacts, base.resolve("artifacts"), List.of("1.20.1"));

        XaeroPipeline pipeline = new XaeroPipelineAccessor(config) {
            @Override
            public ArtifactPaths artifacts() {
                return new ArtifactPaths(base.resolve("artifacts"));
            }
        };

        TestPipelineRunner.run(pipeline, downloader, metadataSource);

        Path decompiledMinimap = base.resolve("artifacts/decompiled/minimap/" + node.id() + "-minimap.jar");
        Path decompiledWorldmap = base.resolve("artifacts/decompiled/worldmap/" + node.id() + "-worldmap.jar");
        assertTrue(Files.exists(decompiledMinimap));
        assertTrue(Files.exists(decompiledWorldmap));

        Path buildGradle = base.resolve("output/build.gradle.kts");
        String buildGradleContent = Files.readString(buildGradle);
        assertTrue(buildGradleContent.contains("id(\"net.fabricmc.fabric-loom-remap\")"));
        assertTrue(buildGradleContent.contains("mappings(loom.officialMojangMappings())"));
    }

    @Test
    @Tag("integration")
    public void runsPipelineWithTwoNodesCached() throws Exception {
        Path base = Path.of("build", "tmp", "pipeline-offline-two");
        Files.createDirectories(base);

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");

        NodeSpec node1 = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.0")
                .minimapVersion("1.0")
                .build();
        NodeSpec node2 = NodeSpec.builder()
                .mcVersion("1.20.1")
                .worldmapVersion("1.1")
                .minimapVersion("1.1")
                .parent(node1)
                .build();
        config.addNode(node1);
        config.addNode(node2);

        InMemoryDownloader downloader = new InMemoryDownloader();
        Path artifacts = prepareTestArtifacts(Path.of("build", "tmp", "test-artifacts-offline-two"));
        registerNodeDownloads(downloader, node1, artifacts);
        registerNodeDownloads(downloader, node2, artifacts);
        registerMcArtifacts(downloader, artifacts, base.resolve("artifacts"), List.of("1.20.1"));

        MojangMetadataSource metadataSource = buildMetadataSource(Map.of("1.20.1", "https://example.test/1.20.1.json"));

        XaeroPipeline pipeline = new XaeroPipelineAccessor(config) {
            @Override
            public ArtifactPaths artifacts() {
                return new ArtifactPaths(base.resolve("artifacts"));
            }
        };

        TestPipelineRunner.run(pipeline, downloader, metadataSource);
        assertTrue(Files.exists(base.resolve("artifacts/decompiled/minimap/" + node2.id() + "-minimap.jar")));
    }

    @Test
    @Tag("integration")
    public void runsPipelineWithoutMappingsFor26_1AndLater() throws Exception {
        Path base = Path.of("build", "tmp", "pipeline-offline-no-remap");
        Files.createDirectories(base);

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("26.1.2", "999.0.0");

        NodeSpec node = NodeSpec.builder()
                .mcVersion("26.1.2")
                .worldmapVersion("26.1.0")
                .minimapVersion("26.1.0")
                .worldmapUrl("https://example.test/worldmap-26.jar")
                .minimapUrl("https://example.test/minimap-26.jar")
                .build();
        config.addNode(node);

        InMemoryDownloader downloader = new InMemoryDownloader();
        Path artifacts = prepareTestArtifacts(Path.of("build", "tmp", "test-artifacts-offline-no-remap"));
        registerNodeDownloads(downloader, node, artifacts);
        registerClientOnlyMcArtifacts(downloader, artifacts, List.of("26.1.2"));

        MojangMetadataSource metadataSource = buildMetadataSource(Map.of("26.1.2", "https://example.test/26.1.2.json"));

        XaeroPipeline pipeline = new XaeroPipelineAccessor(config) {
            @Override
            public ArtifactPaths artifacts() {
                return new ArtifactPaths(base.resolve("artifacts"));
            }
        };

        TestPipelineRunner.run(pipeline, downloader, metadataSource);

        Path decompiledMinimap = base.resolve("artifacts/decompiled/minimap/" + node.id() + "-minimap.jar");
        Path decompiledWorldmap = base.resolve("artifacts/decompiled/worldmap/" + node.id() + "-worldmap.jar");
        assertTrue(Files.exists(decompiledMinimap));
        assertTrue(Files.exists(decompiledWorldmap));

        Path buildGradle = base.resolve("output/build.gradle.kts");
        String buildGradleContent = Files.readString(buildGradle);
        assertTrue(buildGradleContent.contains("id(\"net.fabricmc.fabric-loom\")"));
        assertFalse(buildGradleContent.contains("net.fabricmc.fabric-loom-remap"));
        assertFalse(buildGradleContent.contains("mappings(loom.officialMojangMappings())"));
    }

    @Test
    @Tag("integration")
    public void runsPipelineWithBranchingCached() throws Exception {
        Path base = Path.of("build", "tmp", "pipeline-offline-branching");
        Files.createDirectories(base);

        Config config = new Config(base.resolve("output"));
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");
        config.putFabricApiVersion("1.21.1", "0.116.8");

        NodeChain mc_1_21_1 = NodeChain.builder()
                .node(b -> b.mcVersion("1.21.1").worldmapVersion("1.0").minimapVersion("1.0"))
                .build();
        NodeChain mc_1_20_4 = NodeChain.builder()
                .node(b -> b.mcVersion("1.20.4").worldmapVersion("1.0").minimapVersion("1.0"))
                .thenBranch(mc_1_21_1)
                .then(b -> b.mcVersion("1.20.4").worldmapVersion("1.1").minimapVersion("1.1"))
                .build();
        NodeChain mc_1_20_1 = NodeChain.builder()
                .node(b -> b.mcVersion("1.20.1").worldmapVersion("1.0").minimapVersion("1.0"))
                .thenBranch(mc_1_20_4)
                .then(b -> b.mcVersion("1.20.1").worldmapVersion("1.1").minimapVersion("1.1"))
                .build();
        config.addChain(mc_1_20_1);

        InMemoryDownloader downloader = new InMemoryDownloader();
        Path artifacts = prepareTestArtifacts(Path.of("build", "tmp", "test-artifacts-offline-branching"));
        for (NodeSpec n : mc_1_20_1.nodes()) {
            registerNodeDownloads(downloader, n, artifacts);
        }
        registerMcArtifacts(downloader, artifacts, base.resolve("artifacts"), List.of("1.20.1", "1.20.4", "1.21.1"));

        MojangMetadataSource metadataSource = buildMetadataSource(new LinkedHashMap<>() {{
            put("1.20.1", "https://example.test/1.20.1.json");
            put("1.20.4", "https://example.test/1.20.4.json");
            put("1.21.1", "https://example.test/1.21.1.json");
        }});

        XaeroPipeline pipeline = new XaeroPipelineAccessor(config) {
            @Override
            public ArtifactPaths artifacts() {
                return new ArtifactPaths(base.resolve("artifacts"));
            }
        };

        TestPipelineRunner.run(pipeline, downloader, metadataSource);
        assertTrue(Files.exists(base.resolve("artifacts/decompiled/worldmap/" + mc_1_20_1.root().id() + "-worldmap.jar")));
    }

    private static Path prepareTestArtifacts(Path artifactsDir) throws Exception {
        Files.createDirectories(artifactsDir);

        Path minimapJar = artifactsDir.resolve("minimap.jar");
        Path worldmapJar = artifactsDir.resolve("worldmap.jar");
        Path mappingsTiny = artifactsDir.resolve("mappings.tiny");
        Path intermediaryJar = artifactsDir.resolve("intermediary-1.20.1-v2.jar");
        Path clientJar = artifactsDir.resolve("client.jar");

        writeDummyClassJar(minimapJar, "a/A");
        writeDummyClassJar(worldmapJar, "a/B");
        String mapping = "tiny\t2\t0\tintermediary\tnamed\n" +
                "c\ta/A\tnet/example/Minimap\n" +
                "c\ta/B\tnet/example/Worldmap\n" +
                "c\ta/C\tnet/example/XaeroLib\n";
        Files.writeString(mappingsTiny, mapping);

        try (var fs = net.fabricmc.loom.util.FileSystemUtil.getJarFileSystem(intermediaryJar, true)) {
            Path root = fs.get().getRootDirectories().iterator().next();
            Path entry = root.resolve("mappings/mappings.tiny");
            Files.createDirectories(entry.getParent());
            Files.writeString(entry, mapping);
        }

        writeDummyClassJar(clientJar, "a/A");

        return artifactsDir;
    }

    private static void registerNodeDownloads(InMemoryDownloader downloader, NodeSpec node, Path artifactsDir) throws Exception {
        byte[] minimap = Files.readAllBytes(artifactsDir.resolve("minimap.jar"));
        byte[] worldmap = Files.readAllBytes(artifactsDir.resolve("worldmap.jar"));
        String minimapUrl = node.minimapUrl() != null ? node.minimapUrl() : ModUrls.minimapUrl(node.mcVersion(), node.minimapVersion());
        String worldmapUrl = node.worldmapUrl() != null ? node.worldmapUrl() : ModUrls.worldmapUrl(node.mcVersion(), node.worldmapVersion());
        downloader.put(minimapUrl, minimap);
        downloader.put(worldmapUrl, worldmap);
    }

    private static void registerMcArtifacts(InMemoryDownloader downloader, Path artifactsDir, Path cacheRoot, List<String> mcVersions) throws Exception {
        byte[] clientJar = Files.readAllBytes(artifactsDir.resolve("client.jar"));
        byte[] mappings = Files.readAllBytes(artifactsDir.resolve("mappings.tiny"));
        byte[] intermediary = Files.readAllBytes(artifactsDir.resolve("intermediary-1.20.1-v2.jar"));

        for (String mc : mcVersions) {
            downloader.put("https://example.test/" + mc + "/client.jar", clientJar);
            downloader.put("https://example.test/" + mc + "/client.txt", mappings);
            downloader.put("https://example.test/" + mc + "/server.txt", mappings);

            downloader.put("https://maven.fabricmc.net/net/fabricmc/intermediary/" + mc + "/intermediary-" + mc + "-v2.jar", intermediary);

            Path mappingsOut = cacheRoot.resolve("mappings/" + mc + "-intermediary-to-mojmap.tiny");
            Files.createDirectories(mappingsOut.getParent());
            Files.write(mappingsOut, mappings);
        }
    }

    private static void registerClientOnlyMcArtifacts(InMemoryDownloader downloader, Path artifactsDir, List<String> mcVersions) throws Exception {
        byte[] clientJar = Files.readAllBytes(artifactsDir.resolve("client.jar"));

        for (String mc : mcVersions) {
            downloader.put("https://example.test/" + mc + "/client.jar", clientJar);
        }
    }

    private static MojangMetadataSource buildMetadataSource(Map<String, String> versions) {
        MojangMetadata.VersionManifest manifest = new MojangMetadata.VersionManifest();
        manifest.versions = new ArrayList<>();
        for (Map.Entry<String, String> entry : versions.entrySet()) {
            MojangMetadata.VersionRef ref = new MojangMetadata.VersionRef();
            ref.id = entry.getKey();
            ref.url = entry.getValue();
            manifest.versions.add(ref);
        }

        return new MojangMetadataSource() {
            @Override
            public MojangMetadata.VersionManifest fetchManifest() {
                return manifest;
            }

            @Override
            public MojangMetadata.VersionDetails fetchVersionDetails(MojangMetadata.VersionRef ref) {
                MojangMetadata.VersionDetails details = new MojangMetadata.VersionDetails();
                details.downloads = new MojangMetadata.Downloads();
                details.downloads.client = new MojangMetadata.Download();
                details.downloads.client.url = "https://example.test/" + ref.id + "/client.jar";
                details.downloads.clientMappings = new MojangMetadata.Download();
                details.downloads.clientMappings.url = "https://example.test/" + ref.id + "/client.txt";
                details.downloads.serverMappings = new MojangMetadata.Download();
                details.downloads.serverMappings.url = "https://example.test/" + ref.id + "/server.txt";
                details.libraries = new ArrayList<>();
                details.javaVersion = new MojangMetadata.JavaVersion();
                details.javaVersion.majorVersion = 17;
                return details;
            }
        };
    }

    private static void writeDummyClassJar(Path jarPath, String internalName) throws Exception {
        Files.deleteIfExists(jarPath);
        Files.createDirectories(jarPath.getParent());

        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, internalName, null, "java/lang/Object", null);
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();

        try (var os = Files.newOutputStream(jarPath);
             var jarOut = new java.util.jar.JarOutputStream(os)) {
            var entry = new java.util.jar.JarEntry(internalName + ".class");
            jarOut.putNextEntry(entry);
            jarOut.write(bytes);
            jarOut.closeEntry();
        }
    }
}
