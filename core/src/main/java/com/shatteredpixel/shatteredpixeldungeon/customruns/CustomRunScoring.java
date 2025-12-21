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

/**
 * Scoring engine for custom runs.
 * Calculates points based on difficulty modifiers and achievements.
 * Uses geometric mean to prevent single-category exploitation.
 */
public class CustomRunScoring {

	// Base scoring constants
	private static final int BASE_SCORE = 1000;
	private static final int WIN_BONUS = 5000;
	private static final int ASCENSION_BONUS = 10000;
	private static final int FLOOR_SCORE = 100;
	private static final int MOB_SCORE = 5;
	private static final int BOSS_SCORE = 500;

	// Score multiplier categories
	private static class ScoreMultipliers {
		float combat = 1.0f;
		float resources = 1.0f;
		float environment = 1.0f;
		float hero = 1.0f;
		float items = 1.0f;
		float meta = 1.0f;
		float randomization = 1.0f;

		/**
		 * Calculates total multiplier using geometric mean.
		 * This prevents exploitation by requiring balanced difficulty.
		 */
		float total() {
			// FIX Bug #6: Add per-category minimum threshold to prevent exploits
			if (combat < 0.1f || resources < 0.1f || environment < 0.1f ||
					hero < 0.1f || items < 0.1f || meta < 0.1f || randomization < 0.1f) {
				return 0.0f;
			}
			float product = combat * resources * environment * hero * items * meta * randomization;
			return (float) Math.pow(product, 1.0 / 7.0);
		}
	}

	/**
	 * Calculate the final score for a completed custom run.
	 */
	public static int calculateRunScore(CustomRunConfig config, CustomRunStatistics stats) {
		// FIX Bug #3: Call validate() and add explicit exploit checks
		if (!config.isCustomRun || !config.validate())
			return 0;

		// Explicit exploit checks
		if (config.hero.invulnerable ||
				config.items.infiniteConsumables ||
				config.items.infiniteAnkhs) {
			return 0;
		}

		ScoreMultipliers multipliers = new ScoreMultipliers();

		// Calculate multipliers for each category
		calculateCombatMultiplier(config, multipliers);
		calculateResourceMultiplier(config, multipliers);
		calculateEnvironmentMultiplier(config, multipliers);
		calculateHeroMultiplier(config, multipliers);
		calculateItemMultiplier(config, multipliers);
		calculateMetaMultiplier(config, multipliers);
		calculateRandomizationMultiplier(config, multipliers);

		// Get total multiplier (geometric mean prevents exploits)
		float totalMultiplier = multipliers.total();

		// Disqualification check
		if (totalMultiplier <= 0.0f) {
			return 0; // Disqualified run
		}

		// Calculate base progress score
		int progressScore = BASE_SCORE;
		progressScore += stats.deepestFloor * FLOOR_SCORE;
		progressScore += stats.enemiesSlain * MOB_SCORE;
		progressScore += stats.bossesDefeated * BOSS_SCORE;

		// Win bonuses
		if (stats.gameWon) {
			progressScore += WIN_BONUS;
		}
		if (stats.ascended) {
			progressScore += ASCENSION_BONUS;
		}

		// Apply difficulty multiplier
		// FIX Bug #2: Use long arithmetic to prevent integer overflow
		long finalScoreLong = (long) (progressScore * totalMultiplier);
		finalScoreLong = Math.min(finalScoreLong, Integer.MAX_VALUE / 2);
		int finalScore = (int) finalScoreLong;

		// Add achievement bonuses (flat additions, not multiplied)
		// FIX Bug #2: Clamp again after adding bonuses to prevent overflow
		finalScore = Math.min(finalScore + calculateAchievementBonus(config, stats), Integer.MAX_VALUE / 2);

		// Clamp to prevent overflow
		return Math.max(0, Math.min(finalScore, Integer.MAX_VALUE / 2));
	}

	/**
	 * Calculate combat difficulty multiplier
	 */
	private static void calculateCombatMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.CombatModifiers combat = config.combat;

