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

import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;

/**
 * Complete configuration for a custom run.
 * Stores all modifiers and settings that affect gameplay.
 * Serializable via Bundle for save/load functionality.
 */
public class CustomRunConfig implements Bundlable {

	// Meta flags
	public boolean isCustomRun = false;
	public long configSeed = 0; // for reproducing exact configurations

	// Modifier categories
	public CombatModifiers combat = new CombatModifiers();
	public ResourceModifiers resources = new ResourceModifiers();
	public EnvironmentModifiers environment = new EnvironmentModifiers();
	public HeroModifiers hero = new HeroModifiers();
	public ItemModifiers items = new ItemModifiers();
	public MetaModifiers meta = new MetaModifiers();
	public RandomizationModifiers randomization = new RandomizationModifiers();

	// === COMBAT MODIFIERS ===
	public static class CombatModifiers implements Bundlable {
		// Enemy stat multipliers (0.1x to 10.0x)
		public float enemyHealthMultiplier = 1.0f;
		public float enemyDamageMultiplier = 1.0f;
		public float enemySpeedMultiplier = 1.0f;
		public float enemyAccuracyMultiplier = 1.0f;
		public float enemyEvasionMultiplier = 1.0f;

		// Spawn modifiers
		public float spawnRateMultiplier = 1.0f;      // 0.0x to 3.0x
		public int additionalSpawnsPerFloor = 0;      // 0 to 10
		public boolean disableRespawns = false;
		public boolean alwaysChampions = false;

		// Boss modifiers
		public float bossHealthMultiplier = 1.0f;     // 0.1x to 20.0x
		public float bossDamageMultiplier = 1.0f;     // 0.1x to 5.0x
		public int additionalBossPhases = 0;          // 0 to 3
		public boolean bossesHealOverTime = false;
		public boolean bossRespawnsMinions = false;

		// AI behavior
		public AIAggressiveness aiMode = AIAggressiveness.NORMAL;
		public boolean enemiesFleeAtLowHP = false;
		public boolean enemiesCallForHelp = false;

		public enum AIAggressiveness {
			PASSIVE, NORMAL, AGGRESSIVE, RELENTLESS
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("enemyHealth", enemyHealthMultiplier);
			bundle.put("enemyDamage", enemyDamageMultiplier);
			bundle.put("enemySpeed", enemySpeedMultiplier);
			bundle.put("enemyAccuracy", enemyAccuracyMultiplier);
			bundle.put("enemyEvasion", enemyEvasionMultiplier);
			bundle.put("spawnRate", spawnRateMultiplier);
			bundle.put("addSpawns", additionalSpawnsPerFloor);
			bundle.put("noRespawn", disableRespawns);
			bundle.put("champions", alwaysChampions);
			bundle.put("bossHealth", bossHealthMultiplier);
			bundle.put("bossDamage", bossDamageMultiplier);
			bundle.put("bossPhases", additionalBossPhases);
			bundle.put("bossHeal", bossesHealOverTime);
			bundle.put("bossMinions", bossRespawnsMinions);
			bundle.put("aiMode", aiMode.name());
			bundle.put("flee", enemiesFleeAtLowHP);
			bundle.put("callHelp", enemiesCallForHelp);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			// FIX Bug #4: Add contains() checks with defaults to prevent save corruption
			enemyHealthMultiplier = bundle.contains("enemyHealth") ? bundle.getFloat("enemyHealth") : 1.0f;
			enemyDamageMultiplier = bundle.contains("enemyDamage") ? bundle.getFloat("enemyDamage") : 1.0f;
			enemySpeedMultiplier = bundle.contains("enemySpeed") ? bundle.getFloat("enemySpeed") : 1.0f;
			enemyAccuracyMultiplier = bundle.contains("enemyAccuracy") ? bundle.getFloat("enemyAccuracy") : 1.0f;
			enemyEvasionMultiplier = bundle.contains("enemyEvasion") ? bundle.getFloat("enemyEvasion") : 1.0f;
			spawnRateMultiplier = bundle.contains("spawnRate") ? bundle.getFloat("spawnRate") : 1.0f;
			additionalSpawnsPerFloor = bundle.contains("addSpawns") ? bundle.getInt("addSpawns") : 0;
			disableRespawns = bundle.contains("noRespawn") ? bundle.getBoolean("noRespawn") : false;
			alwaysChampions = bundle.contains("champions") ? bundle.getBoolean("champions") : false;
			bossHealthMultiplier = bundle.contains("bossHealth") ? bundle.getFloat("bossHealth") : 1.0f;
			bossDamageMultiplier = bundle.contains("bossDamage") ? bundle.getFloat("bossDamage") : 1.0f;
			additionalBossPhases = bundle.contains("bossPhases") ? bundle.getInt("bossPhases") : 0;
			bossesHealOverTime = bundle.contains("bossHeal") ? bundle.getBoolean("bossHeal") : false;
			bossRespawnsMinions = bundle.contains("bossMinions") ? bundle.getBoolean("bossMinions") : false;
			// FIX Bug #5: Add try-catch for enum deserialization
			try {
				aiMode = AIAggressiveness.valueOf(bundle.getString("aiMode"));
			} catch (IllegalArgumentException e) {
				aiMode = AIAggressiveness.NORMAL;
			}
			enemiesFleeAtLowHP = bundle.contains("flee") ? bundle.getBoolean("flee") : false;
			enemiesCallForHelp = bundle.contains("callHelp") ? bundle.getBoolean("callHelp") : false;
		}
	}

