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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.levels.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.*;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

/**
 * DungeonRandomizer - Deterministic Backend for Dungeon/Level Randomization (SPD v4.0.4).
 *
 * Provides cohesive ThemeBundles (paired tiles + water + music + biomeIndex),
 * all-real SPD v4.0.4 music tracks, concrete-only mob pools (no abstract Shaman/Elemental,
 * no Mimic, aquatic Piranha/PhantomPiranha gated on allowAquatic), smooth depth-based stat
 * scaling, concrete trap pools, champion/rare alt variants, and deterministic boss level shuffles.
 */
public class DungeonRandomizer {

    /** Cohesive visual + audio theme for a dungeon floor. */
    public static class ThemeBundle {
        public final String tilesTex;
        public final String waterTex;
        public final String musicTrack;
        public final int biomeIndex;

        public ThemeBundle(String tilesTex, String waterTex, String musicTrack, int biomeIndex) {
            this.tilesTex = tilesTex;
            this.waterTex = waterTex;
            this.musicTrack = musicTrack;
            this.biomeIndex = biomeIndex;
        }
    }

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

    private static final int[] BOSS_FLOORS = { 5, 10, 15, 20, 25 };

    private static final String[] ALL_MUSIC_TRACKS = {
            Assets.Music.SEWERS_1, Assets.Music.SEWERS_2, Assets.Music.SEWERS_3, Assets.Music.SEWERS_TENSE, Assets.Music.SEWERS_BOSS,
            Assets.Music.PRISON_1, Assets.Music.PRISON_2, Assets.Music.PRISON_3, Assets.Music.PRISON_TENSE, Assets.Music.PRISON_BOSS,
            Assets.Music.CAVES_1, Assets.Music.CAVES_2, Assets.Music.CAVES_3, Assets.Music.CAVES_TENSE, Assets.Music.CAVES_BOSS, Assets.Music.CAVES_BOSS_FINALE,
            Assets.Music.CITY_1, Assets.Music.CITY_2, Assets.Music.CITY_3, Assets.Music.CITY_TENSE, Assets.Music.CITY_BOSS, Assets.Music.CITY_BOSS_FINALE,
            Assets.Music.HALLS_1, Assets.Music.HALLS_2, Assets.Music.HALLS_3, Assets.Music.HALLS_TENSE, Assets.Music.HALLS_BOSS, Assets.Music.HALLS_BOSS_FINALE
    };

    private static final ThemeBundle[] THEME_BUNDLES = {
            new ThemeBundle(Assets.Environment.TILES_SEWERS, Assets.Environment.WATER_SEWERS, Assets.Music.SEWERS_1, 0),
            new ThemeBundle(Assets.Environment.TILES_PRISON, Assets.Environment.WATER_PRISON, Assets.Music.PRISON_1, 1),
            new ThemeBundle(Assets.Environment.TILES_CAVES, Assets.Environment.WATER_CAVES, Assets.Music.CAVES_1, 2),
            new ThemeBundle(Assets.Environment.TILES_CITY, Assets.Environment.WATER_CITY, Assets.Music.CITY_1, 3),
            new ThemeBundle(Assets.Environment.TILES_HALLS, Assets.Environment.WATER_HALLS, Assets.Music.HALLS_1, 4),
            new ThemeBundle(Assets.Environment.TILES_CAVES_CRYSTAL, Assets.Environment.WATER_CAVES, Assets.Music.CAVES_2, 5),
            new ThemeBundle(Assets.Environment.TILES_CAVES_GNOLL, Assets.Environment.WATER_CAVES, Assets.Music.CAVES_3, 6)
    };

    private static final HashMap<Integer, ArrayList<Class<? extends Mob>>> MOB_TIERS = new HashMap<>();
    private static final ArrayList<Class<? extends Mob>> AQUATIC_MOBS = new ArrayList<>();
    private static final ArrayList<Class<? extends Mob>> BOSS_CLASSES = new ArrayList<>();
    private static final HashMap<Class<? extends Mob>, Class<? extends Mob>> RARE_VARIANTS = new HashMap<>();
    private static final HashMap<Integer, ArrayList<Class<? extends Trap>>> TRAP_TIERS = new HashMap<>();
    private static final ArrayList<Class<? extends Level>> BOSS_LEVEL_CLASSES = new ArrayList<>();

