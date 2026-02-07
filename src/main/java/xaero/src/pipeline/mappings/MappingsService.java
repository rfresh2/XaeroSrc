package xaero.src.pipeline.mappings;

import net.fabricmc.loom.util.FileSystemUtil;
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.mappingio.format.proguard.ProGuardFileReader;
import net.fabricmc.mappingio.format.tiny.Tiny2FileWriter;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.src.pipeline.ArtifactPaths;
import xaero.src.pipeline.download.Downloader;
import xaero.src.pipeline.download.MojangMetadata;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MappingsService {
    private static final String INTERMEDIARY_BASE = "https://maven.fabricmc.net/net/fabricmc/intermediary/";
    private static final Logger log = LoggerFactory.getLogger(MappingsService.class);

    private final Downloader downloader;

    public MappingsService(Downloader downloader) {
        this.downloader = downloader;
    }

    public Path prepareIntermediaryToMojmap(String mcVersion, MojangMetadata.VersionDetails details, ArtifactPaths artifacts) throws Exception {
        log.info("mappings start (MC {})", mcVersion);
        Path output = artifacts.mappingsDir().resolve(mcVersion + "-intermediary-to-mojmap.tiny");
        if (Files.exists(output) && Files.size(output) > 0) {
            log.debug("mappings cache hit (MC {})", mcVersion);
            return output;
        }

        Files.createDirectories(artifacts.mappingsDir());

        Path intermediaryTiny = prepareIntermediaryTiny(mcVersion, artifacts);
        Path clientMappings = downloadClientMappings(mcVersion, details, artifacts);
        Path serverMappings = downloadServerMappings(mcVersion, details, artifacts);

        MemoryMappingTree tree = new MemoryMappingTree();
        net.fabricmc.mappingio.MappingReader.read(intermediaryTiny, tree);

        if (clientMappings != null) {
            try (BufferedReader reader = Files.newBufferedReader(clientMappings, StandardCharsets.UTF_8)) {
                ProGuardFileReader.read(reader, "named", "official", new MappingSourceNsSwitch(tree, "official"));
            }
        }
        if (serverMappings != null) {
            try (BufferedReader reader = Files.newBufferedReader(serverMappings, StandardCharsets.UTF_8)) {
                ProGuardFileReader.read(reader, "named", "official", new MappingSourceNsSwitch(tree, "official"));
            }
        }

        try (var writer = new Tiny2FileWriter(Files.newBufferedWriter(output, StandardCharsets.UTF_8), false)) {
            tree.accept(new MappingSourceNsSwitch(writer, "intermediary", true));
        }

        log.info("mappings done (MC {})", mcVersion);
        return output;
    }

    public Path prepareIntermediaryTiny(String mcVersion, ArtifactPaths artifacts) throws Exception {
        Path jarPath = artifacts.mappingsDir().resolve("intermediary-" + mcVersion + "-v2.jar");
        String jarUrl = INTERMEDIARY_BASE + mcVersion + "/intermediary-" + mcVersion + "-v2.jar";
        downloader.downloadIfMissing(jarUrl, jarPath);

        Path tinyPath = artifacts.mappingsDir().resolve("intermediary-" + mcVersion + ".tiny");
        if (Files.exists(tinyPath) && Files.size(tinyPath) > 0) {
            return tinyPath;
        }

        try (FileSystemUtil.Delegate fs = FileSystemUtil.getJarFileSystem(jarPath, false)) {
            Path mappingEntry = fs.get().getPath("mappings", "mappings.tiny");
            Files.copy(mappingEntry, tinyPath);
        }

        return tinyPath;
    }

    private Path downloadClientMappings(String mcVersion, MojangMetadata.VersionDetails details, ArtifactPaths artifacts) throws Exception {
        if (details.downloads == null || details.downloads.clientMappings == null) {
            return null;
        }
        Path client = artifacts.mappingsDir().resolve(mcVersion + "-client.txt");
        downloader.downloadIfMissing(details.downloads.clientMappings.url, client);
        return client;
    }

    private Path downloadServerMappings(String mcVersion, MojangMetadata.VersionDetails details, ArtifactPaths artifacts) throws Exception {
        if (details.downloads == null || details.downloads.serverMappings == null) {
            return null;
        }
        Path server = artifacts.mappingsDir().resolve(mcVersion + "-server.txt");
        downloader.downloadIfMissing(details.downloads.serverMappings.url, server);
        return server;
    }
}
