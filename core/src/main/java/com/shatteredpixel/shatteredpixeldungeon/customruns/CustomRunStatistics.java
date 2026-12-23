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
import com.watabou.utils.SparseArray;

/**
 * Statistics tracking for custom runs.
 * Separate from base Statistics.java to avoid contamination.
 */
public class CustomRunStatistics implements Bundlable {

	// Basic progress stats
	public int deepestFloor = 0;
	public int enemiesSlain = 0;
	public int bossesDefeated = 0;
	public int goldCollected = 0;
	public int itemsCollected = 0;
	public int upgradesUsed = 0;
	public float duration = 0; // in seconds
	public int turnsTaken = 0;

	public boolean gameWon = false;
	public boolean ascended = false;
	public boolean resultRecorded = false;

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
	public int mobsKilledWithTraps = 0;
	public int mobsKilledWithEnvironment = 0;

	// === NEW ACHIEVEMENT TRACKING FIELDS ===

	// Global counters (cumulative across all runs - loaded from persistent storage)
	public int totalCustomRuns = 0; // For CUSTOM_VETERAN, CUSTOM_MASTER
	public int totalRandomizedRuns = 0; // For CHAOS_VETERAN
	public int totalSecretsFound = 0; // For SECRET_SEEKER (cumulative)
	public boolean allClassesWon = false; // For ALL_CLASSES_CUSTOM

	// Randomization tracking
	public int chaosLevel = 0; // 0=none, 1=mild, 2=moderate, 3=wild, 4=maximum
	public boolean usedRandomHero = false; // For RANDOM_HERO_WIN
	public int surpriseEventsSurvived = 0; // For SURPRISE_SURVIVOR

	// Mod tracking
	public int modsEverInstalled = 0; // For FIRST_MOD
	public int modsCurrentlyInstalled = 0; // For MOD_COLLECTOR, MOD_ENTHUSIAST
	public int modsCreated = 0; // For MOD_CREATOR
	public int modsPublished = 0; // For MOD_PUBLISHER
	public int modsActiveThisRun = 0; // For MODDED_VICTORY

	// Combat challenge tracking
	public int directKills = 0; // Kills by hero attack (for PACIFIST)
	public int fastestBossKill = Integer.MAX_VALUE; // Turns to kill boss (for EXECUTIONER)
	public int floorsFullyExplored = 0; // For EXPLORER

	// Endurance tracking
	public int comebacksFromLowHealth = 0; // For COMEBACK
	public int nearDeathExperiences = 0; // For SURVIVOR
	public boolean ankhUsed = false; // For UNDYING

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
		itemsCollected = 0;
		upgradesUsed = 0;
		duration = 0;
		turnsTaken = 0;
		gameWon = false;
		ascended = false;
		resultRecorded = false;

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
		mobsKilledWithTraps = 0;
		mobsKilledWithEnvironment = 0;

		floorStats.clear();

