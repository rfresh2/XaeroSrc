package xaero.src;

import xaero.src.config.Config;
import xaero.src.model.NodeChain;
import xaero.src.pipeline.XaeroPipeline;

import java.nio.file.Path;

public final class Main {

    public static void main(String[] args) {
        Config config = buildConfig();

        XaeroPipeline pipeline = new XaeroPipeline(config);
        pipeline.run();
    }

    private static Config buildConfig() {
        Config config = new Config(Path.of("build/output"), Path.of("artifact-store"))
                .clearCacheOnStart(false)
                .userAgent("XaeroSrc/1.0")
                .apiToken(System.getenv("XAERO_API_TOKEN"));

        config.putFabricApiVersion("1.19.2", "0.77.0");
        config.putFabricApiVersion("1.20.1", "0.92.7");
        config.putFabricApiVersion("1.20.4", "0.97.3");
        config.putFabricApiVersion("1.21.1", "0.116.8");
        config.putFabricApiVersion("1.21.4", "0.119.4");
        config.putFabricApiVersion("1.21.5", "0.128.2");
        config.putFabricApiVersion("1.21.8", "0.136.1");
        config.putFabricApiVersion("1.21.10", "0.138.4");
        config.putFabricApiVersion("1.21.11", "0.141.3");

        NodeChain mc_1_20_4 = NodeChain.builder()
                .node(b -> b
                        .mcVersion("1.20.4")
                        .worldmapVersion("1.40.8")
                        .minimapVersion("25.3.7")
                        .xaerolibVersion("1.1.0"))
                .then(b -> b
                        .mcVersion("1.20.4")
                        .worldmapVersion("1.40.10")
                        .minimapVersion("25.3.8")
                        .xaerolibVersion("1.1.0"))
                .build();

        NodeChain baseChain = NodeChain.builder()
                .node(b -> b
                        .mcVersion("1.20.1")
                        .worldmapVersion("1.40.11")
                        .minimapVersion("25.3.10")
                        .xaerolibVersion("1.1.1"))
                .then(b -> b
                        .mcVersion("1.20.1")
                        .worldmapVersion("1.40.10")
                        .minimapVersion("25.3.9")
                        .xaerolibVersion("1.1.0"))
                .thenBranch(mc_1_20_4)
                .then(b -> b
                        .mcVersion("1.20.1")
                        .worldmapVersion("1.40.8")
                        .minimapVersion("25.3.7")
                        .xaerolibVersion("1.1.0"))
                .build();

        config.addChain(baseChain);

        return config;
    }
}
