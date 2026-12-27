package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.badlogic.gdx.Preferences;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedEntry;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedFinder;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedTrackerStore;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameSettings;
import com.watabou.utils.Random;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Headless unit test suite verifying SeedEntry, SeedTrackerStore, and SeedFinder.
 */
public class SeedToolsTests {

    private Map<String, String> stringStore;
    private Preferences mockPrefs;

    @Before
    public void setUp() {
        stringStore = new HashMap<>();
        mockPrefs = mock(Preferences.class);
        when(mockPrefs.getString(anyString(), anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            String def = inv.getArgument(1);
            return stringStore.containsKey(key) ? stringStore.get(key) : def;
        });
        when(mockPrefs.putString(anyString(), anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            String val = inv.getArgument(1);
            stringStore.put(key, val);
            return mockPrefs;
        });
        GameSettings.set(mockPrefs);
    }

    @After
    public void tearDown() {
        GameSettings.set(null);
        Random.resetGenerators();
    }

    // ========================================================================
    // SeedEntry
    // ========================================================================

    @Test
    public void testSeedEntryNormalizationAndHelpers() {
        SeedEntry entry = new SeedEntry();
        entry.seed = -5L;
        entry.name = null;
        entry.notes = "  early ring  ";
        entry.mode = "RAND";
        entry.shareCode = null;
        entry.tags = Arrays.asList(" Speedrun ", "speedrun", "", null, "Ring");
        entry.attempts = 0;
        entry.bestDepth = -3;
        entry.bestScore = -100;
        entry.wins = 2;
        entry.createdAt = 0L;
        entry.lastPlayedAt = -10L;

        entry.normalize();

        assertEquals(DungeonSeed.TOTAL_SEEDS - 5L, entry.seed);
        assertEquals(DungeonSeed.convertToCode(entry.seed), entry.seedCode);
        assertEquals(SeedEntry.MODE_RANDOMIZER, entry.mode);
        assertEquals(entry.seedCode + "|randomizer", entry.id);
        assertEquals("", entry.name);
        assertEquals("early ring", entry.notes);
        assertEquals("", entry.shareCode);
        assertEquals(entry.seedCode, entry.getDisplayName());
        assertEquals(Arrays.asList("Speedrun", "Ring"), entry.tags);
        assertEquals("Speedrun, Ring", entry.getTagsCsv());
        assertEquals(0, entry.bestDepth);
        assertEquals(0, entry.bestScore);
        assertEquals(2, entry.wins);
        assertEquals(2, entry.attempts);
        assertTrue(entry.createdAt > 0L);
        assertEquals(0L, entry.lastPlayedAt);

        entry.name = "My Great Seed";
        assertEquals("My Great Seed", entry.getDisplayName());

        entry.setTagsCsv("alpha, beta, ALPHA , , gamma");
        assertEquals(Arrays.asList("alpha", "beta", "gamma"), entry.tags);

        assertTrue(entry.matchesMode("all"));
        assertTrue(entry.matchesMode(""));
        assertTrue(entry.matchesMode("randomizer"));
        assertFalse(entry.matchesMode("custom"));
        entry.mode = SeedEntry.MODE_BOTH;
        entry.normalize();
        assertTrue(entry.matchesMode("custom"));
        assertTrue(entry.matchesMode("randomizer"));
    }

    @Test
    public void testSeedEntryStatProgression() {
        long seed = DungeonSeed.convertFromText("ABC-DEF-GHI");
        SeedEntry entry = new SeedEntry(seed, "Runner", "", SeedEntry.MODE_CUSTOM);
        assertEquals(0, entry.attempts);
        assertEquals(0, entry.bestDepth);
        assertEquals(0, entry.bestScore);
        assertEquals(0, entry.wins);

        entry.recordRunStart(1000L);
        assertEquals(1, entry.attempts);
        assertEquals(1000L, entry.lastPlayedAt);

        entry.recordDepth(4, 1500L);
        entry.recordDepth(2, 1600L); // should not regress bestDepth
        assertEquals(4, entry.bestDepth);

        entry.recordRunEnd(6, 1234, false, 2000L);
        assertEquals(1, entry.attempts);
        assertEquals(6, entry.bestDepth);
        assertEquals(1234, entry.bestScore);
        assertEquals(0, entry.wins);

        entry.recordRunStart(3000L);
        entry.recordRunEnd(26, 9876, true, 4000L);
        assertEquals(2, entry.attempts);
        assertEquals(26, entry.bestDepth);
        assertEquals(9876, entry.bestScore);
        assertEquals(1, entry.wins);
    }

