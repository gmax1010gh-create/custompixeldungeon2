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

package com.shatteredpixel.shatteredpixeldungeon.validation;

import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * FLOAT PRECISION MONITOR
 *
 * Detects and logs precision loss during float/int conversions.
 * Essential for debugging slider multiplier bugs.
 *
 * PREVENTS BUGS:
 * - Bug #4: Precision loss in float/int slider conversions
 * - Bug #9: Rounding errors accumulating over multiple conversions
 * - Bug #15: Settings corrupted by bad multiplier values
 *
 * DESIGN PHILOSOPHY:
 * 1. Log all float→int→float conversions with before/after values
 * 2. Calculate precision loss percentage
 * 3. Alert when loss exceeds threshold
 * 4. Suggest better multiplier values to minimize loss
 *
 * USAGE:
 * <pre>
 * // In slider code:
 * float original = 1.5f;
 * int sliderValue = (int)(original * 100); // 150
 * float restored = sliderValue / 100.0f;   // 1.5f
 *
 * FloatPrecisionMonitor.logConversion("hero_health", original, sliderValue, 100, restored);
 * // Logs: "hero_health: 1.5 → 150 → 1.5 (0.0% loss) ✓"
 *
 * // Bad example:
 * float original = 1.333f;
 * int sliderValue = (int)(original * 100); // 133
 * float restored = sliderValue / 100.0f;   // 1.33f (lost 0.003!)
 *
 * FloatPrecisionMonitor.logConversion("hero_health", original, sliderValue, 100, restored);
 * // Logs: "hero_health: 1.333 → 133 → 1.33 (0.225% loss) ⚠ PRECISION LOSS"
 * // Suggests: "Use multiplier 1000 instead of 100 to reduce loss"
 * </pre>
 */
public class FloatPrecisionMonitor {

	// Precision loss tracking
	private static class ConversionRecord {
		String key;
		float original;
		int intermediate;
		int multiplier;
		float restored;
		double lossPercent;
		long timestamp;

		ConversionRecord(String key, float original, int intermediate, int multiplier, float restored) {
			this.key = key;
			this.original = original;
			this.intermediate = intermediate;
			this.multiplier = multiplier;
			this.restored = restored;
			this.lossPercent = calculateLoss(original, restored);
			this.timestamp = System.currentTimeMillis();
		}

		private double calculateLoss(float original, float restored) {
			if (original == 0) return 0;
			return Math.abs(original - restored) / Math.abs(original) * 100.0;
		}

		@Override
		public String toString() {
			String status = lossPercent > LOSS_THRESHOLD_PERCENT ? "⚠ PRECISION LOSS" : "✓";
			return String.format("%s: %.6f → %d (×%d) → %.6f (%.3f%% loss) %s",
			                     key, original, intermediate, multiplier, restored, lossPercent, status);
		}
	}

	// Configuration
	private static final double LOSS_THRESHOLD_PERCENT = 0.1; // Alert if loss > 0.1%
	private static final int MAX_HISTORY = 100; // Keep last 100 conversions

	// History of conversions
	private static final List<ConversionRecord> conversionHistory = new ArrayList<>();

	// Statistics per setting key
	private static final Map<String, Stats> statsByKey = new HashMap<>();

	private static class Stats {
		int totalConversions = 0;
		int lossyConversions = 0;
		double maxLoss = 0;
		double totalLoss = 0;
	}

	// Enable/disable logging
	private static boolean loggingEnabled = true;
	private static boolean detailedLogging = false; // Log even successful conversions

	/**
	 * Log a float→int→float conversion and check for precision loss.
	 *
	 * @param key Setting key being converted
	 * @param original Original float value
	 * @param intermediate Intermediate int value (original * multiplier)
	 * @param multiplier Multiplier used for conversion
	 * @param restored Restored float value (intermediate / multiplier)
	 */
	public static void logConversion(String key, float original, int intermediate, int multiplier, float restored) {
		if (!loggingEnabled) return;

		ConversionRecord record = new ConversionRecord(key, original, intermediate, multiplier, restored);

		// Add to history (limit size)
		conversionHistory.add(record);
		if (conversionHistory.size() > MAX_HISTORY) {
			conversionHistory.remove(0);
		}

		// Update statistics
		Stats stats = statsByKey.computeIfAbsent(key, k -> new Stats());
		stats.totalConversions++;
		stats.totalLoss += record.lossPercent;
		if (record.lossPercent > stats.maxLoss) {
			stats.maxLoss = record.lossPercent;
		}
		if (record.lossPercent > LOSS_THRESHOLD_PERCENT) {
			stats.lossyConversions++;
		}

		// Log if precision loss detected
		if (record.lossPercent > LOSS_THRESHOLD_PERCENT) {
			GLog.w("FloatPrecisionMonitor: " + record);

			// Suggest better multiplier
			int suggestedMultiplier = suggestBetterMultiplier(original, multiplier);
			if (suggestedMultiplier != multiplier) {
				GLog.w("  ↳ Suggestion: Use multiplier " + suggestedMultiplier +
				       " instead of " + multiplier + " to reduce precision loss");
			}
		} else if (detailedLogging) {
			GLog.i("FloatPrecisionMonitor: " + record);
		}
	}

