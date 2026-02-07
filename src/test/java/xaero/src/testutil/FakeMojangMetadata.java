package xaero.src.testutil;

import xaero.src.pipeline.download.MojangMetadata;
import xaero.src.pipeline.download.MojangMetadataSource;

import java.util.ArrayList;

public final class FakeMojangMetadata implements MojangMetadataSource {
    private final MojangMetadata.VersionManifest manifest;
    private final MojangMetadata.VersionDetails details;

    public FakeMojangMetadata(String mcVersion) {
        manifest = new MojangMetadata.VersionManifest();
        manifest.versions = new ArrayList<>();
        MojangMetadata.VersionRef ref = new MojangMetadata.VersionRef();
        ref.id = mcVersion;
        ref.url = "https://example.test/" + mcVersion + ".json";
        manifest.versions.add(ref);

        details = new MojangMetadata.VersionDetails();
        details.downloads = new MojangMetadata.Downloads();
        details.downloads.client = new MojangMetadata.Download();
        details.downloads.client.url = "https://example.test/client.jar";
        details.downloads.client.sha1 = "";

        details.downloads.clientMappings = new MojangMetadata.Download();
        details.downloads.clientMappings.url = "https://example.test/client.txt";
        details.downloads.serverMappings = new MojangMetadata.Download();
        details.downloads.serverMappings.url = "https://example.test/server.txt";

        details.libraries = new ArrayList<>();
        MojangMetadata.Library lib = new MojangMetadata.Library();
        lib.name = "com.example:lib:1.0";
        lib.downloads = new MojangMetadata.LibraryDownloads();
        lib.downloads.artifact = new MojangMetadata.Download();
        lib.downloads.artifact.url = "https://libraries.minecraft.net/libraries/com/example/lib/1.0/lib-1.0.jar";
        details.libraries.add(lib);

        details.javaVersion = new MojangMetadata.JavaVersion();
        details.javaVersion.majorVersion = 17;
    }

    @Override
    public MojangMetadata.VersionManifest fetchManifest() {
        return manifest;
    }

    @Override
    public MojangMetadata.VersionDetails fetchVersionDetails(MojangMetadata.VersionRef ref) {
        return details;
    }
}