    // ========================================================================
    // SeedTrackerStore
    // ========================================================================

    @Test
    public void testSeedTrackerStoreCrudDedupeAndFavorite() {
        long seedA = 123456L;
        long seedB = 789012L;

        SeedEntry a = SeedTrackerStore.addOrUpdate(seedA, "First", "nice wand",
                SeedEntry.MODE_CUSTOM, "", Arrays.asList("wand", "fun"));
        assertNotNull(a);

        // Adding same seed + mode again should deduplicate and merge metadata
        SeedEntry a2 = new SeedEntry(seedA, "First Updated", "", SeedEntry.MODE_CUSTOM);
        a2.attempts = 3;
        a2.bestDepth = 12;
        SeedTrackerStore.addOrUpdate(a2);

        List<SeedEntry> all = SeedTrackerStore.loadAll();
        assertEquals(1, all.size());
        assertEquals("First Updated", all.get(0).name);
        assertEquals("nice wand", all.get(0).notes);
        assertEquals(3, all.get(0).attempts);
        assertEquals(12, all.get(0).bestDepth);

        // Same seed in different mode should remain distinct
        SeedEntry aRand = SeedTrackerStore.addOrUpdate(seedA, "First Rand", "chaos",
                SeedEntry.MODE_RANDOMIZER, "RND1:abc", Collections.singletonList("chaos"));
        assertNotNull(aRand);
        assertEquals(2, SeedTrackerStore.loadAll().size());

        // Add seed B and favorite it so it sorts to the top
        SeedEntry b = SeedTrackerStore.addOrUpdate(seedB, "Fav Seed", "ring of haste",
                SeedEntry.MODE_BOTH, "", Collections.singletonList("haste"));
        assertNotNull(b);
        assertTrue(SeedTrackerStore.toggleFavorite(b.id));
        assertTrue(SeedTrackerStore.findById(b.id).favorite);
        assertEquals(b.id, SeedTrackerStore.loadAll().get(0).id);

        // Filter tests
        assertEquals(1, SeedTrackerStore.filter("all", true, "").size());
        assertEquals(2, SeedTrackerStore.filter("custom", false, "").size());     // custom + both
        assertEquals(2, SeedTrackerStore.filter("randomizer", false, "").size()); // randomizer + both
        assertEquals(1, SeedTrackerStore.filter("all", false, "haste").size());
        assertEquals(1, SeedTrackerStore.filter("all", false, b.seedCode.replace("-", "")).size());
        assertEquals(2, SeedTrackerStore.filter("all", false, a.seedCode).size());

        // Update by ID
        SeedEntry edited = a.copy();
        edited.name = "Renamed";
        edited.notes = "edited notes";
        SeedEntry updated = SeedTrackerStore.updateById(a.id, edited);
        assertNotNull(updated);
        assertEquals("Renamed", updated.name);
        assertEquals(3, updated.attempts);

        // Remove by seed + mode
        assertTrue(SeedTrackerStore.remove(seedA, SeedEntry.MODE_CUSTOM));
        assertNull(SeedTrackerStore.findBySeed(seedA, SeedEntry.MODE_CUSTOM));
        assertNotNull(SeedTrackerStore.findBySeed(seedA, SeedEntry.MODE_RANDOMIZER));
        assertEquals(2, SeedTrackerStore.loadAll().size());

        // Clear all
        SeedTrackerStore.clearAll();
        assertTrue(SeedTrackerStore.loadAll().isEmpty());
    }

