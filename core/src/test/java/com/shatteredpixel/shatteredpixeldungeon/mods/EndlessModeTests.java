package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Headless unit tests verifying Endless Mode strict mod isolation, boss disabling,
 * neutral depth/region bounds past depth 26, uncapped finite hero XP scaling past lvl 30,
 * bounded progressive floor sizes, continuous floor+level enemy scaling (no double-scaling),
 * LuaGameAPI exposure, and clean reset on mod disable.
 */
public class EndlessModeTests {

    private boolean savedModdedRun;
    private int savedDepth;
    private int savedBranch;
    private long savedSeed;
    private int savedCurSlot;
    private Hero savedHero;

    @Before
    public void setUp() {
        savedModdedRun = Dungeon.moddedRun;
        savedDepth = Dungeon.depth;
        savedBranch = Dungeon.branch;
        savedSeed = Dungeon.seed;
        savedCurSlot = GamesInProgress.curSlot;
        savedHero = Dungeon.hero;

        EndlessModeHelper.resetForTests();
        LuaGameAPI.clearAllModifiers();
        Dungeon.moddedRun = false;
        Dungeon.depth = 1;
        Dungeon.branch = 0;
        Dungeon.seed = 123456789L;
        Dungeon.hero = null;
        GamesInProgress.curSlot = 0;
    }

    @After
    public void tearDown() {
        EndlessModeHelper.resetForTests();
        LuaGameAPI.clearAllModifiers();
        Dungeon.moddedRun = savedModdedRun;
        Dungeon.depth = savedDepth;
        Dungeon.branch = savedBranch;
        Dungeon.seed = savedSeed;
        GamesInProgress.curSlot = savedCurSlot;
        Dungeon.hero = savedHero;
    }

    @Test
    public void testInactiveByDefaultAndStrictlyModIsolated() {
        assertFalse(EndlessModeHelper.isActive());
        assertFalse(EndlessModeHelper.isNoFloorTheme());
        assertFalse(EndlessModeHelper.isNoLevelCap());
        assertFalse(EndlessModeHelper.isNoBosses());
        assertFalse(EndlessModeHelper.isScalingFloors());
        assertFalse(EndlessModeHelper.isScalingEnemies());

        // Vanilla boss floors remain intact when inactive
        assertTrue(Dungeon.bossLevel(5));
        assertTrue(Dungeon.bossLevel(10));
        assertTrue(Dungeon.bossLevel(15));
        assertTrue(Dungeon.bossLevel(20));
        assertTrue(Dungeon.bossLevel(25));
        assertFalse(Dungeon.bossLevel(6));

        // Even if Lua registered Endless Mode, non-modded contexts (Normal/Custom/Randomizer) MUST remain false
        LuaGameAPI api = new LuaGameAPI("endlessmode");
        assertTrue(api.setEndlessMode(true));

        EndlessModeHelper.setTestModdedContextOverride(false);
        assertFalse("Normal/Custom/Randomizer context must never activate Endless Mode", EndlessModeHelper.isActive());
        assertTrue(Dungeon.bossLevel(5));
        assertFalse(api.isEndlessMode());
        assertEquals(1.0f, api.getEndlessScale(), 0.0001f);

        // Once inside a modded context, it activates cleanly
        EndlessModeHelper.setTestModdedContextOverride(true);
        assertTrue(EndlessModeHelper.isActive());
        assertTrue(api.isEndlessMode());
        assertFalse(Dungeon.bossLevel(5));
    }

    @Test
    public void testAllBossFloorsDisabledFrom1To100() {
        EndlessModeHelper.setTestModdedContextOverride(true);
        LuaGameAPI api = new LuaGameAPI("endlessmode");
        api.setEndlessMode(true, true, true, true, true, true);

        for (int depth = 1; depth <= 100; depth++) {
            assertFalse("Boss floor should be disabled at depth " + depth, Dungeon.bossLevel(depth));
        }
    }

