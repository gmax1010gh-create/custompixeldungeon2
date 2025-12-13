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

import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Manages persistent rewards and unlockables for custom runs.
 * Tracks total points earned across all custom runs and handles unlock purchases.
 * Saved independently from regular game saves to persist across all runs.
 */
public class CustomRunRewards {

	private static final String REWARDS_FILE = "customrun_rewards.dat";

	// Persistent account-wide data
	private static int totalPointsEarned = 0;
	private static int totalPointsSpent = 0;
	private static int totalRunsCompleted = 0;
	private static int totalWins = 0;
	private static int bestScore = 0;
	private static int deepestFloorReached = 0;

	// Unlock tracking
	private static HashMap<String, Boolean> unlockedItems = new HashMap<>();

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

		// === ACHIEVEMENT UNLOCKS ===
		ALL_UNLOCKABLES.add(new Unlockable(
			"achievement_first_victory",
			"First Custom Victory",
			"Complete your first custom run",
			UnlockableType.ACHIEVEMENT,
			0 // Free achievement
		));

		ALL_UNLOCKABLES.add(new Unlockable(
			"achievement_perfect_score",
			"Perfect 100k Score",
			"Achieve a score of 100,000 or higher",
			UnlockableType.ACHIEVEMENT,
			0
		));
	}

	// === PUBLIC API ===

	/**
	 * Award points to the player after completing a run.
	 * @param points Points earned from CustomRunScoring
	 * @param won Whether the run was won
	 */
	public static void awardPoints(int points, boolean won) {
		totalPointsEarned += points;
		totalRunsCompleted++;
		if (won) {
			totalWins++;
		}
		if (points > bestScore) {
			bestScore = points;
		}

		// Check for auto-unlocked achievements
		checkAchievements(points, won);

		save();
	}

	/**
	 * Update the deepest floor reached if it's a new record.
	 */
	public static void updateDeepestFloor(int depth) {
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
		return totalPointsEarned - totalPointsSpent;
	}

	/**
	 * Get total points earned across all runs.
	 */
	public static int getTotalPointsEarned() {
		return totalPointsEarned;
	}

	/**
	 * Get total custom runs completed.
	 */
	public static int getTotalRunsCompleted() {
		return totalRunsCompleted;
	}

	/**
	 * Get total custom run victories.
	 */
	public static int getTotalWins() {
		return totalWins;
	}

	/**
	 * Get best score ever achieved.
	 */
	public static int getBestScore() {
		return bestScore;
	}

	/**
	 * Get deepest floor reached in any custom run.
	 */
	public static int getDeepestFloorReached() {
		return deepestFloorReached;
	}

	/**
	 * Check and auto-unlock achievements based on performance.
	 */
	private static void checkAchievements(int score, boolean won) {
		// First victory achievement
		if (won && !isUnlocked("achievement_first_victory")) {
			unlockedItems.put("achievement_first_victory", true);
		}

		// Perfect score achievement
		if (score >= 100000 && !isUnlocked("achievement_perfect_score")) {
			unlockedItems.put("achievement_perfect_score", true);
		}
	}

	// === PERSISTENCE ===

	/**
	 * Save rewards data to file.
	 */
	public static void save() {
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
				if (unlockedItems.get(id)) {
					unlockedIds[i++] = id;
				}
			}
			// Trim array to actual size
			String[] trimmed = new String[i];
			System.arraycopy(unlockedIds, 0, trimmed, 0, i);
			bundle.put("unlocked", trimmed);

			FileUtils.bundleToFile(REWARDS_FILE, bundle);

		} catch (IOException e) {
			// Log error but don't crash the game
			// FIX Bug #8: Add user warning on save failure
			e.printStackTrace();
			System.err.println("CRITICAL: Failed to save custom run data!");
		}
	}

	/**
	 * Load rewards data from file.
	 */
	public static void load() {
		try {
			if (!FileUtils.fileExists(REWARDS_FILE)) {
				// First time - initialize with defaults
				reset();
				return;
			}

			Bundle bundle = FileUtils.bundleFromFile(REWARDS_FILE);

			totalPointsEarned = bundle.getInt("total_points");
			totalPointsSpent = bundle.getInt("spent_points");
			totalRunsCompleted = bundle.getInt("runs_completed");
			totalWins = bundle.getInt("total_wins");
			bestScore = bundle.getInt("best_score");
			deepestFloorReached = bundle.getInt("deepest_floor");

			// Load unlocked items
			unlockedItems.clear();
			if (bundle.contains("unlocked")) {
				String[] unlockedIds = bundle.getStringArray("unlocked");
				for (String id : unlockedIds) {
					unlockedItems.put(id, true);
				}
			}

		} catch (IOException e) {
			// If load fails, start fresh
			reset();
			// FIX Bug #8: Add user warning on load failure
			e.printStackTrace();
			System.err.println("WARNING: Failed to load custom run data, starting fresh!");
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
	}

	/**
	 * Debug method: unlock all items (for testing).
	 */
	public static void unlockAll() {
		for (Unlockable unlock : ALL_UNLOCKABLES) {
			unlockedItems.put(unlock.id, true);
		}
		save();
	}

	/**
	 * Get progress statistics as formatted string.
	 */
	public static String getProgressSummary() {
		int unlockedCount = unlockedItems.size();
		int totalUnlockables = ALL_UNLOCKABLES.size();
		int availablePoints = getAvailablePoints();

		return String.format(
			"Custom Run Progress:\n" +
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