    @Test
    public void testSeedTrackerStoreRunHooksAndDailySkip() {
        long seed = 424242L;
        SeedTrackerStore.recordRunStart(seed, SeedEntry.MODE_CUSTOM);
        SeedTrackerStore.recordDepth(seed, SeedEntry.MODE_CUSTOM, 5);
        SeedTrackerStore.recordRunEnd(seed, SeedEntry.MODE_CUSTOM, 14, 5500, true);

        SeedEntry tracked = SeedTrackerStore.findBySeed(seed, SeedEntry.MODE_CUSTOM);
        assertNotNull(tracked);
        assertEquals(1, tracked.attempts);
        assertEquals(5, Math.min(5, tracked.bestDepth));
        assertEquals(14, tracked.bestDepth);
        assertEquals(5500, tracked.bestScore);
        assertEquals(1, tracked.wins);

        // Daily / out-of-range seeds must be ignored cleanly
        SeedTrackerStore.recordRunStart(DungeonSeed.TOTAL_SEEDS + 12345L, SeedEntry.MODE_CUSTOM);
        SeedTrackerStore.recordRunEnd(-10L, SeedEntry.MODE_CUSTOM, 10, 999, true);
        assertEquals(1, SeedTrackerStore.loadAll().size());
    }

    @Test
    public void testSeedTrackerStoreCorruptedJsonAndExceptionResilience() {
        String[] badPayloads = { "", "   ", "null", "{not valid json", "123", "[null, {}]" };
        for (String payload : badPayloads) {
            stringStore.put(SeedTrackerStore.KEY_SEED_TRACKER, payload);
            List<SeedEntry> loaded = SeedTrackerStore.loadAll();
            assertNotNull("loadAll must never return null for payload: " + payload, loaded);
        }

        // Simulate preferences throwing runtime exceptions — store hooks must never crash
        when(mockPrefs.getString(anyString(), anyString())).thenThrow(new RuntimeException("disk error"));
        when(mockPrefs.putString(anyString(), anyString())).thenThrow(new RuntimeException("disk error"));

        assertTrue(SeedTrackerStore.loadAll().isEmpty());
        assertFalse(SeedTrackerStore.saveAll(Collections.singletonList(new SeedEntry(1L, "custom"))));
        SeedTrackerStore.recordRunStart(1L, "custom");
        SeedTrackerStore.recordDepth(1L, "custom", 3);
        SeedTrackerStore.recordRunEnd(1L, "custom", 3, 100, false);
    }

    // ========================================================================
    // SeedFinder
    // ========================================================================

    @Test
    public void testSeedFinderDeterminismAndNoGlobalRngMutation() {
        SeedFinder.Criteria criteria = new SeedFinder.Criteria();
        criteria.mode = SeedEntry.MODE_CUSTOM;
        criteria.maxDepth = 5;
        criteria.maxAttempts = 80;
        criteria.maxResults = 5;
        criteria.startSeed = 10000L;

        // Verify SPD's global Random stack produces the exact same sequence around SeedFinder.find()
        Random.pushGenerator(999999L);
        long expected1 = Random.Long();
        long expected2 = Random.Long();
        Random.popGenerator();

        Random.pushGenerator(999999L);
        long actual1 = Random.Long();
        List<SeedFinder.SeedMatch> run1 = SeedFinder.find(criteria);
        long actual2 = Random.Long();
        Random.popGenerator();

        List<SeedFinder.SeedMatch> run2 = SeedFinder.find(criteria);

        assertEquals("Global RNG stack must not be mutated (1)", expected1, actual1);
        assertEquals("Global RNG stack must not be mutated (2)", expected2, actual2);

        assertEquals(5, run1.size());
        assertEquals(run1.size(), run2.size());
        for (int i = 0; i < run1.size(); i++) {
            assertEquals(run1.get(i).seed, run2.get(i).seed);
            assertEquals(run1.get(i).seedCode, run2.get(i).seedCode);
            assertEquals(run1.get(i).score, run2.get(i).score);
            assertEquals(run1.get(i).summary, run2.get(i).summary);
            assertEquals(run1.get(i).highlights, run2.get(i).highlights);
            assertEquals(run1.get(i).floorFeelings, run2.get(i).floorFeelings);
            assertEquals(run1.get(i).earlyDrops, run2.get(i).earlyDrops);
            assertEquals(run1.get(i).potionColors, run2.get(i).potionColors);
            assertEquals(run1.get(i).scrollRunes, run2.get(i).scrollRunes);
            assertEquals(run1.get(i).ringGems, run2.get(i).ringGems);
        }
    }

