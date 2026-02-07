package xaero.src.modrinth;

import xaero.src.model.NodeSpec;
import xaero.src.util.Checks;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

public final class ModrinthGraphBuilder {
    private final List<ModrinthVersion> worldmapVersions;
    private final List<ModrinthVersion> minimapVersions;
    private Duration pairingWindow = Duration.ofDays(1);
    private Set<String> allowedLoaders = Set.of("fabric");
    private Set<String> allowedVersionTypes = Set.of("release");

    public ModrinthGraphBuilder(List<ModrinthVersion> worldmapVersions, List<ModrinthVersion> minimapVersions) {
        this.worldmapVersions = worldmapVersions;
        this.minimapVersions = minimapVersions;
    }

    public ModrinthGraphBuilder pairingWindow(Duration pairingWindow) {
        this.pairingWindow = pairingWindow;
        return this;
    }

    public ModrinthGraphBuilder allowedLoaders(Set<String> allowedLoaders) {
        this.allowedLoaders = normalizeSet(allowedLoaders);
        return this;
    }

    public ModrinthGraphBuilder allowedVersionTypes(Set<String> allowedVersionTypes) {
        this.allowedVersionTypes = normalizeSet(allowedVersionTypes);
        return this;
    }

    public List<NodeSpec> build(List<String> mcVersions) {
        Checks.check(mcVersions != null && !mcVersions.isEmpty(), "At least one MC version is required");

        List<List<TimedNode>> chains = new ArrayList<>();
        for (String mcVersion : mcVersions) {
            List<ModRelease> worldmap = filterReleases(worldmapVersions, mcVersion);
            List<ModRelease> minimap = filterReleases(minimapVersions, mcVersion);
            List<ModrinthPair> pairs = pairReleases(worldmap, minimap, pairingWindow);
            Checks.check(!pairs.isEmpty(), "No paired releases found for MC " + mcVersion);
            chains.add(buildChain(mcVersion, pairs));
        }

        List<NodeSpec> nodes = new ArrayList<>();
        List<TimedNode> prevChain = null;
        for (List<TimedNode> chain : chains) {
            if (prevChain == null) {
                for (TimedNode node : chain) {
                    nodes.add(node.node);
                }
                prevChain = chain;
                continue;
            }

            TimedNode root = chain.get(0);
            TimedNode parent = findLatestBefore(prevChain, root.publishedAt);
            Checks.check(parent != null, "No parent found for " + root.node.mcVersion() + " at " + root.publishedAt);
            NodeSpec rebasedRoot = copyWithParent(root.node, parent.node);
            nodes.add(rebasedRoot);
            for (int i = 1; i < chain.size(); i++) {
                nodes.add(chain.get(i).node);
            }
            prevChain = chain;
        }

        return nodes;
    }

    private List<TimedNode> buildChain(String mcVersion, List<ModrinthPair> pairs) {
        List<TimedNode> nodes = new ArrayList<>();
        pairs.sort(Comparator.comparing(ModrinthPair::pairedAt));

        NodeSpec prev = null;
        for (ModrinthPair pair : pairs) {
            NodeSpec.Builder builder = NodeSpec.builder()
                    .mcVersion(mcVersion)
                    .worldmapVersion(pair.worldmap.version)
                    .minimapVersion(pair.minimap.version)
                    .worldmapUrl(pair.worldmap.url)
                    .minimapUrl(pair.minimap.url);

            if (prev != null) {
                builder.parent(prev);
            }

            NodeSpec node = builder.build();
            nodes.add(new TimedNode(node, pair.pairedAt()));
            prev = node;
        }

        return nodes;
    }

    private List<ModRelease> filterReleases(List<ModrinthVersion> versions, String mcVersion) {
        List<ModRelease> releases = new ArrayList<>();
        for (ModrinthVersion version : versions) {
            if (version == null) {
                continue;
            }
            if (!matchesMc(version, mcVersion)) {
                continue;
            }
            if (!matchesLoader(version)) {
                continue;
            }
            if (!matchesVersionType(version)) {
                continue;
            }
            ModrinthFile file = version.primaryFile();
            if (file == null || file.url == null || file.url.isBlank()) {
                continue;
            }
            releases.add(new ModRelease(version.versionNumber, file.url, version.publishedInstant()));
        }
        releases.sort(Comparator.comparing(ModRelease::publishedAt));
        return releases;
    }

