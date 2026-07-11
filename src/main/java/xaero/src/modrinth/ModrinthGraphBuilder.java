package xaero.src.modrinth;

import xaero.src.model.ModLoader;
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
    private ModLoader nodeLoader = ModLoader.FABRIC;
    private NodeSpec branchBase;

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
        if (this.allowedLoaders != null && this.allowedLoaders.size() == 1) {
            var loaderId = this.allowedLoaders.iterator().next();
            if ("fabric".equals(loaderId)) {
                this.nodeLoader = ModLoader.FABRIC;
            } else if ("forge".equals(loaderId)) {
                this.nodeLoader = ModLoader.FORGE;
            }
        }
        return this;
    }

    public ModrinthGraphBuilder loader(ModLoader loader) {
        this.nodeLoader = Objects.requireNonNull(loader, "loader");
        this.allowedLoaders = Set.of(loader.id());
        return this;
    }

    /**
     * Makes every independently-created MC branch start from the supplied generated node.
     */
    public ModrinthGraphBuilder branchBase(NodeSpec branchBase) {
        this.branchBase = branchBase;
        return this;
    }

    public List<NodeSpec> build(List<String> mcVersions) {
        Checks.check(mcVersions != null && !mcVersions.isEmpty(), "At least one MC version is required");

        List<List<TimedNode>> chains = new ArrayList<>();
        java.util.Map<String, NodeSpec> sharedNodes = new java.util.HashMap<>();
        java.util.Set<String> requestedSet = new java.util.LinkedHashSet<>(mcVersions);
        for (String mcVersion : mcVersions) {
            List<ModRelease> worldmap = filterReleases(worldmapVersions, mcVersion);
            List<ModRelease> minimap = filterReleases(minimapVersions, mcVersion);
            List<ModrinthPair> pairs = pairReleases(worldmap, minimap, pairingWindow);
            Checks.check(!pairs.isEmpty(), "No paired releases found for MC " + mcVersion);
            chains.add(buildChain(mcVersion, pairs, sharedNodes, requestedSet, mcVersions));
        }

        java.util.LinkedHashMap<String, NodeSpec> byId = new java.util.LinkedHashMap<>();
        List<TimedNode> prevChain = null;
        for (List<TimedNode> chain : chains) {
            var root = chain.getFirst();
            if (prevChain == null) {
                var rebasedRoot = rebaseRoot(root.node);
                byId.put(rebasedRoot.id(), rebasedRoot);
                for (int i = 1; i < chain.size(); i++) {
                    var node = chain.get(i);
                    byId.putIfAbsent(node.node.id(), node.node);
                }
                prevChain = chain;
                continue;
            }

            if (root.node.parentId() == null) {
                NodeSpec rebasedRoot;
                if (branchBase != null) {
                    rebasedRoot = copyWithParent(root.node, branchBase);
                } else {
                    var parent = findLatestBefore(prevChain, root.publishedAt);
                    if (parent == null && !prevChain.isEmpty()) {
                        parent = prevChain.getFirst();
                    }
                    Checks.check(parent != null, "No parent found for " + root.node.mcVersion() + " at " + root.publishedAt);
                    rebasedRoot = copyWithParent(root.node, parent.node);
                }
                byId.put(rebasedRoot.id(), rebasedRoot);
                for (int i = 1; i < chain.size(); i++) {
                    byId.putIfAbsent(chain.get(i).node.id(), chain.get(i).node);
                }
            } else {
                for (TimedNode node : chain) {
                    byId.putIfAbsent(node.node.id(), node.node);
                }
            }
            prevChain = chain;
        }

        return new ArrayList<>(byId.values());
    }

    private List<TimedNode> buildChain(
            String mcVersion,
            List<ModrinthPair> pairs,
            java.util.Map<String, NodeSpec> sharedNodes,
            java.util.Set<String> requestedMcs,
            List<String> requestedOrder
    ) {
        List<TimedNode> nodes = new ArrayList<>();
        pairs.sort(Comparator.comparing(ModrinthPair::pairedAt));

        NodeSpec prev = null;
        for (ModrinthPair pair : pairs) {
            java.util.Set<String> sharedMcs = intersect(pair.worldmap.gameVersions, pair.minimap.gameVersions);
            sharedMcs.retainAll(requestedMcs);
            String sharedKey = pair.worldmap.version + "::" + pair.minimap.version;
            if (sharedMcs.size() > 1) {
                NodeSpec shared = sharedNodes.get(sharedKey);
                if (shared == null) {
                    var primaryMc = selectPrimaryMc(sharedMcs, requestedOrder);
                    var builder = NodeSpec.builder()
                            .mcVersion(primaryMc)
                            .loader(nodeLoader)
                            .mcVersions(sharedMcs)
                            .worldmapVersion(pair.worldmap.version)
                            .minimapVersion(pair.minimap.version)
                            .worldmapUrl(pair.worldmap.url)
                            .minimapUrl(pair.minimap.url)
                            .commitTime(pair.pairedAt());
                    if (prev != null) {
                        builder.parent(prev);
                    }
                    shared = builder.build();
                    sharedNodes.put(sharedKey, shared);
                    nodes.add(new TimedNode(shared, pair.pairedAt()));
                } else if (prev != null && shared.parentId() == null && shared.mcVersions().contains(mcVersion)) {
                    NodeSpec updated = copyWithParent(shared, prev);
                    sharedNodes.put(sharedKey, updated);
                    nodes.add(new TimedNode(updated, pair.pairedAt()));
                    shared = updated;
                } else {
                    nodes.add(new TimedNode(shared, pair.pairedAt()));
                }
                prev = shared;
                continue;
            }

            var builder = NodeSpec.builder()
                    .mcVersion(mcVersion)
                    .loader(nodeLoader)
                    .worldmapVersion(pair.worldmap.version)
                    .minimapVersion(pair.minimap.version)
                    .worldmapUrl(pair.worldmap.url)
                    .minimapUrl(pair.minimap.url)
                    .commitTime(pair.pairedAt());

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
            ModrinthFile file = version.primaryFile();
            if (file == null || file.url == null || file.url.isBlank()) {
                continue;
            }
            String normalized = normalizeVersionNumber(version.versionNumber);
            java.util.Set<String> gameVersions = version.gameVersions == null
                    ? java.util.Collections.emptySet()
                    : new java.util.LinkedHashSet<>(version.gameVersions);
            releases.add(new ModRelease(normalized, file.url, version.publishedInstant(), gameVersions));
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
        String lastEmittedWorldmap = null;
        String lastEmittedMinimap = null;
        List<ModrinthPair> pairs = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < events.size(); i++) {
            ReleaseEvent event = events.get(i);
            if (event.kind == ModKind.WORLDMAP) {
                latestWorldmap = event.release;
            } else {
                latestMinimap = event.release;
            }

            if (latestWorldmap == null || latestMinimap == null) {
                continue;
            }

            boolean worldmapChanged = !latestWorldmap.version.equals(lastEmittedWorldmap);
            boolean minimapChanged = !latestMinimap.version.equals(lastEmittedMinimap);
            if (!worldmapChanged && !minimapChanged) {
                continue;
            }

            boolean shouldEmit;
            if (worldmapChanged && minimapChanged) {
                shouldEmit = true;
            } else if (i + 1 >= events.size()) {
                shouldEmit = true;
            } else {
                ReleaseEvent next = events.get(i + 1);
                boolean nextIsOther = (worldmapChanged && next.kind == ModKind.MINIMAP)
                        || (minimapChanged && next.kind == ModKind.WORLDMAP);
                boolean close = withinWindow(event.release.publishedAt(), next.release.publishedAt(), window);
                shouldEmit = !(nextIsOther && close);
            }

            if (shouldEmit) {
                String key = latestWorldmap.version + "::" + latestMinimap.version;
                if (seen.add(key)) {
                    Instant pairedAt = latestWorldmap.publishedAt().isAfter(latestMinimap.publishedAt())
                            ? latestWorldmap.publishedAt()
                            : latestMinimap.publishedAt();
                    pairs.add(new ModrinthPair(latestWorldmap, latestMinimap, pairedAt));
                    lastEmittedWorldmap = latestWorldmap.version;
                    lastEmittedMinimap = latestMinimap.version;
                }
            }
        }

        return pairs;
    }

    private boolean withinWindow(Instant a, Instant b, Duration window) {
        if (window == null) {
            return false;
        }
        long delta = Math.abs(Duration.between(a, b).toMillis());
        return delta < window.toMillis();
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
        return node.toBuilder().parent(parent).build();
    }

    private NodeSpec rebaseRoot(NodeSpec node) {
        if (branchBase == null || node.parentId() != null) {
            return node;
        }
        return copyWithParent(node, branchBase);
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

    public static String normalizeVersionNumber(String versionNumber) {
        if (versionNumber == null || versionNumber.isBlank()) {
            return versionNumber;
        }
        String trimmed = versionNumber.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("fabric-") || lower.startsWith("forge-")) {
            int lastDash = trimmed.lastIndexOf('-');
            if (lastDash > 0 && lastDash < trimmed.length() - 1) {
                return trimmed.substring(lastDash + 1);
            }
        }
        for (String marker : List.of("_fabric_", "_forge_")) {
            int idx = lower.indexOf(marker);
            if (idx > 0) {
                return trimmed.substring(0, idx);
            }
        }
        return trimmed;
    }

    public record ModRelease(String version, String url, Instant publishedAt, java.util.Set<String> gameVersions) {
    }

    public record ModrinthPair(ModRelease worldmap, ModRelease minimap, Instant pairedAt) {
    }

    private record ReleaseEvent(ModRelease release, ModKind kind) {}

    private enum ModKind {
        WORLDMAP,
        MINIMAP
    }

    private record TimedNode(NodeSpec node, Instant publishedAt) {}

    private java.util.Set<String> intersect(java.util.Set<String> a, java.util.Set<String> b) {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        if (a == null || b == null) {
            return out;
        }
        for (String v : a) {
            if (b.contains(v)) {
                out.add(v);
            }
        }
        return out;
    }

    private String selectPrimaryMc(java.util.Set<String> sharedMcs, List<String> requestedOrder) {
        for (int i = requestedOrder.size() - 1; i >= 0; i--) {
            String mc = requestedOrder.get(i);
            if (sharedMcs.contains(mc)) {
                return mc;
            }
        }
        return sharedMcs.iterator().next();
    }
}
