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
 * Defines all achievements available in custom runs.
 * Achievements are special accomplishments that can be earned during gameplay.
 * 
 * Categories:
 * - Customization: Achievements related to custom run configuration
 * - Randomization: Achievements for using randomization features
 * - Mods: Achievements for mod usage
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
			"Use 20+ modifiers in a single run", "Customization", Difficulty.HARD),
	ALL_CLASSES_CUSTOM("all_classes_custom", "Class Collector",
			"Win a custom run with each hero class", "Customization", Difficulty.HARD),
	CUSTOM_VETERAN("custom_veteran", "Custom Veteran",
			"Complete 25 custom runs", "Customization", Difficulty.NORMAL),
	CUSTOM_MASTER("custom_master", "Custom Master",
			"Complete 100 custom runs", "Customization", Difficulty.LEGENDARY),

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
			"Upload a mod to the marketplace", "Mods", Difficulty.HARD),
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

	Achievement(String id, String name, String desc, String category, Difficulty difficulty) {
		this.id = id;
		this.displayName = name;
		this.description = desc;
		this.category = category;
		this.difficulty = difficulty;
	}

	/**
	 * Check if an achievement is earned based on run statistics
	 */
	public boolean isEarned(CustomRunStatistics stats, CustomRunConfig config, float score) {
		if (stats == null)
			return false;

		switch (this) {
			// === CUSTOMIZATION ACHIEVEMENTS ===
			case FIRST_CUSTOM_RUN:
				return true; // Earned just by starting
			case FIRST_CUSTOM_WIN:
				return stats.gameWon;
			case MODIFIER_NOVICE:
				return countModifiers(config) >= 5;
			case MODIFIER_ADEPT:
				return countModifiers(config) >= 10;
			case MODIFIER_MASTER:
				return countModifiers(config) >= 20;
			case ALL_CLASSES_CUSTOM:
				return stats.allClassesWon;
			case CUSTOM_VETERAN:
				return stats.totalCustomRuns >= 25;
			case CUSTOM_MASTER:
				return stats.totalCustomRuns >= 100;

			// === RANDOMIZATION ACHIEVEMENTS ===
			case CHAOS_CURIOUS:
				return config != null && config.randomization != null && hasAnyRandomization(config);
			case MILD_CHAOS:
				return stats.gameWon && stats.chaosLevel >= 1;
			case MODERATE_CHAOS:
				return stats.gameWon && stats.chaosLevel >= 2;
			case WILD_CHAOS:
				return stats.gameWon && stats.chaosLevel >= 3;
			case MAXIMUM_CHAOS:
				return stats.gameWon && stats.chaosLevel >= 4;
			case RANDOM_HERO_WIN:
				return stats.gameWon && stats.usedRandomHero;
			case SURPRISE_SURVIVOR:
				return stats.surpriseEventsSurvived >= 10;
			case CHAOS_VETERAN:
				return stats.totalRandomizedRuns >= 50;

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
				return stats.modsPublished >= 1;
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
				return stats.fastestBossKill <= 10;
			case FLAWLESS_VICTORY:
				return stats.gameWon && stats.damageTaken == 0;

			// === EXPLORATION ACHIEVEMENTS ===
			case EXPLORER:
				return stats.floorsFullyExplored >= 5;
			case DEEP_DIVER:
				return stats.deepestFloor >= 25;
			case LOOTER:
				return stats.chestsOpened >= 50;
			case SECRET_SEEKER:
				return stats.totalSecretsFound >= 100;
			case SPEED_RUNNER:
				return stats.gameWon && stats.turnsTaken < 2000;

			// === CHALLENGE ACHIEVEMENTS ===
			case PACIFIST:
				return stats.gameWon && stats.directKills == 0;
			case HARDCORE:
				return stats.gameWon && stats.noConsumablesUsed;
			case SCHOLAR:
				return stats.gameWon && stats.scrollsUsed == 0;
			case ASCETIC:
				return stats.gameWon && stats.potionsUsed == 0;
			case NO_UPGRADES:
				return stats.gameWon && stats.noUpgradesUsed;
			case STARVING:
				return stats.gameWon && stats.foodEaten == 0;

			// === ENDURANCE ACHIEVEMENTS ===
			case MARATHON:
				return stats.duration >= 3600; // 1 hour in seconds
			case IRONCLAD:
				return stats.maxConsecutiveTurnsWithoutDamage >= 100;
			case COMEBACK:
				return stats.comebacksFromLowHealth >= 1;
			case SURVIVOR:
				return stats.nearDeathExperiences >= 5;
			case UNDYING:
				return stats.ankhUsed;

			// === SPECIAL ACHIEVEMENTS ===
			case HIGH_SCORE:
				return score >= 5000;
			case LEGENDARY_SCORE:
				return score >= 25000;
			case ASCENSION:
				return stats.ascended;
			case COMPLETIONIST:
				return AchievementUnlock.getUnlockedCount() >= Achievement.values().length - 1;
			case WEALTHY:
				return stats.goldCollected >= 5000;
			case MISER:
				return stats.gameWon && stats.goldCollected >= 10000 && stats.noGoldSpent;

			default:
				return false;
		}
	}

	/**
	 * Count number of enabled modifiers in config
	 */
	private static int countModifiers(CustomRunConfig config) {
		if (config == null)
			return 0;
		int count = 0;
		// Count various config options that count as modifiers
		if (config.randomization != null) {
			CustomRunConfig.RandomizationModifiers r = config.randomization;
			if (r.randomHeroClass)
				count++;
			if (r.randomStartingGear)
				count++;
			if (r.randomTalentTree)
				count++;
			if (r.randomHeroStats)
				count++;
			if (r.randomFloorThemes)
				count++;
			if (r.randomEnemySpawns)
				count++;
			if (r.randomBossEncounters)
				count++;
			if (r.randomDropTables)
				count++;
			if (r.randomEnchantsGlyphs)
				count++;
			if (r.shuffleConsumableEffects)
				count++;
			if (r.shuffleArtifacts)
				count++;
			if (r.shuffleRings)
				count++;
			if (r.shuffleWeaponTypes)
				count++;
			if (r.randomMusicTracks)
				count++;
			if (r.randomHeroStatsIntensity > 0)
				count++;
			if (r.randomSurpriseEvents > 0)
				count++;
			if (r.randomLevelSizes != 1.0f)
				count++;
			if (r.randomHungerRate != 1.0f)
				count++;
		}
		return count;
	}

	/**
	 * Check if any randomization is enabled
	 */
	private static boolean hasAnyRandomization(CustomRunConfig config) {
		return countModifiers(config) > 0;
	}

	/**
	 * Get achievement by ID
	 */
	public static Achievement getById(String id) {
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
		return difficulty.points;
	}

	/**
	 * Get display color for this achievement based on difficulty
	 */
	public int getColor() {
		return difficulty.color;
	}
}
