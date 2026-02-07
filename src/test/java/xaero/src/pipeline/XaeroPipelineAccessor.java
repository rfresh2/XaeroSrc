package xaero.src.pipeline;

import xaero.src.config.Config;

public class XaeroPipelineAccessor extends XaeroPipeline {
    public XaeroPipelineAccessor(Config config) {
        super(config);
    }

    public Config getConfig() {
        return super.config;
    }
}
