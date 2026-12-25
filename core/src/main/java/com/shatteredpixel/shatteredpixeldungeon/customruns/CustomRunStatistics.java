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
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;

/**
 * Statistics tracking for custom, randomizer, and modded runs.
 * Separate from base Statistics.java to avoid contamination.
 */
public class CustomRunStatistics implements Bundlable {

	// Basic progress stats
	public int deepestFloor = 0;
	public int enemiesSlain = 0;
	public int bossesDefeated = 0;
	public int goldCollected = 0;
	public int finalGold = 0;
	public int itemsCollected = 0;
	public int upgradesUsed = 0;
	public float duration = 0; // in seconds
	public int turnsTaken = 0;

	public boolean gameWon = false;
	public boolean ascended = false;
	public boolean resultRecorded = false;
	public boolean lifetimeRecorded = false;

	// Combat stats
	public int damageTaken = 0;
	public int damageDealt = 0;
	public int healthHealed = 0;
	public int attacksMade = 0;
	public int attacksReceived = 0;

	// Consumables and items
	public int consumablesUsed = 0;
	public int potionsUsed = 0;
	public int scrollsUsed = 0;
	public int wandsUsed = 0;
	public int foodEaten = 0;

	// Exploration
	public int trapsTriggered = 0;
	public int secretsFound = 0;
	public int chestsOpened = 0;
	public int doorsOpened = 0;
	public int roomsExplored = 0;
	public boolean vaultReached = false;
	public int shopItemsBought = 0;

	// Deaths and saves
	public int deathsCount = 0;
	public int ankhsUsed = 0;
	public int timesRevived = 0;

	// Achievement tracking (for special run achievements)
	public boolean noMobsKilled = true; // pacifist check
	public boolean noDamageTaken = true; // flawless check
	public boolean noUpgradesUsed = true; // challenge check
	public boolean noConsumablesUsed = true; // hardcore check
	public boolean noGoldSpent = true; // minimalist check

	// Special achievement counters
	public int consecutiveTurnsWithoutDamage = 0;
	public int maxConsecutiveTurnsWithoutDamage = 0;
	public int turnsWithoutDamage = 0;
	public int maxTurnsWithoutDamage = 0;
	public int mobsKilledWithTraps = 0;
	public int mobsKilledWithEnvironment = 0;

	// === NEW ACHIEVEMENT TRACKING FIELDS ===

	// Global counters (cumulative across all runs - synced from persistent storage)
	public int totalCustomRuns = 0; // For CUSTOM_VETERAN, CUSTOM_MASTER
	public int totalRandomizedRuns = 0; // For CHAOS_VETERAN
	public int totalModdedRuns = 0; // Modded run count
	public int totalSecretsFound = 0; // For SECRET_SEEKER (cumulative)
	public boolean allClassesWon = false; // For ALL_CLASSES_CUSTOM

	// Mode & hero metadata
	public int activeChallengesCount = 0; // For CHALLENGE_CONQUEROR
	public int activeCustomizerCount = 0; // For MODIFIER_NOVICE/ADEPT/MASTER
	public int heroClassOrdinal = -1; // For CLERIC_VICTORY & ALL_CLASSES_CUSTOM
	public boolean isDailyChaos = false; // For DAILY_CHAOS_WIN

	// Randomization tracking
	public int chaosLevel = 0; // 0=none, 1=mild, 2=moderate, 3=wild, 4=maximum
	public int chaosPercentage = 0; // 0..100 from RandomizationModifiers
	public boolean usedRandomHero = false; // For RANDOM_HERO_WIN
	public int surpriseEventsSurvived = 0; // For SURPRISE_SURVIVOR

	// Mod tracking
	public int modsEverInstalled = 0; // For FIRST_MOD
	public int modsCurrentlyInstalled = 0; // For MOD_COLLECTOR, MOD_ENTHUSIAST
	public int modsCreated = 0; // For MOD_CREATOR
	public int modsPublished = 0; // For MOD_PUBLISHER (legacy alias)
	public int modsExported = 0; // For MOD_PUBLISHER
	public int modsActiveThisRun = 0; // For MODDED_VICTORY

