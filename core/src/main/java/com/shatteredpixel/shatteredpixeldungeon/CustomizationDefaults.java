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

package com.shatteredpixel.shatteredpixeldungeon;

import java.util.HashMap;
import java.util.Map;

/**
 * Single source of truth for all customization default values.
 * Used by both Customizations.java and UI reset buttons to ensure consistency.
 *
 * Design Pattern: Central configuration store with type-safe accessors.
 *
 * Benefits:
 * - DRY: Default values defined in one place only
 * - Type Safety: Separate methods for int, float, boolean prevent type errors
 * - Maintainability: Changing a default updates everywhere automatically
 * - Consistency: UI reset and Customizations.java use same defaults
 */
public class CustomizationDefaults {

	// Default values organized by type
	private static final Map<String, Float> FLOAT_DEFAULTS = new HashMap<>();
	private static final Map<String, Integer> INT_DEFAULTS = new HashMap<>();
	private static final Map<String, Boolean> BOOL_DEFAULTS = new HashMap<>();

	static {
		// Initialize float defaults (all multipliers)
		// Hero multipliers
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_ACCURACY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_EVASION, 1.0f);

		// Ally multipliers
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_SPEED, 1.0f);

		// Enemy multipliers
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_SPEED, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_ACCURACY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_DROP_RATE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.BOSS_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.BOSS_DAMAGE, 1.0f);

		// Initialize int defaults
		INT_DEFAULTS.put(CustomizationKeys.HERO_STARTING_LEVEL, 1);
		INT_DEFAULTS.put(CustomizationKeys.HERO_STARTING_STRENGTH, 10);
		INT_DEFAULTS.put(CustomizationKeys.HERO_VISION, 8);
		INT_DEFAULTS.put(CustomizationKeys.HERO_GOLD, 0);
		INT_DEFAULTS.put(CustomizationKeys.MAX_ALLIES, 1);

		// Initialize boolean defaults (all false)
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_INVULNERABLE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_SEE_ALL, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.ALLY_INVULNERABLE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.ALLY_FAST_REGEN, false);
		BOOL_DEFAULTS.put(CustomizationKeys.DISABLE_ENEMIES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.PASSIVE_ENEMIES, false);
	}

	/**
	 * Get default float value for a setting key.
	 * @param key The setting key (use CustomizationKeys constants)
	 * @return Default float value, or 1.0f if key is unknown
	 */
	public static float getFloatDefault(String key) {
		return FLOAT_DEFAULTS.getOrDefault(key, 1.0f);
	}

	/**
	 * Get default int value for a setting key.
	 * @param key The setting key (use CustomizationKeys constants)
	 * @return Default int value, or 0 if key is unknown
	 */
	public static int getIntDefault(String key) {
		return INT_DEFAULTS.getOrDefault(key, 0);
	}

	/**
	 * Get default boolean value for a setting key.
	 * @param key The setting key (use CustomizationKeys constants)
	 * @return Default boolean value, or false if key is unknown
	 */
	public static boolean getBoolDefault(String key) {
		return BOOL_DEFAULTS.getOrDefault(key, false);
	}

	/**
	 * Check if a key has a defined float default.
	 * Useful for validation and debugging.
	 */
	public static boolean hasFloatDefault(String key) {
		return FLOAT_DEFAULTS.containsKey(key);
	}

	/**
	 * Check if a key has a defined int default.
	 * Useful for validation and debugging.
	 */
	public static boolean hasIntDefault(String key) {
		return INT_DEFAULTS.containsKey(key);
	}

	/**
	 * Check if a key has a defined boolean default.
	 * Useful for validation and debugging.
	 */
	public static boolean hasBoolDefault(String key) {
		return BOOL_DEFAULTS.containsKey(key);
	}

	// Private constructor to prevent instantiation (utility class)
	private CustomizationDefaults() {}
}
