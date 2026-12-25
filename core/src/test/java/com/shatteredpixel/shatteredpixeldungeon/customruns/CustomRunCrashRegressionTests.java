package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.badlogic.gdx.Preferences;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameSettings;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Regression tests for Custom run (slots 101-105) launch crashes:
 * 1. Infinite recursion StackOverflowError between Customizations.overrideBool()
 *    and SPDSettings.moddedMode()/randomizerMode() once Customizations.beginRunFromSettings()
 *    populates activeSnapshot (even with all options at vanilla defaults).
 * 2. Null config (Dungeon.customRunConfig == null) handling across all 56 achievements
 *    in live, run-end, and progress evaluations, plus mode tagging ("custom" vs "global").
 * 3. Defensive null handling in CustomRunStatistics / AchievementUnlock bundling.
 */
public class CustomRunCrashRegressionTests {

    private InMemoryPreferences prefs;
    private int savedSlot;
    private boolean savedModdedRun;
    private boolean savedRandomizerRun;
    private CustomRunConfig savedConfig;
    private CustomRunStatistics savedStats;
    private String savedGameVersion;

    @Before
    public void setUp() {
        savedGameVersion = Game.version;
        if (Game.version == null) {
            Game.version = "test";
        }
        prefs = new InMemoryPreferences();
        GameSettings.set(prefs);
        Customizations.clearActive();
        AchievementUnlock.resetAllForTesting();

        savedSlot = GamesInProgress.curSlot;
        savedModdedRun = Dungeon.moddedRun;
        savedRandomizerRun = Dungeon.randomizerRun;
        savedConfig = Dungeon.customRunConfig;
        savedStats = Dungeon.customRunStats;

        Dungeon.moddedRun = false;
        Dungeon.randomizerRun = false;
        Dungeon.customRunConfig = null;
        Dungeon.customRunStats = null;
        GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
    }

    @After
    public void tearDown() {
        Customizations.clearActive();
        AchievementUnlock.resetAllForTesting();
        GameSettings.set(null);
        Game.version = savedGameVersion;
        GamesInProgress.curSlot = savedSlot;
        Dungeon.moddedRun = savedModdedRun;
        Dungeon.randomizerRun = savedRandomizerRun;
        Dungeon.customRunConfig = savedConfig;
        Dungeon.customRunStats = savedStats;
    }

    /**
     * Exact regression test for the vanilla Custom run launch StackOverflowError:
     * beginRunFromSettings() -> SPDSettings.customMode()/moddedMode()/randomizerMode()/get*()
     * and Customizations.hasActive()/isActiveCustomGameplay()/override*().
     */
    @Test
    public void testVanillaCustomRunSnapshotDoesNotStackOverflow() {
        // Simulate CustomizerScene.enterCustomDungeon() with all customization options vanilla
        SPDSettings.customMode(true);
        assertTrue(SPDSettings.customMode());
        assertFalse(SPDSettings.moddedMode());
        assertFalse(SPDSettings.randomizerMode());

        // Simulate Dungeon.init() line 448
        Customizations.beginRunFromSettings();

        // Previously EVERY one of these caused immediate infinite recursion -> StackOverflowError
        assertTrue(Customizations.hasActive());
        assertTrue(Customizations.isActiveCustomGameplay());
        assertTrue(SPDSettings.customMode());
        assertFalse(SPDSettings.moddedMode());
        assertFalse(SPDSettings.randomizerMode());

        // Mode keys must never be overridden by activeSnapshot
        assertNull(Customizations.overrideBool(SPDSettings.KEY_CUSTOM_MODE));
        assertNull(Customizations.overrideBool(SPDSettings.KEY_MODDED_MODE));
        assertNull(Customizations.overrideBool(SPDSettings.KEY_RANDOMIZER_MODE));
        assertNull(Customizations.overrideBool(null));
        assertNull(Customizations.overrideInt(null));
        assertNull(Customizations.overrideFloat(null));
        assertNull(Customizations.overrideString(null));

        // Typed getters and setters must round-trip cleanly with activeSnapshot populated
        assertEquals(0, Customizations.getInt(CustomizationKeys.HERO_GOLD, 0, 5000));
        assertEquals(8, Customizations.getInt(CustomizationKeys.HERO_VISION, 1, 20));
        assertEquals(1.0f, Customizations.heroAttackStrength(), 0.001f);
        assertEquals(1.0f, Customizations.heroHealthMultiplier(), 0.001f);
        assertEquals(1.0f, Customizations.heroSpeedMultiplier(), 0.001f);
        assertFalse(Customizations.heroInvulnerable());
        assertFalse(Customizations.heroInfiniteHunger());
        assertEquals("default", Customizations.theme());

        // Snapshot save/restore (used on Dungeon.saveGame / loadGame for slots 101-105)
        Bundle saved = Customizations.saveActiveToBundle();
        assertNotNull(saved);
        Customizations.clearActive();
        assertFalse(Customizations.hasActive());
        Customizations.restoreActiveFromBundle(saved);
        assertTrue(Customizations.hasActive());
        assertTrue(Customizations.isActiveCustomGameplay());
        assertTrue(SPDSettings.customMode());

        // Mutating preferences while snapshot is active must not recurse through put() -> hasActive()
        SPDSettings.put(CustomizationKeys.HERO_GOLD, 50);
        assertEquals(50, SPDSettings.getInt(CustomizationKeys.HERO_GOLD, 0));
    }