    private boolean matchesMc(ModrinthVersion version, String mcVersion) {
        if (version.gameVersions == null) {
            return false;
        }
        return version.gameVersions.contains(mcVersion);
    }

    private boolean matchesLoader(ModrinthVersion version) {
        if (allowedLoaders == null || allowedLoaders.isEmpty()) {
            return true;
        }
        if (version.loaders == null) {
            return false;
        }
        for (String loader : version.loaders) {
            if (allowedLoaders.contains(normalize(loader))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesVersionType(ModrinthVersion version) {
        if (allowedVersionTypes == null || allowedVersionTypes.isEmpty()) {
            return true;
        }
        if (version.versionType == null) {
            return false;
        }
        return allowedVersionTypes.contains(normalize(version.versionType));
    }

    private List<ModrinthPair> pairReleases(List<ModRelease> worldmap, List<ModRelease> minimap, Duration window) {
        List<ReleaseEvent> events = new ArrayList<>();
        for (ModRelease release : worldmap) {
            events.add(new ReleaseEvent(release, ModKind.WORLDMAP));
        }
        for (ModRelease release : minimap) {
            events.add(new ReleaseEvent(release, ModKind.MINIMAP));
        }
        events.sort(Comparator.comparing((ReleaseEvent e) -> e.release.publishedAt())
                .thenComparing(e -> e.kind.name()));

        ModRelease latestWorldmap = null;
        ModRelease latestMinimap = null;
        List<ModrinthPair> pairs = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (ReleaseEvent event : events) {
            if (event.kind == ModKind.WORLDMAP) {
                latestWorldmap = event.release;
            } else {
                latestMinimap = event.release;
            }

            if (latestWorldmap == null || latestMinimap == null) {
                continue;
            }

            if (!withinWindow(latestWorldmap.publishedAt(), latestMinimap.publishedAt(), window)) {
                continue;
            }

            String key = latestWorldmap.version + "::" + latestMinimap.version;
            if (seen.add(key)) {
                Instant pairedAt = latestWorldmap.publishedAt().isAfter(latestMinimap.publishedAt())
                        ? latestWorldmap.publishedAt()
                        : latestMinimap.publishedAt();
                pairs.add(new ModrinthPair(latestWorldmap, latestMinimap, pairedAt));
            }
        }

        return pairs;
    }

    private boolean withinWindow(Instant a, Instant b, Duration window) {
        long delta = Math.abs(Duration.between(a, b).toMillis());
        return delta <= window.toMillis();
    }

    private TimedNode findLatestBefore(List<TimedNode> chain, Instant time) {
        TimedNode candidate = null;
        for (TimedNode node : chain) {
            if (!node.publishedAt.isAfter(time)) {
                candidate = node;
            } else {
                break;
            }
        }
        return candidate;
    }

    private NodeSpec copyWithParent(NodeSpec node, NodeSpec parent) {
        return NodeSpec.builder()
                .id(node.id())
                .mcVersion(node.mcVersion())
                .worldmapVersion(node.worldmapVersion())
                .minimapVersion(node.minimapVersion())
                .xaerolibVersion(node.xaerolibVersion())
                .minimapUrl(node.minimapUrl())
                .worldmapUrl(node.worldmapUrl())
                .parent(parent)
                .build();
    }

    private Set<String> normalizeSet(Set<String> input) {
        if (input == null) {
            return null;
        }
        Set<String> normalized = new java.util.LinkedHashSet<>();
        for (String value : input) {
            if (value == null) {
                continue;
            }
            String normalizedValue = normalize(value);
            if (!normalizedValue.isBlank()) {
                normalized.add(normalizedValue);
            }
        }
        return normalized;
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public record ModRelease(String version, String url, Instant publishedAt) {
    }

    public record ModrinthPair(ModRelease worldmap, ModRelease minimap, Instant pairedAt) {
    }

    private record ReleaseEvent(ModRelease release, ModKind kind) {}

    private enum ModKind {
        WORLDMAP,
        MINIMAP
    }

    private record TimedNode(NodeSpec node, Instant publishedAt) {}
}
