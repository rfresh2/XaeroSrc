package xaero.src.pipeline.download;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.src.model.NodeSpec;
import xaero.src.pipeline.ArtifactPaths;

import java.nio.file.Path;

public final class ModDownloader {
    private static final Logger log = LoggerFactory.getLogger(ModDownloader.class);
    private final Downloader downloader;

    public ModDownloader(Downloader downloader) {
        this.downloader = downloader;
    }

    public ModArtifacts download(NodeSpec node, ArtifactPaths artifacts) throws Exception {
        String mc = node.mcVersion();
        log.info("mod download start (MC {} worldmap {} minimap {})", mc, node.worldmapVersion(), node.minimapVersion());

        Path minimapJar = artifacts.modsDir().resolve("minimap").resolve(mc + "-" + node.minimapVersion() + ".jar");
        Path worldmapJar = artifacts.modsDir().resolve("worldmap").resolve(mc + "-" + node.worldmapVersion() + ".jar");

        String minimapUrl = node.minimapUrl() != null ? node.minimapUrl() : ModUrls.minimapUrl(mc, node.minimapVersion(), node.loader());
        String worldmapUrl = node.worldmapUrl() != null ? node.worldmapUrl() : ModUrls.worldmapUrl(mc, node.worldmapVersion(), node.loader());

        downloader.downloadIfMissing(minimapUrl, minimapJar);
        downloader.downloadIfMissing(worldmapUrl, worldmapJar);

        Path xaerolibJar = null;
        if (node.xaerolibUrl() != null && !node.xaerolibUrl().isBlank()) {
            String xaerolibVersion = node.xaerolibVersion();
            if (xaerolibVersion == null || xaerolibVersion.isBlank()) {
                throw new IllegalArgumentException("XaeroLib URL requires a version for " + node.id());
            }
            xaerolibJar = artifacts.modsDir()
                    .resolve("xaerolib")
                    .resolve(node.loader().id() + "-" + mc + "-" + xaerolibVersion + ".jar");
            downloader.downloadIfMissing(node.xaerolibUrl(), xaerolibJar);
        }

        log.info("mod download done (MC {} worldmap {} minimap {})", mc, node.worldmapVersion(), node.minimapVersion());
        return new ModArtifacts(minimapJar, worldmapJar, xaerolibJar);
    }
}
