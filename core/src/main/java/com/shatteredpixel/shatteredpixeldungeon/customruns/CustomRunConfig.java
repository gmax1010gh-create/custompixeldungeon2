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

import com.badlogic.gdx.utils.Base64Coder;
import com.google.gson.Gson;
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Complete configuration for a custom run or randomizer run.
 * Stores all modifiers and settings that affect gameplay.
 * Serializable via Bundle for save/load functionality and JSON/share-code for UI persistence.
 */
public class CustomRunConfig implements Bundlable {

	private static final String SHARE_PREFIX = "RND1:";
	private static final Gson GSON = new Gson();

	// Meta flags
	public boolean isCustomRun = false;
	public boolean isRandomizerRun = false;
	public boolean isDailyChaosPreset = false;
	public long configSeed = 0; // for reproducing exact configurations

	// Modifier categories
	public CombatModifiers combat = new CombatModifiers();
	public ResourceModifiers resources = new ResourceModifiers();
	public EnvironmentModifiers environment = new EnvironmentModifiers();
	public HeroModifiers hero = new HeroModifiers();
	public ItemModifiers items = new ItemModifiers();
	public MetaModifiers meta = new MetaModifiers();
	public RandomizationModifiers randomization = new RandomizationModifiers();

	private static <E extends Enum<E>> E parseEnum(Bundle bundle, String key, Class<E> enumClass, E defaultValue) {
		if (!bundle.contains(key)) {
			return defaultValue;
		}
		try {
			String raw = bundle.getString(key);
			if (raw == null || raw.isEmpty()) {
				return defaultValue;
			}
			return Enum.valueOf(enumClass, raw);
		} catch (Exception e) {
			return defaultValue;
		}
	}

	// === COMBAT MODIFIERS ===
	public static class CombatModifiers implements Bundlable {
		// Enemy stat multipliers (0.1x to 10.0x)
		public float enemyHealthMultiplier = 1.0f;
		public float enemyDamageMultiplier = 1.0f;
		public float enemySpeedMultiplier = 1.0f;
		public float enemyAccuracyMultiplier = 1.0f;
		public float enemyEvasionMultiplier = 1.0f;

		// Spawn modifiers
		public float spawnRateMultiplier = 1.0f; // 0.0x to 3.0x
		public int additionalSpawnsPerFloor = 0; // 0 to 10
		public boolean disableRespawns = false;
		public boolean alwaysChampions = false;

