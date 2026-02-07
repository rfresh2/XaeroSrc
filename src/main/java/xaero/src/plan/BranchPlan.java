package xaero.src.plan;

import xaero.src.model.NodeSpec;

import java.util.Collections;
import java.util.List;

public final class BranchPlan {
    private final String mcVersion;
    private final List<NodeSpec> nodes;

    public BranchPlan(String mcVersion, List<NodeSpec> nodes) {
        this.mcVersion = mcVersion;
        this.nodes = List.copyOf(nodes);
    }

    public String mcVersion() {
        return mcVersion;
    }

    public List<NodeSpec> nodes() {
        return Collections.unmodifiableList(nodes);
    }
}
