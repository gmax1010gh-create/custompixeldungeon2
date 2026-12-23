package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.utils.Bundle;

import java.io.*;
import java.util.*;

/**
 * Manages all installed mods, persisted enabled state, load priority order,
 * live Lua sandboxes/APIs, and asset override synchronization.
 */
public class ModRegistry {
    private static final String REGISTRY_KEY = "modRegistry";
    private static final String MOD_PREFIX = "mod_";
    private static final String LOAD_ORDER_KEY = "mod_loadOrder";

    private static ModRegistry instance;

    private final Map<String, Mod> registeredMods;
    private List<String> loadOrder;
    private final File modsDirectory;
    private final ConflictResolver conflictResolver;
    private final boolean useGlobalStorage;

    // Live runtimes for enabled mods
    private final Map<String, LuaSandbox> liveSandboxes = new HashMap<>();
    private final Map<String, LuaGameAPI> liveApis = new HashMap<>();

    public static synchronized ModRegistry getInstance() {
        if (instance == null) {
            instance = new ModRegistry(ModStorageManager.getInstance().getInstalledModsDir(), true);
        }
        return instance;
    }

    public static synchronized void resetInstanceForTests() {
        if (instance != null) {
            instance.shutdownAllRuntimes();
        }
        instance = null;
    }

    public ModRegistry(File modsDirectory) {
        this(modsDirectory, false);
    }

    private ModRegistry(File modsDirectory, boolean useGlobalStorage) {
        this.registeredMods = new LinkedHashMap<>();
        this.loadOrder = new ArrayList<>();
        this.modsDirectory = modsDirectory;
        this.conflictResolver = new ConflictResolver();
        this.useGlobalStorage = useGlobalStorage;

        if (modsDirectory != null && !modsDirectory.exists()) {
            modsDirectory.mkdirs();
        }
    }

    /**
     * Load installed mods from disk and restore their enabled state and persisted load order.
     */
    public synchronized void loadRegistry() throws IOException {
        registeredMods.clear();
        loadOrder.clear();

        List<File> scanDirs = new ArrayList<>();
        if (modsDirectory != null) {
            scanDirs.add(modsDirectory);
        }
        // When using global storage, also discover packages placed directly in mods/ or mods/active/
        if (useGlobalStorage) {
            ModStorageManager storage = ModStorageManager.getInstance();
            File baseDir = storage.getModsDir();
            File activeDir = storage.getActiveDirectory();
            if (!scanDirs.contains(baseDir)) scanDirs.add(baseDir);
            if (!scanDirs.contains(activeDir)) scanDirs.add(activeDir);
        }

        for (File dir : scanDirs) {
            if (dir == null || !dir.isDirectory()) continue;
            File[] modFiles = dir.listFiles((d, name) -> ModStorageManager.isSupportedPackageName(name));
            if (modFiles == null) continue;
            Arrays.sort(modFiles, Comparator.comparing(File::getName));
            for (File modFile : modFiles) {
                try {
                    Mod mod = Mod.loadFromFile(modFile.getAbsolutePath());
                    if (!registeredMods.containsKey(mod.id)) {
                        registeredMods.put(mod.id, mod);
                    }
                } catch (Mod.ModValidationException e) {
                    System.err.println("Failed to load mod: " + modFile.getName() + " - " + e.getMessage());
                }
            }
        }

        List<String> savedOrder = restoreRegistryInternal();
        calculateLoadOrder(savedOrder);
    }

    private void calculateLoadOrder(List<String> preferredOrder) {
        List<Mod> orderedInput = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        if (preferredOrder != null) {
            for (String id : preferredOrder) {
                Mod mod = registeredMods.get(id);
                if (mod != null && seen.add(id)) {
                    orderedInput.add(mod);
                }
            }
        }
        for (Mod mod : registeredMods.values()) {
            if (seen.add(mod.id)) {
                orderedInput.add(mod);
            }
        }

        List<String> computed;
        try {
            computed = conflictResolver.calculateLoadOrder(orderedInput);
        } catch (IllegalStateException e) {
            System.err.println("Circular dependency detected while calculating load order: " + e.getMessage());
            computed = new ArrayList<>();
            for (Mod mod : orderedInput) {
                computed.add(mod.id);
            }
        }
        if (computed != null && !computed.isEmpty()) {
            // Ensure all registered mod IDs appear even if fallback was needed
            List<String> finalOrder = new ArrayList<>();
            Set<String> added = new HashSet<>();
            for (String id : computed) {
                if (registeredMods.containsKey(id) && added.add(id)) {
                    finalOrder.add(id);
                }
            }
            for (Mod mod : orderedInput) {
                if (added.add(mod.id)) {
                    finalOrder.add(mod.id);
                }
            }
            loadOrder = finalOrder;
        } else {
            loadOrder = new ArrayList<>(registeredMods.keySet());
        }
    }

