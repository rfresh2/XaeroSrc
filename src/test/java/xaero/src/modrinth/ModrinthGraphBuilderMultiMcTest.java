package xaero.src.modrinth;

import org.junit.jupiter.api.Test;
import xaero.src.model.NodeSpec;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ModrinthGraphBuilderMultiMcTest {

    @Test
    public void usesGameVersionsNotVersionNameForMcSelection() {
        ModrinthVersion worldmap = new ModrinthVersion();
        worldmap.versionNumber = "1.39.17_Fabric_1.21.9";
        worldmap.versionType = "release";
        worldmap.datePublished = "2025-10-01T00:00:00Z";
        worldmap.gameVersions = List.of("1.21.9", "1.21.10");
        worldmap.loaders = List.of("fabric");
        ModrinthFile wmFile = new ModrinthFile();
        wmFile.url = "https://example.com/worldmap.jar";
        wmFile.primary = true;
        worldmap.files = List.of(wmFile);

        ModrinthVersion minimap = new ModrinthVersion();
        minimap.versionNumber = "25.2.15_Fabric_1.21.9";
        minimap.versionType = "release";
        minimap.datePublished = "2025-10-01T00:30:00Z";
        minimap.gameVersions = List.of("1.21.9", "1.21.10");
        minimap.loaders = List.of("fabric");
        ModrinthFile mmFile = new ModrinthFile();
        mmFile.url = "https://example.com/minimap.jar";
        mmFile.primary = true;
        minimap.files = List.of(mmFile);

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(List.of(worldmap), List.of(minimap))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.21.10"));
        assertEquals(1, nodes.size());
        NodeSpec node = nodes.get(0);
        assertEquals("1.21.10", node.mcVersion());
        assertEquals("1.39.17", node.worldmapVersion());
        assertEquals("25.2.15", node.minimapVersion());
    }
}
