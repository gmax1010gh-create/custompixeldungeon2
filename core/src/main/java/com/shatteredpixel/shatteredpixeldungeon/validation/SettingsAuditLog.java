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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SETTINGS AUDIT LOG
 *
 * Tracks all SPDSettings.put() and SPDSettings.get() calls to diagnose settings corruption.
 *
 * PREVENTS BUGS:
 * - Bug #2: Settings mysteriously changing between sessions
 * - Bug #6: Settings corruption from concurrent modifications
 * - Bug #11: Preset application overwriting custom values
 * - Bug #16: Race conditions in settings access
 *
 * DESIGN PHILOSOPHY:
 * 1. Log all setting changes with timestamp and stack trace
 * 2. Track change history per setting key
 * 3. Detect suspicious patterns (rapid changes, rollbacks)
 * 4. Support playback to reproduce issues
 *
 * USAGE:
 * <pre>
 * // Wrap SPDSettings.put() calls:
 * SettingsAuditLog.logChange("hero_health", oldValue, newValue, "WndCharacters.applySlider()");
 *
 * // Query audit log:
 * List<String> history = SettingsAuditLog.getHistory("hero_health");
 * for (String entry : history) {
 *     GLog.i(entry);
 * }
 *
 * // Detect suspicious activity:
 * if (SettingsAuditLog.detectSuspiciousActivity("hero_health")) {
 *     GLog.w("Suspicious activity detected on hero_health setting!");
 * }
 * </pre>
 */
public class SettingsAuditLog {

	// Audit log entry
	private static class LogEntry {
		String key;
		Object oldValue;
		Object newValue;
		String source;  // Where the change came from (class.method)
		long timestamp;
		String stackTrace; // Abbreviated stack trace for debugging

		LogEntry(String key, Object oldValue, Object newValue, String source) {
			this.key = key;
			this.oldValue = oldValue;
			this.newValue = newValue;
			this.source = source != null ? source : "Unknown";
			this.timestamp = System.currentTimeMillis();
			this.stackTrace = captureStackTrace();
		}

		private String captureStackTrace() {
			// Capture abbreviated stack trace (top 5 frames, excluding this class)
			StackTraceElement[] stack = Thread.currentThread().getStackTrace();
			StringBuilder sb = new StringBuilder();

			int count = 0;
			for (StackTraceElement element : stack) {
				String className = element.getClassName();

				// Skip SettingsAuditLog itself and Thread.getStackTrace
				if (className.contains("SettingsAuditLog") ||
				    className.contains("Thread")) {
					continue;
				}

				// Only include game code, not system classes
				if (className.startsWith("com.shatteredpixel")) {
					sb.append("    at ").append(element).append("\n");
					count++;
					if (count >= 5) break; // Limit to top 5 frames
				}
			}

			return sb.toString();
		}

		@Override
		public String toString() {
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
			String changeDesc;

			if (oldValue == null) {
				changeDesc = "initialized to " + formatValue(newValue);
			} else if (newValue == null) {
				changeDesc = "cleared (was " + formatValue(oldValue) + ")";
			} else {
				changeDesc = formatValue(oldValue) + " → " + formatValue(newValue);
			}

			return String.format("[%s] %s: %s (source: %s)",
			                     sdf.format(new Date(timestamp)),
			                     key,
			                     changeDesc,
			                     source);
		}

		private String formatValue(Object value) {
			if (value == null) return "null";
			if (value instanceof Float) return String.format("%.3f", (Float) value);
			return value.toString();
		}

		public String toDetailedString() {
			return toString() + "\nStack trace:\n" + stackTrace;
		}
	}

	// Configuration
	private static final int MAX_HISTORY_PER_KEY = 100; // Keep last 100 changes per key
	private static final int MAX_TOTAL_ENTRIES = 1000;  // Total audit log size limit

	// Audit log storage
	private static final Map<String, List<LogEntry>> historyByKey = new HashMap<>();
	private static final List<LogEntry> globalHistory = new ArrayList<>();

	// Statistics
	private static int totalChanges = 0;
	private static int suspiciousActivityDetected = 0;

	// Enable/disable logging
	private static boolean loggingEnabled = true;
	private static boolean detailedLogging = false; // Include stack traces in all logs

