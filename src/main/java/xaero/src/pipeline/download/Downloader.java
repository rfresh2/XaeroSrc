package xaero.src.pipeline.download;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

public class Downloader {
    private static final Logger log = LoggerFactory.getLogger(Downloader.class);
    private final HttpClientUtil http;

    public Downloader(HttpClientUtil http) {
        this.http = http;
    }

    public Path downloadIfMissing(String url, Path target) throws IOException, InterruptedException {
        if (Files.exists(target) && Files.size(target) > 0) {
            log.debug("cache hit: {}", target);
            return target;
        }

        log.info("downloading {} -> {}", url, target);
        Files.createDirectories(target.getParent());

        HttpRequest request = http.newRequest(url, Duration.ofMinutes(2)).build();

        HttpResponse<InputStream> response = http.client().send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Failed to download " + url + " (HTTP " + response.statusCode() + ")");
        }

        Path tmp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try (InputStream in = response.body()) {
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }
}
