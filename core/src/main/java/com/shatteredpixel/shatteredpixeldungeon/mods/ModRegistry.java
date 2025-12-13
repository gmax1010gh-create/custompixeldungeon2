package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.watabou.utils.Bundle;
import java.io.*;
import java.util.*;

/**
 * Manages all installed mods and their state.
 * Handles:
 * - Loading/unloading mods from disk
 * - Persistent storage of mod enable/disable state
 * - Conflict detection and resolution
 * - Dependency tracking
 * - Mod execution order (load order)
 *
 * Registry is stored as a serialized Bundle in SPDSettings
 */
public class ModRegistry {
    private static final String REGISTRY_KEY = "modRegistry";
    private static final String MOD_PREFIX = "mod_";
    private static final String LOAD_ORDER_KEY = "mod_loadOrder";

    private static ModRegistry instance;

    // In-memory registry
    private Map<String, Mod> registeredMods; // id -> Mod
    private List<String> loadOrder; // Ordered list of mod IDs (enables first)
    private File modsDirectory; // Where mods are stored
    private ConflictResolver conflictResolver;

    /**
     * Singleton instance
     */
    public static synchronized ModRegistry getInstance() {
        if (instance == null) {
            instance = new ModRegistry(new File("mods"));
        }
        return instance;
    }

    public ModRegistry(File modsDirectory) {
        this.registeredMods = new LinkedHashMap<>(); // Preserve insertion order
        this.loadOrder = new ArrayList<>();
        this.modsDirectory = modsDirectory;
        this.conflictResolver = new ConflictResolver();

        // Create mods directory if it doesn't exist
        if (!modsDirectory.exists()) {
            modsDirectory.mkdirs();
        }
    }

    /**
     * Load all mods from disk and restore their enabled state
     */
    public void loadRegistry() throws IOException {
        registeredMods.clear();
        loadOrder.clear();

        // Scan mods directory for ZIP files
        File[] modFiles = modsDirectory.listFiles((dir, name) -> name.endsWith(".zip"));
        if (modFiles == null) {
            modFiles = new File[0];
        }

        // Load each mod
        for (File modFile : modFiles) {
            try {
                Mod mod = Mod.loadFromFile(modFile.getAbsolutePath());
                registeredMods.put(mod.id, mod);
            } catch (Mod.ModValidationException e) {
                System.err.println("Failed to load mod: " + modFile.getName() + " - " + e.getMessage());
            }
        }

        // Restore enabled state from persistent storage
        restoreEnabledState();

        // Calculate load order
        calculateLoadOrder();
    }

    /**
     * Restore which mods were enabled in the last session
     */
    private void restoreEnabledState() {
        restoreRegistry();
    }

    /**
     * Calculate the proper load order for mods based on dependencies
     * Uses topological sort to ensure dependencies load before dependents
     */
    private void calculateLoadOrder() {
        loadOrder = conflictResolver.calculateLoadOrder(
                new ArrayList<>(registeredMods.values()));
    }

    /**
     * Install a new mod from a ZIP file
     * Copies the file to the mods directory and registers it
     */
    public Mod installMod(String sourceZipPath) throws IOException, Mod.ModValidationException {
        File sourceFile = new File(sourceZipPath);
        if (!sourceFile.exists()) {
            throw new FileNotFoundException("Mod file not found: " + sourceZipPath);
        }

        // Load and validate mod
        Mod mod = Mod.loadFromFile(sourceZipPath);

        // Check if already installed
        if (registeredMods.containsKey(mod.id)) {
            throw new Mod.ModValidationException(
                    "Mod already installed: " + mod.id + " v" + mod.version);
        }

        // Copy to mods directory
        String destPath = modsDirectory.getAbsolutePath() + File.separator + mod.id + ".zip";
        File destFile = new File(destPath);

        copyFile(sourceFile, destFile);
        mod.installPath = destPath;

        // Register mod
        registeredMods.put(mod.id, mod);

        // Validate dependencies
        mod.validate(this);

        // Update load order
        calculateLoadOrder();

        saveRegistry();

        return mod;
    }

    /**
     * Uninstall a mod (delete from disk and registry)
     */
    public void uninstallMod(String modId) throws IOException {
        Mod mod = registeredMods.get(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }

        // Cannot uninstall while enabled
        if (mod.enabled) {
            throw new IOException("Cannot uninstall while mod is enabled");
        }

        // Delete file
        File modFile = new File(mod.installPath);
        if (modFile.exists()) {
            if (!modFile.delete()) {
                throw new IOException("Failed to delete mod file: " + mod.installPath);
            }
        }

        // Remove from registry
        registeredMods.remove(modId);
        loadOrder.remove(modId);

        saveRegistry();
    }

