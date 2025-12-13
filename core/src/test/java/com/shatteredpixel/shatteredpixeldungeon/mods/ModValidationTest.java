package com.shatteredpixel.shatteredpixeldungeon.mods;

import org.junit.Test;
import java.io.File;
import java.net.URL;
import static org.junit.Assert.*;

/**
 * Test mod package validation and loading.
 */
public class ModValidationTest {

    private String getTestModPath(String modFileName) {
        URL resource = getClass().getClassLoader().getResource("mods/" + modFileName);
        if (resource != null) {
            return resource.getFile();
        }
        // Fallback to relative path from project root
        return "core/src/test/resources/mods/" + modFileName;
    }

    @Test
    public void testSimpleModValidation() throws Exception {
        System.out.println("=== Testing SimpleMod.zip ===");
        String modPath = getTestModPath("SimpleMod.zip");
        File modFile = new File(modPath);

        assertTrue("SimpleMod.zip should exist", modFile.exists());

        ModPackageValidator validator = new ModPackageValidator();
        ModMetadata metadata = validator.validateAndLoadMetadata(modPath);

        assertNotNull("Metadata should not be null", metadata);
        assertEquals("Mod ID should be 'helloworld'", "helloworld", metadata.id);
        assertEquals("Mod name should be 'Hello World'", "Hello World", metadata.name);
        assertEquals("Mod version should be '1.0.0'", "1.0.0", metadata.version);

        System.out.println("SimpleMod.zip validated successfully!");
        System.out.println("  ID: " + metadata.id);
        System.out.println("  Name: " + metadata.name);
        System.out.println("  Version: " + metadata.version);
        System.out.println("  Author: " + metadata.author);
    }

    @Test
    public void testDamageModValidation() throws Exception {
        System.out.println("\n=== Testing DamageMod.zip ===");
        String modPath = getTestModPath("DamageMod.zip");
        File modFile = new File(modPath);

        assertTrue("DamageMod.zip should exist", modFile.exists());

        ModPackageValidator validator = new ModPackageValidator();
        ModMetadata metadata = validator.validateAndLoadMetadata(modPath);

        assertNotNull("Metadata should not be null", metadata);
        assertEquals("Mod ID should be 'damagemod'", "damagemod", metadata.id);
        assertEquals("Mod name should be 'Damage Modifier'", "Damage Modifier", metadata.name);

        System.out.println("DamageMod.zip validated successfully!");
        System.out.println("  ID: " + metadata.id);
        System.out.println("  Name: " + metadata.name);
        System.out.println("  Version: " + metadata.version);
        System.out.println("  Permissions: " + metadata.permissions);
    }

    @Test
    public void testLootModValidation() throws Exception {
        System.out.println("\n=== Testing LootMod.zip ===");
        String modPath = getTestModPath("LootMod.zip");
        File modFile = new File(modPath);

        assertTrue("LootMod.zip should exist", modFile.exists());

        ModPackageValidator validator = new ModPackageValidator();
        ModMetadata metadata = validator.validateAndLoadMetadata(modPath);

        assertNotNull("Metadata should not be null", metadata);
        assertEquals("Mod ID should be 'lootmod'", "lootmod", metadata.id);
        assertEquals("Mod name should be 'Better Loot'", "Better Loot", metadata.name);

        System.out.println("LootMod.zip validated successfully!");
        System.out.println("  ID: " + metadata.id);
        System.out.println("  Name: " + metadata.name);
        System.out.println("  Version: " + metadata.version);
        System.out.println("  Description: " + metadata.description);
    }

    @Test
    public void testAllModsLoad() throws Exception {
        System.out.println("\n=== Testing All Mods ===");
        String[] modFiles = {"SimpleMod.zip", "DamageMod.zip", "LootMod.zip"};

        for (String modFile : modFiles) {
            String modPath = getTestModPath(modFile);
            ModPackageValidator validator = new ModPackageValidator();
            ModMetadata metadata = validator.validateAndLoadMetadata(modPath);

            assertNotNull("Metadata should not be null for " + modFile, metadata);
            assertFalse("Mod ID should not be empty for " + modFile, metadata.id.isEmpty());
            assertFalse("Mod name should not be empty for " + modFile, metadata.name.isEmpty());

            System.out.println("✓ " + modFile + " loaded successfully");
        }
    }
}
