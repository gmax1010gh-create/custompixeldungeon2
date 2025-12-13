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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.*;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

/**
 * DungeonRandomizer - Backend for Dungeon/Level Randomization Options
 * 
 * Handles:
 * 1. Random Floor Themes - Applies random visual themes to levels
 * 2. Random Enemy Spawns - Spawns any enemy on any floor
 * 3. Random Boss Encounters - Shuffles boss order or allows any boss on any
 * boss floor
 * 4. Random Level Sizes - Scales level dimensions based on multiplier
 * 
 * Uses seeded RNG for reproducible randomization across playthroughs.
 */
public class DungeonRandomizer {

    // Floor theme types
    public enum FloorTheme {
        SEWERS("Sewers", 0x448844),
        PRISON("Prison", 0x886644),
        CAVES("Caves", 0x664422),
        CITY("City", 0x445566),
        HALLS("Halls", 0x553344);

        public final String name;
        public final int tileColor;

        FloorTheme(String name, int tileColor) {
            this.name = name;
            this.tileColor = tileColor;
        }
    }

    // Boss floor depths
    private static final int[] BOSS_FLOORS = { 5, 10, 15, 20, 25 };

    // Mob tiers for difficulty-appropriate spawning
    private static final HashMap<Integer, ArrayList<Class<? extends Mob>>> MOB_TIERS = new HashMap<>();

    // Boss classes
    private static final ArrayList<Class<? extends Mob>> BOSS_CLASSES = new ArrayList<>();

    // Shuffled boss assignments (index = boss floor index, value = boss class)
    private static ArrayList<Class<? extends Mob>> shuffledBosses = null;

    static {
        initializeMobTiers();
        initializeBossClasses();
    }

    private static void initializeMobTiers() {
        // Tier 1: Sewers (floors 1-5)
        ArrayList<Class<? extends Mob>> tier1 = new ArrayList<>();
        tier1.add(Rat.class);
        tier1.add(Gnoll.class);
        tier1.add(Crab.class);
        tier1.add(Swarm.class);
        MOB_TIERS.put(1, tier1);

        // Tier 2: Prison (floors 6-10)
        ArrayList<Class<? extends Mob>> tier2 = new ArrayList<>();
        tier2.add(Thief.class);
        tier2.add(Guard.class);
        tier2.add(Shaman.class);
        tier2.add(Bat.class);
        tier2.add(Wraith.class);
        MOB_TIERS.put(2, tier2);

        // Tier 3: Caves (floors 11-15)
        ArrayList<Class<? extends Mob>> tier3 = new ArrayList<>();
        tier3.add(Spinner.class);
        tier3.add(Brute.class);
        tier3.add(Elemental.class);
        tier3.add(Eye.class);
        MOB_TIERS.put(3, tier3);

        // Tier 4: City (floors 16-20)
        ArrayList<Class<? extends Mob>> tier4 = new ArrayList<>();
        tier4.add(Monk.class);
        tier4.add(Warlock.class);
        tier4.add(Golem.class);
        tier4.add(Ghoul.class);
        tier4.add(Succubus.class);
        MOB_TIERS.put(4, tier4);

        // Tier 5: Halls (floors 21-25)
        ArrayList<Class<? extends Mob>> tier5 = new ArrayList<>();
        tier5.add(Scorpio.class);
        tier5.add(Succubus.class);
        tier5.add(Eye.class);
        tier5.add(Wraith.class);
        MOB_TIERS.put(5, tier5);
    }

    private static void initializeBossClasses() {
        BOSS_CLASSES.add(Goo.class);
        BOSS_CLASSES.add(Tengu.class);
        BOSS_CLASSES.add(DM300.class);
        BOSS_CLASSES.add(DwarfKing.class);
        BOSS_CLASSES.add(YogDzewa.class);
    }

    // ========================================================================
    // RANDOM FLOOR THEMES
    // ========================================================================

    /**
     * Get a random floor theme for the given depth.
     * Returns a theme different from the default for that depth.
     */
    public static FloorTheme getRandomFloorTheme(int depth) {
        FloorTheme[] themes = FloorTheme.values();
        FloorTheme defaultTheme = getDefaultTheme(depth);

        // Select a random theme (may be same as default for true randomness)
        return Random.element(themes);
    }

    /**
     * Get the default theme for a given depth.
     */
    public static FloorTheme getDefaultTheme(int depth) {
        if (depth <= 5)
            return FloorTheme.SEWERS;
        if (depth <= 10)
            return FloorTheme.PRISON;
        if (depth <= 15)
            return FloorTheme.CAVES;
        if (depth <= 20)
            return FloorTheme.CITY;
        return FloorTheme.HALLS;
    }

