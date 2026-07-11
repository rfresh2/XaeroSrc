package xaero.src.pipeline;

import org.eclipse.jgit.lib.ObjectId;
import xaero.src.config.Config;
import xaero.src.model.ModLoader;
import xaero.src.model.NodeGraph;
import xaero.src.model.NodeSpec;
import xaero.src.pipeline.decompile.DecompiledMerger;
import xaero.src.pipeline.decompile.Decompiler;
import xaero.src.pipeline.download.*;
import xaero.src.pipeline.mappings.MappingsService;
import xaero.src.pipeline.mappings.McpMappingsService;
import xaero.src.pipeline.remap.Remapper;
import xaero.src.pipeline.repo.GitRepoWriter;
import xaero.src.pipeline.repo.GradleTemplateWriter;
import xaero.src.util.FilesUtil;
import xaero.src.util.MinecraftVersionFeatures;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TestPipelineRunner {
    private TestPipelineRunner() {}

    public static void run(XaeroPipeline pipeline, Downloader downloader, MojangMetadataSource metadataSource) {
        Config config = ((XaeroPipelineAccessor) pipeline).getConfig();
        NodeGraph graph = NodeGraph.build(config.nodes());
        List<NodeSpec> orderedNodes = graph.topoOrder();

        MinecraftDownloader mcDownloader = new MinecraftDownloader(metadataSource, downloader);
        ModDownloader modDownloader = new ModDownloader(downloader);
        MappingsService mappingsService = new MappingsService(downloader);
        McpMappingsService mcpMappingsService = new McpMappingsService(downloader);
        Remapper remapper = new Remapper();
        Decompiler decompiler = new Decompiler();
        DecompiledMerger merger = new DecompiledMerger();
        GradleTemplateWriter fabricTemplateWriter = new GradleTemplateWriter(Path.of("src/main/resources/gradle-template"));
        GradleTemplateWriter forgeTemplateWriter = new GradleTemplateWriter(Path.of("src/main/resources/forgegradle-template"));

        Map<String, MinecraftArtifacts> mcCache = new HashMap<>();
        Map<String, Path> mappingsCache = new HashMap<>();
        Map<String, McpMappingsService.Mappings> mcpMappingsCache = new HashMap<>();
        Map<String, ObjectId> branchHeads = new HashMap<>();
        Map<String, ObjectId> nodeCommits = new HashMap<>();

        ArtifactPaths artifacts = pipeline.artifacts();
        GitRepoWriter repoWriter;
        try {
            deleteTree(config.outputDir());
            repoWriter = new GitRepoWriter(config.outputDir());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        try {
            for (NodeSpec node : orderedNodes) {
                    boolean forge1122 = MinecraftVersionFeatures.isForge1122(node.loader(), node.mcVersion());
                    if (node.loader() == ModLoader.FORGE && !forge1122) {
                        throw new IllegalArgumentException("Only Forge 1.12.2 is supported: " + node.mcVersion());
                    }
                    boolean requiresMappings = !forge1122 && MinecraftVersionFeatures.requiresMappings(node.mcVersion());
                    MinecraftArtifacts mcArtifacts = mcCache.computeIfAbsent(node.mcVersion(), mc -> {
                        try {
                            return mcDownloader.download(mc, artifacts);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });

                    ModArtifacts mods;
                    try {
                        mods = modDownloader.download(node, artifacts);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    Path mappingsTiny = null;
                    Path mcClasspathJar = mcArtifacts.clientJar();
                    if (forge1122) {
                        McpMappingsService.Mappings mcpMappings = mcpMappingsCache.computeIfAbsent(node.mcVersion(), mc -> {
                            try {
                                return mcpMappingsService.prepare1122(mcArtifacts.clientJar(), artifacts);
                            } catch (Exception e) {
                                throw new RuntimeException(e);
                            }
                        });
                        mappingsTiny = mcpMappings.srgToNamedTiny();
                        Path mcSrg = artifacts.remappedDir().resolve("mc").resolve(node.mcVersion() + "-srg.jar");
                        try {
                            remapper.remapJar(
                                    mcArtifacts.clientJar(),
                                    mcSrg,
                                    mcpMappings.officialToSrgTiny(),
                                    "official",
                                    "srg",
                                    List.of(),
                                    false
                            );
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        mcClasspathJar = mcSrg;
                    } else if (requiresMappings) {
                        mappingsTiny = mappingsCache.computeIfAbsent(node.mcVersion(), mc -> {
                            try {
                                Path prebuilt = artifacts.mappingsDir().resolve(mc + "-intermediary-to-mojmap.tiny");
                                if (Files.exists(prebuilt)) {
                                    return prebuilt;
                                }

                                MojangMetadata.VersionManifest manifest = metadataSource.fetchManifest();
                                MojangMetadata.VersionRef ref = manifest.versions.stream()
                                        .filter(v -> mc.equals(v.id))
                                        .findFirst()
                                        .orElseThrow();
                                MojangMetadata.VersionDetails details = metadataSource.fetchVersionDetails(ref);
                                return mappingsService.prepareIntermediaryToMojmap(mc, details, artifacts);
                            } catch (Exception e) {
                                throw new RuntimeException(e);
                            }
                        });
                    }

                    List<Path> libClasspath;
                    try {
                        libClasspath = FilesUtil.listJars(mcArtifacts.librariesDir());
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    libClasspath.add(mcClasspathJar);

                    Path xaerolibJar = mods.xaerolibJar();
                    if (xaerolibJar == null) {
                        XaerolibBundledResolver.Resolution bundledXaerolib;
                        try {
                            bundledXaerolib = XaerolibBundledResolver.resolve(
                                    List.of(mods.minimapJar(), mods.worldmapJar()),
                                    artifacts.modsDir().resolve("xaerolib")
                            );
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        xaerolibJar = bundledXaerolib == null ? null : bundledXaerolib.jarPath();
                    }

                    Path remappedMinimap = artifacts.remappedDir().resolve("minimap").resolve(node.id() + "-minimap.jar");
                    Path remappedWorldmap = artifacts.remappedDir().resolve("worldmap").resolve(node.id() + "-worldmap.jar");
                    Path remappedXaerolib = xaerolibJar == null ? null : artifacts.remappedDir().resolve("xaerolib").resolve(node.id() + "-xaerolib.jar");

                    try {
                        if (forge1122) {
                            if (xaerolibJar != null) {
                                remapper.remapJar(
                                        xaerolibJar,
                                        remappedXaerolib,
                                        mappingsTiny,
                                        "srg",
                                        "named",
                                        libClasspath,
                                        true
                                );
                            }
                            List<Path> modClasspath = new ArrayList<>(libClasspath);
                            if (xaerolibJar != null) {
                                modClasspath.add(xaerolibJar);
                            }
                            remapper.remapJar(
                                    mods.minimapJar(),
                                    remappedMinimap,
                                    mappingsTiny,
                                    "srg",
                                    "named",
                                    modClasspath,
                                    true
                            );
                            remapper.remapJar(
                                    mods.worldmapJar(),
                                    remappedWorldmap,
                                    mappingsTiny,
                                    "srg",
                                    "named",
                                    modClasspath,
                                    true
                            );
                        } else if (requiresMappings) {
                            if (xaerolibJar != null) {
                                remapper.remapJarWithResources(xaerolibJar, remappedXaerolib, mappingsTiny, libClasspath);
                            }
                            List<Path> modClasspath = new ArrayList<>(libClasspath);
                            if (xaerolibJar != null) {
                                modClasspath.add(xaerolibJar);
                            }
                            remapper.remapJarWithResources(mods.minimapJar(), remappedMinimap, mappingsTiny, modClasspath);
                            remapper.remapJarWithResources(mods.worldmapJar(), remappedWorldmap, mappingsTiny, modClasspath);
                        } else {
                            remappedMinimap = mods.minimapJar();
                            remappedWorldmap = mods.worldmapJar();
                            remappedXaerolib = xaerolibJar;
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }

                    List<Path> decompileClasspath = new ArrayList<>(libClasspath);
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
                        Path staging = Path.of("build", "staging-test", node.id());
                        deleteTree(staging);

                        List<Path> decompiledList = decompiledXaerolib == null
                                ? List.of(decompiledMinimap, decompiledWorldmap)
                                : List.of(decompiledXaerolib, decompiledMinimap, decompiledWorldmap);
                        merger.mergeToGradleProject(staging, decompiledList);

                        List<Path> jarPaths = remappedXaerolib == null
                                ? List.of(remappedMinimap, remappedWorldmap)
                                : List.of(remappedXaerolib, remappedMinimap, remappedWorldmap);
                        merger.copyResourcesFromJars(staging.resolve("src/main/resources"), jarPaths);

                        Map<String, String> templateValues = new HashMap<>();
                        templateValues.put("minecraft_version", node.mcVersion());
                        templateValues.put("java_version", Integer.toString(
                                MinecraftVersionFeatures.outputJavaMajor(node.loader(), node.mcVersion(), mcArtifacts.javaMajor())
                        ));
                        if (forge1122) {
                            forgeTemplateWriter.writeTo(staging, templateValues);
                        } else {
                            templateValues.put("fabric_api_version", config.fabricApiVersions().getOrDefault(node.mcVersion(), ""));
                            templateValues.put("loom_plugin_id", requiresMappings ? "net.fabricmc.fabric-loom-remap" : "net.fabricmc.fabric-loom");
                            templateValues.put("mappings_dependency", requiresMappings ? "mappings(loom.officialMojangMappings())" : "");
                            templateValues.put("mod_impl", requiresMappings ? "modImplementation" : "implementation");
                            fabricTemplateWriter.writeTo(staging, templateValues);
                        }

                        String branchName = node.mcVersion();
                        ObjectId startPoint = branchHeads.get(branchName);
                        if (startPoint == null && node.parentId() != null) {
                            startPoint = nodeCommits.get(node.parentId());
                        }
                        if (startPoint == null) {
                            startPoint = repoWriter.resolve("HEAD");
                        }
                        repoWriter.checkoutBranch(branchName, startPoint);
                        repoWriter.clearWorkingTree();
                        repoWriter.copyFrom(staging);
                        repoWriter.commitAll("WM%s MM%s (%s)".formatted(node.worldmapVersion(), node.minimapVersion(), node.mcVersion()), node.commitTime());
                        ObjectId commitId = repoWriter.resolve("HEAD");
                        nodeCommits.put(node.id(), commitId);
                        for (String mcVersion : node.mcVersions()) {
                            branchHeads.put(mcVersion, commitId);
                            repoWriter.setBranchHead(mcVersion, commitId);
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
            }
        } finally {
            repoWriter.close();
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
}