		// Boss modifiers
		public float bossHealthMultiplier = 1.0f; // 0.1x to 20.0x
		public float bossDamageMultiplier = 1.0f; // 0.1x to 5.0x
		public int additionalBossPhases = 0; // 0 to 3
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
			bundle.put("aiMode", (aiMode != null ? aiMode : AIAggressiveness.NORMAL).name());
			bundle.put("flee", enemiesFleeAtLowHP);
			bundle.put("callHelp", enemiesCallForHelp);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			enemyHealthMultiplier = bundle.contains("enemyHealth") ? bundle.getFloat("enemyHealth") : 1.0f;
			enemyDamageMultiplier = bundle.contains("enemyDamage") ? bundle.getFloat("enemyDamage") : 1.0f;
			enemySpeedMultiplier = bundle.contains("enemySpeed") ? bundle.getFloat("enemySpeed") : 1.0f;
			enemyAccuracyMultiplier = bundle.contains("enemyAccuracy") ? bundle.getFloat("enemyAccuracy") : 1.0f;
			enemyEvasionMultiplier = bundle.contains("enemyEvasion") ? bundle.getFloat("enemyEvasion") : 1.0f;
			spawnRateMultiplier = bundle.contains("spawnRate") ? bundle.getFloat("spawnRate") : 1.0f;
			additionalSpawnsPerFloor = bundle.contains("addSpawns") ? bundle.getInt("addSpawns") : 0;
			disableRespawns = bundle.contains("noRespawn") && bundle.getBoolean("noRespawn");
			alwaysChampions = bundle.contains("champions") && bundle.getBoolean("champions");
			bossHealthMultiplier = bundle.contains("bossHealth") ? bundle.getFloat("bossHealth") : 1.0f;
			bossDamageMultiplier = bundle.contains("bossDamage") ? bundle.getFloat("bossDamage") : 1.0f;
			additionalBossPhases = bundle.contains("bossPhases") ? bundle.getInt("bossPhases") : 0;
			bossesHealOverTime = bundle.contains("bossHeal") && bundle.getBoolean("bossHeal");
			bossRespawnsMinions = bundle.contains("bossMinions") && bundle.getBoolean("bossMinions");
			aiMode = parseEnum(bundle, "aiMode", AIAggressiveness.class, AIAggressiveness.NORMAL);
			enemiesFleeAtLowHP = bundle.contains("flee") && bundle.getBoolean("flee");
			enemiesCallForHelp = bundle.contains("callHelp") && bundle.getBoolean("callHelp");
		}
	}

	// === RESOURCE MODIFIERS ===
	public static class ResourceModifiers implements Bundlable {
		// Drop rates
		public float itemDropRateMultiplier = 1.0f; // 0.0x to 5.0x
		public float equipmentDropRate = 1.0f; // 0.0x to 3.0x
		public float consumableDropRate = 1.0f; // 0.0x to 3.0x
		public float goldDropMultiplier = 1.0f; // 0.0x to 10.0x

		// Upgrade economy
		public float upgradeScrollFrequency = 1.0f; // 0.0x to 3.0x
		public float strengthPotionFrequency = 1.0f; // 0.0x to 3.0x
		public float arcaneResinFrequency = 1.0f; // 0.0x to 2.0x
		public int startingUpgradeScrolls = 0; // 0 to 10

		// Identification
		public IdentificationMode idMode = IdentificationMode.NORMAL;

		// Food/Hunger
		public float foodDropRate = 1.0f; // 0.0x to 5.0x
		public float hungerRate = 1.0f; // 0.0x to 5.0x
		public boolean starvationDamageLethal = true;

		public enum IdentificationMode {
			NORMAL, // vanilla behavior
			ALL_IDENTIFIED, // everything pre-identified
			NEVER_IDENTIFY, // no identification possible
			RANDOM_SHUFFLE // IDs shuffle each floor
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
			bundle.put("idMode", (idMode != null ? idMode : IdentificationMode.NORMAL).name());
			bundle.put("foodDrop", foodDropRate);
			bundle.put("hungerRate", hungerRate);
			bundle.put("starvationLethal", starvationDamageLethal);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			itemDropRateMultiplier = bundle.contains("itemDrop") ? bundle.getFloat("itemDrop") : 1.0f;
			equipmentDropRate = bundle.contains("equipDrop") ? bundle.getFloat("equipDrop") : 1.0f;
			consumableDropRate = bundle.contains("consumeDrop") ? bundle.getFloat("consumeDrop") : 1.0f;
			goldDropMultiplier = bundle.contains("goldDrop") ? bundle.getFloat("goldDrop") : 1.0f;
			upgradeScrollFrequency = bundle.contains("upgradeFreq") ? bundle.getFloat("upgradeFreq") : 1.0f;
			strengthPotionFrequency = bundle.contains("strFreq") ? bundle.getFloat("strFreq") : 1.0f;
			arcaneResinFrequency = bundle.contains("resinFreq") ? bundle.getFloat("resinFreq") : 1.0f;
			startingUpgradeScrolls = bundle.contains("startUpgrades") ? bundle.getInt("startUpgrades") : 0;
			idMode = parseEnum(bundle, "idMode", IdentificationMode.class, IdentificationMode.NORMAL);
			foodDropRate = bundle.contains("foodDrop") ? bundle.getFloat("foodDrop") : 1.0f;
			hungerRate = bundle.contains("hungerRate") ? bundle.getFloat("hungerRate") : 1.0f;
			starvationDamageLethal = !bundle.contains("starvationLethal") || bundle.getBoolean("starvationLethal");
		}
	}

	// === ENVIRONMENT MODIFIERS ===
	public static class EnvironmentModifiers implements Bundlable {
		// Traps
		public float trapFrequency = 1.0f; // 0.0x to 5.0x
		public float trapDamageMultiplier = 1.0f; // 0.0x to 10.0x
		public boolean trapsAlwaysVisible = false;
		public boolean trapsNeverDisarm = false;
		public boolean trapsRespawn = false;

		// Level generation
		public float levelSizeMultiplier = 1.0f; // 0.5x to 2.0x
		public float roomCountMultiplier = 1.0f; // 0.5x to 2.0x
		public float secretRoomFrequency = 1.0f; // 0.0x to 3.0x
		public float specialRoomFrequency = 1.0f; // 0.0x to 2.0x

		// Terrain hazards
		public boolean floorFireDamage = false;
		public boolean chillGrass = false;
		public boolean toxicWater = false;
		public float hazardDamageMultiplier = 1.0f; // 0.0x to 5.0x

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
			trapFrequency = bundle.contains("trapFreq") ? bundle.getFloat("trapFreq") : 1.0f;
			trapDamageMultiplier = bundle.contains("trapDamage") ? bundle.getFloat("trapDamage") : 1.0f;
			trapsAlwaysVisible = bundle.contains("trapsVisible") && bundle.getBoolean("trapsVisible");
			trapsNeverDisarm = bundle.contains("trapsNoDisarm") && bundle.getBoolean("trapsNoDisarm");
			trapsRespawn = bundle.contains("trapsRespawn") && bundle.getBoolean("trapsRespawn");
			levelSizeMultiplier = bundle.contains("levelSize") ? bundle.getFloat("levelSize") : 1.0f;
			roomCountMultiplier = bundle.contains("roomCount") ? bundle.getFloat("roomCount") : 1.0f;
			secretRoomFrequency = bundle.contains("secretFreq") ? bundle.getFloat("secretFreq") : 1.0f;
			specialRoomFrequency = bundle.contains("specialFreq") ? bundle.getFloat("specialFreq") : 1.0f;
			floorFireDamage = bundle.contains("fireDamage") && bundle.getBoolean("fireDamage");
			chillGrass = bundle.contains("chillGrass") && bundle.getBoolean("chillGrass");
			toxicWater = bundle.contains("toxicWater") && bundle.getBoolean("toxicWater");
			hazardDamageMultiplier = bundle.contains("hazardDamage") ? bundle.getFloat("hazardDamage") : 1.0f;
		}
	}

	// === HERO MODIFIERS ===
	public static class HeroModifiers implements Bundlable {
		// Starting stats
		public int startingLevel = 1; // 1 to 30
		public int startingStrength = 10; // 1 to 30
		public int startingGold = 0; // 0 to 10000
		public int startingHealth = -1; // -1 = default

		// Stat multipliers
		public float healthMultiplier = 1.0f; // 0.1x to 10.0x
		public float damageMultiplier = 1.0f; // 0.1x to 10.0x
		public float accuracyMultiplier = 1.0f; // 0.1x to 5.0x
		public float evasionMultiplier = 1.0f; // 0.1x to 5.0x
		public float speedMultiplier = 1.0f; // 0.1x to 5.0x

		// Talent/abilities
		public float expGainMultiplier = 1.0f; // 0.1x to 10.0x
		public int bonusTalentPoints = 0; // -10 to 20
		public boolean unlockAllSubclasses = false;
		public boolean unlockAllArmorAbilities = false;

		// Special flags
		public boolean invulnerable = false;
		public boolean infiniteHunger = false;
		public boolean noFallDamage = false;
		public boolean seeAll = false;
		public boolean noTrapDamage = false;
		public int visionRange = 8; // 1 to 20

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
			startingLevel = bundle.contains("startLevel") ? bundle.getInt("startLevel") : 1;
			startingStrength = bundle.contains("startStr") ? bundle.getInt("startStr") : 10;
			startingGold = bundle.contains("startGold") ? bundle.getInt("startGold") : 0;
			startingHealth = bundle.contains("startHP") ? bundle.getInt("startHP") : -1;
			healthMultiplier = bundle.contains("healthMult") ? bundle.getFloat("healthMult") : 1.0f;
			damageMultiplier = bundle.contains("damageMult") ? bundle.getFloat("damageMult") : 1.0f;
			accuracyMultiplier = bundle.contains("accMult") ? bundle.getFloat("accMult") : 1.0f;
			evasionMultiplier = bundle.contains("evaMult") ? bundle.getFloat("evaMult") : 1.0f;
			speedMultiplier = bundle.contains("speedMult") ? bundle.getFloat("speedMult") : 1.0f;
			expGainMultiplier = bundle.contains("expMult") ? bundle.getFloat("expMult") : 1.0f;
			bonusTalentPoints = bundle.contains("bonusTalents") ? bundle.getInt("bonusTalents") : 0;
			unlockAllSubclasses = bundle.contains("allSubclasses") && bundle.getBoolean("allSubclasses");
			unlockAllArmorAbilities = bundle.contains("allAbilities") && bundle.getBoolean("allAbilities");
			invulnerable = bundle.contains("invuln") && bundle.getBoolean("invuln");
			infiniteHunger = bundle.contains("infHunger") && bundle.getBoolean("infHunger");
			noFallDamage = bundle.contains("noFall") && bundle.getBoolean("noFall");
			seeAll = bundle.contains("seeAll") && bundle.getBoolean("seeAll");
			noTrapDamage = bundle.contains("noTrap") && bundle.getBoolean("noTrap");
			visionRange = bundle.contains("vision") ? bundle.getInt("vision") : 8;
		}
	}

	// === ITEM MODIFIERS ===
	public static class ItemModifiers implements Bundlable {
		// Quality/power
		public float weaponDamageMultiplier = 1.0f; // 0.1x to 5.0x
		public float armorDefenseMultiplier = 1.0f; // 0.1x to 5.0x
		public float wandChargeMultiplier = 1.0f; // 0.1x to 10.0x
		public float ringEffectMultiplier = 1.0f; // 0.0x to 5.0x
		public float artifactChargeMultiplier = 1.0f; // 0.1x to 5.0x

		// Drop quality
		public float enchantChance = 0.0f; // 0.0 to 1.0
		public float curseChance = 0.0f; // 0.0 to 1.0
		public int minimumItemLevel = 0; // 0 to 15
		public int maximumItemLevel = -1; // -1 = no cap

		// Consumables
		public float potionEffectMultiplier = 1.0f; // 0.1x to 5.0x
		public float scrollEffectMultiplier = 1.0f; // 0.1x to 5.0x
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
			weaponDamageMultiplier = bundle.contains("weaponDmg") ? bundle.getFloat("weaponDmg") : 1.0f;
			armorDefenseMultiplier = bundle.contains("armorDef") ? bundle.getFloat("armorDef") : 1.0f;
			wandChargeMultiplier = bundle.contains("wandCharge") ? bundle.getFloat("wandCharge") : 1.0f;
			ringEffectMultiplier = bundle.contains("ringEffect") ? bundle.getFloat("ringEffect") : 1.0f;
			artifactChargeMultiplier = bundle.contains("artifactCharge") ? bundle.getFloat("artifactCharge") : 1.0f;
			enchantChance = bundle.contains("enchantChance") ? bundle.getFloat("enchantChance") : 0.0f;
			curseChance = bundle.contains("curseChance") ? bundle.getFloat("curseChance") : 0.0f;
			minimumItemLevel = bundle.contains("minLevel") ? bundle.getInt("minLevel") : 0;
			maximumItemLevel = bundle.contains("maxLevel") ? bundle.getInt("maxLevel") : -1;
			potionEffectMultiplier = bundle.contains("potionEffect") ? bundle.getFloat("potionEffect") : 1.0f;
			scrollEffectMultiplier = bundle.contains("scrollEffect") ? bundle.getFloat("scrollEffect") : 1.0f;
			infiniteConsumables = bundle.contains("infConsume") && bundle.getBoolean("infConsume");
			infiniteWandCharges = bundle.contains("infWand") && bundle.getBoolean("infWand");
			infiniteArtifactCharges = bundle.contains("infArtifact") && bundle.getBoolean("infArtifact");
			autoIdentify = bundle.contains("autoID") && bundle.getBoolean("autoID");
			infiniteKeys = bundle.contains("infKeys") && bundle.getBoolean("infKeys");
			infiniteAnkhs = bundle.contains("infAnkh") && bundle.getBoolean("infAnkh");
		}
	}

	// === META MODIFIERS ===
	public static class MetaModifiers implements Bundlable {
		// Death/difficulty
		public PermadeathMode permadeath = PermadeathMode.NORMAL;

		// Time/turn limits
		public int turnLimit = -1; // -1 = none
		public int realTimeLimit = -1; // seconds, -1 = none
		public boolean visibleTimer = true;

		// Victory conditions
		public VictoryCondition victoryMode = VictoryCondition.NORMAL;
		public int victoryParameter = 0;

		// Chaos/random
		public boolean chaosMode = false;
		public int chaosIntensity = 1; // 1-10
		public long randomSeed = 0; // 0 = truly random

		public enum PermadeathMode {
			NORMAL, // standard death
			IRONMAN, // no revives (ankhs disabled)
			HARDCORE, // ironman + no save scumming
			ENDLESS, // infinite revives
			ONE_LIFE_WONDER // 1 HP max
		}

		public enum VictoryCondition {
			NORMAL, // defeat final boss
			SPEED_RUN, // complete in X turns
			PACIFIST, // < X kills only
			COLLECTOR, // collect X unique items
			ASCENSION_ONLY, // must complete ascension
			BOSS_RUSH // defeat all bosses
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("permadeath", (permadeath != null ? permadeath : PermadeathMode.NORMAL).name());
			bundle.put("turnLimit", turnLimit);
			bundle.put("timeLimit", realTimeLimit);
			bundle.put("visTimer", visibleTimer);
			bundle.put("victoryMode", (victoryMode != null ? victoryMode : VictoryCondition.NORMAL).name());
			bundle.put("victoryParam", victoryParameter);
			bundle.put("chaos", chaosMode);
			bundle.put("chaosInt", chaosIntensity);
			bundle.put("seed", randomSeed);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			permadeath = parseEnum(bundle, "permadeath", PermadeathMode.class, PermadeathMode.NORMAL);
			turnLimit = bundle.contains("turnLimit") ? bundle.getInt("turnLimit") : -1;
			realTimeLimit = bundle.contains("timeLimit") ? bundle.getInt("timeLimit") : -1;
			visibleTimer = !bundle.contains("visTimer") || bundle.getBoolean("visTimer");
			victoryMode = parseEnum(bundle, "victoryMode", VictoryCondition.class, VictoryCondition.NORMAL);
			victoryParameter = bundle.contains("victoryParam") ? bundle.getInt("victoryParam") : 0;
			chaosMode = bundle.contains("chaos") && bundle.getBoolean("chaos");
			chaosIntensity = bundle.contains("chaosInt") ? bundle.getInt("chaosInt") : 1;
			randomSeed = bundle.contains("seed") ? bundle.getLong("seed") : 0L;
		}
	}

	// === RANDOMIZATION MODIFIERS ===
	public static class RandomizationModifiers implements Bundlable {
		// Maximum weighted chaos points (matches sum of weights in getChaosPercentage)
		private static final int MAX_CHAOS_POINTS = 55;

		// === HERO RANDOMIZATION ===
		public boolean randomHeroClass = false;
		public boolean randomStartingGear = false;
		public boolean preserveClassIdentity = true; // Not counted as a chaos option
		public boolean randomTalentTree = false;
		public boolean randomHeroStats = false;
		public int randomHeroStatsIntensity = 1; // 1=Low, 2=Medium, 3=High

		// === DUNGEON/LEVEL RANDOMIZATION ===
		public boolean randomFloorThemes = false;
		public boolean randomEnemySpawns = false;
		public boolean randomChampionEnemies = false;
		public boolean randomBossEncounters = false;
		public boolean randomTraps = false;
		public boolean randomLevelSize = false;
		public float randomLevelSizes = 1.0f; // Legacy fixed slider field (migrated on load)
		public boolean randomEnemyTypes = false; // Legacy field, synced with randomEnemySpawns
		public boolean shuffledBosses = false; // Legacy field, synced with randomBossEncounters
		public boolean randomLevelTypes = false; // Legacy field, synced with randomFloorThemes

		// === ITEM/LOOT RANDOMIZATION ===
		public boolean randomDropTables = false;
		public boolean randomEnchantsGlyphs = false;
		public boolean shuffleConsumableEffects = false;
		public boolean randomItemEffects = false; // Legacy field, synced with shuffleConsumableEffects
		public boolean shuffleArtifacts = false;
		public boolean shuffleRings = false;
		public boolean shuffleWeaponTypes = false;
		public boolean randomShopInventory = false;

		// === MECHANICAL RANDOMIZATION ===
		public boolean randomMusicTracks = false;
		public boolean randomHunger = false;
		public float randomHungerRate = 1.0f; // Legacy fixed slider field (migrated on load; never disables hunger)
		public int randomSurpriseEvents = 0; // 0=Off, 1=Rare, 2=Moderate, 3=Frequent, 4=Constant
		public boolean lockSeed = false; // Not counted as a chaos option
		public String customSeedText = ""; // Not counted as a chaos option

		/** Exact number of user-toggleable randomization options (excludes helper flags/sub-sliders). */
		public int getTotalOptionCount() {
			return 20;
		}

		/** Count active randomization options (ignores sub-sliders and helper flags). */
		public int getActiveCount() {
			int count = 0;
			// Hero (4)
			if (randomHeroClass) count++;
			if (randomStartingGear) count++;
			if (randomTalentTree) count++;
			if (randomHeroStats) count++;
			// Dungeon (6)
			if (randomFloorThemes) count++;
			if (randomEnemySpawns) count++;
			if (randomChampionEnemies) count++;
			if (randomBossEncounters) count++;
			if (randomTraps) count++;
			if (randomLevelSize) count++;
			// Items (7)
			if (randomDropTables) count++;
			if (randomEnchantsGlyphs) count++;
			if (shuffleConsumableEffects) count++;
			if (shuffleArtifacts) count++;
			if (shuffleRings) count++;
			if (shuffleWeaponTypes) count++;
			if (randomShopInventory) count++;
			// Mechanics (3)
			if (randomMusicTracks) count++;
			if (randomHunger) count++;
			if (randomSurpriseEvents > 0) count++;
			return count;
		}

		public boolean hasAnyRandomization() {
			return getActiveCount() > 0;
		}

		/** Single source of truth for chaos percentage (0..100). */
		public int getChaosPercentage() {
			int points = 0;
			// Hero (max 12)
			if (randomHeroClass) points += 2;
			if (randomStartingGear) points += preserveClassIdentity ? 2 : 3;
			if (randomTalentTree) points += 3;
			if (randomHeroStats) {
				int clampedInt = Math.max(1, Math.min(3, randomHeroStatsIntensity));
				points += 1 + clampedInt; // 2=Low, 3=Med, 4=High
			}
			// Dungeon (max 19)
			if (randomFloorThemes) points += 1;
			if (randomEnemySpawns) points += 5;
			if (randomChampionEnemies) points += 4;
			if (randomBossEncounters) points += 4;
			if (randomTraps) points += 3;
			if (randomLevelSize) points += 2;
			// Items (max 16)
			if (randomDropTables) points += 2;
			if (randomEnchantsGlyphs) points += 1;
			if (shuffleConsumableEffects) points += 5;
			if (shuffleArtifacts) points += 2;
			if (shuffleRings) points += 2;
			if (shuffleWeaponTypes) points += 2;
			if (randomShopInventory) points += 2;
			// Mechanics (max 8)
			if (randomMusicTracks) points += 1;
			if (randomHunger) points += 3;
			int clampedEvents = Math.max(0, Math.min(4, randomSurpriseEvents));
			points += clampedEvents;

			return Math.max(0, Math.min(100, Math.round((points * 100f) / MAX_CHAOS_POINTS)));
		}

		public String getChaosTierName() {
			int pct = getChaosPercentage();
			if (pct <= 0 && !hasAnyRandomization()) return "NONE";
			if (pct < 20) return "MILD";
			if (pct < 40) return "MODERATE";
			if (pct < 65) return "WILD";
			if (pct < 90) return "EXTREME";
			return "MAXIMUM";
		}

		public int getChaosTierColor() {
			String tier = getChaosTierName();
			switch (tier) {
				case "MILD": return 0x66CC88;
				case "MODERATE": return 0xE8C84A;
				case "WILD": return 0xF08A38;
				case "EXTREME": return 0xE64A5A;
				case "MAXIMUM": return 0xC85AFF;
				default: return 0x9999AA;
			}
		}

		public String getShortSummary() {
			int active = getActiveCount();
			if (active == 0) {
				return "Vanilla (0 active)";
			}
			return "Chaos " + getChaosPercentage() + "% (" + active + " active)";
		}

		public List<String> getActiveDescriptions() {
			List<String> list = new ArrayList<>();
			if (randomHeroClass) list.add("Random Hero Class");
			if (randomStartingGear) {
				list.add(preserveClassIdentity ? "Random Starting Gear (Keep Identity)" : "Random Starting Gear (Full Anarchy)");
			}
			if (randomTalentTree) list.add("Shuffled Talent Tree");
			if (randomHeroStats) {
				String level = randomHeroStatsIntensity <= 1 ? "Low" : (randomHeroStatsIntensity == 2 ? "Med" : "High");
				list.add("Random Hero Stats (" + level + ")");
			}
			if (randomFloorThemes) list.add("Random Floor Themes");
			if (randomEnemySpawns) list.add("Random Enemy Spawns");
			if (randomChampionEnemies) list.add("Champion & Rare Variants");
			if (randomBossEncounters) list.add("Shuffled Boss Encounters");
			if (randomTraps) list.add("Random Traps & Hazards");
			if (randomLevelSize) list.add("Random Level Sizes (0.6x-1.8x/floor)");
			if (randomDropTables) list.add("Random Drop Tables");
			if (randomEnchantsGlyphs) list.add("Random Enchants & Glyphs");
			if (shuffleConsumableEffects) list.add("Shuffled Consumables (Safe Progression)");
			if (shuffleArtifacts) list.add("Shuffled Artifacts");
			if (shuffleRings) list.add("Shuffled Rings");
			if (shuffleWeaponTypes) list.add("Shuffled Weapon Types");
			if (randomShopInventory) list.add("Random Shop Inventory & Prices");
			if (randomMusicTracks) list.add("Random Looping Music Tracks");
			if (randomHunger) list.add("Random Hunger Rate (0.5x-2.5x/floor)");
			if (randomSurpriseEvents > 0) {
				String[] names = { "Off", "Rare", "Moderate", "Frequent", "Constant" };
				int idx = Math.max(0, Math.min(4, randomSurpriseEvents));
				list.add("Surprise Events (" + names[idx] + ")");
			}
			return list;
		}

		public void resetToDefaults() {
			randomHeroClass = false;
			randomStartingGear = false;
			preserveClassIdentity = true;
			randomTalentTree = false;
			randomHeroStats = false;
			randomHeroStatsIntensity = 1;

			randomFloorThemes = false;
			randomEnemySpawns = false;
			randomChampionEnemies = false;
			randomBossEncounters = false;
			randomTraps = false;
			randomLevelSize = false;
			randomLevelSizes = 1.0f;
			randomEnemyTypes = false;
			shuffledBosses = false;
			randomLevelTypes = false;

			randomDropTables = false;
			randomEnchantsGlyphs = false;
			shuffleConsumableEffects = false;
			randomItemEffects = false;
			shuffleArtifacts = false;
			shuffleRings = false;
			shuffleWeaponTypes = false;
			randomShopInventory = false;

			randomMusicTracks = false;
			randomHunger = false;
			randomHungerRate = 1.0f;
			randomSurpriseEvents = 0;
			lockSeed = false;
			customSeedText = "";
		}

		public void sanitize() {
			randomHeroStatsIntensity = Math.max(1, Math.min(3, randomHeroStatsIntensity));
			randomLevelSizes = 1.0f;
			randomHungerRate = 1.0f;
			randomSurpriseEvents = Math.max(0, Math.min(4, randomSurpriseEvents));
			if (customSeedText == null) {
				customSeedText = "";
			}
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			// Hero randomization
			bundle.put("randHero", randomHeroClass);
			bundle.put("randGear", randomStartingGear);
			bundle.put("preserveIdentity", preserveClassIdentity);
			bundle.put("randTalent", randomTalentTree);
			bundle.put("randStats", randomHeroStats);
			bundle.put("randStatsInt", randomHeroStatsIntensity);

			// Dungeon/Level randomization
			bundle.put("randFloor", randomFloorThemes);
			bundle.put("randEnemy", randomEnemySpawns);
			bundle.put("randChamp", randomChampionEnemies);
			bundle.put("randBoss", randomBossEncounters);
			bundle.put("randTraps", randomTraps);
			bundle.put("randLevelSizeOn", randomLevelSize);
			bundle.put("randLevelSize", 1.0f);
			bundle.put("randEnemyType", randomEnemyTypes);
			bundle.put("shuffleBoss", shuffledBosses);
			bundle.put("randLevel", randomLevelTypes);

			// Item/Loot randomization
			bundle.put("randDrop", randomDropTables);
			bundle.put("randEnchant", randomEnchantsGlyphs);
			bundle.put("shuffConsume", shuffleConsumableEffects);
			bundle.put("randItem", randomItemEffects);
			bundle.put("shuffArtifact", shuffleArtifacts);
			bundle.put("shuffRing", shuffleRings);
			bundle.put("shuffWeapon", shuffleWeaponTypes);
			bundle.put("randShop", randomShopInventory);

			// Mechanical randomization
			bundle.put("randMusic", randomMusicTracks);
			bundle.put("randHungerOn", randomHunger);
			bundle.put("randHunger", 1.0f);
			bundle.put("randSurprise", randomSurpriseEvents);
			bundle.put("lockSeed", lockSeed);
			bundle.put("customSeedText", customSeedText != null ? customSeedText : "");
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			// Hero randomization
			randomHeroClass = bundle.contains("randHero") && bundle.getBoolean("randHero");
			randomStartingGear = bundle.contains("randGear") && bundle.getBoolean("randGear");
			preserveClassIdentity = !bundle.contains("preserveIdentity") || bundle.getBoolean("preserveIdentity");
			randomTalentTree = bundle.contains("randTalent") && bundle.getBoolean("randTalent");
			randomHeroStats = bundle.contains("randStats") && bundle.getBoolean("randStats");
			if (bundle.contains("randStatsInt")) {
				int val = bundle.getInt("randStatsInt");
				// Migrate legacy 0-indexed values (0=Low,1=Med,2=High) safely to 1..3
				randomHeroStatsIntensity = (val <= 0) ? 1 : Math.min(3, val);
			} else {
				randomHeroStatsIntensity = 1;
			}

			// Dungeon/Level randomization
			randomFloorThemes = bundle.contains("randFloor") && bundle.getBoolean("randFloor");
			randomEnemySpawns = bundle.contains("randEnemy") && bundle.getBoolean("randEnemy");
			randomChampionEnemies = bundle.contains("randChamp") && bundle.getBoolean("randChamp");
			randomBossEncounters = bundle.contains("randBoss") && bundle.getBoolean("randBoss");
			randomTraps = bundle.contains("randTraps") && bundle.getBoolean("randTraps");
			if (bundle.contains("randLevelSizeOn")) {
				randomLevelSize = bundle.getBoolean("randLevelSizeOn");
			} else if (bundle.contains("randLevelSize")) {
				float legacySize = bundle.getFloat("randLevelSize");
				randomLevelSize = !Float.isNaN(legacySize) && !Float.isInfinite(legacySize)
						&& Math.abs(legacySize - 1.0f) > 0.05f;
			} else {
				randomLevelSize = false;
			}
			randomLevelSizes = 1.0f;

			randomEnemyTypes = bundle.contains("randEnemyType") && bundle.getBoolean("randEnemyType");
			shuffledBosses = bundle.contains("shuffleBoss") && bundle.getBoolean("shuffleBoss");
			randomLevelTypes = bundle.contains("randLevel") && bundle.getBoolean("randLevel");

			// Sync legacy flags into canonical fields when legacy keys are true
			if (randomEnemyTypes) randomEnemySpawns = true;
			if (shuffledBosses) randomBossEncounters = true;
			if (randomLevelTypes) randomFloorThemes = true;

			// Item/Loot randomization
			randomDropTables = bundle.contains("randDrop") && bundle.getBoolean("randDrop");
			randomEnchantsGlyphs = bundle.contains("randEnchant") && bundle.getBoolean("randEnchant");
			shuffleConsumableEffects = bundle.contains("shuffConsume") && bundle.getBoolean("shuffConsume");
			randomItemEffects = bundle.contains("randItem") && bundle.getBoolean("randItem");
			if (randomItemEffects) shuffleConsumableEffects = true;

			// Pool randomization
			shuffleArtifacts = bundle.contains("shuffArtifact") && bundle.getBoolean("shuffArtifact");
			shuffleRings = bundle.contains("shuffRing") && bundle.getBoolean("shuffRing");
			shuffleWeaponTypes = bundle.contains("shuffWeapon") && bundle.getBoolean("shuffWeapon");
			randomShopInventory = bundle.contains("randShop") && bundle.getBoolean("randShop");

			// Mechanical randomization
			randomMusicTracks = bundle.contains("randMusic") && bundle.getBoolean("randMusic");
			if (bundle.contains("randHungerOn")) {
				randomHunger = bundle.getBoolean("randHungerOn");
			} else if (bundle.contains("randHunger")) {
				float legacyHunger = bundle.getFloat("randHunger");
				// Migrate non-default legacy rates to random toggle; legacy 0.0x safely resets to normal 1.0x
				randomHunger = !Float.isNaN(legacyHunger) && !Float.isInfinite(legacyHunger)
						&& legacyHunger > 0.05f && Math.abs(legacyHunger - 1.0f) > 0.05f;
			} else {
				randomHunger = false;
			}
			randomHungerRate = 1.0f;
			randomSurpriseEvents = bundle.contains("randSurprise") ? bundle.getInt("randSurprise") : 0;
			lockSeed = bundle.contains("lockSeed") && bundle.getBoolean("lockSeed");
			customSeedText = bundle.contains("customSeedText") ? bundle.getString("customSeedText") : "";

			sanitize();
		}
	}

	// === VALIDATION & UTILITY ===

	/**
	 * Validates config to prevent absurd/exploitable combinations.
	 *
	 * @return true if config is valid, false if contradictory/exploitable
	 */
	public boolean validate() {
		if (hero == null) hero = new HeroModifiers();
		if (combat == null) combat = new CombatModifiers();
		if (resources == null) resources = new ResourceModifiers();
		if (environment == null) environment = new EnvironmentModifiers();
		if (items == null) items = new ItemModifiers();
		if (meta == null) meta = new MetaModifiers();
		if (randomization == null) randomization = new RandomizationModifiers();

		randomization.sanitize();

		// ===== INSTANT DISQUALIFICATION EXPLOITS =====
		if (hero.invulnerable) {
			return false;
		}
		if (items.infiniteConsumables) {
			return false;
		}
		if (items.infiniteAnkhs) {
			return false;
		}

		// ===== MAJOR EXPLOIT COMBINATIONS =====
		if (items.infiniteWandCharges && items.wandChargeMultiplier > 2.0f) {
			return false;
		}
		if (items.infiniteArtifactCharges && items.artifactChargeMultiplier > 2.0f) {
			return false;
		}
		if (items.infiniteKeys && resources.itemDropRateMultiplier > 2.0f) {
			return false;
		}

		// ===== DEFENSE BYPASS EXPLOITS =====
		if (hero.noFallDamage && hero.noTrapDamage) {
			return false;
		}
		if (hero.seeAll && hero.visionRange >= 15) {
			return false;
		}
		if (resources.itemDropRateMultiplier > 5.0f && items.autoIdentify) {
			return false;
		}
		if (hero.startingGold > 1000 && hero.infiniteHunger && hero.healthMultiplier > 3.0f) {
			return false;
		}
		if (hero.unlockAllSubclasses && hero.unlockAllArmorAbilities && hero.bonusTalentPoints > 10) {
			return false;
		}

		// ===== MULTIPLIER RANGE CLAMPING =====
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

	/** Creates a deep copy of this config for immutable per-run snapshots. */
	public CustomRunConfig snapshot() {
		Bundle bundle = new Bundle();
		this.storeInBundle(bundle);

		CustomRunConfig copy = new CustomRunConfig();
		copy.restoreFromBundle(bundle);
		return copy;
	}

	/** Generates a hash of this config for comparison/leaderboard filtering. */
	public String generateConfigHash() {
		Bundle bundle = new Bundle();
		this.storeInBundle(bundle);
		return Integer.toHexString(bundle.toString().hashCode());
	}

	// === JSON & SHARE CODE ===

	public String toJson() {
		if (randomization != null) {
			randomization.sanitize();
		}
		return GSON.toJson(this);
	}

	public static CustomRunConfig fromJson(String json) {
		if (json == null || json.trim().isEmpty()) {
			return null;
		}
		try {
			CustomRunConfig cfg = GSON.fromJson(json, CustomRunConfig.class);
			if (cfg == null) {
				return null;
			}
			if (cfg.combat == null) cfg.combat = new CombatModifiers();
			if (cfg.resources == null) cfg.resources = new ResourceModifiers();
			if (cfg.environment == null) cfg.environment = new EnvironmentModifiers();
			if (cfg.hero == null) cfg.hero = new HeroModifiers();
			if (cfg.items == null) cfg.items = new ItemModifiers();
			if (cfg.meta == null) cfg.meta = new MetaModifiers();
			if (cfg.randomization == null) cfg.randomization = new RandomizationModifiers();
			// Migrate legacy JSON drafts that only stored fixed sliders (randomLevelSizes / randomHungerRate)
			if (!json.contains("\"randomLevelSize\"")) {
				float legacySize = cfg.randomization.randomLevelSizes;
				if (!Float.isNaN(legacySize) && !Float.isInfinite(legacySize)
						&& Math.abs(legacySize - 1.0f) > 0.05f) {
					cfg.randomization.randomLevelSize = true;
				}
			}
			if (!json.contains("\"randomHunger\"")) {
				float legacyHunger = cfg.randomization.randomHungerRate;
				if (!Float.isNaN(legacyHunger) && !Float.isInfinite(legacyHunger)
						&& legacyHunger > 0.05f && Math.abs(legacyHunger - 1.0f) > 0.05f) {
					cfg.randomization.randomHunger = true;
				}
			}
			cfg.randomization.sanitize();
			return cfg;
		} catch (Exception e) {
			return null;
		}
	}

	/** Encode RandomizationModifiers + optional seed into a compact "RND1:" share code. */
	public String toShareCode() {
		RandomizationModifiers r = randomization != null ? randomization : new RandomizationModifiers();
		r.sanitize();
		int flags = 0;
		if (r.randomHeroClass) flags |= 1 << 0;
		if (r.randomStartingGear) flags |= 1 << 1;
		if (r.preserveClassIdentity) flags |= 1 << 2;
		if (r.randomTalentTree) flags |= 1 << 3;
		if (r.randomHeroStats) flags |= 1 << 4;
		if (r.randomFloorThemes) flags |= 1 << 5;
		if (r.randomEnemySpawns) flags |= 1 << 6;
		if (r.randomChampionEnemies) flags |= 1 << 7;
		if (r.randomBossEncounters) flags |= 1 << 8;
		if (r.randomTraps) flags |= 1 << 9;
		if (r.randomDropTables) flags |= 1 << 10;
		if (r.randomEnchantsGlyphs) flags |= 1 << 11;
		if (r.shuffleConsumableEffects) flags |= 1 << 12;
		if (r.shuffleArtifacts) flags |= 1 << 13;
		if (r.shuffleRings) flags |= 1 << 14;
		if (r.shuffleWeaponTypes) flags |= 1 << 15;
		if (r.randomShopInventory) flags |= 1 << 16;
		if (r.randomMusicTracks) flags |= 1 << 17;
		if (r.lockSeed) flags |= 1 << 18;
		if (r.randomLevelSize) flags |= 1 << 19;
		if (r.randomHunger) flags |= 1 << 20;

		int levelSizeTenths = 10;
		int hungerTenths = 10;
		String seedPart = (r.customSeedText != null && !r.customSeedText.isEmpty())
				? r.customSeedText.replace("|", "")
				: (configSeed != 0 ? Long.toHexString(configSeed) : "");

		String payload = String.format(Locale.US, "%x|%d|%d|%d|%d|%s",
				flags,
				r.randomHeroStatsIntensity,
				levelSizeTenths,
				hungerTenths,
				r.randomSurpriseEvents,
				seedPart);
		return SHARE_PREFIX + Base64Coder.encodeString(payload);
	}

	/** Decode a "RND1:" share code back into a CustomRunConfig, or return null if invalid. */
	public static CustomRunConfig fromShareCode(String code) {
		if (code == null) {
			return null;
		}
		String trimmed = code.trim();
		if (!trimmed.startsWith(SHARE_PREFIX)) {
			return null;
		}
		try {
			String decoded = Base64Coder.decodeString(trimmed.substring(SHARE_PREFIX.length()));
			String[] parts = decoded.split("\\|", -1);
			if (parts.length < 5) {
				return null;
			}
			int flags = Integer.parseUnsignedInt(parts[0], 16);
			int intensity = Integer.parseInt(parts[1]);
			int levelSizeTenths = Integer.parseInt(parts[2]);
			int hungerTenths = Integer.parseInt(parts[3]);
			int surpriseEvents = Integer.parseInt(parts[4]);
			String seedPart = parts.length >= 6 ? parts[5].trim() : "";

			CustomRunConfig cfg = new CustomRunConfig();
			cfg.isCustomRun = true;
			cfg.isRandomizerRun = true;
			RandomizationModifiers r = cfg.randomization;

			r.randomHeroClass = (flags & (1 << 0)) != 0;
			r.randomStartingGear = (flags & (1 << 1)) != 0;
			r.preserveClassIdentity = (flags & (1 << 2)) != 0;
			r.randomTalentTree = (flags & (1 << 3)) != 0;
			r.randomHeroStats = (flags & (1 << 4)) != 0;
			r.randomFloorThemes = (flags & (1 << 5)) != 0;
			r.randomEnemySpawns = (flags & (1 << 6)) != 0;
			r.randomChampionEnemies = (flags & (1 << 7)) != 0;
			r.randomBossEncounters = (flags & (1 << 8)) != 0;
			r.randomTraps = (flags & (1 << 9)) != 0;
			r.randomDropTables = (flags & (1 << 10)) != 0;
			r.randomEnchantsGlyphs = (flags & (1 << 11)) != 0;
			r.shuffleConsumableEffects = (flags & (1 << 12)) != 0;
			r.shuffleArtifacts = (flags & (1 << 13)) != 0;
			r.shuffleRings = (flags & (1 << 14)) != 0;
			r.shuffleWeaponTypes = (flags & (1 << 15)) != 0;
			r.randomShopInventory = (flags & (1 << 16)) != 0;
			r.randomMusicTracks = (flags & (1 << 17)) != 0;
			r.lockSeed = (flags & (1 << 18)) != 0;
			r.randomLevelSize = (flags & (1 << 19)) != 0 || (levelSizeTenths != 10);
			r.randomHunger = (flags & (1 << 20)) != 0 || (hungerTenths > 0 && hungerTenths != 10);

			r.randomHeroStatsIntensity = intensity;
			r.randomLevelSizes = 1.0f;
			r.randomHungerRate = 1.0f;
			r.randomSurpriseEvents = surpriseEvents;
			r.customSeedText = seedPart;
			r.sanitize();
			return cfg;
		} catch (Exception e) {
			return null;
		}
	}

	// === BUNDLING ===

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put("isCustom", isCustomRun);
		bundle.put("is_randomizer_run", isRandomizerRun);
		bundle.put("is_daily_chaos_preset", isDailyChaosPreset);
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
		isCustomRun = bundle.contains("isCustom") && bundle.getBoolean("isCustom");
		isRandomizerRun = bundle.contains("is_randomizer_run") && bundle.getBoolean("is_randomizer_run");
		isDailyChaosPreset = bundle.contains("is_daily_chaos_preset") && bundle.getBoolean("is_daily_chaos_preset");
		configSeed = bundle.contains("seed") ? bundle.getLong("seed") : 0L;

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

	public static CustomRunConfig createRandomizerPreset(String presetId) {
		CustomRunConfig config = new CustomRunConfig();
		config.isCustomRun = true;
		config.isRandomizerRun = true;
		RandomizationModifiers r = config.randomization;
		r.resetToDefaults();

		if (presetId == null) {
			return config;
		}

		switch (presetId.toUpperCase(Locale.US)) {
			case "VANILLA":
				break;

			case "GENTLE":
				r.randomFloorThemes = true;
				r.randomMusicTracks = true;
				r.randomEnchantsGlyphs = true;
				r.shuffleRings = true;
				r.shuffleArtifacts = true;
				r.randomSurpriseEvents = 1;
				break;

			case "BALANCED":
				r.randomStartingGear = true;
				r.preserveClassIdentity = true;
				r.randomFloorThemes = true;
				r.randomEnemySpawns = true;
				r.randomDropTables = true;
				r.randomEnchantsGlyphs = true;
				r.shuffleArtifacts = true;
				r.shuffleRings = true;
				r.shuffleWeaponTypes = true;
				r.randomShopInventory = true;
				r.randomMusicTracks = true;
				r.randomSurpriseEvents = 1;
				break;

			case "ROGUE_PURE":
				r.randomHeroClass = true;
				r.randomStartingGear = true;
				r.preserveClassIdentity = false;
				r.randomTalentTree = true;
				r.randomDropTables = true;
				r.shuffleConsumableEffects = true;
				r.shuffleWeaponTypes = true;
				r.randomTraps = true;
				r.randomLevelSize = true;
				break;

			case "BOSS_RUSH":
				r.randomEnemySpawns = true;
				r.randomChampionEnemies = true;
				r.randomBossEncounters = true;
				r.randomTraps = true;
				r.randomFloorThemes = true;
				r.randomMusicTracks = true;
				r.randomLevelSize = true;
				r.randomShopInventory = true;
				r.randomSurpriseEvents = 2;
				break;

			case "GLASS_ANARCHY":
				r.randomHeroClass = true;
				r.randomStartingGear = true;
				r.preserveClassIdentity = false;
				r.randomHeroStats = true;
				r.randomHeroStatsIntensity = 3;
				r.randomChampionEnemies = true;
				r.randomEnchantsGlyphs = true;
				r.shuffleConsumableEffects = true;
				r.randomHunger = true;
				r.randomSurpriseEvents = 3;
				break;

			case "DAILY_CHAOS": {
				config.isDailyChaosPreset = true;
				Calendar cal = Calendar.getInstance();
				String dateKey = String.format(Locale.US, "DAY-%04d%02d%02d",
						cal.get(Calendar.YEAR),
						cal.get(Calendar.MONTH) + 1,
						cal.get(Calendar.DAY_OF_MONTH));
				r.randomHeroClass = true;
				r.randomStartingGear = true;
				r.preserveClassIdentity = true;
				r.randomTalentTree = true;
				r.randomFloorThemes = true;
				r.randomEnemySpawns = true;
				r.randomChampionEnemies = true;
				r.randomBossEncounters = true;
				r.randomDropTables = true;
				r.randomShopInventory = true;
				r.randomMusicTracks = true;
				r.randomSurpriseEvents = 2;
				r.lockSeed = true;
				r.customSeedText = dateKey;
				break;
			}

			case "MAXIMUM":
				r.randomHeroClass = true;
				r.randomStartingGear = true;
				r.preserveClassIdentity = false;
				r.randomTalentTree = true;
				r.randomHeroStats = true;
				r.randomHeroStatsIntensity = 3;
				r.randomFloorThemes = true;
				r.randomEnemySpawns = true;
				r.randomChampionEnemies = true;
				r.randomBossEncounters = true;
				r.randomTraps = true;
				r.randomLevelSize = true;
				r.randomDropTables = true;
				r.randomEnchantsGlyphs = true;
				r.shuffleConsumableEffects = true;
				r.shuffleArtifacts = true;
				r.shuffleRings = true;
				r.shuffleWeaponTypes = true;
				r.randomShopInventory = true;
				r.randomMusicTracks = true;
				r.randomHunger = true;
				r.randomSurpriseEvents = 4;
				break;
		}

		r.sanitize();
		return config;
	}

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
				config.randomization.randomEnemySpawns = true;
				break;
		}

		return config;
	}
}
