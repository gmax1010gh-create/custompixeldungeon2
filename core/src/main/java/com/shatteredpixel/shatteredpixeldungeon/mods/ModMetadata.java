package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.util.*;

/**
 * Metadata structure loaded from metadata.json in mod packages.
 *
 * Typical metadata.json structure:
 * {
 *   "id": "com.example.mymod",
 *   "name": "My Amazing Mod",
 *   "author": "Developer Name",
 *   "version": "1.0.0",
 *   "description": "A detailed description...",
 *   "category": "Gameplay",
 *   "tags": ["combat", "balance"],
 *   "minGameVersion": "2.3.0",
 *   "maxGameVersion": "4.9.9",
 *   "gameVersions": [],
 *   "incompatibleVersions": [],
 *   "dependencies": [
 *     {"modId": "com.example.core", "versionConstraint": "*"}
 *   ],
 *   "conflicts": ["com.example.incompatible"],
 *   "permissions": ["MODIFY_HERO", "MODIFY_ITEMS"],
 *   "hooks": [
 *     {"hookId": "HERO_TAKE_DAMAGE", "luaFunction": "onHeroTakeDamage", "priority": 50}
 *   ],
 *   "assets": [
 *     {"original": "sprites/warrior.png", "replacement": "assets/sprites/warrior.png", "type": "TEXTURE"}
 *   ]
 * }
 */
public class ModMetadata {
    public static final String DEFAULT_MIN_GAME_VERSION = "2.3.0";
    public static final String DEFAULT_MAX_GAME_VERSION = "4.9.9";

    // Basic information
    public String id;
    public String name;
    public String author;
    public String version;
    public String description;

    // Compatibility
    public List<String> gameVersions;
    public List<String> incompatibleVersions;

    // Mod relationships
    public List<Mod.ModDependency> dependencies;
    public List<String> conflicts;

    // Mod capabilities
    public Set<Mod.ModPermission> permissions;
    public List<Mod.ModHook> hooks;
    public List<Mod.AssetReplacement> assets;

    // Additional metadata
    public String website;
    public String updateUrl;
    public long releaseDate;
    public String minGameVersion;
    public String maxGameVersion;

    // Community / catalog fields (all mods are 100% free)
    public String fileSize;
    public long fileSizeBytes;
    public String fileHash;
    public String storageUrl;
    public int downloadCount;
    public float rating;
    public int reviewCount;
    public String category;
    public List<String> tags;
    public long lastUpdateDate;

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
        this.minGameVersion = DEFAULT_MIN_GAME_VERSION;
        this.maxGameVersion = DEFAULT_MAX_GAME_VERSION;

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
     * Validate that required metadata fields are present and well-formed.
     */
    public void validate() throws Mod.ModValidationException {
        if (id == null || id.trim().isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: id");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: name");
        }
        if (version == null || version.trim().isEmpty()) {
            throw new Mod.ModValidationException("Mod metadata missing required field: version");
        }
        if (!version.matches("\\d+\\.\\d+(\\.\\d+)?([\\-+][a-zA-Z0-9._]+)?")) {
            throw new Mod.ModValidationException("Invalid version format: " + version);
        }
        if (!id.matches("[a-zA-Z0-9._-]+")) {
            throw new Mod.ModValidationException("Invalid mod id format: " + id);
        }
    }

    /**
     * Check if this mod is compatible with a given game version (e.g. "2.3.0", "2.3.0-INDEV", "4.0.4").
     */
    public boolean isCompatibleWith(String gameVersion) {
        if (gameVersion == null || gameVersion.trim().isEmpty()) {
            return true;
        }
        String normalized = normalizeVersion(gameVersion);

        if (incompatibleVersions != null) {
            for (String bad : incompatibleVersions) {
                if (bad != null && (bad.equals(gameVersion) || normalizeVersion(bad).equals(normalized))) {
                    return false;
                }
            }
        }

        if (gameVersions != null && !gameVersions.isEmpty()) {
            for (String allowed : gameVersions) {
                if (allowed != null && (allowed.equals("*") || allowed.equals(gameVersion)
                        || normalizeVersion(allowed).equals(normalized))) {
                    return true;
                }
            }
            return false;
        }

        if (minGameVersion != null && !minGameVersion.trim().isEmpty()) {
            if (compareVersions(normalized, normalizeVersion(minGameVersion)) < 0) {
                return false;
            }
        }

        if (maxGameVersion != null && !maxGameVersion.trim().isEmpty()) {
            if (compareVersions(normalized, normalizeVersion(maxGameVersion)) > 0) {
                return false;
            }
        }

        return true;
    }

    public static String normalizeVersion(String v) {
        if (v == null) return "0.0.0";
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        int dash = s.indexOf('-');
        if (dash >= 0) s = s.substring(0, dash);
        int space = s.indexOf(' ');
        if (space >= 0) s = s.substring(0, space);
        return s.trim();
    }

    public static int compareVersions(String v1, String v2) {
        String[] parts1 = normalizeVersion(v1).split("\\.");
        String[] parts2 = normalizeVersion(v2).split("\\.");

        int max = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < max; i++) {
            int num1 = (i < parts1.length) ? parseSegment(parts1[i]) : 0;
            int num2 = (i < parts2.length) ? parseSegment(parts2[i]) : 0;
            if (num1 < num2) return -1;
            if (num1 > num2) return 1;
        }
        return 0;
    }

    private static int parseSegment(String s) {
        if (s == null || s.isEmpty()) return 0;
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public boolean hasTag(String tag) {
        if (tag == null || tags == null) return false;
        for (String t : tags) {
            if (t != null && t.equalsIgnoreCase(tag.trim())) {
                return true;
            }
        }
        return false;
    }

    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = Math.min((int) (Math.log10(bytes) / Math.log10(1024)), units.length - 1);
        return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    public void setFileSizeFromBytes(long bytes) {
        this.fileSizeBytes = bytes;
        this.fileSize = formatFileSize(bytes);
    }

    public String getFormattedRating() {
        if (rating <= 0) return "No ratings";
        return String.format(Locale.US, "%.1f★ (%d)", rating, reviewCount);
    }

    public boolean hasRecentUpdate(long thresholdMs) {
        return System.currentTimeMillis() - lastUpdateDate < thresholdMs;
    }

    @Override
    public String toString() {
        return String.format(Locale.US,
                "ModMetadata{id='%s', name='%s', version='%s', category='%s'}",
                id, name, version, category);
    }
}
