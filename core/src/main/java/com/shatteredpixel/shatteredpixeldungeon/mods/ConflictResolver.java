package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.util.*;

/**
 * Detects and resolves conflicts between mods.
 * Provides:
 * - Conflict detection (direct conflicts, hook conflicts, asset conflicts)
 * - Load order calculation (topological sort based on dependencies)
 * - Conflict reporting with resolution suggestions
 */
public class ConflictResolver {
    /**
     * Analyze a set of mods and detect conflicts
     * @return ConflictReport with detected issues
     */
    public ConflictReport detectConflicts(List<Mod> mods) {
        ConflictReport report = new ConflictReport();

        // Check direct conflicts
        detectDirectConflicts(mods, report);

        // Check hook conflicts
        detectHookConflicts(mods, report);

        // Check asset conflicts
        detectAssetConflicts(mods, report);

        // Check dependency issues
        detectDependencyIssues(mods, report);

        return report;
    }

    /**
     * Detect direct mod conflicts (explicit incompatibilities)
     */
    private void detectDirectConflicts(List<Mod> mods, ConflictReport report) {
        for (Mod mod : mods) {
            for (String conflictId : mod.conflicts) {
                for (Mod other : mods) {
                    if (other.id.equals(conflictId)) {
                        report.addConflict(
                            new Conflict(
                                Conflict.Type.DIRECT,
                                mod.id,
                                other.id,
                                String.format("%s explicitly conflicts with %s", mod.name, other.name)
                            )
                        );
                    }
                }
            }
        }
    }

    /**
     * Detect conflicts from competing hook handlers
     * When multiple mods hook the same point, they must be compatible
     */
    private void detectHookConflicts(List<Mod> mods, ConflictReport report) {
        Map<String, List<Mod>> hookMap = new HashMap<>();  // hookId -> List<Mods>

        // Build map of hooks to mods
        for (Mod mod : mods) {
            for (Mod.ModHook hook : mod.hooks) {
                hookMap.computeIfAbsent(hook.hookId, k -> new ArrayList<>()).add(mod);
            }
        }

        // Check for multiple handlers on same hook
        for (Map.Entry<String, List<Mod>> entry : hookMap.entrySet()) {
            String hookId = entry.getKey();
            List<Mod> hookedMods = entry.getValue();

            if (hookedMods.size() > 1) {
                // Multiple mods hook the same point
                // This is allowed if priority is different (LIFO order)
                // But we should warn about potential compatibility issues

                // Sort by priority (higher first)
                hookedMods.sort((a, b) -> {
                    int aPriority = 0, bPriority = 0;
                    for (Mod.ModHook hook : a.hooks) {
                        if (hook.hookId.equals(hookId)) {
                            aPriority = hook.priority;
                            break;
                        }
                    }
                    for (Mod.ModHook hook : b.hooks) {
                        if (hook.hookId.equals(hookId)) {
                            bPriority = hook.priority;
                            break;
                        }
                    }
                    return Integer.compare(bPriority, aPriority);
                });

                // Create warning (not necessarily a blocker, but needs testing)
                StringBuilder modList = new StringBuilder();
                for (int i = 0; i < hookedMods.size(); i++) {
                    if (i > 0) modList.append(", ");
                    modList.append(hookedMods.get(i).name);
                }

                report.addWarning(
                    new Conflict(
                        Conflict.Type.HOOK,
                        hookedMods.get(0).id,
                        hookedMods.get(1).id,
                        String.format(
                            "Multiple mods hook %s: %s (execution order: %s)",
                            hookId,
                            modList,
                            "LIFO (last registered first)"
                        )
                    )
                );
            }
        }
    }

    /**
     * Detect conflicts from asset replacements
     * When multiple mods replace the same asset, last-loaded wins
     */
    private void detectAssetConflicts(List<Mod> mods, ConflictReport report) {
        Map<String, List<Mod>> assetMap = new HashMap<>();  // originalAsset -> List<Mods>

        // Build map of assets to mods that replace them
        for (Mod mod : mods) {
            for (Mod.AssetReplacement asset : mod.assets) {
                assetMap.computeIfAbsent(asset.originalAsset, k -> new ArrayList<>()).add(mod);
            }
        }

        // Check for multiple replacements of same asset
        for (Map.Entry<String, List<Mod>> entry : assetMap.entrySet()) {
            String assetPath = entry.getKey();
            List<Mod> replacingMods = entry.getValue();

            if (replacingMods.size() > 1) {
                // Last mod in load order wins
                Mod winning = replacingMods.get(replacingMods.size() - 1);
                Mod losing = replacingMods.get(0);

                report.addWarning(
                    new Conflict(
                        Conflict.Type.ASSET,
                        losing.id,
                        winning.id,
                        String.format(
                            "Both mods replace %s. %s wins (loads later)",
                            assetPath,
                            winning.name
                        )
                    )
                );
            }
        }
    }

