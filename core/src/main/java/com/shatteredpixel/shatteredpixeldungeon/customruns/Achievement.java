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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

/**
 * Defines all 56 achievements available across custom, randomizer, and modded runs.
 *
 * Categories:
 * - Customization: Achievements related to custom run configuration & hero classes
 * - Randomization: Achievements for using randomization features
 * - Mods: Achievements for mod usage and sharing
 * - Combat: Combat-related feats
 * - Exploration: Finding secrets and exploring
 * - Challenge: Difficult self-imposed challenges
 * - Endurance: Long-term survival
 * - Special: Unique accomplishments
 */
public enum Achievement {

	// === CUSTOMIZATION ACHIEVEMENTS ===

	FIRST_CUSTOM_RUN("first_custom_run", "Custom Initiate",
			"Start your first custom run", "Customization", Difficulty.EASY),
	FIRST_CUSTOM_WIN("first_custom_win", "Custom Victor",
			"Win your first custom run", "Customization", Difficulty.NORMAL),
	MODIFIER_NOVICE("modifier_novice", "Modifier Novice",
			"Use 5+ modifiers in a single run", "Customization", Difficulty.EASY),
	MODIFIER_ADEPT("modifier_adept", "Modifier Adept",
			"Use 10+ modifiers in a single run", "Customization", Difficulty.NORMAL),
	MODIFIER_MASTER("modifier_master", "Modifier Master",
			"Use 15+ modifiers in a single run", "Customization", Difficulty.HARD),
	ALL_CLASSES_CUSTOM("all_classes_custom", "Class Collector",
			"Win a custom run with each hero class", "Customization", Difficulty.HARD),
	CUSTOM_VETERAN("custom_veteran", "Custom Veteran",
			"Complete 25 custom runs", "Customization", Difficulty.NORMAL),
	CUSTOM_MASTER("custom_master", "Custom Master",
			"Complete 100 custom runs", "Customization", Difficulty.LEGENDARY),
	CLERIC_VICTORY("cleric_victory", "Divine Architect",
			"Win a Custom, Randomized, or Modded run as the Cleric", "Customization", Difficulty.HARD, 35),

	// === RANDOMIZATION ACHIEVEMENTS ===

	CHAOS_CURIOUS("chaos_curious", "Chaos Curious",
			"Enable any randomization option", "Randomization", Difficulty.EASY),
	MILD_CHAOS("mild_chaos", "Mild Chaos",
			"Win with Mild randomization preset", "Randomization", Difficulty.EASY),
	MODERATE_CHAOS("moderate_chaos", "Moderate Chaos",
			"Win with Moderate randomization preset", "Randomization", Difficulty.NORMAL),
	WILD_CHAOS("wild_chaos", "Wild Chaos",
			"Win with Wild randomization preset", "Randomization", Difficulty.HARD),
	MAXIMUM_CHAOS("maximum_chaos", "Maximum Chaos",
			"Win with Maximum randomization preset", "Randomization", Difficulty.LEGENDARY),
	RANDOM_HERO_WIN("random_hero_win", "Fate's Champion",
			"Win with Random Hero Class enabled", "Randomization", Difficulty.NORMAL),
	SURPRISE_SURVIVOR("surprise_survivor", "Surprise Survivor",
			"Survive 10 surprise events in one run", "Randomization", Difficulty.NORMAL),
	CHAOS_VETERAN("chaos_veteran", "Chaos Veteran",
			"Complete 50 randomized runs", "Randomization", Difficulty.HARD),
	DAILY_CHAOS_WIN("daily_chaos_win", "Daily Chaos Champion",
			"Win a Daily Seeded Chaos randomizer run", "Randomization", Difficulty.HARD, 50),
	TRAP_MASTER("trap_master", "Trap Dodger",
			"Reach depth 10+ with Random Traps & Hazards enabled", "Randomization", Difficulty.NORMAL, 25),
	BLACK_MARKET_BARGAIN("black_market_bargain", "Black Market Regular",
			"Buy 5+ items in a run with Random Shop Inventory enabled", "Randomization", Difficulty.NORMAL, 25),