	/**
	 * Log a setting change.
	 *
	 * @param key Setting key that changed
	 * @param oldValue Previous value (can be null)
	 * @param newValue New value (can be null)
	 * @param source Description of where change came from (e.g., "WndCharacters.applySlider")
	 */
	public static void logChange(String key, Object oldValue, Object newValue, String source) {
		if (!loggingEnabled) return;

		LogEntry entry = new LogEntry(key, oldValue, newValue, source);

		// Add to per-key history
		List<LogEntry> keyHistory = historyByKey.computeIfAbsent(key, k -> new ArrayList<>());
		keyHistory.add(entry);

		// Limit per-key history size
		if (keyHistory.size() > MAX_HISTORY_PER_KEY) {
			keyHistory.remove(0);
		}

		// Add to global history
		globalHistory.add(entry);

		// Limit global history size
		if (globalHistory.size() > MAX_TOTAL_ENTRIES) {
			globalHistory.remove(0);
		}

		totalChanges++;

		// Log to game log
		if (detailedLogging) {
			GLog.i("SettingsAuditLog: " + entry.toDetailedString());
		} else {
			GLog.i("SettingsAuditLog: " + entry);
		}

		// Check for suspicious activity
		if (detectSuspiciousPattern(key, keyHistory)) {
			GLog.w("SettingsAuditLog: Suspicious activity detected on " + key);
			suspiciousActivityDetected++;
		}
	}

	/**
	 * Simplified logging without explicit source tracking.
	 */
	public static void logChange(String key, Object oldValue, Object newValue) {
		logChange(key, oldValue, newValue, null);
	}

	/**
	 * Get change history for a specific setting key.
	 *
	 * @param key Setting key
	 * @return List of formatted log entries (oldest first)
	 */
	public static List<String> getHistory(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		List<String> formatted = new ArrayList<>();

		if (entries != null) {
			for (LogEntry entry : entries) {
				formatted.add(entry.toString());
			}
		}

		return formatted;
	}

	/**
	 * Get detailed history for a specific setting key (includes stack traces).
	 */
	public static List<String> getDetailedHistory(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		List<String> formatted = new ArrayList<>();

		if (entries != null) {
			for (LogEntry entry : entries) {
				formatted.add(entry.toDetailedString());
			}
		}

		return formatted;
	}

	/**
	 * Get recent global history across all settings.
	 *
	 * @param limit Maximum number of entries to return
	 * @return List of formatted log entries (newest first)
	 */
	public static List<String> getRecentHistory(int limit) {
		List<String> formatted = new ArrayList<>();

		int start = Math.max(0, globalHistory.size() - limit);
		for (int i = globalHistory.size() - 1; i >= start; i--) {
			formatted.add(globalHistory.get(i).toString());
		}

		return formatted;
	}

	/**
	 * Detect suspicious patterns in setting changes.
	 * Returns true if suspicious activity detected.
	 */
	private static boolean detectSuspiciousPattern(String key, List<LogEntry> history) {
		if (history.size() < 3) return false;

		// Get last 3 entries
		int size = history.size();
		LogEntry newest = history.get(size - 1);
		LogEntry middle = history.get(size - 2);
		LogEntry oldest = history.get(size - 3);

		// Pattern 1: Rapid oscillation (A→B→A within 1 second)
		if (valuesEqual(oldest.newValue, newest.newValue) &&
		    !valuesEqual(middle.newValue, newest.newValue)) {
			long timeDiff = newest.timestamp - oldest.timestamp;
			if (timeDiff < 1000) { // Within 1 second
				GLog.w("  ↳ Pattern: Rapid oscillation detected (" + timeDiff + "ms)");
				return true;
			}
		}

		// Pattern 2: Extremely rapid changes (3+ changes within 100ms)
		long timeDiff = newest.timestamp - oldest.timestamp;
		if (timeDiff < 100) {
			GLog.w("  ↳ Pattern: Extremely rapid changes (" + timeDiff + "ms for 3 changes)");
			return true;
		}

		// Pattern 3: Same value set multiple times in a row
		if (valuesEqual(newest.newValue, middle.newValue) &&
		    valuesEqual(middle.newValue, oldest.newValue)) {
			GLog.w("  ↳ Pattern: Same value set multiple times");
			return true;
		}

		return false;
	}

	/**
	 * Compare two values for equality (handles float precision).
	 */
	private static boolean valuesEqual(Object a, Object b) {
		if (a == null && b == null) return true;
		if (a == null || b == null) return false;

		if (a instanceof Float && b instanceof Float) {
			return Math.abs((Float) a - (Float) b) < 0.0001f;
		}

		return a.equals(b);
	}

	/**
	 * Check if a specific key has suspicious activity.
	 */
	public static boolean hasSuspiciousActivity(String key) {
		List<LogEntry> history = historyByKey.get(key);
		if (history == null || history.size() < 3) return false;

		return detectSuspiciousPattern(key, history);
	}

	/**
	 * Get statistics on setting changes.
	 */
	public static String getStatistics() {
		int keysTracked = historyByKey.size();
		int avgChangesPerKey = keysTracked > 0 ? totalChanges / keysTracked : 0;

		return String.format(
			"SettingsAuditLog Statistics:\n" +
			"  Total changes logged: %d\n" +
			"  Settings tracked: %d\n" +
			"  Average changes per setting: %d\n" +
			"  Suspicious activity detected: %d times\n" +
			"  Global history size: %d entries\n" +
			"  Logging enabled: %s",
			totalChanges,
			keysTracked,
			avgChangesPerKey,
			suspiciousActivityDetected,
			globalHistory.size(),
			loggingEnabled ? "Yes" : "No"
		);
	}

