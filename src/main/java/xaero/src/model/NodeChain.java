package xaero.src.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public final class NodeChain {
    private final List<NodeSpec> nodes;
    private final NodeSpec root;
    private final NodeSpec last;

    private NodeChain(List<NodeSpec> nodes, NodeSpec root, NodeSpec last) {
        this.nodes = nodes;
        this.root = root;
        this.last = last;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<NodeSpec> nodes() {
        return Collections.unmodifiableList(nodes);
    }

    public NodeSpec root() {
        return root;
    }

    public NodeSpec last() {
        return last;
    }

    public static final class Builder {
        private final List<NodeSpec> nodes = new ArrayList<>();
        private NodeSpec last;
        private final List<NodeChain> pendingBranches = new ArrayList<>();

        public Builder node(Consumer<NodeSpec.Builder> spec) {
            NodeSpec.Builder builder = NodeSpec.builder();
            spec.accept(builder);
            if (last != null) {
                builder.parentIfAbsent(last);
            }
            NodeSpec node = builder.build();
            nodes.add(node);
            last = node;
            if (!pendingBranches.isEmpty()) {
                for (NodeChain branch : pendingBranches) {
                    attachBranch(node, branch);
                }
                pendingBranches.clear();
            }
            return this;
        }

        public Builder node(NodeSpec node) {
            if (node == null) {
                return this;
            }
            NodeSpec resolved = node;
            if (last != null && node.parentId() == null) {
                resolved = cloneWithParent(node, last);
            }
            nodes.add(resolved);
            last = resolved;
            if (!pendingBranches.isEmpty()) {
                for (NodeChain branch : pendingBranches) {
                    attachBranch(resolved, branch);
                }
                pendingBranches.clear();
            }
            return this;
        }

        public Builder then(Consumer<NodeSpec.Builder> spec) {
            return node(spec);
        }

        public Builder thenBranch(NodeChain branch) {
            if (branch == null) {
                return this;
            }
            if (last == null) {
                pendingBranches.add(branch);
                return this;
            }
            attachBranch(last, branch);
            return this;
        }

        private void attachBranch(NodeSpec parent, NodeChain branch) {
            NodeSpec root = branch.root();
            if (root.parentId() == null) {
                NodeSpec.Builder rootBuilder = NodeSpec.builder()
                        .id(root.id())
                        .mcVersion(root.mcVersion())
                        .mcVersions(root.mcVersions())
                        .worldmapVersion(root.worldmapVersion())
                        .minimapVersion(root.minimapVersion())
                        .xaerolibVersion(root.xaerolibVersion())
                        .minimapUrl(root.minimapUrl())
                        .worldmapUrl(root.worldmapUrl())
                        .commitTime(root.commitTime())
                        .parent(parent);
                NodeSpec newRoot = rootBuilder.build();
                nodes.add(newRoot);
                NodeSpec prev = newRoot;
                for (NodeSpec n : branch.nodes().subList(1, branch.nodes().size())) {
                    NodeSpec.Builder b = NodeSpec.builder()
                            .id(n.id())
                            .mcVersion(n.mcVersion())
                            .mcVersions(n.mcVersions())
                            .worldmapVersion(n.worldmapVersion())
                            .minimapVersion(n.minimapVersion())
                            .xaerolibVersion(n.xaerolibVersion())
                            .minimapUrl(n.minimapUrl())
                            .worldmapUrl(n.worldmapUrl())
                            .commitTime(n.commitTime())
                            .parent(prev);
                    NodeSpec rebuilt = b.build();
                    nodes.add(rebuilt);
                    prev = rebuilt;
                }
            } else {
                nodes.addAll(branch.nodes());
            }
        }

        private NodeSpec cloneWithParent(NodeSpec node, NodeSpec parent) {
            return NodeSpec.builder()
                    .id(node.id())
                    .mcVersion(node.mcVersion())
                    .mcVersions(node.mcVersions())
                    .worldmapVersion(node.worldmapVersion())
                    .minimapVersion(node.minimapVersion())
                    .xaerolibVersion(node.xaerolibVersion())
                    .minimapUrl(node.minimapUrl())
                    .worldmapUrl(node.worldmapUrl())
                    .commitTime(node.commitTime())
                    .parent(parent)
                    .build();
        }

        public NodeChain build() {
            if (nodes.isEmpty()) {
                throw new IllegalStateException("Chain has no nodes");
            }
            return new NodeChain(new ArrayList<>(nodes), nodes.get(0), nodes.get(nodes.size() - 1));
        }
    }
}
