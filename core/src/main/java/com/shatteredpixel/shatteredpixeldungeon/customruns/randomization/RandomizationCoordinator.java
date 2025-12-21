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

package com.shatteredpixel.shatteredpixeldungeon.customruns.randomization;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.utils.Random;

/**
 * RandomizationCoordinator - Central hub for all randomization systems
 * 
 * This class provides a unified interface for all randomization backends
 * and manages initialization, lifecycle, and cross-cutting concerns.
 * 
 * Randomization Backends:
 * - HeroRandomizer: Hero class, gear, talents, stats
 * - DungeonRandomizer: Floors, themes, enemies, bosses, sizes
 * - ItemRandomizer: Drops, enchants, consumables, pools
 * - MechanicalRandomizer: Music, hunger, surprise events, seeds
 * 
 * Usage:
 * 1. Call initialize() at game start with CustomRunConfig
 * 2. Call lifecycle methods (onHeroCreated, onFloorEnter, etc.)
 * 3. Call getRandom*() methods for randomized selections
 * 4. Call reset() when game ends
 */
public class RandomizationCoordinator {

    private static RandomizationCoordinator instance;

    private CustomRunConfig config;
    private CustomRunConfig.RandomizationModifiers rand;
    private boolean initialized = false;
    private long seed;

    private RandomizationCoordinator() {
    }

    /**
     * Get the singleton instance.
     */
    public static RandomizationCoordinator get() {
        if (instance == null) {
            instance = new RandomizationCoordinator();
        }
        return instance;
    }

    /**
     * Check if randomization is currently active.
     */
    public static boolean isActive() {
        return instance != null &&
                instance.initialized &&
                instance.config != null &&
                instance.config.isCustomRun;
    }

    /**
     * Get randomization modifiers (convenience method).
     */
    public static CustomRunConfig.RandomizationModifiers getModifiers() {
        if (!isActive())
            return null;
        return instance.rand;
    }

    // ========================================================================
    // LIFECYCLE METHODS
    // ========================================================================

    /**
     * Initialize all randomization systems for a new run.
     * Call from Dungeon.init() before hero creation.
     */
    public void initialize(CustomRunConfig config) {
        this.config = config;
        this.rand = config != null ? config.randomization : null;
        this.seed = config != null ? config.configSeed : Random.Long();

        if (this.seed == 0) {
            this.seed = Random.Long();
        }

        // Initialize all randomizers
        DungeonRandomizer.initializeBossShuffle(seed);
        ItemRandomizer.initialize(seed);
        MechanicalRandomizer.initialize(config);

        this.initialized = true;
    }

    /**
     * Called when hero is created, before first turn.
     */
    public void onHeroCreated(Hero hero) {
        if (!isActiveRun() || rand == null)
            return;

        HeroRandomizer.applyInitialRandomization(hero, rand);
    }

    /**
     * Called on each floor transition.
     */
    public void onFloorEnter(int depth) {
        if (!isActiveRun() || rand == null)
            return;

        // Apply per-floor hero randomization
        if (Dungeon.hero != null) {
            HeroRandomizer.applyFloorRandomization(Dungeon.hero, rand, depth);
        }

        // Apply mechanical randomization (music, etc.)
        MechanicalRandomizer.applyFloorMechanics(depth, rand);
    }

    /**
     * Called on level creation, before building.
     */
    public void onLevelCreate(Level level, int depth) {
        if (!isActiveRun() || rand == null)
            return;

        DungeonRandomizer.applyToLevelGeneration(level, rand);
    }

    /**
     * Called on each hero action for surprise events.
     */
    public void onHeroAction(Hero hero) {
        if (!isActiveRun() || rand == null)
            return;

        MechanicalRandomizer.checkForSurpriseEvent(hero, rand);
    }

    /**
     * Reset all randomization state.
     * Call when ending a run.
     */
    public void reset() {
        DungeonRandomizer.reset();
        ItemRandomizer.reset();
        MechanicalRandomizer.reset();

        config = null;
        rand = null;
        initialized = false;
    }

    /**
     * Full reset including singleton.
     */
    public static void fullReset() {
        if (instance != null) {
            instance.reset();
        }
        instance = null;
    }