    /**
     * Detect dependency resolution issues
     */
    private void detectDependencyIssues(List<Mod> mods, ConflictReport report) {
        Set<String> modIds = new HashSet<>();
        for (Mod mod : mods) {
            modIds.add(mod.id);
        }

        for (Mod mod : mods) {
            for (Mod.ModDependency dep : mod.dependencies) {
                if (!modIds.contains(dep.modId)) {
                    report.addConflict(
                        new Conflict(
                            Conflict.Type.DEPENDENCY,
                            mod.id,
                            dep.modId,
                            String.format(
                                "%s requires %s (not installed or disabled)",
                                mod.name,
                                dep.modId
                            )
                        )
                    );
                }
            }
        }
    }

    /**
     * Calculate load order using topological sort
     * Ensures dependencies load before dependents
     * @return List of mod IDs in correct load order
     */
    public List<String> calculateLoadOrder(List<Mod> mods) {
        // Build adjacency map: modId -> list of mods that depend on it
        Map<String, List<String>> dependsOn = new HashMap<>();  // modId -> [mods that depend on this]
        Map<String, Integer> inDegree = new HashMap<>();  // modId -> dependency count
        Map<String, Mod> modMap = new HashMap<>();  // modId -> Mod

        // Initialize
        for (Mod mod : mods) {
            modMap.put(mod.id, mod);
            dependsOn.put(mod.id, new ArrayList<>());
            inDegree.put(mod.id, 0);
        }

        // Build dependency graph
        for (Mod mod : mods) {
            int depCount = 0;
            for (Mod.ModDependency dep : mod.dependencies) {
                if (modMap.containsKey(dep.modId)) {
                    dependsOn.get(dep.modId).add(mod.id);
                    depCount++;
                }
            }
            inDegree.put(mod.id, depCount);
        }

        // Topological sort (Kahn's algorithm)
        List<String> loadOrder = new ArrayList<>();
        Queue<String> queue = new LinkedList<>();

        // Start with nodes that have no dependencies
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        while (!queue.isEmpty()) {
            String modId = queue.poll();
            loadOrder.add(modId);

            // Process nodes that depend on this
            for (String dependent : dependsOn.get(modId)) {
                inDegree.put(dependent, inDegree.get(dependent) - 1);
                if (inDegree.get(dependent) == 0) {
                    queue.offer(dependent);
                }
            }
        }

        // If not all mods were added, there's a circular dependency
        if (loadOrder.size() != mods.size()) {
            // Fallback: return in original order (may cause issues)
            loadOrder.clear();
            for (Mod mod : mods) {
                loadOrder.add(mod.id);
            }
        }

        return loadOrder;
    }

    /**
     * Report of detected conflicts with categorization
     */
    public static class ConflictReport {
        private List<Conflict> conflicts;      // Hard blockers
        private List<Conflict> warnings;       // Issues but might work
        private String summary;

        public ConflictReport() {
            this.conflicts = new ArrayList<>();
            this.warnings = new ArrayList<>();
            this.summary = "";
        }

        public void addConflict(Conflict conflict) {
            conflicts.add(conflict);
            updateSummary();
        }

        public void addWarning(Conflict warning) {
            warnings.add(warning);
            updateSummary();
        }

        public boolean hasConflicts() {
            return !conflicts.isEmpty();
        }

        public boolean hasWarnings() {
            return !warnings.isEmpty();
        }

        public List<Conflict> getConflicts() {
            return new ArrayList<>(conflicts);
        }

        public List<Conflict> getWarnings() {
            return new ArrayList<>(warnings);
        }

        public String getSummary() {
            return summary;
        }

        private void updateSummary() {
            StringBuilder sb = new StringBuilder();
            if (!conflicts.isEmpty()) {
                sb.append(conflicts.size()).append(" conflict(s): ");
                for (int i = 0; i < Math.min(conflicts.size(), 3); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(conflicts.get(i).message);
                }
                if (conflicts.size() > 3) {
                    sb.append(", and ").append(conflicts.size() - 3).append(" more");
                }
            }
            if (!warnings.isEmpty()) {
                if (sb.length() > 0) sb.append("; ");
                sb.append(warnings.size()).append(" warning(s)");
            }
            this.summary = sb.toString();
        }

        @Override
        public String toString() {
            return String.format(
                "ConflictReport{conflicts=%d, warnings=%d}",
                conflicts.size(),
                warnings.size()
            );
        }
    }

    /**
     * Represents a single conflict or warning
     */
    public static class Conflict {
        public enum Type {
            DIRECT,      // Explicit mod conflict
            HOOK,        // Multiple mods hook same point
            ASSET,       // Multiple mods replace same asset
            DEPENDENCY   // Missing or disabled dependency
        }

        public Type type;
        public String modId1;
        public String modId2;  // May be null for some conflicts
        public String message;

        public Conflict(Type type, String modId1, String modId2, String message) {
            this.type = type;
            this.modId1 = modId1;
            this.modId2 = modId2;
            this.message = message;
        }

        @Override
        public String toString() {
            return String.format("[%s] %s <-> %s: %s", type, modId1, modId2, message);
        }
    }
}