    /**
     * Install a new mod from a .zip or .c2mod file path.
     */
    public synchronized Mod installMod(String sourceZipPath) throws IOException, Mod.ModValidationException {
        return installModFromFile(new File(sourceZipPath));
    }

    /**
     * Install a mod package file into the managed mods directory, validate, extract, and register.
     */
    public synchronized Mod installModFromFile(File sourceFile) throws IOException, Mod.ModValidationException {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new FileNotFoundException("Mod file not found: " + sourceFile);
        }

        Mod mod = Mod.loadFromFile(sourceFile.getAbsolutePath());

        // Prevent duplicate installation of the same ID
        if (registeredMods.containsKey(mod.id)) {
            throw new Mod.ModValidationException(
                    "Mod already installed: " + mod.id + " v" + mod.version);
        }

        String ext = sourceFile.getName().toLowerCase(Locale.ROOT).endsWith(ModStorageManager.MOD_EXTENSION)
                ? ModStorageManager.MOD_EXTENSION : ModStorageManager.MOD_EXTENSION_ZIP;
        String safeId = mod.id.replaceAll("[^a-zA-Z0-9._-]", "_");
        File destFile = new File(modsDirectory, safeId + ext);
        if (!sourceFile.getCanonicalFile().equals(destFile.getCanonicalFile())) {
            ModStorageManager.copyFile(sourceFile, destFile);
        }
        mod.installPath = destFile.getAbsolutePath();

        // Pre-extract assets & code cache
        try {
            ModStorageManager.getInstance().extractModPackage(destFile, mod.id);
        } catch (IOException ignored) {
            // Non-fatal during validation-only install if temp dir restricted
        }

        registeredMods.put(mod.id, mod);
        if (!loadOrder.contains(mod.id)) {
            loadOrder.add(mod.id);
        }