    static {
        // Tier 1: Sewers (depths 1-5) — concrete classes only
        ArrayList<Class<? extends Mob>> tier1 = new ArrayList<>();
        tier1.add(Rat.class);
        tier1.add(Snake.class);
        tier1.add(Gnoll.class);
        tier1.add(Crab.class);
        tier1.add(Slime.class);
        tier1.add(Albino.class);
        tier1.add(CausticSlime.class);
        tier1.add(Swarm.class);
        MOB_TIERS.put(1, tier1);

        // Tier 2: Prison (depths 6-10)
        ArrayList<Class<? extends Mob>> tier2 = new ArrayList<>();
        tier2.add(Skeleton.class);
        tier2.add(Thief.class);
        tier2.add(Bandit.class);
        tier2.add(DM100.class);
        tier2.add(Guard.class);
        tier2.add(Necromancer.class);
        tier2.add(SpectralNecromancer.class);
        tier2.add(Wraith.class);
        MOB_TIERS.put(2, tier2);

        // Tier 3: Caves (depths 11-15) — concrete Shaman subclasses only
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
        MOB_TIERS.put(3, tier3);

        // Tier 4: City (depths 16-20) — concrete Elemental subclasses only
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
        MOB_TIERS.put(4, tier4);

        // Tier 5: Halls (depths 21-25)
        ArrayList<Class<? extends Mob>> tier5 = new ArrayList<>();
        tier5.add(Succubus.class);
        tier5.add(Eye.class);
        tier5.add(Scorpio.class);
        tier5.add(Acidic.class);
        tier5.add(RipperDemon.class);
        tier5.add(Elemental.ChaosElemental.class);
        tier5.add(Wraith.class);
        MOB_TIERS.put(5, tier5);

        // Aquatic-only mobs (excluded unless allowAquatic == true)
        AQUATIC_MOBS.add(Piranha.class);
        AQUATIC_MOBS.add(PhantomPiranha.class);

        // Bosses
        BOSS_CLASSES.add(Goo.class);
        BOSS_CLASSES.add(Tengu.class);
        BOSS_CLASSES.add(DM300.class);
        BOSS_CLASSES.add(DwarfKing.class);
        BOSS_CLASSES.add(YogDzewa.class);

        BOSS_LEVEL_CLASSES.add(SewerBossLevel.class);
        BOSS_LEVEL_CLASSES.add(PrisonBossLevel.class);
        BOSS_LEVEL_CLASSES.add(CavesBossLevel.class);
        BOSS_LEVEL_CLASSES.add(CityBossLevel.class);
        BOSS_LEVEL_CLASSES.add(HallsBossLevel.class);

        // Rare alt variant mappings
        RARE_VARIANTS.put(Rat.class, Albino.class);
        RARE_VARIANTS.put(Slime.class, CausticSlime.class);
        RARE_VARIANTS.put(Crab.class, HermitCrab.class);
        RARE_VARIANTS.put(Thief.class, Bandit.class);
        RARE_VARIANTS.put(Necromancer.class, SpectralNecromancer.class);
        RARE_VARIANTS.put(Brute.class, ArmoredBrute.class);
        RARE_VARIANTS.put(DM200.class, DM201.class);
        RARE_VARIANTS.put(Monk.class, Senior.class);
        RARE_VARIANTS.put(Scorpio.class, Acidic.class);
        RARE_VARIANTS.put(Piranha.class, PhantomPiranha.class);
        RARE_VARIANTS.put(Elemental.FireElemental.class, Elemental.ChaosElemental.class);

        // Concrete SPD v4.0.4 Trap pools
        ArrayList<Class<? extends Trap>> earlyTraps = new ArrayList<>();
        earlyTraps.add(AlarmTrap.class);
        earlyTraps.add(BurningTrap.class);
        earlyTraps.add(ChillingTrap.class);
        earlyTraps.add(FlockTrap.class);
        earlyTraps.add(GeyserTrap.class);
        earlyTraps.add(GrippingTrap.class);
        earlyTraps.add(OozeTrap.class);
        earlyTraps.add(ShockingTrap.class);
        earlyTraps.add(TeleportationTrap.class);
        earlyTraps.add(ToxicTrap.class);
        earlyTraps.add(WornDartTrap.class);
        TRAP_TIERS.put(1, earlyTraps);

        ArrayList<Class<? extends Trap>> midTraps = new ArrayList<>();
        midTraps.add(BlazingTrap.class);
        midTraps.add(ConfusionTrap.class);
        midTraps.add(CorrosionTrap.class);
        midTraps.add(CursingTrap.class);
        midTraps.add(ExplosiveTrap.class);
        midTraps.add(FlashingTrap.class);
        midTraps.add(FrostTrap.class);
        midTraps.add(GatewayTrap.class);
        midTraps.add(PoisonDartTrap.class);
        midTraps.add(RockfallTrap.class);
        midTraps.add(StormTrap.class);
        midTraps.add(SummoningTrap.class);
        midTraps.add(WeakeningTrap.class);
        TRAP_TIERS.put(2, midTraps);

        ArrayList<Class<? extends Trap>> lateTraps = new ArrayList<>();
        lateTraps.add(DisarmingTrap.class);
        lateTraps.add(DisintegrationTrap.class);
        lateTraps.add(DistortionTrap.class);
        lateTraps.add(GrimTrap.class);
        lateTraps.add(GuardianTrap.class);
        lateTraps.add(PitfallTrap.class);
        lateTraps.add(WarpingTrap.class);
        TRAP_TIERS.put(3, lateTraps);
    }

