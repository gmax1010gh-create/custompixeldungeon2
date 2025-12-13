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
 * Difficulty presets for customization window.
 * Provides one-click difficulty configurations to reduce analysis paralysis.
 *
 * Design Rationale:
 * - Easy: Forgiving, ideal for new players or casual playthroughs
 * - Normal: Vanilla balance (all multipliers = 1.0x)
 * - Hard: Challenging but fair for experienced players
 * - Nightmare: Extreme difficulty for masochists
 * - Custom: User-defined (no preset values)
 */
public enum DifficultyPreset {

	EASY("Easy", "Forgiving difficulty for new players"),
	NORMAL("Normal", "Vanilla game balance"),
	HARD("Hard", "Challenging for experienced players"),
	NIGHTMARE("Nightmare", "Extreme difficulty"),
	CUSTOM("Custom", "User-defined settings");

	public final String label;
	public final String description;

	DifficultyPreset(String label, String description) {
		this.label = label;
		this.description = description;
	}

	/**
	 * Apply this preset's values to all customization settings.
	 * Does nothing for CUSTOM preset.
	 */
	public void apply() {
		switch (this) {
			case EASY:
				applyEasy();
				break;
			case NORMAL:
				applyNormal();
				break;
			case HARD:
				applyHard();
				break;
			case NIGHTMARE:
				applyNightmare();
				break;
			case CUSTOM:
				// Do nothing - user will adjust manually
				break;
		}
	}

