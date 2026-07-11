package xaero.src.util;

import org.junit.jupiter.api.Test;
import xaero.src.model.ModLoader;

import static org.junit.jupiter.api.Assertions.*;

public class MinecraftVersionFeaturesTest {

    @Test
    public void requiresMappingsBefore26_1() {
        assertTrue(MinecraftVersionFeatures.requiresMappings("1.21.11"));
        assertTrue(MinecraftVersionFeatures.requiresMappings("26.0.9"));
    }

    @Test
    public void skipsMappingsAtAndAfter26_1() {
        assertFalse(MinecraftVersionFeatures.requiresMappings("26.1"));
        assertFalse(MinecraftVersionFeatures.requiresMappings("26.1.2"));
        assertFalse(MinecraftVersionFeatures.requiresMappings("27.0"));
    }

    @Test
    public void usesJava8ForForge1122Output() {
        assertEquals(8, MinecraftVersionFeatures.outputJavaMajor(ModLoader.FORGE, "1.12.2", 17));
    }
}
