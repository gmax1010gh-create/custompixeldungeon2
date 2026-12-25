/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;
import com.watabou.utils.FileUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Unified persistent achievement tracker across Custom, Randomizer, and Modded runs.
 * Stores all unlocks, timestamps, mode tags, and lifetime counters in a single
 * "achievements.dat" file, with automatic one-time union migration from legacy
 * "custom_achievements.dat" and "randomizer_achievements.dat".
 */
public class AchievementUnlock implements Bundlable {

	private static final String ACHIEVEMENTS_FILE = "achievements.dat";
	private static final String LEGACY_CUSTOM_FILE = "custom_achievements.dat";
	private static final String LEGACY_RANDOMIZER_FILE = "randomizer_achievements.dat";

	private static boolean loaded = false;
	private static boolean migratedLegacy = false;
	private static boolean needsSave = false;

	// Unified persistent unlock state
	private static final Set<String> unlockedIds = new HashSet<>();
	private static final Map<String, Long> unlockedTimestamps = new HashMap<>();
	private static final Map<String, String> unlockedModes = new HashMap<>();
	private static int totalAchievementPoints = 0;

	// Persistent lifetime counters
	private static int totalCustomRuns = 0;
	private static int totalRandomizedRuns = 0;
	private static int totalModdedRuns = 0;
	private static int classesWonMask = 0;
	private static int totalSecretsFound = 0;
	private static int totalChestsOpened = 0;
	private static int totalMobsKilled = 0;
	private static int modsEverInstalled = 0;
	private static int maxModsInstalled = 0;
	private static int modsCreated = 0;
	private static int modsExported = 0;
	private static int totalSurpriseEvents = 0;

	// Thread-safe FIFO notification queue for in-run banners/toasts
	private static final ArrayDeque<Achievement> pendingNotifications = new ArrayDeque<>();

	// Per-run achievements earned this session (instance data bundled with run save)
	private Set<String> achievementsEarnedThisRun = new HashSet<>();

	private static final Achievement[] MOD_ACHIEVEMENTS = new Achievement[] {
			Achievement.FIRST_MOD,
			Achievement.MOD_COLLECTOR,
			Achievement.MOD_ENTHUSIAST,
			Achievement.MOD_CREATOR,
			Achievement.MOD_PUBLISHER
	};

	private static void ensureLoaded() {
		if (!loaded) {
			load();
		}
	}

	private static void clearMemoryState() {
		unlockedIds.clear();
		unlockedTimestamps.clear();
		unlockedModes.clear();
		totalAchievementPoints = 0;
		totalCustomRuns = 0;
		totalRandomizedRuns = 0;
		totalModdedRuns = 0;
		classesWonMask = 0;
		totalSecretsFound = 0;
		totalChestsOpened = 0;
		totalMobsKilled = 0;
		modsEverInstalled = 0;
		maxModsInstalled = 0;
		modsCreated = 0;
		modsExported = 0;
		totalSurpriseEvents = 0;
		pendingNotifications.clear();
		migratedLegacy = false;
		needsSave = false;
	}

	public static synchronized void unload() {
		clearMemoryState();
		loaded = false;
	}

	/**
	 * Resets all in-memory achievement state and marks loaded=true for clean unit testing
	 * without reading/writing disk files.
	 */
	public static synchronized void resetAllForTesting() {
		clearMemoryState();
		migratedLegacy = true;
		loaded = true;
	}

	// === UNLOCK & NOTIFICATION API ===

	public static synchronized boolean isUnlocked(String achievementId) {
		if (achievementId == null) {
			return false;
		}
		ensureLoaded();
		return unlockedIds.contains(achievementId);
	}

	public static synchronized boolean isUnlocked(Achievement achievement) {
		return achievement != null && isUnlocked(achievement.id);
	}

	/**
	 * Unlocks an achievement by ID using the current detected mode.
	 * @return true if newly unlocked, false if already unlocked
	 */
	public static synchronized boolean unlock(String achievementId) {
		if (achievementId == null || achievementId.isEmpty()) {
			return false;
		}
		ensureLoaded();
		boolean added = unlockInternal(achievementId, resolveCurrentMode(null));
		if (added) {
			needsSave = true;
		}
		return added;
	}

	/**
	 * Unlocks an achievement, stores timestamp & mode, adds points, credits CustomRunRewards,
	 * and enqueues an unlock notification.
	 * @return true if newly unlocked, false if already unlocked
	 */
	public static synchronized boolean unlock(Achievement achievement) {
		if (achievement == null) {
			return false;
		}
		ensureLoaded();
		boolean added = unlockInternal(achievement.id, resolveCurrentMode(null));
		if (added) {
			needsSave = true;
		}
		return added;
	}

