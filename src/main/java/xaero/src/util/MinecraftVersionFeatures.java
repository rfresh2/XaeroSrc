package xaero.src.util;

import xaero.src.model.ModLoader;

public final class MinecraftVersionFeatures {
    private static final int REMAP_FREE_MAJOR = 26;
    private static final int REMAP_FREE_MINOR = 1;

    private MinecraftVersionFeatures() {
    }

    public static boolean requiresMappings(String mcVersion) {
        int[] parts = parseNumericPrefix(mcVersion);
        if (parts[0] != REMAP_FREE_MAJOR) {
            return parts[0] < REMAP_FREE_MAJOR;
        }
        return parts[1] < REMAP_FREE_MINOR;
    }

    public static boolean isForge1122(ModLoader loader, String mcVersion) {
        return loader == ModLoader.FORGE && "1.12.2".equals(mcVersion);
    }

    public static int outputJavaMajor(ModLoader loader, String mcVersion, int detectedJavaMajor) {
        if ("1.12.2".equals(mcVersion) && (loader == null || loader == ModLoader.FORGE)) {
            return 8;
        }
        return detectedJavaMajor > 0 ? detectedJavaMajor : 17;
    }

    private static int[] parseNumericPrefix(String version) {
        int[] parts = new int[] {0, 0, 0};
        int partIndex = 0;
        int value = 0;
        boolean readingDigits = false;

        for (int i = 0; i < version.length() && partIndex < parts.length; i++) {
            char c = version.charAt(i);
            if (Character.isDigit(c)) {
                value = (value * 10) + (c - '0');
                readingDigits = true;
                continue;
            }

            if (!readingDigits) {
                continue;
            }

            parts[partIndex++] = value;
            value = 0;
            readingDigits = false;

            if (c != '.') {
                break;
            }
        }

        if (readingDigits && partIndex < parts.length) {
            parts[partIndex] = value;
        }

        return parts;
    }
}
