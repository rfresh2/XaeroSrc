package xaero.src.model;

import java.util.Locale;

public enum ModLoader {
    FABRIC,
    FORGE;

    public static ModLoader defaultForMinecraftVersion(String mcVersion) {
        return "1.12.2".equals(mcVersion) ? FORGE : FABRIC;
    }

    public static ModLoader fromId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Mod loader id must not be null");
        }
        return valueOf(id.trim().toUpperCase(Locale.ROOT));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