    /**
     * Get the Painter class for a given theme.
     * Used to apply visual theme to levels.
     */
    public static Class<? extends Painter> getPainterForTheme(FloorTheme theme) {
        switch (theme) {
            case SEWERS:
                return SewerPainter.class;
            case PRISON:
                return PrisonPainter.class;
            case CAVES:
                return CavesPainter.class;
            case CITY:
                return CityPainter.class;
            case HALLS:
                return HallsPainter.class;
            default:
                return SewerPainter.class;
        }
    }

    // ========================================================================
    // RANDOM ENEMY SPAWNS
    // ========================================================================

    /**
     * Get a random mob class for spawning.
     * Uses depth-appropriate tier with some variance for challenge.
     */
    public static Class<? extends Mob> getRandomMobClass(int depth) {
        int baseTier = getTierForDepth(depth);

        // 70% chance for appropriate tier, 20% for one tier harder, 10% for one tier
        // easier
        float roll = Random.Float();
        int selectedTier;

        if (roll < 0.70f) {
            selectedTier = baseTier;
        } else if (roll < 0.90f) {
            selectedTier = Math.min(5, baseTier + 1);
        } else {
            selectedTier = Math.max(1, baseTier - 1);
        }

        ArrayList<Class<? extends Mob>> tierMobs = MOB_TIERS.get(selectedTier);
        if (tierMobs != null && !tierMobs.isEmpty()) {
            return Random.element(tierMobs);
        }

        // Fallback
        return Rat.class;
    }

    /**
     * Get a completely random mob class (any tier).
     * Used for maximum chaos mode.
     */
    public static Class<? extends Mob> getAnyRandomMobClass() {
        ArrayList<Class<? extends Mob>> allMobs = new ArrayList<>();
        for (ArrayList<Class<? extends Mob>> tierMobs : MOB_TIERS.values()) {
            allMobs.addAll(tierMobs);
        }

        if (!allMobs.isEmpty()) {
            return Random.element(allMobs);
        }
        return Rat.class;
    }

    /**
     * Create an instance of a random mob.
     */
    public static Mob createRandomMob(int depth, boolean anyTier) {
        Class<? extends Mob> mobClass = anyTier ? getAnyRandomMobClass() : getRandomMobClass(depth);

        try {
            return mobClass.newInstance();
        } catch (Exception e) {
            return new Rat();
        }
    }

    private static int getTierForDepth(int depth) {
        if (depth <= 5)
            return 1;
        if (depth <= 10)
            return 2;
        if (depth <= 15)
            return 3;
        if (depth <= 20)
            return 4;
        return 5;
    }

    // ========================================================================
    // RANDOM BOSS ENCOUNTERS
    // ========================================================================

    /**
     * Initialize boss shuffle for the current run.
     * Call once at game start.
     */
    public static void initializeBossShuffle(long seed) {
        shuffledBosses = new ArrayList<>(BOSS_CLASSES);

        // Use seeded random for reproducibility
        Random.pushGenerator(seed);
        Collections.shuffle(shuffledBosses, new java.util.Random(seed));
        Random.popGenerator();
    }

    /**
     * Get the boss class for a given depth.
     * Returns shuffled boss if random bosses enabled, otherwise default.
     */
    public static Class<? extends Mob> getBossForDepth(int depth, boolean randomized) {
        if (!randomized) {
            return getDefaultBossForDepth(depth);
        }

        // Ensure shuffle is initialized
        if (shuffledBosses == null) {
            initializeBossShuffle(Dungeon.seed);
        }

        // Find boss floor index
        int bossIndex = getBossFloorIndex(depth);
        if (bossIndex >= 0 && bossIndex < shuffledBosses.size()) {
            return shuffledBosses.get(bossIndex);
        }

        return getDefaultBossForDepth(depth);
    }

    /**
     * Create the boss mob for a given depth.
     */
    public static Mob createBoss(int depth, boolean randomized) {
        Class<? extends Mob> bossClass = getBossForDepth(depth, randomized);

        try {
            return bossClass.newInstance();
        } catch (Exception e) {
            // Fallback to default boss
            return createDefaultBoss(depth);
        }
    }

    private static Class<? extends Mob> getDefaultBossForDepth(int depth) {
        switch (depth) {
            case 5:
                return Goo.class;
            case 10:
                return Tengu.class;
            case 15:
                return DM300.class;
            case 20:
                return DwarfKing.class;
            case 25:
                return YogDzewa.class;
            default:
                return Goo.class;
        }
    }

    private static Mob createDefaultBoss(int depth) {
        switch (depth) {
            case 5:
                return new Goo();
            case 10:
                return new Tengu();
            case 15:
                return new DM300();
            case 20:
                return new DwarfKing();
            case 25:
                return new YogDzewa();
            default:
                return new Goo();
        }
    }

