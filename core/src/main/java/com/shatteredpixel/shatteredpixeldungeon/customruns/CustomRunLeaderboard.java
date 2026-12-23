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
import java.util.Collections;
import java.util.Comparator;

/**
 * Local leaderboard system for custom and randomizer runs.
 * Stores top 50 runs per mode with filtering by config hash for fair comparison.
 */
public class CustomRunLeaderboard {

	private static final String CUSTOM_LEADERBOARD_FILE = "customrun_leaderboard.dat";
	private static final String RANDOMIZER_LEADERBOARD_FILE = "randomizer_leaderboard.dat";
	private static final int MAX_ENTRIES = 50;

	private static String loadedFile = null;

	// All leaderboard entries (sorted by score descending)
	private static ArrayList<LeaderboardEntry> allEntries = new ArrayList<>();

	private static String getLeaderboardFile() {
		try {
			if (SPDSettings.randomizerMode() || Dungeon.isRandomizerRun()) {
				return RANDOMIZER_LEADERBOARD_FILE;
			}
		} catch (Throwable ignored) {
			// Safe in unit tests without GDX preferences initialized
		}
		return CUSTOM_LEADERBOARD_FILE;
	}

	private static void ensureLoaded() {
		String target = getLeaderboardFile();
		if (loadedFile == null || !target.equals(loadedFile)) {
			load();
		}
	}

	public static void unload() {
		allEntries.clear();
		loadedFile = null;
	}

	// === LEADERBOARD ENTRY ===

	public static class LeaderboardEntry implements Bundlable {
		public int score;
		public int depth;
		public boolean won;
		public boolean ascended;
		public long timestamp;
		public String configHash;
		public String heroClass;
		public int enemiesSlain;
		public int turnsPlayed;
		public float duration; // in seconds

		// Optional: key stats for display
		public int damageTaken;
		public int damageDealt;

		public LeaderboardEntry() {
			// Empty constructor for Bundle restoration
		}

		public LeaderboardEntry(int score, CustomRunConfig config, CustomRunStatistics stats, String heroClass) {
			this.score = score;
			this.depth = stats.deepestFloor;
			this.won = stats.gameWon;
			this.ascended = stats.ascended;
			this.timestamp = System.currentTimeMillis();
			this.configHash = config.generateConfigHash();
			this.heroClass = heroClass;
			this.enemiesSlain = stats.enemiesSlain;
			this.turnsPlayed = stats.turnsTaken;
			this.duration = stats.duration;
			this.damageTaken = stats.damageTaken;
			this.damageDealt = stats.damageDealt;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("score", score);
			bundle.put("depth", depth);
			bundle.put("won", won);
			bundle.put("ascended", ascended);
			bundle.put("timestamp", timestamp);
			bundle.put("configHash", configHash);
			bundle.put("heroClass", heroClass);
			bundle.put("slain", enemiesSlain);
			bundle.put("turns", turnsPlayed);
			bundle.put("duration", duration);
			bundle.put("dmgTaken", damageTaken);
			bundle.put("dmgDealt", damageDealt);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			score = bundle.contains("score") ? bundle.getInt("score") : 0;
			depth = bundle.contains("depth") ? bundle.getInt("depth") : 0;
			won = bundle.contains("won") && bundle.getBoolean("won");
			ascended = bundle.contains("ascended") && bundle.getBoolean("ascended");
			timestamp = bundle.contains("timestamp") ? bundle.getLong("timestamp") : 0L;
			configHash = bundle.contains("configHash") ? bundle.getString("configHash") : "";
			heroClass = bundle.contains("heroClass") ? bundle.getString("heroClass") : "WARRIOR";
			enemiesSlain = bundle.contains("slain") ? bundle.getInt("slain") : 0;
			turnsPlayed = bundle.contains("turns") ? bundle.getInt("turns") : 0;
			duration = bundle.contains("duration") ? bundle.getFloat("duration") : 0f;
			damageTaken = bundle.contains("dmgTaken") ? bundle.getInt("dmgTaken") : 0;
			damageDealt = bundle.contains("dmgDealt") ? bundle.getInt("dmgDealt") : 0;
		}

		/**
		 * Get formatted date string for display.
		 */
		public String getFormattedDate() {
			java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm");
			return sdf.format(new java.util.Date(timestamp));
		}

