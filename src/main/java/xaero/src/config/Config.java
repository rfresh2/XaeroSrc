package xaero.src.config;

import org.eclipse.jgit.transport.URIish;
import xaero.src.model.NodeChain;
import xaero.src.model.NodeSpec;

import java.nio.file.Path;
import java.util.*;

public final class Config {
    private final Path outputDir;
    private final Path cacheDir;
    private URIish gitRemoteUrl;
    private boolean clearCacheOnStart;
    private String userAgent = "github/rfresh2 XaeroSrc/1.0.0 (discord: @rfresh)";
    private String apiToken;
    private final Map<String, String> fabricApiVersions;
    private final List<NodeSpec> nodes;

    public Config(Path outputDir) {
        this(outputDir, Path.of("artifact-store"));
    }

    public Config(Path outputDir, Path cacheDir) {
        this.outputDir = outputDir;
        this.cacheDir = cacheDir;
        this.fabricApiVersions = new LinkedHashMap<>();
        this.nodes = new ArrayList<>();
    }

    public Path outputDir() {
        return outputDir;
    }

    public URIish gitRemoteUrl() {
        return gitRemoteUrl;
    }

    public Config gitRemoteUrl(URIish url) {
        this.gitRemoteUrl = url;
        return this;
    }

    public Path cacheDir() {
        return cacheDir;
    }

    public boolean clearCacheOnStart() {
        return clearCacheOnStart;
    }

    public String userAgent() {
        return userAgent;
    }

    public String apiToken() {
        return apiToken;
    }

    public Map<String, String> fabricApiVersions() {
        return Collections.unmodifiableMap(fabricApiVersions);
    }

    public List<NodeSpec> nodes() {
        return Collections.unmodifiableList(nodes);
    }

    public Config putFabricApiVersion(String mcVersion, String fabricApiVersion) {
        fabricApiVersions.put(mcVersion, fabricApiVersion);
        return this;
    }

    public Config addNode(NodeSpec node) {
        nodes.add(node);
        return this;
    }

    public Config addChain(NodeChain chain) {
        nodes.addAll(chain.nodes());
        return this;
    }

    public Config clearCacheOnStart(boolean clear) {
        this.clearCacheOnStart = clear;
        return this;
    }

    public Config userAgent(String userAgent) {
        this.userAgent = userAgent;
        return this;
    }

    public Config apiToken(String apiToken) {
        this.apiToken = apiToken;
        return this;
    }
}