	// === MOD ACHIEVEMENTS ===

	FIRST_MOD("first_mod", "Mod Curious",
			"Install your first mod", "Mods", Difficulty.EASY),
	MOD_COLLECTOR("mod_collector", "Mod Collector",
			"Have 5 mods installed", "Mods", Difficulty.EASY),
	MOD_ENTHUSIAST("mod_enthusiast", "Mod Enthusiast",
			"Have 10 mods installed", "Mods", Difficulty.NORMAL),
	MOD_CREATOR("mod_creator", "Mod Creator",
			"Create and export a mod", "Mods", Difficulty.NORMAL),
	MOD_PUBLISHER("mod_publisher", "Mod Publisher",
			"Export or share a custom mod package", "Mods", Difficulty.HARD),
	MODDED_VICTORY("modded_victory", "Modded Victory",
			"Win a run with 3+ mods enabled", "Mods", Difficulty.NORMAL),

	// === COMBAT ACHIEVEMENTS ===

	MASSACRE("massacre", "Massacre",
			"Kill 500+ enemies in a single run", "Combat", Difficulty.NORMAL),
	DECIMATOR("decimator", "Decimator",
			"Deal 10,000+ total damage", "Combat", Difficulty.NORMAL),
	GLASS_CANNON("glass_cannon", "Glass Cannon",
			"Win with less than 50 total damage taken", "Combat", Difficulty.HARD),
	EXECUTIONER("executioner", "Executioner",
			"Kill a boss in under 10 turns", "Combat", Difficulty.HARD),
	FLAWLESS_VICTORY("flawless_victory", "Flawless Victory",
			"Complete a run without taking damage", "Combat", Difficulty.LEGENDARY),
	CHAMPION_SLAYER("champion_slayer", "Champion Slayer",
			"Defeat 10+ Champion enemies in a single run", "Combat", Difficulty.HARD, 35),

	// === EXPLORATION ACHIEVEMENTS ===

	EXPLORER("explorer", "Explorer",
			"Find all secrets on 5 different floors", "Exploration", Difficulty.NORMAL),
	DEEP_DIVER("deep_diver", "Deep Diver",
			"Reach depth 25+", "Exploration", Difficulty.NORMAL),
	LOOTER("looter", "Looter",
			"Open 50+ chests in a single run", "Exploration", Difficulty.NORMAL),
	SECRET_SEEKER("secret_seeker", "Secret Seeker",
			"Find 100+ secrets across all custom runs", "Exploration", Difficulty.HARD),
	SPEED_RUNNER("speed_runner", "Speed Runner",
			"Complete a run in under 2000 turns", "Exploration", Difficulty.HARD),
	VAULT_RAIDER("vault_raider", "Vault Raider",
			"Enter the Vault quest branch during a custom or randomized run", "Exploration", Difficulty.HARD, 35),

	// === CHALLENGE ACHIEVEMENTS ===

	PACIFIST("pacifist", "Pacifist",
			"Win without directly killing any enemies", "Challenge", Difficulty.LEGENDARY),
	HARDCORE("hardcore", "Hardcore",
			"Win without using any consumables", "Challenge", Difficulty.HARD),
	SCHOLAR("scholar", "Scholar",
			"Complete a run without using any scrolls", "Challenge", Difficulty.NORMAL),
	ASCETIC("ascetic", "Ascetic",
			"Win without using any potions", "Challenge", Difficulty.NORMAL),
	NO_UPGRADES("no_upgrades", "Pure",
			"Win without using any upgrades", "Challenge", Difficulty.HARD),
	STARVING("starving", "Starving",
			"Win without eating any food", "Challenge", Difficulty.LEGENDARY),
	CHALLENGE_CONQUEROR("challenge_conqueror", "Challenge Conqueror",
			"Win a custom or randomized run with 3+ Shattered challenges", "Challenge", Difficulty.HARD, 50),

	// === ENDURANCE ACHIEVEMENTS ===