    @Test
    public void testEndlessDepthsPast26AreSafeAndPeriodic() {
        EndlessModeHelper.setTestModdedContextOverride(true);
        LuaGameAPI api = new LuaGameAPI("endlessmode");
        api.setEndlessMode(true);

        // Region and floorSet helpers stay strictly within neutral stage 1 when noFloorTheme is enabled
        for (int depth = 1; depth <= 120; depth++) {
            assertEquals(EndlessModeHelper.NEUTRAL_REGION_INDEX, EndlessModeHelper.safeRegionIndex(depth));
            assertEquals(EndlessModeHelper.NEUTRAL_REGION_INDEX, EndlessModeHelper.safeFloorSetIndex(depth));
        }

        // With theme kept on, safe clamps remain in 0..4 even at depth 500
        api.setEndlessMode(true, false, true, true, true, true);
        for (int depth = 1; depth <= 500; depth++) {
            int r = EndlessModeHelper.safeRegionIndex(depth);
            int fs = EndlessModeHelper.safeFloorSetIndex(depth);
            assertTrue("region out of bounds at depth " + depth + ": " + r, r >= 0 && r <= 4);
            assertTrue("floorSet out of bounds at depth " + depth + ": " + fs, fs >= 0 && fs <= 4);
        }

        // Periodic shops beyond floor 21
        Dungeon.depth = 26;
        assertTrue(Dungeon.shopOnLevel());
        Dungeon.depth = 31;
        assertTrue(Dungeon.shopOnLevel());
        Dungeon.depth = 51;
        assertTrue(Dungeon.shopOnLevel());
        Dungeon.depth = 27;
        assertFalse(Dungeon.shopOnLevel());

        // seedForDepth is deterministic and produces distinct values across 1..100
        Set<Long> seenSeeds = new HashSet<>();
        for (int depth = 1; depth <= 100; depth++) {
            long s1 = Dungeon.seedForDepth(depth, 0);
            long s2 = Dungeon.seedForDepth(depth, 0);
            assertEquals("seedForDepth must be deterministic at depth " + depth, s1, s2);
            seenSeeds.add(s1);
        }
        assertEquals("Expected unique seeds across depths 1..100", 100, seenSeeds.size());

        // SecretRoom.secretsForFloor must never throw AIOOB for depths 1..100
        api.setEndlessMode(true);
        SecretRoom.initForRun();
        for (int depth = 1; depth <= 100; depth++) {
            int secrets = SecretRoom.secretsForFloor(depth);
            assertTrue(secrets >= 0 && secrets <= EndlessModeHelper.MAX_SECRET_ROOMS);
        }
    }

    @Test
    public void testHeroMaxExpStrictlyIncreasingAndFinitePastLevel200() {
        EndlessModeHelper.setTestModdedContextOverride(true);
        EndlessModeHelper.setModEnabled("endlessmode", true);

        int prev = EndlessModeHelper.endlessMaxExp(1);
        assertTrue(prev > 0);
        for (int lvl = 2; lvl <= 250; lvl++) {
            int cur = EndlessModeHelper.endlessMaxExp(lvl);
            assertTrue("XP must be positive at level " + lvl, cur > 0);
            assertTrue("XP must be bounded against overflow at level " + lvl,
                    cur <= EndlessModeHelper.MAX_EXP_REQUIREMENT);
            assertTrue("XP must strictly increase at level " + lvl + " (" + prev + " -> " + cur + ")",
                    cur > prev);
            prev = cur;
        }

        // Verify Hero.maxExp(lvl) delegates cleanly past MAX_LEVEL (30) when Endless Mode active
        assertTrue(Hero.maxExp(31) > Hero.maxExp(30));
        assertTrue(Hero.maxExp(100) > Hero.maxExp(50));
        assertTrue(Hero.maxExp(200) > Hero.maxExp(100));
    }