	private static boolean unlockInternal(String achievementId, String mode) {
		if (achievementId == null || unlockedIds.contains(achievementId)) {
			return false;
		}
		unlockedIds.add(achievementId);
		unlockedTimestamps.put(achievementId, System.currentTimeMillis());
		unlockedModes.put(achievementId, (mode != null && !mode.isEmpty()) ? mode : "global");

		Achievement ach = Achievement.getById(achievementId);
		if (ach != null) {
			totalAchievementPoints += ach.getPoints();
			try {
				CustomRunRewards.awardAchievementPoints(ach.id, ach.getPoints());
			} catch (Throwable ignored) {}
			pendingNotifications.addLast(ach);
		} else {
			totalAchievementPoints += 10;
		}

		needsSave = true;
		return true;
	}

	public static synchronized Achievement pollPendingNotification() {
		return pendingNotifications.pollFirst();
	}

	public static synchronized void clearPendingNotifications() {
		pendingNotifications.clear();
	}

	// === PER-RUN INSTANCE HELPERS ===

	public boolean wasEarnedThisRun(String achievementId) {
		return achievementId != null && achievementsEarnedThisRun.contains(achievementId);
	}

	public boolean wasEarnedThisRun(Achievement achievement) {
		return achievement != null && wasEarnedThisRun(achievement.id);
	}

	public void earnInThisRun(String achievementId) {
		if (achievementId == null || achievementId.isEmpty()) {
			return;
		}
		ensureLoaded();
		achievementsEarnedThisRun.add(achievementId);
		unlock(achievementId);
	}

	public void earnInThisRun(Achievement achievement) {
		if (achievement != null) {
			earnInThisRun(achievement.id);
		}
	}

	void recordEarnedThisRun(String achievementId) {
		if (achievementId != null && !achievementId.isEmpty()) {
			achievementsEarnedThisRun.add(achievementId);
		}
	}

	public Set<String> getEarnedThisRun() {
		return new HashSet<>(achievementsEarnedThisRun);
	}

	public void resetForNewRun() {
		achievementsEarnedThisRun.clear();
	}

	// === EVALUATION ENGINE ===

	private static void syncLifetimeCountersIntoStats(CustomRunStatistics stats) {
		if (stats == null) {
			return;
		}
		stats.totalCustomRuns = Math.max(stats.totalCustomRuns, totalCustomRuns);
		stats.totalRandomizedRuns = Math.max(stats.totalRandomizedRuns, totalRandomizedRuns);
		stats.totalModdedRuns = Math.max(stats.totalModdedRuns, totalModdedRuns);

		int allClassesMask = getAllClassesMask();
		stats.allClassesWon = stats.allClassesWon || ((classesWonMask & allClassesMask) == allClassesMask);

		int combinedSecrets = stats.lifetimeRecorded
				? totalSecretsFound
				: totalSecretsFound + Math.max(0, stats.secretsFound);
		stats.totalSecretsFound = Math.max(stats.totalSecretsFound, combinedSecrets);

		stats.modsEverInstalled = Math.max(stats.modsEverInstalled, modsEverInstalled);
		stats.modsCurrentlyInstalled = Math.max(stats.modsCurrentlyInstalled, maxModsInstalled);
		stats.modsCreated = Math.max(stats.modsCreated, modsCreated);
		stats.modsExported = Math.max(stats.modsExported, modsExported);
		stats.modsPublished = Math.max(stats.modsPublished, modsExported);
	}

	private static void recordNewlyUnlockedOnStats(CustomRunStatistics stats, Achievement ach) {
		if (stats == null || ach == null) {
			return;
		}
		if (stats.newlyUnlockedAchievementIds == null) {
			stats.newlyUnlockedAchievementIds = new ArrayList<>();
		}
		if (!stats.newlyUnlockedAchievementIds.contains(ach.id)) {
			stats.newlyUnlockedAchievementIds.add(ach.id);
		}
		if (stats.achievements != null) {
			stats.achievements.recordEarnedThisRun(ach.id);
		}
	}

	private static void checkCompletionistSecondPass(CustomRunStatistics stats, CustomRunConfig config,
													 float score, String mode, List<Achievement> newlyUnlocked) {
		if (!unlockedIds.contains(Achievement.COMPLETIONIST.id)
				&& Achievement.COMPLETIONIST.isEarned(stats, config, score)) {
			if (unlockInternal(Achievement.COMPLETIONIST.id, mode)) {
				newlyUnlocked.add(Achievement.COMPLETIONIST);
				recordNewlyUnlockedOnStats(stats, Achievement.COMPLETIONIST);
			}
		}
	}