	MARATHON("marathon", "Marathon",
			"Spend 1+ hour in a single run", "Endurance", Difficulty.EASY),
	IRONCLAD("ironclad", "Ironclad",
			"Survive 100+ turns without taking damage", "Endurance", Difficulty.NORMAL),
	COMEBACK("comeback", "Comeback King",
			"Restore to full health after being below 10%", "Endurance", Difficulty.NORMAL),
	SURVIVOR("survivor", "Survivor",
			"Survive 5 near-death experiences", "Endurance", Difficulty.HARD),
	UNDYING("undying", "Undying",
			"Complete a run using Ankh resurrection", "Endurance", Difficulty.NORMAL),

	// === SPECIAL ACHIEVEMENTS ===

	HIGH_SCORE("high_score", "High Scorer",
			"Achieve a custom run score of 5000+", "Special", Difficulty.NORMAL),
	LEGENDARY_SCORE("legendary_score", "Legendary",
			"Achieve a custom run score of 25000+", "Special", Difficulty.LEGENDARY),
	ASCENSION("ascension", "Ascension",
			"Complete a run with Ascension active", "Special", Difficulty.HARD),
	COMPLETIONIST("completionist", "Completionist",
			"Unlock all other achievements", "Special", Difficulty.LEGENDARY),
	WEALTHY("wealthy", "Wealthy",
			"Collect 5,000+ gold in a single run", "Special", Difficulty.EASY),
	MISER("miser", "Miser",
			"Win with 10,000+ gold in inventory", "Special", Difficulty.NORMAL);

	/**
	 * Live or cumulative progress snapshot for UI progress bars and detail modals.
	 */
	public static class Progress {
		public final int current;
		public final int target;
		public final boolean unlocked;
		public final long unlockedAtMs;

		public Progress(int current, int target, boolean unlocked, long unlockedAtMs) {
			this.current = current;
			this.target = target;
			this.unlocked = unlocked;
			this.unlockedAtMs = unlockedAtMs;
		}

		public float fraction() {
			return target <= 0 ? (unlocked ? 1f : 0f) : Math.min(1f, Math.max(0f, (float) current / target));
		}

		public String label() {
			return unlocked ? "Unlocked" : current + " / " + target;
		}
	}

	// Achievement difficulty levels for reward scaling
	public enum Difficulty {
		EASY(10, 0x88FF88), // 10 points, green
		NORMAL(25, 0xFFFF88), // 25 points, yellow
		HARD(50, 0xFF8844), // 50 points, orange
		LEGENDARY(100, 0xFF44FF); // 100 points, purple

		public final int points;
		public final int color;

		Difficulty(int points, int color) {
			this.points = points;
			this.color = color;
		}
	}

	public final String id;
	public final String displayName;
	public final String description;
	public final String category;
	public final Difficulty difficulty;
	private final int points;

	Achievement(String id, String name, String desc, String category, Difficulty difficulty) {
		this(id, name, desc, category, difficulty, difficulty.points);
	}

	Achievement(String id, String name, String desc, String category, Difficulty difficulty, int points) {
		this.id = id;
		this.displayName = name;
		this.description = desc;
		this.category = category;
		this.difficulty = difficulty;
		this.points = points;
	}

	/**
	 * Returns true for secret achievements whose full condition is masked until unlocked.
	 */
	public boolean isSecret() {
		return this == COMPLETIONIST || this == FLAWLESS_VICTORY;
	}

	/**
	 * Returns a spoiler-free teaser hint for locked secret achievements (or the description otherwise).
	 */
	public String getHint() {
		if (this == COMPLETIONIST) {
			return "Master every other feat in the archive.";
		}
		if (this == FLAWLESS_VICTORY) {
			return "Triumph without a single scratch.";
		}
		return description;
	}

