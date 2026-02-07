package xaero.src.pipeline;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import xaero.src.pipeline.download.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MojangMetadataIntegrationTest {

    @Test
    @Tag("integration")
    public void downloadsClientJarAndOneLibraryFromRealMetadata() throws Exception {
        MojangMetadataClient client = new MojangMetadataClient(new xaero.src.pipeline.download.HttpClientUtil("test", null));
        MojangMetadata.VersionManifest manifest = client.fetchManifest();

        MojangMetadata.VersionRef ref = manifest.versions.stream()
                .filter(v -> "1.20.1".equals(v.id))
                .findFirst()
                .orElseThrow();

        MojangMetadata.VersionDetails details = client.fetchVersionDetails(ref);
        assertNotNull(details.downloads);
        assertNotNull(details.downloads.client);
        assertNotNull(details.downloads.client.url);
        assertTrue(details.libraries != null && !details.libraries.isEmpty());

        List<LibraryDownload> libraries = LibraryResolver.resolveDownloads(details.libraries);
        assertTrue(!libraries.isEmpty());

        Path tmp = Files.createTempDirectory("xaero-integration");
        ArtifactPaths artifacts = new ArtifactPaths(tmp.resolve("artifacts"));
        Downloader downloader = new Downloader(new xaero.src.pipeline.download.HttpClientUtil("test", null));

        Path clientJar = artifacts.mcDir().resolve("1.20.1-client.jar");
        downloader.downloadIfMissing(details.downloads.client.url, clientJar);
        assertTrue(Files.exists(clientJar));

        LibraryDownload lib = libraries.get(0);
        Path libPath = artifacts.librariesDir().resolve(lib.relativePath());
        downloader.downloadIfMissing(lib.url(), libPath);
        assertTrue(Files.exists(libPath));
    }
}
