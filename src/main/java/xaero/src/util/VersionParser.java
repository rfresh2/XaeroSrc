package xaero.src.util;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;

public class VersionParser {

    public static Version parse(String version) {
        try {
            return Version.parse(version);
        } catch (VersionParsingException e) {
            throw new RuntimeException(e);
        }
    }
}
