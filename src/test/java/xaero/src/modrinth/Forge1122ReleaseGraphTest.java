package xaero.src.modrinth;

import org.junit.jupiter.api.Test;
import xaero.src.model.ModLoader;
import xaero.src.model.NodeSpec;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class Forge1122ReleaseGraphTest {

    @Test
    public void buildsNormalizedForgeReleasesAndRootsFabricBranchesAtForgeBase() {
        var forgeWorldmap = version("1.40.2_Forge_1.12", "2025-12-31T17:10:44Z", "1.12.2", "forge");
        var forgeMinimap = version("25.3.2_Forge_1.12", "2025-12-31T16:43:46Z", "1.12.2", "forge");
        var forgeNodes = new ModrinthGraphBuilder(List.of(forgeWorldmap), List.of(forgeMinimap))
                .loader(ModLoader.FORGE)
                .pairingWindow(Duration.ofDays(1))
                .build(List.of("1.12.2"));

        var forgeBase = forgeNodes.getFirst();
        assertEquals(ModLoader.FORGE, forgeBase.loader());
        assertEquals("1.40.2", forgeBase.worldmapVersion());
        assertEquals("25.3.2", forgeBase.minimapVersion());

        var fabricWorldmap1201 = version("1.0.0_Fabric_1.20.1", "2026-01-01T00:00:00Z", "1.20.1", "fabric");
        var fabricMinimap1201 = version("1.0.0_Fabric_1.20.1", "2026-01-01T00:30:00Z", "1.20.1", "fabric");
        var fabricWorldmap1204 = version("1.0.0_Fabric_1.20.4", "2026-01-02T00:00:00Z", "1.20.4", "fabric");
        var fabricMinimap1204 = version("1.0.0_Fabric_1.20.4", "2026-01-02T00:30:00Z", "1.20.4", "fabric");
        var fabricNodes = new ModrinthGraphBuilder(
                List.of(fabricWorldmap1201, fabricWorldmap1204),
                List.of(fabricMinimap1201, fabricMinimap1204)
        ).loader(ModLoader.FABRIC)
                .branchBase(forgeBase)
                .pairingWindow(Duration.ofDays(1))
                .build(List.of("1.20.1", "1.20.4"));

        assertEquals(forgeBase.id(), fabricNodes.get(0).parentId());
        assertEquals(forgeBase.id(), fabricNodes.get(1).parentId());
    }

    @Test
    public void resolvesHistoricalXaerolibFromModrinthAtInclusiveThresholds() {
        var beforeThreshold = NodeSpec.builder()
                .mcVersion("1.12.2")
                .worldmapVersion("1.40.1")
                .minimapVersion("25.3.1")
                .commitTime(Instant.parse("2025-12-30T00:00:00Z"))
                .build();
        var atThreshold = NodeSpec.builder()
                .mcVersion("1.12.2")
                .worldmapVersion("1.40.2")
                .minimapVersion("25.3.2")
                .commitTime(Instant.parse("2025-12-31T17:10:44Z"))
                .build();
        var oldXaerolib = version("forge-1.12-1.0.44", "2025-12-31T16:39:24Z", "1.12.2", "forge");
        var newXaerolib = version("forge-1.12.2-1.1.0", "2026-02-05T10:51:16Z", "1.12.2", "forge");

        var resolved = XaerolibModrinthResolver.attachRequiredForge1122Dependencies(
                List.of(beforeThreshold, atThreshold),
                List.of(oldXaerolib, newXaerolib)
        );

        assertFalse(XaerolibModrinthResolver.requiresXaerolib(beforeThreshold));
        assertEquals(null, resolved.get(0).xaerolibVersion());
        assertEquals("1.0.44", resolved.get(1).xaerolibVersion());
        assertEquals("https://example.test/forge-1.12-1.0.44.jar", resolved.get(1).xaerolibUrl());
    }

    private static ModrinthVersion version(String versionNumber, String publishedAt, String mcVersion, String loader) {
        var version = new ModrinthVersion();
        version.versionNumber = versionNumber;
        version.datePublished = publishedAt;
        version.gameVersions = List.of(mcVersion);
        version.loaders = List.of(loader);
        var file = new ModrinthFile();
        file.primary = true;
        file.url = "https://example.test/" + versionNumber + ".jar";
        version.files = List.of(file);
        return version;
    }
}
