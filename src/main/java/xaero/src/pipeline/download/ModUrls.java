package xaero.src.pipeline.download;

import net.fabricmc.loader.api.Version;
import xaero.src.util.VersionParser;

import java.util.Map;

public final class ModUrls {
    private ModUrls() {}

    static final Version worldmapNewVersionFormatCutoff = VersionParser.parse("1.40.6");
    static final Version minimapNewVersionFormatCutoff = VersionParser.parse("25.3.5");
    static final Map<String, String> mcToXaeroMcVersionMap = Map.of(
        "1.20.1", "1.20",
        "1.21.1", "1.21"
    );

    public static String minimapUrl(String mcVersion, String minimapVersion) {
        var version = VersionParser.parse(minimapVersion);
        if (version.compareTo(minimapNewVersionFormatCutoff) < 0) {
            mcVersion = mcToXaeroMcVersionMap.getOrDefault(mcVersion, mcVersion);
            return "https://api.modrinth.com/maven/maven/modrinth/xaeros-minimap/%s_Fabric_%s/xaeros-minimap-%s_Fabric_%s.jar"
                .formatted(minimapVersion, mcVersion, minimapVersion, mcVersion);
        }
        return "https://api.modrinth.com/maven/maven/modrinth/xaeros-minimap/fabric-%s-%s/xaeros-minimap-fabric-%s-%s.jar"
            .formatted(mcVersion, minimapVersion, mcVersion, minimapVersion);
    }

    public static String worldmapUrl(String mcVersion, String worldmapVersion) {
        var version = VersionParser.parse(worldmapVersion);
        if (version.compareTo(worldmapNewVersionFormatCutoff) < 0) {
            mcVersion = mcToXaeroMcVersionMap.getOrDefault(mcVersion, mcVersion);
            return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/%s_Fabric_%s/xaeros-world-map-%s_Fabric_%s.jar"
                .formatted(worldmapVersion, mcVersion, worldmapVersion, mcVersion);
        }
        return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/fabric-%s-%s/xaeros-world-map-fabric-%s-%s.jar"
            .formatted(mcVersion, worldmapVersion, mcVersion, worldmapVersion);
    }

    public static String xaerolibUrl(String mcVersion, String xaerolibVersion) {
        return "https://maven.2b2t.vc/xaero/xaero/lib/xaerolib-fabric-%s/%s/xaerolib-fabric-%s-%s.jar"
            .formatted(mcVersion, xaerolibVersion, mcVersion, xaerolibVersion);
    }
}