	/**
	 * Returns true for achievements that can be evaluated live mid-run (do not require stats.gameWon).
	 */
	public boolean isLiveCheckable() {
		switch (this) {
			case FIRST_CUSTOM_RUN:
			case CHAOS_CURIOUS:
			case MODIFIER_NOVICE:
			case MODIFIER_ADEPT:
			case MODIFIER_MASTER:
			case SURPRISE_SURVIVOR:
			case FIRST_MOD:
			case MOD_COLLECTOR:
			case MOD_ENTHUSIAST:
			case MOD_CREATOR:
			case MOD_PUBLISHER:
			case MASSACRE:
			case DECIMATOR:
			case EXECUTIONER:
			case EXPLORER:
			case DEEP_DIVER:
			case LOOTER:
			case SECRET_SEEKER:
			case MARATHON:
			case IRONCLAD:
			case COMEBACK:
			case SURVIVOR:
			case WEALTHY:
			case VAULT_RAIDER:
			case TRAP_MASTER:
			case BLACK_MARKET_BARGAIN:
			case CHAMPION_SLAYER:
				return true;
			default:
				return false;
		}
	}

	/**
	 * Check if this achievement's unlock condition is met (convenience overload with score 0).
	 */
	public boolean isUnlocked(CustomRunStatistics stats, CustomRunConfig config) {
		return isEarned(stats, config, 0f);
	}