    @Test
    public void testFloorSizeScalingIsProgressiveAndSafelyBounded() {
        int prevStd = EndlessModeHelper.getEndlessStandardRooms(1);
        int prevSpec = EndlessModeHelper.getEndlessSpecialRooms(1);
        int prevMob = EndlessModeHelper.getEndlessMobLimit(1);

        for (int depth = 2; depth <= 200; depth++) {
            int std = EndlessModeHelper.getEndlessStandardRooms(depth);
            int spec = EndlessModeHelper.getEndlessSpecialRooms(depth);
            int sec = EndlessModeHelper.getEndlessSecretRooms(depth);
            int mobs = EndlessModeHelper.getEndlessMobLimit(depth);
            int traps = EndlessModeHelper.getEndlessMaxTraps(depth);

            assertTrue(std >= prevStd && std <= EndlessModeHelper.MAX_STANDARD_ROOMS);
            assertTrue(spec >= prevSpec && spec <= EndlessModeHelper.MAX_SPECIAL_ROOMS);
            assertTrue(sec >= 0 && sec <= EndlessModeHelper.MAX_SECRET_ROOMS);
            assertTrue(mobs >= prevMob && mobs <= EndlessModeHelper.MAX_MOB_LIMIT);
            assertTrue(traps >= 4 && traps <= EndlessModeHelper.MAX_TRAPS);

            prevStd = std;
            prevSpec = spec;
            prevMob = mobs;
        }

        // Deep floors must be noticeably larger than floor 1, yet strictly capped
        assertTrue(EndlessModeHelper.getEndlessStandardRooms(100) > EndlessModeHelper.getEndlessStandardRooms(1));
        assertEquals(EndlessModeHelper.MAX_STANDARD_ROOMS, EndlessModeHelper.getEndlessStandardRooms(10_000));
        assertEquals(EndlessModeHelper.MAX_SPECIAL_ROOMS, EndlessModeHelper.getEndlessSpecialRooms(10_000));
        assertEquals(EndlessModeHelper.MAX_MOB_LIMIT, EndlessModeHelper.getEndlessMobLimit(10_000));
    }

    @Test
    public void testEnemyScalingIncreasesWithBothDepthAndHeroLevelAndNeverDoubleScales() {
        // Monotonic increase with depth (fixed hero level 20)
        int[] depths = {1, 5, 10, 20, 35, 50, 100};
        for (int i = 1; i < depths.length; i++) {
            int d0 = depths[i - 1], d1 = depths[i];
            assertTrue(EndlessModeHelper.enemyHpScale(d1, 20) > EndlessModeHelper.enemyHpScale(d0, 20));
            assertTrue(EndlessModeHelper.enemyDamageScale(d1, 20) > EndlessModeHelper.enemyDamageScale(d0, 20));
            assertTrue(EndlessModeHelper.enemyAccuracyScale(d1, 20) > EndlessModeHelper.enemyAccuracyScale(d0, 20));
            assertTrue(EndlessModeHelper.enemyEvasionScale(d1, 20) > EndlessModeHelper.enemyEvasionScale(d0, 20));
            assertTrue(EndlessModeHelper.enemyDefenseScale(d1, 20) > EndlessModeHelper.enemyDefenseScale(d0, 20));
            assertTrue(EndlessModeHelper.enemyExpScale(d1, 20) > EndlessModeHelper.enemyExpScale(d0, 20));
        }

        // Monotonic increase with hero level (fixed depth 20)
        int[] levels = {1, 10, 20, 30, 50, 100, 200};
        for (int i = 1; i < levels.length; i++) {
            int l0 = levels[i - 1], l1 = levels[i];
            assertTrue(EndlessModeHelper.enemyHpScale(20, l1) > EndlessModeHelper.enemyHpScale(20, l0));
            assertTrue(EndlessModeHelper.enemyDamageScale(20, l1) > EndlessModeHelper.enemyDamageScale(20, l0));
            assertTrue(EndlessModeHelper.enemyAccuracyScale(20, l1) > EndlessModeHelper.enemyAccuracyScale(20, l0));
            assertTrue(EndlessModeHelper.enemyEvasionScale(20, l1) > EndlessModeHelper.enemyEvasionScale(20, l0));
            assertTrue(EndlessModeHelper.enemyDefenseScale(20, l1) > EndlessModeHelper.enemyDefenseScale(20, l0));
            assertTrue(EndlessModeHelper.enemyExpScale(20, l1) > EndlessModeHelper.enemyExpScale(20, l0));
        }

        // Verify applyScalingToMob scales once and guards against double-scaling
        EndlessModeHelper.setTestModdedContextOverride(true);
        EndlessModeHelper.setModEnabled("endlessmode", true);
        Rat rat = new Rat();
        int baseHT = rat.HT;
        int baseExp = rat.EXP;
        EndlessModeHelper.applyScalingToMob(rat, 30, 45);
        int scaledHT = rat.HT;
        int scaledExp = rat.EXP;
        assertTrue(rat.endlessScaled);
        assertTrue(scaledHT > baseHT);
        assertTrue(scaledExp > baseExp);
        assertTrue(rat.maxLvl > Hero.MAX_LEVEL);
        assertTrue(rat.endlessDmgScale > 1f);
        assertTrue(rat.endlessAccScale > 1f);
        assertTrue(rat.endlessEvaScale > 1f);
        assertTrue(rat.endlessDefScale > 1f);

        // Second call must be a no-op
        EndlessModeHelper.applyScalingToMob(rat, 80, 120);
        assertEquals(scaledHT, rat.HT);
        assertEquals(scaledExp, rat.EXP);
    }

