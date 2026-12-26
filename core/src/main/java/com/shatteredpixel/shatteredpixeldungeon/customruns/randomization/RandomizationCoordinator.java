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
import com.shatteredpixel.shatteredpixeldungeon.customruns.RandomizationManager;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.SurpriseEvents;
import com.watabou.utils.Bundle;

import java.util.List;
import java.util.Random;

/**
 * RandomizationCoordinator - Single authoritative hub for all randomization systems.
 *
 * Owns deterministic instances of:
 * - {@link HeroRandomizer}
 * - {@link DungeonRandomizer}
 * - {@link ItemRandomizer}
 * - {@link MechanicalRandomizer} (and coordinates {@link SurpriseEvents})
 */
public class RandomizationCoordinator {

    private static RandomizationCoordinator instance;

    private CustomRunConfig config;
    private CustomRunConfig.RandomizationModifiers rand;
    private boolean initialized = false;
    private long seed = 0L;

    private HeroRandomizer heroRandomizer;
    private DungeonRandomizer dungeonRandomizer;
    private ItemRandomizer itemRandomizer;

    private RandomizationCoordinator() {
    }

    public static RandomizationCoordinator get() {
        if (instance == null) {
            instance = new RandomizationCoordinator();
        }
        return instance;
    }

    // ========================================================================
    // LIFECYCLE METHODS
    // ========================================================================

    /**
     * Initialize all randomization systems deterministically with an explicit run seed.
     */
    public void initialize(CustomRunConfig config, long seed) {
        this.config = config;
        this.rand = (config != null) ? config.randomization : null;
        this.seed = seed;

        if (config != null) {
            config.configSeed = seed;
        }

        this.heroRandomizer = new HeroRandomizer(seed);
        this.dungeonRandomizer = new DungeonRandomizer(seed);
        this.itemRandomizer = new ItemRandomizer(seed);

        ItemRandomizer.initialize(seed);
        MechanicalRandomizer.initialize(config);
        RandomizationManager.get().initializeFromCustomRun(config);

        this.initialized = (config != null && (config.isRandomizerRun || config.isCustomRun));
    }

    /**
     * Backwards-compatible 1-arg initializer delegating with configSeed or Dungeon.seed.
     */
    public void initialize(CustomRunConfig config) {
        long resolvedSeed = (config != null && config.configSeed != 0L) ? config.configSeed : Dungeon.seed;
        initialize(config, resolvedSeed);
    }

    /**
     * Resets coordinator state and all sub-randomizers/singletons completely.
     */
    public void fullReset() {
        if (heroRandomizer != null) {
            heroRandomizer.reset();
        }
        if (dungeonRandomizer != null) {
            dungeonRandomizer.resetInstance();
        }
        if (itemRandomizer != null) {
            itemRandomizer.resetInstance();
        }
        heroRandomizer = null;
        dungeonRandomizer = null;
        itemRandomizer = null;

        DungeonRandomizer.reset();
        ItemRandomizer.reset();
        MechanicalRandomizer.reset();
        SurpriseEvents.reset();
        RandomizationManager.reset();

        config = null;
        rand = null;
        seed = 0L;
        initialized = false;
    }

    public void reset() {
        fullReset();
    }

    public boolean isActive() {
        return initialized && config != null && (config.isRandomizerRun || config.isCustomRun);
    }

    public CustomRunConfig getConfig() {
        return config;
    }

    public CustomRunConfig.RandomizationModifiers getModifiers() {
        return isActive() ? rand : null;
    }

    public long getSeed() {
        return seed;
    }

    public HeroRandomizer getHeroRandomizer() {
        if (heroRandomizer == null) {
            heroRandomizer = new HeroRandomizer(seed != 0L ? seed : Dungeon.seed);
        }
        return heroRandomizer;
    }

    public DungeonRandomizer getDungeonRandomizer() {
        if (dungeonRandomizer == null) {
            dungeonRandomizer = new DungeonRandomizer(seed != 0L ? seed : Dungeon.seed);
        }
        return dungeonRandomizer;
    }

    public ItemRandomizer getItemRandomizer() {
        if (itemRandomizer == null) {
            itemRandomizer = new ItemRandomizer(seed != 0L ? seed : Dungeon.seed);
        }
        return itemRandomizer;
    }

    // ========================================================================
    // GAMEPLAY HOOKS
    // ========================================================================

    /**
     * Called once after hero creation (before first turn).
     * Applies starting gear, talent tree shuffle, and hero stats deterministically.
     */
    public void onHeroCreated(Hero hero) {
        if (!isActive() || rand == null || hero == null) {
            return;
        }
        Random rng = new Random(seed ^ 0x4E20L);
        HeroRandomizer hr = getHeroRandomizer();

        if (rand.randomStartingGear) {
            hr.applyStartingGear(hero, rand, rng);
        }
        if (rand.randomTalentTree) {
            hr.applyTalentTreeShuffle(hero, rng);
        }
        if (rand.randomHeroStats) {
            hr.applyHeroStats(hero, rand.randomHeroStatsIntensity, rng);
        }
    }