	// === RESOURCE MODIFIERS ===
	public static class ResourceModifiers implements Bundlable {
		// Drop rates
		public float itemDropRateMultiplier = 1.0f;   // 0.0x to 5.0x
		public float equipmentDropRate = 1.0f;        // 0.0x to 3.0x
		public float consumableDropRate = 1.0f;       // 0.0x to 3.0x
		public float goldDropMultiplier = 1.0f;       // 0.0x to 10.0x

		// Upgrade economy
		public float upgradeScrollFrequency = 1.0f;   // 0.0x to 3.0x
		public float strengthPotionFrequency = 1.0f;  // 0.0x to 3.0x
		public float arcaneResinFrequency = 1.0f;     // 0.0x to 2.0x
		public int startingUpgradeScrolls = 0;        // 0 to 10

		// Identification
		public IdentificationMode idMode = IdentificationMode.NORMAL;

		// Food/Hunger
		public float foodDropRate = 1.0f;             // 0.0x to 5.0x
		public float hungerRate = 1.0f;               // 0.0x to 5.0x
		public boolean starvationDamageLethal = true;

		public enum IdentificationMode {
			NORMAL,           // vanilla behavior
			ALL_IDENTIFIED,   // everything pre-identified
			NEVER_IDENTIFY,   // no identification possible
			RANDOM_SHUFFLE    // IDs shuffle each floor
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("itemDrop", itemDropRateMultiplier);
			bundle.put("equipDrop", equipmentDropRate);
			bundle.put("consumeDrop", consumableDropRate);
			bundle.put("goldDrop", goldDropMultiplier);
			bundle.put("upgradeFreq", upgradeScrollFrequency);
			bundle.put("strFreq", strengthPotionFrequency);
			bundle.put("resinFreq", arcaneResinFrequency);
			bundle.put("startUpgrades", startingUpgradeScrolls);
			bundle.put("idMode", idMode.name());
			bundle.put("foodDrop", foodDropRate);
			bundle.put("hungerRate", hungerRate);
			bundle.put("starvationLethal", starvationDamageLethal);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			itemDropRateMultiplier = bundle.getFloat("itemDrop");
			equipmentDropRate = bundle.getFloat("equipDrop");
			consumableDropRate = bundle.getFloat("consumeDrop");
			goldDropMultiplier = bundle.getFloat("goldDrop");
			upgradeScrollFrequency = bundle.getFloat("upgradeFreq");
			strengthPotionFrequency = bundle.getFloat("strFreq");
			arcaneResinFrequency = bundle.getFloat("resinFreq");
			startingUpgradeScrolls = bundle.getInt("startUpgrades");
			try {
			idMode = IdentificationMode.valueOf(bundle.getString("idMode"));
		} catch (IllegalArgumentException e) {
			idMode = IdentificationMode.NORMAL;
		}
			foodDropRate = bundle.getFloat("foodDrop");
			hungerRate = bundle.getFloat("hungerRate");
			starvationDamageLethal = bundle.getBoolean("starvationLethal");
		}
	}

	// === ENVIRONMENT MODIFIERS ===
	public static class EnvironmentModifiers implements Bundlable {
		// Traps
		public float trapFrequency = 1.0f;            // 0.0x to 5.0x
		public float trapDamageMultiplier = 1.0f;     // 0.0x to 10.0x
		public boolean trapsAlwaysVisible = false;
		public boolean trapsNeverDisarm = false;
		public boolean trapsRespawn = false;