	// Combat challenge tracking
	public int directKills = 0; // Kills by hero attack/spell/wand (for PACIFIST)
	public int championsSlain = 0; // For CHAMPION_SLAYER
	public int fastestBossKill = Integer.MAX_VALUE; // Turns to kill boss (for EXECUTIONER)
	public int currentBossStartTurn = -1;
	public boolean inBossFight = false;
	public int floorsFullyExplored = 0; // For EXPLORER

	// Endurance tracking
	public int comebacksFromLowHealth = 0; // For COMEBACK
	public int nearDeathExperiences = 0; // For SURVIVOR
	public boolean wasBelowTenPercentHp = false;
	public boolean ankhUsed = false; // For UNDYING

	// Achievements unlocked during this run (IDs)
	public ArrayList<String> newlyUnlockedAchievementIds = new ArrayList<>();

	// Floor-by-floor tracking
	public SparseArray<FloorStats> floorStats = new SparseArray<>();

	// Achievement tracking
	public AchievementUnlock achievements = new AchievementUnlock();

	public static class FloorStats implements Bundlable {
		public int mobsKilled = 0;
		public int damageTaken = 0;
		public int turnsTaken = 0;
		public float explorationPercent = 0.0f;
		public int goldCollected = 0;
		public int itemsFound = 0;

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put("mobs", mobsKilled);
			bundle.put("damage", damageTaken);
			bundle.put("turns", turnsTaken);
			bundle.put("explored", explorationPercent);
			bundle.put("gold", goldCollected);
			bundle.put("items", itemsFound);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			mobsKilled = bundle.getInt("mobs");
			damageTaken = bundle.getInt("damage");
			turnsTaken = bundle.contains("turns") ? bundle.getInt("turns") : 0;
			explorationPercent = bundle.getFloat("explored");
			goldCollected = bundle.contains("gold") ? bundle.getInt("gold") : 0;
			itemsFound = bundle.getInt("items");
		}
	}

	// === UTILITY METHODS ===

	/**
	 * Reset all stats at run start
	 */
	public void reset() {
		deepestFloor = 0;
		enemiesSlain = 0;
		bossesDefeated = 0;
		goldCollected = 0;
		finalGold = 0;
		itemsCollected = 0;
		upgradesUsed = 0;
		duration = 0;
		turnsTaken = 0;
		gameWon = false;
		ascended = false;
		resultRecorded = false;
		lifetimeRecorded = false;

		damageTaken = 0;
		damageDealt = 0;
		healthHealed = 0;
		attacksMade = 0;
		attacksReceived = 0;

		consumablesUsed = 0;
		potionsUsed = 0;
		scrollsUsed = 0;
		wandsUsed = 0;
		foodEaten = 0;

		trapsTriggered = 0;
		secretsFound = 0;
		chestsOpened = 0;
		doorsOpened = 0;
		roomsExplored = 0;
		vaultReached = false;
		shopItemsBought = 0;

		deathsCount = 0;
		ankhsUsed = 0;
		timesRevived = 0;

		noMobsKilled = true;
		noDamageTaken = true;
		noUpgradesUsed = true;
		noConsumablesUsed = true;
		noGoldSpent = true;

		consecutiveTurnsWithoutDamage = 0;
		maxConsecutiveTurnsWithoutDamage = 0;
		turnsWithoutDamage = 0;
		maxTurnsWithoutDamage = 0;
		mobsKilledWithTraps = 0;
		mobsKilledWithEnvironment = 0;

		totalCustomRuns = 0;
		totalRandomizedRuns = 0;
		totalModdedRuns = 0;
		totalSecretsFound = 0;
		allClassesWon = false;

		activeChallengesCount = 0;
		activeCustomizerCount = 0;
		heroClassOrdinal = -1;
		isDailyChaos = false;

		chaosLevel = 0;
		chaosPercentage = 0;
		usedRandomHero = false;
		surpriseEventsSurvived = 0;

		modsEverInstalled = 0;
		modsCurrentlyInstalled = 0;
		modsCreated = 0;
		modsPublished = 0;
		modsExported = 0;
		modsActiveThisRun = 0;

		directKills = 0;
		championsSlain = 0;
		fastestBossKill = Integer.MAX_VALUE;
		currentBossStartTurn = -1;
		inBossFight = false;
		floorsFullyExplored = 0;

		comebacksFromLowHealth = 0;
		nearDeathExperiences = 0;
		wasBelowTenPercentHp = false;
		ankhUsed = false;

		newlyUnlockedAchievementIds.clear();
		floorStats.clear();

		// Reset achievements for new run
		achievements = new AchievementUnlock();
		achievements.resetForNewRun();
	}

	/**
	 * Called when hero takes actual damage (post-reduction, excluding invulnerability).
	 */
	public void onDamageTaken(int damage) {
		if (damage <= 0) {
			return;
		}
		damageTaken += damage;
		attacksReceived++;
		noDamageTaken = false;
		consecutiveTurnsWithoutDamage = 0;
		turnsWithoutDamage = 0;

		// Update floor stats
		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.damageTaken += damage;
		}
	}

	/**
	 * Called when hero deals damage (melee, wand, thrown, spell, or hero buff).
	 */
	public void onDamageDealt(int damage) {
		if (damage <= 0) {
			return;
		}
		damageDealt += damage;
		attacksMade++;
	}

	/**
	 * Called when a mob dies (legacy no-arg overload assumes direct hero kill).
	 */
	public void onMobKilled() {
		onMobKilled(true, false, false);
	}

	/**
	 * Called when a mob dies.
	 * @param directByHero true if killed directly by hero (attack, wand, missile, spell)
	 * @param isBoss true if the mob is a boss (automatically records boss defeat)
	 * @param isChampion true if the mob had a champion modifier
	 */
	public void onMobKilled(boolean directByHero, boolean isBoss, boolean isChampion) {
		enemiesSlain++;

		if (directByHero) {
			directKills++;
			noMobsKilled = false;
		}

		if (isChampion) {
			championsSlain++;
		}

		if (isBoss) {
			onBossDefeated();
		}

		// Update floor stats
		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.mobsKilled++;
		}
	}

	/**
	 * Called when a boss fight starts (records starting turn for EXECUTIONER).
	 */
	public void onBossFightStarted() {
		if (!inBossFight) {
			inBossFight = true;
			currentBossStartTurn = turnsTaken;
		}
	}

	/**
	 * Called when a boss is defeated. Calculates duration turns if boss fight was started.
	 */
	public void onBossDefeated() {
		bossesDefeated++;
		if (inBossFight && currentBossStartTurn >= 0) {
			int fightTurns = Math.max(1, turnsTaken - currentBossStartTurn);
			fastestBossKill = Math.min(fastestBossKill, fightTurns);
		}
		inBossFight = false;
		currentBossStartTurn = -1;
	}

	/**
	 * Called when gold is collected
	 */
	public void onGoldCollected(int amount) {
		if (amount <= 0) {
			return;
		}
		goldCollected += amount;

		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.goldCollected += amount;
		}
	}

	/**
	 * Called when gold is spent (e.g., purchasing from a shop).
	 */
	public void onGoldSpent(int amount) {
		if (amount > 0) {
			noGoldSpent = false;
		}
	}

	/**
	 * Called when an item is purchased from a shop.
	 */
	public void onShopItemBought() {
		shopItemsBought++;
	}

	/**
	 * Called when an item is collected
	 */
	public void onItemCollected() {
		itemsCollected++;

		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.itemsFound++;
		}
	}

	/**
	 * Called when a consumable of unspecified type is used.
	 */
	public void onConsumableUsed() {
		onConsumableUsed("other");
	}

	/**
	 * Called when a consumable is used by string type ("potion", "scroll", "food", "wand", "other").
	 */
	public void onConsumableUsed(String type) {
		consumablesUsed++;
		noConsumablesUsed = false;

		if (type == null) {
			return;
		}
		String lower = type.toLowerCase(java.util.Locale.US);
		switch (lower) {
			case "potion":
				potionsUsed++;
				break;
			case "scroll":
				scrollsUsed++;
				break;
			case "wand":
				wandsUsed++;
				break;
			case "food":
				foodEaten++;
				break;
			default:
				break;
		}
	}

	/**
	 * Called when a consumable is used (typed enum overload kept for compatibility).
	 */
	public void onConsumableUsed(ConsumableType type) {
		if (type == null) {
			onConsumableUsed("other");
			return;
		}
		onConsumableUsed(type.name());
	}

	public enum ConsumableType {
		POTION, SCROLL, WAND, FOOD
	}

	/**
	 * Called when an item is upgraded (ScrollOfUpgrade, MagicalInfusion, etc.).
	 */
	public void onUpgradeUsed() {
		upgradesUsed++;
		noUpgradesUsed = false;
	}

	/**
	 * Called when a chest is opened.
	 */
	public void onChestOpened() {
		chestsOpened++;
	}

	/**
	 * Called when a secret tile/door/trap is discovered.
	 */
	public void onSecretFound() {
		secretsFound++;
	}

	/**
	 * Called when a floor is completely explored.
	 */
	public void onFloorFullyExplored() {
		floorsFullyExplored++;
	}

	/**
	 * Called when an Ankh resurrects the hero (blessed or unblessed).
	 */
	public void onAnkhUsed() {
		ankhUsed = true;
		ankhsUsed++;
		timesRevived++;
	}

	/**
	 * Called whenever hero HP changes (after damage or healing) to track COMEBACK and SURVIVOR.
	 */
	public void onHeroHpChanged(int hp, int ht) {
		if (ht <= 0) {
			return;
		}
		float ratio = (float) hp / ht;
		if (hp > 0 && ratio < 0.10f) {
			if (!wasBelowTenPercentHp) {
				wasBelowTenPercentHp = true;
				nearDeathExperiences++;
			}
		} else if (hp >= ht && wasBelowTenPercentHp) {
			comebacksFromLowHealth++;
			wasBelowTenPercentHp = false;
		}
	}

	/**
	 * Called when the hero enters the Vault quest branch.
	 */
	public void onVaultEntered() {
		vaultReached = true;
	}

	/**
	 * Called each turn
	 */
	public void onTurnTaken() {
		turnsTaken++;
		consecutiveTurnsWithoutDamage++;
		turnsWithoutDamage = consecutiveTurnsWithoutDamage;
		maxConsecutiveTurnsWithoutDamage = Math.max(
				maxConsecutiveTurnsWithoutDamage,
				consecutiveTurnsWithoutDamage);
		maxTurnsWithoutDamage = maxConsecutiveTurnsWithoutDamage;

		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.turnsTaken++;
		}
	}

	/**
	 * Called when entering a new floor
	 */
	public void onFloorChanged(int newDepth) {
		deepestFloor = Math.max(deepestFloor, newDepth);

		// Initialize floor stats if not present
		if (floorStats.get(newDepth) == null) {
			floorStats.put(newDepth, new FloorStats());
		}
	}

	/**
	 * Get current floor stats keyed by Dungeon.depth (falls back to deepestFloor in headless tests).
	 */
	private FloorStats getCurrentFloorStats() {
		int depth = deepestFloor;
		try {
			if (Dungeon.depth > 0) {
				depth = Dungeon.depth;
			}
		} catch (Throwable ignored) {
		}
		if (floorStats.get(depth) == null) {
			floorStats.put(depth, new FloorStats());
		}
		return floorStats.get(depth);
	}

	/**
	 * Check if run qualifies as speed run under X turns
	 */
	public boolean speedRunUnderXTurns(int threshold) {
		return gameWon && turnsTaken > 0 && turnsTaken < threshold;
	}

	/**
	 * Check if run qualifies as pacifist (no kills or very few)
	 */
	public boolean isPacifist(int maxKills) {
		return gameWon && enemiesSlain <= maxKills;
	}

	/**
	 * Check if run qualifies as flawless (no damage or minimal)
	 */
	public boolean isFlawless(int maxDamage) {
		return gameWon && damageTaken <= maxDamage;
	}

	/**
	 * Get formatted duration string
	 */
	public String getFormattedDuration() {
		int hours = (int) (duration / 3600);
		int minutes = (int) ((duration % 3600) / 60);
		int seconds = (int) (duration % 60);

		if (hours > 0) {
			return String.format("%dh %dm %ds", hours, minutes, seconds);
		} else if (minutes > 0) {
			return String.format("%dm %ds", minutes, seconds);
		} else {
			return String.format("%ds", seconds);
		}
	}

	// === BUNDLING ===

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put("deepest", deepestFloor);
		bundle.put("slain", enemiesSlain);
		bundle.put("bosses", bossesDefeated);
		bundle.put("gold", goldCollected);
		bundle.put("finalGold", finalGold);
		bundle.put("items", itemsCollected);
		bundle.put("upgrades", upgradesUsed);
		bundle.put("duration", duration);
		bundle.put("turns", turnsTaken);
		bundle.put("won", gameWon);
		bundle.put("ascended", ascended);
		bundle.put("resultRecorded", resultRecorded);
		bundle.put("lifetimeRecorded", lifetimeRecorded);

		bundle.put("dmgTaken", damageTaken);
		bundle.put("dmgDealt", damageDealt);
		bundle.put("healed", healthHealed);
		bundle.put("atksMade", attacksMade);
		bundle.put("atksRecv", attacksReceived);

		bundle.put("consumables", consumablesUsed);
		bundle.put("potions", potionsUsed);
		bundle.put("scrolls", scrollsUsed);
		bundle.put("wands", wandsUsed);
		bundle.put("food", foodEaten);

		bundle.put("traps", trapsTriggered);
		bundle.put("secrets", secretsFound);
		bundle.put("chests", chestsOpened);
		bundle.put("doors", doorsOpened);
		bundle.put("rooms", roomsExplored);
		bundle.put("vaultReached", vaultReached);
		bundle.put("shopItemsBought", shopItemsBought);

		bundle.put("deaths", deathsCount);
		bundle.put("ankhs", ankhsUsed);
		bundle.put("revived", timesRevived);

		bundle.put("noMobs", noMobsKilled);
		bundle.put("noDmg", noDamageTaken);
		bundle.put("noUpg", noUpgradesUsed);
		bundle.put("noConsume", noConsumablesUsed);
		bundle.put("noGold", noGoldSpent);

		bundle.put("conseqNoDmg", consecutiveTurnsWithoutDamage);
		bundle.put("maxConseqNoDmg", maxConsecutiveTurnsWithoutDamage);
		bundle.put("turnsWithoutDamage", turnsWithoutDamage);
		bundle.put("maxTurnsWithoutDamage", maxTurnsWithoutDamage);
		bundle.put("trapKills", mobsKilledWithTraps);
		bundle.put("envKills", mobsKilledWithEnvironment);

		// Global/lifetime snapshot fields
		bundle.put("totalCustomRuns", totalCustomRuns);
		bundle.put("totalRandomizedRuns", totalRandomizedRuns);
		bundle.put("totalModdedRuns", totalModdedRuns);
		bundle.put("totalSecretsFound", totalSecretsFound);
		bundle.put("allClassesWon", allClassesWon);

		// Mode & hero metadata
		bundle.put("activeChallengesCount", activeChallengesCount);
		bundle.put("activeCustomizerCount", activeCustomizerCount);
		bundle.put("heroClassOrdinal", heroClassOrdinal);
		bundle.put("isDailyChaos", isDailyChaos);

		// Randomization tracking
		bundle.put("chaosLevel", chaosLevel);
		bundle.put("chaosPercentage", chaosPercentage);
		bundle.put("usedRandomHero", usedRandomHero);
		bundle.put("surpriseEventsSurvived", surpriseEventsSurvived);

		// Mod tracking
		bundle.put("modsEverInstalled", modsEverInstalled);
		bundle.put("modsCurrentlyInstalled", modsCurrentlyInstalled);
		bundle.put("modsCreated", modsCreated);
		bundle.put("modsPublished", modsPublished);
		bundle.put("modsExported", modsExported);
		bundle.put("modsActiveThisRun", modsActiveThisRun);

		// Combat challenge tracking
		bundle.put("directKills", directKills);
		bundle.put("championsSlain", championsSlain);
		bundle.put("fastestBossKill", fastestBossKill);
		bundle.put("currentBossStartTurn", currentBossStartTurn);
		bundle.put("inBossFight", inBossFight);
		bundle.put("floorsFullyExplored", floorsFullyExplored);

		// Endurance tracking
		bundle.put("comebacksFromLowHealth", comebacksFromLowHealth);
		bundle.put("nearDeathExperiences", nearDeathExperiences);
		bundle.put("wasBelowTenPercentHp", wasBelowTenPercentHp);
		bundle.put("ankhUsed", ankhUsed);

		// Newly unlocked achievements this run
		bundle.put("newlyUnlockedAchIds", newlyUnlockedAchievementIds != null
				? newlyUnlockedAchievementIds.toArray(new String[0])
				: new String[0]);

		// Save floor stats
		int[] floorKeys = floorStats.keyArray();
		bundle.put("floorCount", floorKeys.length);
		for (int i = 0; i < floorKeys.length; i++) {
			int depth = floorKeys[i];
			FloorStats fs = floorStats.get(depth);
			if (fs == null) continue;
			Bundle floorBundle = new Bundle();
			fs.storeInBundle(floorBundle);
			bundle.put("floor_" + depth, floorBundle);
		}
		bundle.put("floorKeys", floorKeys);

		// Save achievement data
		Bundle achBundle = new Bundle();
		if (achievements == null) {
			achievements = new AchievementUnlock();
		}
		achievements.storeInBundle(achBundle);
		bundle.put("achievements", achBundle);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		deepestFloor = bundle.contains("deepest") ? bundle.getInt("deepest") : 0;
		enemiesSlain = bundle.contains("slain") ? bundle.getInt("slain") : 0;
		bossesDefeated = bundle.contains("bosses") ? bundle.getInt("bosses") : 0;
		goldCollected = bundle.contains("gold") ? bundle.getInt("gold") : 0;
		finalGold = bundle.contains("finalGold") ? bundle.getInt("finalGold") : 0;
		itemsCollected = bundle.contains("items") ? bundle.getInt("items") : 0;
		upgradesUsed = bundle.contains("upgrades") ? bundle.getInt("upgrades") : 0;
		duration = bundle.contains("duration") ? bundle.getFloat("duration") : 0f;
		turnsTaken = bundle.contains("turns") ? bundle.getInt("turns") : 0;
		gameWon = bundle.contains("won") && bundle.getBoolean("won");
		ascended = bundle.contains("ascended") && bundle.getBoolean("ascended");
		resultRecorded = bundle.contains("resultRecorded") && bundle.getBoolean("resultRecorded");
		lifetimeRecorded = bundle.contains("lifetimeRecorded") && bundle.getBoolean("lifetimeRecorded");

		damageTaken = bundle.contains("dmgTaken") ? bundle.getInt("dmgTaken") : 0;
		damageDealt = bundle.contains("dmgDealt") ? bundle.getInt("dmgDealt") : 0;
		healthHealed = bundle.contains("healed") ? bundle.getInt("healed") : 0;
		attacksMade = bundle.contains("atksMade") ? bundle.getInt("atksMade") : 0;
		attacksReceived = bundle.contains("atksRecv") ? bundle.getInt("atksRecv") : 0;

		consumablesUsed = bundle.contains("consumables") ? bundle.getInt("consumables") : 0;
		potionsUsed = bundle.contains("potions") ? bundle.getInt("potions") : 0;
		scrollsUsed = bundle.contains("scrolls") ? bundle.getInt("scrolls") : 0;
		wandsUsed = bundle.contains("wands") ? bundle.getInt("wands") : 0;
		foodEaten = bundle.contains("food") ? bundle.getInt("food") : 0;

		trapsTriggered = bundle.contains("traps") ? bundle.getInt("traps") : 0;
		secretsFound = bundle.contains("secrets") ? bundle.getInt("secrets") : 0;
		chestsOpened = bundle.contains("chests") ? bundle.getInt("chests") : 0;
		doorsOpened = bundle.contains("doors") ? bundle.getInt("doors") : 0;
		roomsExplored = bundle.contains("rooms") ? bundle.getInt("rooms") : 0;
		vaultReached = bundle.contains("vaultReached") && bundle.getBoolean("vaultReached");
		shopItemsBought = bundle.contains("shopItemsBought") ? bundle.getInt("shopItemsBought") : 0;

		deathsCount = bundle.contains("deaths") ? bundle.getInt("deaths") : 0;
		ankhsUsed = bundle.contains("ankhs") ? bundle.getInt("ankhs") : 0;
		timesRevived = bundle.contains("revived") ? bundle.getInt("revived") : 0;

		noMobsKilled = !bundle.contains("noMobs") || bundle.getBoolean("noMobs");
		noDamageTaken = !bundle.contains("noDmg") || bundle.getBoolean("noDmg");
		noUpgradesUsed = !bundle.contains("noUpg") || bundle.getBoolean("noUpg");
		noConsumablesUsed = !bundle.contains("noConsume") || bundle.getBoolean("noConsume");
		noGoldSpent = !bundle.contains("noGold") || bundle.getBoolean("noGold");

		consecutiveTurnsWithoutDamage = bundle.contains("conseqNoDmg") ? bundle.getInt("conseqNoDmg") : 0;
		maxConsecutiveTurnsWithoutDamage = bundle.contains("maxConseqNoDmg") ? bundle.getInt("maxConseqNoDmg") : 0;
		turnsWithoutDamage = bundle.contains("turnsWithoutDamage")
				? bundle.getInt("turnsWithoutDamage")
				: consecutiveTurnsWithoutDamage;
		maxTurnsWithoutDamage = bundle.contains("maxTurnsWithoutDamage")
				? bundle.getInt("maxTurnsWithoutDamage")
				: maxConsecutiveTurnsWithoutDamage;
		// Keep both alias pairs in sync
		consecutiveTurnsWithoutDamage = Math.max(consecutiveTurnsWithoutDamage, turnsWithoutDamage);
		turnsWithoutDamage = consecutiveTurnsWithoutDamage;
		maxConsecutiveTurnsWithoutDamage = Math.max(maxConsecutiveTurnsWithoutDamage, maxTurnsWithoutDamage);
		maxTurnsWithoutDamage = maxConsecutiveTurnsWithoutDamage;

		mobsKilledWithTraps = bundle.contains("trapKills") ? bundle.getInt("trapKills") : 0;
		mobsKilledWithEnvironment = bundle.contains("envKills") ? bundle.getInt("envKills") : 0;

		// Global/lifetime snapshot fields
		totalCustomRuns = bundle.contains("totalCustomRuns") ? bundle.getInt("totalCustomRuns") : 0;
		totalRandomizedRuns = bundle.contains("totalRandomizedRuns") ? bundle.getInt("totalRandomizedRuns") : 0;
		totalModdedRuns = bundle.contains("totalModdedRuns") ? bundle.getInt("totalModdedRuns") : 0;
		totalSecretsFound = bundle.contains("totalSecretsFound") ? bundle.getInt("totalSecretsFound") : 0;
		allClassesWon = bundle.contains("allClassesWon") && bundle.getBoolean("allClassesWon");

		// Mode & hero metadata
		activeChallengesCount = bundle.contains("activeChallengesCount") ? bundle.getInt("activeChallengesCount") : 0;
		activeCustomizerCount = bundle.contains("activeCustomizerCount") ? bundle.getInt("activeCustomizerCount") : 0;
		heroClassOrdinal = bundle.contains("heroClassOrdinal") ? bundle.getInt("heroClassOrdinal") : -1;
		isDailyChaos = bundle.contains("isDailyChaos") && bundle.getBoolean("isDailyChaos");

		// Randomization tracking
		chaosLevel = bundle.contains("chaosLevel") ? bundle.getInt("chaosLevel") : 0;
		chaosPercentage = bundle.contains("chaosPercentage") ? bundle.getInt("chaosPercentage") : 0;
		usedRandomHero = bundle.contains("usedRandomHero") && bundle.getBoolean("usedRandomHero");
		surpriseEventsSurvived = bundle.contains("surpriseEventsSurvived") ? bundle.getInt("surpriseEventsSurvived") : 0;

		// Mod tracking
		modsEverInstalled = bundle.contains("modsEverInstalled") ? bundle.getInt("modsEverInstalled") : 0;
		modsCurrentlyInstalled = bundle.contains("modsCurrentlyInstalled") ? bundle.getInt("modsCurrentlyInstalled") : 0;
		modsCreated = bundle.contains("modsCreated") ? bundle.getInt("modsCreated") : 0;
		modsPublished = bundle.contains("modsPublished") ? bundle.getInt("modsPublished") : 0;
		modsExported = bundle.contains("modsExported") ? bundle.getInt("modsExported") : 0;
		modsActiveThisRun = bundle.contains("modsActiveThisRun") ? bundle.getInt("modsActiveThisRun") : 0;

		// Combat challenge tracking
		directKills = bundle.contains("directKills") ? bundle.getInt("directKills") : 0;
		championsSlain = bundle.contains("championsSlain") ? bundle.getInt("championsSlain") : 0;
		fastestBossKill = bundle.contains("fastestBossKill") ? bundle.getInt("fastestBossKill") : Integer.MAX_VALUE;
		currentBossStartTurn = bundle.contains("currentBossStartTurn") ? bundle.getInt("currentBossStartTurn") : -1;
		inBossFight = bundle.contains("inBossFight") && bundle.getBoolean("inBossFight");
		floorsFullyExplored = bundle.contains("floorsFullyExplored") ? bundle.getInt("floorsFullyExplored") : 0;

		// Endurance tracking
		comebacksFromLowHealth = bundle.contains("comebacksFromLowHealth") ? bundle.getInt("comebacksFromLowHealth") : 0;
		nearDeathExperiences = bundle.contains("nearDeathExperiences") ? bundle.getInt("nearDeathExperiences") : 0;
		wasBelowTenPercentHp = bundle.contains("wasBelowTenPercentHp") && bundle.getBoolean("wasBelowTenPercentHp");
		ankhUsed = bundle.contains("ankhUsed") && bundle.getBoolean("ankhUsed");

		// Newly unlocked achievements this run
		newlyUnlockedAchievementIds.clear();
		if (bundle.contains("newlyUnlockedAchIds")) {
			String[] ids = bundle.getStringArray("newlyUnlockedAchIds");
			if (ids != null) {
				for (String id : ids) {
					if (id != null && !id.isEmpty()) {
						newlyUnlockedAchievementIds.add(id);
					}
				}
			}
		}

		// Restore floor stats
		if (bundle.contains("floorKeys")) {
			int[] floorKeys = bundle.getIntArray("floorKeys");
			floorStats.clear();
			if (floorKeys != null) {
				for (int depth : floorKeys) {
					if (bundle.contains("floor_" + depth)) {
						Bundle floorBundle = bundle.getBundle("floor_" + depth);
						if (floorBundle != null && !floorBundle.isNull()) {
							FloorStats fs = new FloorStats();
							fs.restoreFromBundle(floorBundle);
							floorStats.put(depth, fs);
						}
					}
				}
			}
		}

		// Restore achievement data
		if (bundle.contains("achievements")) {
			Bundle achBundle = bundle.getBundle("achievements");
			if (achBundle != null && !achBundle.isNull()) {
				achievements = new AchievementUnlock();
				achievements.restoreFromBundle(achBundle);
			}
		}
	}
}
