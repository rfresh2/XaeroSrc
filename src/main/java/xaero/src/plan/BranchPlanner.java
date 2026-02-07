package xaero.src.plan;

import xaero.src.model.NodeSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BranchPlanner {
    private BranchPlanner() {}

    public static List<BranchPlan> planByMcVersion(List<NodeSpec> topoOrder) {
        Map<String, List<NodeSpec>> byMc = new LinkedHashMap<>();
        for (NodeSpec node : topoOrder) {
            byMc.computeIfAbsent(node.mcVersion(), ignored -> new ArrayList<>()).add(node);
        }

        List<BranchPlan> plans = new ArrayList<>();
        for (Map.Entry<String, List<NodeSpec>> entry : byMc.entrySet()) {
            plans.add(new BranchPlan(entry.getKey(), entry.getValue()));
        }
        return plans;
    }
}
