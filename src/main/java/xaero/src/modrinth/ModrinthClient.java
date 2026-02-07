package xaero.src.modrinth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.src.pipeline.download.HttpClientUtil;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;

public final class ModrinthClient {
    private static final Logger log = LoggerFactory.getLogger(ModrinthClient.class);
    public enum CachePolicy {
        PREFER_CACHE,
        REQUIRE_CACHE,
        FORCE_REFRESH
    }

    private static final String BASE_URL = "https://api.modrinth.com/v2/project/%s/version";

    private final HttpClientUtil http;
    private final Gson gson;
    private final Path cacheDir;
    private final Duration timeout;
    private final Duration minRequestInterval;
    private Instant lastRequestAt;

    public ModrinthClient(HttpClientUtil http, Path cacheDir) {
        this(http, cacheDir, Duration.ofSeconds(30), Duration.ofSeconds(1));
    }

    public ModrinthClient(HttpClientUtil http, Path cacheDir, Duration timeout, Duration minRequestInterval) {
        this.http = http;
        this.cacheDir = cacheDir;
        this.timeout = timeout;
        this.minRequestInterval = minRequestInterval;
        this.gson = new GsonBuilder().create();
    }

    public ModrinthVersion[] fetchProjectVersions(String projectSlug, CachePolicy cachePolicy) throws IOException {
        Path cacheFile = cacheDir.resolve(projectSlug).resolve("versions.json");
        if (cachePolicy != CachePolicy.FORCE_REFRESH && Files.exists(cacheFile)) {
            log.debug("modrinth cache hit {} -> {}", projectSlug, cacheFile);
            return readVersions(cacheFile);
        }

        if (cachePolicy == CachePolicy.REQUIRE_CACHE) {
            throw new IOException("Missing cached Modrinth response for " + projectSlug + " at " + cacheFile);
        }

        log.info("modrinth fetch {}", projectSlug);
        String body = fetchVersions(projectSlug);
        Files.createDirectories(cacheFile.getParent());
        Files.writeString(cacheFile, body, StandardCharsets.UTF_8);
        return parseVersions(body);
    }

    private ModrinthVersion[] readVersions(Path cacheFile) throws IOException {
        String json = Files.readString(cacheFile, StandardCharsets.UTF_8);
        return parseVersions(json);
    }

    private ModrinthVersion[] parseVersions(String json) {
        try (Reader reader = new StringReader(json)) {
            return gson.fromJson(reader, ModrinthVersion[].class);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String fetchVersions(String projectSlug) throws IOException {
        rateLimit();
        String url = BASE_URL.formatted(projectSlug);
        HttpResponse<String> response;
        try {
            response = http.client().send(http.newRequest(url, timeout).build(), HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while fetching Modrinth versions", e);
        }
        if (response.statusCode() >= 400) {
            throw new IOException("Failed to fetch Modrinth versions for " + projectSlug + " (HTTP " + response.statusCode() + ")");
        }
        lastRequestAt = Instant.now();
        return response.body();
    }

    private void rateLimit() {
        if (lastRequestAt == null) {
            return;
        }
        long millisSince = Duration.between(lastRequestAt, Instant.now()).toMillis();
        long minMillis = minRequestInterval.toMillis();
        if (millisSince < minMillis) {
            try {
                Thread.sleep(minMillis - millisSince);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
