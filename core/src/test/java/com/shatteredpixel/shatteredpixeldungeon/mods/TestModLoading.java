package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.File;

/**
 * Standalone test program to validate mod packages.
 * Run with: java -cp "core/build/classes/java/main" TestModLoading
 */
public class TestModLoading {

    public static void main(String[] args) {
        System.out.println("=== Mod Package Validation Test ===\n");

        String[] modFiles = {
            "core/src/test/resources/mods/SimpleMod.zip",
            "core/src/test/resources/mods/DamageMod.zip",
            "core/src/test/resources/mods/LootMod.zip"
        };

        int successCount = 0;
        int failCount = 0;

        for (String modPath : modFiles) {
            System.out.println("Testing: " + modPath);
            System.out.println("-".repeat(60));

            File modFile = new File(modPath);
            if (!modFile.exists()) {
                System.out.println("ERROR: File not found!");
                System.out.println("Absolute path: " + modFile.getAbsolutePath());
                failCount++;
                System.out.println();
                continue;
            }

            try {
                ModPackageValidator validator = new ModPackageValidator();
                ModMetadata metadata = validator.validateAndLoadMetadata(modPath);

                System.out.println("SUCCESS: Mod validated!");
                System.out.println("  ID: " + metadata.id);
                System.out.println("  Name: " + metadata.name);
                System.out.println("  Version: " + metadata.version);
                System.out.println("  Author: " + metadata.author);
                System.out.println("  Description: " + metadata.description);
                System.out.println("  Permissions: " + metadata.permissions);

                successCount++;

            } catch (Mod.ModValidationException e) {
                System.out.println("VALIDATION ERROR: " + e.getMessage());
                failCount++;
            } catch (Exception e) {
                System.out.println("ERROR: " + e.getMessage());
                e.printStackTrace();
                failCount++;
            }

            System.out.println();
        }

        System.out.println("=".repeat(60));
        System.out.println("Test Summary:");
        System.out.println("  Total: " + (successCount + failCount));
        System.out.println("  Passed: " + successCount);
        System.out.println("  Failed: " + failCount);
        System.out.println("=".repeat(60));

        System.exit(failCount > 0 ? 1 : 0);
    }
}
