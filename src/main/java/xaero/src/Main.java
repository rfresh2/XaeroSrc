package xaero.src;

import xaero.src.config.Config;
import xaero.src.model.ModLoader;
import xaero.src.model.NodeSpec;
import xaero.src.modrinth.ModrinthClient;
import xaero.src.modrinth.ModrinthGraphBuilder;
import xaero.src.modrinth.ModrinthVersion;
import xaero.src.modrinth.XaerolibModrinthResolver;
import xaero.src.pipeline.XaeroPipeline;
import xaero.src.pipeline.download.HttpClientUtil;
import xaero.src.util.Checks;

import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

public final class Main {

    public static void main(String[] args) {
        System.setProperty("org.slf4j.simpleLogger.showDateTime", "true");
        System.setProperty("org.slf4j.simpleLogger.dateTimeFormat", "[yyy/MM/dd HH:mm:ss.SSS]");
        // Choose one:
        // Config config = buildConfigManual();
        Config config = buildConfigFromModrinth();

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();
    }

    private static Config buildConfigFromModrinth() {
        Config config = new Config(Path.of("/mnt/nvme2/code/XaeroDecompiled"), Path.of("artifact-store"))
                .clearCacheOnStart(false);

        List<String> fabricMcVersions = List.of(
            "1.19.2",
            "1.19.4",
            "1.20.1",
            "1.20.4",
            "1.20.6",
            "1.21.1",
            "1.21.3",
            "1.21.4",
            "1.21.5",
            "1.21.8",
            "1.21.9",
            "1.21.10",
            "1.21.11",
            "26.1.2",
            "26.2",
            "26.3",
            "26.4"
        );
        List<String> forgeMcVersions = List.of("1.12.2");

        HttpClientUtil http = new HttpClientUtil(config.userAgent(), config.apiToken());
        ModrinthClient modrinth = new ModrinthClient(http, config.cacheDir().resolve("modrinth"));
        ModrinthVersion[] worldmapVersions;
        ModrinthVersion[] minimapVersions;
        ModrinthVersion[] fabricApiVersions;
        ModrinthVersion[] xaerolibVersions;
        try {
            worldmapVersions = modrinth.fetchProjectVersions("xaeros-world-map", ModrinthClient.CachePolicy.FORCE_REFRESH);
            minimapVersions = modrinth.fetchProjectVersions("xaeros-minimap", ModrinthClient.CachePolicy.FORCE_REFRESH);
            fabricApiVersions = modrinth.fetchProjectVersions("fabric-api", ModrinthClient.CachePolicy.FORCE_REFRESH);
            xaerolibVersions = modrinth.fetchProjectVersions("xaerolib", ModrinthClient.CachePolicy.FORCE_REFRESH);
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch Modrinth version data", e);
        }

        applyFabricApiVersions(config, fabricApiVersions, fabricMcVersions);

        var forgeBuilder = new ModrinthGraphBuilder(Arrays.asList(worldmapVersions), Arrays.asList(minimapVersions))
                .loader(ModLoader.FORGE)
                .pairingWindow(Duration.ofDays(1));
        var forgeNodes = XaerolibModrinthResolver.attachRequiredForge1122Dependencies(
                forgeBuilder.build(forgeMcVersions),
                Arrays.asList(xaerolibVersions)
        );
        var forgeBase = forgeNodes.getFirst();

        var fabricBuilder = new ModrinthGraphBuilder(Arrays.asList(worldmapVersions), Arrays.asList(minimapVersions))
                .loader(ModLoader.FABRIC)
                .branchBase(forgeBase)
                .pairingWindow(Duration.ofDays(1));
        var fabricNodes = fabricBuilder.build(fabricMcVersions);

        for (NodeSpec node : forgeNodes) {
            config.addNode(node);
        }
        for (NodeSpec node : fabricNodes) {
            config.addNode(node);
        }

        return config;
    }

    private static void applyFabricApiVersions(Config config, ModrinthVersion[] fabricApiVersions, List<String> mcVersions) {
        Set<String> mcFilter = new HashSet<>(mcVersions);
        Map<String, ModrinthVersion> latestByMc = new LinkedHashMap<>();
        for (ModrinthVersion version : fabricApiVersions) {
            if (version == null) {
                continue;
            }
            if (version.loaders == null || !version.loaders.contains("fabric")) {
                continue;
            }
            if (version.gameVersions == null || version.gameVersions.isEmpty()) {
                continue;
            }
            for (String gameVersion : version.gameVersions) {
                if (!mcFilter.contains(gameVersion)) {
                    continue;
                }
                ModrinthVersion current = latestByMc.get(gameVersion);
                if (current == null || version.publishedInstant().isAfter(current.publishedInstant())) {
                    latestByMc.put(gameVersion, version);
                }
            }
        }
        for (String mcVersion : mcVersions) {
            ModrinthVersion selected = latestByMc.get(mcVersion);
            Checks.check(selected != null, "No Fabric API version found for " + mcVersion);
            String versionNumber = selected.versionNumber;
            int plusIndex = versionNumber == null ? -1 : versionNumber.indexOf('+');
            if (plusIndex > 0) {
                versionNumber = versionNumber.substring(0, plusIndex);
            }
            Checks.check(versionNumber != null && !versionNumber.isBlank(),
                    "Invalid Fabric API version for " + mcVersion + ": " + selected.versionNumber);
            config.putFabricApiVersion(mcVersion, versionNumber);
        }
    }
}