	/**
	 * Evaluates all live-checkable achievements mid-run (does not increment completed run counters).
	 * Runs COMPLETIONIST in a second pass and persists if any achievement newly unlocked.
	 */
	public static synchronized List<Achievement> checkAndUnlockLive(CustomRunStatistics stats, CustomRunConfig config) {
		ensureLoaded();
		List<Achievement> newlyUnlocked = new ArrayList<>();
		if (stats == null) {
			return newlyUnlocked;
		}

		if (config != null) {
			if (config.randomization != null && stats.chaosPercentage <= 0) {
				stats.chaosPercentage = config.randomization.getChaosPercentage();
			}
			if (config.isDailyChaosPreset) {
				stats.isDailyChaos = true;
			}
		}

		syncLifetimeCountersIntoStats(stats);
		String mode = resolveCurrentMode(config);

		for (Achievement ach : Achievement.values()) {
			if (ach == Achievement.COMPLETIONIST || !ach.isLiveCheckable()) {
				continue;
			}
			try {
				if (!unlockedIds.contains(ach.id) && ach.isEarned(stats, config, 0f)) {
					if (unlockInternal(ach.id, mode)) {
						newlyUnlocked.add(ach);
						recordNewlyUnlockedOnStats(stats, ach);
					}
				}
			} catch (Throwable ignored) {}
		}

		checkCompletionistSecondPass(stats, config, 0f, mode, newlyUnlocked);

		if (!newlyUnlocked.isEmpty() || needsSave) {
			save();
		}
		return newlyUnlocked;
	}

	/**
	 * Evaluates all achievements at run end (score defaults to 0).
	 */
	public static synchronized List<Achievement> checkAndUnlockAll(CustomRunStatistics stats, CustomRunConfig config) {
		return checkAndUnlockAll(stats, config, 0f);
	}

	/**
	 * Increments lifetime run counters once per run (guarded by stats.lifetimeRecorded),
	 * updates classesWonMask on victory, checks all non-COMPLETIONIST achievements,
	 * then evaluates COMPLETIONIST in a second pass and saves.
	 */
	public static synchronized List<Achievement> checkAndUnlockAll(CustomRunStatistics stats,
																   CustomRunConfig config,
																   float score) {
		ensureLoaded();
		List<Achievement> newlyUnlocked = new ArrayList<>();
		if (stats == null) {
			return newlyUnlocked;
		}

		if (config != null) {
			if (config.randomization != null) {
				stats.chaosPercentage = config.randomization.getChaosPercentage();
			}
			if (config.isDailyChaosPreset) {
				stats.isDailyChaos = true;
			}
		}

		// Increment lifetime counters at most once per run
		if (!stats.lifetimeRecorded) {
			stats.lifetimeRecorded = true;
			boolean isRand = (config != null && config.isRandomizerRun) || safeIsRandomizerRun();
			boolean isMod = stats.modsActiveThisRun > 0 || safeIsModdedRun();

			totalCustomRuns++;
			if (isRand) {
				totalRandomizedRuns++;
			}
			if (isMod) {
				totalModdedRuns++;
			}

			totalSecretsFound += Math.max(0, stats.secretsFound);
			totalChestsOpened += Math.max(0, stats.chestsOpened);
			totalMobsKilled += Math.max(0, stats.enemiesSlain);
			totalSurpriseEvents += Math.max(0, stats.surpriseEventsSurvived);
			needsSave = true;
		}

		if (stats.gameWon && stats.heroClassOrdinal >= 0 && stats.heroClassOrdinal < HeroClass.values().length) {
			int bit = 1 << stats.heroClassOrdinal;
			if ((classesWonMask & bit) == 0) {
				classesWonMask |= bit;
				needsSave = true;
			}
		}

		syncLifetimeCountersIntoStats(stats);
		String mode = resolveCurrentMode(config);

		// Pass 1: all non-COMPLETIONIST achievements
		for (Achievement ach : Achievement.values()) {
			if (ach == Achievement.COMPLETIONIST) {
				continue;
			}
			try {
				if (!unlockedIds.contains(ach.id) && ach.isEarned(stats, config, score)) {
					if (unlockInternal(ach.id, mode)) {
						newlyUnlocked.add(ach);
						recordNewlyUnlockedOnStats(stats, ach);
					}
				}
			} catch (Throwable ignored) {}
		}

		// Pass 2: COMPLETIONIST
		checkCompletionistSecondPass(stats, config, score, mode, newlyUnlocked);

		if (needsSave) {
			save();
		}
		return newlyUnlocked;
	}