    // ========================================================================
    // QUERY METHODS - Hero
    // ========================================================================

    /**
     * Check if random hero class is enabled.
     */
    public boolean isRandomHeroClassEnabled() {
        return isActiveRun() && rand != null && rand.randomHeroClass;
    }

    /**
     * Check if random starting gear is enabled.
     */
    public boolean isRandomStartingGearEnabled() {
        return isActiveRun() && rand != null && rand.randomStartingGear;
    }

    /**
     * Check if random talent tree is enabled.
     */
    public boolean isRandomTalentTreeEnabled() {
        return isActiveRun() && rand != null && rand.randomTalentTree;
    }

    /**
     * Check if random hero stats is enabled.
     */
    public boolean isRandomHeroStatsEnabled() {
        return isActiveRun() && rand != null && rand.randomHeroStats;
    }

    // ========================================================================
    // QUERY METHODS - Dungeon
    // ========================================================================

    /**
     * Check if random floor themes is enabled.
     */
    public boolean isRandomFloorThemesEnabled() {
        return isActiveRun() && rand != null && rand.randomFloorThemes;
    }

    /**
     * Check if random enemy spawns is enabled.
     */
    public boolean isRandomEnemySpawnsEnabled() {
        return isActiveRun() && rand != null && rand.randomEnemySpawns;
    }

    /**
     * Check if random boss encounters is enabled.
     */
    public boolean isRandomBossEncountersEnabled() {
        return isActiveRun() && rand != null && rand.randomBossEncounters;
    }

    /**
     * Get level size multiplier.
     */
    public float getLevelSizeMultiplier() {
        if (!isActiveRun() || rand == null)
            return 1.0f;
        return rand.randomLevelSizes;
    }

    /**
     * Get a random mob for spawning.
     */
    public Mob getRandomMob(int depth) {
        if (!isActiveRun() || rand == null || !rand.randomEnemySpawns) {
            return null; // Use default spawning
        }
        return DungeonRandomizer.createRandomMob(depth, false);
    }

    /**
     * Get the boss for a floor.
     */
    public Mob getBoss(int depth) {
        if (!isActiveRun() || rand == null) {
            return null; // Use default
        }
        return DungeonRandomizer.createBoss(depth, rand.randomBossEncounters);
    }

    // ========================================================================
    // QUERY METHODS - Items
    // ========================================================================

    /**
     * Check if random drop tables is enabled.
     */
    public boolean isRandomDropTablesEnabled() {
        return isActiveRun() && rand != null && rand.randomDropTables;
    }

    /**
     * Check if random enchants is enabled.
     */
    public boolean isRandomEnchantsEnabled() {
        return isActiveRun() && rand != null && rand.randomEnchantsGlyphs;
    }

    /**
     * Check if shuffle consumable effects is enabled.
     */
    public boolean isShuffleConsumableEffectsEnabled() {
        return isActiveRun() && rand != null && rand.shuffleConsumableEffects;
    }

    /**
     * Check if shuffle artifacts is enabled.
     */
    public boolean isShuffleArtifactsEnabled() {
        return isActiveRun() && rand != null && rand.shuffleArtifacts;
    }

    /**
     * Check if shuffle rings is enabled.
     */
    public boolean isShuffleRingsEnabled() {
        return isActiveRun() && rand != null && rand.shuffleRings;
    }

    /**
     * Check if shuffle weapon types is enabled.
     */
    public boolean isShuffleWeaponTypesEnabled() {
        return isActiveRun() && rand != null && rand.shuffleWeaponTypes;
    }

    /**
     * Maybe randomize an item drop.
     */
    public Item processItemDrop(Item item) {
        if (!isActiveRun() || rand == null)
            return item;

        // Apply item randomization
        Item result = ItemRandomizer.maybeRandomizeItem(item, rand);

        // Apply enchant randomization
        ItemRandomizer.maybeRandomizeEnchant(result, rand);

        return result;
    }

    // ========================================================================
    // QUERY METHODS - Mechanical
    // ========================================================================

    /**
     * Check if random music is enabled.
     */
    public boolean isRandomMusicEnabled() {
        return isActiveRun() && rand != null && rand.randomMusicTracks;
    }

