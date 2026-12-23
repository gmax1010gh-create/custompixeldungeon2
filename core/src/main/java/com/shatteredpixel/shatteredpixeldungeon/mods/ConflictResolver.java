package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.watabou.noosa.Game;

import java.io.IOException;
import java.util.*;

/**
 * Detects and resolves conflicts between mods.
 * Provides:
 * - Direct incompatibility detection (deduplicated pairs)
 * - Missing, disabled, and version-mismatched dependency checks
 * - Circular dependency detection (both in reports and calculateLoadOrder)
 * - Game version compatibility checks
 * - Overlapping hook detection (metadata + live HookManager) with priority collision warnings
 * - Overlapping asset override detection (metadata + live ModAssetManager)
 * - Resolution helpers for disabling or reprioritizing mods
 */
public class ConflictResolver {

    public enum ConflictSeverity {
        ERROR,
        WARNING
    }

    /**
     * Compact summary of conflict counts for badges and status cards.
     */
    public static class ConflictSummary {
        public final int errorCount;
        public final int warningCount;

        public ConflictSummary(int errorCount, int warningCount) {
            this.errorCount = errorCount;
            this.warningCount = warningCount;
        }

        public boolean hasErrors() {
            return errorCount > 0;
        }

        public boolean hasWarnings() {
            return warningCount > 0;
        }

        public boolean isClean() {
            return errorCount == 0 && warningCount == 0;
        }

        public int totalCount() {
            return errorCount + warningCount;
        }
    }

    /**
     * Analyze a set of mods and detect conflicts using the current game version.
     */
    public ConflictReport detectConflicts(List<Mod> mods) {
        return detectConflicts(mods, null, Game.version, false);
    }

    /**
     * Analyze a set of mods with access to the full registry (to distinguish missing vs disabled
     * dependencies) and optionally inspect live HookManager/ModAssetManager registrations.
     */
    public ConflictReport detectConflicts(List<Mod> mods, ModRegistry registry, boolean includeRuntimeSources) {
        return detectConflicts(mods, registry, Game.version, includeRuntimeSources);
    }

    /**
     * Full analysis overload allowing explicit game version (useful for testing).
     */
    public ConflictReport detectConflicts(List<Mod> mods, ModRegistry registry, String gameVersion,
                                          boolean includeRuntimeSources) {
        ConflictReport report = new ConflictReport();
        if (mods == null || mods.isEmpty()) {
            return report;
        }

        // 1. Declared incompatibilities (ERROR)
        detectDirectConflicts(mods, report);

        // 2. Missing, disabled, or version-mismatched dependencies (ERROR)
        detectDependencyIssues(mods, registry, report);

        // 3. Circular dependencies (ERROR)
        detectCircularDependencies(mods, report);

        // 4. Game version compatibility (WARNING)
        detectVersionIssues(mods, gameVersion, report);

        // 5. Overlapping hook registrations & priority collisions (WARNING)
        detectHookConflicts(mods, report, includeRuntimeSources);

        // 6. Overlapping asset override paths (WARNING)
        detectAssetConflicts(mods, report, includeRuntimeSources);

        return report;
    }

    /**
     * Quick summary helper for currently enabled mods in ModRegistry.
     */
    public ConflictSummary summarizeEnabledMods(ModRegistry registry) {
        if (registry == null) {
            return new ConflictSummary(0, 0);
        }
        return detectConflicts(registry.getEnabledMods(), registry, Game.version, true).getSummaryInfo();
    }

    /**
     * Detect direct mod conflicts (explicit incompatibilities), deduplicated per unordered pair.
     */
    private void detectDirectConflicts(List<Mod> mods, ConflictReport report) {
        Map<String, Mod> modMap = buildModMap(mods);
        Set<String> reportedPairs = new HashSet<>();

        for (Mod mod : mods) {
            if (mod.conflicts == null) continue;
            for (String conflictId : mod.conflicts) {
                if (conflictId == null || conflictId.equals(mod.id)) continue;
                Mod other = modMap.get(conflictId);
                if (other != null) {
                    String pairKey = canonicalPairKey(mod.id, other.id);
                    if (reportedPairs.add(pairKey)) {
                        Conflict c = new Conflict(
                            Conflict.Type.DIRECT,
                            ConflictSeverity.ERROR,
                            mod.id,
                            other.id,
                            String.format("%s explicitly conflicts with %s", displayName(mod), displayName(other))
                        );
                        c.detail = mod.id + " <-> " + other.id;
                        c.affectedMods.add(mod.id);
                        c.affectedMods.add(other.id);
                        report.addConflict(c);
                    }
                }
            }
        }
    }

