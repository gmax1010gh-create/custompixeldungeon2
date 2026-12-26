package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PhantomPiranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.DungeonRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.HeroRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.ItemRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.watabou.utils.Bundle;

import java.io.File;

import org.junit.After;
import org.junit.Test;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless unit test suite verifying the SPD v4.0.4 Randomizer system:
 * config defaults/serialization/presets, DungeonRandomizer, ItemRandomizer,
 * HeroRandomizer, scoring, achievements, and GamesInProgress save-slot isolation.
 */
public class RandomizerSystemTests {

    @After
    public void tearDown() {
        ItemRandomizer.reset();
        DungeonRandomizer.reset();
    }

    // ========================================================================
    // CustomRunConfig.RandomizationModifiers Defaults & Serialization
    // ========================================================================

    @Test
    public void testDefaultRandomizationModifiers() {
        CustomRunConfig config = new CustomRunConfig();
        CustomRunConfig.RandomizationModifiers r = config.randomization;

        assertNotNull(r);
        assertFalse(r.randomHunger);
        assertFalse(r.randomLevelSize);
        assertEquals(1.0f, r.randomHungerRate, 0.0001f);
        assertEquals(1.0f, r.randomLevelSizes, 0.0001f);
        assertEquals(1, r.randomHeroStatsIntensity);
        assertFalse(r.hasAnyRandomization());
        assertEquals(0, r.getActiveCount());
        assertEquals(0, r.getChaosPercentage());
        assertEquals("NONE", r.getChaosTierName());
        assertEquals(20, r.getTotalOptionCount());
    }

    @Test
    public void testJsonRoundTrip() {
        CustomRunConfig original = buildFullyPopulatedConfig("JSON-SEED-42");

        String json = original.toJson();
        assertNotNull(json);
        assertFalse(json.trim().isEmpty());

        CustomRunConfig restored = CustomRunConfig.fromJson(json);
        assertNotNull(restored);
        assertConfigsEqual(original, restored);
        assertEquals(original.configSeed, restored.configSeed);
        assertEquals(original.isRandomizerRun, restored.isRandomizerRun);
    }

    @Test
    public void testShareCodeRoundTripAndInvalidInput() {
        CustomRunConfig original = buildFullyPopulatedConfig("SHARE-99X");

        String code = original.toShareCode();
        assertNotNull(code);
        assertTrue("Share code must start with RND1:", code.startsWith("RND1:"));

        CustomRunConfig restored = CustomRunConfig.fromShareCode(code);
        assertNotNull(restored);
        assertTrue(restored.isRandomizerRun);
        assertConfigsEqual(original, restored);

        // Invalid share codes must return null safely
        assertNull(CustomRunConfig.fromShareCode(null));
        assertNull(CustomRunConfig.fromShareCode(""));
        assertNull(CustomRunConfig.fromShareCode("INVALID"));
        assertNull(CustomRunConfig.fromShareCode("RND1:not-valid-base64!!!"));
        assertNull(CustomRunConfig.fromShareCode("RND2:abc"));
    }

    @Test
    public void testRestoreFromEmptyBundleIsNullSafe() {
        CustomRunConfig config = new CustomRunConfig();
        // Dirty fields first to verify restore resets or preserves safe defaults without NPE
        config.restoreFromBundle(new Bundle());

        assertNotNull(config.combat);
        assertNotNull(config.resources);
        assertNotNull(config.environment);
        assertNotNull(config.hero);
        assertNotNull(config.items);
        assertNotNull(config.meta);
        assertNotNull(config.randomization);
        assertFalse(config.randomization.randomHunger);
        assertFalse(config.randomization.randomLevelSize);
        assertEquals(1.0f, config.randomization.randomHungerRate, 0.0001f);
        assertFalse(config.isRandomizerRun);

        // Also test restoring RandomizationModifiers directly from empty bundle
        CustomRunConfig.RandomizationModifiers r = new CustomRunConfig.RandomizationModifiers();
        r.randomHunger = true;
        r.randomLevelSize = true;
        r.randomEnemySpawns = true;
        r.restoreFromBundle(new Bundle());
        assertFalse(r.randomHunger);
        assertFalse(r.randomLevelSize);
        assertEquals(1.0f, r.randomHungerRate, 0.0001f);
        assertEquals(1.0f, r.randomLevelSizes, 0.0001f);
        assertEquals(1, r.randomHeroStatsIntensity);
        assertFalse(r.randomEnemySpawns);
        assertEquals("", r.customSeedText);
    }