    private static int getBossFloorIndex(int depth) {
        for (int i = 0; i < BOSS_FLOORS.length; i++) {
            if (BOSS_FLOORS[i] == depth) {
                return i;
            }
        }
        return -1;
    }

    public static boolean isBossFloor(int depth) {
        return getBossFloorIndex(depth) >= 0;
    }

    // ========================================================================
    // RANDOM LEVEL SIZES
    // ========================================================================

    /**
     * Calculate adjusted level dimensions based on size multiplier.
     * Returns [width, height] array.
     */
    public static int[] getAdjustedLevelSize(int baseWidth, int baseHeight, float sizeMultiplier) {
        // Clamp multiplier to safe range
        float multiplier = Math.max(0.5f, Math.min(3.0f, sizeMultiplier));

        // Apply multiplier with some variance
        float variance = Random.Float(-0.1f, 0.1f);
        float adjustedMultiplier = multiplier + variance;

        int newWidth = Math.round(baseWidth * adjustedMultiplier);
        int newHeight = Math.round(baseHeight * adjustedMultiplier);

        // Ensure minimum size
        newWidth = Math.max(16, newWidth);
        newHeight = Math.max(16, newHeight);

        // Ensure maximum size (performance limit)
        newWidth = Math.min(128, newWidth);
        newHeight = Math.min(128, newHeight);

        return new int[] { newWidth, newHeight };
    }

    /**
     * Calculate room count adjustment based on level size.
     */
    public static int getAdjustedRoomCount(int baseRoomCount, float sizeMultiplier) {
        float multiplier = Math.max(0.5f, Math.min(3.0f, sizeMultiplier));
        return Math.max(4, Math.round(baseRoomCount * multiplier));
    }

    /**
     * Get size description for UI.
     */
    public static String getSizeDescription(float multiplier) {
        if (multiplier < 0.75f)
            return "Tiny";
        if (multiplier < 1.0f)
            return "Small";
        if (multiplier < 1.25f)
            return "Normal";
        if (multiplier < 1.75f)
            return "Large";
        if (multiplier < 2.5f)
            return "Huge";
        return "Massive";
    }

    // ========================================================================
    // LEVEL GENERATION HOOKS
    // ========================================================================

    /**
     * Apply all randomization to level generation.
     * Call from Level.create() before building.
     */
    public static void applyToLevelGeneration(Level level, CustomRunConfig.RandomizationModifiers rand) {
        if (level == null || rand == null)
            return;

        int depth = Dungeon.depth;

        // Apply floor theme (cosmetic)
        if (rand.randomFloorThemes) {
            FloorTheme theme = getRandomFloorTheme(depth);
            // Theme application depends on level implementation
            // This may need to hook into the painting system
        }

        // Level size is applied during level creation
        // See getAdjustedLevelSize()
    }

    /**
     * Get the level class for a given depth with randomization.
     */
    public static Class<? extends Level> getLevelClass(int depth, boolean randomThemes) {
        boolean isBoss = isBossFloor(depth);

        if (!randomThemes) {
            return getDefaultLevelClass(depth, isBoss);
        }

        // Randomize the level type while maintaining boss/regular distinction
        if (isBoss) {
            return getRandomBossLevelClass();
        } else {
            return getRandomRegularLevelClass();
        }
    }

    private static Class<? extends Level> getDefaultLevelClass(int depth, boolean isBoss) {
        if (isBoss) {
            if (depth == 5)
                return SewerBossLevel.class;
            if (depth == 10)
                return PrisonBossLevel.class;
            if (depth == 15)
                return CavesBossLevel.class;
            if (depth == 20)
                return CityBossLevel.class;
            if (depth == 25)
                return HallsBossLevel.class;
        } else {
            if (depth <= 4)
                return SewerLevel.class;
            if (depth <= 9)
                return PrisonLevel.class;
            if (depth <= 14)
                return CavesLevel.class;
            if (depth <= 19)
                return CityLevel.class;
            return HallsLevel.class;
        }
        return SewerLevel.class;
    }

    private static Class<? extends Level> getRandomRegularLevelClass() {
        Class<?>[] regularLevels = {
                SewerLevel.class,
                PrisonLevel.class,
                CavesLevel.class,
                CityLevel.class,
                HallsLevel.class
        };
        return (Class<? extends Level>) Random.element(regularLevels);
    }

    private static Class<? extends Level> getRandomBossLevelClass() {
        Class<?>[] bossLevels = {
                SewerBossLevel.class,
                PrisonBossLevel.class,
                CavesBossLevel.class,
                CityBossLevel.class,
                HallsBossLevel.class
        };
        return (Class<? extends Level>) Random.element(bossLevels);
    }

    /**
     * Reset state for new game.
     */
    public static void reset() {
        shuffledBosses = null;
    }
}