    private long seed;
    private ArrayList<Class<? extends Mob>> bossOrder;
    private ArrayList<Class<? extends Level>> bossLevelOrder;

    // Legacy static state kept in sync for static callers
    private static ArrayList<Class<? extends Mob>> shuffledBosses = null;
    private static long staticSeed = 0L;

    public DungeonRandomizer() {
        this(0L);
    }

    public DungeonRandomizer(long seed) {
        initialize(seed);
    }

    public void initialize(long seed) {
        this.seed = seed;
        this.bossOrder = new ArrayList<>(BOSS_CLASSES);
        Collections.shuffle(this.bossOrder, new Random(seed ^ 0xB055C1A5L));
        this.bossLevelOrder = new ArrayList<>(BOSS_LEVEL_CLASSES);
        Collections.shuffle(this.bossLevelOrder, new Random(seed ^ 0xB0551E7EL));

        staticSeed = seed;
        shuffledBosses = new ArrayList<>(this.bossOrder);
    }

    public void resetInstance() {
        this.seed = 0L;
        this.bossOrder = null;
        this.bossLevelOrder = null;
    }

    // ========================================================================
    // COHESIVE THEME BUNDLES & MUSIC
    // ========================================================================

    /**
     * Returns a cohesive paired (tilesTex, waterTex, musicTrack, biomeIndex) bundle
     * deterministically from (seed, depth). Supports Sewer, Prison, Caves, City, Halls,
     * Crystal Caves (Mining), and Gnoll Caves (Vault).
     */
    public ThemeBundle getThemeForDepth(int depth) {
        Random rng = new Random(seed ^ (depth * 0x9E3779B97F4A7C15L) ^ 0x7E4E5L);
        ThemeBundle base = THEME_BUNDLES[rng.nextInt(THEME_BUNDLES.length)];
        String music = getMusicForBiome(base.biomeIndex, depth, rng);
        return new ThemeBundle(base.tilesTex, base.waterTex, music, base.biomeIndex);
    }

    private String getMusicForBiome(int biomeIndex, int depth, Random rng) {
        if (isBossFloor(depth)) {
            switch (biomeIndex) {
                case 0: return Assets.Music.SEWERS_BOSS;
                case 1: return Assets.Music.PRISON_BOSS;
                case 2:
                case 5:
                case 6: return Assets.Music.CAVES_BOSS;
                case 3: return Assets.Music.CITY_BOSS;
                case 4: return Assets.Music.HALLS_BOSS;
            }
        }
        switch (biomeIndex) {
            case 0: return pick(rng, Assets.Music.SEWERS_1, Assets.Music.SEWERS_2, Assets.Music.SEWERS_3);
            case 1: return pick(rng, Assets.Music.PRISON_1, Assets.Music.PRISON_2, Assets.Music.PRISON_3);
            case 2:
            case 5:
            case 6: return pick(rng, Assets.Music.CAVES_1, Assets.Music.CAVES_2, Assets.Music.CAVES_3);
            case 3: return pick(rng, Assets.Music.CITY_1, Assets.Music.CITY_2, Assets.Music.CITY_3);
            case 4:
            default: return pick(rng, Assets.Music.HALLS_1, Assets.Music.HALLS_2, Assets.Music.HALLS_3);
        }
    }

