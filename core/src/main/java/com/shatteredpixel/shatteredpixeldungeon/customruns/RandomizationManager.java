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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;

import java.util.*;

/**
 * Singleton coordinator for the true randomization system.
 * Manages random selection of floors, enemies, bosses, items, and music
 * while maintaining difficulty balance and reproducibility.
 *
 * Uses seeded RNG initialized from CustomRunConfig to ensure reproducible randomization
 * across multiple playthroughs with the same seed.
 */
public class RandomizationManager {

    private static RandomizationManager instance;

    private Random randomizerRNG;
    private long randomizationSeed;

    // Pool collections
    private ArrayList<Class<? extends Level>> regularLevelClasses;
    private ArrayList<Class<? extends Level>> bossLevelClasses;
    private ArrayList<Class<? extends Mob>> allMobClasses;
    private ArrayList<Class<? extends Mob>> bossClasses;
    private ArrayList<String> musicTracks;

    // Boss assignment map: boss floor depth -> assigned boss class
    private HashMap<Integer, Class<? extends Mob>> bossAssignments;

    // Track tier distribution for weighted selection
    private HashMap<Integer, ArrayList<Class<? extends Mob>>> mobsByTier;

    private RandomizationManager() {
        randomizerRNG = new Random();
        regularLevelClasses = new ArrayList<>();
        bossLevelClasses = new ArrayList<>();
        allMobClasses = new ArrayList<>();
        bossClasses = new ArrayList<>();
        musicTracks = new ArrayList<>();
        bossAssignments = new HashMap<>();
        mobsByTier = new HashMap<>();
        initializePools();
    }

    /**
     * Get or create singleton instance
     */
    public static RandomizationManager get() {
        if (instance == null) {
            instance = new RandomizationManager();
        }
        return instance;
    }

    /**
     * Reset instance (useful for starting new run with different seed)
     */
    public static void reset() {
        instance = null;
    }

    /**
     * Initialize and seed the randomization system from custom run config
     */
    public void initializeFromCustomRun(CustomRunConfig config) {
        randomizationSeed = config.configSeed;
        randomizerRNG = new Random(randomizationSeed);

        // Pre-generate boss assignments for this seed
        generateBossAssignments();
    }

    /**
     * Initialize all available pools for selection
     */
    private void initializePools() {
        // Regular level classes (non-boss floors)
        regularLevelClasses.add(SewerLevel.class);
        regularLevelClasses.add(PrisonLevel.class);
        regularLevelClasses.add(CavesLevel.class);
        regularLevelClasses.add(CityLevel.class);
        regularLevelClasses.add(HallsLevel.class);

        // Boss level classes
        bossLevelClasses.add(SewerBossLevel.class);
        bossLevelClasses.add(PrisonBossLevel.class);
        bossLevelClasses.add(CavesBossLevel.class);
        bossLevelClasses.add(CityBossLevel.class);
        bossLevelClasses.add(HallsBossLevel.class);

        // Boss classes - each can appear on any boss floor
        bossClasses.add(Goo.class);
        bossClasses.add(Tengu.class);
        bossClasses.add(DM300.class);
        bossClasses.add(DwarfKing.class);
        bossClasses.add(YogDzewa.class);

        // All regular mobs organized by difficulty tier
        // Tier 1 (Early game: floors 1-5)
        ArrayList<Class<? extends Mob>> tier1 = new ArrayList<>();
        tier1.add(Rat.class);
        tier1.add(Bat.class);
        tier1.add(Crab.class);
        tier1.add(Gnoll.class);
        mobsByTier.put(1, tier1);

        // Tier 2 (Mid-early: floors 6-10)
        ArrayList<Class<? extends Mob>> tier2 = new ArrayList<>();
        tier2.add(Thief.class);
        tier2.add(Guard.class);
        tier2.add(Shaman.class);
        tier2.add(Swarm.class);
        tier2.add(Wraith.class);
        tier2.add(Piranha.class);
        mobsByTier.put(2, tier2);

        // Tier 3 (Mid: floors 11-15)
        ArrayList<Class<? extends Mob>> tier3 = new ArrayList<>();
        tier3.add(Brute.class);
        tier3.add(Spinner.class);
        tier3.add(Monk.class);
        tier3.add(Eye.class);
        tier3.add(Elemental.class);
        tier3.add(Ghoul.class);
        mobsByTier.put(3, tier3);

        // Tier 4 (Mid-late: floors 16-20)
        ArrayList<Class<? extends Mob>> tier4 = new ArrayList<>();
        tier4.add(Warlock.class);
        tier4.add(Golem.class);
        tier4.add(Succubus.class);
        tier4.add(DM200.class);
        mobsByTier.put(4, tier4);

        // Tier 5 (Late: floors 21-25)
        ArrayList<Class<? extends Mob>> tier5 = new ArrayList<>();
        tier5.add(Warlock.class);
        tier5.add(Mimic.class);
        tier5.add(DM200.class);
        tier5.add(Eye.class);
        mobsByTier.put(5, tier5);

        // Create flat list of all mobs for non-tiered selection
        for (ArrayList<Class<? extends Mob>> tier : mobsByTier.values()) {
            allMobClasses.addAll(tier);
        }

        // Music tracks by floor type
        musicTracks.add("sewerMusic");
        musicTracks.add("prisonMusic");
        musicTracks.add("cavesMusic");
        musicTracks.add("cityMusic");
        musicTracks.add("hallsMusic");
    }

