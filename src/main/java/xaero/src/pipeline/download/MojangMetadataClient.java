package xaero.src.pipeline.download;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import xaero.src.pipeline.download.MojangMetadata.VersionDetails;
import xaero.src.pipeline.download.MojangMetadata.VersionManifest;
import xaero.src.pipeline.download.MojangMetadata.VersionRef;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class MojangMetadataClient implements MojangMetadataSource {
    private static final String MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    private final HttpClientUtil http;
    private final Gson gson;

    public MojangMetadataClient(HttpClientUtil http) {
        this.http = http;
        this.gson = new GsonBuilder().create();
    }

    @Override
    public VersionManifest fetchManifest() throws IOException, InterruptedException {
        HttpRequest request = http.newRequest(MANIFEST_URL, Duration.ofMinutes(1)).build();
        HttpResponse<java.io.InputStream> response = http.client().send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Failed to fetch manifest (HTTP " + response.statusCode() + ")");
        }
        try (InputStreamReader reader = new InputStreamReader(response.body(), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, VersionManifest.class);
        }
    }

    @Override
    public VersionDetails fetchVersionDetails(VersionRef ref) throws IOException, InterruptedException {
        HttpRequest request = http.newRequest(ref.url, Duration.ofMinutes(1)).build();
        HttpResponse<java.io.InputStream> response = http.client().send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Failed to fetch version details (HTTP " + response.statusCode() + ")");
        }
        try (InputStreamReader reader = new InputStreamReader(response.body(), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, VersionDetails.class);
        }
    }
}