		// Harder enemies = more points
		mult.combat *= Math.pow(combat.enemyHealthMultiplier, 0.8);
		mult.combat *= Math.pow(combat.enemyDamageMultiplier, 1.2); // damage more impactful
		mult.combat *= Math.pow(combat.enemySpeedMultiplier, 0.6);
		mult.combat *= Math.pow(combat.enemyAccuracyMultiplier, 0.5);
		mult.combat *= Math.pow(combat.enemyEvasionMultiplier, 0.5);

		// More spawns = more difficulty
		if (combat.spawnRateMultiplier > 1.0f) {
			mult.combat *= Math.pow(combat.spawnRateMultiplier, 0.7);
		} else if (combat.spawnRateMultiplier < 1.0f) {
			mult.combat *= Math.pow(combat.spawnRateMultiplier, 0.5);
		}

		mult.combat *= Math.pow(1.1, combat.additionalSpawnsPerFloor);

		// Special modifiers
		if (combat.alwaysChampions)
			mult.combat *= 2.0f;
		if (combat.bossesHealOverTime)
			mult.combat *= 1.5f;
		if (combat.bossRespawnsMinions)
			mult.combat *= 1.3f;
		if (combat.enemiesCallForHelp)
			mult.combat *= 1.3f;

		// Boss difficulty
		mult.combat *= Math.pow(combat.bossHealthMultiplier, 0.6);
		mult.combat *= Math.pow(combat.bossDamageMultiplier, 0.8);

		// AI aggression
		switch (combat.aiMode) {
			case PASSIVE:
				mult.combat *= 0.8f;
				break;
			case AGGRESSIVE:
				mult.combat *= 1.3f;
				break;
			case RELENTLESS:
				mult.combat *= 1.6f;
				break;
		}

