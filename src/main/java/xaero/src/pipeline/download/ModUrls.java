package xaero.src.pipeline.download;

import net.fabricmc.loader.api.Version;
import xaero.src.model.ModLoader;
import xaero.src.util.VersionParser;

import java.util.Map;

public final class ModUrls {
    private ModUrls() {}

    static final Version worldmapNewVersionFormatCutoff = VersionParser.parse("1.40.6");
    static final Version minimapNewVersionFormatCutoff = VersionParser.parse("25.3.5");
    static final Version forgeWorldmapNewVersionFormatCutoff = VersionParser.parse("1.40.5");
    static final Version forgeMinimapNewVersionFormatCutoff = VersionParser.parse("25.3.5");
    static final Map<String, String> mcToXaeroMcVersionMap = Map.of(
        "1.20.1", "1.20",
        "1.21.1", "1.21"
    );

    public static String minimapUrl(String mcVersion, String minimapVersion) {
        return minimapUrl(mcVersion, minimapVersion, ModLoader.FABRIC);
    }

    public static String minimapUrl(String mcVersion, String minimapVersion, ModLoader loader) {
        if (loader == ModLoader.FORGE) {
            return forgeMinimapUrl(mcVersion, minimapVersion);
        }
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
        return worldmapUrl(mcVersion, worldmapVersion, ModLoader.FABRIC);
    }

    public static String worldmapUrl(String mcVersion, String worldmapVersion, ModLoader loader) {
        if (loader == ModLoader.FORGE) {
            return forgeWorldmapUrl(mcVersion, worldmapVersion);
        }
        var version = VersionParser.parse(worldmapVersion);
        if (version.compareTo(worldmapNewVersionFormatCutoff) < 0) {
            mcVersion = mcToXaeroMcVersionMap.getOrDefault(mcVersion, mcVersion);
            return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/%s_Fabric_%s/xaeros-world-map-%s_Fabric_%s.jar"
                .formatted(worldmapVersion, mcVersion, worldmapVersion, mcVersion);
        }
        return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/fabric-%s-%s/xaeros-world-map-fabric-%s-%s.jar"
            .formatted(mcVersion, worldmapVersion, mcVersion, worldmapVersion);
    }

    private static String forgeMinimapUrl(String mcVersion, String minimapVersion) {
        requireForge1122(mcVersion);
        var version = VersionParser.parse(minimapVersion);
        if (version.compareTo(forgeMinimapNewVersionFormatCutoff) < 0) {
            return "https://api.modrinth.com/maven/maven/modrinth/xaeros-minimap/%s_Forge_1.12/Xaeros_Minimap_%s_Forge_1.12.jar"
                    .formatted(minimapVersion, minimapVersion);
        }
        return "https://api.modrinth.com/maven/maven/modrinth/xaeros-minimap/forge-1.12.2-%s/xaerominimap-forge-1.12.2-%s.jar"
                .formatted(minimapVersion, minimapVersion);
    }

    private static String forgeWorldmapUrl(String mcVersion, String worldmapVersion) {
        requireForge1122(mcVersion);
        var version = VersionParser.parse(worldmapVersion);
        if (version.compareTo(forgeWorldmapNewVersionFormatCutoff) < 0) {
            return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/%s_Forge_1.12/XaerosWorldMap_%s_Forge_1.12.jar"
                    .formatted(worldmapVersion, worldmapVersion);
        }
        return "https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/forge-1.12.2-%s/xaeroworldmap-forge-1.12.2-%s.jar"
                .formatted(worldmapVersion, worldmapVersion);
    }

    private static void requireForge1122(String mcVersion) {
        if (!"1.12.2".equals(mcVersion)) {
            throw new IllegalArgumentException("Forge URL generation currently supports only Minecraft 1.12.2, not " + mcVersion);
        }
    }
}