    /**
     * Picks any real SPD v4.0.4 Assets.Music track deterministically for (seed, depth, branch).
     */
    public String getRandomMusicTrack(int depth, int branch) {
        Random rng = new Random(seed ^ (depth * 0x517CC1B727220A95L) ^ (branch * 0x2545F4914F6CDD1DL));
        return ALL_MUSIC_TRACKS[rng.nextInt(ALL_MUSIC_TRACKS.length)];
    }

    private static String pick(Random rng, String... options) {
        return options[rng.nextInt(options.length)];
    }

    // ========================================================================
    // CONCRETE MOB POOLS & STAT SCALING
    // ========================================================================

    public Class<? extends Mob> getRandomMobClass(int depth, boolean allowAquatic) {
        Random rng = new Random(seed ^ (depth * 0xBF58476D1CE4E5B9L) ^ com.watabou.utils.Random.Long());
        return pickRandomMobClass(depth, allowAquatic, rng);
    }

    private Class<? extends Mob> pickRandomMobClass(int depth, boolean allowAquatic, Random rng) {
        int baseTier = getTierForDepth(depth);
        float roll = rng.nextFloat();
        int selectedTier;
        if (roll < 0.55f) {
            selectedTier = baseTier;
        } else if (roll < 0.78f) {
            selectedTier = Math.min(5, baseTier + 1);
        } else if (roll < 0.92f) {
            selectedTier = Math.max(1, baseTier - 1);
        } else {
            selectedTier = 1 + rng.nextInt(5);
        }

        ArrayList<Class<? extends Mob>> pool = new ArrayList<>(MOB_TIERS.get(selectedTier));
        if (allowAquatic && rng.nextFloat() < 0.15f) {
            pool.addAll(AQUATIC_MOBS);
        }
        return pool.get(rng.nextInt(pool.size()));
    }

    /**
     * Smooth depth-based stat scale factor so out-of-depth mobs or shuffled bosses
     * are balanced fairly to {@code targetDepth}.
     */
    public float getMobStatScale(Class<? extends Mob> mobClass, int targetDepth) {
        if (mobClass == null) {
            return 1.0f;
        }
        int baseDepth = estimateMobBaseDepth(mobClass);
        int clampedTarget = Math.max(1, Math.min(26, targetDepth));
        float ratio = (clampedTarget + 2.5f) / (baseDepth + 2.5f);
        // Smooth damping so high-depth mobs stay scary but winnable, and early mobs stay threatening
        float scaled = (float) Math.pow(ratio, 0.72);
        return Math.max(0.35f, Math.min(3.5f, scaled));
    }

    public static int estimateMobBaseDepth(Class<? extends Mob> cls) {
        // Bosses
        if (cls == Goo.class) return 5;
        if (cls == Tengu.class) return 10;
        if (cls == DM300.class) return 15;
        if (cls == DwarfKing.class) return 20;
        if (cls == YogDzewa.class) return 25;

        // Tier 1 (Sewers)
        if (cls == Rat.class || cls == Snake.class || cls == Albino.class) return 2;
        if (cls == Gnoll.class || cls == Slime.class || cls == CausticSlime.class) return 3;
        if (cls == Crab.class || cls == HermitCrab.class || cls == Swarm.class) return 4;

        // Tier 2 (Prison)
        if (cls == Skeleton.class || cls == Thief.class || cls == Bandit.class) return 7;
        if (cls == DM100.class || cls == Guard.class) return 8;
        if (cls == Necromancer.class || cls == SpectralNecromancer.class || cls == Wraith.class) return 9;

        // Tier 3 (Caves)
        if (cls == Bat.class) return 11;
        if (cls == Brute.class || cls == ArmoredBrute.class) return 12;
        if (cls == Shaman.RedShaman.class || cls == Shaman.BlueShaman.class || cls == Shaman.PurpleShaman.class) return 13;
        if (cls == Spinner.class || cls == DM200.class || cls == DM201.class) return 14;

        // Tier 4 (City)
        if (cls == Ghoul.class) return 16;
        if (cls == Elemental.FireElemental.class || cls == Elemental.FrostElemental.class
                || cls == Elemental.ShockElemental.class || cls == Elemental.ChaosElemental.class) return 17;
        if (cls == Warlock.class || cls == Monk.class || cls == Senior.class) return 18;
        if (cls == Golem.class) return 19;

        // Tier 5 (Halls)
        if (cls == RipperDemon.class || cls == Succubus.class) return 22;
        if (cls == Eye.class) return 23;
        if (cls == Scorpio.class || cls == Acidic.class) return 24;

        return 10;
    }

