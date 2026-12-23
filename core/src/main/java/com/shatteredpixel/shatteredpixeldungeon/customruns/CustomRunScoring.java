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
		 * Calculates total multiplier using geometric mean across the 6 custom-run
		 * balance categories, then applies randomization directly so high chaos
		 * isn't diluted by a 7th root.
		 */
		float total(boolean isRandomizerRun) {
			if (combat < 0.1f || resources < 0.1f || environment < 0.1f ||
					hero < 0.1f || items < 0.1f || meta < 0.1f || randomization < 0.1f) {
				return 0.0f;
			}
			if (isRandomizerRun) {
				// Direct multiplier for randomizer runs; custom balance multipliers only apply if tweaked
				float customProduct = combat * resources * environment * hero * items * meta;
				float customFactor = Math.abs(customProduct - 1.0f) < 0.001f
						? 1.0f
						: (float) Math.pow(customProduct, 1.0 / 6.0);
				return customFactor * randomization;
			}
			float product = combat * resources * environment * hero * items * meta;
			return (float) Math.pow(product, 1.0 / 6.0) * randomization;
		}
	}

	/**
	 * Result snapshot returned by {@link #recordCompletedRun(CustomRunConfig, CustomRunStatistics, boolean)}.
	 */
	public static class RunResult {
		public int score;
		public float multiplier;
		public float randomizationMultiplier;
		public int chaosPercentage;
		public boolean won;
		public boolean madeLeaderboard;
		public int rank;
		public int pointsAwarded;
		public java.util.Set<String> newlyUnlockedAchievements = new java.util.HashSet<>();
	}

	/**
	 * Calculate the final score for a completed custom or randomizer run (pure, no side effects).
	 */
	public static int calculateRunScore(CustomRunConfig config, CustomRunStatistics stats) {
		if (config == null || stats == null)
			return 0;
		if ((!config.isCustomRun && !config.isRandomizerRun) || !config.validate())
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

		float totalMultiplier = multipliers.total(config.isRandomizerRun);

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

		long finalScoreLong = (long) (progressScore * totalMultiplier);
		finalScoreLong = Math.min(finalScoreLong, Integer.MAX_VALUE / 2);
		int finalScore = (int) finalScoreLong;

		// Add achievement bonuses (flat additions, not multiplied)
		finalScore = Math.min(finalScore + calculateAchievementBonus(config, stats), Integer.MAX_VALUE / 2);

		return Math.max(0, Math.min(finalScore, Integer.MAX_VALUE / 2));
	}

	/**
	 * Pure display helper that calculates score for a given victory state without mutating stats.
	 */
	public static int calculateScore(CustomRunConfig config, CustomRunStatistics stats, boolean victory) {
		if (config == null || stats == null) {
			return 0;
		}
		boolean prevWon = stats.gameWon;
		stats.gameWon = victory;
		try {
			return calculateRunScore(config, stats);
		} finally {
			stats.gameWon = prevWon;
		}
	}

	/**
	 * Computes final score, awards reward points, submits leaderboard entry,
	 * and unlocks achievements ONCE per run (guarded by stats.resultRecorded).
	 */
	public static RunResult recordCompletedRun(CustomRunConfig config, CustomRunStatistics stats, boolean won) {
		RunResult result = new RunResult();
		if (stats == null) {
			return result;
		}

		stats.gameWon = stats.gameWon || won;
		result.won = stats.gameWon;
		if (config != null) {
			result.randomizationMultiplier = getRandomizationMultiplier(config);
			result.multiplier = getScoreMultiplier(config);
			result.chaosPercentage = config.randomization != null
					? config.randomization.getChaosPercentage()
					: stats.chaosPercentage;
			result.score = calculateRunScore(config, stats);
		} else {
			result.randomizationMultiplier = 1.0f;
			result.multiplier = 1.0f;
			result.chaosPercentage = stats.chaosPercentage;
			result.score = 0;
		}

		if (stats.resultRecorded) {
			if (result.score > 0 && stats.modsActiveThisRun == 0) {
				result.rank = CustomRunLeaderboard.getRank(result.score);
				result.madeLeaderboard = result.rank > 0;
			}
			if (stats.newlyUnlockedAchievementIds != null) {
				result.newlyUnlockedAchievements.addAll(stats.newlyUnlockedAchievementIds);
			}
			if (stats.achievements != null) {
				result.newlyUnlockedAchievements.addAll(stats.achievements.getEarnedThisRun());
			}
			return result;
		}

		stats.resultRecorded = true;
		stats.chaosPercentage = result.chaosPercentage;
		if (result.chaosPercentage >= 90) {
			stats.chaosLevel = 4;
		} else if (result.chaosPercentage >= 40) {
			stats.chaosLevel = 3;
		} else if (result.chaosPercentage >= 20) {
			stats.chaosLevel = 2;
		} else if (result.chaosPercentage >= 1) {
			stats.chaosLevel = 1;
		} else {
			stats.chaosLevel = 0;
		}
		if (config != null) {
			stats.usedRandomHero = stats.usedRandomHero
					|| (config.randomization != null && config.randomization.randomHeroClass);
			stats.isDailyChaos = stats.isDailyChaos || config.isDailyChaosPreset;
		}

		// Award reward points & deepest floor
		CustomRunRewards.updateDeepestFloor(stats.deepestFloor);
		if (result.score > 0) {
			CustomRunRewards.awardPoints(result.score, result.won);
			result.pointsAwarded = result.score;
		}

		// Submit leaderboard entry (skip when mods are active to keep leaderboards fair)
		String heroName = "WARRIOR";
		try {
			if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.heroClass != null) {
				heroName = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.heroClass.name();
				if (stats.heroClassOrdinal < 0) {
					stats.heroClassOrdinal = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.heroClass.ordinal();
				}
			}
		} catch (Throwable ignored) {
		}
		if (result.score > 0 && config != null && stats.modsActiveThisRun == 0) {
			result.madeLeaderboard = CustomRunLeaderboard.submitScore(result.score, config, stats, heroName);
			result.rank = result.madeLeaderboard ? CustomRunLeaderboard.getRank(result.score) : -1;
		}

		// Unlock achievements across Custom, Randomizer, and Modded runs
		if (stats.achievements == null) {
			stats.achievements = new AchievementUnlock();
		}
		java.util.List<Achievement> unlocked = AchievementUnlock.checkAndUnlockAll(stats, config, result.score);
		for (Achievement ach : unlocked) {
			result.newlyUnlockedAchievements.add(ach.id);
		}
		if (stats.newlyUnlockedAchievementIds != null) {
			result.newlyUnlockedAchievements.addAll(stats.newlyUnlockedAchievementIds);
		}
		result.newlyUnlockedAchievements.addAll(stats.achievements.getEarnedThisRun());

		return result;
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
	 * Direct randomization score multiplier (1.0f to 5.0f) based on active options
	 * and chaos percentage. Single source of truth for RandomizerScene & scoring.
	 */
	public static float getRandomizationMultiplier(CustomRunConfig config) {
		if (config == null || config.randomization == null) {
			return 1.0f;
		}
		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		float mult = 1.0f;

		// Hero
		if (rand.randomHeroClass) mult += 0.12f;
		if (rand.randomStartingGear) mult += rand.preserveClassIdentity ? 0.14f : 0.24f;
		if (rand.randomTalentTree) mult += 0.20f;
		if (rand.randomHeroStats) {
			int intensity = Math.max(1, Math.min(3, rand.randomHeroStatsIntensity));
			mult += 0.15f + (intensity * 0.10f); // Low=0.25, Med=0.35, High=0.45
		}

		// Dungeon
		if (rand.randomFloorThemes) mult += 0.03f;
		if (rand.randomEnemySpawns) mult += 0.45f;
		if (rand.randomChampionEnemies) mult += 0.35f;
		if (rand.randomBossEncounters) mult += 0.35f;
		if (rand.randomTraps) mult += 0.22f;
		if (Math.abs(rand.randomLevelSizes - 1.0f) > 0.05f) {
			mult += Math.abs(rand.randomLevelSizes - 1.0f) >= 0.45f ? 0.15f : 0.08f;
		}

		// Items
		if (rand.randomDropTables) mult += 0.15f;
		if (rand.randomEnchantsGlyphs) mult += 0.08f;
		if (rand.shuffleConsumableEffects) mult += 0.45f;
		if (rand.shuffleArtifacts) mult += 0.10f;
		if (rand.shuffleRings) mult += 0.10f;
		if (rand.shuffleWeaponTypes) mult += 0.14f;
		if (rand.randomShopInventory) mult += 0.12f;

		// Mechanics
		if (rand.randomMusicTracks) mult += 0.02f;
		if (rand.randomHungerRate <= 0.01f) {
			mult -= 0.10f; // Easier with no hunger
		} else if (rand.randomHungerRate < 0.95f) {
			mult -= 0.05f;
		} else if (rand.randomHungerRate >= 2.0f) {
			mult += 0.25f;
		} else if (rand.randomHungerRate > 1.05f) {
			mult += 0.12f;
		}

		int surpriseEvents = Math.max(0, Math.min(4, rand.randomSurpriseEvents));
		mult += surpriseEvents * 0.08f;

		return Math.max(0.85f, Math.min(5.0f, mult));
	}

	private static void calculateRandomizationMultiplier(CustomRunConfig config, ScoreMultipliers mult) {
		mult.randomization *= getRandomizationMultiplier(config);
	}

	/**
	 * Calculate bonus points for genuinely earned run challenges.
	 * Guards default-true flags (noMobsKilled, noDamageTaken, noUpgradesUsed) with
	 * turnsTaken > 0 and explicit counters so unstarted/untracked runs never earn free bonuses.
	 */
	private static int calculateAchievementBonus(CustomRunConfig config, CustomRunStatistics stats) {
		int bonus = 0;
		boolean trackedWin = stats.gameWon && stats.turnsTaken > 0;

		// Pacifist achievements
		if (trackedWin && stats.noMobsKilled && stats.directKills == 0 && stats.enemiesSlain == 0) {
			bonus += 2000;
		} else if (trackedWin && stats.isPacifist(10)) {
			bonus += 1000;
		}

		// Flawless achievements
		if (trackedWin && stats.noDamageTaken && stats.damageTaken == 0) {
			bonus += 5000; // extremely hard
		} else if (trackedWin && stats.isFlawless(100)) {
			bonus += 2000;
		}

		// No upgrades challenge
		if (trackedWin && stats.noUpgradesUsed && stats.upgradesUsed == 0) {
			bonus += 1500;
		}

		// Speed run achievements
		if (stats.speedRunUnderXTurns(3000)) {
			bonus += 3000;
		} else if (stats.speedRunUnderXTurns(5000)) {
			bonus += 1500;
		}

		// Special combo achievements
		if (config.meta != null
				&& config.meta.permadeath == CustomRunConfig.MetaModifiers.PermadeathMode.ONE_LIFE_WONDER
				&& stats.gameWon) {
			bonus += 10000; // insane achievement
		}

		if (config.meta != null && config.meta.chaosMode && config.meta.chaosIntensity >= 8 && stats.gameWon) {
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
		if (Math.max(stats.maxConsecutiveTurnsWithoutDamage, stats.maxTurnsWithoutDamage) > 1000) {
			bonus += 1000;
		}

		return bonus;
	}

	/**
	 * Get current score during an active run
	 */
	public static int getCurrentScore(CustomRunConfig config, CustomRunStatistics stats) {
		if (config == null || (!config.isCustomRun && !config.isRandomizerRun))
			return 0;
		return calculateRunScore(config, stats);
	}

	/**
	 * Get score multiplier only (for preview purposes)
	 */
	public static float getScoreMultiplier(CustomRunConfig config) {
		if (config == null || (!config.isCustomRun && !config.isRandomizerRun))
			return 1.0f;

		ScoreMultipliers multipliers = new ScoreMultipliers();

		calculateCombatMultiplier(config, multipliers);
		calculateResourceMultiplier(config, multipliers);
		calculateEnvironmentMultiplier(config, multipliers);
		calculateHeroMultiplier(config, multipliers);
		calculateItemMultiplier(config, multipliers);
		calculateMetaMultiplier(config, multipliers);
		calculateRandomizationMultiplier(config, multipliers);

		return multipliers.total(config.isRandomizerRun);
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

		if (config == null || (!config.isCustomRun && !config.isRandomizerRun)) {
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

		breakdown.total = multipliers.total(config.isRandomizerRun);

		return breakdown;
	}
}
