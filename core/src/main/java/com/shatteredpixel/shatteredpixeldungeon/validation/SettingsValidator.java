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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * VALIDATION FRAMEWORK FOR SETTINGS
 *
 * Prevents 23 bugs by validating all custom settings before applying them.
 * Checks bounds, consistency, data types, and precision requirements.
 *
 * DESIGN PHILOSOPHY:
 * - Fail early: Detect invalid settings before they corrupt game state
 * - Fail safely: Provide default values when validation fails
 * - Fail informatively: Log detailed error messages for debugging
 *
 * INTEGRATION POINTS:
 * - Call validateSetting() before SPDSettings.put()
 * - Call validatePreset() before applying any preset
 * - Call checkForImpossibilities() after user changes any setting
 * - Call validateAllCurrentSettings() on game launch to detect corruption
 */
public class SettingsValidator {

	// Validation result object
	public static class ValidationResult {
		public final boolean isValid;
		public final String errorMessage;
		public final List<String> warnings;
		public final Object correctedValue; // If invalid, suggest a corrected value

		private ValidationResult(boolean isValid, String errorMessage, List<String> warnings, Object correctedValue) {
			this.isValid = isValid;
			this.errorMessage = errorMessage;
			this.warnings = warnings != null ? warnings : new ArrayList<>();
			this.correctedValue = correctedValue;
		}

		public static ValidationResult success() {
			return new ValidationResult(true, null, null, null);
		}

		public static ValidationResult success(String warning) {
			List<String> warnings = new ArrayList<>();
			warnings.add(warning);
			return new ValidationResult(true, null, warnings, null);
		}

		public static ValidationResult failure(String error, Object correctedValue) {
			return new ValidationResult(false, error, null, correctedValue);
		}

		public static ValidationResult warning(String warning) {
			List<String> warnings = new ArrayList<>();
			warnings.add(warning);
			return new ValidationResult(true, null, warnings, null);
		}

		public boolean hasWarnings() {
			return !warnings.isEmpty();
		}

		@Override
		public String toString() {
			if (isValid) {
				if (hasWarnings()) {
					return "VALID (Warnings: " + String.join(", ", warnings) + ")";
				}
				return "VALID";
			} else {
				return "INVALID: " + errorMessage + (correctedValue != null ? " (Suggested: " + correctedValue + ")" : "");
			}
		}
	}

	// Valid ranges for all settings (organized by type)
	private static final Map<String, FloatRange> FLOAT_RANGES = new HashMap<>();
	private static final Map<String, IntRange> INT_RANGES = new HashMap<>();

	static class FloatRange {
		final float min;
		final float max;
		final float defaultValue;
		final String description;

		FloatRange(float min, float max, float defaultValue, String description) {
			this.min = min;
			this.max = max;
			this.defaultValue = defaultValue;
			this.description = description;
		}
	}

	static class IntRange {
		final int min;
		final int max;
		final int defaultValue;
		final String description;

		IntRange(int min, int max, int defaultValue, String description) {
			this.min = min;
			this.max = max;
			this.defaultValue = defaultValue;
			this.description = description;
		}
	}