    /**
     * Detect missing, disabled, or version-mismatched dependencies.
     */
    private void detectDependencyIssues(List<Mod> mods, ModRegistry registry, ConflictReport report) {
        Map<String, Mod> activeMap = buildModMap(mods);
        Set<String> reported = new HashSet<>();

        for (Mod mod : mods) {
            if (mod.dependencies == null) continue;
            for (Mod.ModDependency dep : mod.dependencies) {
                if (dep == null || dep.modId == null || dep.modId.isEmpty()) continue;
                String key = mod.id + "->" + dep.modId;
                if (!reported.add(key)) continue;

                Mod activeDep = activeMap.get(dep.modId);
                if (activeDep == null) {
                    Mod installedDep = registry != null ? registry.getModById(dep.modId) : null;
                    String status = (installedDep != null) ? "installed but disabled" : "not installed";
                    Conflict c = new Conflict(
                        Conflict.Type.DEPENDENCY,
                        ConflictSeverity.ERROR,
                        mod.id,
                        dep.modId,
                        String.format("%s requires %s (%s)", displayName(mod), dep.modId, status)
                    );
                    c.detail = (dep.versionConstraint != null && !dep.versionConstraint.isEmpty())
                        ? dep.modId + " (" + dep.versionConstraint + ")"
                        : dep.modId;
                    c.affectedMods.add(mod.id);
                    c.affectedMods.add(dep.modId);
                    report.addConflict(c);
                } else if (!matchesVersionConstraint(activeDep.version, dep.versionConstraint)) {
                    Conflict c = new Conflict(
                        Conflict.Type.DEPENDENCY,
                        ConflictSeverity.ERROR,
                        mod.id,
                        activeDep.id,
                        String.format(
                            "%s requires %s %s (active version: %s)",
                            displayName(mod),
                            displayName(activeDep),
                            dep.versionConstraint,
                            activeDep.version
                        )
                    );
                    c.detail = activeDep.id + " requires " + dep.versionConstraint + ", found " + activeDep.version;
                    c.affectedMods.add(mod.id);
                    c.affectedMods.add(activeDep.id);
                    report.addConflict(c);
                }
            }
        }
    }

    /**
     * Detect circular dependency cycles and report readable cycle paths.
     */
    private void detectCircularDependencies(List<Mod> mods, ConflictReport report) {
        Map<String, Mod> modMap = buildModMap(mods);
        Map<String, Integer> state = new HashMap<>(); // 0=unvisited, 1=visiting, 2=done
        List<String> stack = new ArrayList<>();
        Set<String> reportedCycles = new HashSet<>();

        for (Mod mod : mods) {
            if (state.getOrDefault(mod.id, 0) == 0) {
                dfsFindCycles(mod.id, modMap, state, stack, reportedCycles, report);
            }
        }
    }

    private void dfsFindCycles(String currentId,
                               Map<String, Mod> modMap,
                               Map<String, Integer> state,
                               List<String> stack,
                               Set<String> reportedCycles,
                               ConflictReport report) {
        state.put(currentId, 1);
        stack.add(currentId);

        Mod current = modMap.get(currentId);
        if (current != null && current.dependencies != null) {
            Set<String> seenDeps = new HashSet<>();
            for (Mod.ModDependency dep : current.dependencies) {
                if (dep == null || dep.modId == null || !modMap.containsKey(dep.modId)) continue;
                if (!seenDeps.add(dep.modId)) continue;

                int depState = state.getOrDefault(dep.modId, 0);
                if (depState == 1) {
                    int idx = stack.indexOf(dep.modId);
                    if (idx >= 0) {
                        List<String> cycle = new ArrayList<>(stack.subList(idx, stack.size()));
                        String canonical = canonicalCycleKey(cycle);
                        if (reportedCycles.add(canonical)) {
                            StringBuilder pathBuilder = new StringBuilder();
                            for (String id : cycle) {
                                Mod m = modMap.get(id);
                                pathBuilder.append(m != null ? displayName(m) : id).append(" -> ");
                            }
                            Mod startMod = modMap.get(dep.modId);
                            pathBuilder.append(startMod != null ? displayName(startMod) : dep.modId);

                            String secondMod = cycle.size() > 1 ? cycle.get(1) : cycle.get(0);
                            Conflict c = new Conflict(
                                Conflict.Type.CIRCULAR_DEPENDENCY,
                                ConflictSeverity.ERROR,
                                cycle.get(0),
                                secondMod,
                                "Circular dependency: " + pathBuilder
                            );
                            c.detail = pathBuilder.toString();
                            c.affectedMods.addAll(cycle);
                            report.addConflict(c);
                        }
                    }
                } else if (depState == 0) {
                    dfsFindCycles(dep.modId, modMap, state, stack, reportedCycles, report);
                }
            }
        }

        stack.remove(stack.size() - 1);
        state.put(currentId, 2);
    }