	// === MOD EVENT HOOKS ===

	public static synchronized void onModInstalled(int currentInstalledCount) {
		ensureLoaded();
		int safeCount = Math.max(0, currentInstalledCount);
		modsEverInstalled = Math.max(modsEverInstalled + 1, safeCount);
		maxModsInstalled = Math.max(maxModsInstalled, safeCount);
		needsSave = true;
		evaluateModAchievements();
	}

	public static synchronized void onModCreated() {
		ensureLoaded();
		modsCreated++;
		needsSave = true;
		evaluateModAchievements();
	}

	public static synchronized void onModExportedOrShared() {
		ensureLoaded();
		modsExported++;
		needsSave = true;
		evaluateModAchievements();
	}

	private static void evaluateModAchievements() {
		CustomRunStatistics temp = new CustomRunStatistics();
		syncLifetimeCountersIntoStats(temp);
		List<Achievement> newlyUnlocked = new ArrayList<>();

		for (Achievement ach : MOD_ACHIEVEMENTS) {
			try {
				if (!unlockedIds.contains(ach.id) && ach.isEarned(temp, null, 0f)) {
					if (unlockInternal(ach.id, "modded")) {
						newlyUnlocked.add(ach);
					}
				}
			} catch (Throwable ignored) {}
		}
		checkCompletionistSecondPass(temp, null, 0f, "modded", newlyUnlocked);

		if (needsSave) {
			save();
		}
	}

	// === UI QUERY & PROGRESS HELPERS ===

	public static synchronized Achievement.Progress getProgress(Achievement ach,
																CustomRunStatistics liveStats,
																CustomRunConfig liveConfig) {
		ensureLoaded();
		if (ach == null) {
			return new Achievement.Progress(0, 1, false, 0L);
		}

		boolean unlocked = unlockedIds.contains(ach.id);
		long ts = unlocked ? unlockedTimestamps.getOrDefault(ach.id, 0L) : 0L;

		int target = getProgressTarget(ach);
		if (unlocked) {
			return new Achievement.Progress(target, target, true, ts);
		}

		int current = computeCurrentProgress(ach, liveStats, liveConfig);
		int clamped = Math.max(0, Math.min(target, current));
		return new Achievement.Progress(clamped, target, false, 0L);
	}

	private static int getProgressTarget(Achievement ach) {
		switch (ach) {
			case MODIFIER_NOVICE: return 5;
			case MODIFIER_ADEPT: return 10;
			case MODIFIER_MASTER: return 15;
			case ALL_CLASSES_CUSTOM: return HeroClass.values().length;
			case CUSTOM_VETERAN: return 25;
			case CUSTOM_MASTER: return 100;
			case SURPRISE_SURVIVOR: return 10;
			case CHAOS_VETERAN: return 50;
			case TRAP_MASTER: return 10;
			case BLACK_MARKET_BARGAIN: return 5;
			case MOD_COLLECTOR: return 5;
			case MOD_ENTHUSIAST: return 10;
			case MODDED_VICTORY: return 3;
			case MASSACRE: return 500;
			case DECIMATOR: return 10000;
			case CHAMPION_SLAYER: return 10;
			case EXPLORER: return 5;
			case DEEP_DIVER: return 25;
			case LOOTER: return 50;
			case SECRET_SEEKER: return 100;
			case CHALLENGE_CONQUEROR: return 3;
			case MARATHON: return 3600;
			case IRONCLAD: return 100;
			case SURVIVOR: return 5;
			case HIGH_SCORE: return 5000;
			case LEGENDARY_SCORE: return 25000;
			case COMPLETIONIST: return Math.max(1, Achievement.values().length - 1);
			case WEALTHY: return 5000;
			case MISER: return 10000;
			default: return 1;
		}
	}

