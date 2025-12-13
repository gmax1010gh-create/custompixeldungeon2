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

package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.watabou.utils.Random;

/**
 * RandomizationApplier - Lifecycle Coordinator for Randomization System
 *
 * PHASE 3: Backend Integration
 *
 * Applies randomization settings from CustomRunConfig at specific game lifecycle points.
 * This class keeps RandomizationManager pure (logic only) and decouples from game systems.
 *
 * Integration Points:
 * - applyHeroRandomization() - Called from Dungeon.init() after hero created
 * - applyFloorRandomization() - Called from Dungeon.switchLevel() per floor
 * - Interceptor hooks in Generator.java, Level.java for item/mob generation
 */
public class RandomizationApplier {

	/**
	 * Apply hero randomization at game start.
	 * Called from: Dungeon.init() after hero is created but before first turn
	 *
	 * PHASE 3.1: Hero Randomization
	 * - Random Hero Class: Select different class at game start
	 * - Random Starting Gear: Generate random starting equipment
	 * - Random Talent Tree: Shuffle talent selection
	 * - Random Hero Stats: Reroll base stats
	 */
	public static void applyHeroRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
		if (hero == null || rand == null) {
			return;
		}

		// === PHASE 3.1.1: Random Hero Class ===
		// WARNING: This is complex as it requires re-initializing hero abilities, talents, etc.
		// For now, we'll implement via class swap after hero creation
		if (rand.randomHeroClass) {
			HeroClass originalClass = hero.heroClass;
			HeroClass newClass = getRandomHeroClass(originalClass);

			if (newClass != originalClass) {
				// Swap hero class
				hero.heroClass = newClass;
				// Re-initialize class-specific features (will need to expand)
				// This is complex and may require hero re-creation in some cases
			}
		}

