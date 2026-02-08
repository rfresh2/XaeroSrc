package xaero.src.pipeline.download;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class HttpClientUtil {
    private final HttpClient client;
    private final List<Header> defaultHeaders;

    public HttpClientUtil(String userAgent, String apiToken) {
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.defaultHeaders = new ArrayList<>();
        if (userAgent != null && !userAgent.isBlank()) {
            this.defaultHeaders.add(new Header("User-Agent", userAgent));
        }
        if (apiToken != null && !apiToken.isBlank()) {
            this.defaultHeaders.add(new Header("Authorization", "Bearer " + apiToken));
        }
    }

    public HttpClient client() {
        return client;
    }

    private Instant lastRequestAt = Instant.EPOCH;

    public HttpRequest.Builder newRequest(String url, Duration timeout) {
        if (Instant.now().minusMillis(400).isBefore(lastRequestAt)) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(timeout)
                .GET();
        for (Header h : defaultHeaders) {
            builder.header(h.name, h.value);
        }
        lastRequestAt = Instant.now();
        return builder;
    }

    private record Header(String name, String value) {}
}