		/**
		 * Get formatted duration string.
		 */
		public String getFormattedDuration() {
			int hours = (int) (duration / 3600);
			int minutes = (int) ((duration % 3600) / 60);
			int seconds = (int) (duration % 60);

			if (hours > 0) {
				return String.format("%dh %dm", hours, minutes);
			} else if (minutes > 0) {
				return String.format("%dm %ds", minutes, seconds);
			} else {
				return String.format("%ds", seconds);
			}
		}

		/**
		 * Get victory status as string.
		 */
		public String getVictoryStatus() {
			if (ascended) {
				return "Ascended";
			} else if (won) {
				return "Victory";
			} else {
				return "Depth " + depth;
			}
		}
	}

	// === PUBLIC API ===

	/**
	 * Submit a new score to the leaderboard.
	 * @return true if score made it into top 50, false otherwise
	 */
	public static boolean submitScore(int score, CustomRunConfig config, CustomRunStatistics stats, String heroClass) {
		ensureLoaded();
		LeaderboardEntry entry = new LeaderboardEntry(score, config, stats, heroClass);

		allEntries.add(entry);
		sortEntries();

		// Trim to max size
		if (allEntries.size() > MAX_ENTRIES) {
			allEntries = new ArrayList<>(allEntries.subList(0, MAX_ENTRIES));
		}

		save();

		// Return true if this entry is in the top 50
		return allEntries.contains(entry);
	}

	/**
	 * Get all leaderboard entries (sorted by score).
	 */
	public static ArrayList<LeaderboardEntry> getAllEntries() {
		ensureLoaded();
		return new ArrayList<>(allEntries);
	}

	/**
	 * Get leaderboard entries filtered by config hash.
	 * Allows comparing runs with identical settings.
	 */
	public static ArrayList<LeaderboardEntry> getEntriesByConfig(String configHash) {
		ensureLoaded();
		ArrayList<LeaderboardEntry> filtered = new ArrayList<>();
		if (configHash == null) return filtered;
		for (LeaderboardEntry entry : allEntries) {
			if (configHash.equals(entry.configHash)) {
				filtered.add(entry);
			}
		}
		return filtered;
	}

	/**
	 * Get only winning runs.
	 */
	public static ArrayList<LeaderboardEntry> getWinningEntries() {
		ensureLoaded();
		ArrayList<LeaderboardEntry> filtered = new ArrayList<>();
		for (LeaderboardEntry entry : allEntries) {
			if (entry.won) {
				filtered.add(entry);
			}
		}
		return filtered;
	}

	/**
	 * Get only ascended runs.
	 */
	public static ArrayList<LeaderboardEntry> getAscendedEntries() {
		ensureLoaded();
		ArrayList<LeaderboardEntry> filtered = new ArrayList<>();
		for (LeaderboardEntry entry : allEntries) {
			if (entry.ascended) {
				filtered.add(entry);
			}
		}
		return filtered;
	}

	/**
	 * Get entries for a specific hero class.
	 */
	public static ArrayList<LeaderboardEntry> getEntriesByClass(String heroClass) {
		ensureLoaded();
		ArrayList<LeaderboardEntry> filtered = new ArrayList<>();
		if (heroClass == null) return filtered;
		for (LeaderboardEntry entry : allEntries) {
			if (heroClass.equals(entry.heroClass)) {
				filtered.add(entry);
			}
		}
		return filtered;
	}

	/**
	 * Get rank of a specific score.
	 * @return 1-based rank, or -1 if not found
	 */
	public static int getRank(int score) {
		ensureLoaded();
		for (int i = 0; i < allEntries.size(); i++) {
			if (allEntries.get(i).score == score) {
				return i + 1;
			}
		}
		return -1;
	}

	/**
	 * Get the highest score on the leaderboard.
	 */
	public static int getHighestScore() {
		ensureLoaded();
		if (allEntries.isEmpty()) {
			return 0;
		}
		return allEntries.get(0).score;
	}

	/**
	 * Get the lowest score in top 50.
	 */
	public static int getLowestTopScore() {
		ensureLoaded();
		if (allEntries.isEmpty()) {
			return 0;
		}
		return allEntries.get(allEntries.size() - 1).score;
	}

	/**
	 * Check if a score would make it into the top 50.
	 */
	public static boolean wouldQualify(int score) {
		ensureLoaded();
		if (allEntries.size() < MAX_ENTRIES) {
			return true;
		}
		return score > getLowestTopScore();
	}

	/**
	 * Get statistics about the leaderboard.
	 */
	public static LeaderboardStats getStats() {
		ensureLoaded();
		return new LeaderboardStats();
	}

	public static class LeaderboardStats {
		public int totalEntries;
		public int totalWins;
		public int totalAscensions;
		public int highestScore;
		public int averageScore;
		public int deepestFloor;