	private static int computeCurrentProgress(Achievement ach, CustomRunStatistics liveStats, CustomRunConfig liveConfig) {
		switch (ach) {
			case MODIFIER_NOVICE:
			case MODIFIER_ADEPT:
			case MODIFIER_MASTER:
				return Achievement.countModifiers(liveStats, liveConfig);
			case ALL_CLASSES_CUSTOM:
				return Integer.bitCount(classesWonMask & getAllClassesMask());
			case CUSTOM_VETERAN:
			case CUSTOM_MASTER:
				return Math.max(totalCustomRuns, liveStats != null ? liveStats.totalCustomRuns : 0);
			case CHAOS_CURIOUS:
				return (liveConfig != null && liveConfig.randomization != null
						&& (liveConfig.randomization.hasAnyRandomization()
						|| Math.abs(liveConfig.randomization.randomHungerRate - 1.0f) > 0.05f)) ? 1 : 0;
			case SURPRISE_SURVIVOR:
				return liveStats != null ? liveStats.surpriseEventsSurvived : 0;
			case CHAOS_VETERAN:
				return Math.max(totalRandomizedRuns, liveStats != null ? liveStats.totalRandomizedRuns : 0);
			case TRAP_MASTER:
				return (liveStats != null && liveConfig != null && liveConfig.randomization != null
						&& liveConfig.randomization.randomTraps) ? liveStats.deepestFloor : 0;
			case BLACK_MARKET_BARGAIN:
				return (liveStats != null && liveConfig != null && liveConfig.randomization != null
						&& liveConfig.randomization.randomShopInventory) ? liveStats.shopItemsBought : 0;
			case FIRST_MOD:
				return Math.max(modsEverInstalled, liveStats != null ? liveStats.modsEverInstalled : 0);
			case MOD_COLLECTOR:
			case MOD_ENTHUSIAST:
				return Math.max(maxModsInstalled, liveStats != null ? liveStats.modsCurrentlyInstalled : 0);
			case MOD_CREATOR:
				return Math.max(modsCreated, liveStats != null ? liveStats.modsCreated : 0);
			case MOD_PUBLISHER:
				return Math.max(modsExported,
						liveStats != null ? Math.max(liveStats.modsExported, liveStats.modsPublished) : 0);
			case MODDED_VICTORY:
				return liveStats != null ? liveStats.modsActiveThisRun : 0;
			case MASSACRE:
				return liveStats != null ? liveStats.enemiesSlain : 0;
			case DECIMATOR:
				return liveStats != null ? liveStats.damageDealt : 0;
			case EXECUTIONER:
				return (liveStats != null && liveStats.fastestBossKill > 0 && liveStats.fastestBossKill <= 10) ? 1 : 0;
			case CHAMPION_SLAYER:
				return liveStats != null ? liveStats.championsSlain : 0;
			case EXPLORER:
				return liveStats != null ? liveStats.floorsFullyExplored : 0;
			case DEEP_DIVER:
				return liveStats != null ? liveStats.deepestFloor : 0;
			case LOOTER:
				return liveStats != null ? liveStats.chestsOpened : 0;
			case SECRET_SEEKER: {
				int liveSec = (liveStats != null && !liveStats.lifetimeRecorded) ? Math.max(0, liveStats.secretsFound) : 0;
				return Math.max(totalSecretsFound + liveSec, liveStats != null ? liveStats.totalSecretsFound : 0);
			}
			case VAULT_RAIDER:
				return (liveStats != null && liveStats.vaultReached) ? 1 : 0;
			case CHALLENGE_CONQUEROR:
				return liveStats != null ? liveStats.activeChallengesCount : 0;
			case MARATHON:
				return liveStats != null ? (int) liveStats.duration : 0;
			case IRONCLAD:
				return liveStats != null
						? Math.max(liveStats.maxConsecutiveTurnsWithoutDamage, liveStats.maxTurnsWithoutDamage)
						: 0;
			case COMEBACK:
				return liveStats != null ? liveStats.comebacksFromLowHealth : 0;
			case SURVIVOR:
				return liveStats != null ? liveStats.nearDeathExperiences : 0;
			case HIGH_SCORE:
			case LEGENDARY_SCORE:
				if (liveStats != null && liveConfig != null) {
					try {
						return CustomRunScoring.getCurrentScore(liveConfig, liveStats);
					} catch (Throwable ignored) {
						return 0;
					}
				}
				return 0;
			case COMPLETIONIST:
				return getUnlockedCountExcludingCompletionist();
			case WEALTHY:
				return liveStats != null ? liveStats.goldCollected : 0;
			case MISER:
				return liveStats != null ? Math.max(liveStats.finalGold, liveStats.noGoldSpent ? liveStats.goldCollected : 0) : 0;
			default:
				return 0;
		}
	}

	public static synchronized long getUnlockedTimestamp(Achievement ach) {
		if (ach == null) {
			return 0L;
		}
		ensureLoaded();
		Long ts = unlockedTimestamps.get(ach.id);
		return ts != null ? ts : 0L;
	}

	public static synchronized String getUnlockedMode(Achievement ach) {
		if (ach == null) {
			return null;
		}
		ensureLoaded();
		return unlockedModes.get(ach.id);
	}

