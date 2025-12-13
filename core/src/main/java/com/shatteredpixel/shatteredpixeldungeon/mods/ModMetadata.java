package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.util.*;

/**
 * Metadata structure loaded from metadata.json in mod packages.
 * This class represents the JSON structure without requiring external JSON libraries
 * (using manual parsing or bundled JSON utilities).
 *
 * Typical metadata.json structure:
 * {
 *   "id": "com.example.mymod",
 *   "name": "My Amazing Mod",
 *   "author": "Developer Name",
 *   "version": "1.0.0",
 *   "description": "A detailed description...",
 *   "gameVersions": ["3.2.4", "3.2.3"],
 *   "incompatibleVersions": [],
 *   "dependencies": [
 *     {"modId": "com.example.core", "versionConstraint": "1.0.*"}
 *   ],
 *   "conflicts": ["com.example.incompatible"],
 *   "permissions": ["MODIFY_HERO", "MODIFY_ITEMS"],
 *   "hooks": [
 *     {"hookId": "hero.onLevelUp", "luaFunction": "onHeroLevelUp", "priority": 50}
 *   ],
 *   "assets": [
 *     {"original": "sprites/hero/warrior.png", "replacement": "assets/warrior.png"}
 *   ]
 * }
 */
public class ModMetadata {
    // Basic information
    public String id;
    public String name;
    public String author;
    public String version;
    public String description;

    // Compatibility
    public List<String> gameVersions;           // Supported game versions
    public List<String> incompatibleVersions;   // Explicitly unsupported versions

    // Mod relationships
    public List<Mod.ModDependency> dependencies;
    public List<String> conflicts;

    // Mod capabilities
    public Set<Mod.ModPermission> permissions;
    public List<Mod.ModHook> hooks;
    public List<Mod.AssetReplacement> assets;

    // Additional metadata
    public String website;              // Optional: mod's website/repo
    public String updateUrl;            // Optional: where to check for updates
    public long releaseDate;            // Unix timestamp
    public String minGameVersion;       // e.g., "3.2.0"
    public String maxGameVersion;       // e.g., "3.2.4"

    // === PHASE 1.3: Marketplace-Specific Fields ===
    // File and distribution metadata
    public String fileSize;             // Human-readable size: "2.5 MB"
    public long fileSizeBytes;          // Actual file size in bytes
    public String fileHash;             // SHA-256 hash for integrity verification
    public String storageUrl;           // Firebase Storage download URL

    // Engagement metrics
    public int downloadCount;           // Total download count
    public float rating;                // Average rating (1-5 stars)
    public int reviewCount;             // Number of reviews

    // Categorization and tags
    public String category;             // Category: "Combat", "Art", "Gameplay", etc.
    public List<String> tags;           // Additional tags for discovery

    // Update tracking
    public long lastUpdateDate;         // When the mod was last updated
    // ====================================

    public ModMetadata() {
        this.id = "";
        this.name = "";
        this.author = "";
        this.version = "1.0.0";
        this.description = "";
        this.gameVersions = new ArrayList<>();
        this.incompatibleVersions = new ArrayList<>();
        this.dependencies = new ArrayList<>();
        this.conflicts = new ArrayList<>();
        this.permissions = new HashSet<>();
        this.hooks = new ArrayList<>();
        this.assets = new ArrayList<>();
        this.website = "";
        this.updateUrl = "";
        this.releaseDate = System.currentTimeMillis();
        this.minGameVersion = "3.2.0";
        this.maxGameVersion = "3.2.4";

        // Initialize marketplace fields
        this.fileSize = "0 B";
        this.fileSizeBytes = 0;
        this.fileHash = "";
        this.storageUrl = "";
        this.downloadCount = 0;
        this.rating = 0.0f;
        this.reviewCount = 0;
        this.category = "Miscellaneous";
        this.tags = new ArrayList<>();
        this.lastUpdateDate = System.currentTimeMillis();
    }

    /**
     * Validate that metadata is complete and valid
     */
    public void validate() throws Mod.ModValidationException {
        if (id == null || id.isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: id");
        }
        if (name == null || name.isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: name");
        }
        if (version == null || version.isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: version");
        }

        // Validate version format (basic semantic versioning)
        if (!version.matches("\\d+\\.\\d+(\\.\\d+)?")) {
            throw new Mod.ModValidationException("Invalid version format: " + version);
        }

        // Validate id format (reverse domain notation recommended)
        if (!id.matches("[a-zA-Z0-9._-]+")) {
            throw new Mod.ModValidationException("Invalid mod id format: " + id);
        }
    }

    /**
     * Check if this mod is compatible with a given game version
     */
    public boolean isCompatibleWith(String gameVersion) {
        // Explicitly incompatible
        if (incompatibleVersions != null && incompatibleVersions.contains(gameVersion)) {
            return false;
        }

        // Check supported versions if specified
        if (gameVersions != null && !gameVersions.isEmpty()) {
            return gameVersions.contains(gameVersion);
        }

        // Check version range
        if (minGameVersion != null && !gameVersion.isEmpty()) {
            if (compareVersions(gameVersion, minGameVersion) < 0) {
                return false;
            }
        }

        if (maxGameVersion != null && !maxGameVersion.isEmpty()) {
            if (compareVersions(gameVersion, maxGameVersion) > 0) {
                return false;
            }
        }

        return true;
    }

    /**
     * Compare two semantic version strings
     * Returns: -1 if v1 < v2, 0 if equal, 1 if v1 > v2
     */
    private static int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");

        for (int i = 0; i < Math.max(parts1.length, parts2.length); i++) {
            int num1 = (i < parts1.length) ? Integer.parseInt(parts1[i]) : 0;
            int num2 = (i < parts2.length) ? Integer.parseInt(parts2[i]) : 0;

            if (num1 < num2) return -1;
            if (num1 > num2) return 1;
        }

        return 0;
    }

    // === PHASE 1.3: Helper Methods for Marketplace ===

    /**
     * Format file size in bytes to human-readable format
     */
    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    /**
     * Update file size fields based on byte count
     */
    public void setFileSizeFromBytes(long bytes) {
        this.fileSizeBytes = bytes;
        this.fileSize = formatFileSize(bytes);
    }

    /**
     * Format rating with star display
     */
    public String getFormattedRating() {
        if (rating <= 0) return "No ratings";
        return String.format("%.1f★ (%d)", rating, reviewCount);
    }

    /**
     * Check if mod has recent updates
     */
    public boolean hasRecentUpdate(long thresholdMs) {
        return System.currentTimeMillis() - lastUpdateDate < thresholdMs;
    }

    @Override
    public String toString() {
        return String.format("ModMetadata{id='%s', name='%s', version='%s', " +
                        "downloads=%d, rating=%.1f, category='%s'}",
                id, name, version, downloadCount, rating, category);
    }
}