	/**
	 * Simplified logging for float→int→float roundtrip.
	 */
	public static void logRoundtrip(String key, float original, float restored) {
		// Assume multiplier of 100 (common for percentage sliders)
		int intermediate = Math.round(original * 100);
		logConversion(key, original, intermediate, 100, restored);
	}

	/**
	 * Check if a specific value will lose precision with a given multiplier.
	 *
	 * @param value Float value to test
	 * @param multiplier Multiplier to use
	 * @return true if precision will be lost
	 */
	public static boolean willLosePrecision(float value, int multiplier) {
		if (value == 0f || multiplier == 0) return false;
		int intermediate = (int) (value * multiplier);
		float restored = intermediate / (float) multiplier;
		double loss = Math.abs(value - restored) / Math.abs(value) * 100.0;
		return loss > LOSS_THRESHOLD_PERCENT;
	}

	/**
	 * Suggest a better multiplier for a value to minimize precision loss.
	 *
	 * @param value Float value to convert
	 * @param currentMultiplier Current multiplier
	 * @return Suggested multiplier (may be same as current if already optimal)
	 */
	public static int suggestBetterMultiplier(float value, int currentMultiplier) {
		// Try common multipliers: 10, 100, 1000, 10000
		int[] candidates = {10, 100, 1000, 10000};

		int bestMultiplier = currentMultiplier;
		double bestLoss = calculateLoss(value, currentMultiplier);

		for (int candidate : candidates) {
			double loss = calculateLoss(value, candidate);
			if (loss < bestLoss) {
				bestLoss = loss;
				bestMultiplier = candidate;
			}
		}

		return bestMultiplier;
	}

	/**
	 * Calculate precision loss for a value with a given multiplier.
	 */
	private static double calculateLoss(float value, int multiplier) {
		if (value == 0) return 0;
		int intermediate = (int) (value * multiplier);
		float restored = intermediate / (float) multiplier;
		return Math.abs(value - restored) / Math.abs(value) * 100.0;
	}

	/**
	 * Get optimal multiplier for a range of values.
	 * Useful for slider configuration - finds multiplier that minimizes worst-case loss.
	 *
	 * @param minValue Minimum value in range
	 * @param maxValue Maximum value in range
	 * @param step Step size between values
	 * @return Optimal multiplier
	 */
	public static int getOptimalMultiplier(float minValue, float maxValue, float step) {
		int[] candidates = {10, 100, 1000, 10000};

		int bestMultiplier = 100; // Default
		double bestWorstLoss = Double.MAX_VALUE;

		for (int candidate : candidates) {
			double worstLoss = 0;

			// Test all values in range
			for (float value = minValue; value <= maxValue; value += step) {
				double loss = calculateLoss(value, candidate);
				if (loss > worstLoss) {
					worstLoss = loss;
				}
			}

			if (worstLoss < bestWorstLoss) {
				bestWorstLoss = worstLoss;
				bestMultiplier = candidate;
			}
		}

		GLog.i("FloatPrecisionMonitor: Optimal multiplier for range [" + minValue + ", " +
		       maxValue + "] step " + step + " is " + bestMultiplier +
		       " (worst-case loss: " + String.format("%.3f", bestWorstLoss) + "%)");

		return bestMultiplier;
	}