    /**
     * Get difficulty tier for a given floor (1-5, where 1 is easiest)
     * Tier 1: Floors 1-5
     * Tier 2: Floors 6-10
     * Tier 3: Floors 11-15
     * Tier 4: Floors 16-20
     * Tier 5: Floors 21-25
     */
    public int getDifficultyTier(int depth) {
        if (depth <= 5) return 1;
        if (depth <= 10) return 2;
        if (depth <= 15) return 3;
        if (depth <= 20) return 4;
        return 5;
    }

    /**
     * Get a random level class appropriate for the given depth
     * If isBossFloor is true, returns a boss-level variant
     */
    public Class<? extends Level> getRandomLevel(int depth, boolean isBossFloor) {
        if (isBossFloor && !bossLevelClasses.isEmpty()) {
            return bossLevelClasses.get(randomizerRNG.nextInt(bossLevelClasses.size()));
        } else if (!regularLevelClasses.isEmpty()) {
            return regularLevelClasses.get(randomizerRNG.nextInt(regularLevelClasses.size()));
        }
        // Fallback to default level for the depth
        return selectDefaultLevel(depth, isBossFloor);
    }

    /**
     * Get a random pool of enemies appropriate for the given depth
     * Selects enemies within +/- 1 tier of the depth's tier for balanced difficulty
     */
    public ArrayList<Class<? extends Mob>> getRandomMobPool(int depth) {
        int depthTier = getDifficultyTier(depth);
        ArrayList<Class<? extends Mob>> selectedPool = new ArrayList<>();

        // Gather mobs from current tier and adjacent tiers for variety
        int minTier = Math.max(1, depthTier - 1);
        int maxTier = Math.min(5, depthTier + 1);

        for (int tier = minTier; tier <= maxTier; tier++) {
            ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);
            if (tierMobs != null) {
                selectedPool.addAll(tierMobs);
            }
        }

        // Shuffle for variety
        Collections.shuffle(selectedPool, randomizerRNG);

        // Return at least a few mobs for spawning variety
        if (selectedPool.isEmpty()) {
            // Fallback to default mobs for the depth
            return selectDefaultMobPool(depth);
        }

