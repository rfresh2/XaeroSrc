package xaero.src.modrinth;

import net.fabricmc.loader.api.Version;
import xaero.src.model.ModLoader;
import xaero.src.model.NodeSpec;
import xaero.src.util.Checks;
import xaero.src.util.VersionParser;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Resolves the standalone Forge XaeroLib release required by legacy Xaero map releases. */
public final class XaerolibModrinthResolver {
    static final Version WORLDMAP_XAEROLIB_CUTOFF = VersionParser.parse("1.40.2");
    static final Version MINIMAP_XAEROLIB_CUTOFF = VersionParser.parse("25.3.2");

    private XaerolibModrinthResolver() {
    }

    public static List<NodeSpec> attachRequiredForge1122Dependencies(
            List<NodeSpec> nodes,
            List<ModrinthVersion> xaerolibVersions
    ) {
        var resolvedNodes = new ArrayList<NodeSpec>(nodes.size());
        for (var node : nodes) {
            if (!requiresXaerolib(node)) {
                resolvedNodes.add(node);
                continue;
            }

            var xaerolib = findCompatibleRelease(node, xaerolibVersions);
            var file = xaerolib.primaryFile();
            Checks.check(file != null && file.url != null && !file.url.isBlank(),
                    "XaeroLib release has no downloadable primary file: " + xaerolib.versionNumber);
            resolvedNodes.add(node.toBuilder()
                    .xaerolibVersion(ModrinthGraphBuilder.normalizeVersionNumber(xaerolib.versionNumber))
                    .xaerolibUrl(file.url)
                    .build());
        }
        return List.copyOf(resolvedNodes);
    }

    public static boolean requiresXaerolib(NodeSpec node) {
        if (node.loader() != ModLoader.FORGE || !"1.12.2".equals(node.mcVersion())) {
            return false;
        }
        var worldmap = VersionParser.parse(node.worldmapVersion());
        var minimap = VersionParser.parse(node.minimapVersion());
        return worldmap.compareTo(WORLDMAP_XAEROLIB_CUTOFF) >= 0
                || minimap.compareTo(MINIMAP_XAEROLIB_CUTOFF) >= 0;
    }

    private static ModrinthVersion findCompatibleRelease(NodeSpec node, List<ModrinthVersion> xaerolibVersions) {
        var nodeTime = node.commitTime();
        return xaerolibVersions.stream()
                .filter(version -> isForge1122(version))
                .filter(version -> nodeTime == null || !version.publishedInstant().isAfter(nodeTime))
                .max(Comparator.comparing(ModrinthVersion::publishedInstant))
                .orElseThrow(() -> new IllegalStateException(
                        "No XaeroLib Forge 1.12.2 release available at " + renderTime(nodeTime) + " for " + node.id()
                ));
    }

    private static boolean isForge1122(ModrinthVersion version) {
        if (version == null || version.loaders == null || version.gameVersions == null) {
            return false;
        }
        return version.gameVersions.contains("1.12.2")
                && version.loaders.stream().anyMatch(loader -> "forge".equalsIgnoreCase(loader));
    }

    private static String renderTime(Instant time) {
        return time == null ? "the latest release" : time.toString();
    }
}
