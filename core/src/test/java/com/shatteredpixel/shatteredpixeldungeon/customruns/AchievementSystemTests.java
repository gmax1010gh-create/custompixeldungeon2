package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Headless unit test suite verifying the unified 56-achievement system,
 * CustomRunStatistics bundling & lifecycle hooks, chaos/modifier thresholds,
 * SPD v4.0.4/mode achievements, COMPLETIONIST 2-pass auto-unlock, progress
 * snapshots, notifications, mod hooks, and reward tiers.
 */
public class AchievementSystemTests {

    @Before
    public void setUp() {
        AchievementUnlock.resetAllForTesting();
    }

    @After
    public void tearDown() {
        AchievementUnlock.resetAllForTesting();
    }

    // ========================================================================
    // Catalog integrity & total points
    // ========================================================================

    @Test
    public void testCatalogIntegrityAndPoints() {
        Achievement[] all = Achievement.values();
        assertEquals("Expected 56 total achievements", 56, all.length);
        assertEquals(56, AchievementUnlock.getTotalCount());

        Set<String> seenIds = new HashSet<>();
        int totalPoints = 0;

        for (Achievement ach : all) {
            assertNotNull("Null achievement id", ach.id);
            assertFalse("Empty achievement id for " + ach.name(), ach.id.trim().isEmpty());
            assertTrue("Duplicate achievement id: " + ach.id, seenIds.add(ach.id));

            assertNotNull("Null displayName for " + ach.name(), ach.displayName);
            assertFalse("Empty displayName for " + ach.name(), ach.displayName.trim().isEmpty());

            assertNotNull("Null description for " + ach.name(), ach.description);
            assertFalse("Empty description for " + ach.name(), ach.description.trim().isEmpty());

            assertNotNull("Null category for " + ach.name(), ach.category);
            assertFalse("Empty category for " + ach.name(), ach.category.trim().isEmpty());

            assertTrue("Points must be positive for " + ach.name(), ach.getPoints() > 0);
            assertEquals(ach, Achievement.getById(ach.id));

            totalPoints += ach.getPoints();
        }

        assertEquals(56, seenIds.size());
        assertTrue("Total points (" + totalPoints + ") must be >= 2000 so Legendary (1800) is reachable",
                totalPoints >= 2000);
    }

    // ========================================================================
    // Zero false positives on a fresh/empty run
    // ========================================================================

    @Test
    public void testZeroFalsePositivesOnFreshRun() {
        CustomRunStatistics stats = new CustomRunStatistics();
        CustomRunConfig config = new CustomRunConfig();

        Achievement[] mustStayLocked = new Achievement[] {
                Achievement.PACIFIST,
                Achievement.HARDCORE,
                Achievement.SCHOLAR,
                Achievement.ASCETIC,
                Achievement.NO_UPGRADES,
                Achievement.STARVING,
                Achievement.FLAWLESS_VICTORY,
                Achievement.GLASS_CANNON,
                Achievement.MISER,
                Achievement.UNDYING,
                Achievement.ASCENSION,
                Achievement.CHAOS_CURIOUS,
                Achievement.COMPLETIONIST
        };

        for (Achievement ach : mustStayLocked) {
            assertFalse("False positive on fresh run for " + ach.name(),
                    ach.isEarned(stats, config, 0f));
            assertFalse("False positive via isUnlocked() on fresh run for " + ach.name(),
                    ach.isUnlocked(stats, config));
        }

        // checkAndUnlockLive on a fresh run should only unlock FIRST_CUSTOM_RUN
        List<Achievement> liveUnlocked = AchievementUnlock.checkAndUnlockLive(stats, config);
        assertEquals(1, liveUnlocked.size());
        assertEquals(Achievement.FIRST_CUSTOM_RUN, liveUnlocked.get(0));
    }

    // ========================================================================
    // Chaos thresholds match getChaosTierName()
    // ========================================================================

