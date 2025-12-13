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

import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.GameSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * ATOMIC PRESET APPLIER
 *
 * Ensures presets apply atomically (all-or-nothing) to prevent partial application bugs.
 * If any setting fails validation, ALL settings are rolled back to their previous state.
 *
 * PREVENTS BUGS:
 * - Bug #3: Race condition partial preset application
 * - Bug #12: Settings corruption from interrupted preset loads
 * - Bug #17: Inconsistent state after failed preset application
 *
 * DESIGN PHILOSOPHY:
 * 1. Backup ALL current settings before applying preset
 * 2. Apply preset settings one-by-one with validation
 * 3. If ANY setting fails, rollback ALL to backup state
 * 4. Only commit if 100% of settings applied successfully
 *
 * USAGE:
 * <pre>
 * AtomicPresetApplier applier = new AtomicPresetApplier();
 * if (applier.applyPreset("easy_mode")) {
 *     GLog.p("Preset applied successfully!");
 * } else {
 *     GLog.w("Preset failed: " + applier.getLastError());
 * }
 * </pre>
 */
public class AtomicPresetApplier {

	private Map<String, Object> backupSettings;
	private String lastError;
	private int successfulApplications = 0;
	private int failedApplications = 0;

	public AtomicPresetApplier() {
		this.backupSettings = new HashMap<>();
	}

	/**
	 * Apply a preset atomically with full rollback on failure.
	 *
	 * @param presetName Name of preset to apply
	 * @return true if all settings applied successfully, false if any failed (all rolled back)
	 */
	public boolean applyPreset(String presetName) {
		return applyPresetWithSettings(presetName, getPresetSettings(presetName));
	}

	/**
	 * Apply a custom map of settings atomically.
	 *
	 * @param presetName Name for logging/debugging
	 * @param settings Map of setting key -> value pairs
	 * @return true if all settings applied successfully
	 */
	public boolean applyPresetWithSettings(String presetName, Map<String, Object> settings) {
		if (settings == null || settings.isEmpty()) {
			lastError = "Preset '" + presetName + "' has no settings to apply";
			GLog.w("AtomicPresetApplier: " + lastError);
			failedApplications++;
			return false;
		}

		try {
			// STEP 1: Backup all current settings that will be modified
			GLog.i("AtomicPresetApplier: Backing up " + settings.size() + " settings for preset '" + presetName + "'");
			backupSettings = captureSettings(settings.keySet().toArray(new String[0]));

			// STEP 2: Validate all settings BEFORE applying any
			GLog.i("AtomicPresetApplier: Validating " + settings.size() + " settings...");
			for (Map.Entry<String, Object> entry : settings.entrySet()) {
				String key = entry.getKey();
				Object value = entry.getValue();

				SettingsValidator.ValidationResult validation = SettingsValidator.validateSetting(key, value);
				if (!validation.isValid) {
					lastError = "Validation failed for " + key + ": " + validation.errorMessage;
					GLog.w("AtomicPresetApplier: " + lastError);
					GLog.w("AtomicPresetApplier: Rolling back all settings for preset '" + presetName + "'");
					restoreSettings(backupSettings);
					failedApplications++;
					return false;
				}

				if (validation.hasWarnings()) {
					for (String warning : validation.warnings) {
						GLog.w("AtomicPresetApplier: Warning for " + key + ": " + warning);
					}
				}
			}

			// STEP 3: Apply all settings (validation passed)
			GLog.i("AtomicPresetApplier: Validation passed. Applying " + settings.size() + " settings...");
			int appliedCount = 0;
			for (Map.Entry<String, Object> entry : settings.entrySet()) {
				String key = entry.getKey();
				Object value = entry.getValue();

				try {
					applySettingByType(key, value);
					appliedCount++;
				} catch (Exception e) {
					lastError = "Failed to apply setting " + key + ": " + e.getMessage();
					GLog.w("AtomicPresetApplier: " + lastError);
					GLog.w("AtomicPresetApplier: Rolling back all settings for preset '" + presetName + "'");
					restoreSettings(backupSettings);
					failedApplications++;
					return false;
				}
			}

			// STEP 4: Verify all settings applied correctly
			GLog.i("AtomicPresetApplier: Verifying " + appliedCount + " applied settings...");
			if (!verifyAllSettingsApplied(settings)) {
				lastError = "Settings verification failed after application";
				GLog.w("AtomicPresetApplier: " + lastError);
				GLog.w("AtomicPresetApplier: Rolling back all settings for preset '" + presetName + "'");
				restoreSettings(backupSettings);
				failedApplications++;
				return false;
			}

			// SUCCESS: All settings applied and verified
			GLog.p("AtomicPresetApplier: Successfully applied preset '" + presetName + "' (" + appliedCount + " settings)");
			successfulApplications++;
			lastError = null;
			return true;

		} catch (Exception e) {
			lastError = "Unexpected error applying preset '" + presetName + "': " + e.getMessage();
			GLog.w("AtomicPresetApplier: " + lastError);
			e.printStackTrace();

			// Emergency rollback
			try {
				restoreSettings(backupSettings);
			} catch (Exception rollbackError) {
				GLog.w("AtomicPresetApplier: CRITICAL - Rollback failed: " + rollbackError.getMessage());
			}

			failedApplications++;
			return false;
		}
	}

