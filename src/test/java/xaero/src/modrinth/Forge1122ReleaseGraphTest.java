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
    public void buildsNormalizedForgeReleasesAndRootsFirstFabricBranchAtForgeBase() {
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
        assertEquals(fabricNodes.get(0).id(), fabricNodes.get(1).parentId());
    }

    @Test
    public void bases263OnLatest262ReleaseBeforeItsFirstReleaseWithRcTags() {
        var forgeBase = NodeSpec.builder()
                .mcVersion("1.12.2")
                .worldmapVersion("1.40.2")
                .minimapVersion("25.3.2")
                .build();
        var worldmap262 = version("fabric-26.2-1.46.0", "2026-09-10T11:32:01.420372Z", "26.2", "fabric");
        var minimap262 = version("fabric-26.2-26.5.0", "2026-09-10T11:44:27.035690Z", "26.2", "fabric");
        var latestWorldmap262 = version("fabric-26.2-1.46.1", "2026-09-15T09:26:12.398959Z", "26.2", "fabric");
        var latestMinimap262 = version("fabric-26.2-26.5.1", "2026-09-15T09:23:45.242883Z", "26.2", "fabric");
        var worldmap263 = version("fabric-26.3-1.46.2", "2026-09-15T09:26:52.502986Z", "26.3", "fabric");
        var minimap263 = version("fabric-26.3-26.5.1", "2026-09-15T09:24:13.859015Z", "26.3", "fabric");
        worldmap263.gameVersions = List.of("26.3-rc-2", "26.3-rc-3", "26.3");
        minimap263.gameVersions = worldmap263.gameVersions;
        var futureWorldmap262 = version("fabric-26.2-1.46.3", "2026-09-16T10:00:00Z", "26.2", "fabric");
        var futureMinimap262 = version("fabric-26.2-26.5.2", "2026-09-16T10:00:00Z", "26.2", "fabric");

        var nodes = new ModrinthGraphBuilder(
                List.of(futureWorldmap262, worldmap263, latestWorldmap262, worldmap262),
                List.of(futureMinimap262, minimap263, latestMinimap262, minimap262)
        ).loader(ModLoader.FABRIC)
                .branchBase(forgeBase)
                .build(List.of("26.2", "26.3"));

        assertEquals(4, nodes.size());
        assertEquals(forgeBase.id(), nodes.get(0).parentId());
        assertEquals(nodes.get(0).id(), nodes.get(1).parentId());
        assertEquals(nodes.get(1).id(), nodes.get(2).parentId());
        var first263 = nodes.get(3);
        assertEquals("26.3", first263.mcVersion());
        assertEquals("1.46.2", first263.worldmapVersion());
        assertEquals("26.5.1", first263.minimapVersion());
        assertEquals(nodes.get(1).id(), first263.parentId());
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