        return selectedPool;
    }

    /**
     * Get a random boss appropriate for the given depth
     * Uses pre-generated assignments to ensure same boss doesn't appear multiple times
     */
    public Class<? extends Mob> getRandomBoss(int depth) {
        // Boss floors are at depths 5, 10, 15, 20, 25
        if (depth != 5 && depth != 10 && depth != 15 && depth != 20 && depth != 25) {
            // Not a boss floor, fallback to a regular mob
            return selectWeightedMob(getDifficultyTier(depth));
        }

        if (bossAssignments.containsKey(depth)) {
            return bossAssignments.get(depth);
        }

        // Fallback to default boss for this depth
        return selectDefaultBoss(depth);
    }

    /**
     * Get a random music track appropriate for the given depth
     */
    public String getRandomMusic(int depth) {
        if (musicTracks.isEmpty()) {
            return "sewerMusic";  // Fallback
        }
        return musicTracks.get(randomizerRNG.nextInt(musicTracks.size()));
    }

    /**
     * Generate boss assignments for this run's seed
     * Ensures each boss appears exactly once across the 5 boss floors
     */
    private void generateBossAssignments() {
        bossAssignments.clear();

        // Create shuffled list of boss classes
        ArrayList<Class<? extends Mob>> shuffledBosses = new ArrayList<>(bossClasses);
        Collections.shuffle(shuffledBosses, randomizerRNG);

        // Assign to boss floors
        int[] bossFloors = {5, 10, 15, 20, 25};
        for (int i = 0; i < bossFloors.length && i < shuffledBosses.size(); i++) {
            bossAssignments.put(bossFloors[i], shuffledBosses.get(i));
        }
    }

    /**
     * Select a weighted random mob from a specific tier
     * Bias selection towards the tier, with some variance
     */
    private Class<? extends Mob> selectWeightedMob(int tier) {
        ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);

        if (tierMobs != null && !tierMobs.isEmpty()) {
            return tierMobs.get(randomizerRNG.nextInt(tierMobs.size()));
        }

        // Fallback to any mob
        if (!allMobClasses.isEmpty()) {
            return allMobClasses.get(randomizerRNG.nextInt(allMobClasses.size()));
        }

        return Rat.class;  // Ultimate fallback
    }

    /**
     * Select the default level class for a given depth (standard progression)
     */
    private Class<? extends Level> selectDefaultLevel(int depth, boolean isBossFloor) {
        if (isBossFloor) {
            if (depth == 5) return SewerBossLevel.class;
            if (depth == 10) return PrisonBossLevel.class;
            if (depth == 15) return CavesBossLevel.class;
            if (depth == 20) return CityBossLevel.class;
            if (depth == 25) return HallsBossLevel.class;
        } else {
            if (depth <= 4) return SewerLevel.class;
            if (depth <= 9) return PrisonLevel.class;
            if (depth <= 14) return CavesLevel.class;
            if (depth <= 19) return CityLevel.class;
            if (depth <= 26) return HallsLevel.class;
        }
        return SewerLevel.class;  // Ultimate fallback
    }

    /**
     * Get default mob pool for a given depth (standard progression)
     */
    private ArrayList<Class<? extends Mob>> selectDefaultMobPool(int depth) {
        ArrayList<Class<? extends Mob>> pool = new ArrayList<>();

        // Add tier-appropriate mobs
        int tier = getDifficultyTier(depth);
        ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);
        if (tierMobs != null) {
            pool.addAll(tierMobs);
        }

        // Add some variety from adjacent tiers
        if (tier > 1) {
            ArrayList<Class<? extends Mob>> lowerTier = mobsByTier.get(tier - 1);
            if (lowerTier != null && !lowerTier.isEmpty()) {
                pool.add(lowerTier.get(randomizerRNG.nextInt(lowerTier.size())));
            }
        }

        if (tier < 5) {
            ArrayList<Class<? extends Mob>> upperTier = mobsByTier.get(tier + 1);
            if (upperTier != null && !upperTier.isEmpty()) {
                pool.add(upperTier.get(randomizerRNG.nextInt(upperTier.size())));
            }
        }

        return pool;
    }

    /**
     * Get default boss for a given depth (standard progression)
     */
    private Class<? extends Mob> selectDefaultBoss(int depth) {
        switch (depth) {
            case 5: return Goo.class;
            case 10: return Tengu.class;
            case 15: return DM300.class;
            case 20: return DwarfKing.class;
            case 25: return YogDzewa.class;
            default: return Goo.class;
        }
    }

    /**
     * Get the current randomization seed
     */
    public long getRandomizationSeed() {
        return randomizationSeed;
    }

    /**
     * Get a copy of the boss assignments for debugging/logging
     */
    public HashMap<Integer, Class<? extends Mob>> getBossAssignments() {
        return new HashMap<>(bossAssignments);
    }

    /**
     * Validate that a constraint is met before spawning an entity
     * Returns true if safe to spawn, false if constraint violated
     */
    public boolean validateConstraint(String constraintType, int depth, Object targetClass) {
        // Add constraint validations as needed
        // Examples: prevent piranhas without water, prevent flying mobs in enclosed areas, etc.
        return true;  // Default: all constraints pass
    }
}
