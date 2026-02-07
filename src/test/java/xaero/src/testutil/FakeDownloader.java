package xaero.src.testutil;

import xaero.src.pipeline.download.Downloader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class FakeDownloader extends Downloader {
    public FakeDownloader() {
        super(new xaero.src.pipeline.download.HttpClientUtil("test", null));
    }
    private final List<String> urls = new ArrayList<>();

    @Override
    public Path downloadIfMissing(String url, Path target) throws IOException, InterruptedException {
        urls.add(url);
        Files.createDirectories(target.getParent());
        if (!Files.exists(target)) {
            Files.writeString(target, "dummy");
        }
        return target;
    }

    public List<String> urls() {
        return urls;
    }
}
