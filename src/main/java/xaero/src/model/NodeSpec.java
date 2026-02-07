package xaero.src.model;

import java.util.Objects;

public final class NodeSpec {
    private final String id;
    private final String mcVersion;
    private final String worldmapVersion;
    private final String minimapVersion;
    private final String xaerolibVersion;
    private final String minimapUrl;
    private final String worldmapUrl;
    private final String xaerolibUrl;
    private final String parentId;

    private NodeSpec(Builder builder) {
        this.mcVersion = Objects.requireNonNull(builder.mcVersion, "mcVersion");
        this.worldmapVersion = Objects.requireNonNull(builder.worldmapVersion, "worldmapVersion");
        this.minimapVersion = Objects.requireNonNull(builder.minimapVersion, "minimapVersion");
        this.xaerolibVersion = builder.xaerolibVersion;
        this.minimapUrl = builder.minimapUrl;
        this.worldmapUrl = builder.worldmapUrl;
        this.xaerolibUrl = builder.xaerolibUrl;
        this.parentId = builder.parentId;
        this.id = Objects.requireNonNullElse(builder.id, "%s-%s-%s".formatted(mcVersion, worldmapVersion, minimapVersion));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String id;
        private String mcVersion;
        private String worldmapVersion;
        private String minimapVersion;
        private String xaerolibVersion;
        private String minimapUrl;
        private String worldmapUrl;
        private String xaerolibUrl;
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

    public String worldmapVersion() { return worldmapVersion; }

    public String minimapVersion() { return minimapVersion; }

    public String xaerolibVersion() { return xaerolibVersion; }

    public String minimapUrl() { return minimapUrl; }

    public String worldmapUrl() { return worldmapUrl; }

    public String xaerolibUrl() { return xaerolibUrl; }

    public String parentId() { return parentId; }

    @Override
    public String toString() {
        return "NodeSpec{" +
                "id='" + id + '\'' +
                ", mcVersion='" + mcVersion + '\'' +
                ", worldmapVersion='" + worldmapVersion + '\'' +
                ", minimapVersion='" + minimapVersion + '\'' +
                ", xaerolibVersion='" + xaerolibVersion + '\'' +
                ", minimapUrl='" + minimapUrl + '\'' +
                ", worldmapUrl='" + worldmapUrl + '\'' +
                ", xaerolibUrl='" + xaerolibUrl + '\'' +
                ", parentId='" + parentId + '\'' +
                '}';
    }
}