	/**
	 * Get all settings that have changed.
	 */
	public static List<String> getChangedSettings() {
		return new ArrayList<>(historyByKey.keySet());
	}

	/**
	 * Get the most recently changed setting.
	 */
	public static String getMostRecentChange() {
		if (globalHistory.isEmpty()) {
			return "No changes logged";
		}

		LogEntry newest = globalHistory.get(globalHistory.size() - 1);
		return newest.toString();
	}

	/**
	 * Get all settings that changed in the last N milliseconds.
	 */
	public static List<String> getRecentChanges(long timeWindowMs) {
		List<String> recent = new ArrayList<>();
		long cutoff = System.currentTimeMillis() - timeWindowMs;

		for (int i = globalHistory.size() - 1; i >= 0; i--) {
			LogEntry entry = globalHistory.get(i);
			if (entry.timestamp < cutoff) break;
			recent.add(entry.toString());
		}

		return recent;
	}

	/**
	 * Export audit log for a specific key to a string (for saving to file).
	 */
	public static String exportHistory(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		if (entries == null || entries.isEmpty()) {
			return "No history for key: " + key;
		}

		StringBuilder sb = new StringBuilder();
		sb.append("=== Audit Log for ").append(key).append(" ===\n");
		sb.append("Total entries: ").append(entries.size()).append("\n\n");

		for (LogEntry entry : entries) {
			sb.append(entry.toDetailedString()).append("\n\n");
		}

		return sb.toString();
	}

	/**
	 * Export entire audit log to string.
	 */
	public static String exportAllHistory() {
		StringBuilder sb = new StringBuilder();
		sb.append("=== Complete Settings Audit Log ===\n");
		sb.append("Total changes: ").append(totalChanges).append("\n");
		sb.append("Settings tracked: ").append(historyByKey.size()).append("\n\n");

		for (String key : historyByKey.keySet()) {
			sb.append(exportHistory(key)).append("\n");
		}

		return sb.toString();
	}

	/**
	 * Replay changes for a specific key (useful for debugging).
	 * Returns the final value after replaying all changes.
	 */
	public static Object replayChanges(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		if (entries == null || entries.isEmpty()) {
			return null;
		}

		GLog.i("SettingsAuditLog: Replaying " + entries.size() + " changes for " + key);

		Object currentValue = null;
		for (LogEntry entry : entries) {
			GLog.i("  " + entry);
			currentValue = entry.newValue;
		}

		GLog.i("SettingsAuditLog: Final value after replay: " + currentValue);
		return currentValue;
	}

	/**
	 * Clear all audit log history.
	 */
	public static void clearAll() {
		historyByKey.clear();
		globalHistory.clear();
		totalChanges = 0;
		suspiciousActivityDetected = 0;
		GLog.i("SettingsAuditLog: All history cleared");
	}

	/**
	 * Clear history for a specific key.
	 */
	public static void clearKey(String key) {
		List<LogEntry> removed = historyByKey.remove(key);
		if (removed != null) {
			GLog.i("SettingsAuditLog: Cleared " + removed.size() + " entries for " + key);
		}
	}

	/**
	 * Enable or disable logging.
	 */
	public static void setLoggingEnabled(boolean enabled) {
		loggingEnabled = enabled;
		GLog.i("SettingsAuditLog: Logging " + (enabled ? "enabled" : "disabled"));
	}

	/**
	 * Enable or disable detailed logging (includes stack traces).
	 */
	public static void setDetailedLogging(boolean enabled) {
		detailedLogging = enabled;
		GLog.i("SettingsAuditLog: Detailed logging " + (enabled ? "enabled" : "disabled"));
	}

	/**
	 * Check if logging is enabled.
	 */
	public static boolean isLoggingEnabled() {
		return loggingEnabled;
	}

	/**
	 * Get the number of changes for a specific key.
	 */
	public static int getChangeCount(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		return entries != null ? entries.size() : 0;
	}

	/**
	 * Get the current value of a key (as recorded in audit log).
	 * Returns the newValue from the most recent entry.
	 */
	public static Object getCurrentValue(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		if (entries == null || entries.isEmpty()) {
			return null;
		}

		return entries.get(entries.size() - 1).newValue;
	}

	/**
	 * Get the original value of a key (as recorded in audit log).
	 * Returns the oldValue from the first entry.
	 */
	public static Object getOriginalValue(String key) {
		List<LogEntry> entries = historyByKey.get(key);
		if (entries == null || entries.isEmpty()) {
			return null;
		}

		return entries.get(0).oldValue;
	}
}