    /**
     * Called when entering or generating a new floor.
     */
    public void onNewFloor(Level level, int depth) {
        if (!isActive() || rand == null) {
            return;
        }
        if (rand.randomMusicTracks) {
            MechanicalRandomizer.applyFloorMechanics(depth, rand);
        }
    }

    public void onFloorEnter(int depth) {
        onNewFloor(Dungeon.level, depth);
    }

    public void onLevelCreate(Level level, int depth) {
        onNewFloor(level, depth);
    }

    /**
     * Turn-based surprise events hook (called from Hero.spend()).
     */
    public void onTurnPassed(Hero hero) {
        if (!isActive() || rand == null || hero == null) {
            return;
        }
        if (rand.randomSurpriseEvents > 0) {
            SurpriseEvents.checkOnTurn(hero, rand.randomSurpriseEvents);
        }
    }

    public void onHeroAction(Hero hero) {
        onTurnPassed(hero);
    }

    // ========================================================================
    // BUNDLE PERSISTENCE
    // ========================================================================

    public void storeStateInBundle(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        SurpriseEvents.storeInBundle(bundle);
        MechanicalRandomizer.storeInBundle(bundle);
    }

    public void restoreStateFromBundle(Bundle bundle, CustomRunConfig config, long seed) {
        long resolvedSeed = (seed != 0L) ? seed : ((config != null) ? config.configSeed : Dungeon.seed);
        initialize(config, resolvedSeed);
        if (bundle != null) {
            MechanicalRandomizer.restoreFromBundle(bundle);
            SurpriseEvents.restoreFromBundle(bundle);
        }
    }

    // ========================================================================
    // QUERY HELPERS
    // ========================================================================

    public boolean isRandomHeroClassEnabled() {
        return isActive() && rand != null && rand.randomHeroClass;
    }

    public boolean isRandomStartingGearEnabled() {
        return isActive() && rand != null && rand.randomStartingGear;
    }

    public boolean isRandomTalentTreeEnabled() {
        return isActive() && rand != null && rand.randomTalentTree;
    }

    public boolean isRandomHeroStatsEnabled() {
        return isActive() && rand != null && rand.randomHeroStats;
    }

    public boolean isRandomFloorThemesEnabled() {
        return isActive() && rand != null && rand.randomFloorThemes;
    }

    public boolean isRandomEnemySpawnsEnabled() {
        return isActive() && rand != null && rand.randomEnemySpawns;
    }

    public boolean isRandomBossEncountersEnabled() {
        return isActive() && rand != null && rand.randomBossEncounters;
    }

    public float getLevelSizeMultiplier() {
        if (!isActive() || rand == null) return 1.0f;
        return MechanicalRandomizer.getRandomizedLevelSize(rand,
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth);
    }

    public Mob getRandomMob(int depth) {
        if (!isActive() || rand == null || !rand.randomEnemySpawns) {
            return null;
        }
        Class<? extends Mob> cls = getDungeonRandomizer().getRandomMobClass(depth, false);
        try {
            return cls.getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            return DungeonRandomizer.createRandomMob(depth, false);
        }
    }

    public Mob getBoss(int depth) {
        if (!isActive() || rand == null) {
            return null;
        }
        return DungeonRandomizer.createBoss(depth, rand.randomBossEncounters);
    }

    public boolean isRandomDropTablesEnabled() {
        return isActive() && rand != null && rand.randomDropTables;
    }

    public boolean isRandomEnchantsEnabled() {
        return isActive() && rand != null && rand.randomEnchantsGlyphs;
    }

    public boolean isShuffleConsumableEffectsEnabled() {
        return isActive() && rand != null && rand.shuffleConsumableEffects;
    }

    public boolean isShuffleArtifactsEnabled() {
        return isActive() && rand != null && rand.shuffleArtifacts;
    }

    public boolean isShuffleRingsEnabled() {
        return isActive() && rand != null && rand.shuffleRings;
    }

    public boolean isShuffleWeaponTypesEnabled() {
        return isActive() && rand != null && rand.shuffleWeaponTypes;
    }

    public Item processItemDrop(Item item) {
        if (!isActive() || rand == null) return item;
        Item result = ItemRandomizer.maybeRandomizeItem(item, rand);
        ItemRandomizer.maybeRandomizeEnchant(result, rand);
        return result;
    }

    public boolean isRandomMusicEnabled() {
        return isActive() && rand != null && rand.randomMusicTracks;
    }

    public float getHungerMultiplier() {
        if (!isActive() || rand == null) return 1.0f;
        return MechanicalRandomizer.getHungerMultiplier(rand);
    }

    public int getSurpriseEventFrequency() {
        if (!isActive() || rand == null) return 0;
        return rand.randomSurpriseEvents;
    }

    public boolean isSeedLocked() {
        return MechanicalRandomizer.isSeedLocked() || (rand != null && rand.lockSeed);
    }

    public String getRandomizationSummary() {
        if (!isActive() || rand == null) {
            return "None";
        }
        List<String> descs = rand.getActiveDescriptions();
        return descs.isEmpty() ? "None" : String.join(", ", descs);
    }

    public int getChaosPercentage() {
        if (!isActive() || rand == null) {
            return 0;
        }
        return rand.getChaosPercentage();
    }
}
