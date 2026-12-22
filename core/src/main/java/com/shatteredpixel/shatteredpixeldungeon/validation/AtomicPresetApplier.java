/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

import com.shatteredpixel.shatteredpixeldungeon.CustomizationDefaults;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.HashMap;
import java.util.Map;

/**
 * Atomic preset applier with backup, full validation, and rollback on failure.
 * Uses CustomizationDefaults.getType(key) for exact type classification (fixing the
 * legacy substring heuristic bug that misclassified hero_attack_strength and item keys).
 */
public class AtomicPresetApplier {

	private Map<String, Object> backupSettings;
	private String lastError;
	private int successfulApplications = 0;
	private int failedApplications = 0;

	public AtomicPresetApplier() {
		this.backupSettings = new HashMap<>();
	}

	public boolean applyPreset(String presetName) {
		return applyPresetWithSettings(presetName, getPresetSettings(presetName));
	}

	public boolean applyPresetWithSettings(String presetName, Map<String, Object> settings) {
		if (settings == null || settings.isEmpty()) {
			lastError = "Preset '" + presetName + "' has no settings to apply";
			failedApplications++;
			return false;
		}

		try {
			// STEP 1: Backup all current values for keys being modified
			backupSettings = captureSettings(settings);

			// STEP 2: Validate all entries BEFORE mutating SPDSettings
			for (Map.Entry<String, Object> entry : settings.entrySet()) {
				String key = entry.getKey();
				Object value = entry.getValue();

				SettingsValidator.ValidationResult validation = SettingsValidator.validateSetting(key, value);
				if (!validation.isValid) {
					lastError = "Validation failed for " + key + ": " + validation.errorMessage;
					failedApplications++;
					return false;
				}
			}

			// STEP 3: Apply all settings
			for (Map.Entry<String, Object> entry : settings.entrySet()) {
				try {
					applySettingByType(entry.getKey(), entry.getValue());
				} catch (Exception e) {
					lastError = "Failed to apply setting " + entry.getKey() + ": " + e.getMessage();
					restoreSettings(backupSettings);
					failedApplications++;
					return false;
				}
			}

			// STEP 4: Verify all settings persisted accurately
			if (!verifyAllSettingsApplied(settings)) {
				lastError = "Settings verification failed after application";
				restoreSettings(backupSettings);
				failedApplications++;
				return false;
			}

			successfulApplications++;
			lastError = null;
			return true;

		} catch (Exception e) {
			lastError = "Unexpected error applying preset '" + presetName + "': " + e.getMessage();
			try {
				restoreSettings(backupSettings);
			} catch (Exception rollbackError) {
				GLog.w("AtomicPresetApplier: Rollback failed: " + rollbackError.getMessage());
			}
			failedApplications++;
			return false;
		}
	}

	private Map<String, Object> captureSettings(Map<String, Object> targetSettings) {
		Map<String, Object> snapshot = new HashMap<>();
		for (Map.Entry<String, Object> entry : targetSettings.entrySet()) {
			String key = entry.getKey();
			Object value = captureSettingValue(key, entry.getValue());
			if (value != null) {
				snapshot.put(key, value);
			}
		}
		return snapshot;
	}

	private Object captureSettingValue(String key, Object typeHint) {
		CustomizationDefaults.ValueType type = CustomizationDefaults.getType(key);
		if (type != null) {
			switch (type) {
				case FLOAT:
					return SPDSettings.getFloat(key, CustomizationDefaults.getFloatDefault(key));
				case INT:
					return SPDSettings.getInt(key, CustomizationDefaults.getIntDefault(key));
				case BOOL:
					return SPDSettings.getBoolean(key, CustomizationDefaults.getBoolDefault(key));
				case STRING:
					return SPDSettings.getString(key, CustomizationDefaults.getStringDefault(key));
			}
		}

		// Fallback to value's runtime type when key is not registered in CustomizationDefaults
		if (typeHint instanceof Float) {
			return SPDSettings.getFloat(key, 1.0f);
		} else if (typeHint instanceof Integer) {
			return SPDSettings.getInt(key, 0);
		} else if (typeHint instanceof Boolean) {
			return SPDSettings.getBoolean(key, false);
		} else {
			return SPDSettings.getString(key, "");
		}
	}