	/**
	 * Easy Mode: Hero stronger, enemies weaker
	 * - Hero: 1.5x health, 1.2x damage, 1.2x speed
	 * - Enemies: 0.5x health, 0.7x damage, 0.8x spawn rate
	 * - Allies: 1.5x health
	 */
	private void applyEasy() {
		// Hero buffs
		SPDSettings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.5f);
		SPDSettings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.2f);
		SPDSettings.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.2f);
		SPDSettings.put(CustomizationKeys.HERO_ACCURACY, 1.2f);
		SPDSettings.put(CustomizationKeys.HERO_EVASION, 1.2f);
		SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 1.3f);

		// Hero defaults
		SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, 1);
		SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, 10);
		SPDSettings.put(CustomizationKeys.HERO_VISION, 8);
		SPDSettings.put(CustomizationKeys.HERO_GOLD, 100);

		// Hero toggles
		SPDSettings.put(CustomizationKeys.HERO_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, false);
		SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, false);

		// Ally buffs
		SPDSettings.put(CustomizationKeys.ALLY_HEALTH, 1.5f);
		SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, 1.2f);
		SPDSettings.put(CustomizationKeys.ALLY_SPEED, 1.0f);
		SPDSettings.put(CustomizationKeys.MAX_ALLIES, 2);
		SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, true);

		// Enemy nerfs
		SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, 0.6f);
		SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, 0.7f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPEED, 0.9f);
		SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, 0.8f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, 0.8f);
		SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, 1.3f);
		SPDSettings.put(CustomizationKeys.BOSS_HEALTH, 0.7f);
		SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, 0.8f);
		SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, false);
		SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, false);

		// Apply runtime changes
		Customizations.heroHealthMultiplier(1.5f);
		Customizations.heroAttackStrength(1.2f);
		Customizations.heroSpeedMultiplier(1.2f);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	/**
	 * Normal Mode: Vanilla balance (all 1.0x)
	 */
	private void applyNormal() {
		// Reset all to defaults
		resetToDefaults();
	}

	/**
	 * Hard Mode: Hero slightly weaker, enemies stronger
	 * - Hero: 0.8x health, 1.0x damage
	 * - Enemies: 1.3x health, 1.2x damage, 1.2x spawn rate
	 */
	private void applyHard() {
		// Hero nerfs
		SPDSettings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.8f);
		SPDSettings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
		SPDSettings.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
		SPDSettings.put(CustomizationKeys.HERO_ACCURACY, 1.0f);
		SPDSettings.put(CustomizationKeys.HERO_EVASION, 0.9f);
		SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 0.9f);

		// Hero defaults
		SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, 1);
		SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, 10);
		SPDSettings.put(CustomizationKeys.HERO_VISION, 8);
		SPDSettings.put(CustomizationKeys.HERO_GOLD, 0);

		// Hero toggles
		SPDSettings.put(CustomizationKeys.HERO_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, false);
		SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, false);

		// Ally nerfs
		SPDSettings.put(CustomizationKeys.ALLY_HEALTH, 0.8f);
		SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, 1.0f);
		SPDSettings.put(CustomizationKeys.ALLY_SPEED, 1.0f);
		SPDSettings.put(CustomizationKeys.MAX_ALLIES, 1);
		SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, false);

		// Enemy buffs
		SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, 1.3f);
		SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, 1.2f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPEED, 1.1f);
		SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, 1.2f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.2f);
		SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, 0.9f);
		SPDSettings.put(CustomizationKeys.BOSS_HEALTH, 1.5f);
		SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, 1.3f);
		SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, false);
		SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, false);

		// Apply runtime changes
		Customizations.heroHealthMultiplier(0.8f);
		Customizations.heroAttackStrength(1.0f);
		Customizations.heroSpeedMultiplier(1.0f);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	/**
	 * Nightmare Mode: Extreme difficulty
	 * - Hero: 0.6x health, 0.8x damage
	 * - Enemies: 2.0x health, 1.8x damage, 1.5x spawn rate
	 * - Bosses: 2.5x health, 2.0x damage
	 */
	private void applyNightmare() {
		// Hero severe nerfs
		SPDSettings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.6f);
		SPDSettings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 0.8f);
		SPDSettings.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 0.9f);
		SPDSettings.put(CustomizationKeys.HERO_ACCURACY, 0.8f);
		SPDSettings.put(CustomizationKeys.HERO_EVASION, 0.8f);
		SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 0.7f);

		// Hero defaults
		SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, 1);
		SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, 10);
		SPDSettings.put(CustomizationKeys.HERO_VISION, 6);
		SPDSettings.put(CustomizationKeys.HERO_GOLD, 0);

		// Hero toggles
		SPDSettings.put(CustomizationKeys.HERO_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, false);
		SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, false);
		SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, false);

		// Ally severe nerfs
		SPDSettings.put(CustomizationKeys.ALLY_HEALTH, 0.6f);
		SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, 0.8f);
		SPDSettings.put(CustomizationKeys.ALLY_SPEED, 0.9f);
		SPDSettings.put(CustomizationKeys.MAX_ALLIES, 1);
		SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, false);
		SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, false);

		// Enemy extreme buffs
		SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, 2.0f);
		SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, 1.8f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPEED, 1.3f);
		SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, 1.5f);
		SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.5f);
		SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, 0.7f);
		SPDSettings.put(CustomizationKeys.BOSS_HEALTH, 2.5f);
		SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, 2.0f);
		SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, false);
		SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, false);

		// Apply runtime changes
		Customizations.heroHealthMultiplier(0.6f);
		Customizations.heroAttackStrength(0.8f);
		Customizations.heroSpeedMultiplier(0.9f);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	/**
	 * Reset all settings to vanilla defaults (shared by NORMAL preset and reset button)
	 */
	private void resetToDefaults() {
		// Hero settings
		SPDSettings.put(CustomizationKeys.HERO_ATTACK_STRENGTH, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_ATTACK_STRENGTH));
		SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_STARTING_LEVEL));
		SPDSettings.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_HEALTH_MULTIPLIER));
		SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_STARTING_STRENGTH));
		SPDSettings.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_SPEED_MULTIPLIER));
		SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER));
		SPDSettings.put(CustomizationKeys.HERO_ACCURACY, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_ACCURACY));
		SPDSettings.put(CustomizationKeys.HERO_EVASION, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_EVASION));
		SPDSettings.put(CustomizationKeys.HERO_VISION, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_VISION));
		SPDSettings.put(CustomizationKeys.HERO_GOLD, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_GOLD));
		SPDSettings.put(CustomizationKeys.HERO_INVULNERABLE, CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_INVULNERABLE));
		SPDSettings.put(CustomizationKeys.HERO_INFINITE_HUNGER, CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_INFINITE_HUNGER));
		SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_NO_FALL_DAMAGE));
		SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_SEE_ALL));
		SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_NO_TRAP_DAMAGE));

		// Ally settings
		SPDSettings.put(CustomizationKeys.ALLY_HEALTH, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_HEALTH));
		SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_DAMAGE));
		SPDSettings.put(CustomizationKeys.ALLY_SPEED, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_SPEED));
		SPDSettings.put(CustomizationKeys.MAX_ALLIES, CustomizationDefaults.getIntDefault(CustomizationKeys.MAX_ALLIES));
		SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, CustomizationDefaults.getBoolDefault(CustomizationKeys.ALLY_INVULNERABLE));
		SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, CustomizationDefaults.getBoolDefault(CustomizationKeys.ALLY_FAST_REGEN));

		// Enemy settings
		SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_HEALTH));
		SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_DAMAGE));
		SPDSettings.put(CustomizationKeys.ENEMY_SPEED, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_SPEED));
		SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_ACCURACY));
		SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_SPAWN_RATE));
		SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_DROP_RATE));
		SPDSettings.put(CustomizationKeys.BOSS_HEALTH, CustomizationDefaults.getFloatDefault(CustomizationKeys.BOSS_HEALTH));
		SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, CustomizationDefaults.getFloatDefault(CustomizationKeys.BOSS_DAMAGE));
		SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, CustomizationDefaults.getBoolDefault(CustomizationKeys.DISABLE_ENEMIES));
		SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, CustomizationDefaults.getBoolDefault(CustomizationKeys.PASSIVE_ENEMIES));

		// Apply runtime changes
		Customizations.heroHealthMultiplier(1.0f);
		Customizations.heroAttackStrength(1.0f);
		Customizations.heroSpeedMultiplier(1.0f);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	/**
	 * Detect which preset is currently active based on settings.
	 * Used to show current preset in UI.
	 *
	 * @return The matching preset, or CUSTOM if settings don't match any preset
	 */
	public static DifficultyPreset detectCurrentPreset() {
		// Check EASY preset
		if (matchesPreset(EASY)) return EASY;
		// Check NORMAL preset
		if (matchesPreset(NORMAL)) return NORMAL;
		// Check HARD preset
		if (matchesPreset(HARD)) return HARD;
		// Check NIGHTMARE preset
		if (matchesPreset(NIGHTMARE)) return NIGHTMARE;

		// No match - must be custom
		return CUSTOM;
	}

	/**
	 * Check if current settings match a preset.
	 * Only checks key distinguishing values for performance.
	 */
	private static boolean matchesPreset(DifficultyPreset preset) {
		float heroHealth = SPDSettings.getFloat(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
		float heroAttack = SPDSettings.getFloat(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
		float enemyHealth = SPDSettings.getFloat(CustomizationKeys.ENEMY_HEALTH, 1.0f);
		float enemyDamage = SPDSettings.getFloat(CustomizationKeys.ENEMY_DAMAGE, 1.0f);

		switch (preset) {
			case EASY:
				return closeEnough(heroHealth, 1.5f) && closeEnough(heroAttack, 1.2f) &&
					   closeEnough(enemyHealth, 0.6f) && closeEnough(enemyDamage, 0.7f);
			case NORMAL:
				return closeEnough(heroHealth, 1.0f) && closeEnough(heroAttack, 1.0f) &&
					   closeEnough(enemyHealth, 1.0f) && closeEnough(enemyDamage, 1.0f);
			case HARD:
				return closeEnough(heroHealth, 0.8f) && closeEnough(heroAttack, 1.0f) &&
					   closeEnough(enemyHealth, 1.3f) && closeEnough(enemyDamage, 1.2f);
			case NIGHTMARE:
				return closeEnough(heroHealth, 0.6f) && closeEnough(heroAttack, 0.8f) &&
					   closeEnough(enemyHealth, 2.0f) && closeEnough(enemyDamage, 1.8f);
			default:
				return false;
		}
	}

	/**
	 * Float comparison with epsilon tolerance for rounding errors
	 */
	private static boolean closeEnough(float a, float b) {
		return Math.abs(a - b) < 0.05f;
	}
}