    @Test
    public void testAllEightPresetsAndChaosOrdering() {
        String[] presetIds = {
                "VANILLA",
                "GENTLE",
                "BALANCED",
                "ROGUE_PURE",
                "BOSS_RUSH",
                "GLASS_ANARCHY",
                "DAILY_CHAOS",
                "MAXIMUM"
        };

        Map<String, CustomRunConfig> presets = new HashMap<>();
        for (String id : presetIds) {
            CustomRunConfig cfg = CustomRunConfig.createRandomizerPreset(id);
            assertNotNull("Preset should not be null: " + id, cfg);
            assertTrue("Preset should mark isRandomizerRun: " + id, cfg.isRandomizerRun);
            assertNotNull("Preset randomization should not be null: " + id, cfg.randomization);
            presets.put(id, cfg);
        }

        int vanillaPct = presets.get("VANILLA").randomization.getChaosPercentage();
        int gentlePct = presets.get("GENTLE").randomization.getChaosPercentage();
        int balancedPct = presets.get("BALANCED").randomization.getChaosPercentage();
        int maxPct = presets.get("MAXIMUM").randomization.getChaosPercentage();

        assertEquals(0, vanillaPct);
        assertFalse(presets.get("VANILLA").randomization.hasAnyRandomization());
        assertEquals("NONE", presets.get("VANILLA").randomization.getChaosTierName());

        assertTrue("Expected VANILLA < GENTLE (" + vanillaPct + " vs " + gentlePct + ")",
                vanillaPct < gentlePct);
        assertTrue("Expected GENTLE < BALANCED (" + gentlePct + " vs " + balancedPct + ")",
                gentlePct < balancedPct);
        assertTrue("Expected BALANCED < MAXIMUM (" + balancedPct + " vs " + maxPct + ")",
                balancedPct < maxPct);
        assertEquals(100, maxPct);
        assertEquals("MAXIMUM", presets.get("MAXIMUM").randomization.getChaosTierName());

        // DAILY_CHAOS should lock a date-formatted seed
        CustomRunConfig daily = presets.get("DAILY_CHAOS");
        assertTrue(daily.randomization.lockSeed);
        assertTrue(daily.randomization.customSeedText.startsWith("DAY-"));
    }

    // ========================================================================
    // DungeonRandomizer
    // ========================================================================

    @Test
    public void testDungeonRandomizerConcreteMobPools() {
        DungeonRandomizer dr = new DungeonRandomizer(123456789L);

        for (int depth = 1; depth <= 25; depth++) {
            for (int sample = 0; sample < 8; sample++) {
                Class<? extends Mob> cls = dr.getRandomMobClass(depth, false);
                assertNotNull("Mob class must not be null at depth " + depth, cls);
                assertFalse("Mob class must not be abstract: " + cls.getName(),
                        Modifier.isAbstract(cls.getModifiers()));
                assertNotEquals("Aquatic Piranha must be excluded when allowAquatic=false",
                        Piranha.class, cls);
                assertNotEquals("Aquatic PhantomPiranha must be excluded when allowAquatic=false",
                        PhantomPiranha.class, cls);
                assertNotEquals("Mimic must be excluded from mob pools",
                        Mimic.class, cls);
            }
        }
    }

