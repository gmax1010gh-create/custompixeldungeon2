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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.SurpriseEvents;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * MechanicalRandomizer - Backend for Mechanical Randomization Options.
 *
 * Handles:
 * 1. Random Music Tracks (all real SPD v4.0.4 Assets.Music tracks, looping)
 * 2. Hunger Rate Variance (0.0x = disabled, 1.0x = normal, up to 3.0x)
 * 3. Surprise Events (delegated cleanly to {@link SurpriseEvents})
 * 4. Seed metadata (never leaks Random.pushGenerator onto SPD's global RNG stack!)
 */
public class MechanicalRandomizer {

    private static final String BUNDLE_LOCKED_SEED = "mech_locked_seed";
    private static final String BUNDLE_HAS_LOCKED_SEED = "mech_has_locked_seed";

    public enum MusicTrack {
        SEWERS("theme_sewers", Assets.Music.SEWERS_1),
        SEWERS_2("theme_sewers_2", Assets.Music.SEWERS_2),
        SEWERS_3("theme_sewers_3", Assets.Music.SEWERS_3),
        SEWERS_TENSE("theme_sewers_tense", Assets.Music.SEWERS_TENSE),
        PRISON("theme_prison", Assets.Music.PRISON_1),
        PRISON_2("theme_prison_2", Assets.Music.PRISON_2),
        PRISON_3("theme_prison_3", Assets.Music.PRISON_3),
        PRISON_TENSE("theme_prison_tense", Assets.Music.PRISON_TENSE),
        CAVES("theme_caves", Assets.Music.CAVES_1),
        CAVES_2("theme_caves_2", Assets.Music.CAVES_2),
        CAVES_3("theme_caves_3", Assets.Music.CAVES_3),
        CAVES_TENSE("theme_caves_tense", Assets.Music.CAVES_TENSE),
        CITY("theme_city", Assets.Music.CITY_1),
        CITY_2("theme_city_2", Assets.Music.CITY_2),
        CITY_3("theme_city_3", Assets.Music.CITY_3),
        CITY_TENSE("theme_city_tense", Assets.Music.CITY_TENSE),
        HALLS("theme_halls", Assets.Music.HALLS_1),
        HALLS_2("theme_halls_2", Assets.Music.HALLS_2),
        HALLS_3("theme_halls_3", Assets.Music.HALLS_3),
        HALLS_TENSE("theme_halls_tense", Assets.Music.HALLS_TENSE),
        BOSS_1("theme_boss_sewers", Assets.Music.SEWERS_BOSS),
        BOSS_2("theme_boss_prison", Assets.Music.PRISON_BOSS),
        BOSS_3("theme_boss_caves", Assets.Music.CAVES_BOSS),
        BOSS_3_FINALE("theme_boss_caves_finale", Assets.Music.CAVES_BOSS_FINALE),
        BOSS_4("theme_boss_city", Assets.Music.CITY_BOSS),
        BOSS_4_FINALE("theme_boss_city_finale", Assets.Music.CITY_BOSS_FINALE),
        BOSS_5("theme_boss_halls", Assets.Music.HALLS_BOSS),
        BOSS_5_FINALE("theme_boss_halls_finale", Assets.Music.HALLS_BOSS_FINALE);

        public final String id;
        public final String asset;

        MusicTrack(String id, String asset) {
            this.id = id;
            this.asset = asset;
        }
    }

    // Tracked purely as metadata — NEVER pushed onto SPD's global Random generator stack!
    private static Long lockedSeed = null;

    // ========================================================================
    // RANDOM MUSIC TRACKS
    // ========================================================================

    public static MusicTrack getRandomMusicTrack(int depth, boolean isBossFloor) {
        MusicTrack[] tracks;
        if (isBossFloor) {
            tracks = new MusicTrack[] {
                    MusicTrack.BOSS_1, MusicTrack.BOSS_2, MusicTrack.BOSS_3, MusicTrack.BOSS_3_FINALE,
                    MusicTrack.BOSS_4, MusicTrack.BOSS_4_FINALE, MusicTrack.BOSS_5, MusicTrack.BOSS_5_FINALE
            };
        } else {
            tracks = MusicTrack.values();
        }
        return Random.element(tracks);
    }

    public static String getMusicAsset(MusicTrack track) {
        return track != null ? track.asset : Assets.Music.SEWERS_1;
    }

    public static void applyRandomMusic(int depth, boolean isBossFloor, boolean randomized) {
        if (!randomized) {
            return;
        }
        MusicTrack track = getRandomMusicTrack(depth, isBossFloor);
        Music.INSTANCE.play(track.asset, true);
    }

    public static String getDefaultMusic(int depth, boolean isBossFloor) {
        if (isBossFloor) {
            if (depth == 5) return Assets.Music.SEWERS_BOSS;
            if (depth == 10) return Assets.Music.PRISON_BOSS;
            if (depth == 15) return Assets.Music.CAVES_BOSS;
            if (depth == 20) return Assets.Music.CITY_BOSS;
            if (depth == 25) return Assets.Music.HALLS_BOSS;
        } else {
            if (depth <= 4) return Assets.Music.SEWERS_1;
            if (depth <= 9) return Assets.Music.PRISON_1;
            if (depth <= 14) return Assets.Music.CAVES_1;
            if (depth <= 19) return Assets.Music.CITY_1;
            return Assets.Music.HALLS_1;
        }
        return Assets.Music.SEWERS_1;
    }

    // ========================================================================
    // HUNGER RATE
    // ========================================================================

    /**
     * Returns the deterministic per-floor hunger rate multiplier.
     * When randomHunger is enabled, rolls a seeded value in [0.5x, 2.5x] (step 0.1x) per floor.
     * Never disables hunger (returns 1.0f when disabled).
     */
    public static float getRandomizedHungerRate(CustomRunConfig.RandomizationModifiers rand, long seed, int depth) {
        if (rand == null || !rand.randomHunger) {
            return 1.0f;
        }
        int safeDepth = Math.max(0, depth);
        long mixed = seed ^ (safeDepth * 0x9E3779B97F4A7C15L) ^ 0x517CC1B727220A95L;
        java.util.Random rng = new java.util.Random(mixed);
        int step = rng.nextInt(21); // 0..20 => 0.5x..2.5x
        return Math.round((0.5f + step * 0.1f) * 10f) / 10f;
    }

    /**
     * Returns the deterministic per-floor level size multiplier.
     * When randomLevelSize is enabled, rolls a seeded value in [0.6x, 1.8x] (step 0.1x) per floor.
     * Returns 1.0f when disabled.
     */
    public static float getRandomizedLevelSize(CustomRunConfig.RandomizationModifiers rand, long seed, int depth) {
        if (rand == null || !rand.randomLevelSize) {
            return 1.0f;
        }
        int safeDepth = Math.max(0, depth);
        long mixed = seed ^ (safeDepth * 0x9E3779B97F4A7C15L) ^ 0xBF58476D1CE4E5B9L;
        java.util.Random rng = new java.util.Random(mixed);
        int step = rng.nextInt(13); // 0..12 => 0.6x..1.8x
        return Math.round((0.6f + step * 0.1f) * 10f) / 10f;
    }

    /**
     * Returns the hunger rate multiplier for the current floor (1.0f when toggle is off).
     */
    public static float getHungerMultiplier(CustomRunConfig.RandomizationModifiers rand) {
        return getRandomizedHungerRate(rand, com.shatteredpixel.shatteredpixeldungeon.Dungeon.seed,
                com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth);
    }

    public static float calculateHungerStep(float baseStep, CustomRunConfig.RandomizationModifiers rand) {
        return baseStep * getHungerMultiplier(rand);
    }

    public static String getHungerDescription(float rate) {
        if (rate <= 0.01f) return "Off";
        if (rate < 0.75f) return "Reduced";
        if (rate <= 1.05f) return "Normal";
        if (rate < 1.75f) return "Increased";
        if (rate < 2.5f) return "High";
        return "Extreme";
    }

    // ========================================================================
    // SURPRISE EVENTS (delegated to SurpriseEvents)
    // ========================================================================

    public static void checkForSurpriseEvent(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || rand.randomSurpriseEvents <= 0) {
            return;
        }
        SurpriseEvents.checkOnTurn(hero, rand.randomSurpriseEvents);
    }

    public static void triggerSurpriseEvent(Hero hero) {
        SurpriseEvents.checkOnTurn(hero, 4);
    }

    // ========================================================================
    // SEED METADATA (NO GLOBAL RNG STACK MUTATION)
    // ========================================================================

    public static void lockSeed(long seed) {
        lockedSeed = seed;
    }

    public static void unlockSeed() {
        lockedSeed = null;
    }

    public static boolean isSeedLocked() {
        return lockedSeed != null;
    }

    public static Long getLockedSeed() {
        return lockedSeed;
    }

    public static long generateNewSeed() {
        return Random.Long();
    }

    public static String getSeedDisplayString(long seed) {
        return Long.toHexString(seed).toUpperCase();
    }

    public static long parseSeedString(String seedStr) {
        try {
            return Long.parseUnsignedLong(seedStr, 16);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    // ========================================================================
    // LIFECYCLE & BUNDLING
    // ========================================================================

    public static void initialize(CustomRunConfig config) {
        reset();
        if (config != null && config.randomization != null && config.randomization.lockSeed && config.configSeed != 0) {
            lockSeed(config.configSeed);
        }
    }

    public static void reset() {
        unlockSeed();
        SurpriseEvents.reset();
    }

    public static void storeInBundle(Bundle bundle) {
        if (bundle == null) return;
        bundle.put(BUNDLE_HAS_LOCKED_SEED, lockedSeed != null);
        if (lockedSeed != null) {
            bundle.put(BUNDLE_LOCKED_SEED, lockedSeed);
        }
        SurpriseEvents.storeInBundle(bundle);
    }

    public static void restoreFromBundle(Bundle bundle) {
        if (bundle == null) return;
        if (bundle.contains(BUNDLE_HAS_LOCKED_SEED) && bundle.getBoolean(BUNDLE_HAS_LOCKED_SEED)
                && bundle.contains(BUNDLE_LOCKED_SEED)) {
            lockedSeed = bundle.getLong(BUNDLE_LOCKED_SEED);
        } else {
            lockedSeed = null;
        }
        SurpriseEvents.restoreFromBundle(bundle);
    }

    public static void applyFloorMechanics(int depth, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null) return;
        if (rand.randomMusicTracks) {
            boolean isBoss = DungeonRandomizer.isBossFloor(depth);
            applyRandomMusic(depth, isBoss, true);
        }
    }

    public static String getEventFrequencyDescription(int frequency) {
        switch (frequency) {
            case 0: return "Off";
            case 1: return "Rare";
            case 2: return "Moderate";
            case 3: return "Frequent";
            case 4: return "Constant";
            default: return "Off";
        }
    }
}
