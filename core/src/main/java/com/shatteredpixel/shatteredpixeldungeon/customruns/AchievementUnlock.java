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
import java.util.HashSet;
import java.util.Set;

/**
 * Tracks which achievements have been unlocked across all custom runs.
 * Persistent data saved to disk separate from regular game saves.
 * This is account-wide progression tracking.
 */
public class AchievementUnlock implements Bundlable {

	private static final String ACHIEVEMENTS_FILE = "custom_achievements.dat";

	// Set of unlocked achievement IDs (persistent across runs)
	private static Set<String> unlockedAchievements = new HashSet<>();

	// Total achievement points earned (calculated from unlocked achievements)
	private static int totalAchievementPoints = 0;

	// Per-run achievements earned this session
	private Set<String> achievementsEarnedThisRun = new HashSet<>();

	// Flag to track if data needs saving
	private static boolean needsSave = false;

	/**
	 * Check if a specific achievement is permanently unlocked
	 */
	public static boolean isUnlocked(String achievementId) {
		return unlockedAchievements.contains(achievementId);
	}

	/**
	 * Check if a specific achievement is permanently unlocked (by Achievement enum)
	 */
	public static boolean isUnlocked(Achievement achievement) {
		return achievement != null && isUnlocked(achievement.id);
	}

	/**
	 * Unlock an achievement permanently with proper point calculation
	 */
	public static void unlock(String achievementId) {
		if (!unlockedAchievements.contains(achievementId)) {
			unlockedAchievements.add(achievementId);

			// Add points based on achievement difficulty
			Achievement ach = Achievement.getById(achievementId);
			if (ach != null) {
				totalAchievementPoints += ach.getPoints();
			} else {
				totalAchievementPoints += 10; // Default points
			}

			needsSave = true;
		}
	}

	/**
	 * Unlock an achievement (by Achievement enum)
	 */
	public static void unlock(Achievement achievement) {
		if (achievement != null) {
			unlock(achievement.id);
		}
	}

	/**
	 * Check if an achievement was earned in the current run
	 */
	public boolean wasEarnedThisRun(String achievementId) {
		return achievementsEarnedThisRun.contains(achievementId);
	}

	/**
	 * Check if an achievement was earned in the current run (by Achievement enum)
	 */
	public boolean wasEarnedThisRun(Achievement achievement) {
		return achievement != null && wasEarnedThisRun(achievement.id);
	}

	/**
	 * Mark an achievement as earned in this run (and unlock it permanently)
	 */
	public void earnInThisRun(String achievementId) {
		boolean wasNew = !isUnlocked(achievementId);
		achievementsEarnedThisRun.add(achievementId);
		unlock(achievementId);

		if (wasNew) {
			// Could trigger notification here
		}
	}

	/**
	 * Mark an achievement as earned in this run (and unlock it permanently)
	 */
	public void earnInThisRun(Achievement achievement) {
		if (achievement != null) {
			earnInThisRun(achievement.id);
		}
	}

	/**
	 * Check all achievements and unlock any that are now earned
	 * Call this at the end of each run
	 */
	public void checkAndUnlockAll(CustomRunStatistics stats, CustomRunConfig config, float score) {
		for (Achievement achievement : Achievement.values()) {
			if (!isUnlocked(achievement) && achievement.isEarned(stats, config, score)) {
				earnInThisRun(achievement);
			}
		}

		// Save after checking all
		if (needsSave) {
			save();
		}
	}

	/**
	 * Get all achievements earned in this run
	 */
	public Set<String> getEarnedThisRun() {
		return new HashSet<>(achievementsEarnedThisRun);
	}

	/**
	 * Get total number of unlocked achievements
	 */
	public static int getUnlockedCount() {
		return unlockedAchievements.size();
	}

	/**
	 * Get total number of achievements
	 */
	public static int getTotalCount() {
		return Achievement.values().length;
	}

	/**
	 * Get unlock percentage (0-100)
	 */
	public static int getUnlockPercentage() {
		int total = getTotalCount();
		if (total == 0)
			return 0;
		return (getUnlockedCount() * 100) / total;
	}

	/**
	 * Get total achievement points earned
	 */
	public static int getTotalPoints() {
		return totalAchievementPoints;
	}

