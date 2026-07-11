package xaero.src.pipeline;

import org.eclipse.jgit.lib.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import xaero.src.util.MinecraftVersionFeatures;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static xaero.src.util.FilesUtil.listJars;

public class XaeroPipeline {
    protected final Config config;
    private final ArtifactPaths artifacts;
    private static final Logger log = LoggerFactory.getLogger(XaeroPipeline.class);

    public XaeroPipeline(Config config) {
        this.config = config;
        this.artifacts = new ArtifactPaths(config.cacheDir());
    }

    public void run() {
        log.info("pipeline start (nodes {})", config.nodes().size());
        if (config.clearCacheOnStart()) {
            try {
                deleteTree(artifacts.root());
                log.info("cache cleared at {}", artifacts.root());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        NodeGraph graph = NodeGraph.build(config.nodes());
        List<NodeSpec> orderedNodes = graph.topoOrder();
        log.info("pipeline planned nodes {}", orderedNodes.size());

        HttpClientUtil http = new HttpClientUtil(config.userAgent(), config.apiToken());
        Downloader downloader = new Downloader(http);
        MojangMetadataClient metadataClient = new MojangMetadataClient(http);
        MinecraftDownloader mcDownloader = new MinecraftDownloader(metadataClient, downloader);
        ModDownloader modDownloader = new ModDownloader(downloader);
        MappingsService mappingsService = new MappingsService(downloader);
        McpMappingsService mcpMappingsService = new McpMappingsService(downloader);
        Remapper remapper = new Remapper();
        Decompiler decompiler = new Decompiler();
        DecompiledMerger merger = new DecompiledMerger();
        GradleTemplateWriter fabricTemplateWriter = new GradleTemplateWriter(Path.of("src/main/resources/gradle-template"));
        GradleTemplateWriter forgeTemplateWriter = new GradleTemplateWriter(Path.of("src/main/resources/forgegradle-template"));

        java.util.Map<String, MinecraftArtifacts> mcCache = new java.util.HashMap<>();
        java.util.Map<String, Path> mappingsCache = new java.util.HashMap<>();
        java.util.Map<String, McpMappingsService.Mappings> mcpMappingsCache = new java.util.HashMap<>();
        java.util.Map<String, ObjectId> branchHeads = new java.util.HashMap<>();
        java.util.Map<String, ObjectId> nodeCommits = new java.util.HashMap<>();

        try {
            deleteTree(config.outputDir());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        GitRepoWriter repoWriter;
        try {
            repoWriter = new GitRepoWriter(config.outputDir());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        for (NodeSpec node : orderedNodes) {
            try {
                log.info("node start {} (MC {})", node.id(), node.mcVersion());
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
                                    java.util.Collections.emptyList(),
                                    false
                            );
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        mcClasspathJar = mcSrg;
                    } else if (requiresMappings) {
                        mappingsTiny = mappingsCache.computeIfAbsent(node.mcVersion(), mc -> {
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
                            remapper.remapJar(mcArtifacts.clientJar(), mcIntermediary, intermediaryTiny, "official", "intermediary", java.util.Collections.emptyList(), false);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                        mcClasspathJar = mcIntermediary;
                    } else {
                        log.info("skipping mappings/remap for MC {}", node.mcVersion());
                    }

                    List<Path> libClasspath;
                    try {
                        libClasspath = listJars(mcArtifacts.librariesDir());
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    libClasspath.add(mcClasspathJar);

                    Path xaerolibJar = mods.xaerolibJar();
                    if (xaerolibJar != null) {
                        log.info("external xaerolib {} selected for {}", node.xaerolibVersion(), node.id());
                    } else {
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
                        String xaerolibVersion = bundledXaerolib == null ? null : bundledXaerolib.version();
                        if (xaerolibVersion != null) {
                            log.info("bundled xaerolib {} detected for {}", xaerolibVersion, node.id());
                        }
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
                            List<Path> modClasspath = new java.util.ArrayList<>(libClasspath);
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
                            List<Path> modClasspath = new java.util.ArrayList<>(libClasspath);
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
                        deleteTree(staging);

                        List<Path> decompiledList;
                        if (decompiledXaerolib != null) {
                            decompiledList = List.of(decompiledXaerolib, decompiledMinimap, decompiledWorldmap);
                        } else {
                            decompiledList = List.of(decompiledMinimap, decompiledWorldmap);
                        }
                        merger.mergeToGradleProject(staging, decompiledList);
                        List<Path> jarPaths;
                        if (remappedXaerolib != null) {
                            jarPaths = List.of(remappedXaerolib, remappedMinimap, remappedWorldmap);
                        } else {
                            jarPaths = List.of(remappedMinimap, remappedWorldmap);
                        }
                        merger.copyResourcesFromJars(staging.resolve("src/main/resources"), jarPaths);

                        Map<String, String> templateValues = new java.util.HashMap<>();
                        templateValues.put("minecraft_version", node.mcVersion());
                        templateValues.put("java_version", Integer.toString(
                                MinecraftVersionFeatures.outputJavaMajor(node.loader(), node.mcVersion(), mcArtifacts.javaMajor())
                        ));
                        if (forge1122) {
                            forgeTemplateWriter.writeTo(staging, templateValues);
                        } else {
                            String fabricApi = config.fabricApiVersions().getOrDefault(node.mcVersion(), "");
                            templateValues.put("fabric_api_version", fabricApi);
                            templateValues.put("loom_plugin_id", requiresMappings ? "net.fabricmc.fabric-loom-remap" : "net.fabricmc.fabric-loom");
                            templateValues.put("mappings_dependency", requiresMappings ? "mappings(loom.officialMojangMappings())" : "");
                            templateValues.put("mod_impl", requiresMappings ? "modImplementation" : "implementation");
                            fabricTemplateWriter.writeTo(staging, templateValues);
                        }

                        String branchName = node.mcVersion();
                        ObjectId startPoint = branchHeads.get(branchName);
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

                    log.info("pipeline committed {} (MC {})", node.id(), mcArtifacts.mcVersion());
            } catch (RuntimeException ex) {
                throw ex;
            }
        }

        log.info("pipeline done");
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