    @Test
    public void testDungeonRandomizerThemeDeterminism() {
        long seed = 987654321L;
        DungeonRandomizer a = new DungeonRandomizer(seed);
        DungeonRandomizer b = new DungeonRandomizer(seed);

        for (int depth = 1; depth <= 25; depth++) {
            DungeonRandomizer.ThemeBundle ta = a.getThemeForDepth(depth);
            DungeonRandomizer.ThemeBundle tb = b.getThemeForDepth(depth);

            assertNotNull(ta);
            assertNotNull(ta.tilesTex);
            assertNotNull(ta.waterTex);
            assertNotNull(ta.musicTrack);
            assertEquals(ta.tilesTex, tb.tilesTex);
            assertEquals(ta.waterTex, tb.waterTex);
            assertEquals(ta.musicTrack, tb.musicTrack);
            assertEquals(ta.biomeIndex, tb.biomeIndex);
            assertTrue("Theme musicTrack should start with music/: " + ta.musicTrack,
                    ta.musicTrack.startsWith("music/"));
        }
    }

    @Test
    public void testDungeonRandomizerMusicTracks() {
        DungeonRandomizer dr = new DungeonRandomizer(424242L);
        Set<String> seen = new HashSet<>();

        for (int depth = 1; depth <= 25; depth++) {
            String track = dr.getRandomMusicTrack(depth, 0);
            assertNotNull("Music track must not be null at depth " + depth, track);
            assertTrue("Music track must start with music/: " + track,
                    track.startsWith("music/"));
            seen.add(track);
        }
        assertTrue("Expected multiple distinct music tracks across depths 1..25", seen.size() > 1);
    }

    @Test
    public void testDungeonRandomizerConcreteTrapPools() {
        DungeonRandomizer dr = new DungeonRandomizer(777777L);

        for (int depth = 1; depth <= 25; depth++) {
            for (int sample = 0; sample < 5; sample++) {
                Class<? extends Trap> cls = dr.getRandomTrapClass(depth);
                assertNotNull("Trap class must not be null at depth " + depth, cls);
                assertTrue("Returned class must extend Trap: " + cls.getName(),
                        Trap.class.isAssignableFrom(cls));
                assertFalse("Trap class must not be abstract: " + cls.getName(),
                        Modifier.isAbstract(cls.getModifiers()));
            }
        }
    }

    @Test
    public void testDungeonRandomizerShuffledBossLevels() {
        long seed = 555666777L;
        DungeonRandomizer a = new DungeonRandomizer(seed);
        DungeonRandomizer b = new DungeonRandomizer(seed);

        List<Class<? extends Level>> listA = a.getShuffledBossLevels();
        List<Class<? extends Level>> listB = b.getShuffledBossLevels();

        assertEquals(listA, listB);
        assertEquals(5, listA.size());

        Set<Class<? extends Level>> unique = new HashSet<>(listA);
        assertEquals("Shuffled boss levels must contain no duplicates", 5, unique.size());

        Set<Class<? extends Level>> expected = new HashSet<>(Arrays.asList(
                SewerBossLevel.class,
                PrisonBossLevel.class,
                CavesBossLevel.class,
                CityBossLevel.class,
                HallsBossLevel.class
        ));
        assertEquals(expected, unique);
    }

    @Test
    public void testDungeonRandomizerMobStatScaleBounds() {
        DungeonRandomizer dr = new DungeonRandomizer(13579L);

        for (int depth = 1; depth <= 26; depth++) {
            float ratScale = dr.getMobStatScale(Rat.class, depth);
            assertTrue("Rat scale must be positive at depth " + depth, ratScale > 0.0f);
            assertTrue("Rat scale must stay within [0.35, 3.5]: " + ratScale,
                    ratScale >= 0.35f && ratScale <= 3.5f);
            assertFalse(Float.isNaN(ratScale));
            assertFalse(Float.isInfinite(ratScale));
        }

        assertEquals(1.0f, dr.getMobStatScale(null, 10), 0.0001f);
    }

    // ========================================================================
    // ItemRandomizer
    // ========================================================================