	private void restoreSettings(Map<String, Object> backup) {
		if (backup == null || backup.isEmpty()) return;
		for (Map.Entry<String, Object> entry : backup.entrySet()) {
			try {
				applySettingByType(entry.getKey(), entry.getValue());
			} catch (Exception ignored) {
			}
		}
	}

	private void applySettingByType(String key, Object value) {
		if (value instanceof Float) {
			SPDSettings.put(key, (Float) value);
		} else if (value instanceof Integer) {
			if (SPDSettings.KEY_CUSTOM_TEXT_COLOR.equals(key)) {
				SPDSettings.customTextColor((Integer) value);
			} else {
				SPDSettings.put(key, (Integer) value);
			}
		} else if (value instanceof Boolean) {
			if (SPDSettings.KEY_INVERT_COLORS.equals(key)) {
				SPDSettings.invertColors((Boolean) value);
			} else {
				SPDSettings.put(key, (Boolean) value);
			}
		} else if (value instanceof String) {
			if (SPDSettings.KEY_THEME.equals(key)) {
				SPDSettings.theme((String) value);
			} else {
				SPDSettings.put(key, (String) value);
			}
		} else {
			throw new IllegalArgumentException("Unsupported value type: " + value.getClass().getSimpleName());
		}
	}

	private boolean verifyAllSettingsApplied(Map<String, Object> expectedSettings) {
		// Note: verification reads directly via SPDSettings. When customMode is false,
		// SPDSettings.get* returns default for custom keys; skip strict mismatch only if !customMode().
		if (!SPDSettings.customMode()) {
			return true;
		}
		for (Map.Entry<String, Object> entry : expectedSettings.entrySet()) {
			String key = entry.getKey();
			Object expectedValue = entry.getValue();
			Object actualValue = captureSettingValue(key, expectedValue);

			if (!valuesMatch(expectedValue, actualValue)) {
				lastError = "Verification failed for " + key + " (expected " + expectedValue + ", got " + actualValue + ")";
				return false;
			}
		}
		return true;
	}

	private boolean valuesMatch(Object expected, Object actual) {
		if (expected == null && actual == null) return true;
		if (expected == null || actual == null) return false;
		if (expected instanceof Float && actual instanceof Float) {
			return Math.abs((Float) expected - (Float) actual) < 0.001f;
		}
		return expected.equals(actual);
	}

	private Map<String, Object> getPresetSettings(String presetName) {
		if (presetName == null) return null;
		Map<String, Object> settings = new HashMap<>();

		switch (presetName.toLowerCase()) {
			case "easy_mode":
			case "casual":
				settings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.5f);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.2f);
				settings.put(CustomizationKeys.ENEMY_HEALTH, 0.7f);
				settings.put(CustomizationKeys.ENEMY_DAMAGE, 0.7f);
				break;

			case "hard_mode":
			case "hard":
				settings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.8f);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
				settings.put(CustomizationKeys.ENEMY_HEALTH, 1.3f);
				settings.put(CustomizationKeys.ENEMY_DAMAGE, 1.2f);
				break;

			case "god_mode":
			case "infinite_sandbox":
				settings.put(CustomizationKeys.HERO_INVULNERABLE, true);
				settings.put(CustomizationKeys.HERO_INFINITE_HUNGER, true);
				settings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 5.0f);
				settings.put(CustomizationKeys.AUTO_IDENTIFY, true);
				break;

			case "default":
			case "vanilla":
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

	public String getLastError() {
		return lastError;
	}

	public String getStatistics() {
		int total = successfulApplications + failedApplications;
		float successRate = total > 0 ? (successfulApplications * 100.0f / total) : 0;
		return String.format("Preset Applications: %d successful, %d failed (%.1f%% success rate)",
				successfulApplications, failedApplications, successRate);
	}

	public void resetStatistics() {
		successfulApplications = 0;
		failedApplications = 0;
	}
}