    // ========================================================================
    // TRAPS & CHAMPION VARIANTS
    // ========================================================================

    public Class<? extends Trap> getRandomTrapClass(int depth) {
        int maxTier = depth <= 5 ? 1 : (depth <= 15 ? 2 : 3);
        ArrayList<Class<? extends Trap>> pool = new ArrayList<>();
        for (int t = 1; t <= maxTier; t++) {
            pool.addAll(TRAP_TIERS.get(t));
        }
        // Small chance of next-tier trap for spice
        if (maxTier < 3 && com.watabou.utils.Random.Float() < 0.2f) {
            pool.addAll(TRAP_TIERS.get(maxTier + 1));
        }
        return pool.get(com.watabou.utils.Random.Int(pool.size()));
    }

    /**
     * Picks a rare v4.0.4 alt variant for {@code baseClass} when one exists, or returns {@code baseClass}.
     */
    public Class<? extends Mob> pickChampionVariant(Class<? extends Mob> baseClass, Random rng) {
        if (baseClass == null) {
            return Rat.class;
        }
        Class<? extends Mob> variant = RARE_VARIANTS.get(baseClass);
        if (variant != null && (rng == null || rng.nextFloat() < 0.6f)) {
            return variant;
        }
        return baseClass;
    }

    /**
     * Safely attaches a random SPD v4.0.4 ChampionEnemy buff to {@code mob}.
     */
    public static void applyChampionBuff(Mob mob, Random rng) {
        if (mob == null || mob.properties().contains(com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS)) {
            return;
        }
        Class<? extends ChampionEnemy>[] buffs = new Class[] {
                ChampionEnemy.Blazing.class,
                ChampionEnemy.Projecting.class,
                ChampionEnemy.AntiMagic.class,
                ChampionEnemy.Giant.class,
                ChampionEnemy.Blessed.class,
                ChampionEnemy.Growing.class
        };
        int idx = (rng != null) ? rng.nextInt(buffs.length) : com.watabou.utils.Random.Int(buffs.length);
        Buff.affect(mob, buffs[idx]);
    }

    // ========================================================================
    // SHUFFLED BOSS LEVELS & BOSSES
    // ========================================================================

    public List<Class<? extends Level>> getShuffledBossLevels() {
        if (bossLevelOrder == null || bossLevelOrder.isEmpty()) {
            initialize(seed != 0L ? seed : Dungeon.seed);
        }
        return new ArrayList<>(bossLevelOrder);
    }

    public static void initializeBossShuffle(long seed) {
        staticSeed = seed;
        shuffledBosses = new ArrayList<>(BOSS_CLASSES);
        Collections.shuffle(shuffledBosses, new Random(seed ^ 0xB055C1A5L));
    }

    public static Class<? extends Mob> getBossForDepth(int depth, boolean randomized) {
        if (!randomized) {
            return getDefaultBossForDepth(depth);
        }
        if (shuffledBosses == null) {
            initializeBossShuffle(Dungeon.seed);
        }
        int bossIndex = getBossFloorIndex(depth);
        if (bossIndex >= 0 && bossIndex < shuffledBosses.size()) {
            return shuffledBosses.get(bossIndex);
        }
        return getDefaultBossForDepth(depth);
    }

    public static Mob createBoss(int depth, boolean randomized) {
        Class<? extends Mob> bossClass = getBossForDepth(depth, randomized);
        Mob mob = Reflection.newInstance(bossClass);
        return mob != null ? mob : createDefaultBoss(depth);
    }

    // ========================================================================
    // STATIC BACKWARD-COMPATIBILITY HELPERS
    // ========================================================================

    public static FloorTheme getRandomFloorTheme(int depth) {
        FloorTheme[] themes = FloorTheme.values();
        return com.watabou.utils.Random.element(themes);
    }

    public static FloorTheme getDefaultTheme(int depth) {
        if (depth <= 5) return FloorTheme.SEWERS;
        if (depth <= 10) return FloorTheme.PRISON;
        if (depth <= 15) return FloorTheme.CAVES;
        if (depth <= 20) return FloorTheme.CITY;
        return FloorTheme.HALLS;
    }

    public static Class<? extends Painter> getPainterForTheme(FloorTheme theme) {
        switch (theme) {
            case SEWERS: return SewerPainter.class;
            case PRISON: return PrisonPainter.class;
            case CAVES: return CavesPainter.class;
            case CITY: return CityPainter.class;
            case HALLS: return HallsPainter.class;
            default: return SewerPainter.class;
        }
    }