		// Level generation
		public float levelSizeMultiplier = 1.0f;      // 0.5x to 2.0x
		public float roomCountMultiplier = 1.0f;      // 0.5x to 2.0x
		public float secretRoomFrequency = 1.0f;      // 0.0x to 3.0x
		public float specialRoomFrequency = 1.0f;     // 0.0x to 2.0x

		// Terrain hazards
		public boolean floorFireDamage = false;
		public boolean chillGrass = false;
		public boolean toxicWater = false;
		public float hazardDamageMultiplier = 1.0f;   // 0.0x to 5.0x

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("trapFreq", trapFrequency);
			bundle.put("trapDamage", trapDamageMultiplier);
			bundle.put("trapsVisible", trapsAlwaysVisible);
			bundle.put("trapsNoDisarm", trapsNeverDisarm);
			bundle.put("trapsRespawn", trapsRespawn);
			bundle.put("levelSize", levelSizeMultiplier);
			bundle.put("roomCount", roomCountMultiplier);
			bundle.put("secretFreq", secretRoomFrequency);
			bundle.put("specialFreq", specialRoomFrequency);
			bundle.put("fireDamage", floorFireDamage);
			bundle.put("chillGrass", chillGrass);
			bundle.put("toxicWater", toxicWater);
			bundle.put("hazardDamage", hazardDamageMultiplier);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			trapFrequency = bundle.getFloat("trapFreq");
			trapDamageMultiplier = bundle.getFloat("trapDamage");
			trapsAlwaysVisible = bundle.getBoolean("trapsVisible");
			trapsNeverDisarm = bundle.getBoolean("trapsNoDisarm");
			trapsRespawn = bundle.getBoolean("trapsRespawn");
			levelSizeMultiplier = bundle.getFloat("levelSize");
			roomCountMultiplier = bundle.getFloat("roomCount");
			secretRoomFrequency = bundle.getFloat("secretFreq");
			specialRoomFrequency = bundle.getFloat("specialFreq");
			floorFireDamage = bundle.getBoolean("fireDamage");
			chillGrass = bundle.getBoolean("chillGrass");
			toxicWater = bundle.getBoolean("toxicWater");
			hazardDamageMultiplier = bundle.getFloat("hazardDamage");
		}
	}

	// === HERO MODIFIERS ===
	public static class HeroModifiers implements Bundlable {
		// Starting stats
		public int startingLevel = 1;                 // 1 to 30
		public int startingStrength = 10;             // 1 to 30
		public int startingGold = 0;                  // 0 to 10000
		public int startingHealth = -1;               // -1 = default

		// Stat multipliers
		public float healthMultiplier = 1.0f;         // 0.1x to 10.0x
		public float damageMultiplier = 1.0f;         // 0.1x to 10.0x
		public float accuracyMultiplier = 1.0f;       // 0.1x to 5.0x
		public float evasionMultiplier = 1.0f;        // 0.1x to 5.0x
		public float speedMultiplier = 1.0f;          // 0.1x to 5.0x

		// Talent/abilities
		public float expGainMultiplier = 1.0f;        // 0.1x to 10.0x
		public int bonusTalentPoints = 0;             // -10 to 20
		public boolean unlockAllSubclasses = false;
		public boolean unlockAllArmorAbilities = false;

		// Special flags
		public boolean invulnerable = false;
		public boolean infiniteHunger = false;
		public boolean noFallDamage = false;
		public boolean seeAll = false;
		public boolean noTrapDamage = false;
		public int visionRange = 8;                   // 1 to 20

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("startLevel", startingLevel);
			bundle.put("startStr", startingStrength);
			bundle.put("startGold", startingGold);
			bundle.put("startHP", startingHealth);
			bundle.put("healthMult", healthMultiplier);
			bundle.put("damageMult", damageMultiplier);
			bundle.put("accMult", accuracyMultiplier);
			bundle.put("evaMult", evasionMultiplier);
			bundle.put("speedMult", speedMultiplier);
			bundle.put("expMult", expGainMultiplier);
			bundle.put("bonusTalents", bonusTalentPoints);
			bundle.put("allSubclasses", unlockAllSubclasses);
			bundle.put("allAbilities", unlockAllArmorAbilities);
			bundle.put("invuln", invulnerable);
			bundle.put("infHunger", infiniteHunger);
			bundle.put("noFall", noFallDamage);
			bundle.put("seeAll", seeAll);
			bundle.put("noTrap", noTrapDamage);
			bundle.put("vision", visionRange);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			startingLevel = bundle.getInt("startLevel");
			startingStrength = bundle.getInt("startStr");
			startingGold = bundle.getInt("startGold");
			startingHealth = bundle.getInt("startHP");
			healthMultiplier = bundle.getFloat("healthMult");
			damageMultiplier = bundle.getFloat("damageMult");
			accuracyMultiplier = bundle.getFloat("accMult");
			evasionMultiplier = bundle.getFloat("evaMult");
			speedMultiplier = bundle.getFloat("speedMult");
			expGainMultiplier = bundle.getFloat("expMult");
			bonusTalentPoints = bundle.getInt("bonusTalents");
			unlockAllSubclasses = bundle.getBoolean("allSubclasses");
			unlockAllArmorAbilities = bundle.getBoolean("allAbilities");
			invulnerable = bundle.getBoolean("invuln");
			infiniteHunger = bundle.getBoolean("infHunger");
			noFallDamage = bundle.getBoolean("noFall");
			seeAll = bundle.getBoolean("seeAll");
			noTrapDamage = bundle.getBoolean("noTrap");
			visionRange = bundle.getInt("vision");
		}
	}

	// === ITEM MODIFIERS ===
	public static class ItemModifiers implements Bundlable {
		// Quality/power
		public float weaponDamageMultiplier = 1.0f;   // 0.1x to 5.0x
		public float armorDefenseMultiplier = 1.0f;   // 0.1x to 5.0x
		public float wandChargeMultiplier = 1.0f;     // 0.1x to 10.0x
		public float ringEffectMultiplier = 1.0f;     // 0.0x to 5.0x
		public float artifactChargeMultiplier = 1.0f; // 0.1x to 5.0x

		// Drop quality
		public float enchantChance = 0.0f;            // 0.0 to 1.0
		public float curseChance = 0.0f;              // 0.0 to 1.0
		public int minimumItemLevel = 0;              // 0 to 15
		public int maximumItemLevel = -1;             // -1 = no cap

		// Consumables
		public float potionEffectMultiplier = 1.0f;   // 0.1x to 5.0x
		public float scrollEffectMultiplier = 1.0f;   // 0.1x to 5.0x
		public boolean infiniteConsumables = false;
		public boolean infiniteWandCharges = false;
		public boolean infiniteArtifactCharges = false;

		// Special
		public boolean autoIdentify = false;
		public boolean infiniteKeys = false;
		public boolean infiniteAnkhs = false;

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("weaponDmg", weaponDamageMultiplier);
			bundle.put("armorDef", armorDefenseMultiplier);
			bundle.put("wandCharge", wandChargeMultiplier);
			bundle.put("ringEffect", ringEffectMultiplier);
			bundle.put("artifactCharge", artifactChargeMultiplier);
			bundle.put("enchantChance", enchantChance);
			bundle.put("curseChance", curseChance);
			bundle.put("minLevel", minimumItemLevel);
			bundle.put("maxLevel", maximumItemLevel);
			bundle.put("potionEffect", potionEffectMultiplier);
			bundle.put("scrollEffect", scrollEffectMultiplier);
			bundle.put("infConsume", infiniteConsumables);
			bundle.put("infWand", infiniteWandCharges);
			bundle.put("infArtifact", infiniteArtifactCharges);
			bundle.put("autoID", autoIdentify);
			bundle.put("infKeys", infiniteKeys);
			bundle.put("infAnkh", infiniteAnkhs);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			weaponDamageMultiplier = bundle.getFloat("weaponDmg");
			armorDefenseMultiplier = bundle.getFloat("armorDef");
			wandChargeMultiplier = bundle.getFloat("wandCharge");
			ringEffectMultiplier = bundle.getFloat("ringEffect");
			artifactChargeMultiplier = bundle.getFloat("artifactCharge");
			enchantChance = bundle.getFloat("enchantChance");
			curseChance = bundle.getFloat("curseChance");
			minimumItemLevel = bundle.getInt("minLevel");
			maximumItemLevel = bundle.getInt("maxLevel");
			potionEffectMultiplier = bundle.getFloat("potionEffect");
			scrollEffectMultiplier = bundle.getFloat("scrollEffect");
			infiniteConsumables = bundle.getBoolean("infConsume");
			infiniteWandCharges = bundle.getBoolean("infWand");
			infiniteArtifactCharges = bundle.getBoolean("infArtifact");
			autoIdentify = bundle.getBoolean("autoID");
			infiniteKeys = bundle.getBoolean("infKeys");
			infiniteAnkhs = bundle.getBoolean("infAnkh");
		}
	}

	// === META MODIFIERS ===
	public static class MetaModifiers implements Bundlable {
		// Death/difficulty
		public PermadeathMode permadeath = PermadeathMode.NORMAL;

		// Time/turn limits
		public int turnLimit = -1;                    // -1 = none
		public int realTimeLimit = -1;                // seconds, -1 = none
		public boolean visibleTimer = true;

		// Victory conditions
		public VictoryCondition victoryMode = VictoryCondition.NORMAL;
		public int victoryParameter = 0;

		// Chaos/random
		public boolean chaosMode = false;
		public int chaosIntensity = 1;                // 1-10
		public long randomSeed = 0;                   // 0 = truly random

		public enum PermadeathMode {
			NORMAL,           // standard death
			IRONMAN,          // no revives (ankhs disabled)
			HARDCORE,         // ironman + no save scumming
			ENDLESS,          // infinite revives
			ONE_LIFE_WONDER   // 1 HP max
		}

		public enum VictoryCondition {
			NORMAL,           // defeat final boss
			SPEED_RUN,        // complete in X turns
			PACIFIST,         // < X kills only
			COLLECTOR,        // collect X unique items
			ASCENSION_ONLY,   // must complete ascension
			BOSS_RUSH         // defeat all bosses
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("permadeath", permadeath.name());
			bundle.put("turnLimit", turnLimit);
			bundle.put("timeLimit", realTimeLimit);
			bundle.put("visTimer", visibleTimer);
			bundle.put("victoryMode", victoryMode.name());
			bundle.put("victoryParam", victoryParameter);
			bundle.put("chaos", chaosMode);
			bundle.put("chaosInt", chaosIntensity);
			bundle.put("seed", randomSeed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			try {
			permadeath = PermadeathMode.valueOf(bundle.getString("permadeath"));
		} catch (IllegalArgumentException e) {
			permadeath = PermadeathMode.NORMAL;
		}
			turnLimit = bundle.getInt("turnLimit");
			realTimeLimit = bundle.getInt("timeLimit");
			visibleTimer = bundle.getBoolean("visTimer");
			try {
			victoryMode = VictoryCondition.valueOf(bundle.getString("victoryMode"));
		} catch (IllegalArgumentException e) {
			victoryMode = VictoryCondition.NORMAL;
		}
			victoryParameter = bundle.getInt("victoryParam");
			chaosMode = bundle.getBoolean("chaos");
			chaosIntensity = bundle.getInt("chaosInt");
			randomSeed = bundle.getLong("seed");
		}
	}

	// === RANDOMIZATION MODIFIERS ===
	public static class RandomizationModifiers implements Bundlable {
		// === HERO RANDOMIZATION ===
		public boolean randomHeroClass = false;
		public boolean randomStartingGear = false;
		public boolean randomTalentTree = false;
		public boolean randomHeroStats = false;
		public int randomHeroStatsIntensity = 0; // 0=Low, 1=Medium, 2=High

		// === DUNGEON/LEVEL RANDOMIZATION ===
		public boolean randomFloorThemes = false;
		public boolean randomEnemySpawns = false;
		public boolean randomBossEncounters = false;
		public float randomLevelSizes = 1.0f; // 0.5x - 3.0x
		public boolean randomEnemyTypes = false;  // Legacy field, kept for compatibility
		public boolean shuffledBosses = false;    // Legacy field, kept for compatibility
		public boolean randomLevelTypes = false;  // Legacy field, kept for compatibility

		// === ITEM/LOOT RANDOMIZATION ===
		public boolean randomDropTables = false;
		public boolean randomEnchantsGlyphs = false;
		public boolean randomConsumableEffects = false;
		public boolean randomItemEffects = false; // Legacy field, kept for compatibility

		// === POOL RANDOMIZATION ===
		public boolean shuffleArtifacts = false;
		public boolean shuffleRings = false;
		public boolean shuffleWeaponTypes = false;

		// === MECHANICAL RANDOMIZATION ===
		public boolean randomMusicTracks = false;
		public float randomHungerRate = 0.0f; // 0.0 - 5.0
		public int randomSurpriseEvents = 0;  // 0=None, 1=Rare, 2=Common, 3=Constant

		@Override
		public void storeInBundle(Bundle bundle) {
			// Hero randomization
			bundle.put("randHero", randomHeroClass);
			bundle.put("randGear", randomStartingGear);
			bundle.put("randTalent", randomTalentTree);
			bundle.put("randStats", randomHeroStats);
			bundle.put("randStatsInt", randomHeroStatsIntensity);

			// Dungeon/Level randomization
			bundle.put("randFloor", randomFloorThemes);
			bundle.put("randEnemy", randomEnemySpawns);
			bundle.put("randBoss", randomBossEncounters);
			bundle.put("randLevelSize", randomLevelSizes);
			bundle.put("randEnemyType", randomEnemyTypes);
			bundle.put("shuffleBoss", shuffledBosses);
			bundle.put("randLevel", randomLevelTypes);

			// Item/Loot randomization
			bundle.put("randDrop", randomDropTables);
			bundle.put("randEnchant", randomEnchantsGlyphs);
			bundle.put("randConsume", randomConsumableEffects);
			bundle.put("randItem", randomItemEffects);

			// Pool randomization
			bundle.put("shuffArtifact", shuffleArtifacts);
			bundle.put("shuffRing", shuffleRings);
			bundle.put("shuffWeapon", shuffleWeaponTypes);

			// Mechanical randomization
			bundle.put("randMusic", randomMusicTracks);
			bundle.put("randHunger", randomHungerRate);
			bundle.put("randSurprise", randomSurpriseEvents);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			// Hero randomization
			randomHeroClass = bundle.getBoolean("randHero");
			randomStartingGear = bundle.getBoolean("randGear");
			randomTalentTree = bundle.getBoolean("randTalent");
			randomHeroStats = bundle.getBoolean("randStats");
			randomHeroStatsIntensity = bundle.getInt("randStatsInt");

			// Dungeon/Level randomization
			randomFloorThemes = bundle.getBoolean("randFloor");
			randomEnemySpawns = bundle.getBoolean("randEnemy");
			randomBossEncounters = bundle.getBoolean("randBoss");
			randomLevelSizes = bundle.getFloat("randLevelSize");
			randomEnemyTypes = bundle.getBoolean("randEnemyType");
			shuffledBosses = bundle.getBoolean("shuffleBoss");
			randomLevelTypes = bundle.getBoolean("randLevel");

			// Item/Loot randomization
			randomDropTables = bundle.getBoolean("randDrop");
			randomEnchantsGlyphs = bundle.getBoolean("randEnchant");
			randomConsumableEffects = bundle.getBoolean("randConsume");
			randomItemEffects = bundle.getBoolean("randItem");

			// Pool randomization
			shuffleArtifacts = bundle.getBoolean("shuffArtifact");
			shuffleRings = bundle.getBoolean("shuffRing");
			shuffleWeaponTypes = bundle.getBoolean("shuffWeapon");

			// Mechanical randomization
			randomMusicTracks = bundle.getBoolean("randMusic");
			randomHungerRate = bundle.getFloat("randHunger");
			randomSurpriseEvents = bundle.getInt("randSurprise");
		}
	}

	// === VALIDATION & UTILITY ===

	/**
	 * Validates config to prevent absurd/exploitable combinations.
	 * @return true if config is valid, false if contradictory/exploitable
	 */
	public boolean validate() {
		// PHASE 5.3: Comprehensive exploit prevention

		// ===== INSTANT DISQUALIFICATION EXPLOITS =====
		// Hero invulnerability makes the game impossible to lose
		if (hero.invulnerable) {
			return false;
		}

		// Infinite consumables bypass difficulty entirely
		if (items.infiniteConsumables) {
			return false;
		}

		// Infinite ankhs (revives) defeat permadeath
		if (items.infiniteAnkhs) {
			return false;
		}

		// ===== MAJOR EXPLOIT COMBINATIONS =====
		// Infinite wand charges + high wand multiplier = unlimited spell damage
		if (items.infiniteWandCharges && items.wandChargeMultiplier > 2.0f) {
			return false;
		}

		// Infinite artifact charges + high multiplier = unlimited abilities
		if (items.infiniteArtifactCharges && items.artifactChargeMultiplier > 2.0f) {
			return false;
		}

		// Infinite keys trivializes secret rooms
		if (items.infiniteKeys && resources.itemDropRateMultiplier > 2.0f) {
			return false;
		}

		// ===== DEFENSE BYPASS EXPLOITS =====
		// No fall damage + no trap damage bypasses environmental hazards entirely
		if (hero.noFallDamage && hero.noTrapDamage) {
			return false;
		}

		// Invulnerability combined with permadeath (impossible situation)
		if (meta.permadeath != null && meta.permadeath != MetaModifiers.PermadeathMode.NORMAL &&
		    hero.invulnerable) {
			return false;
		}

		// ===== INFORMATION EXPLOIT =====
		// Perfect vision significantly reduces difficulty
		if (hero.seeAll && hero.visionRange >= 15) {
			return false;
		}

		// ===== OVERLY GENEROUS COMBINATIONS =====
		// Maximum item drops + auto-identify = trivial gearing
		if (resources.itemDropRateMultiplier > 5.0f && items.autoIdentify) {
			return false;
		}

		// Massive starting bonuses + infinite hunger = no challenge
		if (hero.startingGold > 1000 && hero.infiniteHunger &&
		    hero.healthMultiplier > 3.0f) {
			return false;
		}

		// All subclasses + all abilities unlocked + bonus talents = max flexibility
		if (hero.unlockAllSubclasses && hero.unlockAllArmorAbilities &&
		    hero.bonusTalentPoints > 10) {
			return false;
		}

		// ===== MULTIPLIER RANGE CLAMPING =====
		// Enforce valid ranges to prevent NaN/Infinity and extreme values
		combat.enemyHealthMultiplier = clamp(combat.enemyHealthMultiplier, 0.1f, 10.0f);
		combat.enemyDamageMultiplier = clamp(combat.enemyDamageMultiplier, 0.1f, 5.0f);
		combat.enemySpeedMultiplier = clamp(combat.enemySpeedMultiplier, 0.1f, 5.0f);
		combat.spawnRateMultiplier = clamp(combat.spawnRateMultiplier, 0.0f, 3.0f);
		combat.bossHealthMultiplier = clamp(combat.bossHealthMultiplier, 0.1f, 20.0f);
		combat.bossDamageMultiplier = clamp(combat.bossDamageMultiplier, 0.1f, 5.0f);

		hero.healthMultiplier = clamp(hero.healthMultiplier, 0.1f, 10.0f);
		hero.damageMultiplier = clamp(hero.damageMultiplier, 0.1f, 10.0f);
		hero.accuracyMultiplier = clamp(hero.accuracyMultiplier, 0.1f, 5.0f);
		hero.evasionMultiplier = clamp(hero.evasionMultiplier, 0.1f, 5.0f);
		hero.speedMultiplier = clamp(hero.speedMultiplier, 0.1f, 5.0f);
		hero.expGainMultiplier = clamp(hero.expGainMultiplier, 0.1f, 10.0f);
		hero.bonusTalentPoints = Math.max(-10, Math.min(20, hero.bonusTalentPoints));

		items.weaponDamageMultiplier = clamp(items.weaponDamageMultiplier, 0.1f, 10.0f);
		items.armorDefenseMultiplier = clamp(items.armorDefenseMultiplier, 0.1f, 10.0f);
		items.wandChargeMultiplier = clamp(items.wandChargeMultiplier, 0.1f, 10.0f);
		items.artifactChargeMultiplier = clamp(items.artifactChargeMultiplier, 0.1f, 5.0f);
		items.potionEffectMultiplier = clamp(items.potionEffectMultiplier, 0.1f, 5.0f);
		items.scrollEffectMultiplier = clamp(items.scrollEffectMultiplier, 0.1f, 5.0f);
		items.enchantChance = clamp(items.enchantChance, 0.0f, 1.0f);
		items.curseChance = clamp(items.curseChance, 0.0f, 1.0f);

		resources.itemDropRateMultiplier = clamp(resources.itemDropRateMultiplier, 0.0f, 10.0f);
		resources.goldDropMultiplier = clamp(resources.goldDropMultiplier, 0.0f, 10.0f);
		resources.foodDropRate = clamp(resources.foodDropRate, 0.0f, 5.0f);
		resources.hungerRate = clamp(resources.hungerRate, 0.0f, 5.0f);

		environment.trapDamageMultiplier = clamp(environment.trapDamageMultiplier, 0.0f, 5.0f);
		environment.hazardDamageMultiplier = clamp(environment.hazardDamageMultiplier, 0.0f, 5.0f);

		return true;
	}

	private float clamp(float value, float min, float max) {
		return Math.max(min, Math.min(max, value));
	}

	/**
	 * Creates a deep copy of this config for immutable per-run snapshots.
	 */
	public CustomRunConfig snapshot() {
		Bundle bundle = new Bundle();
		this.storeInBundle(bundle);

		CustomRunConfig copy = new CustomRunConfig();
		copy.restoreFromBundle(bundle);
		return copy;
	}

	/**
	 * Generates a hash of this config for comparison/leaderboard filtering.
	 */
	public String generateConfigHash() {
		StringBuilder sb = new StringBuilder();
		sb.append(combat.enemyHealthMultiplier);
		sb.append(combat.enemyDamageMultiplier);
		sb.append(resources.itemDropRateMultiplier);
		sb.append(hero.healthMultiplier);
		sb.append(hero.damageMultiplier);
		sb.append(meta.permadeath.name());
		sb.append(meta.chaosMode);
		// Add other significant modifiers
		// FIX Bug #7: Include ALL modifiers in hash to prevent collisions
		Bundle bundle = new Bundle();
		this.storeInBundle(bundle);
		return Integer.toHexString(bundle.toString().hashCode());
	}

	// === BUNDLING ===

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put("isCustom", isCustomRun);
		bundle.put("seed", configSeed);

		Bundle combatBundle = new Bundle();
		combat.storeInBundle(combatBundle);
		bundle.put("combat", combatBundle);

		Bundle resourcesBundle = new Bundle();
		resources.storeInBundle(resourcesBundle);
		bundle.put("resources", resourcesBundle);

		Bundle environmentBundle = new Bundle();
		environment.storeInBundle(environmentBundle);
		bundle.put("environment", environmentBundle);

		Bundle heroBundle = new Bundle();
		hero.storeInBundle(heroBundle);
		bundle.put("hero", heroBundle);

		Bundle itemsBundle = new Bundle();
		items.storeInBundle(itemsBundle);
		bundle.put("items", itemsBundle);

		Bundle metaBundle = new Bundle();
		meta.storeInBundle(metaBundle);
		bundle.put("meta", metaBundle);

		Bundle randomBundle = new Bundle();
		randomization.storeInBundle(randomBundle);
		bundle.put("randomization", randomBundle);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		isCustomRun = bundle.getBoolean("isCustom");
		configSeed = bundle.getLong("seed");

		if (bundle.contains("combat")) {
			combat.restoreFromBundle(bundle.getBundle("combat"));
		}
		if (bundle.contains("resources")) {
			resources.restoreFromBundle(bundle.getBundle("resources"));
		}
		if (bundle.contains("environment")) {
			environment.restoreFromBundle(bundle.getBundle("environment"));
		}
		if (bundle.contains("hero")) {
			hero.restoreFromBundle(bundle.getBundle("hero"));
		}
		if (bundle.contains("items")) {
			items.restoreFromBundle(bundle.getBundle("items"));
		}
		if (bundle.contains("meta")) {
			meta.restoreFromBundle(bundle.getBundle("meta"));
		}
		if (bundle.contains("randomization")) {
			randomization.restoreFromBundle(bundle.getBundle("randomization"));
		}
	}

	// === PRESET CONFIGS ===

	public static CustomRunConfig createPreset(String presetName) {
		CustomRunConfig config = new CustomRunConfig();
		config.isCustomRun = true;

		switch (presetName) {
			case "GLASS_CANNON":
				config.hero.healthMultiplier = 0.5f;
				config.hero.damageMultiplier = 2.0f;
				break;
			case "HORDE_MODE":
				config.combat.spawnRateMultiplier = 2.0f;
				config.combat.additionalSpawnsPerFloor = 5;
				break;
			case "SPEEDRUN":
				config.meta.turnLimit = 5000;
				config.meta.visibleTimer = true;
				break;
			case "HARDCORE":
				config.meta.permadeath = MetaModifiers.PermadeathMode.HARDCORE;
				config.combat.enemyHealthMultiplier = 1.5f;
				break;
			case "CHAOS":
				config.meta.chaosMode = true;
				config.meta.chaosIntensity = 5;
				config.randomization.randomEnemyTypes = true;
				break;
		}

		return config;
	}
}
