package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BitmapCache;

import java.io.File;
import java.util.*;

/**
 * Manages external asset overrides from installed and enabled mods.
 *
 * Extracted mod packages under {@code mods/cache/<modId>/assets/...} can override
 * vanilla sprites, tiles, icons, UI sheets, music tracks, SFX, data files, and shaders.
 *
 * Overrides are applied ONLY when {@link SPDSettings#moddedMode()} is active
 * (or when bypassed in headless unit tests via {@link #setBypassModeGateForTests(boolean)}).
 */
public class ModAssetManager {
    private static ModAssetManager instance;
    private static boolean bypassModeGateForTests = false;

    public enum AssetType {
        TEXTURE("PNG, JPG images"),
        SPRITE_SHEET("Sprite atlases"),
        AUDIO("MP3, OGG, WAV sounds & music"),
        DATA("JSON, TXT, properties files"),
        PARTICLE("Particle effects"),
        SHADER("GLSL shaders");

        private final String description;

        AssetType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }

        public static AssetType fromPath(String path) {
            if (path == null) return DATA;
            String lower = path.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".ogg") || lower.endsWith(".mp3") || lower.endsWith(".wav")) {
                return AUDIO;
            }
            if (lower.endsWith(".frag") || lower.endsWith(".vert") || lower.endsWith(".glsl")) {
                return SHADER;
            }
            if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                return TEXTURE;
            }
            return DATA;
        }
    }

    public static class ModAssetOverride {
        public final String modId;
        public final AssetType type;
        public final String assetPath;
        public final File file;
        public final int priority;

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

    // Winning override: normalized assetPath -> override
    private final Map<String, ModAssetOverride> assetOverrides = new LinkedHashMap<>();

    // All overrides per path in load order (for ConflictResolver)
    private final Map<String, List<String>> overrideOwnersByPath = new LinkedHashMap<>();

    // Cached objects for legacy getAsset API
    private final Map<String, Object> assetCache = new HashMap<>();

    // Original asset markers for rollback
    private final Map<String, Object> originalAssets = new HashMap<>();

    // Track currently overridden paths so cache reloads know what changed
    private final Set<String> activePaths = new HashSet<>();

    public static synchronized ModAssetManager getInstance() {
        if (instance == null) {
            instance = new ModAssetManager();
        }
        return instance;
    }

    public static void setBypassModeGateForTests(boolean bypass) {
        bypassModeGateForTests = bypass;
    }

    public static boolean isBypassModeGateForTests() {
        return bypassModeGateForTests;
    }

    private static boolean isModdedModeActive() {
        if (bypassModeGateForTests) {
            return true;
        }
        try {
            return Gdx.app != null && SPDSettings.moddedMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String normalizeAssetPath(String path) {
        if (path == null) return "";
        String p = path.trim().replace('\\', '/');
        while (p.startsWith("/")) p = p.substring(1);
        return p;
    }

    /**
     * Rebuild all asset overrides from the ordered list of enabled mods.
     * Later mods in {@code enabledModsInLoadOrder} have higher override priority.
     */
    public synchronized void rebuildFromMods(List<Mod> enabledModsInLoadOrder) {
        assetOverrides.clear();
        overrideOwnersByPath.clear();
        assetCache.clear();
        activePaths.clear();

        if (enabledModsInLoadOrder != null) {
            ModStorageManager storage = ModStorageManager.getInstance();
            int priority = 0;
            for (Mod mod : enabledModsInLoadOrder) {
                if (mod == null || !mod.enabled) continue;
                priority += 10;

                File cacheDir = storage.getExtractedCacheDir(mod.id);
                if (cacheDir == null || !cacheDir.isDirectory()) continue;

                // 1. Auto-discover convention files under assets/<gamePath>
                File assetsDir = new File(cacheDir, "assets");
                if (assetsDir.isDirectory()) {
                    scanAssetsDirectory(mod.id, assetsDir, assetsDir, priority);
                }

                // 2. Apply explicit metadata asset mappings (higher specificity than auto-scan)
                if (mod.assets != null) {
                    for (Mod.AssetReplacement rep : mod.assets) {
                        if (rep == null || rep.originalAsset == null || rep.replacementPath == null) continue;
                        String targetPath = normalizeAssetPath(rep.originalAsset);
                        String relRepl = normalizeAssetPath(rep.replacementPath);
                        File replFile = new File(cacheDir, relRepl);
                        if (!replFile.exists() && !relRepl.startsWith("assets/")) {
                            replFile = new File(cacheDir, "assets/" + relRepl);
                        }
                        if (replFile.exists() && replFile.isFile()) {
                            AssetType type = parseAssetType(rep.type, targetPath);
                            registerOverrideInternal(mod.id, type, targetPath, replFile, priority + 1);
                        }
                    }
                }
            }
        }

        reloadAssetOverrides();
    }

    private AssetType parseAssetType(String rawType, String path) {
        if (rawType != null && !rawType.trim().isEmpty()) {
            try {
                return AssetType.valueOf(rawType.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Infer from file extension
            }
        }
        return AssetType.fromPath(path);
    }

    private void scanAssetsDirectory(String modId, File rootAssetsDir, File currentDir, int priority) {
        File[] files = currentDir.listFiles();
        if (files == null) return;
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File f : files) {
            if (f.isDirectory()) {
                scanAssetsDirectory(modId, rootAssetsDir, f, priority);
            } else if (f.isFile()) {
                String rel = rootAssetsDir.toURI().relativize(f.toURI()).getPath();
                String normalized = normalizeAssetPath(rel);
                if (!normalized.isEmpty()) {
                    registerOverrideInternal(modId, AssetType.fromPath(normalized), normalized, f, priority);
                }
            }
        }
    }

    private void registerOverrideInternal(String modId, AssetType type, String assetPath, File assetFile, int priority) {
        String normalized = normalizeAssetPath(assetPath);
        if (normalized.isEmpty() || assetFile == null || !assetFile.exists()) return;

        // Track owners for conflict detection (deduplicate same mod)
        List<String> owners = overrideOwnersByPath.computeIfAbsent(normalized, k -> new ArrayList<>());
        if (!owners.contains(modId)) {
            owners.add(modId);
        }

        ModAssetOverride existing = assetOverrides.get(normalized);
        if (existing != null && existing.priority > priority) {
            return;
        }

        if (!originalAssets.containsKey(normalized)) {
            originalAssets.put(normalized, null);
        }
        assetOverrides.put(normalized, new ModAssetOverride(modId, type, normalized, assetFile, priority));
        activePaths.add(normalized);
        assetCache.remove(normalized);
    }

    /**
     * Resolve an overridden game asset path to a libGDX {@link FileHandle}.
     * Returns {@code null} when not in modded mode or when no enabled mod overrides the path.
     */
    public synchronized FileHandle resolveModAsset(String path) {
        if (!isModdedModeActive()) {
            return null;
        }
        File file = resolveOverrideFileInternal(path);
        if (file == null || Gdx.files == null) {
            return null;
        }
        return Gdx.files.absolute(file.getAbsolutePath());
    }

    /**
     * Resolve an overridden game asset path directly to an on-disk {@link File}.
     * Respects modded mode gating (unless bypassed for tests).
     */
    public synchronized File resolveOverrideFile(String path) {
        if (!isModdedModeActive()) {
            return null;
        }
        return resolveOverrideFileInternal(path);
    }

    private File resolveOverrideFileInternal(String path) {
        String normalized = normalizeAssetPath(path);
        ModAssetOverride override = assetOverrides.get(normalized);
        if (override != null && override.file != null && override.file.exists() && override.file.isFile()) {
            return override.file;
        }
        return null;
    }

    /**
     * Clear rendering & audio caches safely so newly enabled/disabled mod assets take effect.
     */
    public synchronized void reloadAssetOverrides() {
        assetCache.clear();
        if (Gdx.app == null) {
            return;
        }
        try {
            if (Gdx.gl != null) {
                TextureCache.clear();
                BitmapCache.clear();
            }
        } catch (Throwable ignored) {}

        try {
            Music.INSTANCE.reset();
        } catch (Throwable ignored) {}

        try {
            Sample.INSTANCE.reset();
            Sample.INSTANCE.load(com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.all);
        } catch (Throwable ignored) {}
    }

    /**
     * Return all asset paths overridden by 2+ enabled mods (assetPath -> ordered mod IDs, winner last).
     */
    public synchronized Map<String, List<String>> getAssetOverrideConflicts() {
        Map<String, List<String>> conflicts = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : overrideOwnersByPath.entrySet()) {
            if (entry.getValue().size() > 1) {
                conflicts.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }
        }
        return conflicts;
    }

    /**
     * Return all normalized asset paths overridden by a specific mod.
     */
    public synchronized List<String> getOverridesForMod(String modId) {
        List<String> list = new ArrayList<>();
        if (modId == null) return list;
        for (Map.Entry<String, List<String>> entry : overrideOwnersByPath.entrySet()) {
            if (entry.getValue().contains(modId)) {
                list.add(entry.getKey());
            }
        }
        return list;
    }

    public synchronized int getActiveOverrideCount() {
        return assetOverrides.size();
    }

    public synchronized void registerAsset(String modId, AssetType type, String assetPath,
                                             File assetFile, int priority) throws ModAssetException {
        if (assetFile == null || !assetFile.exists()) {
            throw new ModAssetException("Asset file not found: " + assetPath);
        }
        String normalized = normalizeAssetPath(assetPath);
        ModAssetOverride existing = assetOverrides.get(normalized);
        if (existing != null && existing.priority > priority) {
            safeLog("Asset override conflict: " + normalized + " - keeping " + existing.modId);
            return;
        }
        registerOverrideInternal(modId, type, normalized, assetFile, priority);
        safeLog("Asset registered: " + normalized + " by " + modId + " (priority " + priority + ")");
    }

    public synchronized Object getAsset(String assetPath) throws ModAssetException {
        String normalized = normalizeAssetPath(assetPath);
        if (assetCache.containsKey(normalized)) {
            return assetCache.get(normalized);
        }
        ModAssetOverride override = assetOverrides.get(normalized);
        if (override != null) {
            assetCache.put(normalized, override.file);
            return override.file;
        }
        return null;
    }

    public synchronized void unregisterMod(String modId) {
        if (modId == null) return;
        Iterator<Map.Entry<String, ModAssetOverride>> it = assetOverrides.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ModAssetOverride> entry = it.next();
            if (entry.getValue().modId.equals(modId)) {
                assetCache.remove(entry.getKey());
                activePaths.remove(entry.getKey());
                it.remove();
            }
        }
        Iterator<Map.Entry<String, List<String>>> ownerIt = overrideOwnersByPath.entrySet().iterator();
        while (ownerIt.hasNext()) {
            Map.Entry<String, List<String>> entry = ownerIt.next();
            entry.getValue().remove(modId);
            if (entry.getValue().isEmpty()) {
                ownerIt.remove();
            }
        }
    }

    public synchronized void reload() {
        reloadAssetOverrides();
    }

    public synchronized AssetStats getStats() {
        long totalSize = 0;
        for (ModAssetOverride override : assetOverrides.values()) {
            if (override.file != null && override.file.exists()) {
                totalSize += override.file.length();
            }
        }
        return new AssetStats(assetOverrides.size(), assetCache.size(), totalSize);
    }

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

    public synchronized void clear() {
        assetOverrides.clear();
        overrideOwnersByPath.clear();
        assetCache.clear();
        originalAssets.clear();
        activePaths.clear();
    }

    public synchronized ModAssetOverride getOverride(String assetPath) {
        return assetOverrides.get(normalizeAssetPath(assetPath));
    }

    private void safeLog(String message) {
        try {
            if (Gdx.app != null) {
                GLog.i(message);
            }
        } catch (Throwable ignored) {}
    }

    public static class ModAssetException extends Exception {
        public ModAssetException(String message) {
            super(message);
        }

        public ModAssetException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
