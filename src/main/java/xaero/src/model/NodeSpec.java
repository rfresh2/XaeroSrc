package xaero.src.model;

import java.util.Objects;

public final class NodeSpec {
    private final String id;
    private final String mcVersion;
    private final ModLoader loader;
    private final java.util.Set<String> mcVersions;
    private final String worldmapVersion;
    private final String minimapVersion;
    private final String xaerolibVersion;
    private final String minimapUrl;
    private final String worldmapUrl;
    private final String xaerolibUrl;
    private final java.time.Instant commitTime;
    private final String parentId;

    private NodeSpec(Builder builder) {
        this.mcVersion = Objects.requireNonNull(builder.mcVersion, "mcVersion");
        this.loader = Objects.requireNonNullElseGet(builder.loader, () -> ModLoader.defaultForMinecraftVersion(this.mcVersion));
        this.worldmapVersion = Objects.requireNonNull(builder.worldmapVersion, "worldmapVersion");
        this.minimapVersion = Objects.requireNonNull(builder.minimapVersion, "minimapVersion");
        this.xaerolibVersion = builder.xaerolibVersion;
        this.minimapUrl = builder.minimapUrl;
        this.worldmapUrl = builder.worldmapUrl;
        this.xaerolibUrl = builder.xaerolibUrl;
        this.commitTime = builder.commitTime;
        this.parentId = builder.parentId;
        this.id = Objects.requireNonNullElse(builder.id, "%s-%s-%s".formatted(mcVersion, worldmapVersion, minimapVersion));
        if (builder.mcVersions == null || builder.mcVersions.isEmpty()) {
            this.mcVersions = java.util.Set.of(this.mcVersion);
        } else {
            java.util.LinkedHashSet<String> versions = new java.util.LinkedHashSet<>();
            for (String v : builder.mcVersions) {
                if (v != null && !v.isBlank()) {
                    versions.add(v);
                }
            }
            versions.add(this.mcVersion);
            this.mcVersions = java.util.Collections.unmodifiableSet(versions);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String id;
        private String mcVersion;
        private ModLoader loader;
        private java.util.Set<String> mcVersions;
        private String worldmapVersion;
        private String minimapVersion;
        private String xaerolibVersion;
        private String minimapUrl;
        private String worldmapUrl;
        private String xaerolibUrl;
        private java.time.Instant commitTime;
        private String parentId;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder mcVersion(String mcVersion) {
            this.mcVersion = mcVersion;
            return this;
        }

        public Builder loader(ModLoader loader) {
            this.loader = loader;
            return this;
        }

        public Builder mcVersions(java.util.Set<String> mcVersions) {
            this.mcVersions = mcVersions;
            return this;
        }

        public Builder addMcVersion(String mcVersion) {
            if (this.mcVersions == null) {
                this.mcVersions = new java.util.LinkedHashSet<>();
            }
            this.mcVersions.add(mcVersion);
            return this;
        }

        public Builder worldmapVersion(String worldmapVersion) {
            this.worldmapVersion = worldmapVersion;
            return this;
        }

        public Builder minimapVersion(String minimapVersion) {
            this.minimapVersion = minimapVersion;
            return this;
        }

        public Builder xaerolibVersion(String xaerolibVersion) {
            this.xaerolibVersion = xaerolibVersion;
            return this;
        }

        public Builder minimapUrl(String minimapUrl) {
            this.minimapUrl = minimapUrl;
            return this;
        }

        public Builder worldmapUrl(String worldmapUrl) {
            this.worldmapUrl = worldmapUrl;
            return this;
        }

        public Builder xaerolibUrl(String xaerolibUrl) {
            this.xaerolibUrl = xaerolibUrl;
            return this;
        }

        public Builder commitTime(java.time.Instant commitTime) {
            this.commitTime = commitTime;
            return this;
        }

        public Builder parentId(String parentId) {
            this.parentId = parentId;
            return this;
        }

        public Builder parent(NodeSpec parent) {
            this.parentId = parent == null ? null : parent.id();
            return this;
        }

        public Builder parentIfAbsent(NodeSpec parent) {
            if (this.parentId == null && parent != null) {
                this.parentId = parent.id();
            }
            return this;
        }

        public NodeSpec build() {
            return new NodeSpec(this);
        }
    }

    public String id() { return id; }

    public String mcVersion() { return mcVersion; }

    public ModLoader loader() { return loader; }

    public java.util.Set<String> mcVersions() { return mcVersions; }

    public String worldmapVersion() { return worldmapVersion; }

    public String minimapVersion() { return minimapVersion; }

    public String xaerolibVersion() { return xaerolibVersion; }

    public String minimapUrl() { return minimapUrl; }

    public String worldmapUrl() { return worldmapUrl; }

    public String xaerolibUrl() { return xaerolibUrl; }

    public java.time.Instant commitTime() { return commitTime; }

    public String parentId() { return parentId; }

    public Builder toBuilder() {
        return builder()
                .id(id)
                .mcVersion(mcVersion)
                .loader(loader)
                .mcVersions(mcVersions)
                .worldmapVersion(worldmapVersion)
                .minimapVersion(minimapVersion)
                .xaerolibVersion(xaerolibVersion)
                .minimapUrl(minimapUrl)
                .worldmapUrl(worldmapUrl)
                .xaerolibUrl(xaerolibUrl)
                .commitTime(commitTime)
                .parentId(parentId);
    }

    @Override
    public String toString() {
        return "NodeSpec{" +
                "id='" + id + '\'' +
                ", mcVersion='" + mcVersion + '\'' +
                ", loader=" + loader +
                ", mcVersions=" + mcVersions +
                ", worldmapVersion='" + worldmapVersion + '\'' +
                ", minimapVersion='" + minimapVersion + '\'' +
                ", xaerolibVersion='" + xaerolibVersion + '\'' +
                ", minimapUrl='" + minimapUrl + '\'' +
                ", worldmapUrl='" + worldmapUrl + '\'' +
                ", xaerolibUrl='" + xaerolibUrl + '\'' +
                ", commitTime=" + commitTime +
                ", parentId='" + parentId + '\'' +
                '}';
    }
}
