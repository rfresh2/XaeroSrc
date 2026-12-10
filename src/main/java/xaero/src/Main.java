package xaero.src;

import xaero.src.config.Config;
import xaero.src.config.RunConfig;
import xaero.src.model.ModLoader;
import xaero.src.model.NodeSpec;
import xaero.src.modrinth.ModrinthClient;
import xaero.src.modrinth.ModrinthGraphBuilder;
import xaero.src.modrinth.ModrinthVersion;
import xaero.src.modrinth.XaerolibModrinthResolver;
import xaero.src.pipeline.XaeroPipeline;
import xaero.src.pipeline.download.HttpClientUtil;
import xaero.src.util.Checks;
import xaero.src.util.FilesUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

public final class Main {

    public static void main(String[] args) throws IOException {
        System.setProperty("org.slf4j.simpleLogger.showDateTime", "true");
        System.setProperty("org.slf4j.simpleLogger.dateTimeFormat", "[yyy/MM/dd HH:mm:ss.SSS]");
        var repoConfigPath = Path.of("repo-config.json");
        for (var arg : args) {
            if (arg.startsWith("--repo-config=")) {
                var path = arg.substring("--repo-config=".length());
                if (path.isBlank()) {
                    throw new IllegalArgumentException("--repo-config requires a file path");
                }
                repoConfigPath = Path.of(path);
            }
        }
        var run = RunConfig.read(repoConfigPath);
        var config = new Config(run.repoDirectory()).gitRemoteUrl(run.gitRemoteUrl());
        if (run.refreshCache()) {
            FilesUtil.deleteTree(config.cacheDir());
        }
        configureFromModrinth(config, run.mcVersions());
        new XaeroPipeline(config).run();
    }

    private static void configureFromModrinth(Config config, List<String> mcVersions) throws IOException {
        var http = new HttpClientUtil(config.userAgent(), config.apiToken());
        var modrinth = new ModrinthClient(http, config.cacheDir().resolve("modrinth"));
        var policy = ModrinthClient.CachePolicy.FORCE_REFRESH;
        var worldmap = Arrays.asList(modrinth.fetchProjectVersions("xaeros-world-map", policy));
        var minimap = Arrays.asList(modrinth.fetchProjectVersions("xaeros-minimap", policy));

        NodeSpec forgeBase = null;
        if (mcVersions.contains("1.12.2")) {
            var forgeNodes = new ModrinthGraphBuilder(worldmap, minimap)
                    .loader(ModLoader.FORGE)
                    .pairingWindow(Duration.ofDays(1))
                    .build(List.of("1.12.2"));
            var xaerolib = Arrays.asList(modrinth.fetchProjectVersions("xaerolib", policy));
            forgeNodes = XaerolibModrinthResolver.attachRequiredForge1122Dependencies(forgeNodes, xaerolib);
            forgeNodes.forEach(config::addNode);
            forgeBase = forgeNodes.getFirst();
        }

        var fabricVersions = mcVersions.stream().filter(version -> !version.equals("1.12.2")).toList();
        if (!fabricVersions.isEmpty()) {
            applyFabricApiVersions(config, modrinth.fetchProjectVersions("fabric-api", policy), fabricVersions);
            new ModrinthGraphBuilder(worldmap, minimap)
                    .loader(ModLoader.FABRIC)
                    .branchBase(forgeBase)
                    .pairingWindow(Duration.ofDays(1))
                    .build(fabricVersions)
                    .forEach(config::addNode);
        }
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