	/**
	 * Get statistics for a specific setting key.
	 */
	public static String getStatistics(String key) {
		Stats stats = statsByKey.get(key);
		if (stats == null) {
			return "No conversions recorded for " + key;
		}

		double avgLoss = stats.totalConversions > 0 ? stats.totalLoss / stats.totalConversions : 0;
		double lossyPercent = stats.totalConversions > 0 ?
			(stats.lossyConversions * 100.0 / stats.totalConversions) : 0;

		return String.format(
			"%s Statistics:\n" +
			"  Total conversions: %d\n" +
			"  Lossy conversions: %d (%.1f%%)\n" +
			"  Average loss: %.3f%%\n" +
			"  Maximum loss: %.3f%%",
			key,
			stats.totalConversions,
			stats.lossyConversions,
			lossyPercent,
			avgLoss,
			stats.maxLoss
		);
	}

	/**
	 * Get overall statistics across all settings.
	 */
	public static String getOverallStatistics() {
		int totalConversions = 0;
		int totalLossy = 0;
		double maxLoss = 0;

		for (Stats stats : statsByKey.values()) {
			totalConversions += stats.totalConversions;
			totalLossy += stats.lossyConversions;
			if (stats.maxLoss > maxLoss) {
				maxLoss = stats.maxLoss;
			}
		}

		double lossyPercent = totalConversions > 0 ? (totalLossy * 100.0 / totalConversions) : 0;

		return String.format(
			"FloatPrecisionMonitor Overall Statistics:\n" +
			"  Total conversions: %d\n" +
			"  Lossy conversions: %d (%.1f%%)\n" +
			"  Maximum loss detected: %.3f%%\n" +
			"  Settings tracked: %d\n" +
			"  Loss threshold: %.3f%%",
			totalConversions,
			totalLossy,
			lossyPercent,
			maxLoss,
			statsByKey.size(),
			LOSS_THRESHOLD_PERCENT
		);
	}

	/**
	 * Get recent conversion history.
	 *
	 * @param limit Maximum number of entries to return
	 * @return List of recent conversions (newest first)
	 */
	public static List<String> getRecentHistory(int limit) {
		List<String> history = new ArrayList<>();

		int start = Math.max(0, conversionHistory.size() - limit);
		for (int i = conversionHistory.size() - 1; i >= start; i--) {
			history.add(conversionHistory.get(i).toString());
		}

		return history;
	}

	/**
	 * Get all conversions that had precision loss.
	 */
	public static List<String> getLossyConversions() {
		List<String> lossy = new ArrayList<>();

		for (ConversionRecord record : conversionHistory) {
			if (record.lossPercent > LOSS_THRESHOLD_PERCENT) {
				lossy.add(record.toString());
			}
		}

		return lossy;
	}

	/**
	 * Clear all history and statistics.
	 */
	public static void clearAll() {
		conversionHistory.clear();
		statsByKey.clear();
	}

	/**
	 * Enable or disable logging.
	 */
	public static void setLoggingEnabled(boolean enabled) {
		loggingEnabled = enabled;
	}

	/**
	 * Enable or disable detailed logging (logs even successful conversions).
	 */
	public static void setDetailedLogging(boolean enabled) {
		detailedLogging = enabled;
	}

	/**
	 * Check if logging is enabled.
	 */
	public static boolean isLoggingEnabled() {
		return loggingEnabled;
	}

	/**
	 * Get current loss threshold percentage.
	 */
	public static double getLossThreshold() {
		return LOSS_THRESHOLD_PERCENT;
	}

	/**
	 * Test a multiplier with sample values and report precision loss.
	 * Useful for tuning slider multipliers during development.
	 */
	public static void testMultiplier(int multiplier, float... testValues) {
		GLog.i("FloatPrecisionMonitor: Testing multiplier " + multiplier + " with " + testValues.length + " values:");

		double maxLoss = 0;
		int lossyCount = 0;

		for (float value : testValues) {
			int intermediate = (int) (value * multiplier);
			float restored = multiplier != 0 ? intermediate / (float) multiplier : 0f;
			double loss = value == 0f ? 0.0 : (Math.abs(value - restored) / Math.abs(value) * 100.0);

			if (loss > LOSS_THRESHOLD_PERCENT) {
				lossyCount++;
			}
			if (loss > maxLoss) {
				maxLoss = loss;
			}

			String status = loss > LOSS_THRESHOLD_PERCENT ? "⚠" : "✓";
			GLog.i(String.format("  %.6f → %d → %.6f (%.3f%% loss) %s",
			                     value, intermediate, restored, loss, status));
		}

		GLog.i(String.format("Summary: %d/%d values lossy, max loss: %.3f%%",
		                     lossyCount, testValues.length, maxLoss));
	}
}
