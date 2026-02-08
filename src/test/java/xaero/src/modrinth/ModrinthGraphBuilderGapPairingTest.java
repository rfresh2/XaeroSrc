package xaero.src.modrinth;

import org.junit.jupiter.api.Test;
import xaero.src.model.NodeSpec;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ModrinthGraphBuilderGapPairingTest {

    @Test
    public void pairsAcrossLargeGaps() {
        ModrinthVersion worldmap1 = version("1.0.0", "2025-01-01T00:00:00Z", "1.20.1");
        ModrinthVersion minimap1 = version("1.0.0", "2025-01-03T00:00:00Z", "1.20.1");
        ModrinthVersion worldmap2 = version("1.0.1", "2025-01-04T00:00:00Z", "1.20.1");

        ModrinthGraphBuilder builder = new ModrinthGraphBuilder(List.of(worldmap1, worldmap2), List.of(minimap1))
                .pairingWindow(Duration.ofDays(1));

        List<NodeSpec> nodes = builder.build(List.of("1.20.1"));

        assertEquals(2, nodes.size());
        assertEquals("1.0.0", nodes.get(0).worldmapVersion());
        assertEquals("1.0.0", nodes.get(0).minimapVersion());
        assertEquals("1.0.1", nodes.get(1).worldmapVersion());
        assertEquals("1.0.0", nodes.get(1).minimapVersion());
    }

    private static ModrinthVersion version(String versionNumber, String publishedAt, String mc) {
        ModrinthVersion v = new ModrinthVersion();
        v.versionNumber = versionNumber;
        v.versionType = "release";
        v.datePublished = publishedAt;
        v.gameVersions = List.of(mc);
        v.loaders = List.of("fabric");
        ModrinthFile file = new ModrinthFile();
        file.url = "https://example.com/" + versionNumber + ".jar";
        file.primary = true;
        v.files = List.of(file);
        return v;
    }
}
