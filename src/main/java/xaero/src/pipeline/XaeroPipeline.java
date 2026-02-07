package xaero.src.pipeline;

import org.eclipse.jgit.lib.ObjectId;
import xaero.src.config.Config;
import xaero.src.model.NodeGraph;
import xaero.src.model.NodeSpec;
import xaero.src.pipeline.decompile.DecompiledMerger;
import xaero.src.pipeline.decompile.Decompiler;
import xaero.src.pipeline.download.*;
import xaero.src.pipeline.mappings.MappingsService;
import xaero.src.pipeline.remap.Remapper;
import xaero.src.pipeline.repo.GitRepoWriter;
import xaero.src.pipeline.repo.GradleTemplateWriter;
import xaero.src.plan.BranchPlan;
import xaero.src.plan.BranchPlanner;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static xaero.src.util.FilesUtil.listJars;

public class XaeroPipeline {
    protected final Config config;
    private final ArtifactPaths artifacts;

    public XaeroPipeline(Config config) {
        this.config = config;
        this.artifacts = new ArtifactPaths(config.cacheDir());
    }

    public void run() {
        if (config.clearCacheOnStart()) {
            try {
                deleteTree(artifacts.root());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        NodeGraph graph = NodeGraph.build(config.nodes());
        List<BranchPlan> plans = BranchPlanner.planByMcVersion(graph.topoOrder());

        xaero.src.pipeline.download.HttpClientUtil http = new xaero.src.pipeline.download.HttpClientUtil(config.userAgent(), config.apiToken());
        Downloader downloader = new Downloader(http);
        MojangMetadataClient metadataClient = new MojangMetadataClient(http);
        MinecraftDownloader mcDownloader = new MinecraftDownloader(metadataClient, downloader);
        ModDownloader modDownloader = new ModDownloader(downloader);
        MappingsService mappingsService = new MappingsService(downloader);
        Remapper remapper = new Remapper();
        Decompiler decompiler = new Decompiler();
        DecompiledMerger merger = new DecompiledMerger();
        GradleTemplateWriter templateWriter = new GradleTemplateWriter(Path.of("src/main/resources/gradle-template"));

        java.util.Map<String, MinecraftArtifacts> mcCache = new java.util.HashMap<>();
        java.util.Map<String, Path> mappingsCache = new java.util.HashMap<>();
        java.util.Map<String, ObjectId> branchHeads = new java.util.HashMap<>();
        java.util.Map<String, ObjectId> nodeCommits = new java.util.HashMap<>();

        GitRepoWriter repoWriter;
        try {
            repoWriter = new GitRepoWriter(config.outputDir());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        for (BranchPlan plan : plans) {
            for (NodeSpec node : plan.nodes()) {
                try {
                    MinecraftArtifacts mcArtifacts = mcCache.computeIfAbsent(node.mcVersion(), mc -> {
                        try {
                            return mcDownloader.download(mc, artifacts);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });

                    try {
                        modDownloader.download(node, artifacts);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    Path mappingsTiny = mappingsCache.computeIfAbsent(node.mcVersion(), mc -> {
                        try {
                            return mappingsService.prepareIntermediaryToMojmap(mc, metadataClient.fetchVersionDetails(
                                    metadataClient.fetchManifest().versions.stream()
                                            .filter(v -> mc.equals(v.id))
                                            .findFirst()
                                            .orElseThrow()
                            ), artifacts);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });

                    Path intermediaryTiny;
                    try {
                        intermediaryTiny = mappingsService.prepareIntermediaryTiny(node.mcVersion(), artifacts);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    Path mcIntermediary = artifacts.remappedDir().resolve("mc").resolve(node.mcVersion() + "-intermediary.jar");
                    try {
                        remapper.remapJar(mcArtifacts.clientJar(), mcIntermediary, intermediaryTiny, "official", "intermediary", java.util.Collections.emptyList());
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    List<Path> libClasspath;
                    try {
                        libClasspath = listJars(mcArtifacts.librariesDir());
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    libClasspath.add(mcIntermediary);

                    ModArtifacts mods = new ModArtifacts(
                            artifacts.modsDir().resolve("minimap").resolve(node.mcVersion() + "-" + node.minimapVersion() + ".jar"),
                            artifacts.modsDir().resolve("worldmap").resolve(node.mcVersion() + "-" + node.worldmapVersion() + ".jar"),
                            node.xaerolibVersion() == null ? null : artifacts.modsDir().resolve("xaerolib").resolve(node.mcVersion() + "-" + node.xaerolibVersion() + ".jar")
                    );

                    Path remappedMinimap = artifacts.remappedDir().resolve("minimap").resolve(node.id() + "-minimap.jar");
                    Path remappedWorldmap = artifacts.remappedDir().resolve("worldmap").resolve(node.id() + "-worldmap.jar");
                    Path remappedXaerolib = node.xaerolibVersion() == null ? null : artifacts.remappedDir().resolve("xaerolib").resolve(node.id() + "-xaerolib.jar");

                    try {
                        if (mods.xaerolibJar() != null) {
                            remapper.remapJar(mods.xaerolibJar(), remappedXaerolib, mappingsTiny, libClasspath);
                        }
                        List<Path> modClasspath = new java.util.ArrayList<>(libClasspath);
                        if (mods.xaerolibJar() != null) {
                            modClasspath.add(mods.xaerolibJar());
                        }
                        remapper.remapJar(mods.minimapJar(), remappedMinimap, mappingsTiny, modClasspath);
                        remapper.remapJar(mods.worldmapJar(), remappedWorldmap, mappingsTiny, modClasspath);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    List<Path> decompileClasspath = new java.util.ArrayList<>(libClasspath);
                    if (remappedXaerolib != null) {
                        decompileClasspath.add(remappedXaerolib);
                    }

                    Path decompiledMinimap = artifacts.decompiledDir().resolve("minimap").resolve(node.id() + "-minimap.jar");
                    Path decompiledWorldmap = artifacts.decompiledDir().resolve("worldmap").resolve(node.id() + "-worldmap.jar");
                    Path decompiledXaerolib = remappedXaerolib == null ? null : artifacts.decompiledDir().resolve("xaerolib").resolve(node.id() + "-xaerolib.jar");

                    try {
                        if (remappedXaerolib != null) {
                            decompiler.decompileJar(remappedXaerolib, decompiledXaerolib, decompileClasspath, mappingsTiny);
                        }
                        decompiler.decompileJar(remappedMinimap, decompiledMinimap, decompileClasspath, mappingsTiny);
                        decompiler.decompileJar(remappedWorldmap, decompiledWorldmap, decompileClasspath, mappingsTiny);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    try {
                        Path staging = Path.of("build", "staging", node.id());

                        List<Path> decompiledList;
                        if (decompiledXaerolib != null) {
                            decompiledList = List.of(decompiledXaerolib, decompiledMinimap, decompiledWorldmap);
                        } else {
                            decompiledList = List.of(decompiledMinimap, decompiledWorldmap);
                        }
                        merger.mergeToGradleProject(staging, decompiledList);
                        List<Path> jarPaths;
                        if (mods.xaerolibJar() != null) {
                            jarPaths = List.of(mods.xaerolibJar(), mods.minimapJar(), mods.worldmapJar());
                        } else {
                            jarPaths = List.of(mods.minimapJar(), mods.worldmapJar());
                        }
                        merger.copyResourcesFromJars(staging.resolve("src/main/resources"), jarPaths);

                        Map<String, String> templateValues = new java.util.HashMap<>();
                        templateValues.put("minecraft_version", node.mcVersion());
                        templateValues.put("java_version", Integer.toString(mcArtifacts.javaMajor()));
                        String fabricApi = config.fabricApiVersions().getOrDefault(node.mcVersion(), "");
                        templateValues.put("fabric_api_version", fabricApi);
                        templateWriter.writeTo(staging, templateValues);

                        String branchName = node.mcVersion();
                        ObjectId startPoint = branchHeads.get(node.mcVersion());
                        if (startPoint == null) {
                            if (node.parentId() != null) {
                                startPoint = nodeCommits.get(node.parentId());
                            }
                            if (startPoint == null) {
                                startPoint = repoWriter.resolve("HEAD");
                            }
                        }
                        repoWriter.checkoutBranch(branchName, startPoint);
                        repoWriter.clearWorkingTree();
                        repoWriter.copyFrom(staging);
                        repoWriter.commitAll("Xaero " + node.mcVersion() + " worldmap " + node.worldmapVersion() + " minimap " + node.minimapVersion()
                                + (node.xaerolibVersion() == null ? "" : " xaerolib " + node.xaerolibVersion()));
                        ObjectId commitId = repoWriter.resolve("HEAD");
                        branchHeads.put(node.mcVersion(), commitId);
                        nodeCommits.put(node.id(), commitId);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    System.out.println("[pipeline] remapped + decompiled + committed " + node.id() + " (MC " + mcArtifacts.mcVersion() + ")");
                } catch (RuntimeException ex) {
                    throw ex;
                }
            }
        }

        repoWriter.close();
    }

    public ArtifactPaths artifacts() {
        return artifacts;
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
}