		public LeaderboardStats() {
			totalEntries = allEntries.size();
			totalWins = 0;
			totalAscensions = 0;
			highestScore = 0;
			int scoreSum = 0;
			deepestFloor = 0;

			for (LeaderboardEntry entry : allEntries) {
				if (entry.won) totalWins++;
				if (entry.ascended) totalAscensions++;
				if (entry.score > highestScore) highestScore = entry.score;
				if (entry.depth > deepestFloor) deepestFloor = entry.depth;
				scoreSum += entry.score;
			}

			averageScore = totalEntries > 0 ? scoreSum / totalEntries : 0;
		}

		@Override
		public String toString() {
			return String.format(
				"Leaderboard Statistics:\n" +
				"Total Entries: %d\n" +
				"Victories: %d\n" +
				"Ascensions: %d\n" +
				"Highest Score: %d\n" +
				"Average Score: %d\n" +
				"Deepest Floor: %d",
				totalEntries, totalWins, totalAscensions,
				highestScore, averageScore, deepestFloor
			);
		}
	}

	/**
	 * Clear all leaderboard entries (for testing or reset).
	 */
	public static void clear() {
		ensureLoaded();
		allEntries.clear();
		save();
	}

	/**
	 * Remove entries older than a certain timestamp.
	 */
	public static void pruneOldEntries(long cutoffTimestamp) {
		ensureLoaded();
		ArrayList<LeaderboardEntry> pruned = new ArrayList<>();
		for (LeaderboardEntry entry : allEntries) {
			if (entry.timestamp >= cutoffTimestamp) {
				pruned.add(entry);
			}
		}
		allEntries = pruned;
		save();
	}

	// === PERSISTENCE ===

	/**
	 * Save leaderboard to file for the active mode.
	 */
	public static void save() {
		String file = loadedFile != null ? loadedFile : getLeaderboardFile();
		try {
			Bundle bundle = new Bundle();

			bundle.put("entry_count", allEntries.size());
			for (int i = 0; i < allEntries.size(); i++) {
				Bundle entryBundle = new Bundle();
				allEntries.get(i).storeInBundle(entryBundle);
				bundle.put("entry_" + i, entryBundle);
			}

			FileUtils.bundleToFile(file, bundle);
			loadedFile = file;

		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	/**
	 * Load leaderboard from file for the active mode.
	 */
	public static void load() {
		String file = getLeaderboardFile();
		loadedFile = file;
		try {
			if (!FileUtils.fileExists(file)) {
				allEntries.clear();
				return;
			}

			Bundle bundle = FileUtils.bundleFromFile(file);

			int count = bundle.contains("entry_count") ? bundle.getInt("entry_count") : 0;
			allEntries.clear();

			for (int i = 0; i < count; i++) {
				if (bundle.contains("entry_" + i)) {
					LeaderboardEntry entry = new LeaderboardEntry();
					entry.restoreFromBundle(bundle.getBundle("entry_" + i));
					allEntries.add(entry);
				}
			}

			sortEntries();

		} catch (IOException e) {
			allEntries.clear();
			e.printStackTrace();
		}
	}

	/**
	 * Sort entries by score (descending).
	 */
	private static void sortEntries() {
		Collections.sort(allEntries, new Comparator<LeaderboardEntry>() {
			@Override
			public int compare(LeaderboardEntry a, LeaderboardEntry b) {
				int scoreCompare = Integer.compare(b.score, a.score);
				if (scoreCompare != 0) {
					return scoreCompare;
				}
				return Long.compare(b.timestamp, a.timestamp);
			}
		});
	}

	/**
	 * Get formatted leaderboard as string (for debug/console).
	 */
	public static String getFormattedLeaderboard(int topN) {
		ensureLoaded();
		StringBuilder sb = new StringBuilder();
		sb.append("=== LEADERBOARD ===\n");
		sb.append(String.format("%-4s %-10s %-12s %-15s %-10s\n",
			"Rank", "Score", "Hero", "Status", "Date"));
		sb.append("================================================\n");

		int count = Math.min(topN, allEntries.size());
		for (int i = 0; i < count; i++) {
			LeaderboardEntry entry = allEntries.get(i);
			sb.append(String.format("%-4d %-10d %-12s %-15s %-10s\n",
				i + 1,
				entry.score,
				entry.heroClass,
				entry.getVictoryStatus(),
				entry.getFormattedDate()
			));
		}

		return sb.toString();
	}
}