		// Easier combat penalties
		if (combat.enemyHealthMultiplier < 1.0f) {
			mult.combat *= combat.enemyHealthMultiplier;
		}
		if (combat.enemyDamageMultiplier < 1.0f) {
			mult.combat *= combat.enemyDamageMultiplier;
		}
		if (combat.disableRespawns) {
			mult.combat *= 0.9f; // slight penalty for convenience
		}
	}

	/**
	 * Calculate resource scarcity multiplier
	 */
	private static void calculateResourceMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.ResourceModifiers resources = config.resources;

		// Scarcity = more points
		if (resources.itemDropRateMultiplier < 1.0f) {
			mult.resources *= (2.0f - resources.itemDropRateMultiplier);
		} else if (resources.itemDropRateMultiplier > 1.0f) {
			mult.resources *= Math.pow(0.8f, resources.itemDropRateMultiplier - 1.0f);
		}

		// Equipment drops
		if (resources.equipmentDropRate < 1.0f) {
			mult.resources *= (1.3f - resources.equipmentDropRate * 0.3f);
		} else if (resources.equipmentDropRate > 1.0f) {
			mult.resources *= Math.pow(0.9f, resources.equipmentDropRate - 1.0f);
		}

		// Upgrade economy
		if (resources.upgradeScrollFrequency < 1.0f) {
			mult.resources *= (1.5f - resources.upgradeScrollFrequency * 0.5f);
		} else if (resources.upgradeScrollFrequency > 1.0f) {
			mult.resources *= Math.pow(0.85f, resources.upgradeScrollFrequency - 1.0f);
		}

		if (resources.strengthPotionFrequency < 1.0f) {
			mult.resources *= (1.4f - resources.strengthPotionFrequency * 0.4f);
		}

		// Gold scarcity
		if (resources.goldDropMultiplier < 1.0f) {
			mult.resources *= (1.2f - resources.goldDropMultiplier * 0.2f);
		} else if (resources.goldDropMultiplier > 1.0f) {
			mult.resources *= Math.pow(0.95f, resources.goldDropMultiplier - 1.0f);
		}

		// Hunger challenge
		if (resources.hungerRate > 1.0f) {
			mult.resources *= (1.0f + (resources.hungerRate - 1.0f) * 0.3f);
		} else if (resources.hungerRate < 1.0f) {
			mult.resources *= resources.hungerRate;
		}

		if (resources.foodDropRate < 1.0f) {
			mult.resources *= (1.3f - resources.foodDropRate * 0.3f);
		}

		// Identification modes
		switch (resources.idMode) {
			case NEVER_IDENTIFY:
				mult.resources *= 2.5f; // huge challenge
				break;
			case RANDOM_SHUFFLE:
				mult.resources *= 1.5f;
				break;
			case ALL_IDENTIFIED:
				mult.resources *= 0.6f; // too easy
				break;
		}

		// Starting advantages penalty
		if (resources.startingUpgradeScrolls > 0) {
			mult.resources *= Math.pow(0.9f, resources.startingUpgradeScrolls);
		}
	}

	/**
	 * Calculate environment hazard multiplier
	 */
	private static void calculateEnvironmentMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.EnvironmentModifiers env = config.environment;

		// Trap danger
		if (env.trapFrequency > 1.0f) {
			mult.environment *= Math.pow(env.trapFrequency, 0.5);
		}
		if (env.trapDamageMultiplier > 1.0f) {
			mult.environment *= Math.pow(env.trapDamageMultiplier, 0.6);
		}

		if (env.trapsNeverDisarm)
			mult.environment *= 1.4f;
		if (env.trapsRespawn)
			mult.environment *= 1.3f;
		if (env.trapsAlwaysVisible)
			mult.environment *= 0.8f; // easier

		// Hazardous terrain
		if (env.floorFireDamage)
			mult.environment *= 1.2f;
		if (env.toxicWater)
			mult.environment *= 1.2f;
		if (env.chillGrass)
			mult.environment *= 1.1f;

		if (env.hazardDamageMultiplier > 1.0f) {
			mult.environment *= Math.pow(env.hazardDamageMultiplier, 0.4);
		}

		// Level size (larger = easier to explore safely)
		if (env.levelSizeMultiplier > 1.0f) {
			mult.environment *= Math.pow(0.95f, env.levelSizeMultiplier - 1.0f);
		}

		// Secret rooms
		if (env.secretRoomFrequency > 1.0f) {
			mult.environment *= Math.pow(1.05f, env.secretRoomFrequency - 1.0f);
		}
	}

	/**
	 * Calculate hero strength/weakness multiplier
	 */
	private static void calculateHeroMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.HeroModifiers hero = config.hero;

		// CRITICAL: Invulnerability = instant disqualification
		if (hero.invulnerable) {
			mult.hero = 0.0f;
			return;
		}

		// Weaker hero = more points
		if (hero.healthMultiplier < 1.0f) {
			mult.hero *= (2.0f - hero.healthMultiplier);
		} else if (hero.healthMultiplier > 1.0f) {
			mult.hero *= Math.pow(0.7f, hero.healthMultiplier - 1.0f);
		}

		if (hero.damageMultiplier < 1.0f) {
			mult.hero *= (1.5f - hero.damageMultiplier * 0.5f);
		} else if (hero.damageMultiplier > 1.0f) {
			mult.hero *= Math.pow(0.75f, hero.damageMultiplier - 1.0f);
		}

		if (hero.speedMultiplier < 1.0f) {
			mult.hero *= (1.3f - hero.speedMultiplier * 0.3f);
		} else if (hero.speedMultiplier > 1.0f) {
			mult.hero *= Math.pow(0.9f, hero.speedMultiplier - 1.0f);
		}

		// Accuracy/evasion
		if (hero.accuracyMultiplier < 1.0f) {
			mult.hero *= (1.2f - hero.accuracyMultiplier * 0.2f);
		}
		if (hero.evasionMultiplier < 1.0f) {
			mult.hero *= (1.2f - hero.evasionMultiplier * 0.2f);
		}

		// Convenience flags = heavy penalties
		if (hero.infiniteHunger)
			mult.hero *= 0.5f;
		if (hero.seeAll)
			mult.hero *= 0.4f;
		if (hero.noFallDamage)
			mult.hero *= 0.9f;
		if (hero.noTrapDamage)
			mult.hero *= 0.6f;

		// Starting advantages = penalties
		if (hero.startingLevel > 1) {
			mult.hero *= Math.pow(0.9f, hero.startingLevel - 1);
		}
		if (hero.startingGold > 0) {
			mult.hero *= Math.pow(0.98f, hero.startingGold / 100);
		}
		if (hero.startingStrength > 10) {
			mult.hero *= Math.pow(0.95f, hero.startingStrength - 10);
		}

		// Talent bonuses
		if (hero.bonusTalentPoints > 0) {
			mult.hero *= Math.pow(0.95f, hero.bonusTalentPoints);
		} else if (hero.bonusTalentPoints < 0) {
			mult.hero *= Math.pow(1.05f, -hero.bonusTalentPoints);
		}

		// Exp gain
		if (hero.expGainMultiplier > 1.0f) {
			mult.hero *= Math.pow(0.9f, hero.expGainMultiplier - 1.0f);
		}
	}

	/**
	 * Calculate item power/availability multiplier
	 */
	private static void calculateItemMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.ItemModifiers items = config.items;

		// CRITICAL: Infinite consumables = disqualification
		if (items.infiniteConsumables || items.infiniteAnkhs) {
			mult.items = 0.0f;
			return;
		}

		// Weaker items = more challenge
		if (items.weaponDamageMultiplier < 1.0f) {
			mult.items *= (1.5f - items.weaponDamageMultiplier * 0.5f);
		} else if (items.weaponDamageMultiplier > 1.0f) {
			mult.items *= Math.pow(0.85f, items.weaponDamageMultiplier - 1.0f);
		}

		if (items.armorDefenseMultiplier < 1.0f) {
			mult.items *= (1.5f - items.armorDefenseMultiplier * 0.5f);
		} else if (items.armorDefenseMultiplier > 1.0f) {
			mult.items *= Math.pow(0.85f, items.armorDefenseMultiplier - 1.0f);
		}

		// Consumable power
		if (items.potionEffectMultiplier < 1.0f) {
			mult.items *= (1.2f - items.potionEffectMultiplier * 0.2f);
		}

		// Infinite charges = heavy penalty
		if (items.infiniteWandCharges)
			mult.items *= 0.3f;
		if (items.infiniteArtifactCharges)
			mult.items *= 0.4f;
		if (items.infiniteKeys)
			mult.items *= 0.7f;

		// Auto-identify = significant penalty
		if (items.autoIdentify)
			mult.items *= 0.7f;

		// Curse/enchant chances
		if (items.curseChance > 0.2f) {
			mult.items *= (1.0f + items.curseChance * 0.5f);
		}
		if (items.enchantChance > 0.5f) {
			mult.items *= Math.pow(0.95f, items.enchantChance);
		}
	}

	/**
	 * Calculate meta/permadeath multiplier
	 */
	private static void calculateMetaMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.MetaModifiers meta = config.meta;

		// Permadeath modes
		switch (meta.permadeath) {
			case IRONMAN:
				mult.meta *= 1.5f;
				break;
			case HARDCORE:
				mult.meta *= 2.0f;
				break;
			case ENDLESS:
				mult.meta *= 0.5f; // easy mode
				break;
			case ONE_LIFE_WONDER:
				mult.meta *= 3.0f; // extreme challenge (capped at 3x)
				break;
		}

		// Turn limit challenge
		if (meta.turnLimit > 0) {
			int expectedTurns = 10000; // baseline
			if (meta.turnLimit < expectedTurns) {
				float ratio = (float) meta.turnLimit / expectedTurns;
				mult.meta *= (2.0f - ratio); // tighter limit = more points
			}
		}

		// Time limit (less impactful than turn limit)
		if (meta.realTimeLimit > 0) {
			int expectedSeconds = 3600; // 1 hour baseline
			if (meta.realTimeLimit < expectedSeconds) {
				float ratio = (float) meta.realTimeLimit / expectedSeconds;
				mult.meta *= (1.5f - ratio * 0.5f);
			}
		}

		// Victory conditions
		switch (meta.victoryMode) {
			case SPEED_RUN:
				mult.meta *= 1.3f;
				break;
			case PACIFIST:
				mult.meta *= 1.8f;
				break;
			case COLLECTOR:
				mult.meta *= 1.2f;
				break;
			case ASCENSION_ONLY:
				mult.meta *= 1.4f;
				break;
			case BOSS_RUSH:
				mult.meta *= 1.5f;
				break;
		}

		// Chaos mode (capped at 3.0x max)
		if (meta.chaosMode) {
			float chaosBonus = Math.min(meta.chaosIntensity * 0.2f, 2.0f);
			mult.meta *= (1.0f + chaosBonus);
		}
	}

	/**
	 * Calculate randomization unpredictability multiplier using PHASE 4 rebalanced
	 * chaos system.
	 * CRITICAL: Must match WndRandomizations.calculateScoreMultiplier() exactly for
	 * consistency.
	 *
	 * New system (PHASE 4):
	 * - Uses 37 total chaos points (was 39)
	 * - Shuffle Consumable Effects: 5 points (was 3.5) - highest danger
	 * - Random Enemy Types: 4 points (was 2) - major chaos increase
	 * - All 16 options now affect score (was only 2-3)
	 * - Multiplier ranges: 1.0x (no randomization) to 11.24x (maximum chaos)
	 */
	private static void calculateRandomizationMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;

		// Use multiplicative formula (matches
		// WndRandomizations.calculateScoreMultiplier)
		float multiplier = 1.0f;

		// === HERO RANDOMIZATION ===
		if (rand.randomHeroClass) {
			multiplier *= 1.10f;
		}
		if (rand.randomStartingGear) {
			multiplier *= 1.12f;
		}
		if (rand.randomTalentTree) {
			multiplier *= 1.15f;
		}
		if (rand.randomHeroStats) {
			int intensity = rand.randomHeroStatsIntensity;
			// Low=1.25x, Medium=1.35x, High=1.50x
			if (intensity == 0) {
				multiplier *= 1.25f;
			} else if (intensity == 1) {
				multiplier *= 1.35f;
			} else if (intensity == 2) {
				multiplier *= 1.50f;
			}
		}

		// === DUNGEON RANDOMIZATION ===
		if (rand.randomFloorThemes) {
			multiplier *= 1.02f; // Cosmetic
		}
		if (rand.randomEnemySpawns) {
			multiplier *= 1.40f; // PHASE 4: KEY CHANGE (was 1.2x)
		}
		if (rand.randomBossEncounters) {
			multiplier *= 1.25f;
		}

		// Level size multiplier (0.5x-3.0x range)
		float levelSize = rand.randomLevelSizes;
		if (levelSize >= 1.1f && levelSize < 1.6f) {
			multiplier *= 1.05f;
		} else if (levelSize >= 1.6f && levelSize < 2.6f) {
			multiplier *= 1.12f;
		} else if (levelSize >= 2.6f) {
			multiplier *= 1.20f;
		}

		// === ITEM RANDOMIZATION ===
		if (rand.randomDropTables) {
			multiplier *= 1.15f;
		}
		if (rand.randomEnchantsGlyphs) {
			multiplier *= 1.05f;
		}
		if (rand.shuffleConsumableEffects) {
			multiplier *= 1.60f; // PHASE 4: HIGHEST MULTIPLIER (instant death potential)
		}
		if (rand.shuffleArtifacts) {
			multiplier *= 1.08f;
		}
		if (rand.shuffleRings) {
			multiplier *= 1.07f;
		}
		if (rand.shuffleWeaponTypes) {
			multiplier *= 1.10f;
		}

		// === MECHANICAL RANDOMIZATION ===
		// Music is cosmetic, no multiplier

		// Hunger rate variance (0.0-5.0)
		float hungerRate = rand.randomHungerRate;
		if (hungerRate >= 0.1f && hungerRate < 1.1f) {
			multiplier *= 1.10f;
		} else if (hungerRate >= 1.1f && hungerRate < 2.6f) {
			multiplier *= 1.18f;
		} else if (hungerRate >= 2.6f) {
			multiplier *= 1.28f;
		}

		// Surprise events frequency (0=None, 1=Rare, 2=Common, 3=Constant)
		int surpriseEvents = rand.randomSurpriseEvents;
		if (surpriseEvents == 1) {
			multiplier *= 1.12f;
		} else if (surpriseEvents == 2) {
			multiplier *= 1.25f;
		} else if (surpriseEvents == 3) {
			multiplier *= 1.40f;
		}

		// Apply to multiplier
		// Ranges from 1.0x (no randomization) to 11.24x (maximum chaos)
		mult.randomization *= multiplier;
	}

	/**
	 * Calculate bonus points for special achievements
	 */
	private static int calculateAchievementBonus(CustomRunConfig config, CustomRunStatistics stats) {
		int bonus = 0;

		// Pacifist achievements
		if (stats.noMobsKilled && stats.gameWon) {
			bonus += 2000;
		} else if (stats.isPacifist(10) && stats.gameWon) {
			bonus += 1000;
		}

		// Flawless achievements
		if (stats.noDamageTaken && stats.gameWon) {
			bonus += 5000; // extremely hard
		} else if (stats.isFlawless(100) && stats.gameWon) {
			bonus += 2000;
		}

		// No upgrades challenge
		if (stats.noUpgradesUsed && stats.gameWon) {
			bonus += 1500;
		}

		// Speed run achievements
		if (stats.speedRunUnderXTurns(3000)) {
			bonus += 3000;
		} else if (stats.speedRunUnderXTurns(5000)) {
			bonus += 1500;
		}

		// Special combo achievements
		if (config.meta.permadeath == CustomRunConfig.MetaModifiers.PermadeathMode.ONE_LIFE_WONDER &&
				stats.gameWon) {
			bonus += 10000; // insane achievement
		}

		if (config.meta.chaosMode && config.meta.chaosIntensity >= 8 && stats.gameWon) {
			bonus += 5000;
		}

		// Environment kill bonuses
		if (stats.mobsKilledWithTraps > 50) {
			bonus += 500;
		}
		if (stats.mobsKilledWithEnvironment > 30) {
			bonus += 300;
		}

		// Consecutive no-damage bonus
		if (stats.maxConsecutiveTurnsWithoutDamage > 1000) {
			bonus += 1000;
		}

		return bonus;
	}

	/**
	 * Get current score during an active run
	 */
	public static int getCurrentScore(CustomRunConfig config, CustomRunStatistics stats) {
		if (!config.isCustomRun)
			return 0;
		return calculateRunScore(config, stats);
	}

	/**
	 * Get score multiplier only (for preview purposes)
	 */
	public static float getScoreMultiplier(CustomRunConfig config) {
		if (!config.isCustomRun)
			return 1.0f;

		ScoreMultipliers multipliers = new ScoreMultipliers();

		calculateCombatMultiplier(config, multipliers);
		calculateResourceMultiplier(config, multipliers);
		calculateEnvironmentMultiplier(config, multipliers);
		calculateHeroMultiplier(config, multipliers);
		calculateItemMultiplier(config, multipliers);
		calculateMetaMultiplier(config, multipliers);
		calculateRandomizationMultiplier(config, multipliers);

		return multipliers.total();
	}

	/**
	 * Check if configuration results in disqualification
	 */
	public static boolean isDisqualified(CustomRunConfig config) {
		return getScoreMultiplier(config) <= 0.0f;
	}

	/**
	 * Data class for score multiplier breakdown
	 */
	public static class MultiplierBreakdown {
		public float combat;
		public float resources;
		public float environment;
		public float hero;
		public float items;
		public float meta;
		public float randomization;
		public float total;
	}

	/**
	 * Get detailed breakdown of all category multipliers
	 * Useful for displaying in UI tooltips
	 */
	public static MultiplierBreakdown getMultiplierBreakdown(CustomRunConfig config) {
		MultiplierBreakdown breakdown = new MultiplierBreakdown();

		if (!config.isCustomRun) {
			breakdown.combat = 1.0f;
			breakdown.resources = 1.0f;
			breakdown.environment = 1.0f;
			breakdown.hero = 1.0f;
			breakdown.items = 1.0f;
			breakdown.meta = 1.0f;
			breakdown.randomization = 1.0f;
			breakdown.total = 1.0f;
			return breakdown;
		}

		ScoreMultipliers multipliers = new ScoreMultipliers();

		calculateCombatMultiplier(config, multipliers);
		breakdown.combat = multipliers.combat;

		calculateResourceMultiplier(config, multipliers);
		breakdown.resources = multipliers.resources;

		calculateEnvironmentMultiplier(config, multipliers);
		breakdown.environment = multipliers.environment;

		calculateHeroMultiplier(config, multipliers);
		breakdown.hero = multipliers.hero;

		calculateItemMultiplier(config, multipliers);
		breakdown.items = multipliers.items;

		calculateMetaMultiplier(config, multipliers);
		breakdown.meta = multipliers.meta;

		calculateRandomizationMultiplier(config, multipliers);
		breakdown.randomization = multipliers.randomization;

		breakdown.total = multipliers.total();

		return breakdown;
	}
}