    /**
     * Detect mods declaring incompatibility with the current game version.
     */
    private void detectVersionIssues(List<Mod> mods, String gameVersion, ConflictReport report) {
        if (gameVersion == null || gameVersion.trim().isEmpty() || "???".equals(gameVersion.trim())) {
            return;
        }
        String normalizedGameVersion = stripVersionSuffix(gameVersion.trim());

        for (Mod mod : mods) {
            boolean explicitIncompatible = mod.incompatibleVersions != null
                && (mod.incompatibleVersions.contains(gameVersion)
                    || mod.incompatibleVersions.contains(normalizedGameVersion));
            boolean metadataIncompatible = false;
            if (!explicitIncompatible && mod.metadata != null) {
                try {
                    metadataIncompatible = !mod.metadata.isCompatibleWith(normalizedGameVersion);
                } catch (Exception ignored) {
                    // Malformed version range metadata shouldn't crash conflict checking
                }
            }

            if (explicitIncompatible || metadataIncompatible) {
                String rangeDesc;
                if (explicitIncompatible) {
                    rangeDesc = "explicitly marks " + gameVersion + " incompatible";
                } else if (mod.metadata.gameVersions != null && !mod.metadata.gameVersions.isEmpty()) {
                    rangeDesc = "supports " + String.join(", ", mod.metadata.gameVersions);
                } else {
                    rangeDesc = "targets " + safeStr(mod.metadata.minGameVersion, "?")
                        + " - " + safeStr(mod.metadata.maxGameVersion, "?");
                }

                Conflict w = new Conflict(
                    Conflict.Type.VERSION,
                    ConflictSeverity.WARNING,
                    mod.id,
                    null,
                    String.format("%s may be incompatible with game v%s (%s)", displayName(mod), gameVersion, rangeDesc)
                );
                w.detail = rangeDesc;
                w.affectedMods.add(mod.id);
                report.addWarning(w);
            }
        }
    }

