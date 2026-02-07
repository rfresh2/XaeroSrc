package xaero.src.modrinth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;
import xaero.src.model.NodeSpec;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class ModrinthGraphBuilderTest {

    @Test
    public void buildsNodesAndBranchesAcrossMcVersions() throws Exception {
        ModrinthVersion[] worldmap = readVersions("/modrinth/worldmap.json");
        ModrinthVersion[] minimap = readVersions("/modrinth/minimap.json");

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(Arrays.asList(worldmap), Arrays.asList(minimap))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.20.1", "1.20.4"));

        assertEquals(4, nodes.size());

        NodeSpec first1201 = nodes.get(0);
        assertEquals("1.20.1", first1201.mcVersion());
        assertEquals("1.38.4_Fabric_1.20", first1201.worldmapVersion());
        assertEquals("24.1.1_Fabric_1.20", first1201.minimapVersion());

        NodeSpec second1201 = nodes.get(1);
        assertEquals(first1201.id(), second1201.parentId());
        assertEquals("fabric-1.20.1-1.40.10", second1201.worldmapVersion());
        assertEquals("fabric-1.20.1-25.3.9", second1201.minimapVersion());

        NodeSpec first1204 = nodes.get(2);
        assertEquals("1.20.4", first1204.mcVersion());
        assertEquals("1.38.4_Fabric_1.20.4", first1204.worldmapVersion());
        assertEquals("24.1.1_Fabric_1.20.4", first1204.minimapVersion());
        assertNotNull(first1204.parentId());
        assertEquals(first1201.id(), first1204.parentId());

        NodeSpec second1204 = nodes.get(3);
        assertEquals(first1204.id(), second1204.parentId());
        assertEquals("fabric-1.20.4-1.40.10", second1204.worldmapVersion());
        assertEquals("fabric-1.20.4-25.3.9", second1204.minimapVersion());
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