    @Test
    public void testSeedFinderMatchesRealSpdItemLabels() {
        long testSeed = 5432109L;
        SeedFinder.Criteria c = new SeedFinder.Criteria();
        c.maxDepth = 5;

        SeedFinder.SeedMatch match = SeedFinder.evaluateSeed(testSeed, c);
        assertNotNull(match);
        assertEquals(DungeonSeed.convertToCode(testSeed), match.seedCode);

        Bundle scrollBundle = new Bundle();
        Bundle potionBundle = new Bundle();
        Bundle ringBundle = new Bundle();
        try {
            Random.pushGenerator(testSeed + 1L);
            Scroll.initLabels();
            Potion.initColors();
            Ring.initGems();
            Random.popGenerator();

            Scroll.save(scrollBundle);
            Potion.save(potionBundle);
            Ring.save(ringBundle);
        } finally {
            Scroll.clearLabels();
            Potion.clearColors();
            Ring.clearGems();
        }

        assertEquals(scrollBundle.getString("ScrollOfUpgrade_label"),
                match.scrollRunes.get("Scroll of Upgrade"));
        assertEquals(scrollBundle.getString("ScrollOfIdentify_label"),
                match.scrollRunes.get("Scroll of Identify"));
        assertEquals(potionBundle.getString("PotionOfHealing_label"),
                match.potionColors.get("Potion of Healing"));
        assertEquals(potionBundle.getString("PotionOfStrength_label"),
                match.potionColors.get("Potion of Strength"));
        assertEquals(ringBundle.getString("RingOfHaste_label"),
                match.ringGems.get("Ring of Haste"));
        assertEquals(ringBundle.getString("RingOfWealth_label"),
                match.ringGems.get("Ring of Wealth"));
    }

    @Test
    public void testSeedFinderRealisticFilters() {
        // Specific ring search should find real matches containing "Ring of Haste"
        SeedFinder.Criteria ringCriteria = new SeedFinder.Criteria();
        ringCriteria.startSeed = 5000L;
        ringCriteria.maxAttempts = 400;
        ringCriteria.maxResults = 5;
        ringCriteria.itemKeyword = "Ring of Haste";

        List<SeedFinder.SeedMatch> ringMatches = SeedFinder.find(ringCriteria);
        assertFalse("Should find at least one Ring of Haste seed in 400 attempts", ringMatches.isEmpty());
        for (SeedFinder.SeedMatch m : ringMatches) {
            boolean found = false;
            for (String drop : m.earlyDrops) {
                if (drop.contains("Ring of Haste")) {
                    found = true;
                    break;
                }
            }
            assertTrue("Match must actually contain Ring of Haste in earlyDrops: " + m.earlyDrops, found);
        }

        // Feeling filter should only return seeds with that exact feeling
        SeedFinder.Criteria feelingCriteria = new SeedFinder.Criteria();
        feelingCriteria.startSeed = 100L;
        feelingCriteria.maxDepth = 5;
        feelingCriteria.maxAttempts = 200;
        feelingCriteria.maxResults = 5;
        feelingCriteria.feelingFilter = Level.Feeling.GRASS.name();

        List<SeedFinder.SeedMatch> grassMatches = SeedFinder.find(feelingCriteria);
        assertFalse("Should find GRASS feeling seeds", grassMatches.isEmpty());
        for (SeedFinder.SeedMatch m : grassMatches) {
            assertTrue("Match must contain GRASS feeling: " + m.floorFeelings,
                    m.floorFeelings.contains(Level.Feeling.GRASS.name()));
        }

        // Label color filter should match potion color
        SeedFinder.Criteria labelCriteria = new SeedFinder.Criteria();
        labelCriteria.startSeed = 200L;
        labelCriteria.maxAttempts = 150;
        labelCriteria.maxResults = 5;
        labelCriteria.itemKeyword = "crimson";
        assertFalse("Should find crimson label seeds", SeedFinder.find(labelCriteria).isEmpty());
    }

