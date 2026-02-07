package xaero.src.testutil;

import xaero.src.pipeline.download.Downloader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class InMemoryDownloader extends Downloader {
    private final Map<String, byte[]> responses = new HashMap<>();

    public InMemoryDownloader() {
        super(new xaero.src.pipeline.download.HttpClientUtil("test", null));
    }

    public InMemoryDownloader put(String url, byte[] bytes) {
        responses.put(url, bytes);
        return this;
    }

    @Override
    public Path downloadIfMissing(String url, Path target) throws IOException, InterruptedException {
        byte[] data = responses.get(url);
        if (data == null) {
            throw new IOException("No stubbed response for " + url);
        }
        Files.createDirectories(target.getParent());
        if (!Files.exists(target)) {
            Files.write(target, data);
        }
        return target;
    }
}