    /**
     * Detect conflicts from competing hook handlers.
     * Sorts descending by priority (highest priority runs first) and flags same-priority ties.
     */
    private void detectHookConflicts(List<Mod> mods, ConflictReport report, boolean includeRuntimeSources) {
        Map<String, Mod> modMap = buildModMap(mods);
        Map<String, List<HookEntry>> hookMap = new LinkedHashMap<>();

        for (Mod mod : mods) {
            if (mod.hooks == null) continue;
            for (Mod.ModHook hook : mod.hooks) {
                if (hook == null || hook.hookId == null || hook.hookId.isEmpty()) continue;
                String normalizedHook = hook.hookId.trim();
                hookMap.computeIfAbsent(normalizedHook, k -> new ArrayList<>())
                    .add(new HookEntry(mod.id, normalizedHook, hook.priority));
            }
        }

        // HookManager runtime integration hook point (populated after mod-core-api sync)
        if (includeRuntimeSources) {
            collectRuntimeHooks(modMap, hookMap);
        }

        for (Map.Entry<String, List<HookEntry>> entry : hookMap.entrySet()) {
            String hookId = entry.getKey();
            List<HookEntry> entries = entry.getValue();

            // Deduplicate per modId keeping highest priority declared by that mod
            Map<String, HookEntry> bestByMod = new LinkedHashMap<>();
            for (HookEntry he : entries) {
                HookEntry prev = bestByMod.get(he.modId);
                if (prev == null || he.priority > prev.priority) {
                    bestByMod.put(he.modId, he);
                }
            }
            if (bestByMod.size() <= 1) continue;

            List<HookEntry> unique = new ArrayList<>(bestByMod.values());
            unique.sort((a, b) -> Integer.compare(b.priority, a.priority));

            // Check for same-priority collisions
            boolean hasSamePriorityCollision = false;
            Set<Integer> priorities = new HashSet<>();
            for (HookEntry he : unique) {
                if (!priorities.add(he.priority)) {
                    hasSamePriorityCollision = true;
                    break;
                }
            }

            StringBuilder orderStr = new StringBuilder();
            for (int i = 0; i < unique.size(); i++) {
                if (i > 0) orderStr.append(", ");
                HookEntry he = unique.get(i);
                Mod m = modMap.get(he.modId);
                orderStr.append(m != null ? displayName(m) : he.modId)
                    .append(" (p=").append(he.priority).append(")");
            }

            String message = hasSamePriorityCollision
                ? String.format("Hook %s has same-priority collision: %s", hookId, orderStr)
                : String.format("Multiple mods hook %s (runs highest priority first): %s", hookId, orderStr);

            Conflict w = new Conflict(
                Conflict.Type.HOOK,
                ConflictSeverity.WARNING,
                unique.get(0).modId,
                unique.get(1).modId,
                message
            );
            w.detail = hookId;
            w.winnerModId = unique.get(0).modId;
            w.samePriority = hasSamePriorityCollision;
            for (HookEntry he : unique) {
                w.affectedMods.add(he.modId);
            }
            report.addWarning(w);
        }
    }

    /**
     * Collect live registrations from HookManager if present.
     */
    protected void collectRuntimeHooks(Map<String, Mod> modMap, Map<String, List<HookEntry>> hookMap) {
        Map<HookPoint, List<HookManager.GameHook>> regs = HookManager.getInstance().getHookRegistrationsByPoint();
        if (regs == null) return;
        for (Map.Entry<HookPoint, List<HookManager.GameHook>> entry : regs.entrySet()) {
            HookPoint point = entry.getKey();
            List<HookManager.GameHook> liveHooks = entry.getValue();
            if (liveHooks == null || liveHooks.isEmpty()) continue;
            for (HookManager.GameHook gh : liveHooks) {
                if (gh == null || !modMap.containsKey(gh.modId)) continue;
                hookMap.computeIfAbsent(point.name(), k -> new ArrayList<>())
                    .add(new HookEntry(gh.modId, point.name(), gh.priority));
            }
        }
    }

    /**
     * Detect conflicts from asset replacements.
     * In load order, the last mod replacing a path wins.
     */
    private void detectAssetConflicts(List<Mod> mods, ConflictReport report, boolean includeRuntimeSources) {
        Map<String, Mod> modMap = buildModMap(mods);
        Map<String, List<String>> assetMap = new LinkedHashMap<>();

        for (Mod mod : mods) {
            if (mod.assets == null) continue;
            Set<String> seenByThisMod = new HashSet<>();
            for (Mod.AssetReplacement asset : mod.assets) {
                if (asset == null || asset.originalAsset == null || asset.originalAsset.isEmpty()) continue;
                String normalized = normalizeAssetPath(asset.originalAsset);
                if (seenByThisMod.add(normalized)) {
                    assetMap.computeIfAbsent(normalized, k -> new ArrayList<>()).add(mod.id);
                }
            }
        }

        if (includeRuntimeSources) {
            collectRuntimeAssets(modMap, assetMap);
        }

        // Preserve load order based on mods list index
        Map<String, Integer> orderIndex = new HashMap<>();
        for (int i = 0; i < mods.size(); i++) {
            orderIndex.put(mods.get(i).id, i);
        }

        for (Map.Entry<String, List<String>> entry : assetMap.entrySet()) {
            String assetPath = entry.getKey();
            LinkedHashSet<String> deduped = new LinkedHashSet<>(entry.getValue());
            if (deduped.size() <= 1) continue;

            List<String> replacingIds = new ArrayList<>(deduped);
            replacingIds.sort(Comparator.comparingInt(id -> orderIndex.getOrDefault(id, Integer.MAX_VALUE)));

            String winnerId = replacingIds.get(replacingIds.size() - 1);
            String firstLoserId = replacingIds.get(0);
            Mod winner = modMap.get(winnerId);

            StringBuilder allNames = new StringBuilder();
            for (int i = 0; i < replacingIds.size(); i++) {
                if (i > 0) allNames.append(", ");
                Mod m = modMap.get(replacingIds.get(i));
                allNames.append(m != null ? displayName(m) : replacingIds.get(i));
            }

            Conflict w = new Conflict(
                Conflict.Type.ASSET,
                ConflictSeverity.WARNING,
                firstLoserId,
                winnerId,
                String.format(
                    "%d mods replace %s (%s). %s wins (loads later)",
                    replacingIds.size(),
                    assetPath,
                    allNames,
                    winner != null ? displayName(winner) : winnerId
                )
            );
            w.detail = assetPath;
            w.winnerModId = winnerId;
            w.affectedMods.addAll(replacingIds);
            report.addWarning(w);
        }
    }

