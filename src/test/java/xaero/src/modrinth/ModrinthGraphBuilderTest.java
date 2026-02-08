package xaero.src.modrinth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;
import xaero.src.model.NodeChain;
import xaero.src.model.NodeSpec;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ModrinthGraphBuilderTest {

    @Test
    public void buildsNodesAndBranchesAcrossMcVersions() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/two-mc-versions-simple/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/two-mc-versions-simple/minimap.json");

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.20.1", "1.20.4"));

        assertEquals(4, nodes.size());

        NodeSpec first1201 = nodes.get(0);
        assertEquals("1.20.1", first1201.mcVersion());
        assertEquals("1.38.4", first1201.worldmapVersion());
        assertEquals("24.1.1", first1201.minimapVersion());

        NodeSpec second1201 = nodes.get(1);
        assertEquals(first1201.id(), second1201.parentId());
        assertEquals("1.40.10", second1201.worldmapVersion());
        assertEquals("25.3.9", second1201.minimapVersion());

        NodeSpec first1204 = nodes.get(2);
        assertEquals("1.20.4", first1204.mcVersion());
        assertEquals("1.38.4", first1204.worldmapVersion());
        assertEquals("24.1.1", first1204.minimapVersion());
        assertNotNull(first1204.parentId());
        assertEquals(first1201.id(), first1204.parentId());

        NodeSpec second1204 = nodes.get(3);
        assertEquals(first1204.id(), second1204.parentId());
        assertEquals("1.40.10", second1204.worldmapVersion());
        assertEquals("25.3.9", second1204.minimapVersion());
    }

    @Test
    public void buildsNodesAndBranchesAcrossTwoMcVersionsComplex_only_1_21_10() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/two-mc-versions-complex/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/two-mc-versions-complex/minimap.json");
        assertEquals(13, worldmap.length);
        assertEquals(11, minimap.length);
        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
            .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.21.10"));

        for (var n : nodes) {
            assertEquals("1.21.10", n.mcVersion());
        }

        NodeSpec root = nodes.getFirst();
        assertEquals("1.39.17", root.worldmapVersion());
        assertEquals("25.2.15", root.minimapVersion());
        assertNull(root.parentId());

        NodeSpec n1 = nodes.get(1);
        assertEquals("1.40.2", n1.worldmapVersion());
        assertEquals("25.3.2", n1.minimapVersion());
        assertEquals(root.id(), n1.parentId());

        NodeSpec n2 = nodes.get(2);
        assertEquals("1.40.4", n2.worldmapVersion());
        assertEquals("25.3.5", n2.minimapVersion());
        assertEquals(n1.id(), n2.parentId());

        NodeSpec n3 = nodes.get(3);
        assertEquals("1.40.6", n3.worldmapVersion());
        assertEquals("25.3.5", n3.minimapVersion());
        assertEquals(n2.id(), n3.parentId());

        NodeSpec n4 = nodes.get(4);
        assertEquals("1.40.8", n4.worldmapVersion());
        assertEquals("25.3.7", n4.minimapVersion());
        assertEquals(n3.id(), n4.parentId());

        NodeSpec n5 = nodes.get(5);
        assertEquals("1.40.10", n5.worldmapVersion());
        assertEquals("25.3.9", n5.minimapVersion());
        assertEquals(n4.id(), n5.parentId());
    }

    @Test
    public void buildsNodesAndBranchesAcrossTwoMcVersionsComplex_only_1_21_11() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/two-mc-versions-complex/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/two-mc-versions-complex/minimap.json");
        assertEquals(13, worldmap.length);
        assertEquals(11, minimap.length);
        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
            .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.21.11"));

        for (var n : nodes) {
            assertEquals("1.21.11", n.mcVersion());
        }

        NodeSpec root = nodes.getFirst();
        assertEquals("1.40.0", root.worldmapVersion());
        assertEquals("25.3.0", root.minimapVersion());
        assertNull(root.parentId());

        NodeSpec n1 = nodes.get(1);
        assertEquals("1.40.1", n1.worldmapVersion());
        assertEquals("25.3.1", n1.minimapVersion());
        assertEquals(root.id(), n1.parentId());

        NodeSpec n2 = nodes.get(2);
        assertEquals("1.40.2", n2.worldmapVersion());
        assertEquals("25.3.2", n2.minimapVersion());
        assertEquals(n1.id(), n2.parentId());

        NodeSpec n3 = nodes.get(3);
        assertEquals("1.40.4", n3.worldmapVersion());
        assertEquals("25.3.5", n3.minimapVersion());
        assertEquals(n2.id(), n3.parentId());

        NodeSpec n4 = nodes.get(4);
        assertEquals("1.40.6", n4.worldmapVersion());
        assertEquals("25.3.5", n4.minimapVersion());
        assertEquals(n3.id(), n4.parentId());

        NodeSpec n5 = nodes.get(5);
        assertEquals("1.40.8", n5.worldmapVersion());
        assertEquals("25.3.7", n5.minimapVersion());
        assertEquals(n4.id(), n5.parentId());

        NodeSpec n6 = nodes.get(6);
        assertEquals("1.40.10", n6.worldmapVersion());
        assertEquals("25.3.9", n6.minimapVersion());
        assertEquals(n5.id(), n6.parentId());
    }

    @Test
    public void buildsNodesAndBranchesAcrossTwoMcVersionsComplex() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/two-mc-versions-complex/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/two-mc-versions-complex/minimap.json");
        assertEquals(13, worldmap.length);
        assertEquals(11, minimap.length);
        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
            .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.21.10", "1.21.11"));


        NodeSpec root = nodes.getFirst();
        assertEquals("1.21.10", root.mcVersion());
        assertEquals("1.39.17", root.worldmapVersion());
        assertEquals("25.2.15", root.minimapVersion());
        assertNull(root.parentId());
        List<NodeSpec> children = findChildren(nodes, root);
        assertEquals(2, children.size());
        NodeSpec child_1_21_10 = null;
        NodeSpec child_1_21_11 = null;
        for (var n : children) {
            if ("1.21.10".equals(n.mcVersion())) {
                child_1_21_10 = n;
            } else if ("1.21.11".equals(n.mcVersion())) {
                child_1_21_11 = n;
            }
        }
        assertNotNull(child_1_21_10);
        assertNotNull(child_1_21_11);

        assertEquals("1.40.2", child_1_21_10.worldmapVersion());
        assertEquals("25.3.2", child_1_21_10.minimapVersion());
        assertEquals("1.40.0", child_1_21_11.worldmapVersion());
        assertEquals("25.3.0", child_1_21_11.minimapVersion());

        List<NodeSpec> child2_list_1_21_10 = findChildren(nodes, child_1_21_10);
        assertEquals(1, child2_list_1_21_10.size());
        NodeSpec child2_1_21_10 = child2_list_1_21_10.getFirst();
        assertEquals("1.21.10", child2_1_21_10.mcVersion());
        assertEquals("1.40.4", child2_1_21_10.worldmapVersion());
        assertEquals("25.3.5", child2_1_21_10.minimapVersion());

        List<NodeSpec> child2_list_1_21_11 = findChildren(nodes, child_1_21_11);
        assertEquals(1, child2_list_1_21_11.size());
        NodeSpec child2_1_21_11 = child2_list_1_21_11.getFirst();
        assertEquals("1.21.11", child2_1_21_11.mcVersion());
        assertEquals("1.40.1", child2_1_21_11.worldmapVersion());
        assertEquals("25.3.1", child2_1_21_11.minimapVersion());
    }

    @Test
    public void buildNodesAndBranchesAcrossFourMcVersionsComplex() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/four-mc-versions-complex/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/four-mc-versions-complex/minimap.json");
        assertEquals(22, worldmap.length);
        assertEquals(22, minimap.length);
        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
            .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.21.8", "1.21.9", "1.21.10", "1.21.11"));

        var mc_1_21_11 = NodeChain.builder()
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.0")
                .minimapVersion("25.3.0"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.1")
                .minimapVersion("25.3.1"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.2")
                .minimapVersion("25.3.2"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.4")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.6")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.8")
                .minimapVersion("25.3.7"))
            .node(b -> b
                .mcVersion("1.21.11")
                .worldmapVersion("1.40.10")
                .minimapVersion("25.3.9"))
            .build();
        var mc_1_21_9 = NodeChain.builder()
            .node(b -> b
                .mcVersion("1.21.9")
                .worldmapVersion("1.39.15")
                .minimapVersion("25.2.13"))
            .node(b -> b
                .mcVersion("1.21.9")
                .worldmapVersion("1.39.16")
                .minimapVersion("25.2.14"))
            .node(b -> b
                .mcVersion("1.21.9")
                .worldmapVersion("1.39.17")
                .minimapVersion("25.2.14"))
            .build();
        NodeSpec shared_1_21_9_1_21_10 = NodeSpec.builder()
            .mcVersion("1.21.10")
            .mcVersions(new java.util.LinkedHashSet<>(List.of("1.21.9", "1.21.10")))
            .worldmapVersion("1.39.17")
            .minimapVersion("25.2.15")
            .parent(mc_1_21_9.last())
            .build();
        var mc_1_21_10 = NodeChain.builder()
            .thenBranch(mc_1_21_9)
            .node(shared_1_21_9_1_21_10)
            .thenBranch(mc_1_21_11)
            .node(b -> b
                .mcVersion("1.21.10")
                .worldmapVersion("1.40.2")
                .minimapVersion("25.3.2"))
            .node(b -> b
                .mcVersion("1.21.10")
                .worldmapVersion("1.40.4")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.10")
                .worldmapVersion("1.40.6")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.10")
                .worldmapVersion("1.40.8")
                .minimapVersion("25.3.7"))
            .node(b -> b
                .mcVersion("1.21.10")
                .worldmapVersion("1.40.10")
                .minimapVersion("25.3.9"))
            .build();
        var mc_1_21_8 = NodeChain.builder()
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.39.12")
                .minimapVersion("25.2.10"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.39.13")
                .minimapVersion("25.2.11"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.39.13")
                .minimapVersion("25.2.12"))
            .thenBranch(mc_1_21_9)
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.39.13")
                .minimapVersion("25.2.15"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.39.13")
                .minimapVersion("25.2.16"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.40.2")
                .minimapVersion("25.3.2"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.40.4")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.40.6")
                .minimapVersion("25.3.5"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.40.8")
                .minimapVersion("25.3.7"))
            .node(b -> b
                .mcVersion("1.21.8")
                .worldmapVersion("1.40.10")
                .minimapVersion("25.3.9"))
            .build();

        assertGraphMatchesChains(nodes, List.of(mc_1_21_8, mc_1_21_9, mc_1_21_10, mc_1_21_11));
    }

    private static List<NodeSpec> findChildren(List<NodeSpec> fullNodeGraph, NodeSpec parent) {
        List<NodeSpec> children = new ArrayList<>();
        for (var n : fullNodeGraph) {
            if (parent.id().equals(n.parentId())) {
                children.add(n);
            }
        }
        return children;
    }

    private static void assertGraphMatchesChains(List<NodeSpec> actualNodes, List<NodeChain> expectedChains) {
        Map<String, String> actual = buildKeyParentMap(actualNodes);
        List<NodeSpec> expectedNodes = new ArrayList<>();
        for (NodeChain chain : expectedChains) {
            expectedNodes.addAll(chain.nodes());
        }
        Map<String, String> expected = buildKeyParentMap(expectedNodes);
        if (!expected.equals(actual)) {
            java.util.Set<String> missing = new java.util.LinkedHashSet<>(expected.keySet());
            missing.removeAll(actual.keySet());
            java.util.Set<String> extra = new java.util.LinkedHashSet<>(actual.keySet());
            extra.removeAll(expected.keySet());
            java.util.List<String> mismatched = new java.util.ArrayList<>();
            for (String key : expected.keySet()) {
                if (actual.containsKey(key) && !java.util.Objects.equals(expected.get(key), actual.get(key))) {
                    mismatched.add(key + " expectedParent=" + expected.get(key) + " actualParent=" + actual.get(key));
                }
            }
            fail("graph mismatch. missing=" + missing + " extra=" + extra + " mismatched=" + mismatched);
        }
    }

    private static Map<String, String> buildKeyParentMap(List<NodeSpec> nodes) {
        java.util.LinkedHashMap<String, String> map = new java.util.LinkedHashMap<>();
        for (NodeSpec node : nodes) {
            String key = nodeKey(node);
            if (map.containsKey(key)) {
                continue;
            }
            String parentKey = null;
            if (node.parentId() != null) {
                NodeSpec parent = findById(nodes, node.parentId());
                if (parent != null) {
                    parentKey = nodeKey(parent);
                }
            }
            map.put(key, parentKey);
        }
        return map;
    }

    private static NodeSpec findById(List<NodeSpec> nodes, String id) {
        for (NodeSpec node : nodes) {
            if (id.equals(node.id())) {
                return node;
            }
        }
        return null;
    }

    private static String nodeKey(NodeSpec node) {
        TreeSet<String> versions = new TreeSet<>(node.mcVersions());
        return String.join(",", versions) + "|" + node.worldmapVersion() + "|" + node.minimapVersion();
    }

    private static ModrinthVersion[] readVersions(String resource) throws Exception {
        Gson gson = new GsonBuilder().create();
        try (var stream = ModrinthGraphBuilderTest.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IllegalStateException("Missing resource " + resource);
            }
            return gson.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), ModrinthVersion[].class);
        }
    }
}
