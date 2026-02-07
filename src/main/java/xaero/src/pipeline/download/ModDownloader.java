package xaero.src.pipeline.download;

import xaero.src.model.NodeSpec;
import xaero.src.pipeline.ArtifactPaths;

import java.nio.file.Path;

public final class ModDownloader {
    private final Downloader downloader;

    public ModDownloader(Downloader downloader) {
        this.downloader = downloader;
    }

    public ModArtifacts download(NodeSpec node, ArtifactPaths artifacts) throws Exception {
        String mc = node.mcVersion();

        Path minimapJar = artifacts.modsDir().resolve("minimap").resolve(mc + "-" + node.minimapVersion() + ".jar");
        Path worldmapJar = artifacts.modsDir().resolve("worldmap").resolve(mc + "-" + node.worldmapVersion() + ".jar");

        String minimapUrl = node.minimapUrl() != null ? node.minimapUrl() : ModUrls.minimapUrl(mc, node.minimapVersion());
        String worldmapUrl = node.worldmapUrl() != null ? node.worldmapUrl() : ModUrls.worldmapUrl(mc, node.worldmapVersion());

        downloader.downloadIfMissing(minimapUrl, minimapJar);
        downloader.downloadIfMissing(worldmapUrl, worldmapJar);

        Path xaerolibJar = null;
        if (node.xaerolibVersion() != null) {
            xaerolibJar = artifacts.modsDir().resolve("xaerolib").resolve(mc + "-" + node.xaerolibVersion() + ".jar");
            String xaerolibUrl = node.xaerolibUrl() != null ? node.xaerolibUrl() : ModUrls.xaerolibUrl(mc, node.xaerolibVersion());
            downloader.downloadIfMissing(xaerolibUrl, xaerolibJar);
        }

        return new ModArtifacts(minimapJar, worldmapJar, xaerolibJar);
    }
}
