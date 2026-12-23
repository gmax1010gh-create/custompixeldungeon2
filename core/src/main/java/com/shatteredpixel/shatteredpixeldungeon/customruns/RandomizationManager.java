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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Random;

/**
 * Legacy coordinator facade kept in sync with concrete SPD v4.0.4 mob pools
 * and real Assets.Music tracks (no abstract Shaman/Elemental, no Mimic,
 * no dry-land Piranha, no fake music strings).
 */
public class RandomizationManager {

    private static RandomizationManager instance;

    private Random randomizerRNG;
    private long randomizationSeed;

    private ArrayList<Class<? extends Level>> regularLevelClasses;
    private ArrayList<Class<? extends Level>> bossLevelClasses;
    private ArrayList<Class<? extends Mob>> allMobClasses;
    private ArrayList<Class<? extends Mob>> bossClasses;
    private ArrayList<String> musicTracks;

    private HashMap<Integer, Class<? extends Mob>> bossAssignments;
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

    public static RandomizationManager get() {
        if (instance == null) {
            instance = new RandomizationManager();
        }
        return instance;
    }

    public static void reset() {
        instance = null;
    }

    public void initializeFromCustomRun(CustomRunConfig config) {
        long seed = (config != null && config.configSeed != 0) ? config.configSeed : Dungeon.seed;
        randomizationSeed = seed;
        randomizerRNG = new Random(randomizationSeed);
        generateBossAssignments();
    }

    private void initializePools() {
        // Regular level classes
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

        // Boss classes
        bossClasses.add(Goo.class);
        bossClasses.add(Tengu.class);
        bossClasses.add(DM300.class);
        bossClasses.add(DwarfKing.class);
        bossClasses.add(YogDzewa.class);

        // Tier 1 (Sewers: floors 1-5) — concrete classes only
        ArrayList<Class<? extends Mob>> tier1 = new ArrayList<>();
        tier1.add(Rat.class);
        tier1.add(Snake.class);
        tier1.add(Gnoll.class);
        tier1.add(Crab.class);
        tier1.add(Slime.class);
        tier1.add(Albino.class);
        tier1.add(CausticSlime.class);
        tier1.add(Swarm.class);
        mobsByTier.put(1, tier1);

        // Tier 2 (Prison: floors 6-10) — no Piranha in regular spawns
        ArrayList<Class<? extends Mob>> tier2 = new ArrayList<>();
        tier2.add(Skeleton.class);
        tier2.add(Thief.class);
        tier2.add(Bandit.class);
        tier2.add(DM100.class);
        tier2.add(Guard.class);
        tier2.add(Necromancer.class);
        tier2.add(SpectralNecromancer.class);
        tier2.add(Wraith.class);
        mobsByTier.put(2, tier2);

        // Tier 3 (Caves: floors 11-15) — concrete Shaman subclasses
        ArrayList<Class<? extends Mob>> tier3 = new ArrayList<>();
        tier3.add(Bat.class);
        tier3.add(Brute.class);
        tier3.add(ArmoredBrute.class);
        tier3.add(Shaman.RedShaman.class);
        tier3.add(Shaman.BlueShaman.class);
        tier3.add(Shaman.PurpleShaman.class);
        tier3.add(Spinner.class);
        tier3.add(DM200.class);
        tier3.add(DM201.class);
        tier3.add(HermitCrab.class);
        mobsByTier.put(3, tier3);

        // Tier 4 (City: floors 16-20) — concrete Elemental subclasses
        ArrayList<Class<? extends Mob>> tier4 = new ArrayList<>();
        tier4.add(Ghoul.class);
        tier4.add(Elemental.FireElemental.class);
        tier4.add(Elemental.FrostElemental.class);
        tier4.add(Elemental.ShockElemental.class);
        tier4.add(Elemental.ChaosElemental.class);
        tier4.add(Warlock.class);
        tier4.add(Monk.class);
        tier4.add(Senior.class);
        tier4.add(Golem.class);
        mobsByTier.put(4, tier4);

        // Tier 5 (Halls: floors 21-25) — no Mimic in regular spawns
        ArrayList<Class<? extends Mob>> tier5 = new ArrayList<>();
        tier5.add(Succubus.class);
        tier5.add(Eye.class);
        tier5.add(Scorpio.class);
        tier5.add(Acidic.class);
        tier5.add(RipperDemon.class);
        tier5.add(Elemental.ChaosElemental.class);
        tier5.add(Wraith.class);
        mobsByTier.put(5, tier5);

        for (ArrayList<Class<? extends Mob>> tier : mobsByTier.values()) {
            allMobClasses.addAll(tier);
        }

        // Real SPD v4.0.4 music tracks
        musicTracks.add(Assets.Music.SEWERS_1);
        musicTracks.add(Assets.Music.SEWERS_2);
        musicTracks.add(Assets.Music.SEWERS_3);
        musicTracks.add(Assets.Music.PRISON_1);
        musicTracks.add(Assets.Music.PRISON_2);
        musicTracks.add(Assets.Music.PRISON_3);
        musicTracks.add(Assets.Music.CAVES_1);
        musicTracks.add(Assets.Music.CAVES_2);
        musicTracks.add(Assets.Music.CAVES_3);
        musicTracks.add(Assets.Music.CITY_1);
        musicTracks.add(Assets.Music.CITY_2);
        musicTracks.add(Assets.Music.CITY_3);
        musicTracks.add(Assets.Music.HALLS_1);
        musicTracks.add(Assets.Music.HALLS_2);
        musicTracks.add(Assets.Music.HALLS_3);
    }