    @Test
    public void testSeedFinderRandomizerCriteria() {
        CustomRunConfig cfg = new CustomRunConfig();
        cfg.isCustomRun = true;
        cfg.isRandomizerRun = true;
        cfg.randomization.randomHunger = true;
        cfg.randomization.randomLevelSize = true;

        SeedFinder.Criteria criteria = new SeedFinder.Criteria();
        criteria.mode = SeedEntry.MODE_RANDOMIZER;
        criteria.config = cfg;
        criteria.maxDepth = 5;
        criteria.startSeed = 77777L;
        criteria.maxAttempts = 400;
        criteria.maxResults = 5;
        criteria.minHungerRate = 0.8f;
        criteria.maxHungerRate = 1.4f;
        criteria.minLevelSize = 0.9f;
        criteria.maxLevelSize = 1.4f;

        List<SeedFinder.SeedMatch> matches = SeedFinder.find(criteria);
        assertFalse("Should find Randomizer seeds inside requested hunger/size bounds", matches.isEmpty());

        for (SeedFinder.SeedMatch m : matches) {
            float hungerSum = 0f;
            float sizeSum = 0f;
            for (int d = 1; d <= 5; d++) {
                hungerSum += MechanicalRandomizer.getRandomizedHungerRate(cfg.randomization, m.seed, d);
                sizeSum += MechanicalRandomizer.getRandomizedLevelSize(cfg.randomization, m.seed, d);
            }
            float realAvgHunger = Math.round((hungerSum / 5f) * 100f) / 100f;
            float realAvgSize = Math.round((sizeSum / 5f) * 100f) / 100f;

            assertEquals(realAvgHunger, m.avgHungerRate, 0.001f);
            assertEquals(realAvgSize, m.avgLevelSize, 0.001f);
            assertTrue("Hunger avg out of range: " + realAvgHunger,
                    realAvgHunger >= 0.8f - 0.001f && realAvgHunger <= 1.4f + 0.001f);
            assertTrue("Level size avg out of range: " + realAvgSize,
                    realAvgSize >= 0.9f - 0.001f && realAvgSize <= 1.4f + 0.001f);
        }
    }

    @Test
    public void testSeedFinderCancellationAndAsync() throws Exception {
        SeedFinder.Criteria criteria = new SeedFinder.Criteria();
        criteria.startSeed = 1L;
        criteria.maxAttempts = 200;
        criteria.maxResults = 5;

        // Pre-cancelled synchronous scan stops immediately
        AtomicBoolean cancelled = new AtomicBoolean(true);
        AtomicInteger progressCalls = new AtomicInteger(0);
        List<SeedFinder.SeedMatch> empty = SeedFinder.find(criteria,
                (tested, total, found) -> progressCalls.incrementAndGet(), cancelled);
        assertTrue(empty.isEmpty());
        assertEquals(0, progressCalls.get());

        // Async scan completes cleanly and fires callback
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<List<SeedFinder.SeedMatch>> asyncMatches = new AtomicReference<>(new ArrayList<>());
        AtomicBoolean wasCancelled = new AtomicBoolean(true);

        SeedFinder.SearchHandle handle = SeedFinder.startAsync(criteria,
                (tested, total, found) -> {},
                (matches, tested, isCancelled) -> {
                    asyncMatches.set(matches);
                    wasCancelled.set(isCancelled);
                    latch.countDown();
                });

        assertTrue("Async search should complete within 5s", latch.await(5, TimeUnit.SECONDS));
        handle.join(1000);
        assertFalse(handle.isRunning());
        assertFalse(wasCancelled.get());
        assertEquals(5, asyncMatches.get().size());
    }
}