		// === PHASE 3.1.2: Random Starting Gear ===
		if (rand.randomStartingGear) {
			// Clear existing starting gear (keep some basic items)
			java.util.ArrayList<Item> backpackCopy = new java.util.ArrayList<>(hero.belongings.backpack.items);
			for (Item item : backpackCopy) {
				if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.keys.Key)) {
					item.detach(hero.belongings.backpack);
				}
			}

			// Generate random starting equipment
			// Create random weapon, armor from tier 1
			Item randomWeapon = Generator.randomWeapon();
			Item randomArmor = Generator.randomArmor();

			if (randomWeapon != null) randomWeapon.collect();
			if (randomArmor != null) randomArmor.collect();

			// Generate 2-3 random consumables (potions and scrolls)
			for (int i = 0; i < Random.Int(2, 4); i++) {
				Generator.Category category = Random.Int(2) == 0 ?
					Generator.Category.POTION : Generator.Category.SCROLL;
				Item consumable = Generator.random(category);
				if (consumable != null) consumable.collect();
			}
		}

		// === PHASE 3.1.3: Random Talent Tree ===
		// Talent randomization is complex and requires Talent system integration
		// Placeholder for future implementation
		if (rand.randomTalentTree) {
			// TODO: Implement talent tree shuffling
			// This requires understanding how talents are selected/stored
		}

		// === PHASE 3.1.4: Random Hero Stats (Initial) ===
		if (rand.randomHeroStats) {
			int intensity = rand.randomHeroStatsIntensity; // 0=Low, 1=Medium, 2=High

			// Reroll base stats with variance based on intensity
			// Base stats (before items/buffs): STR, HP, etc.
			int originalStr = hero.STR;
			int originalHP = hero.HP;

			// Apply variance based on intensity
			// Low (0): ±1, Medium (1): ±2, High (2): ±3
			int strVariance = intensity + 1;
			int hpVariance = (intensity + 1) * 5;

			hero.STR = originalStr + Random.Int(-strVariance, strVariance + 1);
			hero.HP = originalHP + Random.Int(-hpVariance, hpVariance + 1);
			hero.HT = hero.HP;

			// Clamp to reasonable ranges
			hero.STR = Math.max(8, Math.min(20, hero.STR));
			hero.HP = Math.max(20, Math.min(150, hero.HP));
			hero.HT = hero.HP;
		}
	}

	/**
	 * Apply floor-specific randomization.
	 * Called from: Dungeon.switchLevel() on every floor transition
	 *
	 * PHASE 3.2: Level/Floor Randomization
	 * PHASE 3.5: Per-Turn Randomization (called each floor)
	 */
	public static void applyFloorRandomization(int depth, CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null) {
			return;
		}

		// === PHASE 3.5.1: Random Hero Stats Per Floor ===
		if (rand.randomHeroStats && Dungeon.hero != null) {
			int intensity = rand.randomHeroStatsIntensity;
			int strVariance = intensity + 1;

			// Re-roll hero stats each floor
			int baseStr = 10 + depth;  // Approximate scaling
			Dungeon.hero.STR = baseStr + Random.Int(-strVariance, strVariance + 1);
			Dungeon.hero.STR = Math.max(8, Math.min(25, Dungeon.hero.STR));
		}

		// === PHASE 3.5.2: Random Music Tracks ===
		if (rand.randomMusicTracks) {
			// TODO: Implement music track randomization
			// Would hook into Music.java and select random track
		}
	}

	/**
	 * Select a random hero class, different from current class.
	 * Helper method for Random Hero Class randomization.
	 */
	private static HeroClass getRandomHeroClass(HeroClass currentClass) {
		HeroClass[] classes = HeroClass.values();
		HeroClass selected;

		do {
			selected = Random.element(classes);
		} while (selected == currentClass);

		return selected;
	}

	/**
	 * Checks if randomization is enabled and safe to apply.
	 * Prevents application outside custom runs.
	 */
	public static boolean isRandomizationActive() {
		return Dungeon.customRunConfig != null &&
		       Dungeon.customRunConfig.isCustomRun &&
		       Dungeon.customRunConfig.randomization != null;
	}

	/**
	 * Lock randomization settings to prevent mid-game changes.
	 * Called after Dungeon.init() completes.
	 * FUTURE: Implement via CustomRunConfig.lock() method
	 */
	public static void lockRandomizationSettings() {
		if (Dungeon.customRunConfig != null) {
			// TODO: Implement config locking mechanism
			// Prevents WndRandomizations from changing settings during active game
		}
	}

	/**
	 * PHASE 3.2: Level Generation Randomization
	 * Called from Dungeon.nextLevel() to apply level-specific randomization
	 */
	public static void applyLevelRandomization(CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null) return;

		// === PHASE 3.2.1: Random Floor Themes ===
		if (rand.randomFloorThemes) {
			// TODO: Select random level theme from available painters
			// Hooks into Level.paint() or painter selection
		}

		// === PHASE 3.2.2: Random Level Sizes ===
		if (rand.randomLevelSizes != 1.0f) {
			// TODO: Scale level dimensions based on randomLevelSizes multiplier
			// Hooks into Level.create() and builder initialization
		}

		// === PHASE 3.2.3: Random Boss Encounters ===
		if (rand.randomBossEncounters) {
			// TODO: Select random boss from pool instead of depth-based
			// Uses RandomizationManager.getRandomBoss()
		}

		// === PHASE 3.2.4: Random Enemy Spawns ===
		if (rand.randomEnemySpawns) {
			// TODO: Use random mob pools instead of depth-appropriate
			// Hooks into Level.createMob() and MobSpawner
		}
	}

	/**
	 * PHASE 3.3: Item Generation Randomization
	 * Hooks for Generator.java item generation
	 * These are called as interceptors from Generator methods
	 */

	/**
	 * Intercept item generation for Random Drop Tables
	 */
	public static boolean shouldRandomizeDropTable(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomDropTables;
	}

	/**
	 * Intercept item generation for Random Enchants/Glyphs
	 */
	public static boolean shouldRandomizeEnchants(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomEnchantsGlyphs;
	}

	/**
	 * PHASE 3.4: Consumable Effect Randomization
	 * TODO: Implement potion/scroll effect randomization
	 */
	public static boolean shouldRandomizeConsumables(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomConsumableEffects;
	}

	/**
	 * Check if surprise events should trigger
	 */
	public static boolean shouldCheckSurpriseEvents(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomSurpriseEvents > 0;
	}

	/**
	 * Get surprise events frequency (0-3)
	 * 0 = None, 1 = Rare, 2 = Common, 3 = Constant
	 */
	public static int getSurpriseEventFrequency(CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null) return 0;
		return rand.randomSurpriseEvents;
	}

	/**
	 * Get hunger rate multiplier
	 */
	public static float getHungerRateMultiplier(CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null || rand.randomHungerRate == 0) return 1.0f;
		return rand.randomHungerRate;
	}
}