        calculateLoadOrder(loadOrder);
        saveRegistry();
        try {
            com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock.onModInstalled(getAllMods().size());
        } catch (Throwable ignored) {}
        return mod;
    }

    /**
     * Package metadata, Lua code, and optional assets into a real .zip and install it immediately.
     */
    public synchronized Mod createAndInstallMod(ModMetadata metadata, String luaCode, Map<String, File> assets)
            throws IOException, Mod.ModValidationException {
        if (metadata == null) {
            throw new Mod.ModValidationException("Mod metadata cannot be null");
        }
        metadata.validate();

        ModStorageManager storage = ModStorageManager.getInstance();
        String safeId = metadata.id.replaceAll("[^a-zA-Z0-9._-]", "_");
        File tempZip = new File(storage.getExportsDir(), safeId + "-" + metadata.version + ".zip");
        storage.packageModToZip(metadata, luaCode, assets, tempZip);

        // If updating an existing mod created by the user, replace cleanly
        Mod existing = registeredMods.get(metadata.id);
        if (existing != null) {
            boolean wasEnabled = existing.enabled;
            if (wasEnabled) {
                shutdownRuntimeForMod(metadata.id);
                existing.disable();
            }
            registeredMods.remove(metadata.id);
            Mod installed = installModFromFile(tempZip);
            if (wasEnabled) {
                installed.enable();
                saveRegistry();
                reloadEnabledModRuntimes();
            }
            try {
                com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock.onModCreated();
            } catch (Throwable ignored) {}
            return installed;
        }

        Mod installed = installModFromFile(tempZip);
        try {
            com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock.onModCreated();
        } catch (Throwable ignored) {}
        return installed;
    }

    /**
     * Export an installed mod to a target shareable .zip file.
     */
    public synchronized File exportModToZip(String modId, File targetZip) throws IOException {
        Mod mod = registeredMods.get(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }
        if (targetZip == null) {
            String safeId = mod.id.replaceAll("[^a-zA-Z0-9._-]", "_");
            targetZip = new File(ModStorageManager.getInstance().getExportsDir(),
                    safeId + "-" + mod.version + ".zip");
        }
        File sourceZip = (mod.installPath != null && !mod.installPath.isEmpty()) ? new File(mod.installPath) : null;
        File exported;
        if (sourceZip != null && sourceZip.exists() && sourceZip.isFile()) {
            ModStorageManager.copyFile(sourceZip, targetZip);
            exported = targetZip;
        } else {
            File cacheDir = ModStorageManager.getInstance().getExtractedCacheDir(modId);
            exported = ModStorageManager.getInstance().packageModToZip(cacheDir, targetZip);
        }
        try {
            com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock.onModExportedOrShared();
        } catch (Throwable ignored) {}
        return exported;
    }

    /**
     * Uninstall a mod (must be disabled first).
     */
    public synchronized void uninstallMod(String modId) throws IOException {
        Mod mod = registeredMods.get(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }
        if (mod.enabled) {
            throw new IOException("Cannot uninstall while mod is enabled");
        }

        shutdownRuntimeForMod(modId);
        ModStorageManager.getInstance().deleteExtractedCache(modId);

        if (mod.installPath != null && !mod.installPath.isEmpty()) {
            File modFile = new File(mod.installPath);
            if (modFile.exists() && !modFile.delete()) {
                throw new IOException("Failed to delete mod file: " + mod.installPath);
            }
        }

        registeredMods.remove(modId);
        loadOrder.remove(modId);
        saveRegistry();
    }

    public synchronized void enableMod(String modId) throws Mod.ModValidationException {
        Mod mod = getModById(modId);
        if (mod == null) {
            throw new Mod.ModValidationException("Mod not found: " + modId);
        }
        if (mod.enabled) {
            return;
        }

        mod.validate(this);

        List<Mod> enabledMods = getEnabledMods();
        enabledMods.add(mod);

        ConflictResolver.ConflictReport report = conflictResolver.detectConflicts(enabledMods);
        if (report.hasConflicts()) {
            throw new Mod.ModValidationException(
                    "Cannot enable mod due to conflicts: " + report.getSummary());
        }

        mod.enable();
        saveRegistry();
        if (useGlobalStorage) {
            reloadEnabledModRuntimes();
        }
    }

    public synchronized void disableMod(String modId) throws IOException {
        Mod mod = getModById(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }

        mod.disable();
        shutdownRuntimeForMod(modId);
        saveRegistry();
        if (useGlobalStorage) {
            ModAssetManager.getInstance().rebuildFromMods(getEnabledModsInLoadOrder());
        }
    }

    public synchronized void toggleMod(String modId) throws Mod.ModValidationException, IOException {
        Mod mod = getModById(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }
        if (mod.enabled) {
            disableMod(modId);
        } else {
            enableMod(modId);
        }
    }

    // ==================== LOAD ORDER & PRIORITY ====================

    public synchronized List<Mod> getAllMods() {
        List<Mod> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String modId : loadOrder) {
            Mod mod = registeredMods.get(modId);
            if (mod != null && seen.add(modId)) {
                result.add(mod);
            }
        }
        for (Mod mod : registeredMods.values()) {
            if (seen.add(mod.id)) {
                result.add(mod);
            }
        }
        return result;
    }

    public synchronized List<Mod> getEnabledMods() {
        return getEnabledModsInLoadOrder();
    }

    public synchronized List<Mod> getEnabledModsInLoadOrder() {
        List<Mod> result = new ArrayList<>();
        for (Mod mod : getAllMods()) {
            if (mod.enabled) {
                result.add(mod);
            }
        }
        return result;
    }

    public synchronized boolean hasEnabledMods() {
        for (Mod mod : registeredMods.values()) {
            if (mod.enabled) return true;
        }
        return false;
    }

    public synchronized void setLoadOrder(List<String> orderedIds) {
        List<String> next = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (orderedIds != null) {
            for (String id : orderedIds) {
                if (registeredMods.containsKey(id) && seen.add(id)) {
                    next.add(id);
                }
            }
        }
        for (String id : registeredMods.keySet()) {
            if (seen.add(id)) {
                next.add(id);
            }
        }
        loadOrder = next;
        saveRegistry();
        if (useGlobalStorage) {
            reloadEnabledModRuntimes();
        }
    }

    /**
     * Move a mod earlier (negative delta) or later (positive delta) in the load order.
     * Later mods override assets of earlier mods.
     */
    public synchronized boolean moveModPriority(String modId, int delta) {
        int idx = loadOrder.indexOf(modId);
        if (idx < 0 || delta == 0) return false;
        int target = Math.max(0, Math.min(loadOrder.size() - 1, idx + delta));
        if (target == idx) return false;
        loadOrder.remove(idx);
        loadOrder.add(target, modId);
        saveRegistry();
        if (useGlobalStorage) {
            reloadEnabledModRuntimes();
        }
        return true;
    }

    // ==================== LIVE LUA RUNTIMES ====================

    /**
     * Extract enabled mods, boot fresh LuaSandboxes with LuaGameAPI, execute code.lua & onLoad(),
     * register hooks, and rebuild ModAssetManager overrides.
     */
    public synchronized List<String> reloadEnabledModRuntimes() {
        List<String> errors = new ArrayList<>();
        shutdownAllRuntimes();
        HookManager.getInstance().clear();
        LuaGameAPI.clearAllModifiers();

        List<Mod> enabledMods = getEnabledModsInLoadOrder();
        ModStorageManager storage = ModStorageManager.getInstance();

        for (Mod mod : enabledMods) {
            try {
                // Extract package so assets & files are available on disk
                if (mod.installPath != null && !mod.installPath.isEmpty()) {
                    File pkg = new File(mod.installPath);
                    if (pkg.exists() && pkg.isFile()) {
                        storage.extractModPackage(pkg, mod.id);
                    }
                }

                // Register declared metadata hooks
                if (mod.hooks != null) {
                    for (Mod.ModHook h : mod.hooks) {
                        HookPoint pt = Mod.resolveHookPoint(h.hookId);
                        if (pt != null && h.luaFunction != null && !h.luaFunction.trim().isEmpty()) {
                            HookManager.getInstance().registerHook(mod.id, pt, h.luaFunction, h.priority);
                        }
                    }
                }

                // Create & cache sandbox + API
                if (mod.codeTemplate != null && !mod.codeTemplate.trim().isEmpty()) {
                    LuaSandbox sandbox = new LuaSandbox(mod.id);
                    LuaGameAPI api = new LuaGameAPI(mod.id);
                    org.luaj.vm2.LuaTable apiTable = api.toLuaTable();
                    sandbox.addGlobal("spd", apiTable);
                    sandbox.addGlobal("game", apiTable);

                    liveSandboxes.put(mod.id, sandbox);
                    liveApis.put(mod.id, api);

                    if (sandbox.isLuaAvailable()) {
                        sandbox.execute(mod.codeTemplate);
                        if (sandbox.hasFunction("onLoad")) {
                            sandbox.callFunctionRaw("onLoad");
                        }
                    }
                }
            } catch (Exception e) {
                errors.add("Mod '" + mod.name + "' runtime error: " + e.getMessage());
                shutdownRuntimeForMod(mod.id);
            }
        }

        // Rebuild external asset overrides in exact load order
        ModAssetManager.getInstance().rebuildFromMods(enabledMods);
        return errors;
    }

    public synchronized void shutdownRuntimeForMod(String modId) {
        if (modId == null) return;
        HookManager.getInstance().unregisterMod(modId);
        LuaGameAPI.clearModifiersForMod(modId);
        ModAssetManager.getInstance().unregisterMod(modId);
        LuaSandbox sb = liveSandboxes.remove(modId);
        if (sb != null) {
            sb.cleanup();
        }
        liveApis.remove(modId);
    }

    public synchronized void shutdownAllRuntimes() {
        for (LuaSandbox sb : liveSandboxes.values()) {
            try {
                sb.cleanup();
            } catch (Throwable ignored) {}
        }
        liveSandboxes.clear();
        liveApis.clear();
        LuaGameAPI.clearAllModifiers();
    }

    public synchronized LuaSandbox getLiveSandbox(String modId) {
        return liveSandboxes.get(modId);
    }

    public synchronized LuaGameAPI getLiveApi(String modId) {
        return liveApis.get(modId);
    }

    /**
     * Returns the live sandbox if present, otherwise creates and initializes one from codeTemplate.
     */
    public synchronized LuaSandbox getSandboxForMod(String modId) {
        LuaSandbox existing = liveSandboxes.get(modId);
        if (existing != null) {
            return existing;
        }
        Mod mod = registeredMods.get(modId);
        if (mod == null || mod.codeTemplate == null || mod.codeTemplate.isEmpty()) {
            return null;
        }
        try {
            LuaSandbox sandbox = new LuaSandbox(modId);
            LuaGameAPI api = new LuaGameAPI(modId);
            org.luaj.vm2.LuaTable apiTable = api.toLuaTable();
            sandbox.addGlobal("spd", apiTable);
            sandbox.addGlobal("game", apiTable);
            if (sandbox.isLuaAvailable()) {
                sandbox.execute(mod.codeTemplate);
            }
            liveSandboxes.put(modId, sandbox);
            liveApis.put(modId, api);
            return sandbox;
        } catch (Exception e) {
            System.err.println("Failed to create Lua sandbox for mod " + modId + ": " + e.getMessage());
            return null;
        }
    }

    // ==================== LOOKUPS & COUNTS ====================

    public synchronized Mod getModById(String modId) {
        return registeredMods.get(modId);
    }

    public synchronized Mod getModByName(String name) {
        if (name == null) return null;
        for (Mod mod : registeredMods.values()) {
            if (mod.name.equalsIgnoreCase(name)) {
                return mod;
            }
        }
        return null;
    }

    public synchronized boolean isInstalled(String modId) {
        return registeredMods.containsKey(modId);
    }

    public synchronized int getTotalModCount() {
        return registeredMods.size();
    }

    public synchronized int getEnabledModCount() {
        int count = 0;
        for (Mod mod : registeredMods.values()) {
            if (mod.enabled) count++;
        }
        return count;
    }

    public ConflictResolver getConflictResolver() {
        return conflictResolver;
    }

    // ==================== PERSISTENCE ====================

    public synchronized void saveRegistry() {
        if (!useGlobalStorage) return;
        try {
            if (Gdx.app == null) return;
            Bundle bundle = new Bundle();
            bundle.put(LOAD_ORDER_KEY, loadOrder.toArray(new String[0]));

            for (Mod mod : registeredMods.values()) {
                Bundle modBundle = new Bundle();
                mod.storeInBundle(modBundle);
                bundle.put(MOD_PREFIX + mod.id, modBundle);
            }
            SPDSettings.put(REGISTRY_KEY, bundle);
        } catch (Throwable ignored) {}
    }

    public synchronized void restoreRegistry() {
        List<String> savedOrder = restoreRegistryInternal();
        if (savedOrder != null && !savedOrder.isEmpty()) {
            calculateLoadOrder(savedOrder);
        }
    }

    private List<String> restoreRegistryInternal() {
        if (!useGlobalStorage) return null;
        try {
            if (Gdx.app == null) return null;
            Bundle bundle = SPDSettings.getBundle(REGISTRY_KEY);
            if (bundle == null) return null;

            for (Mod mod : registeredMods.values()) {
                Bundle modBundle = bundle.getBundle(MOD_PREFIX + mod.id);
                if (modBundle != null) {
                    mod.restoreFromBundle(modBundle);
                }
            }

            String[] savedArr = bundle.getStringArray(LOAD_ORDER_KEY);
            if (savedArr != null && savedArr.length > 0) {
                return new ArrayList<>(Arrays.asList(savedArr));
            }
        } catch (Throwable ignored) {}
        return null;
    }

    @Override
    public synchronized String toString() {
        return String.format("ModRegistry{total=%d, enabled=%d, mods=%s}",
                getTotalModCount(), getEnabledModCount(), registeredMods.keySet());
    }
}
