package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import java.util.*;

/**
 * Manages game event hooks for mods.
 * Executes hooks strictly in {@link SPDSettings#moddedMode()} (or when bypassed for headless unit tests)
 * against each enabled mod's live cached {@link LuaSandbox}.
 */
public class HookManager {
    private static HookManager instance;
    private static boolean bypassModeGateForTests = false;

    private final Map<HookPoint, List<GameHook>> hooks = new EnumMap<>(HookPoint.class);
    private final Set<HookPoint> activeHooks = EnumSet.noneOf(HookPoint.class);
    private final Map<String, Integer> errorCounts = new HashMap<>();
    private static final int MAX_ERRORS_PER_MOD = 5;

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
            return Integer.compare(other.priority, this.priority);
        }

        @Override
        public String toString() {
            return String.format("Hook{%s.%s, priority=%d}", modId, luaFunction, priority);
        }
    }

    public static class HookContext {
        private final HookPoint point;
        private final Map<String, Object> data = new HashMap<>();
        private boolean cancelled = false;
        private final Map<String, Object> modifications = new HashMap<>();

        public HookContext(HookPoint point) {
            this.point = point;
        }

        public HookPoint getPoint() {
            return point;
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

        public int getIntModification(String key, int defaultValue) {
            Object val = modifications.get(key);
            if (val instanceof Number) {
                return ((Number) val).intValue();
            }
            if (val instanceof String) {
                try {
                    return (int) Math.round(Double.parseDouble((String) val));
                } catch (NumberFormatException ignored) {}
            }
            return defaultValue;
        }

        public double getDoubleModification(String key, double defaultValue) {
            Object val = modifications.get(key);
            if (val instanceof Number) {
                return ((Number) val).doubleValue();
            }
            if (val instanceof String) {
                try {
                    return Double.parseDouble((String) val);
                } catch (NumberFormatException ignored) {}
            }
            return defaultValue;
        }

        public float getFloatModification(String key, float defaultValue) {
            return (float) getDoubleModification(key, defaultValue);
        }

        public boolean getBooleanModification(String key, boolean defaultValue) {
            Object val = modifications.get(key);
            if (val instanceof Boolean) {
                return (Boolean) val;
            }
            return defaultValue;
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

    public static synchronized HookManager getInstance() {
        if (instance == null) {
            instance = new HookManager();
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

    public synchronized void registerHook(String modId, HookPoint point, String luaFunction, int priority) {
        if (modId == null || point == null || luaFunction == null || luaFunction.trim().isEmpty()) {
            return;
        }
        List<GameHook> hookList = hooks.computeIfAbsent(point, k -> new ArrayList<>());
        // Prevent duplicate registrations of the exact same mod + function on the same point
        hookList.removeIf(h -> h.modId.equals(modId) && h.luaFunction.equals(luaFunction));
        hookList.add(new GameHook(modId, point, luaFunction, priority));
        Collections.sort(hookList);
        activeHooks.add(point);

        safeLog("Hook registered: " + point + " -> " + modId + "." + luaFunction + " (priority " + priority + ")");
    }

    public synchronized void unregisterMod(String modId) {
        if (modId == null) return;
        for (List<GameHook> hookList : hooks.values()) {
            hookList.removeIf(hook -> hook.modId.equals(modId));
        }
        errorCounts.remove(modId);
        rebuildActiveHooks();
    }

    public synchronized void resetErrorsForMod(String modId) {
        if (modId != null) {
            errorCounts.remove(modId);
        }
    }

    public synchronized int getErrorCount(String modId) {
        return errorCounts.getOrDefault(modId, 0);
    }

    public synchronized HookContext executeHook(HookPoint point, HookContext context) {
        if (point == null || context == null || !activeHooks.contains(point)) {
            return context;
        }
        if (!isModdedModeActive()) {
            return context;
        }

        List<GameHook> hookList = hooks.get(point);
        if (hookList == null || hookList.isEmpty()) {
            return context;
        }

        ModRegistry registry = ModRegistry.getInstance();
        // Copy list to avoid ConcurrentModification if a hook disables itself on error
        List<GameHook> snapshot = new ArrayList<>(hookList);

        for (GameHook hook : snapshot) {
            if (context.isCancelled()) {
                break;
            }
            if (isModDisabled(hook.modId)) {
                continue;
            }

            try {
                LuaSandbox sandbox = registry.getLiveSandbox(hook.modId);
                if (sandbox == null || !sandbox.isLuaAvailable()) {
                    continue;
                }

                Mod mod = registry.getModById(hook.modId);
                if (mod == null || !mod.enabled) {
                    continue;
                }

                // Build a genuine LuaTable context (updated with any prior hook modifications!)
                LuaTable ctxTable = buildLuaContextTable(context);
                sandbox.addGlobal("hookContext", ctxTable);

                // Invoke hook function directly with ctxTable as argument
                LuaValue result = sandbox.callFunctionRaw(hook.luaFunction, ctxTable);

                // Apply return value (table or numeric shorthand)
                processLuaResult(point, result, context);

            } catch (Exception e) {
                handleHookError(hook.modId, point, e);
            }
        }

        return context;
    }

    private LuaTable buildLuaContextTable(HookContext context) {
        LuaTable table = new LuaTable();
        for (Map.Entry<String, Object> entry : context.getAllData().entrySet()) {
            table.set(entry.getKey(), LuaSandbox.toLuaValue(entry.getValue()));
        }
        // Overlay modifications from higher-priority hooks so chains compose cleanly
        for (Map.Entry<String, Object> entry : context.getAllModifications().entrySet()) {
            table.set(entry.getKey(), LuaSandbox.toLuaValue(entry.getValue()));
        }
        table.set("_cancelled", LuaValue.valueOf(context.isCancelled()));
        table.set("_point", LuaValue.valueOf(context.point.name()));
        return table;
    }

    private void processLuaResult(HookPoint point, LuaValue result, HookContext context) {
        if (result == null || result.isnil()) {
            return;
        }
        try {
            if (result.istable()) {
                LuaTable table = result.checktable();

                LuaValue cancelled = table.get("cancelled");
                if (cancelled.isboolean() && cancelled.toboolean()) {
                    context.cancel();
                }

                // Explicit nested modifications table
                LuaValue mods = table.get("modifications");
                if (mods.istable()) {
                    LuaTable modTable = mods.checktable();
                    for (LuaValue key : modTable.keys()) {
                        if (key.isstring()) {
                            context.setModification(key.tojstring(), convertLuaValueToJava(modTable.get(key)));
                        }
                    }
                }

                // Also accept direct top-level modification fields (e.g. return { damage = 5 })
                for (LuaValue key : table.keys()) {
                    if (!key.isstring()) continue;
                    String k = key.tojstring();
                    if ("cancelled".equals(k) || "modifications".equals(k) || k.startsWith("_")) continue;
                    context.setModification(k, convertLuaValueToJava(table.get(key)));
                }
            } else if (result.isnumber()) {
                // Convenient numeric shorthand for calculation/damage hooks
                Object javaNum = convertLuaValueToJava(result);
                switch (point) {
                    case HERO_TAKE_DAMAGE:
                    case MOB_TAKE_DAMAGE:
                    case DAMAGE_CALCULATE:
                        context.setModification("damage", javaNum);
                        break;
                    case ACCURACY_CALCULATE:
                        context.setModification("accuracy", javaNum);
                        break;
                    case EVASION_CALCULATE:
                        context.setModification("evasion", javaNum);
                        break;
                    case ITEM_DROP:
                        context.setModification("dropChance", javaNum);
                        break;
                    case ITEM_UPGRADE:
                        context.setModification("level", javaNum);
                        break;
                    default:
                        context.setModification("value", javaNum);
                        break;
                }
            }
        } catch (Exception e) {
            safeWarn("Malformed Lua hook result at " + point + ": " + e.getMessage());
        }
    }

    private Object convertLuaValueToJava(LuaValue value) {
        if (value == null || value.isnil()) {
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
            return value;
        } else if (value.isuserdata()) {
            return value.touserdata();
        }
        return null;
    }

    private void handleHookError(String modId, HookPoint point, Throwable error) {
        errorCounts.merge(modId, 1, Integer::sum);
        safeWarn("Hook error in mod " + modId + " at " + point + ": " + error.getMessage());

        if (errorCounts.get(modId) >= MAX_ERRORS_PER_MOD) {
            safeWarn("Mod " + modId + " exceeded error threshold, disabling hooks");
            unregisterMod(modId);
        }
    }

    private boolean isModDisabled(String modId) {
        return errorCounts.getOrDefault(modId, 0) >= MAX_ERRORS_PER_MOD;
    }

    private void rebuildActiveHooks() {
        activeHooks.clear();
        for (Map.Entry<HookPoint, List<GameHook>> entry : hooks.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                activeHooks.add(entry.getKey());
            }
        }
    }

    public synchronized void clear() {
        hooks.clear();
        activeHooks.clear();
        errorCounts.clear();
    }

    public synchronized List<GameHook> getHooksForPoint(HookPoint point) {
        List<GameHook> list = hooks.get(point);
        return list != null ? new ArrayList<>(list) : new ArrayList<>();
    }

    /**
     * Snapshot of all registered hooks grouped by HookPoint (used by ConflictResolver).
     */
    public synchronized Map<HookPoint, List<GameHook>> getHookRegistrationsByPoint() {
        Map<HookPoint, List<GameHook>> copy = new EnumMap<>(HookPoint.class);
        for (Map.Entry<HookPoint, List<GameHook>> entry : hooks.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                copy.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            }
        }
        return copy;
    }

    public synchronized int getTotalHookCount() {
        return hooks.values().stream().mapToInt(List::size).sum();
    }

    public boolean hasHooksForPoint(HookPoint point) {
        return activeHooks.contains(point);
    }

    private void safeLog(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.i(msg);
            }
        } catch (Throwable ignored) {}
    }

    private void safeWarn(String msg) {
        try {
            if (Gdx.app != null) {
                GLog.w(msg);
            }
        } catch (Throwable ignored) {}
    }

    // ========== Static Helper Methods for Creating Hook Contexts ==========

    public static HookContext createHeroLevelUpContext(Object hero, int oldLevel, int newLevel) {
        HookContext ctx = new HookContext(HookPoint.HERO_LEVEL_UP);
        ctx.setData("hero", hero);
        ctx.setData("oldLevel", oldLevel);
        ctx.setData("newLevel", newLevel);
        return ctx;
    }

    public static HookContext createHeroDamageContext(Object hero, int damage, Object source) {
        HookContext ctx = new HookContext(HookPoint.HERO_TAKE_DAMAGE);
        ctx.setData("hero", hero);
        ctx.setData("damage", damage);
        ctx.setData("source", source);
        return ctx;
    }

    public static HookContext createHeroDeathContext(Object hero, Object cause) {
        HookContext ctx = new HookContext(HookPoint.HERO_DEATH);
        ctx.setData("hero", hero);
        ctx.setData("cause", cause);
        return ctx;
    }

    public static HookContext createHeroAttackContext(Object hero, Object target) {
        HookContext ctx = new HookContext(HookPoint.HERO_ATTACK);
        ctx.setData("hero", hero);
        ctx.setData("target", target);
        return ctx;
    }

    public static HookContext createHeroUseItemContext(Object hero, Object item) {
        HookContext ctx = new HookContext(HookPoint.HERO_USE_ITEM);
        ctx.setData("hero", hero);
        ctx.setData("item", item);
        return ctx;
    }

    public static HookContext createMobSpawnContext(Object mob, int pos) {
        HookContext ctx = new HookContext(HookPoint.MOB_SPAWN);
        ctx.setData("mob", mob);
        ctx.setData("position", pos);
        return ctx;
    }

    public static HookContext createMobDamageContext(Object mob, int damage, Object source) {
        HookContext ctx = new HookContext(HookPoint.MOB_TAKE_DAMAGE);
        ctx.setData("mob", mob);
        ctx.setData("damage", damage);
        ctx.setData("source", source);
        return ctx;
    }

    public static HookContext createMobDeathContext(Object mob, Object cause) {
        HookContext ctx = new HookContext(HookPoint.MOB_DEATH);
        ctx.setData("mob", mob);
        ctx.setData("cause", cause);
        return ctx;
    }

    public static HookContext createMobAttackContext(Object mob, Object target) {
        HookContext ctx = new HookContext(HookPoint.MOB_ATTACK);
        ctx.setData("mob", mob);
        ctx.setData("target", target);
        return ctx;
    }

    public static HookContext createDamageCalculateContext(Object attacker, Object defender, int baseDamage) {
        HookContext ctx = new HookContext(HookPoint.DAMAGE_CALCULATE);
        ctx.setData("attacker", attacker);
        ctx.setData("defender", defender);
        ctx.setData("damage", baseDamage);
        ctx.setData("baseDamage", baseDamage);
        return ctx;
    }

    public static HookContext createAccuracyCalculateContext(Object attacker, Object defender, float baseAccuracy) {
        HookContext ctx = new HookContext(HookPoint.ACCURACY_CALCULATE);
        ctx.setData("attacker", attacker);
        ctx.setData("defender", defender);
        ctx.setData("accuracy", baseAccuracy);
        ctx.setData("baseAccuracy", baseAccuracy);
        return ctx;
    }

    public static HookContext createEvasionCalculateContext(Object defender, Object attacker, float baseEvasion) {
        HookContext ctx = new HookContext(HookPoint.EVASION_CALCULATE);
        ctx.setData("defender", defender);
        ctx.setData("attacker", attacker);
        ctx.setData("evasion", baseEvasion);
        ctx.setData("baseEvasion", baseEvasion);
        return ctx;
    }

    public static HookContext createItemDropContext(Object item, int depth) {
        HookContext ctx = new HookContext(HookPoint.ITEM_DROP);
        ctx.setData("item", item);
        ctx.setData("depth", depth);
        return ctx;
    }

    public static HookContext createLevelGenerateContext(Object level, int depth) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_GENERATE);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        return ctx;
    }

    public static HookContext createLevelEnterContext(Object level, int depth, Object hero) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_ENTER);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        ctx.setData("hero", hero);
        return ctx;
    }

    public static HookContext createLevelExitContext(Object level, int depth, Object hero) {
        HookContext ctx = new HookContext(HookPoint.LEVEL_EXIT);
        ctx.setData("level", level);
        ctx.setData("depth", depth);
        ctx.setData("hero", hero);
        return ctx;
    }

    public static HookContext createGameStartContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_START);
        ctx.setData("hero", hero);
        return ctx;
    }

    public static HookContext createGameLoadContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_LOAD);
        ctx.setData("hero", hero);
        return ctx;
    }

    public static HookContext createGameSaveContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_SAVE);
        ctx.setData("hero", hero);
        return ctx;
    }

    public static HookContext createGameWinContext(Object hero) {
        HookContext ctx = new HookContext(HookPoint.GAME_WIN);
        ctx.setData("hero", hero);
        return ctx;
    }
}