    @Test
    public void testItemRandomizerDeterministicMappingsAndProtectedConsumables() {
        long seed = 20261223L;

        ItemRandomizer.initialize(seed);
        Class<? extends Potion> healingA = ItemRandomizer.getMappedPotion(PotionOfHealing.class);
        Class<? extends Scroll> identifyA = ItemRandomizer.getMappedScroll(ScrollOfIdentify.class);
        Class<? extends Potion> strengthA = ItemRandomizer.getMappedPotion(PotionOfStrength.class);
        Class<? extends Scroll> upgradeA = ItemRandomizer.getMappedScroll(ScrollOfUpgrade.class);

        ItemRandomizer.reset();

        ItemRandomizer.initialize(seed);
        Class<? extends Potion> healingB = ItemRandomizer.getMappedPotion(PotionOfHealing.class);
        Class<? extends Scroll> identifyB = ItemRandomizer.getMappedScroll(ScrollOfIdentify.class);
        Class<? extends Potion> strengthB = ItemRandomizer.getMappedPotion(PotionOfStrength.class);
        Class<? extends Scroll> upgradeB = ItemRandomizer.getMappedScroll(ScrollOfUpgrade.class);

        assertEquals(healingA, healingB);
        assertEquals(identifyA, identifyB);
        assertEquals(PotionOfStrength.class, strengthA);
        assertEquals(PotionOfStrength.class, strengthB);
        assertEquals(ScrollOfUpgrade.class, upgradeA);
        assertEquals(ScrollOfUpgrade.class, upgradeB);
    }

    @Test
    public void testItemRandomizerShopPriceMultiplierBounds() {
        ItemRandomizer ir = new ItemRandomizer(314159L);
        PotionOfHealing potion = mock(PotionOfHealing.class);
        ScrollOfIdentify scroll = mock(ScrollOfIdentify.class);

        for (long seed = 1; seed <= 50; seed++) {
            ir.setSeed(seed);
            float pm = ir.getShopPriceMultiplier(potion);
            float sm = ir.getShopPriceMultiplier(scroll);
            assertTrue("Potion price multiplier out of [0.6, 1.6]: " + pm,
                    pm >= 0.6f && pm <= 1.6f);
            assertTrue("Scroll price multiplier out of [0.6, 1.6]: " + sm,
                    sm >= 0.6f && sm <= 1.6f);
        }

        assertEquals(1.0f, ir.getShopPriceMultiplier(null), 0.0001f);
    }

    // ========================================================================
    // HeroRandomizer
    // ========================================================================

    @Test
    public void testHeroRandomizerDeterministicAndCoversCleric() {
        HeroClass a = HeroRandomizer.pickRandomHeroClass(42L, false);
        HeroClass b = HeroRandomizer.pickRandomHeroClass(42L, false);
        assertEquals(a, b);

        Set<HeroClass> seen = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            HeroClass cls = HeroRandomizer.pickRandomHeroClass(seed, false);
            assertNotNull(cls);
            seen.add(cls);
        }