    public static Class<? extends Mob> getRandomMobClass(int depth) {
        return new DungeonRandomizer(staticSeed != 0L ? staticSeed : Dungeon.seed).getRandomMobClass(depth, false);
    }

    public static Class<? extends Mob> getAnyRandomMobClass() {
        List<Class<? extends Mob>> all = new ArrayList<>();
        for (ArrayList<Class<? extends Mob>> list : MOB_TIERS.values()) {
            all.addAll(list);
        }
        return all.isEmpty() ? Rat.class : com.watabou.utils.Random.element(all);
    }

    public static Mob createRandomMob(int depth, boolean anyTier) {
        Class<? extends Mob> cls = anyTier ? getAnyRandomMobClass() : getRandomMobClass(depth);
        Mob mob = Reflection.newInstance(cls);
        return mob != null ? mob : new Rat();
    }

    public static int getTierForDepth(int depth) {
        if (depth <= 5) return 1;
        if (depth <= 10) return 2;
        if (depth <= 15) return 3;
        if (depth <= 20) return 4;
        return 5;
    }

    public static int[] getAdjustedLevelSize(int baseWidth, int baseHeight, float sizeMultiplier) {
        float multiplier = Math.max(0.6f, Math.min(2.0f, sizeMultiplier));
        int newWidth = Math.max(16, Math.min(96, Math.round(baseWidth * multiplier)));
        int newHeight = Math.max(16, Math.min(96, Math.round(baseHeight * multiplier)));
        return new int[] { newWidth, newHeight };
    }

    public static int getAdjustedRoomCount(int baseRoomCount, float sizeMultiplier) {
        float multiplier = Math.max(0.6f, Math.min(2.0f, sizeMultiplier));
        return Math.max(4, Math.round(baseRoomCount * multiplier));
    }

    public static String getSizeDescription(float multiplier) {
        if (multiplier < 0.75f) return "Compact";
        if (multiplier < 0.95f) return "Small";
        if (multiplier <= 1.05f) return "Normal";
        if (multiplier < 1.45f) return "Large";
        if (multiplier < 1.85f) return "Huge";
        return "Massive";
    }

    public static void applyToLevelGeneration(Level level, CustomRunConfig.RandomizationModifiers rand) {
        // Level hooks now consume getThemeForDepth / getRandomTrapClass / getAdjustedRoomCount directly.
    }

    public static Class<? extends Level> getLevelClass(int depth, boolean randomThemes) {
        boolean isBoss = isBossFloor(depth);
        if (!randomThemes) {
            return getDefaultLevelClass(depth, isBoss);
        }
        if (isBoss) {
            return BOSS_LEVEL_CLASSES.get(com.watabou.utils.Random.Int(BOSS_LEVEL_CLASSES.size()));
        }
        List<Class<? extends Level>> regulars = Arrays.asList(
                SewerLevel.class, PrisonLevel.class, CavesLevel.class, CityLevel.class, HallsLevel.class);
        return regulars.get(com.watabou.utils.Random.Int(regulars.size()));
    }

    public static boolean isBossFloor(int depth) {
        return getBossFloorIndex(depth) >= 0;
    }

    private static int getBossFloorIndex(int depth) {
        for (int i = 0; i < BOSS_FLOORS.length; i++) {
            if (BOSS_FLOORS[i] == depth) return i;
        }
        return -1;
    }

    private static Class<? extends Mob> getDefaultBossForDepth(int depth) {
        switch (depth) {
            case 5: return Goo.class;
            case 10: return Tengu.class;
            case 15: return DM300.class;
            case 20: return DwarfKing.class;
            case 25: return YogDzewa.class;
            default: return Goo.class;
        }
    }

    private static Mob createDefaultBoss(int depth) {
        switch (depth) {
            case 5: return new Goo();
            case 10: return new Tengu();
            case 15: return new DM300();
            case 20: return new DwarfKing();
            case 25: return new YogDzewa();
            default: return new Goo();
        }
    }

    private static Class<? extends Level> getDefaultLevelClass(int depth, boolean isBoss) {
        if (isBoss) {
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
            return HallsLevel.class;
        }
        return SewerLevel.class;
    }

    public static void reset() {
        shuffledBosses = null;
        staticSeed = 0L;
    }
}
