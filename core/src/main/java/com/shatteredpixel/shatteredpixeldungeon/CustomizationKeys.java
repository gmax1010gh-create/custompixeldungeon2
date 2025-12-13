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

/**
 * Centralized constants for all customization setting keys.
 * This prevents magic strings throughout the codebase and ensures compiler-checked references.
 *
 * Usage:
 *   SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, 5);
 *   int level = SPDSettings.getInt(CustomizationKeys.HERO_STARTING_LEVEL, 1);
 */
public class CustomizationKeys {

	// Hero Settings (from SPDSettings constants)
	public static final String HERO_ATTACK_STRENGTH = SPDSettings.KEY_HERO_ATTACK_STRENGTH;
	public static final String HERO_HEALTH_MULTIPLIER = SPDSettings.KEY_HERO_HEALTH_MULTIPLIER;
	public static final String HERO_SPEED_MULTIPLIER = SPDSettings.KEY_HERO_SPEED_MULTIPLIER;
	public static final String HERO_INVULNERABLE = SPDSettings.KEY_HERO_INVULNERABLE;
	public static final String HERO_INFINITE_HUNGER = SPDSettings.KEY_HERO_INFINITE_HUNGER;

	// Hero Extended Settings
	public static final String HERO_STARTING_LEVEL = "custom_hero_starting_level";
	public static final String HERO_STARTING_STRENGTH = "custom_hero_starting_strength";
	public static final String HERO_EXP_GAIN_MULTIPLIER = "custom_hero_exp_gain_multiplier";
	public static final String HERO_ACCURACY = "custom_hero_accuracy";
	public static final String HERO_EVASION = "custom_hero_evasion";
	public static final String HERO_VISION = "custom_hero_vision";
	public static final String HERO_GOLD = "custom_hero_gold";
	public static final String HERO_NO_FALL_DAMAGE = "custom_hero_no_fall_damage";
	public static final String HERO_SEE_ALL = "custom_hero_see_all";
	public static final String HERO_NO_TRAP_DAMAGE = "custom_hero_no_trap_damage";

	// Ally Settings
	public static final String ALLY_HEALTH = "custom_ally_health";
	public static final String ALLY_DAMAGE = "custom_ally_damage";
	public static final String ALLY_SPEED = "custom_ally_speed";
	public static final String MAX_ALLIES = "custom_max_allies";
	public static final String ALLY_INVULNERABLE = "custom_ally_invulnerable";
	public static final String ALLY_FAST_REGEN = "custom_ally_fast_regen";

	// Enemy Settings
	public static final String ENEMY_HEALTH = "custom_enemy_health";
	public static final String ENEMY_DAMAGE = "custom_enemy_damage";
	public static final String ENEMY_SPEED = "custom_enemy_speed";
	public static final String ENEMY_ACCURACY = "custom_enemy_accuracy";
	public static final String ENEMY_SPAWN_RATE = "custom_enemy_spawn_rate";
	public static final String ENEMY_DROP_RATE = "custom_enemy_drop_rate";
	public static final String BOSS_HEALTH = "custom_boss_health";
	public static final String BOSS_DAMAGE = "custom_boss_damage";
	public static final String DISABLE_ENEMIES = "custom_disable_enemies";
	public static final String PASSIVE_ENEMIES = "custom_passive_enemies";

	// Private constructor to prevent instantiation (utility class)
	private CustomizationKeys() {}
}
