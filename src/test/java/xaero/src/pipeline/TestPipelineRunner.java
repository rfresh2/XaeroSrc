package xaero.src.pipeline;

import xaero.src.model.NodeGraph;
import xaero.src.model.NodeSpec;
import xaero.src.pipeline.decompile.Decompiler;
import xaero.src.pipeline.download.*;
import xaero.src.pipeline.mappings.MappingsService;
import xaero.src.pipeline.remap.Remapper;
import xaero.src.plan.BranchPlan;
import xaero.src.plan.BranchPlanner;
import xaero.src.util.FilesUtil;
import xaero.src.util.MinecraftVersionFeatures;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TestPipelineRunner {
    private TestPipelineRunner() {}

    public static void run(XaeroPipeline pipeline, Downloader downloader, MojangMetadataSource metadataSource) {
        NodeGraph graph = NodeGraph.build(((XaeroPipelineAccessor) pipeline).getConfig().nodes());
        List<BranchPlan> plans = BranchPlanner.planByMcVersion(graph.topoOrder());

        MinecraftDownloader mcDownloader = new MinecraftDownloader(metadataSource, downloader);
        ModDownloader modDownloader = new ModDownloader(downloader);
        MappingsService mappingsService = new MappingsService(downloader);
        Remapper remapper = new Remapper();
        Decompiler decompiler = new Decompiler();

        Map<String, MinecraftArtifacts> mcCache = new HashMap<>();
        Map<String, Path> mappingsCache = new HashMap<>();

        ArtifactPaths artifacts = pipeline.artifacts();

        for (BranchPlan plan : plans) {
            for (NodeSpec node : plan.nodes()) {
                boolean requiresMappings = MinecraftVersionFeatures.requiresMappings(node.mcVersion());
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

                Path mappingsTiny = null;
                if (requiresMappings) {
                    mappingsTiny = mappingsCache.computeIfAbsent(node.mcVersion(), mc -> {
                        try {
                            Path prebuilt = artifacts.mappingsDir().resolve(mc + "-intermediary-to-mojmap.tiny");
                            if (java.nio.file.Files.exists(prebuilt)) {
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
                libClasspath.add(mcArtifacts.clientJar());

                ModArtifacts mods = new ModArtifacts(
                        artifacts.modsDir().resolve("minimap").resolve(node.mcVersion() + "-" + node.minimapVersion() + ".jar"),
                        artifacts.modsDir().resolve("worldmap").resolve(node.mcVersion() + "-" + node.worldmapVersion() + ".jar"),
                        null
                );

                XaerolibBundledResolver.Resolution bundledXaerolib;
                try {
                    bundledXaerolib = XaerolibBundledResolver.resolve(
                            List.of(mods.minimapJar(), mods.worldmapJar()),
                            artifacts.modsDir().resolve("xaerolib")
                    );
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                Path xaerolibJar = bundledXaerolib == null ? null : bundledXaerolib.jarPath();

                Path remappedMinimap = artifacts.remappedDir().resolve("minimap").resolve(node.id() + "-minimap.jar");
                Path remappedWorldmap = artifacts.remappedDir().resolve("worldmap").resolve(node.id() + "-worldmap.jar");
                Path remappedXaerolib = xaerolibJar == null ? null : artifacts.remappedDir().resolve("xaerolib").resolve(node.id() + "-xaerolib.jar");

                try {
                    if (requiresMappings) {
                        if (xaerolibJar != null) {
                            remapper.remapJarWithResources(xaerolibJar, remappedXaerolib, mappingsTiny, libClasspath);
                        }
                        remapper.remapJarWithResources(mods.minimapJar(), remappedMinimap, mappingsTiny, libClasspath);
                        remapper.remapJarWithResources(mods.worldmapJar(), remappedWorldmap, mappingsTiny, libClasspath);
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
            }
        }
    }
}