	public static synchronized Achievement getMostRecentUnlock() {
		ensureLoaded();
		Achievement best = null;
		long bestTs = -1L;
		for (String id : unlockedIds) {
			Achievement ach = Achievement.getById(id);
			if (ach == null) {
				continue;
			}
			long ts = unlockedTimestamps.getOrDefault(id, 0L);
			if (best == null || ts > bestTs) {
				best = ach;
				bestTs = ts;
			}
		}
		return best;
	}

	public static synchronized List<Achievement> getUnlockedAchievements() {
		ensureLoaded();
		List<Achievement> list = new ArrayList<>();
		for (Achievement ach : Achievement.values()) {
			if (unlockedIds.contains(ach.id)) {
				list.add(ach);
			}
		}
		return list;
	}

	public static synchronized List<Achievement> getLockedAchievements() {
		ensureLoaded();
		List<Achievement> list = new ArrayList<>();
		for (Achievement ach : Achievement.values()) {
			if (!unlockedIds.contains(ach.id)) {
				list.add(ach);
			}
		}
		return list;
	}

	public static synchronized int getUnlockedCount() {
		ensureLoaded();
		return unlockedIds.size();
	}

	public static synchronized int getUnlockedCountExcludingCompletionist() {
		ensureLoaded();
		int count = 0;
		for (Achievement ach : Achievement.values()) {
			if (ach != Achievement.COMPLETIONIST && unlockedIds.contains(ach.id)) {
				count++;
			}
		}
		return count;
	}

	public static int getTotalCount() {
		return Achievement.values().length;
	}

	public static synchronized int getUnlockPercentage() {
		int total = getTotalCount();
		if (total == 0) {
			return 0;
		}
		return (getUnlockedCount() * 100) / total;
	}

	public static synchronized int getCompletionPercentage() {
		return getUnlockPercentage();
	}

	public static synchronized int getTotalPoints() {
		ensureLoaded();
		return totalAchievementPoints;
	}

	public static synchronized int getTotalAchievementPoints() {
		return getTotalPoints();
	}

	public static synchronized int getUnlockedInCategory(String category) {
		ensureLoaded();
		if (category == null) {
			return 0;
		}
		int count = 0;
		for (Achievement ach : Achievement.values()) {
			if (category.equals(ach.category) && unlockedIds.contains(ach.id)) {
				count++;
			}
		}
		return count;
	}

	public static int getTotalInCategory(String category) {
		if (category == null) {
			return 0;
		}
		int count = 0;
		for (Achievement ach : Achievement.values()) {
			if (category.equals(ach.category)) {
				count++;
			}
		}
		return count;
	}

	public static synchronized void recalculatePoints() {
		totalAchievementPoints = 0;
		for (String id : unlockedIds) {
			Achievement ach = Achievement.getById(id);
			if (ach != null) {
				totalAchievementPoints += ach.getPoints();
			}
		}
	}

	public static synchronized void clearAll() {
		ensureLoaded();
		clearMemoryState();
		migratedLegacy = true;
		needsSave = true;
		save();
	}

	public static synchronized Set<String> getUnlockedIds() {
		ensureLoaded();
		return new HashSet<>(unlockedIds);
	}

	// Lifetime counter getters
	public static synchronized int getTotalCustomRuns() { ensureLoaded(); return totalCustomRuns; }
	public static synchronized int getTotalRandomizedRuns() { ensureLoaded(); return totalRandomizedRuns; }
	public static synchronized int getTotalModdedRuns() { ensureLoaded(); return totalModdedRuns; }
	public static synchronized int getClassesWonMask() { ensureLoaded(); return classesWonMask; }
	public static synchronized int getTotalSecretsFound() { ensureLoaded(); return totalSecretsFound; }
	public static synchronized int getModsEverInstalled() { ensureLoaded(); return modsEverInstalled; }
	public static synchronized int getMaxModsInstalled() { ensureLoaded(); return maxModsInstalled; }
	public static synchronized int getModsCreated() { ensureLoaded(); return modsCreated; }
	public static synchronized int getModsExported() { ensureLoaded(); return modsExported; }

	// === REWARD TIER (matches 2,210 max points across 56 achievements) ===

	public static synchronized String getRewardTier() {
		ensureLoaded();
		if (totalAchievementPoints >= 1800) return "Legendary";
		if (totalAchievementPoints >= 1200) return "Master";
		if (totalAchievementPoints >= 700) return "Expert";
		if (totalAchievementPoints >= 300) return "Veteran";
		if (totalAchievementPoints >= 100) return "Adventurer";
		return "Novice";
	}

