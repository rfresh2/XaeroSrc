package xaero.src.pipeline.download;

import xaero.src.pipeline.ArtifactPaths;
import xaero.src.pipeline.download.MojangMetadata.Download;
import xaero.src.pipeline.download.MojangMetadata.VersionDetails;
import xaero.src.pipeline.download.MojangMetadata.VersionManifest;
import xaero.src.pipeline.download.MojangMetadata.VersionRef;

import java.nio.file.Path;
import java.util.List;

public final class MinecraftDownloader {
    private final MojangMetadataSource metadataClient;
    private final Downloader downloader;

    public MinecraftDownloader(MojangMetadataSource metadataClient, Downloader downloader) {
        this.metadataClient = metadataClient;
        this.downloader = downloader;
    }

    public MinecraftArtifacts download(String mcVersion, ArtifactPaths artifacts) throws Exception {
        VersionManifest manifest = metadataClient.fetchManifest();
        VersionRef ref = manifest.versions.stream()
                .filter(v -> mcVersion.equals(v.id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown MC version: " + mcVersion));

        VersionDetails details = metadataClient.fetchVersionDetails(ref);
        Download client = details.downloads.client;
        Path clientJar = artifacts.mcDir().resolve(mcVersion + "-client.jar");
        downloader.downloadIfMissing(client.url, clientJar);

        List<LibraryDownload> libraries = LibraryResolver.resolveDownloads(details.libraries);
        for (LibraryDownload library : libraries) {
            Path target = artifacts.librariesDir().resolve(library.relativePath());
            downloader.downloadIfMissing(library.url(), target);
        }

        return new MinecraftArtifacts(mcVersion, clientJar, artifacts.librariesDir(), details.javaVersion.majorVersion);
    }
}
