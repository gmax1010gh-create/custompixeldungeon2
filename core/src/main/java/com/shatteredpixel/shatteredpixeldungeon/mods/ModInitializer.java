package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.io.File;
import java.util.*;

/**
 * Initializes the mod system at game startup.
 * Discovers installed mod packages via {@link ModStorageManager}, restores enabled states
 * and persisted load order in {@link ModRegistry}, extracts enabled packages, boots sandboxed
 * Lua runtimes with {@link LuaGameAPI}, registers hooks, and loads {@link ModAssetManager} overrides.
 */
public class ModInitializer {
    private static boolean initialized = false;
    private static final List<String> initErrors = new ArrayList<>();

    /**
     * Initialize mod system at game startup (idempotent).
     */
    public static synchronized void initializeModSystem() {
        if (initialized) {
            return;
        }
        runInitialization();
    }

    /**
     * Force a full re-scan and reload of installed & enabled mods.
     */
    public static synchronized void reinitialize() {
        initialized = false;
        runInitialization();
    }

    private static void runInitialization() {
        long startTime = System.currentTimeMillis();
        initErrors.clear();

        try {
            safeLog("=== MOD SYSTEM INITIALIZATION START ===");

            // Ensure storage directories exist
            ModStorageManager storage = ModStorageManager.getInstance();
            File installedDir = storage.getInstalledModsDir();
            if (!installedDir.exists()) {
                installedDir.mkdirs();
            }

            // Load registry from disk and restore enabled states + persisted load order
            ModRegistry registry = ModRegistry.getInstance();
            HookManager.getInstance();
            registry.loadRegistry();

            safeLog("Discovered " + registry.getTotalModCount() + " mod(s), "
                    + registry.getEnabledModCount() + " enabled");

            // Boot Lua runtimes, register hooks, and rebuild asset overrides for enabled mods
            List<String> runtimeErrors = registry.reloadEnabledModRuntimes();
            initErrors.addAll(runtimeErrors);

            initialized = true;

            long elapsed = System.currentTimeMillis() - startTime;
            safeLog("=== MOD SYSTEM INITIALIZATION COMPLETE (" + elapsed + "ms) ===");

            if (!initErrors.isEmpty()) {
                logInitWarnings();
            }
        } catch (Exception e) {
            String msg = "MOD SYSTEM ERROR: " + e.getMessage();
            initErrors.add(msg);
            safeWarn(msg);
            initialized = true;
        }
    }

    private static void logInitWarnings() {
        safeWarn("=== MOD INITIALIZATION WARNINGS ===");
        for (String error : initErrors) {
            safeWarn("  " + error);
        }
    }

    private static void safeLog(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.i(msg);
            }
        } catch (Throwable ignored) {}
    }

    private static void safeWarn(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.w(msg);
            }
        } catch (Throwable ignored) {}
    }

    public static synchronized List<String> getInitErrors() {
        return new ArrayList<>(initErrors);
    }

    public static synchronized boolean isInitialized() {
        return initialized;
    }
}
