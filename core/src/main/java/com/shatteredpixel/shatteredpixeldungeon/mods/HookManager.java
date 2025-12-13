package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.util.*;
import java.util.concurrent.*;

/**
 * Manages game event hooks for mods.
 * Allows mods to register handlers for game events and modifies behavior based on mod code.
 *
 * Hook execution is strictly single-threaded and timeout-protected.
 * Mods that exceed error thresholds are automatically disabled.
 */
public class HookManager {
    private static HookManager instance;

    // Hook registry: HookPoint → sorted list of hooks (by priority, descending)
    private final Map<HookPoint, List<GameHook>> hooks = new EnumMap<>(HookPoint.class);

    // Performance cache: which hook points have registered hooks?
    private final Set<HookPoint> activeHooks = EnumSet.noneOf(HookPoint.class);

    // Error tracking: disable mods with repeated failures
    private final Map<String, Integer> errorCounts = new HashMap<>();
    private static final int MAX_ERRORS_PER_MOD = 5;

    // Hook execution context
    public static class GameHook implements Comparable<GameHook> {
        public final String modId;
        public final HookPoint point;
        public final String luaFunction;
        public final int priority;

        public GameHook(String modId, HookPoint point, String luaFunction, int priority) {
            this.modId = modId;
            this.point = point;
            this.luaFunction = luaFunction;
            this.priority = priority;
        }

        @Override
        public int compareTo(GameHook other) {
            // Higher priority first (descending order)
            return Integer.compare(other.priority, this.priority);
        }

        @Override
        public String toString() {
            return String.format("Hook{%s.%s, priority=%d}", modId, luaFunction, priority);
        }
    }

    /**
     * Hook context: data passed to and returned from hooks
     */
    public static class HookContext {
        private final HookPoint point;
        private final Map<String, Object> data = new HashMap<>();
        private boolean cancelled = false;
        private final Map<String, Object> modifications = new HashMap<>();

        public HookContext(HookPoint point) {
            this.point = point;
        }

        public void setData(String key, Object value) {
            data.put(key, value);
        }

        public Object getData(String key) {
            return data.get(key);
        }

        public Map<String, Object> getAllData() {
            return new HashMap<>(data);
        }

        public void cancel() {
            this.cancelled = true;
        }

        public boolean isCancelled() {
            return cancelled;
        }

        public void setModification(String key, Object value) {
            modifications.put(key, value);
        }

        public Object getModification(String key) {
            return modifications.get(key);
        }

        public boolean hasModification(String key) {
            return modifications.containsKey(key);
        }

        public Map<String, Object> getAllModifications() {
            return new HashMap<>(modifications);
        }

        @Override
        public String toString() {
            return String.format("HookContext{point=%s, cancelled=%b, data=%d, mods=%d}",
                point, cancelled, data.size(), modifications.size());
        }
    }

    /**
     * Singleton instance
     */
    public static synchronized HookManager getInstance() {
        if (instance == null) {
            instance = new HookManager();
        }
        return instance;
    }

