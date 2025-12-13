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
 * Metadata for customization settings including tooltips and danger warnings.
 * Helps reduce analysis paralysis by providing guidance on what each setting does.
 *
 * Design Goals:
 * 1. Reduce analysis paralysis: Tooltips explain each setting
 * 2. Prevent mistakes: Danger warnings for settings that trivialize content
 * 3. Guide new users: Helpful descriptions and recommended ranges
 */
public class SettingMetadata {

	/**
	 * Setting danger level (affects visual styling)
	 */
	public enum DangerLevel {
		SAFE,      // Normal setting
		WARNING    // Trivializes content or breaks game balance
	}

	/**
	 * Metadata for a single setting
	 */
	public static class Metadata {
		public final String tooltip;
		public final DangerLevel danger;

		public Metadata(String tooltip, DangerLevel danger) {
			this.tooltip = tooltip;
			this.danger = danger;
		}
	}

	// Metadata storage
	private static final Map<String, Metadata> METADATA = new HashMap<>();

	static {
		// ===== HERO SETTINGS =====
		METADATA.put(CustomizationKeys.HERO_ATTACK_STRENGTH,
			new Metadata("Multiplies hero damage output. 2.0x = double damage.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_STARTING_LEVEL,
			new Metadata("Hero starts at this level. Higher = more skills/stats.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER,
			new Metadata("Multiplies hero max HP. 0.5x = half health, 2.0x = double.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_STARTING_STRENGTH,
			new Metadata("Starting strength stat. Affects weapon/armor requirements.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_SPEED_MULTIPLIER,
			new Metadata("Attack/movement speed. 2.0x = twice as fast.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER,
			new Metadata("Experience gain rate. 2.0x = level up twice as fast.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_ACCURACY,
			new Metadata("Hit chance multiplier. Higher = land attacks more often.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_EVASION,
			new Metadata("Dodge chance multiplier. Higher = avoid attacks more often.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_VISION,
			new Metadata("View distance in tiles. Default is 8 tiles.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_GOLD,
			new Metadata("Starting gold amount. Buy items from shops immediately!", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_INVULNERABLE,
			new Metadata("WARNING: Hero takes ZERO damage. Trivializes all content!", DangerLevel.WARNING));

		METADATA.put(CustomizationKeys.HERO_INFINITE_HUNGER,
			new Metadata("Hunger never decreases. Removes food management.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.HERO_NO_FALL_DAMAGE,
			new Metadata("WARNING: Removes chasm damage. Makes exploration risk-free.", DangerLevel.WARNING));

		METADATA.put(CustomizationKeys.HERO_SEE_ALL,
			new Metadata("WARNING: Reveals entire map. Removes exploration aspect.", DangerLevel.WARNING));

		METADATA.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE,
			new Metadata("WARNING: Immune to trap damage. Removes environmental hazard.", DangerLevel.WARNING));

		// ===== ALLY SETTINGS =====
		METADATA.put(CustomizationKeys.ALLY_HEALTH,
			new Metadata("Multiplies ally max HP. 2.0x = double health.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ALLY_DAMAGE,
			new Metadata("Multiplies ally damage output. 2.0x = double damage.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ALLY_SPEED,
			new Metadata("Ally attack/movement speed. 2.0x = twice as fast.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.MAX_ALLIES,
			new Metadata("Maximum allied NPCs. Vanilla is 1 (e.g., ghost, golem).", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ALLY_INVULNERABLE,
			new Metadata("WARNING: Allies take zero damage. Makes them immortal tanks.", DangerLevel.WARNING));

		METADATA.put(CustomizationKeys.ALLY_FAST_REGEN,
			new Metadata("Allies regenerate health rapidly. Reduces downtime.", DangerLevel.SAFE));

		// ===== ENEMY SETTINGS =====
		METADATA.put(CustomizationKeys.ENEMY_HEALTH,
			new Metadata("Multiplies enemy HP. 2.0x = double health (tankier enemies).", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ENEMY_DAMAGE,
			new Metadata("Multiplies enemy damage. 2.0x = double damage (harder hits).", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ENEMY_SPEED,
			new Metadata("Enemy attack/movement speed. 2.0x = twice as fast.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ENEMY_ACCURACY,
			new Metadata("Enemy hit chance. Higher = they land attacks more often.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ENEMY_SPAWN_RATE,
			new Metadata("Enemy spawn frequency. 2.0x = twice as many enemies.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.ENEMY_DROP_RATE,
			new Metadata("Item drop chance. 2.0x = double loot from enemies.", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.BOSS_HEALTH,
			new Metadata("Multiplies boss HP. 2.0x = double health (longer fights).", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.BOSS_DAMAGE,
			new Metadata("Multiplies boss damage. 2.0x = double damage (deadlier).", DangerLevel.SAFE));

		METADATA.put(CustomizationKeys.DISABLE_ENEMIES,
			new Metadata("WARNING: No enemies spawn. Turns game into walking simulator.", DangerLevel.WARNING));

		METADATA.put(CustomizationKeys.PASSIVE_ENEMIES,
			new Metadata("Enemies won't attack unless provoked. Peaceful mode.", DangerLevel.SAFE));
	}

	/**
	 * Get metadata for a setting key.
	 * @param key The setting key
	 * @return Metadata, or null if key has no metadata
	 */
	public static Metadata get(String key) {
		return METADATA.get(key);
	}

	/**
	 * Check if a setting is marked as dangerous.
	 * @param key The setting key
	 * @return True if setting has WARNING danger level
	 */
	public static boolean isDangerous(String key) {
		Metadata meta = METADATA.get(key);
		return meta != null && meta.danger == DangerLevel.WARNING;
	}

	/**
	 * Get tooltip text for a setting.
	 * @param key The setting key
	 * @return Tooltip text, or empty string if no tooltip
	 */
	public static String getTooltip(String key) {
		Metadata meta = METADATA.get(key);
		return meta != null ? meta.tooltip : "";
	}

	// Private constructor to prevent instantiation
	private SettingMetadata() {}
}
