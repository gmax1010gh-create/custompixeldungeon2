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
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Manages persistent rewards and unlockables for custom and randomizer runs.
 * Tracks total points earned across runs and handles unlock purchases, isolated per mode.
 */
public class CustomRunRewards {

	private static final String CUSTOM_REWARDS_FILE = "customrun_rewards.dat";
	private static final String RANDOMIZER_REWARDS_FILE = "randomizer_rewards.dat";

	private static String loadedFile = null;

	// Persistent account-wide data
	private static int totalPointsEarned = 0;
	private static int totalPointsSpent = 0;
	private static int totalRunsCompleted = 0;
	private static int totalWins = 0;
	private static int bestScore = 0;
	private static int deepestFloorReached = 0;

	// Unlock tracking
	private static HashMap<String, Boolean> unlockedItems = new HashMap<>();

	// Achievement IDs already credited to totalPointsEarned (prevents double-awarding)
	private static HashSet<String> awardedAchievementIds = new HashSet<>();

	private static String getRewardsFile() {
		try {
			if (SPDSettings.randomizerMode() || Dungeon.isRandomizerRun()) {
				return RANDOMIZER_REWARDS_FILE;
			}
		} catch (Throwable ignored) {
			// Safe in unit tests without GDX preferences initialized
		}
		return CUSTOM_REWARDS_FILE;
	}

	private static void ensureLoaded() {
		String target = getRewardsFile();
		if (loadedFile == null || !target.equals(loadedFile)) {
			load();
		}
	}

	public static void unload() {
		reset();
		loadedFile = null;
	}

	// === UNLOCKABLE DEFINITIONS ===

	public enum UnlockableType {
		COSMETIC,       // Visual changes only
		MODIFIER,       // New gameplay modifiers
		PRESET,         // Pre-configured custom run templates
		TITLE,          // Player titles/badges
		ACHIEVEMENT     // Special achievements
	}

	public static class Unlockable implements Bundlable {
		public String id;
		public String displayName;
		public String description;
		public UnlockableType type;
		public int cost;
		public String prerequisite; // ID of required unlock, null if none

		public Unlockable(String id, String name, String desc, UnlockableType type, int cost) {
			this(id, name, desc, type, cost, null);
		}

		public Unlockable(String id, String name, String desc, UnlockableType type, int cost, String prereq) {
			this.id = id;
			this.displayName = name;
			this.description = desc;
			this.type = type;
			this.cost = cost;
			this.prerequisite = prereq;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("id", id);
			bundle.put("name", displayName);
			bundle.put("desc", description);
			bundle.put("type", type.name());
			bundle.put("cost", cost);
			if (prerequisite != null) {
				bundle.put("prereq", prerequisite);
			}
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			id = bundle.getString("id");
			displayName = bundle.getString("name");
			description = bundle.getString("desc");
			type = UnlockableType.valueOf(bundle.getString("type"));
			cost = bundle.getInt("cost");
			prerequisite = bundle.contains("prereq") ? bundle.getString("prereq") : null;
		}
	}

	// Complete list of all unlockables
	private static final ArrayList<Unlockable> ALL_UNLOCKABLES = new ArrayList<>();

	static {
		initializeUnlockables();
	}