    @Test
    public void testChaosThresholdsMatchTierNames() {
        CustomRunStatistics stats = new CustomRunStatistics();
        stats.gameWon = true;

        // 0% -> NONE: none of MILD..MAXIMUM unlock
        CustomRunConfig cfgNone = new CustomRunConfig();
        assertEquals("NONE", cfgNone.randomization.getChaosTierName());
        assertFalse(Achievement.MILD_CHAOS.isEarned(stats, cfgNone, 0f));
        assertFalse(Achievement.MODERATE_CHAOS.isEarned(stats, cfgNone, 0f));
        assertFalse(Achievement.WILD_CHAOS.isEarned(stats, cfgNone, 0f));
        assertFalse(Achievement.MAXIMUM_CHAOS.isEarned(stats, cfgNone, 0f));

        // Explicit chaos percentage boundary checks (0, 1, 19, 20, 39, 40, 89, 90, 100)
        stats.chaosLevel = 0;
        stats.chaosPercentage = 0;
        assertFalse(Achievement.MILD_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 1;
        assertTrue(Achievement.MILD_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.MODERATE_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 19;
        assertTrue(Achievement.MILD_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.MODERATE_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 20;
        assertTrue(Achievement.MODERATE_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.WILD_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 39;
        assertTrue(Achievement.MODERATE_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.WILD_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 40;
        assertTrue(Achievement.WILD_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.MAXIMUM_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 89;
        assertTrue(Achievement.WILD_CHAOS.isEarned(stats, null, 0f));
        assertFalse(Achievement.MAXIMUM_CHAOS.isEarned(stats, null, 0f));

        stats.chaosPercentage = 90;
        assertTrue(Achievement.MAXIMUM_CHAOS.isEarned(stats, null, 0f));

        // Also verify against real config presets and getChaosTierName()
        stats.chaosPercentage = 0;
        CustomRunConfig mildCfg = CustomRunConfig.createRandomizerPreset("GENTLE");
        assertEquals("MILD", mildCfg.randomization.getChaosTierName());
        assertTrue(mildCfg.randomization.getChaosPercentage() >= 1);
        assertTrue(Achievement.MILD_CHAOS.isEarned(stats, mildCfg, 0f));

        CustomRunConfig modCfg = CustomRunConfig.createRandomizerPreset("BALANCED");
        int modPct = modCfg.randomization.getChaosPercentage();
        String modTier = modCfg.randomization.getChaosTierName();
        assertEquals(modPct >= 20, Achievement.MODERATE_CHAOS.isEarned(stats, modCfg, 0f));
        assertEquals(modPct >= 40, Achievement.WILD_CHAOS.isEarned(stats, modCfg, 0f));
        assertEquals(modTier.equals("MAXIMUM"), Achievement.MAXIMUM_CHAOS.isEarned(stats, modCfg, 0f));

        CustomRunConfig maxCfg = CustomRunConfig.createRandomizerPreset("MAXIMUM");
        assertEquals("MAXIMUM", maxCfg.randomization.getChaosTierName());
        assertTrue(maxCfg.randomization.getChaosPercentage() >= 90);
        assertTrue(Achievement.MAXIMUM_CHAOS.isEarned(stats, maxCfg, 0f));

        // Chaos achievements must require gameWon == true
        stats.gameWon = false;
        assertFalse(Achievement.MILD_CHAOS.isEarned(stats, maxCfg, 0f));
        assertFalse(Achievement.MAXIMUM_CHAOS.isEarned(stats, maxCfg, 0f));
    }

    // ========================================================================
    // Modifier counts combine activeCustomizerCount + randomization.getActiveCount()
    // ========================================================================

    @Test
    public void testModifierCountsCombineCustomizerAndRandomization() {
        CustomRunStatistics stats = new CustomRunStatistics();
        CustomRunConfig config = new CustomRunConfig();

        // 2 customizer + 2 randomization = 4 -> none unlocked
        stats.activeCustomizerCount = 2;
        config.randomization.randomEnemySpawns = true;
        config.randomization.randomTraps = true;
        assertEquals(2, config.randomization.getActiveCount());
        assertFalse(Achievement.MODIFIER_NOVICE.isEarned(stats, config, 0f));
        assertFalse(Achievement.MODIFIER_ADEPT.isEarned(stats, config, 0f));
        assertFalse(Achievement.MODIFIER_MASTER.isEarned(stats, config, 0f));

        // 3 customizer + 2 randomization = 5 -> NOVICE
        stats.activeCustomizerCount = 3;
        assertTrue(Achievement.MODIFIER_NOVICE.isEarned(stats, config, 0f));
        assertFalse(Achievement.MODIFIER_ADEPT.isEarned(stats, config, 0f));
        assertFalse(Achievement.MODIFIER_MASTER.isEarned(stats, config, 0f));

        // 6 customizer + 4 randomization = 10 -> ADEPT
        stats.activeCustomizerCount = 6;
        config.randomization.randomFloorThemes = true;
        config.randomization.randomShopInventory = true;
        assertEquals(4, config.randomization.getActiveCount());
        assertTrue(Achievement.MODIFIER_NOVICE.isEarned(stats, config, 0f));
        assertTrue(Achievement.MODIFIER_ADEPT.isEarned(stats, config, 0f));
        assertFalse(Achievement.MODIFIER_MASTER.isEarned(stats, config, 0f));

        // 11 customizer + 4 randomization = 15 -> MASTER
        stats.activeCustomizerCount = 11;
        assertTrue(Achievement.MODIFIER_NOVICE.isEarned(stats, config, 0f));
        assertTrue(Achievement.MODIFIER_ADEPT.isEarned(stats, config, 0f));
        assertTrue(Achievement.MODIFIER_MASTER.isEarned(stats, config, 0f));
    }

    // ========================================================================
    // 7 new SPD v4.0.4 / mode achievements
    // ========================================================================

    @Test
    public void testSevenNewV404Achievements() {
        CustomRunStatistics stats = new CustomRunStatistics();
        CustomRunConfig config = new CustomRunConfig();

        // 1. CLERIC_VICTORY
        stats.heroClassOrdinal = HeroClass.WARRIOR.ordinal();
        stats.gameWon = true;
        assertFalse(Achievement.CLERIC_VICTORY.isEarned(stats, config, 0f));
        stats.heroClassOrdinal = HeroClass.CLERIC.ordinal();
        stats.gameWon = false;
        assertFalse(Achievement.CLERIC_VICTORY.isEarned(stats, config, 0f));
        stats.gameWon = true;
        assertTrue(Achievement.CLERIC_VICTORY.isEarned(stats, config, 0f));

        // 2. VAULT_RAIDER
        assertFalse(Achievement.VAULT_RAIDER.isEarned(stats, config, 0f));
        stats.onVaultEntered();
        assertTrue(Achievement.VAULT_RAIDER.isEarned(stats, config, 0f));

        // 3. DAILY_CHAOS_WIN
        stats.gameWon = true;
        assertFalse(Achievement.DAILY_CHAOS_WIN.isEarned(stats, config, 0f));
        CustomRunConfig dailyCfg = CustomRunConfig.createRandomizerPreset("DAILY_CHAOS");
        assertTrue(dailyCfg.isDailyChaosPreset);
        assertTrue(Achievement.DAILY_CHAOS_WIN.isEarned(stats, dailyCfg, 0f));
        stats.isDailyChaos = true;
        assertTrue(Achievement.DAILY_CHAOS_WIN.isEarned(stats, config, 0f));
        stats.gameWon = false;
        assertFalse(Achievement.DAILY_CHAOS_WIN.isEarned(stats, dailyCfg, 0f));

        // 4. CHALLENGE_CONQUEROR
        stats.gameWon = true;
        stats.activeChallengesCount = 2;
        assertFalse(Achievement.CHALLENGE_CONQUEROR.isEarned(stats, config, 0f));
        stats.activeChallengesCount = 3;
        assertTrue(Achievement.CHALLENGE_CONQUEROR.isEarned(stats, config, 0f));
        stats.gameWon = false;
        assertFalse(Achievement.CHALLENGE_CONQUEROR.isEarned(stats, config, 0f));

        // 5. TRAP_MASTER
        stats.deepestFloor = 10;
        config.randomization.randomTraps = false;
        assertFalse(Achievement.TRAP_MASTER.isEarned(stats, config, 0f));
        config.randomization.randomTraps = true;
        stats.deepestFloor = 9;
        assertFalse(Achievement.TRAP_MASTER.isEarned(stats, config, 0f));
        stats.deepestFloor = 10;
        assertTrue(Achievement.TRAP_MASTER.isEarned(stats, config, 0f));

        // 6. BLACK_MARKET_BARGAIN
        stats.shopItemsBought = 5;
        config.randomization.randomShopInventory = false;
        assertFalse(Achievement.BLACK_MARKET_BARGAIN.isEarned(stats, config, 0f));
        config.randomization.randomShopInventory = true;
        stats.shopItemsBought = 4;
        assertFalse(Achievement.BLACK_MARKET_BARGAIN.isEarned(stats, config, 0f));
        stats.shopItemsBought = 5;
        assertTrue(Achievement.BLACK_MARKET_BARGAIN.isEarned(stats, config, 0f));

        // 7. CHAMPION_SLAYER
        stats.championsSlain = 9;
        assertFalse(Achievement.CHAMPION_SLAYER.isEarned(stats, config, 0f));
        stats.championsSlain = 10;
        assertTrue(Achievement.CHAMPION_SLAYER.isEarned(stats, config, 0f));
    }

    // ========================================================================
    // COMPLETIONIST 2-pass auto-unlock
    // ========================================================================

    @Test
    public void testCompletionistTwoPassAutoUnlock() {
        // Unlock 54 of the 55 non-COMPLETIONIST achievements (leaving only VAULT_RAIDER)
        for (Achievement ach : Achievement.values()) {
            if (ach != Achievement.COMPLETIONIST && ach != Achievement.VAULT_RAIDER) {
                assertTrue("Should unlock " + ach.name(), AchievementUnlock.unlock(ach));
            }
        }

        assertEquals(54, AchievementUnlock.getUnlockedCountExcludingCompletionist());
        assertFalse(AchievementUnlock.isUnlocked(Achievement.VAULT_RAIDER));
        assertFalse(AchievementUnlock.isUnlocked(Achievement.COMPLETIONIST));

        // Trigger the 55th achievement (VAULT_RAIDER) via checkAndUnlockAll
        CustomRunStatistics stats = new CustomRunStatistics();
        stats.onVaultEntered();
        CustomRunConfig config = new CustomRunConfig();

        List<Achievement> newly = AchievementUnlock.checkAndUnlockAll(stats, config, 0f);
        assertTrue("Expected VAULT_RAIDER to unlock", newly.contains(Achievement.VAULT_RAIDER));
        assertTrue("Expected COMPLETIONIST to auto-unlock in pass 2",
                newly.contains(Achievement.COMPLETIONIST));
        assertTrue(AchievementUnlock.isUnlocked(Achievement.VAULT_RAIDER));
        assertTrue(AchievementUnlock.isUnlocked(Achievement.COMPLETIONIST));
        assertEquals(56, AchievementUnlock.getUnlockedCount());
        assertEquals(100, AchievementUnlock.getCompletionPercentage());
        assertTrue(AchievementUnlock.getTotalAchievementPoints() >= 1800);
        assertEquals("Legendary", AchievementUnlock.getRewardTier());
    }

    // ========================================================================
    // Progress snapshots, notifications, mod hooks, and reward tiers
    // ========================================================================

    @Test
    public void testProgressNotificationsModHooksAndRewardTiers() {
        // Fresh state -> Novice
        assertEquals("Novice", AchievementUnlock.getRewardTier());
        assertNull(AchievementUnlock.pollPendingNotification());

        // Progress snapshot for locked cumulative achievement
        CustomRunStatistics stats = new CustomRunStatistics();
        stats.championsSlain = 4;
        Achievement.Progress pLocked = AchievementUnlock.getProgress(Achievement.CHAMPION_SLAYER, stats, null);
        assertFalse(pLocked.unlocked);
        assertEquals(4, pLocked.current);
        assertEquals(10, pLocked.target);
        assertEquals(0.4f, pLocked.fraction(), 0.0001f);

        // Progress snapshot after clamping
        stats.championsSlain = 25;
        Achievement.Progress pClamped = AchievementUnlock.getProgress(Achievement.CHAMPION_SLAYER, stats, null);
        assertEquals(10, pClamped.current);
        assertEquals(1.0f, pClamped.fraction(), 0.0001f);

        // Mod hooks trigger mod achievements and enqueue notifications
        AchievementUnlock.onModInstalled(1);
        assertTrue(AchievementUnlock.isUnlocked(Achievement.FIRST_MOD));
        assertFalse(AchievementUnlock.isUnlocked(Achievement.MOD_COLLECTOR));
        assertEquals(Achievement.FIRST_MOD, AchievementUnlock.pollPendingNotification());
        assertNull(AchievementUnlock.pollPendingNotification());

        AchievementUnlock.onModInstalled(5);
        assertTrue(AchievementUnlock.isUnlocked(Achievement.MOD_COLLECTOR));
        assertFalse(AchievementUnlock.isUnlocked(Achievement.MOD_ENTHUSIAST));
        assertEquals(Achievement.MOD_COLLECTOR, AchievementUnlock.pollPendingNotification());

        AchievementUnlock.onModInstalled(10);
        assertTrue(AchievementUnlock.isUnlocked(Achievement.MOD_ENTHUSIAST));
        assertEquals(Achievement.MOD_ENTHUSIAST, AchievementUnlock.pollPendingNotification());

        AchievementUnlock.onModCreated();
        assertTrue(AchievementUnlock.isUnlocked(Achievement.MOD_CREATOR));
        assertEquals(Achievement.MOD_CREATOR, AchievementUnlock.pollPendingNotification());

        AchievementUnlock.onModExportedOrShared();
        assertTrue(AchievementUnlock.isUnlocked(Achievement.MOD_PUBLISHER));
        assertEquals(Achievement.MOD_PUBLISHER, AchievementUnlock.pollPendingNotification());

        // Unlocked progress reports full target and unlocked == true
        Achievement.Progress pUnlocked = AchievementUnlock.getProgress(Achievement.FIRST_MOD, stats, null);
        assertTrue(pUnlocked.unlocked);
        assertEquals(pUnlocked.target, pUnlocked.current);
        assertEquals(1.0f, pUnlocked.fraction(), 0.0001f);
        assertTrue(pUnlocked.unlockedAtMs > 0L);

        // Unlock enough points to verify Legendary tier at >= 1800 pts
        for (Achievement ach : Achievement.values()) {
            if (AchievementUnlock.getTotalAchievementPoints() >= 1800) {
                break;
            }
            AchievementUnlock.unlock(ach);
        }
        assertTrue(AchievementUnlock.getTotalAchievementPoints() >= 1800);
        assertEquals("Legendary", AchievementUnlock.getRewardTier());
    }

    // ========================================================================
    // CustomRunStatistics bundle round-trip + HP comeback + fast boss kill
    // ========================================================================

    @Test
    public void testCustomRunStatisticsBundleRoundTrip() {
        CustomRunStatistics src = new CustomRunStatistics();
        src.surpriseEventsSurvived = 12;
        src.directKills = 37;
        src.fastestBossKill = 7;
        src.floorsFullyExplored = 6;
        src.comebacksFromLowHealth = 2;
        src.nearDeathExperiences = 5;
        src.ankhUsed = true;
        src.vaultReached = true;
        src.championsSlain = 11;
        src.shopItemsBought = 8;
        src.activeChallengesCount = 4;
        src.activeCustomizerCount = 9;
        src.heroClassOrdinal = HeroClass.CLERIC.ordinal();
        src.isDailyChaos = true;
        src.newlyUnlockedAchievementIds.add(Achievement.VAULT_RAIDER.id);
        src.newlyUnlockedAchievementIds.add(Achievement.CLERIC_VICTORY.id);

        Bundle bundle = new Bundle();
        src.storeInBundle(bundle);

        CustomRunStatistics dst = new CustomRunStatistics();
        dst.restoreFromBundle(bundle);

        assertEquals(12, dst.surpriseEventsSurvived);
        assertEquals(37, dst.directKills);
        assertEquals(7, dst.fastestBossKill);
        assertEquals(6, dst.floorsFullyExplored);
        assertEquals(2, dst.comebacksFromLowHealth);
        assertEquals(5, dst.nearDeathExperiences);
        assertTrue(dst.ankhUsed);
        assertTrue(dst.vaultReached);
        assertEquals(11, dst.championsSlain);
        assertEquals(8, dst.shopItemsBought);
        assertEquals(4, dst.activeChallengesCount);
        assertEquals(9, dst.activeCustomizerCount);
        assertEquals(HeroClass.CLERIC.ordinal(), dst.heroClassOrdinal);
        assertTrue(dst.isDailyChaos);
        assertEquals(2, dst.newlyUnlockedAchievementIds.size());
        assertEquals(Achievement.VAULT_RAIDER.id, dst.newlyUnlockedAchievementIds.get(0));
        assertEquals(Achievement.CLERIC_VICTORY.id, dst.newlyUnlockedAchievementIds.get(1));
    }

    @Test
    public void testHeroHpChangedAndBossFastKillTracking() {
        CustomRunStatistics stats = new CustomRunStatistics();

        // Near-death experience (< 10% HP) -> triggers once while staying low
        stats.onHeroHpChanged(9, 100);
        assertEquals(1, stats.nearDeathExperiences);
        assertEquals(0, stats.comebacksFromLowHealth);

        stats.onHeroHpChanged(5, 100);
        assertEquals(1, stats.nearDeathExperiences);

        // Partial heal does not trigger comeback
        stats.onHeroHpChanged(99, 100);
        assertEquals(0, stats.comebacksFromLowHealth);

        // Full heal completes comeback
        stats.onHeroHpChanged(100, 100);
        assertEquals(1, stats.comebacksFromLowHealth);

        // Subsequent drop triggers a second near-death experience
        stats.onHeroHpChanged(1, 100);
        assertEquals(2, stats.nearDeathExperiences);
        assertEquals(1, stats.comebacksFromLowHealth);

        // Fast boss kill tracking: start at turn 50, kill at turn 58 -> 8 turns
        stats.turnsTaken = 50;
        stats.onBossFightStarted();
        stats.turnsTaken = 58;
        stats.onMobKilled(true, true, false);
        assertEquals(1, stats.bossesDefeated);
        assertEquals(1, stats.directKills);
        assertEquals(8, stats.fastestBossKill);
        assertTrue(Achievement.EXECUTIONER.isEarned(stats, null, 0f));

        // Slower second boss kill (15 turns) must not overwrite fastestBossKill (8)
        stats.turnsTaken = 100;
        stats.onBossFightStarted();
        stats.turnsTaken = 115;
        stats.onMobKilled(true, true, false);
        assertEquals(2, stats.bossesDefeated);
        assertEquals(8, stats.fastestBossKill);
    }
}