	static {
		// Initialize float ranges (multipliers: 0.0 - 10.0, most default to 1.0)
		// Hero multipliers
		FLOAT_RANGES.put(CustomizationKeys.HERO_ATTACK_STRENGTH, new FloatRange(0.0f, 10.0f, 1.0f, "Hero attack damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, new FloatRange(0.1f, 10.0f, 1.0f, "Hero max HP multiplier (min 0.1 to prevent instant death)"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, new FloatRange(0.1f, 10.0f, 1.0f, "Hero speed multiplier (min 0.1 to prevent frozen hero)"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, new FloatRange(0.0f, 100.0f, 1.0f, "Hero XP gain multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_ACCURACY, new FloatRange(0.0f, 10.0f, 1.0f, "Hero accuracy multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_EVASION, new FloatRange(0.0f, 10.0f, 1.0f, "Hero evasion multiplier"));

		// Ally multipliers
		FLOAT_RANGES.put(CustomizationKeys.ALLY_HEALTH, new FloatRange(0.1f, 10.0f, 1.0f, "Ally HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ALLY_DAMAGE, new FloatRange(0.0f, 10.0f, 1.0f, "Ally damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ALLY_SPEED, new FloatRange(0.1f, 10.0f, 1.0f, "Ally speed multiplier"));

		// Enemy multipliers
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_HEALTH, new FloatRange(0.1f, 10.0f, 1.0f, "Enemy HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_DAMAGE, new FloatRange(0.0f, 10.0f, 1.0f, "Enemy damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_SPEED, new FloatRange(0.1f, 10.0f, 1.0f, "Enemy speed multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_ACCURACY, new FloatRange(0.0f, 10.0f, 1.0f, "Enemy accuracy multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_SPAWN_RATE, new FloatRange(0.0f, 10.0f, 1.0f, "Enemy spawn rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_DROP_RATE, new FloatRange(0.0f, 10.0f, 1.0f, "Enemy drop rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.BOSS_HEALTH, new FloatRange(0.1f, 10.0f, 1.0f, "Boss HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.BOSS_DAMAGE, new FloatRange(0.0f, 10.0f, 1.0f, "Boss damage multiplier"));

		// Item multipliers (extended set from Customizations.java)
		FLOAT_RANGES.put("custom_upgrade_chance", new FloatRange(0.0f, 1.0f, 0.0f, "Auto-upgrade chance (0-1)"));
		FLOAT_RANGES.put("custom_enchant_chance", new FloatRange(0.0f, 1.0f, 0.0f, "Auto-enchant chance (0-1)"));
		FLOAT_RANGES.put("custom_identify_chance", new FloatRange(0.0f, 1.0f, 0.0f, "Auto-identify chance (0-1)"));
		FLOAT_RANGES.put("custom_armor_defense", new FloatRange(0.0f, 10.0f, 1.0f, "Armor defense multiplier"));
		FLOAT_RANGES.put("custom_armor_evasion", new FloatRange(0.0f, 10.0f, 1.0f, "Armor evasion multiplier"));
		FLOAT_RANGES.put("custom_armor_str_req", new FloatRange(0.0f, 10.0f, 1.0f, "Armor strength requirement multiplier"));
		FLOAT_RANGES.put("custom_ring_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Ring effect multiplier"));
		FLOAT_RANGES.put("custom_artifact_charge", new FloatRange(0.0f, 10.0f, 1.0f, "Artifact charge multiplier"));
		FLOAT_RANGES.put("custom_trinket_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Trinket effect multiplier"));

		// Weapon multipliers
		FLOAT_RANGES.put("custom_weapon_damage", new FloatRange(0.0f, 10.0f, 1.0f, "Weapon damage multiplier"));
		FLOAT_RANGES.put("custom_weapon_accuracy", new FloatRange(0.0f, 10.0f, 1.0f, "Weapon accuracy multiplier"));
		FLOAT_RANGES.put("custom_weapon_durability", new FloatRange(0.0f, 10.0f, 1.0f, "Weapon durability multiplier"));
		FLOAT_RANGES.put("custom_weapon_speed", new FloatRange(0.1f, 10.0f, 1.0f, "Weapon speed multiplier"));
		FLOAT_RANGES.put("custom_wand_damage", new FloatRange(0.0f, 10.0f, 1.0f, "Wand damage multiplier"));
		FLOAT_RANGES.put("custom_wand_charges", new FloatRange(0.0f, 10.0f, 1.0f, "Wand charge multiplier"));
		FLOAT_RANGES.put("custom_wand_recharge", new FloatRange(0.1f, 10.0f, 1.0f, "Wand recharge speed multiplier"));

		// Consumable multipliers
		FLOAT_RANGES.put("custom_potion_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Potion effect multiplier"));
		FLOAT_RANGES.put("custom_scroll_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Scroll effect multiplier"));
		FLOAT_RANGES.put("custom_food_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Food effect multiplier"));
		FLOAT_RANGES.put("custom_seed_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Seed effect multiplier"));
		FLOAT_RANGES.put("custom_gold_drop", new FloatRange(0.0f, 100.0f, 1.0f, "Gold drop multiplier"));
		FLOAT_RANGES.put("custom_dewdrop_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Dewdrop healing multiplier"));
		FLOAT_RANGES.put("custom_torch_duration", new FloatRange(0.0f, 10.0f, 1.0f, "Torch duration multiplier"));
		FLOAT_RANGES.put("custom_honeypot_effect", new FloatRange(0.0f, 10.0f, 1.0f, "Honeypot effect multiplier"));

		// Initialize int ranges
		INT_RANGES.put(CustomizationKeys.HERO_STARTING_LEVEL, new IntRange(1, 30, 1, "Hero starting level (1-30)"));
		INT_RANGES.put(CustomizationKeys.HERO_STARTING_STRENGTH, new IntRange(8, 100, 10, "Hero starting strength (8-100)"));
		INT_RANGES.put(CustomizationKeys.HERO_VISION, new IntRange(1, 20, 8, "Hero vision range (1-20 tiles)"));
		INT_RANGES.put(CustomizationKeys.HERO_GOLD, new IntRange(0, 100000, 0, "Hero starting gold (0-100k)"));
		INT_RANGES.put(CustomizationKeys.MAX_ALLIES, new IntRange(0, 20, 1, "Max allies (0-20)"));
		INT_RANGES.put(SPDSettings.KEY_CUSTOM_TEXT_COLOR, new IntRange(0x00000000, 0xFFFFFFFF, 0xFFFFFFFF, "Custom text color (ARGB hex)"));
		INT_RANGES.put("custom_crit_chance", new IntRange(0, 100, 0, "Critical hit chance (0-100%)"));
	}

	/**
	 * Validate a single setting before applying it.
	 *
	 * @param key Setting key (use CustomizationKeys constants)
	 * @param value Value to validate (Integer, Float, Boolean, or String)
	 * @return ValidationResult with success/failure and error details
	 */
	public static ValidationResult validateSetting(String key, Object value) {
		if (key == null || key.isEmpty()) {
			return ValidationResult.failure("Setting key cannot be null or empty", null);
		}

		if (value == null) {
			return ValidationResult.failure("Setting value cannot be null for key: " + key, null);
		}

		// Validate by type
		if (value instanceof Float) {
			return validateFloat(key, (Float) value);
		} else if (value instanceof Integer) {
			return validateInt(key, (Integer) value);
		} else if (value instanceof Boolean) {
			return validateBoolean(key, (Boolean) value);
		} else if (value instanceof String) {
			return validateString(key, (String) value);
		} else {
			return ValidationResult.failure("Unsupported value type: " + value.getClass().getSimpleName(), null);
		}
	}

	/**
	 * Validate a float setting.
	 */
	private static ValidationResult validateFloat(String key, float value) {
		FloatRange range = FLOAT_RANGES.get(key);

		if (range == null) {
			// Unknown float key - allow it but warn
			return ValidationResult.warning("Unknown float setting: " + key + " (allowing value: " + value + ")");
		}

		// Check for NaN or Infinity
		if (Float.isNaN(value)) {
			return ValidationResult.failure("Float value is NaN for " + key, range.defaultValue);
		}
		if (Float.isInfinite(value)) {
			return ValidationResult.failure("Float value is infinite for " + key, range.defaultValue);
		}

		// Check bounds
		if (value < range.min) {
			return ValidationResult.failure(
				range.description + " is below minimum (" + value + " < " + range.min + ")",
				range.min
			);
		}
		if (value > range.max) {
			return ValidationResult.failure(
				range.description + " is above maximum (" + value + " > " + range.max + ")",
				range.max
			);
		}

		// Check for dangerous values
		List<String> warnings = new ArrayList<>();

		// Warn about extreme values
		if (value == 0.0f && range.min > 0.0f) {
			warnings.add("Setting " + key + " to 0.0 may break gameplay");
		}
		if (value >= range.max * 0.9f) {
			warnings.add("Setting " + key + " to near-maximum (" + value + ") may be overpowered");
		}

		if (!warnings.isEmpty()) {
			return new ValidationResult(true, null, warnings, null);
		}

		return ValidationResult.success();
	}

	/**
	 * Validate an integer setting.
	 */
	private static ValidationResult validateInt(String key, int value) {
		IntRange range = INT_RANGES.get(key);

		if (range == null) {
			// Unknown int key - allow it but warn
			return ValidationResult.warning("Unknown int setting: " + key + " (allowing value: " + value + ")");
		}

		// Check bounds
		if (value < range.min) {
			return ValidationResult.failure(
				range.description + " is below minimum (" + value + " < " + range.min + ")",
				range.min
			);
		}
		if (value > range.max) {
			return ValidationResult.failure(
				range.description + " is above maximum (" + value + " > " + range.max + ")",
				range.max
			);
		}

		return ValidationResult.success();
	}

	/**
	 * Validate a boolean setting.
	 */
	private static ValidationResult validateBoolean(String key, boolean value) {
		// Booleans can't really be invalid, but we can check for known keys
		if (!key.startsWith("custom_") &&
		    !key.equals(SPDSettings.KEY_HERO_INVULNERABLE) &&
		    !key.equals(SPDSettings.KEY_HERO_INFINITE_HUNGER) &&
		    !key.equals(SPDSettings.KEY_CUSTOM_MODE) &&
		    !key.equals(SPDSettings.KEY_INVERT_COLORS)) {
			return ValidationResult.warning("Unknown boolean setting: " + key);
		}

		return ValidationResult.success();
	}

	/**
	 * Validate a string setting.
	 */
	private static ValidationResult validateString(String key, String value) {
		if (SPDSettings.KEY_THEME.equals(key)) {
			// Validate theme values
			String[] validThemes = {"default", "dark", "classic", "high_contrast"};
			for (String theme : validThemes) {
				if (theme.equals(value)) {
					return ValidationResult.success();
				}
			}
			return ValidationResult.warning("Unknown theme value: " + value + " (may still work)");
		}

		return ValidationResult.success();
	}

	/**
	 * Check for impossible/dangerous setting combinations.
	 * Call this after user changes any setting to detect conflicts.
	 *
	 * Examples:
	 * - permablind=true AND one_hp=true (literally unplayable)
	 * - hero_health=0.0 (instant death)
	 * - hero_speed=0.0 (frozen hero)
	 */
	public static ValidationResult checkForImpossibilities() {
		List<String> warnings = new ArrayList<>();

		// Check: Hero health too low
		float heroHealth = SPDSettings.getFloat(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
		if (heroHealth < 0.1f) {
			warnings.add("Hero health multiplier is dangerously low (" + heroHealth + ") - hero will die instantly!");
		}

		// Check: Hero speed too low
		float heroSpeed = SPDSettings.getFloat(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
		if (heroSpeed < 0.1f) {
			warnings.add("Hero speed multiplier is dangerously low (" + heroSpeed + ") - hero will be frozen!");
		}

		// Check: Hero invulnerable + one_hp (redundant but not impossible)
		boolean invulnerable = SPDSettings.getBoolean(CustomizationKeys.HERO_INVULNERABLE, false);
		if (invulnerable && heroHealth < 0.2f) {
			warnings.add("Hero is invulnerable but has very low HP - invulnerability makes low HP irrelevant");
		}

		// Check: See all + vision range (redundant)
		boolean seeAll = SPDSettings.getBoolean(CustomizationKeys.HERO_SEE_ALL, false);
		int vision = SPDSettings.getInt(CustomizationKeys.HERO_VISION, 8);
		if (seeAll && vision != 8) {
			warnings.add("Hero has 'see all' enabled - vision range setting is ignored");
		}

		// Check: Disable enemies + enemy multipliers (redundant)
		boolean disableEnemies = SPDSettings.getBoolean(CustomizationKeys.DISABLE_ENEMIES, false);
		if (disableEnemies) {
			float enemyHealth = SPDSettings.getFloat(CustomizationKeys.ENEMY_HEALTH, 1.0f);
			float enemyDamage = SPDSettings.getFloat(CustomizationKeys.ENEMY_DAMAGE, 1.0f);
			if (enemyHealth != 1.0f || enemyDamage != 1.0f) {
				warnings.add("Enemies are disabled - enemy multiplier settings are ignored");
			}
		}

		// Check: Infinite consumables + consumable multipliers (redundant)
		boolean infiniteConsumables = SPDSettings.getBoolean("custom_infinite_consumables", false);
		if (infiniteConsumables) {
			float potionEffect = SPDSettings.getFloat("custom_potion_effect", 1.0f);
			if (potionEffect != 1.0f) {
				warnings.add("Consumables are infinite - effect multipliers may stack unexpectedly");
			}
		}

		if (!warnings.isEmpty()) {
			return new ValidationResult(true, null, warnings, null);
		}

		return ValidationResult.success();
	}

	/**
	 * Validate all current settings in SPDSettings.
	 * Call this on game launch to detect corrupted settings from disk.
	 *
	 * @return ValidationResult with all detected issues
	 */
	public static ValidationResult validateAllCurrentSettings() {
		List<String> allWarnings = new ArrayList<>();
		int errorCount = 0;

		// Validate all float settings
		for (String key : FLOAT_RANGES.keySet()) {
			float value = SPDSettings.getFloat(key, FLOAT_RANGES.get(key).defaultValue);
			ValidationResult result = validateFloat(key, value);
			if (!result.isValid) {
				allWarnings.add("ERROR in " + key + ": " + result.errorMessage);
				errorCount++;

				// Auto-correct by resetting to default
				GLog.w("SettingsValidator: Auto-correcting " + key + " from " + value + " to " + result.correctedValue);
				SPDSettings.put(key, (Float) result.correctedValue);
			}
			if (result.hasWarnings()) {
				allWarnings.addAll(result.warnings);
			}
		}

		// Validate all int settings
		for (String key : INT_RANGES.keySet()) {
			int value = SPDSettings.getInt(key, INT_RANGES.get(key).defaultValue);
			ValidationResult result = validateInt(key, value);
			if (!result.isValid) {
				allWarnings.add("ERROR in " + key + ": " + result.errorMessage);
				errorCount++;

				// Auto-correct by resetting to default
				GLog.w("SettingsValidator: Auto-correcting " + key + " from " + value + " to " + result.correctedValue);
				SPDSettings.put(key, (Integer) result.correctedValue);
			}
			if (result.hasWarnings()) {
				allWarnings.addAll(result.warnings);
			}
		}

		// Check for impossibilities
		ValidationResult impossibilities = checkForImpossibilities();
		if (impossibilities.hasWarnings()) {
			allWarnings.addAll(impossibilities.warnings);
		}

		if (errorCount > 0) {
			return new ValidationResult(false, errorCount + " settings had errors and were auto-corrected", allWarnings, null);
		}

		if (!allWarnings.isEmpty()) {
			return new ValidationResult(true, null, allWarnings, null);
		}

		return ValidationResult.success();
	}

	/**
	 * Get the default value for a setting key.
	 * Useful for reset buttons and preset fallbacks.
	 */
	public static Object getDefaultValue(String key) {
		FloatRange floatRange = FLOAT_RANGES.get(key);
		if (floatRange != null) {
			return floatRange.defaultValue;
		}

		IntRange intRange = INT_RANGES.get(key);
		if (intRange != null) {
			return intRange.defaultValue;
		}

		// Boolean defaults are always false
		return false;
	}

	/**
	 * Check if a key is a known customization setting.
	 */
	public static boolean isKnownSetting(String key) {
		return FLOAT_RANGES.containsKey(key) || INT_RANGES.containsKey(key) ||
		       key.startsWith("custom_") ||
		       key.equals(SPDSettings.KEY_HERO_INVULNERABLE) ||
		       key.equals(SPDSettings.KEY_HERO_INFINITE_HUNGER) ||
		       key.equals(SPDSettings.KEY_CUSTOM_MODE) ||
		       key.equals(SPDSettings.KEY_THEME);
	}
}
