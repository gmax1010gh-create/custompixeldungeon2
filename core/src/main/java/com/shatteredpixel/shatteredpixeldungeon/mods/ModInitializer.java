package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Initializes the mod system at game startup.
 * Loads mod metadata, resolves dependencies, and prepares mods for execution.
 *
 * Called once during ShatteredPixelDungeon.create() BEFORE TitleScene initialization.
 */
public class ModInitializer {
    private static boolean initialized = false;
    private static final List<String> initErrors = new ArrayList<>();
    private static final File MODS_DIRECTORY = new File("mods");

    /**
     * Initialize mod system at game startup
     * Called from ShatteredPixelDungeon.create() BEFORE TitleScene
     */
    public static void initializeModSystem() {
        if (initialized) {
            return;
        }

        long startTime = System.currentTimeMillis();

        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("=== MOD SYSTEM INITIALIZATION START ===");

            // Step 1: Create mods directory if needed
            if (!MODS_DIRECTORY.exists()) {
                MODS_DIRECTORY.mkdirs();
            }

            // Step 2: Initialize core managers
            ModRegistry registry = ModRegistry.getInstance();
            HookManager.getInstance();

            // Step 3: Load mod metadata from mods/ directory
            List<Mod> mods = loadModsFromDirectory();
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Found " + mods.size() + " mods");

            // Step 4: Resolve dependencies and find enabled mods
            List<Mod> enabledMods = resolveModOrder(mods);
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Enabled mods: " + enabledMods.size());

            // Step 5: Initialize each mod in dependency order
            for (Mod mod : enabledMods) {
                try {
                    initializeMod(mod);
                } catch (Exception e) {
                    handleModInitError(mod, e);
                }
            }

            initialized = true;

            long elapsed = System.currentTimeMillis() - startTime;
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                "=== MOD SYSTEM INITIALIZATION COMPLETE (" + elapsed + "ms) ==="
            );

            // Step 6: Show warnings if any mods failed
            if (!initErrors.isEmpty()) {
                logInitWarnings();
            }

        } catch (Exception e) {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("MOD SYSTEM FATAL ERROR: " + e.getMessage());
            enterSafeMode();
        }
    }

    /**
     * Load all mods from the mods/ directory
     */
    private static List<Mod> loadModsFromDirectory() throws IOException {
        List<Mod> mods = new ArrayList<>();

        if (!MODS_DIRECTORY.exists()) {
            return mods;
        }

        File[] files = MODS_DIRECTORY.listFiles((dir, name) -> name.endsWith(".zip"));
        if (files == null) {
            return mods;
        }

        for (File modFile : files) {
            try {
                Mod mod = Mod.loadFromFile(modFile.getAbsolutePath());
                mods.add(mod);
            } catch (Mod.ModValidationException e) {
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
                    "Failed to load mod: " + modFile.getName() + " - " + e.getMessage()
                );
                initErrors.add("Mod '" + modFile.getName() + "' failed to load: " + e.getMessage());
            }
        }

        return mods;
    }

    /**
     * Resolve mod load order based on dependencies
     */
    private static List<Mod> resolveModOrder(List<Mod> mods) {
        List<Mod> enabled = new ArrayList<>();

        // Filter to enabled mods only
        List<Mod> enabledMods = mods.stream()
            .filter(mod -> mod.enabled)
            .collect(Collectors.toList());

        // Check each mod's dependencies
        for (Mod mod : enabledMods) {
            if (!checkDependencies(mod, enabledMods)) {
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                    "Disabling " + mod.id + ": missing dependencies"
                );
                mod.disable();
                initErrors.add("Mod '" + mod.name + "' disabled: missing dependencies");
                continue;
            }

            enabled.add(mod);
        }

        // Topological sort by dependencies
        try {
            return topologicalSort(enabled);
        } catch (Exception e) {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("Failed to resolve mod order: " + e.getMessage());
            return enabled;  // Fallback: use original order
        }
    }

    /**
     * Initialize a single mod
     */
    private static void initializeMod(Mod mod) throws Exception {
        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Initializing mod: " + mod.id);

        long startTime = System.currentTimeMillis();

        // TODO: In full implementation:
        // 1. Extract mod ZIP if needed
        // 2. Initialize Lua environment (sandboxed)
        // 3. Load mod.lua
        // 4. Execute onLoad() hook
        // 5. Register hooks from mod
        // 6. Register assets from mod
        // 7. Load persistent mod data

        // For now, just validate the mod
        mod.validate(ModRegistry.getInstance());

        long elapsed = System.currentTimeMillis() - startTime;
        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
            "Mod initialized: " + mod.id + " (" + elapsed + "ms)"
        );
    }

    /**
     * Handle mod initialization error
     */
    private static void handleModInitError(Mod mod, Exception e) {
        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
            "Failed to initialize mod: " + mod.id + " - " + e.getMessage()
        );

        // Disable mod
        mod.disable();

        // Add to error list
        String error = "Mod '" + mod.name + "' failed to load: " + e.getMessage();
        initErrors.add(error);
    }

    /**
     * Log initialization warnings
     */
    private static void logInitWarnings() {
        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("=== MOD INITIALIZATION WARNINGS ===");
        for (String error : initErrors) {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("  " + error);
        }
    }

    /**
     * Enter safe mode: disable all mods
     */
    private static void enterSafeMode() {
        com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("ENTERING SAFE MODE - ALL MODS DISABLED");

        ModRegistry registry = ModRegistry.getInstance();
        try {
            for (Mod mod : registry.getAllMods()) {
                mod.disable();
            }
            registry.saveRegistry();
        } catch (Exception ignored) {}
    }

    /**
     * Check if mod dependencies are satisfied
     */
    private static boolean checkDependencies(Mod mod, List<Mod> availableMods) {
        for (Mod.ModDependency dep : mod.dependencies) {
            boolean found = availableMods.stream()
                .anyMatch(m -> m.id.equals(dep.modId) && m.enabled);

            if (!found) {
                return false;
            }
        }
        return true;
    }

    /**
     * Topological sort of mods by dependencies (Kahn's algorithm)
     */
    private static List<Mod> topologicalSort(List<Mod> mods) throws Exception {
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, List<String>> graph = new HashMap<>();
        Map<String, Mod> modMap = new HashMap<>();

        // Initialize
        for (Mod mod : mods) {
            modMap.put(mod.id, mod);
            inDegree.put(mod.id, 0);
            graph.put(mod.id, new ArrayList<>());
        }

        // Build dependency graph
        for (Mod mod : mods) {
            for (Mod.ModDependency dep : mod.dependencies) {
                if (modMap.containsKey(dep.modId)) {
                    graph.get(dep.modId).add(mod.id);
                    inDegree.put(mod.id, inDegree.get(mod.id) + 1);
                }
            }
        }

        // Topological sort
        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.add(entry.getKey());
            }
        }

        List<Mod> sorted = new ArrayList<>();
        while (!queue.isEmpty()) {
            String modId = queue.poll();
            sorted.add(modMap.get(modId));

            for (String dependent : graph.get(modId)) {
                inDegree.put(dependent, inDegree.get(dependent) - 1);
                if (inDegree.get(dependent) == 0) {
                    queue.add(dependent);
                }
            }
        }

        // Check for circular dependencies
        if (sorted.size() != mods.size()) {
            throw new Exception("Circular dependency detected in mods");
        }

        return sorted;
    }

    /**
     * Get list of initialization errors
     */
    public static List<String> getInitErrors() {
        return new ArrayList<>(initErrors);
    }

    /**
     * Check if system was initialized successfully
     */
    public static boolean isInitialized() {
        return initialized;
    }
}
