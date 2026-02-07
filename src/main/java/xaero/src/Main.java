package xaero.src;

import xaero.src.config.Config;
import xaero.src.model.NodeSpec;
import xaero.src.modrinth.ModrinthClient;
import xaero.src.modrinth.ModrinthGraphBuilder;
import xaero.src.modrinth.ModrinthVersion;
import xaero.src.pipeline.XaeroPipeline;
import xaero.src.pipeline.download.HttpClientUtil;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class Main {

    public static void main(String[] args) {
        // Choose one:
        // Config config = buildConfigManual();
        Config config = buildConfigFromModrinth();

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();
    }

    private static Config buildConfigManual() {
        Config config = new Config(Path.of("build/output"), Path.of("artifact-store"))
                .clearCacheOnStart(false)
                .userAgent("XaeroSrc/1.0")
                .apiToken(System.getenv("XAERO_API_TOKEN"));

        config.putFabricApiVersion("1.19.2", "0.77.0");
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");
        config.putFabricApiVersion("1.21.1", "0.116.8");
        config.putFabricApiVersion("1.21.4", "0.119.4");
        config.putFabricApiVersion("1.21.5", "0.128.2");
        config.putFabricApiVersion("1.21.8", "0.136.1");
        config.putFabricApiVersion("1.21.10", "0.138.4");
        config.putFabricApiVersion("1.21.11", "0.141.3");

        List<String> mcVersions = List.of(
                "1.19.2",
                "1.20.1",
                "1.20.4",
                "1.21.1"
        );

        HttpClientUtil http = new HttpClientUtil(config.userAgent(), config.apiToken());
        ModrinthClient modrinth = new ModrinthClient(http, config.cacheDir().resolve("modrinth"));
        ModrinthVersion[] worldmapVersions;
        ModrinthVersion[] minimapVersions;
        try {
            worldmapVersions = modrinth.fetchProjectVersions("xaeros-world-map", ModrinthClient.CachePolicy.PREFER_CACHE);
            minimapVersions = modrinth.fetchProjectVersions("xaeros-minimap", ModrinthClient.CachePolicy.PREFER_CACHE);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch Modrinth version data", e);
        }

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmapVersions), Arrays.asList(minimapVersions))
                .pairingWindow(Duration.ofDays(1))
                .allowedVersionTypes(Set.of("release"));

        List<NodeSpec> nodes = builder.build(mcVersions);
        for (NodeSpec node : nodes) {
            config.addNode(node);
        }

        return config;
    }

    private static Config buildConfigFromModrinth() {
        Config config = new Config(Path.of("build/output"), Path.of("artifact-store"))
                .clearCacheOnStart(false)
                .userAgent("XaeroSrc/1.0")
                .apiToken(System.getenv("XAERO_API_TOKEN"));

        config.putFabricApiVersion("1.19.2", "0.77.0");
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");
        config.putFabricApiVersion("1.21.1", "0.116.8");
        config.putFabricApiVersion("1.21.4", "0.119.4");
        config.putFabricApiVersion("1.21.5", "0.128.2");
        config.putFabricApiVersion("1.21.8", "0.136.1");
        config.putFabricApiVersion("1.21.10", "0.138.4");
        config.putFabricApiVersion("1.21.11", "0.141.3");

        List<String> mcVersions = List.of(
                "1.19.2",
                "1.20.1",
                "1.20.4",
                "1.21.1"
        );

        HttpClientUtil http = new HttpClientUtil(config.userAgent(), config.apiToken());
        ModrinthClient modrinth = new ModrinthClient(http, config.cacheDir().resolve("modrinth"));
        ModrinthVersion[] worldmapVersions;
        ModrinthVersion[] minimapVersions;
        try {
            worldmapVersions = modrinth.fetchProjectVersions("xaeros-world-map", ModrinthClient.CachePolicy.PREFER_CACHE);
            minimapVersions = modrinth.fetchProjectVersions("xaeros-minimap", ModrinthClient.CachePolicy.PREFER_CACHE);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch Modrinth version data", e);
        }

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmapVersions), Arrays.asList(minimapVersions))
                .pairingWindow(Duration.ofDays(1))
                .allowedVersionTypes(Set.of("release"));

        List<NodeSpec> nodes = builder.build(mcVersions);
        for (NodeSpec node : nodes) {
            config.addNode(node);
        }

        return config;
    }
}