    /**
     * Get hunger rate multiplier.
     */
    public float getHungerMultiplier() {
        if (!isActiveRun() || rand == null)
            return 1.0f;
        return MechanicalRandomizer.getHungerMultiplier(rand);
    }

    /**
     * Get surprise event frequency.
     */
    public int getSurpriseEventFrequency() {
        if (!isActiveRun() || rand == null)
            return 0;
        return rand.randomSurpriseEvents;
    }

    /**
     * Check if seed is locked.
     */
    public boolean isSeedLocked() {
        return MechanicalRandomizer.isSeedLocked();
    }

    /**
     * Get the run seed.
     */
    public long getSeed() {
        return seed;
    }

    // ========================================================================
    // STATUS METHODS
    // ========================================================================

    /**
     * Check if this is an active custom run with randomization.
     */
    private boolean isActiveRun() {
        return initialized && config != null && config.isCustomRun;
    }

    /**
     * Get a summary of active randomizations for display.
     */
    public String getRandomizationSummary() {
        if (!isActiveRun() || rand == null) {
            return "None";
        }

        StringBuilder sb = new StringBuilder();

        // Hero
        if (rand.randomHeroClass)
            sb.append("Hero, ");
        if (rand.randomStartingGear)
            sb.append("Gear, ");
        if (rand.randomTalentTree)
            sb.append("Talents, ");
        if (rand.randomHeroStats)
            sb.append("Stats, ");

        // Dungeon
        if (rand.randomFloorThemes)
            sb.append("Themes, ");
        if (rand.randomEnemySpawns)
            sb.append("Enemies, ");
        if (rand.randomBossEncounters)
            sb.append("Bosses, ");
        if (rand.randomLevelSizes != 1.0f)
            sb.append("Sizes, ");

        // Items
        if (rand.randomDropTables)
            sb.append("Drops, ");
        if (rand.randomEnchantsGlyphs)
            sb.append("Enchants, ");
        if (rand.shuffleConsumableEffects)
            sb.append("Consumables, ");
        if (rand.shuffleArtifacts)
            sb.append("Artifacts, ");
        if (rand.shuffleRings)
            sb.append("Rings, ");
        if (rand.shuffleWeaponTypes)
            sb.append("Weapons, ");

        // Mechanical
        if (rand.randomMusicTracks)
            sb.append("Music, ");
        if (rand.randomHungerRate != 0)
            sb.append("Hunger, ");
        if (rand.randomSurpriseEvents > 0)
            sb.append("Events, ");

        if (sb.length() == 0) {
            return "None";
        }

        // Remove trailing ", "
        return sb.substring(0, sb.length() - 2);
    }

    /**
     * Calculate total chaos percentage.
     */
    public int getChaosPercentage() {
        if (!isActiveRun() || rand == null)
            return 0;

        int points = 0;

        // Hero (max 11)
        if (rand.randomHeroClass)
            points += 2;
        if (rand.randomStartingGear)
            points += 2;
        if (rand.randomTalentTree)
            points += 2;
        if (rand.randomHeroStats)
            points += (rand.randomHeroStatsIntensity + 3);

        // Dungeon (max 11)
        if (rand.randomFloorThemes)
            points += 1;
        if (rand.randomEnemySpawns)
            points += 4;
        if (rand.randomBossEncounters)
            points += 3;
        if (rand.randomLevelSizes >= 1.6f)
            points += 2;
        else if (rand.randomLevelSizes >= 1.1f)
            points += 1;

        // Items (max 12)
        if (rand.randomDropTables)
            points += 2;
        if (rand.randomEnchantsGlyphs)
            points += 1;
        if (rand.shuffleConsumableEffects)
            points += 5;
        if (rand.shuffleArtifacts)
            points += 1;
        if (rand.shuffleRings)
            points += 1;
        if (rand.shuffleWeaponTypes)
            points += 2;

        // Mechanical (max 6)
        if (rand.randomHungerRate >= 1.1f)
            points += 2;
        else if (rand.randomHungerRate >= 0.1f)
            points += 1;
        points += rand.randomSurpriseEvents;

        int maxPoints = 37;
        return Math.min(100, (points * 100) / maxPoints);
    }
}