    @Test
    public void testEndlessMobRotationContainsNoBossesAndNeverRevertsAtDeepFloors() {
        for (int depth : new int[]{1, 5, 10, 15, 25, 26, 27, 50, 100}) {
            ArrayList<Class<? extends Mob>> pool = MobSpawner.endlessMobRotation(depth);
            assertNotNull(pool);
            assertFalse("Mob rotation empty at depth " + depth, pool.isEmpty());
            for (Class<? extends Mob> cls : pool) {
                assertNotNull(cls);
                try {
                    Mob sample = cls.getDeclaredConstructor().newInstance();
                    assertFalse("Boss should never appear in endless rotation: " + cls.getSimpleName(),
                            sample.properties().contains(Char.Property.BOSS));
                } catch (Exception ignored) {
                    // Some subclasses require runtime context; skip instantiation check
                }
            }
        }
    }

    @Test
    public void testCleanDisableAndClearModifiers() {
        EndlessModeHelper.setTestModdedContextOverride(true);
        LuaGameAPI api = new LuaGameAPI("endlessmode");
        api.setEndlessMode(true);
        assertTrue(EndlessModeHelper.isActive());
        assertFalse(Dungeon.bossLevel(10));

        // Disabling via clearModifiersForMod (called by ModRegistry on mod disable/unload) turns it off cleanly
        LuaGameAPI.clearModifiersForMod("endlessmode");
        assertFalse(EndlessModeHelper.isActive());
        assertTrue(Dungeon.bossLevel(10));
        assertEquals(1.0f, api.getEndlessScale(), 0.0001f);

        // Re-enable then disable explicitly via Lua API
        api.setEndlessMode(true);
        assertTrue(EndlessModeHelper.isActive());
        api.setEndlessMode(false);
        assertFalse(EndlessModeHelper.isActive());
        assertTrue(Dungeon.bossLevel(20));

        // Re-enable then clear all
        api.setEndlessMode(true);
        assertTrue(EndlessModeHelper.isActive());
        LuaGameAPI.clearAllModifiers();
        assertFalse(EndlessModeHelper.isActive());
    }

    @Test
    public void testLuaSandboxCanInvokeEndlessModeApi() {
        EndlessModeHelper.setTestModdedContextOverride(true);
        LuaGameAPI api = new LuaGameAPI("endlessmode");
        LuaSandbox sandbox = new LuaSandbox("endlessmode");
        assertTrue(sandbox.isLuaAvailable());

        sandbox.addGlobal("spd", api.toLuaTable());
        Object result = sandbox.execute(
                "local ok = spd.setEndlessMode(true, true, true, true, true, true) " +
                "return ok and spd.isEndlessMode() and spd.getEndlessScale() >= 1.0"
        );
        assertEquals(Boolean.TRUE, result);
        assertTrue(EndlessModeHelper.isActive());

        Object off = sandbox.execute("spd.setEndlessMode(false); return spd.isEndlessMode()");
        assertEquals(Boolean.FALSE, off);
        assertFalse(EndlessModeHelper.isActive());
        sandbox.cleanup();
    }
}