	/**
	 * Check if an achievement is earned based on run statistics, config, and score.
	 */
	public boolean isEarned(CustomRunStatistics stats, CustomRunConfig config, float score) {
		if (stats == null) {
			return false;
		}

		switch (this) {
			// === CUSTOMIZATION ACHIEVEMENTS ===
			case FIRST_CUSTOM_RUN:
				return true;
			case FIRST_CUSTOM_WIN:
				return stats.gameWon;
			case MODIFIER_NOVICE:
				return countModifiers(stats, config) >= 5;
			case MODIFIER_ADEPT:
				return countModifiers(stats, config) >= 10;
			case MODIFIER_MASTER:
				return countModifiers(stats, config) >= 15;
			case ALL_CLASSES_CUSTOM:
				return stats.allClassesWon;
			case CUSTOM_VETERAN:
				return stats.totalCustomRuns >= 25;
			case CUSTOM_MASTER:
				return stats.totalCustomRuns >= 100;
			case CLERIC_VICTORY:
				return stats.gameWon && stats.heroClassOrdinal == HeroClass.CLERIC.ordinal();

			// === RANDOMIZATION ACHIEVEMENTS ===
			case CHAOS_CURIOUS:
				return config != null && config.randomization != null && hasAnyRandomization(config);
			case MILD_CHAOS:
				return stats.gameWon && (resolveChaosPercentage(stats, config) >= 1 || stats.chaosLevel >= 1);
			case MODERATE_CHAOS:
				return stats.gameWon && (resolveChaosPercentage(stats, config) >= 20 || stats.chaosLevel >= 2);
			case WILD_CHAOS:
				return stats.gameWon && (resolveChaosPercentage(stats, config) >= 40 || stats.chaosLevel >= 3);
			case MAXIMUM_CHAOS:
				return stats.gameWon && (resolveChaosPercentage(stats, config) >= 90 || stats.chaosLevel >= 4);
			case RANDOM_HERO_WIN:
				return stats.gameWon && (stats.usedRandomHero
						|| (config != null && config.randomization != null && config.randomization.randomHeroClass));
			case SURPRISE_SURVIVOR:
				return stats.surpriseEventsSurvived >= 10;
			case CHAOS_VETERAN:
				return stats.totalRandomizedRuns >= 50;
			case DAILY_CHAOS_WIN:
				return stats.gameWon && (stats.isDailyChaos || (config != null && config.isDailyChaosPreset));
			case TRAP_MASTER:
				return stats.deepestFloor >= 10
						&& config != null && config.randomization != null && config.randomization.randomTraps;
			case BLACK_MARKET_BARGAIN:
				return stats.shopItemsBought >= 5
						&& config != null && config.randomization != null && config.randomization.randomShopInventory;

			// === MOD ACHIEVEMENTS ===
			case FIRST_MOD:
				return stats.modsEverInstalled >= 1;
			case MOD_COLLECTOR:
				return stats.modsCurrentlyInstalled >= 5;
			case MOD_ENTHUSIAST:
				return stats.modsCurrentlyInstalled >= 10;
			case MOD_CREATOR:
				return stats.modsCreated >= 1;
			case MOD_PUBLISHER:
				return stats.modsPublished >= 1 || stats.modsExported >= 1;
			case MODDED_VICTORY:
				return stats.gameWon && stats.modsActiveThisRun >= 3;

			// === COMBAT ACHIEVEMENTS ===
			case MASSACRE:
				return stats.enemiesSlain >= 500;
			case DECIMATOR:
				return stats.damageDealt >= 10000;
			case GLASS_CANNON:
				return stats.gameWon && stats.damageTaken < 50;
			case EXECUTIONER:
				return stats.fastestBossKill > 0 && stats.fastestBossKill <= 10;
			case FLAWLESS_VICTORY:
				return stats.gameWon && stats.damageTaken == 0;
			case CHAMPION_SLAYER:
				return stats.championsSlain >= 10;

			// === EXPLORATION ACHIEVEMENTS ===
			case EXPLORER:
				return stats.floorsFullyExplored >= 5;
			case DEEP_DIVER:
				return stats.deepestFloor >= 25;
			case LOOTER:
				return stats.chestsOpened >= 50;
			case SECRET_SEEKER:
				return stats.totalSecretsFound >= 100 || stats.secretsFound >= 100;
			case SPEED_RUNNER:
				return stats.gameWon && stats.turnsTaken > 0 && stats.turnsTaken < 2000;
			case VAULT_RAIDER:
				return stats.vaultReached;

			// === CHALLENGE ACHIEVEMENTS ===
			case PACIFIST:
				return stats.gameWon && stats.directKills == 0;
			case HARDCORE:
				return stats.gameWon && stats.noConsumablesUsed && stats.consumablesUsed == 0;
			case SCHOLAR:
				return stats.gameWon && stats.scrollsUsed == 0;
			case ASCETIC:
				return stats.gameWon && stats.potionsUsed == 0;
			case NO_UPGRADES:
				return stats.gameWon && stats.noUpgradesUsed && stats.upgradesUsed == 0;
			case STARVING:
				return stats.gameWon && stats.foodEaten == 0;
			case CHALLENGE_CONQUEROR:
				return stats.gameWon && stats.activeChallengesCount >= 3;

			// === ENDURANCE ACHIEVEMENTS ===
			case MARATHON:
				return stats.duration >= 3600;
			case IRONCLAD:
				return Math.max(stats.maxConsecutiveTurnsWithoutDamage, stats.maxTurnsWithoutDamage) >= 100;
			case COMEBACK:
				return stats.comebacksFromLowHealth >= 1;
			case SURVIVOR:
				return stats.nearDeathExperiences >= 5;
			case UNDYING:
				return stats.gameWon && (stats.ankhUsed || stats.ankhsUsed > 0);

			// === SPECIAL ACHIEVEMENTS ===
			case HIGH_SCORE:
				return score >= 5000;
			case LEGENDARY_SCORE:
				return score >= 25000;
			case ASCENSION:
				return stats.gameWon && stats.ascended;
			case COMPLETIONIST:
				return AchievementUnlock.getUnlockedCountExcludingCompletionist() >= Achievement.values().length - 1;
			case WEALTHY:
				return stats.goldCollected >= 5000;
			case MISER:
				return stats.gameWon && (stats.finalGold >= 10000 || (stats.goldCollected >= 10000 && stats.noGoldSpent));

			default:
				return false;
		}
	}

	/**
	 * Resolves chaos percentage from stats or config (0..100).
	 */
	static int resolveChaosPercentage(CustomRunStatistics stats, CustomRunConfig config) {
		int pct = stats != null ? stats.chaosPercentage : 0;
		if (pct <= 0 && config != null && config.randomization != null) {
			pct = config.randomization.getChaosPercentage();
		}
		return pct;
	}

	/**
	 * Counts active modifiers across Randomization, Customizer settings, and non-default CustomRunConfig multipliers.
	 */
	static int countModifiers(CustomRunStatistics stats, CustomRunConfig config) {
		int total = 0;
		if (stats != null) {
			total += Math.max(0, stats.activeCustomizerCount);
		}
		if (config != null) {
			if (config.randomization != null) {
				total += config.randomization.getActiveCount();
			}
			total += countNonDefaultConfigModifiers(config);
		}
		return total;
	}

