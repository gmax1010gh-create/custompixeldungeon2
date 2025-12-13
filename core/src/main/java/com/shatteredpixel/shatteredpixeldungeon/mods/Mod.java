package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.watabou.utils.Bundle;
import java.io.*;
import java.util.*;

/**
 * Represents a single mod that can be installed, enabled/disabled, and
 * executed.
 * Mods are stored as ZIP archives containing:
 * - metadata.json (mod information, dependencies, hooks)
 * - assets/ (optional custom game assets)
 * - code.lua (optional game logic modifications)
 */
public class Mod {
    // Mod identification
    public String id; // Unique identifier (e.g., "com.example.mymod")
    public String name; // Display name
    public String author; // Creator name
    public String version; // Semantic version (1.0.0)
    public String description; // Long-form description

    // Mod state
    public boolean enabled; // Whether mod is currently active
    public long installDate; // Timestamp when mod was installed
    public String installPath; // Full path to mod ZIP file

    // Dependencies and conflicts
    public List<ModDependency> dependencies; // Required mods and versions
    public List<String> conflicts; // IDs of incompatible mods
    public List<String> incompatibleVersions; // Game versions not supported

    // Mod capabilities
    public List<ModHook> hooks; // Game logic modification points
    public List<AssetReplacement> assets; // Asset replacements
    public String codeTemplate; // Editable Lua code

    // Permissions
    public Set<ModPermission> permissions; // What this mod is allowed to do

    // Metadata
    public ModMetadata metadata; // Complete metadata from mod package

    public Mod() {
        this.id = "";
        this.name = "";
        this.author = "";
        this.version = "1.0.0";
        this.description = "";
        this.enabled = false;
        this.installDate = 0;
        this.installPath = "";
        this.dependencies = new ArrayList<>();
        this.conflicts = new ArrayList<>();
        this.incompatibleVersions = new ArrayList<>();
        this.hooks = new ArrayList<>();
        this.assets = new ArrayList<>();
        this.codeTemplate = "";
        this.permissions = new HashSet<>();
        this.metadata = new ModMetadata();
    }

    /**
     * Load a mod from a ZIP file.
     * Validates structure and reads metadata.json
     */
    public static Mod loadFromFile(String zipPath) throws IOException, ModValidationException {
        Mod mod = new Mod();
        mod.installPath = zipPath;
        mod.installDate = System.currentTimeMillis();

        try {
            // Attempt to load and validate mod package
            ModPackageValidator validator = new ModPackageValidator();
            mod.metadata = validator.validateAndLoadMetadata(zipPath);

            // Populate mod fields from metadata
            mod.id = mod.metadata.id;
            mod.name = mod.metadata.name;
            mod.author = mod.metadata.author;
            mod.version = mod.metadata.version;
            mod.description = mod.metadata.description;
            mod.dependencies = mod.metadata.dependencies;
            mod.conflicts = mod.metadata.conflicts;
            mod.incompatibleVersions = mod.metadata.incompatibleVersions;
            mod.permissions = mod.metadata.permissions;
            mod.hooks = mod.metadata.hooks;
            mod.assets = mod.metadata.assets;

            // Load code template if exists
            mod.codeTemplate = loadCodeTemplate(zipPath);

            return mod;
        } catch (IOException e) {
            throw new ModValidationException("Failed to load mod from " + zipPath + ": " + e.getMessage(), e);
        }
    }

    /**
     * Load the Lua code template from the mod package
     */
    private static String loadCodeTemplate(String zipPath) {
        try (java.util.zip.ZipFile zipFile = new java.util.zip.ZipFile(zipPath)) {
            java.util.zip.ZipEntry entry = zipFile.getEntry("code.lua");
            if (entry != null) {
                try (InputStream stream = zipFile.getInputStream(entry);
                        BufferedReader reader = new BufferedReader(
                                new InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append("\n");
                    }
                    return sb.toString();
                }
            }
            return "";
        } catch (Exception e) {
            System.err.println("Failed to load code template from " + zipPath + ": " + e.getMessage());
            return "";
        }
    }

    /**
     * Enable this mod (make it active)
     * Does not validate conflicts - registry handles that
     */
    public void enable() {
        this.enabled = true;
    }

    /**
     * Disable this mod (make it inactive)
     */
    public void disable() {
        this.enabled = false;
    }