	/**
	 * Recalculate total points from unlocked achievements
	 */
	public static void recalculatePoints() {
		totalAchievementPoints = 0;
		for (String id : unlockedAchievements) {
			Achievement ach = Achievement.getById(id);
			if (ach != null) {
				totalAchievementPoints += ach.getPoints();
			}
		}
	}

	/**
	 * Clear achievements earned in this run (for next run)
	 */
	public void resetForNewRun() {
		achievementsEarnedThisRun.clear();
	}

	/**
	 * Clear all achievements (for debug/reset)
	 */
	public static void clearAll() {
		unlockedAchievements.clear();
		totalAchievementPoints = 0;
		needsSave = true;
		save();
	}

	/**
	 * Get all unlocked achievement IDs
	 */
	public static Set<String> getUnlockedIds() {
		return new HashSet<>(unlockedAchievements);
	}

	// === BUNDLING (Save/Load) ===

	@Override
	public void storeInBundle(Bundle bundle) {
		// Store global unlocked achievements
		String[] unlockedArray = unlockedAchievements.toArray(new String[0]);
		bundle.put("unlocked", unlockedArray);
		bundle.put("points", totalAchievementPoints);

		// Store this run's earned achievements
		String[] earnedArray = achievementsEarnedThisRun.toArray(new String[0]);
		bundle.put("earned_this_run", earnedArray);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		// Restore global unlocked achievements
		if (bundle.contains("unlocked")) {
			String[] unlockedArray = bundle.getStringArray("unlocked");
			unlockedAchievements.clear();
			for (String id : unlockedArray) {
				unlockedAchievements.add(id);
			}
		}

		totalAchievementPoints = bundle.contains("points") ? bundle.getInt("points") : 0;

		// Restore this run's earned achievements
		if (bundle.contains("earned_this_run")) {
			String[] earnedArray = bundle.getStringArray("earned_this_run");
			achievementsEarnedThisRun.clear();
			for (String id : earnedArray) {
				achievementsEarnedThisRun.add(id);
			}
		}

		// Recalculate points to ensure consistency
		recalculatePoints();
	}

	/**
	 * Load achievements from persistent storage
	 * Should be called once at game startup
	 */
	public static void load() {
		try {
			if (FileUtils.getFileHandle(ACHIEVEMENTS_FILE).exists()) {
				Bundle bundle = FileUtils.bundleFromFile(ACHIEVEMENTS_FILE);

				if (bundle.contains("unlocked")) {
					String[] unlockedArray = bundle.getStringArray("unlocked");
					unlockedAchievements.clear();
					for (String id : unlockedArray) {
						unlockedAchievements.add(id);
					}
				}

				// Recalculate points based on current achievement definitions
				recalculatePoints();
				needsSave = false;
			}
		} catch (Exception e) {
			// If loading fails, just use defaults (empty set)
			unlockedAchievements.clear();
			totalAchievementPoints = 0;
		}
	}

	/**
	 * Save achievements to persistent storage
	 * Should be called after each run completes
	 */
	public static void save() {
		try {
			Bundle bundle = new Bundle();

			String[] unlockedArray = unlockedAchievements.toArray(new String[0]);
			bundle.put("unlocked", unlockedArray);
			bundle.put("points", totalAchievementPoints);

			FileUtils.bundleToFile(ACHIEVEMENTS_FILE, bundle);
			needsSave = false;
		} catch (IOException e) {
			// If saving fails, log error but don't crash
			System.err.println("Failed to save achievements: " + e.getMessage());
		}
	}

	/**
	 * Get achievement reward tier based on points
	 */
	public static String getRewardTier() {
		if (totalAchievementPoints >= 2000)
			return "Legendary";
		if (totalAchievementPoints >= 1000)
			return "Master";
		if (totalAchievementPoints >= 500)
			return "Expert";
		if (totalAchievementPoints >= 200)
			return "Veteran";
		if (totalAchievementPoints >= 50)
			return "Adventurer";
		return "Novice";
	}

	/**
	 * Get color for current reward tier
	 */
	public static int getRewardTierColor() {
		if (totalAchievementPoints >= 2000)
			return 0xFF44FF; // Purple
		if (totalAchievementPoints >= 1000)
			return 0xFF8844; // Orange
		if (totalAchievementPoints >= 500)
			return 0xFFFF44; // Yellow
		if (totalAchievementPoints >= 200)
			return 0x44FF44; // Green
		if (totalAchievementPoints >= 50)
			return 0x4488FF; // Blue
		return 0x888888; // Gray
	}
}
