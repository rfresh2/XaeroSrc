package xaero.src.model;

import xaero.src.util.Checks;

import java.util.*;

public final class NodeGraph {
    private final Map<String, NodeSpec> nodesById;
    private final List<NodeSpec> topoOrder;

    private NodeGraph(Map<String, NodeSpec> nodesById, List<NodeSpec> topoOrder) {
        this.nodesById = nodesById;
        this.topoOrder = topoOrder;
    }

    public static NodeGraph build(List<NodeSpec> nodes) {
        Checks.check(!nodes.isEmpty(), "At least one node must be provided");

        Map<String, NodeSpec> byId = new LinkedHashMap<>();
        for (NodeSpec node : nodes) {
            Checks.check(!byId.containsKey(node.id()), "Duplicate node id: " + node.id());
            byId.put(node.id(), node);
        }

        for (NodeSpec node : nodes) {
            if (node.parentId() != null) {
                Checks.check(byId.containsKey(node.parentId()), "Missing parent for node " + node.id() + ": " + node.parentId());
            }
        }

        List<NodeSpec> topo = topoSort(byId);
        return new NodeGraph(Collections.unmodifiableMap(byId), Collections.unmodifiableList(topo));
    }

    public Map<String, NodeSpec> nodesById() {
        return nodesById;
    }

    public List<NodeSpec> topoOrder() {
        return topoOrder;
    }

    private static List<NodeSpec> topoSort(Map<String, NodeSpec> byId) {
        Map<String, VisitState> state = new HashMap<>();
        List<NodeSpec> result = new ArrayList<>();
        Deque<String> stack = new ArrayDeque<>();

        for (String id : byId.keySet()) {
            if (state.get(id) == null) {
                dfs(id, byId, state, result, stack);
            }
        }

        return result;
    }

    private static void dfs(
            String id,
            Map<String, NodeSpec> byId,
            Map<String, VisitState> state,
            List<NodeSpec> result,
            Deque<String> stack
    ) {
        state.put(id, VisitState.VISITING);
        stack.push(id);

        NodeSpec node = byId.get(id);
        if (node.parentId() != null) {
            String parentId = node.parentId();
            VisitState parentState = state.get(parentId);
            if (parentState == VisitState.VISITING) {
                throw new IllegalArgumentException("Cycle detected: " + renderCycle(stack, parentId));
            }
            if (parentState == null) {
                dfs(parentId, byId, state, result, stack);
            }
        }

        stack.pop();
        state.put(id, VisitState.VISITED);
        result.add(node);
    }

    private static String renderCycle(Deque<String> stack, String target) {
        List<String> cycle = new ArrayList<>();
        for (String id : stack) {
            cycle.add(id);
            if (id.equals(target)) {
                break;
            }
        }
        Collections.reverse(cycle);
        cycle.add(target);
        return String.join(" -> ", cycle);
    }

    private enum VisitState {
        VISITING,
        VISITED
    }
}