	private static boolean differs(float value, float def) {
		return Math.abs(value - def) > 0.01f;
	}

	private static int countNonDefaultConfigModifiers(CustomRunConfig config) {
		int count = 0;
		if (config.combat != null) {
			CustomRunConfig.CombatModifiers c = config.combat;
			if (differs(c.enemyHealthMultiplier, 1.0f)) count++;
			if (differs(c.enemyDamageMultiplier, 1.0f)) count++;
			if (differs(c.enemySpeedMultiplier, 1.0f)) count++;
			if (differs(c.enemyAccuracyMultiplier, 1.0f)) count++;
			if (differs(c.enemyEvasionMultiplier, 1.0f)) count++;
			if (differs(c.spawnRateMultiplier, 1.0f)) count++;
			if (c.additionalSpawnsPerFloor != 0) count++;
			if (c.disableRespawns) count++;
			if (c.alwaysChampions) count++;
			if (differs(c.bossHealthMultiplier, 1.0f)) count++;
			if (differs(c.bossDamageMultiplier, 1.0f)) count++;
			if (c.additionalBossPhases != 0) count++;
			if (c.bossesHealOverTime) count++;
			if (c.bossRespawnsMinions) count++;
			if (c.aiMode != null && c.aiMode != CustomRunConfig.CombatModifiers.AIAggressiveness.NORMAL) count++;
			if (c.enemiesFleeAtLowHP) count++;
			if (c.enemiesCallForHelp) count++;
		}
		if (config.resources != null) {
			CustomRunConfig.ResourceModifiers r = config.resources;
			if (differs(r.itemDropRateMultiplier, 1.0f)) count++;
			if (differs(r.equipmentDropRate, 1.0f)) count++;
			if (differs(r.consumableDropRate, 1.0f)) count++;
			if (differs(r.goldDropMultiplier, 1.0f)) count++;
			if (differs(r.upgradeScrollFrequency, 1.0f)) count++;
			if (differs(r.strengthPotionFrequency, 1.0f)) count++;
			if (differs(r.arcaneResinFrequency, 1.0f)) count++;
			if (r.startingUpgradeScrolls != 0) count++;
			if (r.idMode != null && r.idMode != CustomRunConfig.ResourceModifiers.IdentificationMode.NORMAL) count++;
			if (differs(r.foodDropRate, 1.0f)) count++;
			if (differs(r.hungerRate, 1.0f)) count++;
			if (!r.starvationDamageLethal) count++;
		}
		if (config.environment != null) {
			CustomRunConfig.EnvironmentModifiers e = config.environment;
			if (differs(e.trapFrequency, 1.0f)) count++;
			if (differs(e.trapDamageMultiplier, 1.0f)) count++;
			if (e.trapsAlwaysVisible) count++;
			if (e.trapsNeverDisarm) count++;
			if (e.trapsRespawn) count++;
			if (differs(e.levelSizeMultiplier, 1.0f)) count++;
			if (differs(e.roomCountMultiplier, 1.0f)) count++;
			if (differs(e.secretRoomFrequency, 1.0f)) count++;
			if (differs(e.specialRoomFrequency, 1.0f)) count++;
			if (e.floorFireDamage) count++;
			if (e.chillGrass) count++;
			if (e.toxicWater) count++;
			if (differs(e.hazardDamageMultiplier, 1.0f)) count++;
		}
		if (config.hero != null) {
			CustomRunConfig.HeroModifiers h = config.hero;
			if (h.startingLevel != 1) count++;
			if (h.startingStrength != 10) count++;
			if (h.startingGold != 0) count++;
			if (h.startingHealth != -1) count++;
			if (differs(h.healthMultiplier, 1.0f)) count++;
			if (differs(h.damageMultiplier, 1.0f)) count++;
			if (differs(h.accuracyMultiplier, 1.0f)) count++;
			if (differs(h.evasionMultiplier, 1.0f)) count++;
			if (differs(h.speedMultiplier, 1.0f)) count++;
			if (differs(h.expGainMultiplier, 1.0f)) count++;
			if (h.bonusTalentPoints != 0) count++;
			if (h.unlockAllSubclasses) count++;
			if (h.unlockAllArmorAbilities) count++;
			if (h.invulnerable) count++;
			if (h.infiniteHunger) count++;
			if (h.noFallDamage) count++;
			if (h.seeAll) count++;
			if (h.noTrapDamage) count++;
			if (h.visionRange != 8) count++;
		}
		if (config.items != null) {
			CustomRunConfig.ItemModifiers i = config.items;
			if (differs(i.weaponDamageMultiplier, 1.0f)) count++;
			if (differs(i.armorDefenseMultiplier, 1.0f)) count++;
			if (differs(i.wandChargeMultiplier, 1.0f)) count++;
			if (differs(i.ringEffectMultiplier, 1.0f)) count++;
			if (differs(i.artifactChargeMultiplier, 1.0f)) count++;
			if (differs(i.enchantChance, 0.0f)) count++;
			if (differs(i.curseChance, 0.0f)) count++;
			if (i.minimumItemLevel != 0) count++;
			if (i.maximumItemLevel != -1) count++;
			if (differs(i.potionEffectMultiplier, 1.0f)) count++;
			if (differs(i.scrollEffectMultiplier, 1.0f)) count++;
			if (i.infiniteConsumables) count++;
			if (i.infiniteWandCharges) count++;
			if (i.infiniteArtifactCharges) count++;
			if (i.autoIdentify) count++;
			if (i.infiniteKeys) count++;
			if (i.infiniteAnkhs) count++;
		}
		if (config.meta != null) {
			CustomRunConfig.MetaModifiers m = config.meta;
			if (m.permadeath != null && m.permadeath != CustomRunConfig.MetaModifiers.PermadeathMode.NORMAL) count++;
			if (m.turnLimit != -1) count++;
			if (m.realTimeLimit != -1) count++;
			if (!m.visibleTimer) count++;
			if (m.victoryMode != null && m.victoryMode != CustomRunConfig.MetaModifiers.VictoryCondition.NORMAL) count++;
			if (m.victoryParameter != 0) count++;
			if (m.chaosMode) count++;
		}
		return count;
	}