    /**
     * Toggle enabled state
     */
    public void toggle() {
        this.enabled = !this.enabled;
    }

    /**
     * Validate that this mod can be loaded
     * Checks: version compatibility, dependencies, conflicts
     */
    public void validate(ModRegistry registry) throws ModValidationException {
        // Check game version compatibility
        // Check game version compatibility
        String gameVersion = com.watabou.noosa.Game.version;
        if (incompatibleVersions.contains(gameVersion)) {
            throw new ModValidationException(
                    String.format("Mod %s is not compatible with game version %s", id, gameVersion));
        }

        // Check dependencies
        for (ModDependency dep : dependencies) {
            Mod requiredMod = registry.getModById(dep.modId);
            if (requiredMod == null) {
                throw new ModValidationException(
                        String.format("Mod %s requires %s (not installed)", id, dep.modId));
            }
            if (!requiredMod.meetsVersionRequirement(dep.versionConstraint)) {
                throw new ModValidationException(
                        String.format("Mod %s requires %s version %s (currently %s)",
                                id, dep.modId, dep.versionConstraint, requiredMod.version));
            }
        }
    }

    /**
     * Check if this mod's version satisfies a version constraint
     * Simple version comparison: exact match or "any" wildcard
     */
    private boolean meetsVersionRequirement(String constraint) {
        if (constraint.equals("*") || constraint.equals("any")) {
            return true;
        }
        return this.version.equals(constraint);
    }

    /**
     * Serialize mod state for persistent storage
     */
    public void storeInBundle(Bundle bundle) {
        bundle.put("id", id);
        bundle.put("name", name);
        bundle.put("author", author);
        bundle.put("version", version);
        bundle.put("description", description);
        bundle.put("enabled", enabled);
        bundle.put("installDate", installDate);
        bundle.put("installPath", installPath);
        // Note: metadata, hooks, assets, permissions loaded from ZIP on demand
    }

    /**
     * Deserialize mod state from persistent storage
     */
    public void restoreFromBundle(Bundle bundle) {
        id = bundle.getString("id");
        name = bundle.getString("name");
        author = bundle.getString("author");
        version = bundle.getString("version");
        description = bundle.getString("description");
        enabled = bundle.getBoolean("enabled");
        installDate = bundle.getLong("installDate");
        installPath = bundle.getString("installPath");
    }

    @Override
    public String toString() {
        return String.format("%s v%s by %s [%s]", name, version, author, enabled ? "ENABLED" : "DISABLED");
    }

    /**
     * Exception thrown when mod validation fails
     */
    public static class ModValidationException extends Exception {
        public ModValidationException(String message) {
            super(message);
        }

        public ModValidationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Represents a dependency on another mod
     */
    public static class ModDependency {
        public String modId;
        public String versionConstraint; // e.g., "1.0.0", "1.0.*", "*"

        public ModDependency(String modId, String versionConstraint) {
            this.modId = modId;
            this.versionConstraint = versionConstraint;
        }
    }

    /**
     * Represents a game logic hook modification point
     */
    public static class ModHook {
        public String hookId; // e.g., "hero.onLevelUp", "enemy.onDeath"
        public String luaFunction; // Lua function name in mod code
        public int priority; // Higher = runs first (0-100)

        public ModHook(String hookId, String luaFunction, int priority) {
            this.hookId = hookId;
            this.luaFunction = luaFunction;
            this.priority = priority;
        }
    }

    /**
     * Represents asset replacement
     */
    public static class AssetReplacement {
        public String originalAsset; // Path in game assets (e.g., "sprites/hero/warrior.png")
        public String replacementPath; // Path in mod ZIP (e.g., "assets/warrior.png")

        public AssetReplacement(String originalAsset, String replacementPath) {
            this.originalAsset = originalAsset;
            this.replacementPath = replacementPath;
        }
    }

    /**
     * Mod permissions - what actions a mod is allowed to perform
     */
    public enum ModPermission {
        MODIFY_HERO("Can modify hero stats and abilities"),
        MODIFY_ENEMIES("Can modify enemy behavior and stats"),
        MODIFY_ITEMS("Can modify item properties"),
        MODIFY_LEVELS("Can modify dungeon generation"),
        MODIFY_UI("Can modify user interface"),
        FILE_READ("Can read game data files"),
        FILE_WRITE("Can write mod-specific data files"),
        NETWORK("Can make network requests");

        private final String description;

        ModPermission(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