    public int getDifficultyTier(int depth) {
        if (depth <= 5) return 1;
        if (depth <= 10) return 2;
        if (depth <= 15) return 3;
        if (depth <= 20) return 4;
        return 5;
    }

    public Class<? extends Level> getRandomLevel(int depth, boolean isBossFloor) {
        if (isBossFloor && !bossLevelClasses.isEmpty()) {
            return bossLevelClasses.get(randomizerRNG.nextInt(bossLevelClasses.size()));
        } else if (!regularLevelClasses.isEmpty()) {
            return regularLevelClasses.get(randomizerRNG.nextInt(regularLevelClasses.size()));
        }
        return selectDefaultLevel(depth, isBossFloor);
    }

    public ArrayList<Class<? extends Mob>> getRandomMobPool(int depth) {
        int depthTier = getDifficultyTier(depth);
        ArrayList<Class<? extends Mob>> selectedPool = new ArrayList<>();

        int minTier = Math.max(1, depthTier - 1);
        int maxTier = Math.min(5, depthTier + 1);

        for (int tier = minTier; tier <= maxTier; tier++) {
            ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);
            if (tierMobs != null) {
                selectedPool.addAll(tierMobs);
            }
        }

        Collections.shuffle(selectedPool, randomizerRNG);

        if (selectedPool.isEmpty()) {
            return selectDefaultMobPool(depth);
        }

        return selectedPool;
    }

    public Class<? extends Mob> getRandomBoss(int depth) {
        if (depth != 5 && depth != 10 && depth != 15 && depth != 20 && depth != 25) {
            return selectWeightedMob(getDifficultyTier(depth));
        }
        if (bossAssignments.containsKey(depth)) {
            return bossAssignments.get(depth);
        }
        return selectDefaultBoss(depth);
    }

    public String getRandomMusic(int depth) {
        if (musicTracks.isEmpty()) {
            return Assets.Music.SEWERS_1;
        }
        return musicTracks.get(randomizerRNG.nextInt(musicTracks.size()));
    }

    private void generateBossAssignments() {
        bossAssignments.clear();
        ArrayList<Class<? extends Mob>> shuffledBosses = new ArrayList<>(bossClasses);
        Collections.shuffle(shuffledBosses, randomizerRNG);

        int[] bossFloors = {5, 10, 15, 20, 25};
        for (int i = 0; i < bossFloors.length && i < shuffledBosses.size(); i++) {
            bossAssignments.put(bossFloors[i], shuffledBosses.get(i));
        }
    }

    private Class<? extends Mob> selectWeightedMob(int tier) {
        ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);
        if (tierMobs != null && !tierMobs.isEmpty()) {
            return tierMobs.get(randomizerRNG.nextInt(tierMobs.size()));
        }
        if (!allMobClasses.isEmpty()) {
            return allMobClasses.get(randomizerRNG.nextInt(allMobClasses.size()));
        }
        return Rat.class;
    }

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
        return SewerLevel.class;
    }

    private ArrayList<Class<? extends Mob>> selectDefaultMobPool(int depth) {
        ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
        int tier = getDifficultyTier(depth);
        ArrayList<Class<? extends Mob>> tierMobs = mobsByTier.get(tier);
        if (tierMobs != null) {
            pool.addAll(tierMobs);
        }
        return pool;
    }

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

    public long getRandomizationSeed() {
        return randomizationSeed;
    }

    public HashMap<Integer, Class<? extends Mob>> getBossAssignments() {
        return new HashMap<>(bossAssignments);
    }

    public boolean validateConstraint(String constraintType, int depth, Object targetClass) {
        return targetClass != Mimic.class && targetClass != Piranha.class && targetClass != PhantomPiranha.class;
    }
}