    /**
     * Collect live asset override conflicts from ModAssetManager.
     */
    protected void collectRuntimeAssets(Map<String, Mod> modMap, Map<String, List<String>> assetMap) {
        Map<String, List<String>> liveConflicts = ModAssetManager.getInstance().getAssetOverrideConflicts();
        if (liveConflicts == null) return;
        for (Map.Entry<String, List<String>> entry : liveConflicts.entrySet()) {
            String normalized = normalizeAssetPath(entry.getKey());
            List<String> owners = entry.getValue();
            if (owners == null) continue;
            for (String ownerId : owners) {
                if (modMap.containsKey(ownerId)) {
                    List<String> list = assetMap.computeIfAbsent(normalized, k -> new ArrayList<>());
                    if (!list.contains(ownerId)) {
                        list.add(ownerId);
                    }
                }
            }
        }
    }

    /**
     * Calculate load order using topological sort (Kahn's algorithm).
     * Ensures dependencies load before dependents.
     *
     * @throws IllegalStateException if a circular dependency is detected
     * @return List of mod IDs in deterministic load order
     */
    public List<String> calculateLoadOrder(List<Mod> mods) {
        Map<String, List<String>> dependents = new LinkedHashMap<>();
        Map<String, Integer> inDegree = new LinkedHashMap<>();
        Map<String, Mod> modMap = buildModMap(mods);

        for (Mod mod : mods) {
            dependents.put(mod.id, new ArrayList<>());
            inDegree.put(mod.id, 0);
        }

        // Build deduplicated dependency graph
        for (Mod mod : mods) {
            if (mod.dependencies == null) continue;
            Set<String> uniqueDeps = new HashSet<>();
            for (Mod.ModDependency dep : mod.dependencies) {
                if (dep == null || dep.modId == null) continue;
                if (modMap.containsKey(dep.modId) && uniqueDeps.add(dep.modId)) {
                    dependents.get(dep.modId).add(mod.id);
                }
            }
            inDegree.put(mod.id, uniqueDeps.size());
        }

        List<String> loadOrder = new ArrayList<>();
        Queue<String> queue = new ArrayDeque<>();

        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        while (!queue.isEmpty()) {
            String modId = queue.poll();
            loadOrder.add(modId);

            for (String dependent : dependents.get(modId)) {
                int next = inDegree.get(dependent) - 1;
                inDegree.put(dependent, next);
                if (next == 0) {
                    queue.offer(dependent);
                }
            }
        }

        if (loadOrder.size() != modMap.size()) {
            List<String> remaining = new ArrayList<>();
            for (String id : modMap.keySet()) {
                if (!loadOrder.contains(id)) {
                    remaining.add(id);
                }
            }
            throw new IllegalStateException(
                "Circular dependency detected among mods: " + String.join(" -> ", remaining)
            );
        }

        return loadOrder;
    }

    /**
     * Resolve a conflict by disabling the specified mod.
     */
    public boolean resolveByDisabling(String modId) {
        return resolveByDisabling(ModRegistry.getInstance(), modId);
    }