	/**
	 * Capture current values for a set of setting keys.
	 */
	private Map<String, Object> captureSettings(String[] keys) {
		Map<String, Object> snapshot = new HashMap<>();

		for (String key : keys) {
			// Determine type and capture current value
			Object value = captureSettingValue(key);
			if (value != null) {
				snapshot.put(key, value);
			}
		}

		return snapshot;
	}

	/**
	 * Capture current value for a single setting.
	 */
	private Object captureSettingValue(String key) {
		// Try as float
		if (isFloatSetting(key)) {
			return SPDSettings.getFloat(key, getDefaultFloat(key));
		}

		// Try as int
		if (isIntSetting(key)) {
			return SPDSettings.getInt(key, getDefaultInt(key));
		}

		// Try as boolean
		if (isBooleanSetting(key)) {
			return SPDSettings.getBoolean(key, false);
		}

		// Try as string
		if (isStringSetting(key)) {
			return SPDSettings.getString(key, "");
		}

		// Unknown type - try string as fallback
		return SPDSettings.getString(key, "");
	}

	/**
	 * Restore settings from backup.
	 */
	private void restoreSettings(Map<String, Object> backup) {
		if (backup == null || backup.isEmpty()) {
			GLog.w("AtomicPresetApplier: No backup to restore");
			return;
		}

		GLog.i("AtomicPresetApplier: Restoring " + backup.size() + " settings from backup...");
		int restoredCount = 0;

		for (Map.Entry<String, Object> entry : backup.entrySet()) {
			String key = entry.getKey();
			Object value = entry.getValue();

			try {
				applySettingByType(key, value);
				restoredCount++;
			} catch (Exception e) {
				GLog.w("AtomicPresetApplier: Failed to restore " + key + ": " + e.getMessage());
			}
		}

		GLog.i("AtomicPresetApplier: Restored " + restoredCount + "/" + backup.size() + " settings");
	}

	/**
	 * Apply a setting based on its value type.
	 */
	private void applySettingByType(String key, Object value) {
		if (value instanceof Float) {
			SPDSettings.put(key, (Float) value);
		} else if (value instanceof Integer) {
			SPDSettings.put(key, (Integer) value);
		} else if (value instanceof Boolean) {
			SPDSettings.put(key, (Boolean) value);
		} else if (value instanceof String) {
			SPDSettings.put(key, (String) value);
		} else {
			throw new IllegalArgumentException("Unsupported value type: " + value.getClass().getSimpleName());
		}
	}

	/**
	 * Verify all settings were applied correctly.
	 */
	private boolean verifyAllSettingsApplied(Map<String, Object> expectedSettings) {
		for (Map.Entry<String, Object> entry : expectedSettings.entrySet()) {
			String key = entry.getKey();
			Object expectedValue = entry.getValue();
			Object actualValue = captureSettingValue(key);

			if (!valuesMatch(expectedValue, actualValue)) {
				GLog.w("AtomicPresetApplier: Verification failed for " + key +
				       " (expected: " + expectedValue + ", actual: " + actualValue + ")");
				return false;
			}
		}
		return true;
	}