    /**
     * Register a hook (called during mod initialization)
     * Hooks are stored in DESCENDING priority order (high priority = executes first)
     */
    public synchronized void registerHook(String modId, HookPoint point, String luaFunction, int priority) {
        GameHook hook = new GameHook(modId, point, luaFunction, priority);

        List<GameHook> hookList = hooks.computeIfAbsent(point, k -> new ArrayList<>());
        hookList.add(hook);

        // Sort by priority (descending - high priority first)
        Collections.sort(hookList);

        activeHooks.add(point);

        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                "Hook registered: " + point + " by " + modId + " (priority " + priority + ")"
            );
        } catch (Throwable ignored) {}
    }

    /**
     * Unregister all hooks for a mod (when mod is disabled)
     */
    public synchronized void unregisterMod(String modId) {
        for (List<GameHook> hookList : hooks.values()) {
            hookList.removeIf(hook -> hook.modId.equals(modId));
        }
        rebuildActiveHooks();
    }

    /**
     * Execute hooks at a specific point
     * Returns the (potentially modified) context
     *
     * Performance: O(1) check if hooks exist, then O(n) where n = number of registered hooks
     */
    public synchronized HookContext executeHook(HookPoint point, HookContext context) {
        // Fast path: no hooks registered for this point
        if (!activeHooks.contains(point)) {
            return context;
        }

        List<GameHook> hookList = hooks.get(point);
        if (hookList == null || hookList.isEmpty()) {
            return context;
        }

        // Execute hooks in priority order (high to low)
        for (GameHook hook : hookList) {
            // Skip if event already cancelled by higher priority hook
            if (context.isCancelled()) {
                break;
            }

            // Skip if mod has exceeded error threshold
            if (isModDisabled(hook.modId)) {
                continue;
            }

            try {
                // Check if mod exists and is enabled
                Mod mod = ModRegistry.getInstance().getModById(hook.modId);
                if (mod == null || !mod.enabled) {
                    continue;
                }

                // Get mod's Lua sandbox
                LuaSandbox sandbox = ModRegistry.getInstance().getSandboxForMod(hook.modId);
                if (sandbox == null || !sandbox.isLuaAvailable()) {
                    continue;
                }

                // Convert HookContext to Lua-accessible format
                // Add context data to sandbox globals
                sandbox.addGlobal("hookContext", convertContextToLuaData(context));

                // Execute hook function
                Object result = sandbox.callFunction(hook.luaFunction);

                // Process result - Lua can return modifications
                if (result instanceof org.luaj.vm2.LuaTable) {
                    processLuaTableResult((org.luaj.vm2.LuaTable) result, context);
                }

            } catch (Exception e) {
                handleHookError(hook.modId, point, e);
            }
        }

        return context;
    }

    /**
     * Convert HookContext to a Lua-accessible data structure.
     * Creates a map that Lua can read from.
     */
    private Map<String, Object> convertContextToLuaData(HookContext context) {
        Map<String, Object> luaData = new HashMap<>();

        // Add all context data
        luaData.putAll(context.getAllData());

        // Add utility functions as simple values Lua can check
        luaData.put("_cancelled", context.isCancelled());
        luaData.put("_point", context.point.toString());

        return luaData;
    }

    /**
     * Process Lua table result and apply modifications to context.
     * Lua hooks can return a table with:
     * - cancelled: true/false to cancel the event
     * - modifications: table of key-value pairs to modify game data
     */
    private void processLuaTableResult(org.luaj.vm2.LuaTable result, HookContext context) {
        try {
            // Check if Lua set cancelled flag
            org.luaj.vm2.LuaValue cancelled = result.get("cancelled");
            if (cancelled.isboolean() && cancelled.toboolean()) {
                context.cancel();
            }

            // Extract modifications table
            org.luaj.vm2.LuaValue modifications = result.get("modifications");
            if (modifications.istable()) {
                org.luaj.vm2.LuaTable modTable = modifications.checktable();

                // Iterate through modifications and add to context
                org.luaj.vm2.LuaValue[] keys = modTable.keys();
                for (org.luaj.vm2.LuaValue key : keys) {
                    if (key.isstring()) {
                        org.luaj.vm2.LuaValue value = modTable.get(key);
                        Object javaValue = convertLuaValueToJava(value);
                        context.setModification(key.tojstring(), javaValue);
                    }
                }
            }
        } catch (Exception e) {
            // Silently ignore malformed Lua results
            try {
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
                    "Malformed Lua hook result: " + e.getMessage()
                );
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Convert Lua value to Java object.
     */
    private Object convertLuaValueToJava(org.luaj.vm2.LuaValue value) {
        if (value.isnil()) {
            return null;
        } else if (value.isboolean()) {
            return value.toboolean();
        } else if (value.isint()) {
            return value.toint();
        } else if (value.isnumber()) {
            return value.todouble();
        } else if (value.isstring()) {
            return value.tojstring();
        } else if (value.istable()) {
            // Return as-is for complex structures
            return value;
        }
        return null;
    }

    /**
     * Handle hook execution errors
     */
    private void handleHookError(String modId, HookPoint point, Throwable error) {
        errorCounts.merge(modId, 1, Integer::sum);

        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
                "Hook error in mod " + modId + " at " + point + ": " + error.getMessage()
            );
        } catch (Throwable ignored) {}

        if (errorCounts.get(modId) >= MAX_ERRORS_PER_MOD) {
            try {
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
                    "Mod " + modId + " exceeded error threshold, disabling hooks"
                );
            } catch (Throwable ignored) {}

            // Disable all hooks from this mod
            unregisterMod(modId);
        }
    }

    /**
     * Check if mod has been disabled due to errors
     */
    private boolean isModDisabled(String modId) {
        return errorCounts.getOrDefault(modId, 0) >= MAX_ERRORS_PER_MOD;
    }

    /**
     * Rebuild active hooks set after removing hooks
     */
    private void rebuildActiveHooks() {
        activeHooks.clear();
        for (Map.Entry<HookPoint, List<GameHook>> entry : hooks.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                activeHooks.add(entry.getKey());
            }
        }
    }

    /**
     * Clear all hooks and reset
     */
    public synchronized void clear() {
        hooks.clear();
        activeHooks.clear();
        errorCounts.clear();
    }

    /**
     * Get hooks registered for a specific point
     */
    public synchronized List<GameHook> getHooksForPoint(HookPoint point) {
        List<GameHook> list = hooks.get(point);
        return list != null ? new ArrayList<>(list) : new ArrayList<>();
    }

    /**
     * Get total number of registered hooks
     */
    public synchronized int getTotalHookCount() {
        return hooks.values().stream().mapToInt(List::size).sum();
    }

    /**
     * Check if any hooks are registered for a point
     */
    public boolean hasHooksForPoint(HookPoint point) {
        return activeHooks.contains(point);
    }

    // ========== Static Helper Methods for Creating Hook Contexts ==========

    /**
     * Create a hook context for hero level up events.
     * @param hero The hero object
     * @param oldLevel Previous level
     * @param newLevel New level after level up
     */
    public static HookContext createHeroLevelUpContext(Object hero, int oldLevel, int newLevel) {
        HookContext ctx = new HookContext(HookPoint.HERO_LEVEL_UP);
        ctx.setData("hero", hero);
        ctx.setData("oldLevel", oldLevel);
        ctx.setData("newLevel", newLevel);
        return ctx;
    }

    /**
     * Create a hook context for hero taking damage.
     * @param hero The hero object
     * @param damage Amount of damage
     * @param source Damage source (can be enemy, trap, etc.)
     */
    public static HookContext createHeroDamageContext(Object hero, int damage, Object source) {
        HookContext ctx = new HookContext(HookPoint.HERO_TAKE_DAMAGE);
        ctx.setData("hero", hero);
        ctx.setData("damage", damage);
        ctx.setData("source", source);
        return ctx;
    }

    /**
     * Create a hook context for hero death.
     * @param hero The hero object
     * @param cause Cause of death
     */
    public static HookContext createHeroDeathContext(Object hero, Object cause) {
        HookContext ctx = new HookContext(HookPoint.HERO_DEATH);
        ctx.setData("hero", hero);
        ctx.setData("cause", cause);
        return ctx;
    }

    /**
     * Create a hook context for hero attack.
     * @param hero The hero object
     * @param target Attack target
     */
    public static HookContext createHeroAttackContext(Object hero, Object target) {
        HookContext ctx = new HookContext(HookPoint.HERO_ATTACK);
        ctx.setData("hero", hero);
        ctx.setData("target", target);
        return ctx;
    }

    /**
     * Create a hook context for hero using an item.
     * @param hero The hero object
     * @param item Item being used
     */
    public static HookContext createHeroUseItemContext(Object hero, Object item) {
        HookContext ctx = new HookContext(HookPoint.HERO_USE_ITEM);
        ctx.setData("hero", hero);
        ctx.setData("item", item);
        return ctx;
    }

    /**
     * Create a hook context for mob spawn.
     * @param mob The mob object
     * @param pos Position where mob spawned
     */
    public static HookContext createMobSpawnContext(Object mob, int pos) {
        HookContext ctx = new HookContext(HookPoint.MOB_SPAWN);
        ctx.setData("mob", mob);
        ctx.setData("position", pos);
        return ctx;
    }

    /**
     * Create a hook context for mob taking damage.
     * @param mob The mob object
     * @param damage Amount of damage
     * @param source Damage source
     */
    public static HookContext createMobDamageContext(Object mob, int damage, Object source) {
        HookContext ctx = new HookContext(HookPoint.MOB_TAKE_DAMAGE);
        ctx.setData("mob", mob);
        ctx.setData("damage", damage);
        ctx.setData("source", source);
        return ctx;
    }

    /**
     * Create a hook context for mob death.
     * @param mob The mob object
     * @param cause Cause of death
     */
    public static HookContext createMobDeathContext(Object mob, Object cause) {
        HookContext ctx = new HookContext(HookPoint.MOB_DEATH);
        ctx.setData("mob", mob);
        ctx.setData("cause", cause);
        return ctx;
    }

    /**
     * Create a hook context for mob attack.
     * @param mob The mob object
     * @param target Attack target
     */
    public static HookContext createMobAttackContext(Object mob, Object target) {
        HookContext ctx = new HookContext(HookPoint.MOB_ATTACK);
        ctx.setData("mob", mob);
        ctx.setData("target", target);
        return ctx;
    }

    /**
     * Create a hook context for damage calculation.
     * @param attacker Attacking character
     * @param defender Defending character
     * @param baseDamage Base damage before modifiers
     */
    public static HookContext createDamageCalculateContext(Object attacker, Object defender, int baseDamage) {
        HookContext ctx = new HookContext(HookPoint.DAMAGE_CALCULATE);
        ctx.setData("attacker", attacker);
        ctx.setData("defender", defender);
        ctx.setData("baseDamage", baseDamage);
        return ctx;
    }

    /**
     * Create a hook context for accuracy calculation.
     * @param attacker Attacking character
     * @param defender Defending character
     * @param baseAccuracy Base accuracy value
     */
    public static HookContext createAccuracyCalculateContext(Object attacker, Object defender, int baseAccuracy) {
        HookContext ctx = new HookContext(HookPoint.ACCURACY_CALCULATE);
        ctx.setData("attacker", attacker);
        ctx.setData("defender", defender);
        ctx.setData("baseAccuracy", baseAccuracy);
        return ctx;
    }

    /**
     * Create a hook context for evasion calculation.
     * @param defender Defending character
     * @param attacker Attacking character
     * @param baseEvasion Base evasion value
     */
    public static HookContext createEvasionCalculateContext(Object defender, Object attacker, int baseEvasion) {
        HookContext ctx = new HookContext(HookPoint.EVASION_CALCULATE);
        ctx.setData("defender", defender);
        ctx.setData("attacker", attacker);
        ctx.setData("baseEvasion", baseEvasion);
        return ctx;
    }

    /**
     * Create a hook context for item drop generation.
     * @param item Item being generated
     * @param depth Current depth
     */
    public static HookContext createItemDropContext(Object item, int depth) {
        HookContext ctx = new HookContext(HookPoint.ITEM_DROP);
        ctx.setData("item", item);
        ctx.setData("depth", depth);
        return ctx;
    }

    /**
     * Create a hook context for level generation.
     * @param level The level object
     * @param depth Depth of the level
     */
    public static HookContext createLevelGenerateContext(Object level, int depth) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_GENERATE);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        return ctx;
    }

    /**
     * Create a hook context for entering a level.
     * @param level The level object
     * @param depth Depth of the level
     * @param hero The hero object
     */
    public static HookContext createLevelEnterContext(Object level, int depth, Object hero) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_ENTER);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        ctx.setData("hero", hero);
        return ctx;
    }

    /**
     * Create a hook context for exiting a level.
     * @param level The level object
     * @param depth Depth of the level
     * @param hero The hero object
     */
    public static HookContext createLevelExitContext(Object level, int depth, Object hero) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_EXIT);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        ctx.setData("hero", hero);
        return ctx;
    }

    /**
     * Create a hook context for game start.
     * @param hero The hero object
     */
    public static HookContext createGameStartContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_START);
        ctx.setData("hero", hero);
        return ctx;
    }

    /**
     * Create a hook context for game load.
     * @param hero The hero object
     */
    public static HookContext createGameLoadContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_LOAD);
        ctx.setData("hero", hero);
        return ctx;
    }

    /**
     * Create a hook context for game save.
     * @param hero The hero object
     */
    public static HookContext createGameSaveContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_SAVE);
        ctx.setData("hero", hero);
        return ctx;
    }

    /**
     * Create a hook context for game win.
     * @param hero The hero object
     */
    public static HookContext createGameWinContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_WIN);
        ctx.setData("hero", hero);
        return ctx;
    }
}