    public boolean resolveByDisabling(ModRegistry registry, String modId) {
        if (registry == null || modId == null) return false;
        try {
            registry.disableMod(modId);
            registry.reloadEnabledModRuntimes();
            ModAssetManager.getInstance().reloadAssetOverrides();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Resolve an asset/order warning by prioritizing winnerModId over loserModId.
     * In load order, mods loaded later override earlier ones, so winnerModId is placed after loserModId.
     */
    public boolean resolveByPrioritizing(String winnerModId, String loserModId) {
        return resolveByPrioritizing(ModRegistry.getInstance(), winnerModId, loserModId);
    }

    public boolean resolveByPrioritizing(ModRegistry registry, String winnerModId, String loserModId) {
        if (registry == null || winnerModId == null || loserModId == null || winnerModId.equals(loserModId)) {
            return false;
        }
        List<String> order = new ArrayList<>();
        for (Mod m : registry.getAllMods()) {
            if (m != null && m.id != null) {
                order.add(m.id);
            }
        }
        int winIdx = order.indexOf(winnerModId);
        int loseIdx = order.indexOf(loserModId);
        if (winIdx < 0 || loseIdx < 0) return false;
        if (winIdx > loseIdx) return true; // already loads later / wins

        order.remove(winIdx);
        int newLoseIdx = order.indexOf(loserModId);
        order.add(newLoseIdx + 1, winnerModId);
        registry.setLoadOrder(order);
        registry.reloadEnabledModRuntimes();
        ModAssetManager.getInstance().reloadAssetOverrides();
        return true;
    }

    // ==================== HELPERS ====================

    private static Map<String, Mod> buildModMap(List<Mod> mods) {
        Map<String, Mod> map = new LinkedHashMap<>();
        for (Mod mod : mods) {
            if (mod != null && mod.id != null) {
                map.put(mod.id, mod);
            }
        }
        return map;
    }

    private static String displayName(Mod mod) {
        return (mod.name != null && !mod.name.isEmpty()) ? mod.name : mod.id;
    }

    private static String safeStr(String s, String fallback) {
        return (s != null && !s.isEmpty()) ? s : fallback;
    }

    private static String canonicalPairKey(String a, String b) {
        return a.compareTo(b) <= 0 ? (a + "|" + b) : (b + "|" + a);
    }

    private static String canonicalCycleKey(List<String> cycle) {
        if (cycle.isEmpty()) return "";
        String best = null;
        int n = cycle.size();
        for (int start = 0; start < n; start++) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append("->");
                sb.append(cycle.get((start + i) % n));
            }
            String candidate = sb.toString();
            if (best == null || candidate.compareTo(best) < 0) {
                best = candidate;
            }
        }
        return best;
    }

    private static String normalizeAssetPath(String path) {
        String p = path.trim().replace('\\', '/').toLowerCase(Locale.ROOT);
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        return p;
    }

    private static String stripVersionSuffix(String version) {
        int dash = version.indexOf('-');
        int space = version.indexOf(' ');
        int cut = -1;
        if (dash >= 0 && space >= 0) cut = Math.min(dash, space);
        else if (dash >= 0) cut = dash;
        else if (space >= 0) cut = space;
        return cut >= 0 ? version.substring(0, cut) : version;
    }

    /**
     * Match a mod version against a constraint ("*", "any", "1.0.*", ">=1.2.0", or exact match).
     */
    public static boolean matchesVersionConstraint(String version, String constraint) {
        if (constraint == null || constraint.trim().isEmpty()) return true;
        String c = constraint.trim();
        if ("*".equals(c) || "any".equalsIgnoreCase(c)) return true;
        if (version == null || version.trim().isEmpty()) return false;

        String v = stripVersionSuffix(version.trim());
        if (c.endsWith(".*")) {
            String prefix = c.substring(0, c.length() - 1);
            return v.startsWith(prefix);
        }
        if (c.startsWith(">=")) {
            return compareSemver(v, c.substring(2).trim()) >= 0;
        }
        if (c.startsWith(">")) {
            return compareSemver(v, c.substring(1).trim()) > 0;
        }
        if (c.startsWith("<=")) {
            return compareSemver(v, c.substring(2).trim()) <= 0;
        }
        if (c.startsWith("<")) {
            return compareSemver(v, c.substring(1).trim()) < 0;
        }
        return v.equals(stripVersionSuffix(c));
    }

    private static int compareSemver(String v1, String v2) {
        String[] p1 = v1.split("\\.");
        String[] p2 = v2.split("\\.");
        int len = Math.max(p1.length, p2.length);
        for (int i = 0; i < len; i++) {
            int n1 = parseSafeInt(i < p1.length ? p1[i] : "0");
            int n2 = parseSafeInt(i < p2.length ? p2[i] : "0");
            if (n1 != n2) return Integer.compare(n1, n2);
        }
        return 0;
    }