		// Reset achievements for new run
		achievements = new AchievementUnlock();
		achievements.resetForNewRun();
	}

	/**
	 * Called when hero takes damage
	 */
	public void onDamageTaken(int damage) {
		damageTaken += damage;
		attacksReceived++;
		noDamageTaken = false;
		consecutiveTurnsWithoutDamage = 0;

		// Update floor stats
		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.damageTaken += damage;
		}
	}

	/**
	 * Called when hero deals damage
	 */
	public void onDamageDealt(int damage) {
		damageDealt += damage;
		attacksMade++;
	}

	/**
	 * Called when a mob dies
	 */
	public void onMobKilled(boolean killedByHero, boolean killedByTrap, boolean killedByEnvironment) {
		enemiesSlain++;

		if (killedByHero) {
			noMobsKilled = false;
		}

		if (killedByTrap) {
			mobsKilledWithTraps++;
		}

		if (killedByEnvironment) {
			mobsKilledWithEnvironment++;
		}

		// Update floor stats
		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.mobsKilled++;
		}
	}

	/**
	 * Called when a boss is defeated
	 */
	public void onBossDefeated() {
		bossesDefeated++;
	}

	/**
	 * Called when gold is collected
	 */
	public void onGoldCollected(int amount) {
		goldCollected += amount;

		FloorStats fs = getCurrentFloorStats();
		if (fs != null) {
			fs.goldCollected += amount;
		}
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
	 * Called when a consumable is used
	 */
	public void onConsumableUsed(ConsumableType type) {
		consumablesUsed++;
		noConsumablesUsed = false;

		switch (type) {
			case POTION:
				potionsUsed++;
				break;
			case SCROLL:
				scrollsUsed++;
				break;
			case WAND:
				wandsUsed++;
				break;
			case FOOD:
				foodEaten++;
				break;
		}
	}

	public enum ConsumableType {
		POTION, SCROLL, WAND, FOOD
	}

	/**
	 * Called when an item is upgraded
	 */
	public void onUpgradeUsed() {
		upgradesUsed++;
		noUpgradesUsed = false;
	}

	/**
	 * Called each turn
	 */
	public void onTurnTaken() {
		turnsTaken++;
		consecutiveTurnsWithoutDamage++;
		maxConsecutiveTurnsWithoutDamage = Math.max(
				maxConsecutiveTurnsWithoutDamage,
				consecutiveTurnsWithoutDamage);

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

		// FIX Bug #10: Limit floorStats size to prevent memory leak
		int[] keys = floorStats.keyArray();
		if (keys.length > 15) {
			// Find oldest floor
			int minKey = Integer.MAX_VALUE;
			for (int key : keys) {
				if (key < minKey)
					minKey = key;
			}
			floorStats.remove(minKey);
		}
	}

	/**
	 * Get current floor stats
	 */
	private FloorStats getCurrentFloorStats() {
		// This would need to get current depth from Dungeon
		// For now, just create/return stats for deepest floor
		if (floorStats.get(deepestFloor) == null) {
			floorStats.put(deepestFloor, new FloorStats());
		}
		return floorStats.get(deepestFloor);
	}

	/**
	 * Check if run qualifies as speed run under X turns
	 */
	public boolean speedRunUnderXTurns(int threshold) {
		return gameWon && turnsTaken < threshold;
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
		bundle.put("items", itemsCollected);
		bundle.put("upgrades", upgradesUsed);
		bundle.put("duration", duration);
		bundle.put("turns", turnsTaken);
		bundle.put("won", gameWon);
		bundle.put("ascended", ascended);
		bundle.put("resultRecorded", resultRecorded);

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
		bundle.put("trapKills", mobsKilledWithTraps);
		bundle.put("envKills", mobsKilledWithEnvironment);

		// Save floor stats
		int[] floorKeys = floorStats.keyArray();
		bundle.put("floorCount", floorKeys.length);
		for (int i = 0; i < floorKeys.length; i++) {
			int depth = floorKeys[i];
			Bundle floorBundle = new Bundle();
			floorStats.get(depth).storeInBundle(floorBundle);
			bundle.put("floor_" + depth, floorBundle);
		}
		bundle.put("floorKeys", floorKeys);

		// Save achievement data
		Bundle achBundle = new Bundle();
		achievements.storeInBundle(achBundle);
		bundle.put("achievements", achBundle);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		deepestFloor = bundle.contains("deepest") ? bundle.getInt("deepest") : 0;
		enemiesSlain = bundle.contains("slain") ? bundle.getInt("slain") : 0;
		bossesDefeated = bundle.contains("bosses") ? bundle.getInt("bosses") : 0;
		goldCollected = bundle.contains("gold") ? bundle.getInt("gold") : 0;
		itemsCollected = bundle.contains("items") ? bundle.getInt("items") : 0;
		upgradesUsed = bundle.contains("upgrades") ? bundle.getInt("upgrades") : 0;
		duration = bundle.contains("duration") ? bundle.getFloat("duration") : 0f;
		turnsTaken = bundle.contains("turns") ? bundle.getInt("turns") : 0;
		gameWon = bundle.contains("won") && bundle.getBoolean("won");
		ascended = bundle.contains("ascended") && bundle.getBoolean("ascended");
		resultRecorded = bundle.contains("resultRecorded") && bundle.getBoolean("resultRecorded");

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
		mobsKilledWithTraps = bundle.contains("trapKills") ? bundle.getInt("trapKills") : 0;
		mobsKilledWithEnvironment = bundle.contains("envKills") ? bundle.getInt("envKills") : 0;

		// Restore floor stats
		if (bundle.contains("floorKeys")) {
			int[] floorKeys = bundle.getIntArray("floorKeys");
			floorStats.clear();
			for (int depth : floorKeys) {
				if (bundle.contains("floor_" + depth)) {
					FloorStats fs = new FloorStats();
					fs.restoreFromBundle(bundle.getBundle("floor_" + depth));
					floorStats.put(depth, fs);
				}
			}
		}

		// Restore achievement data
		if (bundle.contains("achievements")) {
			achievements = new AchievementUnlock();
			achievements.restoreFromBundle(bundle.getBundle("achievements"));
		}
	}
}