        assertTrue("Expected multiple hero classes across seeds", seen.size() >= 4);
        assertTrue("Expected CLERIC to appear across seeds", seen.contains(HeroClass.CLERIC));
    }

    // ========================================================================
    // CustomRunScoring
    // ========================================================================

    @Test
    public void testRandomizationMultiplierNoSeventhRootDilution() {
        CustomRunConfig vanilla = CustomRunConfig.createRandomizerPreset("VANILLA");
        CustomRunConfig balanced = CustomRunConfig.createRandomizerPreset("BALANCED");
        CustomRunConfig maximum = CustomRunConfig.createRandomizerPreset("MAXIMUM");

        float vanillaMult = CustomRunScoring.getRandomizationMultiplier(vanilla);
        float balancedMult = CustomRunScoring.getRandomizationMultiplier(balanced);
        float maxMult = CustomRunScoring.getRandomizationMultiplier(maximum);

        assertEquals(1.0f, vanillaMult, 0.0001f);
        assertTrue("Balanced multiplier should exceed 1.5x without 7th-root dilution: " + balancedMult,
                balancedMult > 1.5f);
        assertTrue("Maximum multiplier should substantially exceed balanced: " + maxMult + " vs " + balancedMult,
                maxMult > balancedMult + 1.0f);
        assertTrue("Maximum multiplier must be capped <= 5.0f: " + maxMult,
                maxMult <= 5.0f);

        // Verify calculateRunScore uses direct multiplier rather than 7th root
        CustomRunStatistics stats = new CustomRunStatistics();
        stats.deepestFloor = 10;
        stats.enemiesSlain = 50;
        stats.noMobsKilled = false;
        stats.noDamageTaken = false;
        stats.gameWon = false;

        int vanillaScore = CustomRunScoring.calculateRunScore(vanilla, stats);
        int maxScore = CustomRunScoring.calculateRunScore(maximum, stats);
        assertTrue("Vanilla score should be positive", vanillaScore > 0);
        float ratio = (float) maxScore / vanillaScore;
        assertTrue("Score ratio should track direct multiplier (~" + maxMult + "), got " + ratio,
                Math.abs(ratio - maxMult) < 0.1f);
    }

    // ========================================================================
    // Achievement.CHAOS_CURIOUS
    // ========================================================================

    @Test
    public void testChaosCuriousAchievement() {
        CustomRunStatistics stats = new CustomRunStatistics();
        CustomRunConfig defaultConfig = new CustomRunConfig();

        assertFalse("CHAOS_CURIOUS must NOT unlock on default config",
                Achievement.CHAOS_CURIOUS.isEarned(stats, defaultConfig, 0f));

        CustomRunConfig randomized = new CustomRunConfig();
        randomized.randomization.randomEnemySpawns = true;
        assertTrue("CHAOS_CURIOUS must unlock when randomization is enabled",
                Achievement.CHAOS_CURIOUS.isEarned(stats, randomized, 0f));

        CustomRunConfig hungerChanged = new CustomRunConfig();
        hungerChanged.randomization.randomHunger = true;
        assertTrue("CHAOS_CURIOUS must unlock when random hunger is enabled",
                Achievement.CHAOS_CURIOUS.isEarned(stats, hungerChanged, 0f));
    }

    @Test
    public void testSeededPerFloorHungerAndLevelSize() {
        CustomRunConfig.RandomizationModifiers r = new CustomRunConfig.RandomizationModifiers();
        assertEquals(1.0f, MechanicalRandomizer.getRandomizedHungerRate(r, 12345L, 1), 0.0001f);
        assertEquals(1.0f, MechanicalRandomizer.getRandomizedLevelSize(r, 12345L, 1), 0.0001f);

        r.randomHunger = true;
        r.randomLevelSize = true;

        float h1a = MechanicalRandomizer.getRandomizedHungerRate(r, 12345L, 1);
        float h1b = MechanicalRandomizer.getRandomizedHungerRate(r, 12345L, 1);
        assertEquals("Hunger roll must be deterministic per (seed, depth)", h1a, h1b, 0.0001f);

        float s1a = MechanicalRandomizer.getRandomizedLevelSize(r, 12345L, 1);
        float s1b = MechanicalRandomizer.getRandomizedLevelSize(r, 12345L, 1);
        assertEquals("Level size roll must be deterministic per (seed, depth)", s1a, s1b, 0.0001f);

        boolean sawHungerVariance = false;
        boolean sawSizeVariance = false;
        for (int depth = 1; depth <= 25; depth++) {
            float h = MechanicalRandomizer.getRandomizedHungerRate(r, 12345L, depth);
            float s = MechanicalRandomizer.getRandomizedLevelSize(r, 12345L, depth);
            assertTrue("Randomized hunger must be in [0.5, 2.5], got " + h, h >= 0.5f && h <= 2.5f);
            assertTrue("Randomized level size must be in [0.6, 1.8], got " + s, s >= 0.6f && s <= 1.8f);
            if (Math.abs(h - h1a) > 0.05f) sawHungerVariance = true;
            if (Math.abs(s - s1a) > 0.05f) sawSizeVariance = true;
        }
        assertTrue("Hunger rate should vary across floors", sawHungerVariance);
        assertTrue("Level size should vary across floors", sawSizeVariance);
    }

    @Test
    public void testLegacyMigrationResetsZeroHunger() {
        // Legacy bundle with 0.0x hunger must migrate safely to randomHunger = false (normal 1.0x)
        Bundle zeroBundle = new Bundle();
        zeroBundle.put("randHunger", 0.0f);
        zeroBundle.put("randLevelSize", 1.0f);
        CustomRunConfig.RandomizationModifiers rZero = new CustomRunConfig.RandomizationModifiers();
        rZero.restoreFromBundle(zeroBundle);
        assertFalse(rZero.randomHunger);
        assertFalse(rZero.randomLevelSize);
        assertEquals(1.0f, rZero.randomHungerRate, 0.0001f);

        // Legacy bundle with non-default positive rates migrates to toggles enabled
        Bundle legacyBundle = new Bundle();
        legacyBundle.put("randHunger", 1.5f);
        legacyBundle.put("randLevelSize", 1.3f);
        CustomRunConfig.RandomizationModifiers rLegacy = new CustomRunConfig.RandomizationModifiers();
        rLegacy.restoreFromBundle(legacyBundle);
        assertTrue(rLegacy.randomHunger);
        assertTrue(rLegacy.randomLevelSize);

        // Legacy JSON draft with randomHungerRate = 0.0 migrates to randomHunger = false
        String legacyZeroJson = "{\"randomization\":{\"randomHungerRate\":0.0,\"randomLevelSizes\":1.4}}";
        CustomRunConfig parsedZero = CustomRunConfig.fromJson(legacyZeroJson);
        assertNotNull(parsedZero);
        assertFalse(parsedZero.randomization.randomHunger);
        assertTrue(parsedZero.randomization.randomLevelSize);
    }

    // ========================================================================
    // GamesInProgress Save-Slot Isolation
    // ========================================================================

    @Test
    public void testGamesInProgressRandomizerSlotIsolation() {
        for (int slot = 201; slot <= 205; slot++) {
            assertTrue("Slot " + slot + " must be randomizer slot",
                    GamesInProgress.isRandomizerSlot(slot));
        }

        int[] nonRandomizerSlots = { 1, 2, 3, 4, 5, 6, 101, 102, 103, 104, 105, 301, 302, 303, 304, 305 };
        for (int slot : nonRandomizerSlots) {
            assertFalse("Slot " + slot + " must NOT be randomizer slot",
                    GamesInProgress.isRandomizerSlot(slot));
        }

        Application prevApp = Gdx.app;
        Files prevFiles = Gdx.files;
        String randFolder;
        String normalFolder;
        String customFolder;
        String moddedFolder;
        try {
            Application mockApp = mock(Application.class);
            Preferences mockPrefs = mock(Preferences.class);
            when(mockApp.getPreferences(anyString())).thenReturn(mockPrefs);
            when(mockPrefs.getString(anyString(), anyString())).thenAnswer(inv -> inv.getArgument(1));
            Gdx.app = mockApp;

            File assetsDir = new File("src/main/assets");
            if (!assetsDir.exists()) {
                assetsDir = new File("core/src/main/assets");
            }
            final File baseAssets = assetsDir;
            Files mockFiles = mock(Files.class);
            when(mockFiles.internal(anyString())).thenAnswer(inv -> {
                String path = inv.getArgument(0);
                return new FileHandle(new File(baseAssets, path));
            });
            Gdx.files = mockFiles;

            randFolder = GamesInProgress.gameFolder(201);
            normalFolder = GamesInProgress.gameFolder(1);
            customFolder = GamesInProgress.gameFolder(101);
            moddedFolder = GamesInProgress.gameFolder(301);
        } finally {
            Gdx.app = prevApp;
            Gdx.files = prevFiles;
        }

        assertEquals("randomizer_game201", randFolder);
        assertEquals("game1", normalFolder);
        assertEquals("custom_game101", customFolder);
        assertEquals("modded_game301", moddedFolder);
        assertNotEquals(randFolder, normalFolder);
        assertNotEquals(randFolder, customFolder);
        assertNotEquals(randFolder, moddedFolder);
    }

    // ========================================================================
    // Helpers
    // ========================================================================

    private CustomRunConfig buildFullyPopulatedConfig(String seedText) {
        CustomRunConfig cfg = new CustomRunConfig();
        cfg.isCustomRun = true;
        cfg.isRandomizerRun = true;
        cfg.configSeed = 99887766L;

        CustomRunConfig.RandomizationModifiers r = cfg.randomization;
        r.randomHeroClass = true;
        r.randomStartingGear = true;
        r.preserveClassIdentity = false;
        r.randomTalentTree = true;
        r.randomHeroStats = true;
        r.randomHeroStatsIntensity = 3;
        r.randomFloorThemes = true;
        r.randomEnemySpawns = true;
        r.randomChampionEnemies = true;
        r.randomBossEncounters = true;
        r.randomTraps = true;
        r.randomLevelSize = true;
        r.randomDropTables = true;
        r.randomEnchantsGlyphs = true;
        r.shuffleConsumableEffects = true;
        r.shuffleArtifacts = true;
        r.shuffleRings = true;
        r.shuffleWeaponTypes = true;
        r.randomShopInventory = true;
        r.randomMusicTracks = true;
        r.randomHunger = true;
        r.randomSurpriseEvents = 3;
        r.lockSeed = true;
        r.customSeedText = seedText;
        return cfg;
    }

    private void assertConfigsEqual(CustomRunConfig expected, CustomRunConfig actual) {
        CustomRunConfig.RandomizationModifiers e = expected.randomization;
        CustomRunConfig.RandomizationModifiers a = actual.randomization;

        assertEquals(e.randomHeroClass, a.randomHeroClass);
        assertEquals(e.randomStartingGear, a.randomStartingGear);
        assertEquals(e.preserveClassIdentity, a.preserveClassIdentity);
        assertEquals(e.randomTalentTree, a.randomTalentTree);
        assertEquals(e.randomHeroStats, a.randomHeroStats);
        assertEquals(e.randomHeroStatsIntensity, a.randomHeroStatsIntensity);
        assertEquals(e.randomFloorThemes, a.randomFloorThemes);
        assertEquals(e.randomEnemySpawns, a.randomEnemySpawns);
        assertEquals(e.randomChampionEnemies, a.randomChampionEnemies);
        assertEquals(e.randomBossEncounters, a.randomBossEncounters);
        assertEquals(e.randomTraps, a.randomTraps);
        assertEquals(e.randomLevelSize, a.randomLevelSize);
        assertEquals(e.randomDropTables, a.randomDropTables);
        assertEquals(e.randomEnchantsGlyphs, a.randomEnchantsGlyphs);
        assertEquals(e.shuffleConsumableEffects, a.shuffleConsumableEffects);
        assertEquals(e.shuffleArtifacts, a.shuffleArtifacts);
        assertEquals(e.shuffleRings, a.shuffleRings);
        assertEquals(e.shuffleWeaponTypes, a.shuffleWeaponTypes);
        assertEquals(e.randomShopInventory, a.randomShopInventory);
        assertEquals(e.randomMusicTracks, a.randomMusicTracks);
        assertEquals(e.randomHunger, a.randomHunger);
        assertEquals(e.randomSurpriseEvents, a.randomSurpriseEvents);
        assertEquals(e.lockSeed, a.lockSeed);
        assertEquals(e.customSeedText, a.customSeedText);
    }
}