    /**
     * Enable a mod and check for conflicts
     * 
     * @throws Mod.ModValidationException if conflicts are found
     */
    public void enableMod(String modId) throws Mod.ModValidationException {
        Mod mod = getModById(modId);
        if (mod == null) {
            throw new Mod.ModValidationException("Mod not found: " + modId);
        }

        if (mod.enabled) {
            return; // Already enabled
        }

        // Validate dependencies
        mod.validate(this);

        // Check for conflicts with other enabled mods
        List<Mod> enabledMods = getEnabledMods();
        enabledMods.add(mod);

        ConflictResolver.ConflictReport report = conflictResolver.detectConflicts(enabledMods);
        if (report.hasConflicts()) {
            throw new Mod.ModValidationException(
                    "Cannot enable mod due to conflicts: " + report.getSummary());
        }

        // All checks passed, enable it
        mod.enable();
        saveRegistry();
    }

    /**
     * Disable a mod
     */
    public void disableMod(String modId) throws IOException {
        Mod mod = getModById(modId);
        if (mod == null) {
            throw new IOException("Mod not found: " + modId);
        }

        mod.disable();
        saveRegistry();
    }

    /**
     * Toggle mod enabled state
     */
    public void toggleMod(String modId) throws Mod.ModValidationException, IOException {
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

    /**
     * Get all registered mods in load order
     */
    public List<Mod> getAllMods() {
        List<Mod> result = new ArrayList<>();
        for (String modId : loadOrder) {
            Mod mod = registeredMods.get(modId);
            if (mod != null) {
                result.add(mod);
            }
        }
        return result;
    }

    /**
     * Get only enabled mods in load order
     */
    public List<Mod> getEnabledMods() {
        List<Mod> result = new ArrayList<>();
        for (Mod mod : getAllMods()) {
            if (mod.enabled) {
                result.add(mod);
            }
        }
        return result;
    }

    /**
     * Get mod by ID
     */
    public Mod getModById(String modId) {
        return registeredMods.get(modId);
    }

    /**
     * Get mod by name (case-insensitive)
     */
    public Mod getModByName(String name) {
        for (Mod mod : registeredMods.values()) {
            if (mod.name.equalsIgnoreCase(name)) {
                return mod;
            }
        }
        return null;
    }

    /**
     * Get the Lua sandbox for a specific mod
     * Creates a new sandbox from the mod's code template if needed
     * Returns null if the mod doesn't exist or has no code template
     */
    public LuaSandbox getSandboxForMod(String modId) {
        Mod mod = registeredMods.get(modId);
        if (mod == null) {
            return null;
        }

        // Create sandbox from mod's code template
        if (mod.codeTemplate != null && !mod.codeTemplate.isEmpty()) {
            try {
                return new LuaSandbox(modId);
            } catch (Exception e) {
                System.err.println("Failed to create Lua sandbox for mod " + modId + ": " + e.getMessage());
                return null;
            }
        }
        return null;
    }

    /**
     * Check if a mod is installed
     */
    public boolean isInstalled(String modId) {
        return registeredMods.containsKey(modId);
    }

    /**
     * Get count of all mods
     */
    public int getTotalModCount() {
        return registeredMods.size();
    }

    /**
     * Get count of enabled mods
     */
    public int getEnabledModCount() {
        return (int) registeredMods.values().stream().filter(m -> m.enabled).count();
    }

    /**
     * Save registry state to persistent storage
     */
    public void saveRegistry() {
        Bundle bundle = new Bundle();

        // Save load order
        String[] loadOrderArray = loadOrder.toArray(new String[0]);
        bundle.put(LOAD_ORDER_KEY, loadOrderArray);

        // Save each mod's state
        for (Mod mod : registeredMods.values()) {
            Bundle modBundle = new Bundle();
            mod.storeInBundle(modBundle);
            bundle.put(MOD_PREFIX + mod.id, modBundle);
        }

        com.shatteredpixel.shatteredpixeldungeon.SPDSettings.put(REGISTRY_KEY, bundle);
    }

    /**
     * Restore registry state from persistent storage
     */
    public void restoreRegistry() {
        Bundle bundle = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.getBundle(REGISTRY_KEY);
        if (bundle == null)
            return;

        // Restore mod states
        for (Mod mod : registeredMods.values()) {
            Bundle modBundle = bundle.getBundle(MOD_PREFIX + mod.id);
            if (modBundle != null) {
                mod.restoreFromBundle(modBundle);
            }
        }

        // Note: We recalculate load order based on dependencies in loadRegistry,
        // but we could respect the saved order if we wanted to support manual
        // reordering.
        // For now, we'll stick to dependency-based sorting.
    }

    /**
     * Get conflict detector
     */
    public ConflictResolver getConflictResolver() {
        return conflictResolver;
    }

    /**
     * Utility: Copy file
     */
    private void copyFile(File source, File dest) throws IOException {
        try (InputStream in = new FileInputStream(source);
                OutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
        }
    }

    @Override
    public String toString() {
        return String.format("ModRegistry{total=%d, enabled=%d, mods=%s}",
                getTotalModCount(),
                getEnabledModCount(),
                registeredMods.keySet());
    }
}