    private static int parseSafeInt(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    protected static class HookEntry {
        final String modId;
        final String hookId;
        final int priority;

        HookEntry(String modId, String hookId, int priority) {
            this.modId = modId;
            this.hookId = hookId;
            this.priority = priority;
        }
    }

    // ==================== REPORT & CONFLICT MODELS ====================

    /**
     * Report of detected conflicts with categorization.
     */
    public static class ConflictReport {
        private final List<Conflict> conflicts = new ArrayList<>();
        private final List<Conflict> warnings = new ArrayList<>();
        private String summary = "";

        public void addConflict(Conflict conflict) {
            if (conflict.severity == null) conflict.severity = ConflictSeverity.ERROR;
            conflicts.add(conflict);
            updateSummary();
        }

        public void addWarning(Conflict warning) {
            if (warning.severity == null) warning.severity = ConflictSeverity.WARNING;
            warnings.add(warning);
            updateSummary();
        }

        public boolean hasConflicts() {
            return !conflicts.isEmpty();
        }

        public boolean hasWarnings() {
            return !warnings.isEmpty();
        }

        public int getErrorCount() {
            return conflicts.size();
        }

        public int getWarningCount() {
            return warnings.size();
        }

        public List<Conflict> getConflicts() {
            return new ArrayList<>(conflicts);
        }

        public List<Conflict> getWarnings() {
            return new ArrayList<>(warnings);
        }

        public List<Conflict> getAllIssues() {
            List<Conflict> all = new ArrayList<>(conflicts.size() + warnings.size());
            all.addAll(conflicts);
            all.addAll(warnings);
            return all;
        }

        public List<Conflict> getConflictsForMod(String modId) {
            List<Conflict> result = new ArrayList<>();
            if (modId == null) return result;
            for (Conflict c : conflicts) {
                if (c.involves(modId)) result.add(c);
            }
            return result;
        }

        public List<Conflict> getIssuesForMod(String modId) {
            List<Conflict> result = new ArrayList<>();
            if (modId == null) return result;
            for (Conflict c : conflicts) {
                if (c.involves(modId)) result.add(c);
            }
            for (Conflict w : warnings) {
                if (w.involves(modId)) result.add(w);
            }
            return result;
        }

        public ConflictSummary getSummaryInfo() {
            return new ConflictSummary(conflicts.size(), warnings.size());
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
     * Represents a single conflict or warning.
     */
    public static class Conflict {
        public enum Type {
            DIRECT,              // Explicit mod conflict
            HOOK,                // Multiple mods hook same point
            ASSET,               // Multiple mods replace same asset
            DEPENDENCY,          // Missing, disabled, or version-mismatched dependency
            CIRCULAR_DEPENDENCY, // Dependency cycle A -> B -> A
            VERSION              // Incompatible game version
        }

        public Type type;
        public ConflictSeverity severity;
        public String modId1;
        public String modId2; // May be null for single-mod issues (e.g., VERSION)
        public String message;
        public String detail;
        public String winnerModId;
        public boolean samePriority;
        public List<String> affectedMods = new ArrayList<>();

        public Conflict(Type type, String modId1, String modId2, String message) {
            this(type, defaultSeverity(type), modId1, modId2, message);
        }

        public Conflict(Type type, ConflictSeverity severity, String modId1, String modId2, String message) {
            this.type = type;
            this.severity = severity != null ? severity : defaultSeverity(type);
            this.modId1 = modId1;
            this.modId2 = modId2;
            this.message = message;
        }

        public boolean involves(String modId) {
            if (modId == null) return false;
            return modId.equals(modId1) || modId.equals(modId2) || affectedMods.contains(modId);
        }

        private static ConflictSeverity defaultSeverity(Type type) {
            if (type == Type.DIRECT || type == Type.DEPENDENCY || type == Type.CIRCULAR_DEPENDENCY) {
                return ConflictSeverity.ERROR;
            }
            return ConflictSeverity.WARNING;
        }

        @Override
        public String toString() {
            return String.format("[%s/%s] %s <-> %s: %s", severity, type, modId1, modId2, message);
        }
    }
}
