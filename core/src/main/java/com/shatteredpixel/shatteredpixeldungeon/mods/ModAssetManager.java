package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.File;
import java.util.*;

/**
 * Manages asset overrides from mods.
 * Handles registration, loading, and rollback of custom game assets.
 *
 * Supports multiple mods overriding the same asset (highest priority wins).
 */
public class ModAssetManager {
    private static ModAssetManager instance;

    /**
     * Asset types that can be replaced
     */
    public enum AssetType {
        TEXTURE("PNG, JPG images"),
        SPRITE_SHEET("Sprite atlases"),
        AUDIO("MP3, OGG sounds"),
        DATA("JSON, TXT files"),
        PARTICLE("Particle effects"),
        SHADER("GLSL shaders");

        private final String description;

        AssetType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * Represents an asset override
     */
    private static class ModAssetOverride {
        final String modId;
        final AssetType type;
        final String assetPath;
        final File file;
        final int priority;

        ModAssetOverride(String modId, AssetType type, String assetPath, File file, int priority) {
            this.modId = modId;
            this.type = type;
            this.assetPath = assetPath;
            this.file = file;
            this.priority = priority;
        }

        @Override
        public String toString() {
            return String.format("Override{path=%s, mod=%s, priority=%d}", assetPath, modId, priority);
        }
    }

    // Asset registry: assetPath → override
    private final Map<String, ModAssetOverride> assetOverrides = new HashMap<>();

    // Asset cache: loaded assets in memory
    private final Map<String, Object> assetCache = new HashMap<>();

    // Original assets for rollback: assetPath → original value
    private final Map<String, Object> originalAssets = new HashMap<>();

    /**
     * Singleton instance
     */
    public static synchronized ModAssetManager getInstance() {
        if (instance == null) {
            instance = new ModAssetManager();
        }
        return instance;
    }

    /**
     * Register asset override from mod
     */
    public synchronized void registerAsset(String modId, AssetType type, String assetPath,
                                          File assetFile, int priority) throws ModAssetException {
        // Validate asset file exists
        if (!assetFile.exists()) {
            throw new ModAssetException("Asset file not found: " + assetPath);
        }

        // Check if another mod already overrides this asset
        ModAssetOverride existing = assetOverrides.get(assetPath);
        if (existing != null) {
            if (existing.priority > priority) {
                // Existing override has higher priority, ignore this one
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                    "Asset override conflict: " + assetPath +
                    " - keeping " + existing.modId + " (priority " + existing.priority + ")"
                );
                return;
            }
        }

        // Backup original asset if first override
        if (!originalAssets.containsKey(assetPath)) {
            // TODO: Load original asset from game resources
            // For now, just mark that we know about this asset
            originalAssets.put(assetPath, null);
        }

        // Register override
        ModAssetOverride override = new ModAssetOverride(modId, type, assetPath, assetFile, priority);
        assetOverrides.put(assetPath, override);

        // Invalidate cache
        assetCache.remove(assetPath);

        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                "Asset registered: " + assetPath + " by " + modId + " (priority " + priority + ")"
            );
        } catch (Throwable ignored) {}
    }

    /**
     * Get asset (override if exists, original otherwise)
     */
    public synchronized Object getAsset(String assetPath) throws ModAssetException {
        // Check cache first
        if (assetCache.containsKey(assetPath)) {
            return assetCache.get(assetPath);
        }

        // Load asset
        Object asset = loadAsset(assetPath);
        if (asset != null) {
            assetCache.put(assetPath, asset);
        }

        return asset;
    }

    /**
     * Load asset from override or original
     */
    private Object loadAsset(String assetPath) throws ModAssetException {
        ModAssetOverride override = assetOverrides.get(assetPath);

        if (override != null) {
            // Load from mod file
            return loadAssetFromFile(override);
        } else {
            // Load original game asset
            return loadOriginalAsset(assetPath);
        }
    }

    /**
     * Load asset from mod file
     */
    private Object loadAssetFromFile(ModAssetOverride override) throws ModAssetException {
        try {
            // TODO: Implement actual asset loading based on type
            // For now, just return the file path or placeholder

            switch (override.type) {
                case TEXTURE:
                case SPRITE_SHEET:
                    // Would load image using Pixmap or similar
                    return override.file;

                case AUDIO:
                    // Would load sound using Sound class
                    return override.file;

                case DATA:
                    // Would parse JSON/text file
                    return override.file;

                case PARTICLE:
                case SHADER:
                    // Would load particle effect or shader
                    return override.file;

                default:
                    throw new ModAssetException("Unknown asset type: " + override.type);
            }

        } catch (Exception e) {
            throw new ModAssetException("Failed to load asset: " + override.assetPath, e);
        }
    }

    /**
     * Load original game asset
     */
    private Object loadOriginalAsset(String assetPath) throws ModAssetException {
        // TODO: Load from SPD's asset system
        // This would use the normal asset loading mechanism

        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Loading original asset: " + assetPath);
        return null;  // Placeholder
    }

    /**
     * Remove all assets from a mod
     */
    public synchronized void unregisterMod(String modId) {
        Iterator<Map.Entry<String, ModAssetOverride>> it = assetOverrides.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<String, ModAssetOverride> entry = it.next();
            if (entry.getValue().modId.equals(modId)) {
                String assetPath = entry.getKey();
                it.remove();

                // Restore original asset in cache
                Object original = originalAssets.get(assetPath);
                if (original != null) {
                    assetCache.put(assetPath, original);
                } else {
                    assetCache.remove(assetPath);
                }
            }
        }
    }

    /**
     * Reload all assets
     */
    public synchronized void reload() {
        assetCache.clear();
    }

    /**
     * Get statistics about registered assets
     */
    public synchronized AssetStats getStats() {
        long totalSize = 0;
        for (Object asset : assetCache.values()) {
            totalSize += estimateSize(asset);
        }

        return new AssetStats(
            assetOverrides.size(),
            assetCache.size(),
            totalSize
        );
    }

    /**
     * Asset statistics
     */
    public static class AssetStats {
        public final int registeredOverrides;
        public final int cachedAssets;
        public final long memoryUsageBytes;

        public AssetStats(int registered, int cached, long memory) {
            this.registeredOverrides = registered;
            this.cachedAssets = cached;
            this.memoryUsageBytes = memory;
        }

        @Override
        public String toString() {
            return String.format("AssetStats{overrides=%d, cached=%d, memory=%d bytes}",
                registeredOverrides, cachedAssets, memoryUsageBytes);
        }
    }

    /**
     * Estimate size of asset object
     */
    private long estimateSize(Object asset) {
        if (asset instanceof File) {
            return ((File) asset).length();
        }
        // Rough estimate: 64 bytes per object
        return 64;
    }

    /**
     * Clear all assets and reset
     */
    public synchronized void clear() {
        assetOverrides.clear();
        assetCache.clear();
        originalAssets.clear();
    }

    /**
     * Get override for asset path (or null if none)
     */
    public synchronized ModAssetOverride getOverride(String assetPath) {
        return assetOverrides.get(assetPath);
    }

    /**
     * Asset manager exception
     */
    public static class ModAssetException extends Exception {
        public ModAssetException(String message) {
            super(message);
        }

        public ModAssetException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