	/**
	 * Check if any randomization is enabled
	 */
	private static boolean hasAnyRandomization(CustomRunConfig config) {
		if (config == null || config.randomization == null) {
			return false;
		}
		CustomRunConfig.RandomizationModifiers r = config.randomization;
		return r.hasAnyRandomization() || Math.abs(r.randomHungerRate - 1.0f) > 0.05f;
	}

	/**
	 * Get achievement by ID
	 */
	public static Achievement getById(String id) {
		if (id == null) {
			return null;
		}
		for (Achievement a : values()) {
			if (a.id.equals(id)) {
				return a;
			}
		}
		return null;
	}

	/**
	 * Get all achievements in a category
	 */
	public static Achievement[] getByCategory(String category) {
		int count = 0;
		for (Achievement a : values()) {
			if (a.category.equals(category)) {
				count++;
			}
		}

		Achievement[] result = new Achievement[count];
		int index = 0;
		for (Achievement a : values()) {
			if (a.category.equals(category)) {
				result[index++] = a;
			}
		}
		return result;
	}

	/**
	 * Get all unique categories in display order
	 */
	public static String[] getAllCategories() {
		return new String[] {
				"Customization", "Randomization", "Mods",
				"Combat", "Exploration", "Challenge",
				"Endurance", "Special"
		};
	}

	/**
	 * Get points value for this achievement
	 */
	public int getPoints() {
		return points;
	}

	/**
	 * Get display color for this achievement based on difficulty
	 */
	public int getColor() {
		return difficulty.color;
	}

	/**
	 * Alias for {@link #getColor()} matching UI contract.
	 */
	public int getDifficultyColor() {
		return difficulty.color;
	}
}
