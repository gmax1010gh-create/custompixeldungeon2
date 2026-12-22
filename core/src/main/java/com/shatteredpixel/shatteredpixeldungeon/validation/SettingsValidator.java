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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validation framework for all customization settings across Characters, Items,
 * Mechanics, Visuals, Audio, and Performance.
 */
public class SettingsValidator {

	public static class ValidationResult {
		public final boolean isValid;
		public final String errorMessage;
		public final List<String> warnings;
		public final Object correctedValue;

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

	private static final Map<String, FloatRange> FLOAT_RANGES = new HashMap<>();
	private static final Map<String, IntRange> INT_RANGES = new HashMap<>();

	private static final Set<String> VALID_THEMES = new HashSet<>(Arrays.asList(
			"default", "auto", "dark", "high_contrast", "retro",
			"christmas", "christmas_accessible", "easter_saturated", "easter",
			"halloween", "new_year", "lunar_new_year", "diwali", "winter", "valentine"
	));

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
		// ===== CHARACTER FLOATS =====
		FLOAT_RANGES.put(CustomizationKeys.HERO_ATTACK_STRENGTH, new FloatRange(0.1f, 10.0f, 1.0f, "Hero attack multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, new FloatRange(0.1f, 10.0f, 1.0f, "Hero health multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, new FloatRange(0.1f, 5.0f, 1.0f, "Hero speed multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, new FloatRange(0.1f, 10.0f, 1.0f, "Hero XP gain multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_ACCURACY, new FloatRange(0.1f, 10.0f, 1.0f, "Hero accuracy multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_EVASION, new FloatRange(0.1f, 10.0f, 1.0f, "Hero evasion multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HERO_DEFENSE_MULTIPLIER, new FloatRange(0.1f, 10.0f, 1.0f, "Hero defense multiplier"));

		FLOAT_RANGES.put(CustomizationKeys.ALLY_HEALTH, new FloatRange(0.1f, 10.0f, 1.0f, "Ally HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ALLY_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Ally damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ALLY_SPEED, new FloatRange(0.1f, 5.0f, 1.0f, "Ally speed multiplier"));

		FLOAT_RANGES.put(CustomizationKeys.ENEMY_HEALTH, new FloatRange(0.1f, 10.0f, 1.0f, "Enemy HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Enemy damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Enemy magic damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_SPEED, new FloatRange(0.1f, 5.0f, 1.0f, "Enemy speed multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_ACCURACY, new FloatRange(0.1f, 5.0f, 1.0f, "Enemy accuracy multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_EVASION_MULTIPLIER, new FloatRange(0.1f, 5.0f, 1.0f, "Enemy evasion multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_SPAWN_RATE, new FloatRange(0.1f, 5.0f, 1.0f, "Enemy spawn rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENEMY_DROP_RATE, new FloatRange(0.0f, 10.0f, 1.0f, "Enemy drop rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, new FloatRange(0.0f, 5.0f, 1.0f, "Champion frequency multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.BOSS_HEALTH, new FloatRange(0.1f, 20.0f, 1.0f, "Boss HP multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.BOSS_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Boss damage multiplier"));

		// ===== ITEM FLOATS =====
		FLOAT_RANGES.put(CustomizationKeys.UPGRADE_CHANCE, new FloatRange(0.1f, 10.0f, 1.0f, "Upgrade rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ENCHANT_CHANCE, new FloatRange(0.0f, 10.0f, 1.0f, "Enchant/glyph rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.IDENTIFY_CHANCE, new FloatRange(0.0f, 1.0f, 0.0f, "Auto-identify chance (0-1)"));
		FLOAT_RANGES.put(CustomizationKeys.ARMOR_DEFENSE, new FloatRange(0.1f, 10.0f, 1.0f, "Armor defense multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ARMOR_EVASION, new FloatRange(0.1f, 5.0f, 1.0f, "Armor evasion multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ARMOR_STR_REQ, new FloatRange(0.1f, 3.0f, 1.0f, "Armor STR requirement multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.RING_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Ring effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ARTIFACT_CHARGE, new FloatRange(0.1f, 10.0f, 1.0f, "Artifact charge rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.TRINKET_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Trinket effect multiplier"));

		FLOAT_RANGES.put(CustomizationKeys.WEAPON_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Weapon damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WEAPON_ACCURACY, new FloatRange(0.1f, 5.0f, 1.0f, "Weapon accuracy multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WEAPON_DURABILITY, new FloatRange(0.1f, 10.0f, 1.0f, "Thrown weapon durability multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WEAPON_SPEED, new FloatRange(0.1f, 5.0f, 1.0f, "Weapon attack speed multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WAND_DAMAGE, new FloatRange(0.1f, 10.0f, 1.0f, "Wand damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WAND_CHARGES, new FloatRange(0.1f, 10.0f, 1.0f, "Wand charge capacity multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.WAND_RECHARGE, new FloatRange(0.1f, 10.0f, 1.0f, "Wand recharge speed multiplier"));

		FLOAT_RANGES.put(CustomizationKeys.POTION_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Potion effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.SCROLL_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Scroll effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.FOOD_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Food effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.SEED_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Seed/plant effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.GOLD_DROP, new FloatRange(0.1f, 10.0f, 1.0f, "Gold drop multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.DEWDROP_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Dewdrop healing multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.TORCH_DURATION, new FloatRange(0.1f, 10.0f, 1.0f, "Torch duration multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HONEYPOT_EFFECT, new FloatRange(0.1f, 10.0f, 1.0f, "Honeypot effect multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, new FloatRange(0.1f, 5.0f, 1.0f, "Shop price multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.ITEM_DROP_RATE, new FloatRange(0.1f, 5.0f, 1.0f, "Item drop rate multiplier"));

		// ===== MECHANICS FLOATS =====
		FLOAT_RANGES.put(CustomizationKeys.MECH_STEALTH_MULTIPLIER, new FloatRange(0.5f, 5.0f, 1.0f, "Stealth damage multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.MECH_KNOCKBACK_STRENGTH, new FloatRange(0.0f, 3.0f, 1.0f, "Knockback strength multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, new FloatRange(0.0f, 3.0f, 1.0f, "Hunger drain rate multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.MECH_ANIMATION_SPEED, new FloatRange(0.5f, 3.0f, 1.0f, "Animation speed multiplier"));
		FLOAT_RANGES.put(CustomizationKeys.VAULT_STEALTH_DIFFICULTY, new FloatRange(0.5f, 2.0f, 1.0f, "Vault stealth difficulty"));

		// ===== VISUAL & AUDIO FLOATS =====
		FLOAT_RANGES.put(CustomizationKeys.FLASH_INTENSITY, new FloatRange(0.0f, 1.0f, 1.0f, "Screen flash intensity"));
		FLOAT_RANGES.put(CustomizationKeys.FOG_OPACITY, new FloatRange(0.5f, 1.2f, 1.0f, "Fog of War opacity"));
		FLOAT_RANGES.put(CustomizationKeys.HUD_OPACITY, new FloatRange(0.5f, 1.0f, 1.0f, "HUD opacity"));
		FLOAT_RANGES.put(CustomizationKeys.AUDIO_MASTER_VOLUME, new FloatRange(0.0f, 1.0f, 1.0f, "Master volume"));
		FLOAT_RANGES.put(CustomizationKeys.AUDIO_MUSIC_VOLUME, new FloatRange(0.0f, 1.0f, 1.0f, "Music volume"));
		FLOAT_RANGES.put(CustomizationKeys.AUDIO_SFX_VOLUME, new FloatRange(0.0f, 1.0f, 1.0f, "SFX volume"));
		FLOAT_RANGES.put(CustomizationKeys.AUDIO_SFX_PITCH, new FloatRange(0.5f, 1.5f, 1.0f, "SFX pitch shift"));

		// ===== INT RANGES =====
		INT_RANGES.put(CustomizationKeys.HERO_STARTING_LEVEL, new IntRange(1, 30, 1, "Hero starting level (1-30)"));
		INT_RANGES.put(CustomizationKeys.HERO_STARTING_STRENGTH, new IntRange(1, 30, 10, "Hero starting strength (1-30)"));
		INT_RANGES.put(CustomizationKeys.HERO_VISION, new IntRange(1, 20, 8, "Hero vision range (1-20 tiles)"));
		INT_RANGES.put(CustomizationKeys.HERO_GOLD, new IntRange(0, 100000, 0, "Hero starting gold"));
		INT_RANGES.put(CustomizationKeys.MAX_ALLIES, new IntRange(1, 20, 1, "Max allies (1-20)"));
		// Full signed 32-bit range so any ARGB hex (including 0xFFFFFFFF == -1) is valid
		INT_RANGES.put(CustomizationKeys.CUSTOM_TEXT_COLOR, new IntRange(Integer.MIN_VALUE, Integer.MAX_VALUE, 0xFFFFFFFF, "Custom text color (ARGB hex)"));

		INT_RANGES.put(CustomizationKeys.CRIT_CHANCE, new IntRange(0, 100, 0, "Critical hit chance (0-100%)"));
		INT_RANGES.put(CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL, new IntRange(0, 5, 0, "Bonus item upgrade level (0-5)"));
		INT_RANGES.put(CustomizationKeys.START_BONUS_UPGRADES, new IntRange(0, 10, 0, "Starting bonus Scrolls of Upgrade (0-10)"));
		INT_RANGES.put(CustomizationKeys.START_BONUS_HEALING, new IntRange(0, 10, 0, "Starting bonus Potions of Healing (0-10)"));

		INT_RANGES.put(CustomizationKeys.MECH_CRIT_SYSTEM, new IntRange(0, 3, 1, "Crit system mode"));
		INT_RANGES.put(CustomizationKeys.MECH_XP_CURVE, new IntRange(0, 3, 1, "XP curve mode"));
		INT_RANGES.put(CustomizationKeys.MECH_TALENT_BONUS, new IntRange(-5, 10, 0, "Talent bonus (-5..+10)"));
		INT_RANGES.put(CustomizationKeys.MECH_STRENGTH_CAP, new IntRange(10, 50, 20, "Strength potion cap (10-50)"));
		INT_RANGES.put(CustomizationKeys.MECH_RESURRECTION_MODE, new IntRange(0, 3, 1, "Resurrection mode"));
		INT_RANGES.put(CustomizationKeys.MECH_DEATH_PENALTY, new IntRange(0, 3, 0, "Death penalty mode"));
		INT_RANGES.put(CustomizationKeys.MECH_REGEN_SYSTEM, new IntRange(0, 4, 0, "Regeneration system"));
		INT_RANGES.put(CustomizationKeys.MECH_HUNGER_EFFECT, new IntRange(0, 3, 0, "Hunger starvation effect"));
		INT_RANGES.put(CustomizationKeys.MECH_FOOD_RESTORATION, new IntRange(0, 2, 0, "Food restoration mode"));
		INT_RANGES.put(CustomizationKeys.MECH_AUTO_PICKUP, new IntRange(0, 3, 0, "Auto-pickup mode"));
		INT_RANGES.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, new IntRange(0, 3, 0, "Enemy health bars mode"));
		INT_RANGES.put(CustomizationKeys.MECH_TIME_TRIAL, new IntRange(0, 4, 0, "Time trial tier"));
		INT_RANGES.put(CustomizationKeys.MECH_TURN_LIMIT, new IntRange(0, 4, 0, "Turn limit tier"));
		INT_RANGES.put(CustomizationKeys.MECH_NO_ITEMS, new IntRange(0, 3, 0, "No items challenge mode"));

		INT_RANGES.put(CustomizationKeys.AUDIO_MUSIC_JUKEBOX, new IntRange(0, 7, 0, "Music jukebox mode"));
		INT_RANGES.put(CustomizationKeys.PERF_FPS_CAP, new IntRange(0, 240, 60, "FPS cap (0=unlimited, 30-240)"));
		INT_RANGES.put(CustomizationKeys.PERF_PARTICLES, new IntRange(0, 3, 2, "Particle density (0-3)"));
	}

	public static ValidationResult validateSetting(String key, Object value) {
		if (key == null || key.isEmpty()) {
			return ValidationResult.failure("Setting key cannot be null or empty", null);
		}
		if (value == null) {
			return ValidationResult.failure("Setting value cannot be null for key: " + key, null);
		}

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

	private static ValidationResult validateFloat(String key, float value) {
		FloatRange range = FLOAT_RANGES.get(key);
		if (range == null) {
			return ValidationResult.warning("Unknown float setting: " + key + " (allowing value: " + value + ")");
		}
		if (Float.isNaN(value) || Float.isInfinite(value)) {
			return ValidationResult.failure("Float value is NaN/Infinite for " + key, range.defaultValue);
		}
		if (value < range.min) {
			return ValidationResult.failure(range.description + " is below minimum (" + value + " < " + range.min + ")", range.min);
		}
		if (value > range.max) {
			return ValidationResult.failure(range.description + " is above maximum (" + value + " > " + range.max + ")", range.max);
		}
		return ValidationResult.success();
	}

	private static ValidationResult validateInt(String key, int value) {
		IntRange range = INT_RANGES.get(key);
		if (range == null) {
			return ValidationResult.warning("Unknown int setting: " + key + " (allowing value: " + value + ")");
		}
		if (value < range.min) {
			return ValidationResult.failure(range.description + " is below minimum (" + value + " < " + range.min + ")", range.min);
		}
		if (value > range.max) {
			return ValidationResult.failure(range.description + " is above maximum (" + value + " > " + range.max + ")", range.max);
		}
		return ValidationResult.success();
	}

	private static ValidationResult validateBoolean(String key, boolean value) {
		if (CustomizationDefaults.hasBoolDefault(key) || isKnownSetting(key)) {
			return ValidationResult.success();
		}
		return ValidationResult.warning("Unknown boolean setting: " + key);
	}

	private static ValidationResult validateString(String key, String value) {
		if (SPDSettings.KEY_THEME.equals(key)) {
			if (VALID_THEMES.contains(value)) {
				return ValidationResult.success();
			}
			return ValidationResult.warning("Unknown theme value: " + value);
		}
		return ValidationResult.success();
	}

	public static ValidationResult checkForImpossibilities() {
		List<String> warnings = new ArrayList<>();

		float heroHealth = SPDSettings.getFloat(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
		if (heroHealth < 0.1f) {
			warnings.add("Hero health multiplier is dangerously low (" + heroHealth + ")");
		}
		float heroSpeed = SPDSettings.getFloat(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
		if (heroSpeed < 0.1f) {
			warnings.add("Hero speed multiplier is dangerously low (" + heroSpeed + ")");
		}
		boolean oneHp = SPDSettings.getBoolean(CustomizationKeys.MECH_ONE_HP, false);
		boolean permablind = SPDSettings.getBoolean(CustomizationKeys.MECH_PERMABLIND, false);
		if (oneHp && permablind) {
			warnings.add("One HP + Permablind is extremely punishing!");
		}
		int hungerEffect = SPDSettings.getInt(CustomizationKeys.MECH_HUNGER_EFFECT, 0);
		int foodMode = SPDSettings.getInt(CustomizationKeys.MECH_FOOD_RESTORATION, 0);
		if (hungerEffect == 3 && foodMode == 0) {
			warnings.add("Instant-death starvation with vanilla food is very unforgiving.");
		}

		if (!warnings.isEmpty()) {
			return new ValidationResult(true, null, warnings, null);
		}
		return ValidationResult.success();
	}

	public static ValidationResult validateAllCurrentSettings() {
		List<String> allWarnings = new ArrayList<>();
		int errorCount = 0;

		for (String key : FLOAT_RANGES.keySet()) {
			float value = SPDSettings.getFloat(key, FLOAT_RANGES.get(key).defaultValue);
			ValidationResult result = validateFloat(key, value);
			if (!result.isValid) {
				allWarnings.add("ERROR in " + key + ": " + result.errorMessage);
				errorCount++;
				GLog.w("SettingsValidator: Auto-correcting " + key + " from " + value + " to " + result.correctedValue);
				SPDSettings.put(key, (Float) result.correctedValue);
			}
		}

		for (String key : INT_RANGES.keySet()) {
			int value = SPDSettings.getInt(key, INT_RANGES.get(key).defaultValue);
			ValidationResult result = validateInt(key, value);
			if (!result.isValid) {
				allWarnings.add("ERROR in " + key + ": " + result.errorMessage);
				errorCount++;
				GLog.w("SettingsValidator: Auto-correcting " + key + " from " + value + " to " + result.correctedValue);
				SPDSettings.put(key, (Integer) result.correctedValue);
			}
		}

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

	public static Object getDefaultValue(String key) {
		Object def = CustomizationDefaults.getDefaultObject(key);
		if (def != null) return def;
		FloatRange floatRange = FLOAT_RANGES.get(key);
		if (floatRange != null) return floatRange.defaultValue;
		IntRange intRange = INT_RANGES.get(key);
		if (intRange != null) return intRange.defaultValue;
		return false;
	}

	public static boolean isKnownSetting(String key) {
		return CustomizationDefaults.getType(key) != null
				|| FLOAT_RANGES.containsKey(key)
				|| INT_RANGES.containsKey(key)
				|| (key != null && (key.startsWith("custom_")
				|| key.equals(SPDSettings.KEY_HERO_INVULNERABLE)
				|| key.equals(SPDSettings.KEY_HERO_INFINITE_HUNGER)
				|| key.equals(SPDSettings.KEY_CUSTOM_MODE)
				|| key.equals(SPDSettings.KEY_INVERT_COLORS)
				|| key.equals(SPDSettings.KEY_THEME)));
	}
}
