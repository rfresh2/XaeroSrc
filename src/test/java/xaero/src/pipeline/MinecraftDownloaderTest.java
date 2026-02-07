package xaero.src.pipeline;

import org.junit.jupiter.api.Test;
import xaero.src.pipeline.download.MinecraftArtifacts;
import xaero.src.pipeline.download.MinecraftDownloader;
import xaero.src.testutil.FakeDownloader;
import xaero.src.testutil.FakeMojangMetadata;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MinecraftDownloaderTest {

    @Test
    public void downloadsClientJarAndLibraries() throws Exception {
        Path tmp = Files.createTempDirectory("xaero-test");
        ArtifactPaths artifacts = new ArtifactPaths(tmp.resolve("artifacts"));

        FakeDownloader downloader = new FakeDownloader();
        FakeMojangMetadata metadata = new FakeMojangMetadata("1.20.1");

        MinecraftDownloader mcDownloader = new MinecraftDownloader(metadata, downloader);
        MinecraftArtifacts result = mcDownloader.download("1.20.1", artifacts);

        Path expectedClient = artifacts.mcDir().resolve("1.20.1-client.jar");
        assertEquals(expectedClient, result.clientJar());
        assertTrue(Files.exists(expectedClient));

        Path expectedLib = artifacts.librariesDir().resolve("com/example/lib/1.0/lib-1.0.jar");
        assertTrue(Files.exists(expectedLib));

        assertEquals(2, downloader.urls().size());
    }
}