	/**
	 * Initialize all unlockable items with their costs and requirements.
	 */
	private static void initializeUnlockables() {
		// === COSMETIC UNLOCKS ===
		ALL_UNLOCKABLES.add(new Unlockable(
			"cosmetic_gold_ui",
			"Golden UI Theme",
			"Unlock a luxurious golden color scheme for custom run UI",
			UnlockableType.COSMETIC,
			500
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"cosmetic_dark_theme",
			"Dark Mode Theme",
			"Sleek dark UI theme for custom runs",
			UnlockableType.COSMETIC,
			300
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"cosmetic_victory_banner",
			"Victory Banner",
			"Special animated banner on custom run victories",
			UnlockableType.COSMETIC,
			1000
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"cosmetic_trail_effect",
			"Hero Trail Effect",
			"Leave a glowing trail as you move",
			UnlockableType.COSMETIC,
			750
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"cosmetic_particle_effects",
			"Enhanced Particles",
			"More impressive particle effects for abilities",
			UnlockableType.COSMETIC,
			400
		));

		// === MODIFIER UNLOCKS ===
		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_time_limit",
			"Time Limit Modifier",
			"Enable real-time speedrun challenges",
			UnlockableType.MODIFIER,
			800
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_chaos_mode",
			"Chaos Mode",
			"Unlock the unpredictable chaos modifier",
			UnlockableType.MODIFIER,
			1200
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_boss_rush",
			"Boss Rush Mode",
			"Face all bosses in succession",
			UnlockableType.MODIFIER,
			1500
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_permadeath_hardcore",
			"Hardcore Permadeath",
			"Unlock the ultimate challenge mode",
			UnlockableType.MODIFIER,
			2000
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_randomization",
			"Full Randomization Suite",
			"Unlock all randomization options",
			UnlockableType.MODIFIER,
			1000
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"modifier_extreme_multipliers",
			"Extreme Multipliers",
			"Allow multipliers beyond normal limits (0.01x to 100x)",
			UnlockableType.MODIFIER,
			2500
		));

		// === PRESET UNLOCKS ===
		ALL_UNLOCKABLES.add(new Unlockable(
			"preset_glass_cannon",
			"Glass Cannon Preset",
			"High damage, low health challenge preset",
			UnlockableType.PRESET,
			200
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"preset_horde_mode",
			"Horde Mode Preset",
			"Face overwhelming numbers of enemies",
			UnlockableType.PRESET,
			250
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"preset_pacifist",
			"Pacifist Run Preset",
			"Win without killing (almost) anyone",
			UnlockableType.PRESET,
			400
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"preset_speedrun",
			"Speedrun Preset",
			"Optimized for fast completion",
			UnlockableType.PRESET,
			300
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"preset_hardcore_survival",
			"Hardcore Survival Preset",
			"Extreme difficulty, no safety nets",
			UnlockableType.PRESET,
			500,
			"modifier_permadeath_hardcore"
		));

		// === TITLE UNLOCKS ===
		ALL_UNLOCKABLES.add(new Unlockable(
			"title_custom_champion",
			"Title: Custom Champion",
			"Earned for completing 10 custom runs",
			UnlockableType.TITLE,
			100
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"title_modifier_master",
			"Title: Modifier Master",
			"Earned for trying 25 different modifier combinations",
			UnlockableType.TITLE,
			300
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"title_score_legend",
			"Title: Score Legend",
			"Earned for achieving 50,000+ points in a single run",
			UnlockableType.TITLE,
			500
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"title_flawless_victor",
			"Title: Flawless Victor",
			"Earned for winning without taking damage",
			UnlockableType.TITLE,
			2000
		));
	}

	// === PUBLIC API ===

	/**
	 * Award points to the player after completing a run.
	 * @param points Points earned from CustomRunScoring
	 * @param won Whether the run was won
	 */
	public static void awardPoints(int points, boolean won) {
		ensureLoaded();
		totalPointsEarned += points;
		totalRunsCompleted++;
		if (won) {
			totalWins++;
		}
		if (points > bestScore) {
			bestScore = points;
		}

		save();
	}

	/**
	 * Idempotently credits achievement points to the player's reward balance.
	 * Each achievement ID can only award points once.
	 */
	public static synchronized void awardAchievementPoints(String achievementId, int points) {
		if (achievementId == null || achievementId.isEmpty() || points <= 0) {
			return;
		}
		ensureLoaded();
		if (awardedAchievementIds.contains(achievementId)) {
			return;
		}
		awardedAchievementIds.add(achievementId);
		totalPointsEarned += points;
		save();
	}

	/**
	 * Update the deepest floor reached if it's a new record.
	 */
	public static void updateDeepestFloor(int depth) {
		ensureLoaded();
		if (depth > deepestFloorReached) {
			deepestFloorReached = depth;
			save();
		}
	}

	/**
	 * Attempt to purchase an unlockable.
	 * @return true if purchase successful, false if insufficient points or already unlocked
	 */
	public static boolean purchaseUnlock(String unlockId) {
		ensureLoaded();
		Unlockable unlock = getUnlockable(unlockId);
		if (unlock == null) {
			return false;
		}

		// Check if already unlocked
		if (isUnlocked(unlockId)) {
			return false;
		}

		// Check prerequisite
		if (unlock.prerequisite != null && !isUnlocked(unlock.prerequisite)) {
			return false;
		}

		// Check if enough points
		int availablePoints = totalPointsEarned - totalPointsSpent;
		if (availablePoints < unlock.cost) {
			return false;
		}

		// Purchase
		totalPointsSpent += unlock.cost;
		unlockedItems.put(unlockId, true);
		save();
		return true;
	}

	/**
	 * Check if an unlockable is unlocked.
	 */
	public static boolean isUnlocked(String unlockId) {
		ensureLoaded();
		return unlockedItems.getOrDefault(unlockId, false);
	}

	/**
	 * Get an unlockable by ID.
	 */
	public static Unlockable getUnlockable(String unlockId) {
		for (Unlockable unlock : ALL_UNLOCKABLES) {
			if (unlock.id.equals(unlockId)) {
				return unlock;
			}
		}
		return null;
	}

	/**
	 * Get all unlockables of a specific type.
	 */
	public static ArrayList<Unlockable> getUnlockablesByType(UnlockableType type) {
		ArrayList<Unlockable> result = new ArrayList<>();
		for (Unlockable unlock : ALL_UNLOCKABLES) {
			if (unlock.type == type) {
				result.add(unlock);
			}
		}
		return result;
	}

	/**
	 * Get all unlockables.
	 */
	public static ArrayList<Unlockable> getAllUnlockables() {
		return new ArrayList<>(ALL_UNLOCKABLES);
	}

	/**
	 * Get available points (earned minus spent).
	 */
	public static int getAvailablePoints() {
		ensureLoaded();
		return totalPointsEarned - totalPointsSpent;
	}

	/**
	 * Get total points earned across all runs.
	 */
	public static int getTotalPointsEarned() {
		ensureLoaded();
		return totalPointsEarned;
	}

	/**
	 * Get total custom runs completed.
	 */
	public static int getTotalRunsCompleted() {
		ensureLoaded();
		return totalRunsCompleted;
	}

	/**
	 * Get total custom run victories.
	 */
	public static int getTotalWins() {
		ensureLoaded();
		return totalWins;
	}

	/**
	 * Get best score ever achieved.
	 */
	public static int getBestScore() {
		ensureLoaded();
		return bestScore;
	}

	/**
	 * Get deepest floor reached in any custom run.
	 */
	public static int getDeepestFloorReached() {
		ensureLoaded();
		return deepestFloorReached;
	}

	// === PERSISTENCE ===

	/**
	 * Save rewards data to file for the active mode.
	 */
	public static void save() {
		String file = loadedFile != null ? loadedFile : getRewardsFile();
		try {
			Bundle bundle = new Bundle();

			bundle.put("total_points", totalPointsEarned);
			bundle.put("spent_points", totalPointsSpent);
			bundle.put("runs_completed", totalRunsCompleted);
			bundle.put("total_wins", totalWins);
			bundle.put("best_score", bestScore);
			bundle.put("deepest_floor", deepestFloorReached);

			// Save unlocked items
			String[] unlockedIds = new String[unlockedItems.size()];
			int i = 0;
			for (String id : unlockedItems.keySet()) {
				if (Boolean.TRUE.equals(unlockedItems.get(id))) {
					unlockedIds[i++] = id;
				}
			}
			// Trim array to actual size
			String[] trimmed = new String[i];
			System.arraycopy(unlockedIds, 0, trimmed, 0, i);
			bundle.put("unlocked", trimmed);

			// Save awarded achievement IDs
			bundle.put("awarded_ach_ids", awardedAchievementIds.toArray(new String[0]));

			FileUtils.bundleToFile(file, bundle);
			loadedFile = file;

		} catch (Throwable e) {
			// Safe in unit tests without GDX files initialized
			if (e instanceof IOException) {
				System.err.println("CRITICAL: Failed to save custom run data: " + e.getMessage());
			}
		}
	}

	/**
	 * Load rewards data from file for the active mode.
	 */
	public static void load() {
		String file = getRewardsFile();
		loadedFile = file;
		try {
			if (!FileUtils.fileExists(file)) {
				reset();
				return;
			}

			Bundle bundle = FileUtils.bundleFromFile(file);

			totalPointsEarned = bundle.contains("total_points") ? bundle.getInt("total_points") : 0;
			totalPointsSpent = bundle.contains("spent_points") ? bundle.getInt("spent_points") : 0;
			totalRunsCompleted = bundle.contains("runs_completed") ? bundle.getInt("runs_completed") : 0;
			totalWins = bundle.contains("total_wins") ? bundle.getInt("total_wins") : 0;
			bestScore = bundle.contains("best_score") ? bundle.getInt("best_score") : 0;
			deepestFloorReached = bundle.contains("deepest_floor") ? bundle.getInt("deepest_floor") : 0;

			unlockedItems.clear();
			if (bundle.contains("unlocked")) {
				String[] unlockedIds = bundle.getStringArray("unlocked");
				if (unlockedIds != null) {
					for (String id : unlockedIds) {
						unlockedItems.put(id, true);
					}
				}
			}

			awardedAchievementIds.clear();
			if (bundle.contains("awarded_ach_ids")) {
				String[] achIds = bundle.getStringArray("awarded_ach_ids");
				if (achIds != null) {
					for (String id : achIds) {
						if (id != null && !id.isEmpty()) {
							awardedAchievementIds.add(id);
						}
					}
				}
			}

		} catch (Throwable e) {
			reset();
			if (e instanceof IOException) {
				System.err.println("WARNING: Failed to load custom run data, starting fresh!");
			}
		}
	}

	/**
	 * Reset all rewards data (for testing or fresh start).
	 */
	public static void reset() {
		totalPointsEarned = 0;
		totalPointsSpent = 0;
		totalRunsCompleted = 0;
		totalWins = 0;
		bestScore = 0;
		deepestFloorReached = 0;
		unlockedItems.clear();
		awardedAchievementIds.clear();
	}

	/**
	 * Debug method: unlock all items (for testing).
	 */
	public static void unlockAll() {
		ensureLoaded();
		for (Unlockable unlock : ALL_UNLOCKABLES) {
			unlockedItems.put(unlock.id, true);
		}
		save();
	}

	/**
	 * Get progress statistics as formatted string.
	 */
	public static String getProgressSummary() {
		ensureLoaded();
		int unlockedCount = unlockedItems.size();
		int totalUnlockables = ALL_UNLOCKABLES.size();
		int availablePoints = getAvailablePoints();

		return String.format(
			"Progress:\n" +
			"Total Points: %d (Available: %d)\n" +
			"Runs Completed: %d (Wins: %d)\n" +
			"Best Score: %d\n" +
			"Deepest Floor: %d\n" +
			"Unlocks: %d/%d",
			totalPointsEarned, availablePoints,
			totalRunsCompleted, totalWins,
			bestScore,
			deepestFloorReached,
			unlockedCount, totalUnlockables
		);
	}
}