    /**
     * Verifies modded/randomizer mode isolation still works without recursion even if a snapshot exists.
     */
    @Test
    public void testModeFlagsShortCircuitActiveSnapshotWithoutRecursion() {
        SPDSettings.customMode(true);
        Customizations.beginRunFromSettings();
        assertTrue(Customizations.hasActive());

        SPDSettings.moddedMode(true);
        assertFalse(Customizations.hasActive());
        assertFalse(Customizations.isActiveCustomGameplay());
        assertNull(Customizations.overrideBool(CustomizationKeys.HERO_INVULNERABLE));
        assertNull(Customizations.overrideInt(CustomizationKeys.HERO_GOLD));
        assertNull(Customizations.overrideFloat(CustomizationKeys.ENEMY_HEALTH));
        assertNull(Customizations.overrideString(SPDSettings.KEY_THEME));
        assertEquals("default", Customizations.theme());

        SPDSettings.randomizerMode(true);
        assertFalse(Customizations.hasActive());
        assertFalse(Customizations.isActiveCustomGameplay());
        assertNull(Customizations.overrideBool(CustomizationKeys.HERO_INVULNERABLE));
        assertEquals("default", Customizations.theme());
    }

    /**
     * Verifies all 56 achievements evaluate cleanly with Dungeon.customRunConfig == null
     * (standard for Customization runs in slots 101-105), and FIRST_CUSTOM_RUN is tagged "custom".
     */
    @Test
    public void testNullConfigLiveRunEndAndProgressForAllAchievements() {
        SPDSettings.customMode(true);
        GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
        Dungeon.customRunConfig = null;

        CustomRunStatistics stats = new CustomRunStatistics();
        stats.reset();

        // Direct query on every achievement with null config
        for (Achievement ach : Achievement.values()) {
            ach.isUnlocked(stats, null);
            Achievement.Progress p = AchievementUnlock.getProgress(ach, stats, null);
            assertNotNull("Progress must be non-null for " + ach.name(), p);
        }

        // Live check at Dungeon.init() with null config
        List<Achievement> live = AchievementUnlock.checkAndUnlockLive(stats, null);
        assertEquals(1, live.size());
        assertEquals(Achievement.FIRST_CUSTOM_RUN, live.get(0));
        assertEquals("custom", AchievementUnlock.getUnlockedMode(Achievement.FIRST_CUSTOM_RUN));

        // Run-end check with null config
        stats.onFloorChanged(1);
        stats.onDamageDealt(100);
        stats.onDamageTaken(5);
        stats.onChestOpened();
        stats.onSecretFound();
        stats.onMobKilled(true, false, false);
        stats.onTurnTaken();
        List<Achievement> end = AchievementUnlock.checkAndUnlockAll(stats, null, 0f);
        assertNotNull(end);
        assertEquals(1, AchievementUnlock.getTotalCustomRuns());
        assertEquals(0, AchievementUnlock.getTotalRandomizedRuns());
        assertEquals(0, AchievementUnlock.getTotalModdedRuns());
    }

    /**
     * Verifies AchievementUnlock and CustomRunStatistics tolerate null/missing bundles safely.
     */
    @Test
    public void testNullBundleSafety() {
        AchievementUnlock unlock = new AchievementUnlock();
        unlock.restoreFromBundle(null);
        unlock.restoreFromBundle(new Bundle());

        CustomRunStatistics stats = new CustomRunStatistics();
        stats.reset();
        stats.newlyUnlockedAchievementIds = null;
        stats.floorStats.put(1, null);
        Bundle b = new Bundle();
        stats.storeInBundle(b);

        CustomRunStatistics restored = new CustomRunStatistics();
        restored.restoreFromBundle(b);
        assertNotNull(restored.newlyUnlockedAchievementIds);
        assertNotNull(restored.achievements);

        // Missing/empty sub-bundle restore
        Bundle sparse = new Bundle();
        sparse.put("deepest", 3);
        sparse.put("floorKeys", new int[] { 1, 2 });
        restored.restoreFromBundle(sparse);
        assertEquals(3, restored.deepestFloor);
    }

    /**
     * Minimal in-memory LibGDX Preferences stub for headless unit testing.
     */
    private static class InMemoryPreferences implements Preferences {
        private final Map<String, Object> map = new HashMap<>();

        @Override public Preferences putBoolean(String key, boolean val) { map.put(key, val); return this; }
        @Override public Preferences putInteger(String key, int val) { map.put(key, val); return this; }
        @Override public Preferences putLong(String key, long val) { map.put(key, val); return this; }
        @Override public Preferences putFloat(String key, float val) { map.put(key, val); return this; }
        @Override public Preferences putString(String key, String val) { map.put(key, val); return this; }
        @Override public Preferences put(Map<String, ?> vals) { map.putAll(vals); return this; }
        @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
        @Override public int getInteger(String key) { return getInteger(key, 0); }
        @Override public long getLong(String key) { return getLong(key, 0L); }
        @Override public float getFloat(String key) { return getFloat(key, 0f); }
        @Override public String getString(String key) { return getString(key, ""); }
        @Override public boolean getBoolean(String key, boolean defValue) {
            Object v = map.get(key);
            return v instanceof Boolean ? (Boolean) v : defValue;
        }
        @Override public int getInteger(String key, int defValue) {
            Object v = map.get(key);
            return v instanceof Integer ? (Integer) v : defValue;
        }
        @Override public long getLong(String key, long defValue) {
            Object v = map.get(key);
            return v instanceof Long ? (Long) v : defValue;
        }
        @Override public float getFloat(String key, float defValue) {
            Object v = map.get(key);
            return v instanceof Float ? (Float) v : defValue;
        }
        @Override public String getString(String key, String defValue) {
            Object v = map.get(key);
            return v instanceof String ? (String) v : defValue;
        }
        @Override public Map<String, ?> get() { return new HashMap<>(map); }
        @Override public boolean contains(String key) { return map.containsKey(key); }
        @Override public void clear() { map.clear(); }
        @Override public void remove(String key) { map.remove(key); }
        @Override public void flush() {}
    }
}