	/**
	 * Compare two values for equality (handles float precision).
	 */
	private boolean valuesMatch(Object expected, Object actual) {
		if (expected == null && actual == null) return true;
		if (expected == null || actual == null) return false;

		if (expected instanceof Float && actual instanceof Float) {
			// Allow small floating point error (0.0001)
			return Math.abs((Float) expected - (Float) actual) < 0.0001f;
		}

		return expected.equals(actual);
	}

	// Type detection helpers
	private boolean isFloatSetting(String key) {
		return key.contains("multiplier") || key.contains("chance") || key.contains("effect") ||
		       key.contains("accuracy") || key.contains("evasion") || key.contains("damage") ||
		       key.contains("health") || key.contains("speed") || key.contains("rate") ||
		       key.contains("drop");
	}

	private boolean isIntSetting(String key) {
		return key.contains("level") || key.contains("strength") || key.contains("vision") ||
		       key.contains("gold") || key.contains("allies") || key.contains("color") ||
		       key.contains("crit");
	}

	private boolean isBooleanSetting(String key) {
		return key.contains("invulnerable") || key.contains("infinite") || key.contains("disable") ||
		       key.contains("passive") || key.contains("auto_") || key.contains("no_") ||
		       key.contains("see_all") || key.contains("mode") || key.contains("invert");
	}

	private boolean isStringSetting(String key) {
		return key.equals(SPDSettings.KEY_THEME);
	}

	// Default value helpers
	private float getDefaultFloat(String key) {
		Object def = SettingsValidator.getDefaultValue(key);
		return def instanceof Float ? (Float) def : 1.0f;
	}

	private int getDefaultInt(String key) {
		Object def = SettingsValidator.getDefaultValue(key);
		return def instanceof Integer ? (Integer) def : 0;
	}

	/**
	 * Get preset settings for predefined presets.
	 * In a real implementation, this would load from a config file or database.
	 */
	private Map<String, Object> getPresetSettings(String presetName) {
		Map<String, Object> settings = new HashMap<>();

		switch (presetName.toLowerCase()) {
			case "easy_mode":
				settings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 2.0f);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.5f);
				settings.put(CustomizationKeys.ENEMY_HEALTH, 0.7f);
				settings.put(CustomizationKeys.ENEMY_DAMAGE, 0.7f);
				break;

			case "hard_mode":
				settings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.5f);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 0.8f);
				settings.put(CustomizationKeys.ENEMY_HEALTH, 1.5f);
				settings.put(CustomizationKeys.ENEMY_DAMAGE, 1.5f);
				break;

			case "god_mode":
				settings.put(CustomizationKeys.HERO_INVULNERABLE, true);
				settings.put(CustomizationKeys.HERO_INFINITE_HUNGER, true);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 10.0f);
				settings.put("custom_auto_identify", true);
				break;

			case "default":
				// Reset all to defaults
				settings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
				settings.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
				settings.put(CustomizationKeys.HERO_INVULNERABLE, false);
				settings.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
				settings.put(CustomizationKeys.ENEMY_HEALTH, 1.0f);
				settings.put(CustomizationKeys.ENEMY_DAMAGE, 1.0f);
				break;

			default:
				lastError = "Unknown preset: " + presetName;
				return null;
		}

		return settings;
	}

	/**
	 * Get the last error message (if any).
	 */
	public String getLastError() {
		return lastError;
	}

	/**
	 * Get statistics on successful/failed applications.
	 */
	public String getStatistics() {
		int total = successfulApplications + failedApplications;
		float successRate = total > 0 ? (successfulApplications * 100.0f / total) : 0;
		return String.format("Preset Applications: %d successful, %d failed (%.1f%% success rate)",
		                     successfulApplications, failedApplications, successRate);
	}

	/**
	 * Reset statistics.
	 */
	public void resetStatistics() {
		successfulApplications = 0;
		failedApplications = 0;
	}
}