	public static synchronized int getRewardTierColor() {
		ensureLoaded();
		if (totalAchievementPoints >= 1800) return 0xFF44FF; // Purple
		if (totalAchievementPoints >= 1200) return 0xFF8844; // Orange
		if (totalAchievementPoints >= 700) return 0xFFFF44; // Yellow
		if (totalAchievementPoints >= 300) return 0x44FF44; // Green
		if (totalAchievementPoints >= 100) return 0x4488FF; // Blue
		return 0x888888; // Gray
	}

	// === HELPERS ===

	private static int getAllClassesMask() {
		return (1 << HeroClass.values().length) - 1;
	}

	private static boolean safeIsRandomizerRun() {
		try {
			return Dungeon.isRandomizerRun();
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean safeIsModdedRun() {
		try {
			return Dungeon.isModdedRun();
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static String resolveCurrentMode(CustomRunConfig config) {
		if (config != null) {
			if (config.isRandomizerRun) return "randomizer";
			if (config.isCustomRun) return "custom";
		}
		try {
			if (Dungeon.isRandomizerRun()) return "randomizer";
			if (Dungeon.isModdedRun()) return "modded";
			if (SPDSettings.randomizerMode()) return "randomizer";
			if (Dungeon.isCustomRun()
					|| com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.isCustomSlot(
							com.shatteredpixel.shatteredpixeldungeon.GamesInProgress.curSlot)
					|| SPDSettings.customMode()) return "custom";
		} catch (Throwable ignored) {
		}
		return "global";
	}

	// === BUNDLING (per-run save/load) ===

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put("earned_this_run", achievementsEarnedThisRun.toArray(new String[0]));
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		if (bundle == null || bundle.isNull()) {
			return;
		}
		if (bundle.contains("earned_this_run")) {
			String[] earnedArray = bundle.getStringArray("earned_this_run");
			achievementsEarnedThisRun.clear();
			if (earnedArray != null) {
				for (String id : earnedArray) {
					if (id != null && !id.isEmpty()) {
						achievementsEarnedThisRun.add(id);
					}
				}
			}
		}
	}

	// === UNIFIED PERSISTENCE + LEGACY MIGRATION ===

	public static synchronized void load() {
		clearMemoryState();
		loaded = true;
		boolean mainExists = false;

		try {
			if (FileUtils.fileExists(ACHIEVEMENTS_FILE)) {
				mainExists = true;
				Bundle bundle = FileUtils.bundleFromFile(ACHIEVEMENTS_FILE);
				readUnifiedBundle(bundle);
			}

			if (!migratedLegacy) {
				boolean mergedAny = false;
				if (mergeLegacyFile(LEGACY_CUSTOM_FILE, "custom")) {
					mergedAny = true;
				}
				if (mergeLegacyFile(LEGACY_RANDOMIZER_FILE, "randomizer")) {
					mergedAny = true;
				}
				migratedLegacy = true;
				if (mergedAny || !mainExists) {
					needsSave = true;
				}
			}

			recalculatePoints();
			if (needsSave) {
				save();
			}
		} catch (Throwable ignored) {
			// Safe in headless unit tests without FileUtils / Gdx.files initialized
			migratedLegacy = true;
			recalculatePoints();
			needsSave = false;
		}
	}

	private static void readUnifiedBundle(Bundle bundle) {
		if (bundle == null) {
			return;
		}
		if (bundle.contains("unlocked")) {
			String[] arr = bundle.getStringArray("unlocked");
			if (arr != null) {
				for (String id : arr) {
					if (id != null && !id.isEmpty()) {
						unlockedIds.add(id);
					}
				}
			}
		}
		if (bundle.contains("unlocked_ts_keys") && bundle.contains("unlocked_ts_vals")) {
			String[] keys = bundle.getStringArray("unlocked_ts_keys");
			long[] vals = bundle.getLongArray("unlocked_ts_vals");
			if (keys != null && vals != null) {
				int len = Math.min(keys.length, vals.length);
				for (int i = 0; i < len; i++) {
					if (keys[i] != null && !keys[i].isEmpty()) {
						unlockedTimestamps.put(keys[i], vals[i]);
					}
				}
			}
		}
		if (bundle.contains("unlocked_mode_keys") && bundle.contains("unlocked_mode_vals")) {
			String[] keys = bundle.getStringArray("unlocked_mode_keys");
			String[] vals = bundle.getStringArray("unlocked_mode_vals");
			if (keys != null && vals != null) {
				int len = Math.min(keys.length, vals.length);
				for (int i = 0; i < len; i++) {
					if (keys[i] != null && !keys[i].isEmpty() && vals[i] != null) {
						unlockedModes.put(keys[i], vals[i]);
					}
				}
			}
		}
		migratedLegacy = bundle.contains("migrated_legacy") && bundle.getBoolean("migrated_legacy");

		totalCustomRuns = bundle.contains("totalCustomRuns") ? bundle.getInt("totalCustomRuns") : 0;
		totalRandomizedRuns = bundle.contains("totalRandomizedRuns") ? bundle.getInt("totalRandomizedRuns") : 0;
		totalModdedRuns = bundle.contains("totalModdedRuns") ? bundle.getInt("totalModdedRuns") : 0;
		classesWonMask = bundle.contains("classesWonMask") ? bundle.getInt("classesWonMask") : 0;
		totalSecretsFound = bundle.contains("totalSecretsFound") ? bundle.getInt("totalSecretsFound") : 0;
		totalChestsOpened = bundle.contains("totalChestsOpened") ? bundle.getInt("totalChestsOpened") : 0;
		totalMobsKilled = bundle.contains("totalMobsKilled") ? bundle.getInt("totalMobsKilled") : 0;
		modsEverInstalled = bundle.contains("modsEverInstalled") ? bundle.getInt("modsEverInstalled") : 0;
		maxModsInstalled = bundle.contains("maxModsInstalled") ? bundle.getInt("maxModsInstalled") : 0;
		modsCreated = bundle.contains("modsCreated") ? bundle.getInt("modsCreated") : 0;
		modsExported = bundle.contains("modsExported") ? bundle.getInt("modsExported") : 0;
		totalSurpriseEvents = bundle.contains("totalSurpriseEvents") ? bundle.getInt("totalSurpriseEvents") : 0;
	}

	private static boolean mergeLegacyFile(String fileName, String mode) {
		try {
			if (!FileUtils.fileExists(fileName)) {
				return false;
			}
			Bundle bundle = FileUtils.bundleFromFile(fileName);
			if (bundle == null || !bundle.contains("unlocked")) {
				return false;
			}
			String[] arr = bundle.getStringArray("unlocked");
			if (arr == null || arr.length == 0) {
				return false;
			}
			boolean merged = false;
			long now = System.currentTimeMillis();
			for (String id : arr) {
				if (id == null || id.isEmpty()) {
					continue;
				}
				if (unlockedIds.add(id)) {
					merged = true;
					unlockedTimestamps.put(id, now);
					unlockedModes.put(id, mode);
				} else if (!unlockedModes.containsKey(id)) {
					unlockedModes.put(id, mode);
					merged = true;
				}
			}
			return merged;
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static synchronized void save() {
		try {
			Bundle bundle = new Bundle();

			bundle.put("unlocked", unlockedIds.toArray(new String[0]));
			bundle.put("points", totalAchievementPoints);
			bundle.put("migrated_legacy", migratedLegacy);

			String[] tsKeys = unlockedTimestamps.keySet().toArray(new String[0]);
			long[] tsVals = new long[tsKeys.length];
			for (int i = 0; i < tsKeys.length; i++) {
				Long v = unlockedTimestamps.get(tsKeys[i]);
				tsVals[i] = v != null ? v : 0L;
			}
			bundle.put("unlocked_ts_keys", tsKeys);
			bundle.put("unlocked_ts_vals", tsVals);

			String[] modeKeys = unlockedModes.keySet().toArray(new String[0]);
			String[] modeVals = new String[modeKeys.length];
			for (int i = 0; i < modeKeys.length; i++) {
				String v = unlockedModes.get(modeKeys[i]);
				modeVals[i] = v != null ? v : "global";
			}
			bundle.put("unlocked_mode_keys", modeKeys);
			bundle.put("unlocked_mode_vals", modeVals);

			bundle.put("totalCustomRuns", totalCustomRuns);
			bundle.put("totalRandomizedRuns", totalRandomizedRuns);
			bundle.put("totalModdedRuns", totalModdedRuns);
			bundle.put("classesWonMask", classesWonMask);
			bundle.put("totalSecretsFound", totalSecretsFound);
			bundle.put("totalChestsOpened", totalChestsOpened);
			bundle.put("totalMobsKilled", totalMobsKilled);
			bundle.put("modsEverInstalled", modsEverInstalled);
			bundle.put("maxModsInstalled", maxModsInstalled);
			bundle.put("modsCreated", modsCreated);
			bundle.put("modsExported", modsExported);
			bundle.put("totalSurpriseEvents", totalSurpriseEvents);

			FileUtils.bundleToFile(ACHIEVEMENTS_FILE, bundle);
			needsSave = false;
		} catch (Throwable ignored) {
			// Safe in headless unit tests without FileUtils / Gdx.files initialized
		}
	}
}
