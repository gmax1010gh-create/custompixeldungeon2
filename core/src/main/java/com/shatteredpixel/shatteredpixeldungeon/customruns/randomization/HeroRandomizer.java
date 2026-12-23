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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.watabou.utils.Reflection;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;

/**
 * HeroRandomizer - Deterministic Backend for Hero Randomization Options.
 *
 * Handles (across all 6 SPD v4.0.4 classes including DUELIST & CLERIC):
 * 1. Random Starting Class (respects optional unlockedOnly filter)
 * 2. Random Starting Gear (preserves class identity items when requested, keeps quickslots clean)
 * 3. Real Talent Tree Shuffle (swaps Talent definitions across all 6 classes per tier)
 * 4. Fair Random Hero Stats (HP, STR, ATK/DEF skill, speed)
 */
public class HeroRandomizer {

    private long seed;

    public HeroRandomizer() {
        this(0L);
    }

    public HeroRandomizer(long seed) {
        this.seed = seed;
    }

    public void reset() {
        this.seed = 0L;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    // ========================================================================
    // RANDOM HERO CLASS
    // ========================================================================

    /**
     * Deterministically pick a hero class from SPD v4.0.4's 6 classes (including CLERIC).
     * Falls back to all classes if {@code unlockedOnly} is true and none appear unlocked.
     */
    public static HeroClass pickRandomHeroClass(long seed, boolean unlockedOnly) {
        HeroClass[] all = HeroClass.values();
        List<HeroClass> candidates = new ArrayList<>();
        if (unlockedOnly) {
            for (HeroClass cls : all) {
                try {
                    if (cls.isUnlocked()) {
                        candidates.add(cls);
                    }
                } catch (Throwable ignored) {
                    // Badges may not be initialized in tests
                }
            }
        }
        if (candidates.isEmpty()) {
            Collections.addAll(candidates, all);
        }
        Random rng = new Random(seed ^ 0x4E10C1A5L);
        return candidates.get(rng.nextInt(candidates.size()));
    }

    public static void applyRandomHeroClass(Hero hero) {
        if (hero == null) return;
        HeroClass newClass = pickRandomHeroClass(Dungeon.seed ^ System.nanoTime(), false);
        hero.heroClass = newClass;
        hero.subClass = HeroSubClass.NONE;
        hero.talents.clear();
        Talent.initClassTalents(hero);
    }

    // ========================================================================
    // INSTANCE API (Coordinator Contract)
    // ========================================================================

    public void applyStartingGear(Hero hero, CustomRunConfig.RandomizationModifiers rand, Random rng) {
        if (hero == null || rand == null || rng == null) return;
        boolean preserveIdentity = rand.preserveClassIdentity;

        // Preserve BrokenSeal on Warrior armor if keeping identity
        BrokenSeal savedSeal = null;
        if (preserveIdentity && hero.belongings.armor != null) {
            savedSeal = hero.belongings.armor.checkSeal();
        }

        // Collect signature items to preserve
        List<Item> preserved = new ArrayList<>();
        if (preserveIdentity) {
            if (hero.belongings.weapon instanceof MagesStaff) {
                preserved.add(hero.belongings.weapon);
            }
            if (hero.belongings.artifact instanceof CloakOfShadows
                    || hero.belongings.artifact instanceof HolyTome) {
                preserved.add(hero.belongings.artifact);
            }
            for (Item item : hero.belongings.backpack.items) {
                if (item instanceof SpiritBow
                        || item instanceof CloakOfShadows
                        || item instanceof HolyTome
                        || item instanceof MagesStaff) {
                    if (!preserved.contains(item)) {
                        preserved.add(item);
                    }
                }
            }
        }

        // Clear non-essential items from backpack (always preserve Keys, Bags, Waterskin, Food)
        ArrayList<Item> toRemove = new ArrayList<>();
        for (Item item : hero.belongings.backpack.items) {
            if (item instanceof Key || item instanceof Bag || item instanceof Waterskin || item instanceof Food) {
                continue;
            }
            if (preserved.contains(item)) {
                continue;
            }
            toRemove.add(item);
        }
        for (Item item : toRemove) {
            clearQuickslotIfPresent(item);
            item.detachAll(hero.belongings.backpack);
        }

        // Clear equipped slots unless preserved
        if (hero.belongings.weapon != null && !preserved.contains(hero.belongings.weapon)) {
            clearQuickslotIfPresent(hero.belongings.weapon);
            hero.belongings.weapon = null;
        }
        if (hero.belongings.armor != null) {
            clearQuickslotIfPresent(hero.belongings.armor);
            hero.belongings.armor = null;
        }
        if (hero.belongings.artifact != null && !preserved.contains(hero.belongings.artifact)) {
            clearQuickslotIfPresent(hero.belongings.artifact);
            hero.belongings.artifact = null;
        }
        if (hero.belongings.misc != null && !preserved.contains(hero.belongings.misc)) {
            clearQuickslotIfPresent(hero.belongings.misc);
            hero.belongings.misc = null;
        }
        if (hero.belongings.ring != null && !preserved.contains(hero.belongings.ring)) {
            clearQuickslotIfPresent(hero.belongings.ring);
            hero.belongings.ring = null;
        }

        // Ensure hero has a usable melee weapon (tier <= 2, excludes MagesStaff & Pickaxe)
        if (hero.belongings.weapon == null) {
            MeleeWeapon startWeapon = generateUsableStartingWeapon(rng);
            startWeapon.identify();
            hero.belongings.weapon = startWeapon;
        }

        // Assign random usable starting armor (Cloth or Leather) and re-affix Warrior's seal
        Armor startArmor = rng.nextFloat() < 0.65f ? new ClothArmor() : new LeatherArmor();
        startArmor.identify();
        if (savedSeal != null) {
            startArmor.affixSeal(savedSeal);
        }
        hero.belongings.armor = startArmor;

        // Provide 2-4 deterministic random consumables (safe: potions/scrolls from Generator)
        int consumableCount = 2 + rng.nextInt(3);
        for (int i = 0; i < consumableCount; i++) {
            Generator.Category cat = rng.nextBoolean() ? Generator.Category.POTION : Generator.Category.SCROLL;
            Item consumable = Generator.random(cat);
            if (consumable != null) {
                consumable.collect();
            }
        }

        // Small chance for a bonus wand/ring/artifact (25% if identity off, 15% if kept)
        float bonusChance = preserveIdentity ? 0.15f : 0.25f;
        if (rng.nextFloat() < bonusChance) {
            int pick = rng.nextInt(3);
            Item bonus = null;
            if (pick == 0) {
                bonus = Generator.random(Generator.Category.WAND);
            } else if (pick == 1) {
                bonus = Generator.random(Generator.Category.RING);
            } else {
                bonus = ItemRandomizer.getRandomArtifact();
            }
            if (bonus != null) {
                bonus.collect();
            }
        }

        // Refresh quickslots cleanly for signature items
        if (Dungeon.quickslot != null) {
            int slot = 0;
            for (Item sig : preserved) {
                if (slot < com.shatteredpixel.shatteredpixeldungeon.QuickSlot.SIZE && sig != hero.belongings.weapon) {
                    Dungeon.quickslot.setSlot(slot++, sig);
                }
            }
        }
    }

    /**
     * REAL talent tree randomizer: swaps Talent definitions across ALL 6 SPD v4.0.4
     * hero classes within each tier (0..3), preserving exact tier slot counts so
     * talent windows and initClassTalents remain 100% crash-free.
     */
    public void applyTalentTreeShuffle(Hero hero, Random rng) {
        if (hero == null || rng == null) return;
        if (hero.subClass == null) {
            hero.subClass = HeroSubClass.NONE;
        }
        if (hero.talents == null || hero.talents.isEmpty()) {
            Talent.initClassTalents(hero);
        }

        // Build per-tier talent pools dynamically across all 6 SPD v4.0.4 classes
        ArrayList<ArrayList<Talent>> poolsByTier = new ArrayList<>();
        for (int t = 0; t < Talent.MAX_TALENT_TIERS; t++) {
            poolsByTier.add(new ArrayList<Talent>());
        }

        for (HeroClass cls : HeroClass.values()) {
            ArrayList<LinkedHashMap<Talent, Integer>> clsTalents = new ArrayList<>();
            Talent.initClassTalents(cls, clsTalents);
            for (int t = 0; t < clsTalents.size() && t < poolsByTier.size(); t++) {
                for (Talent talent : clsTalents.get(t).keySet()) {
                    if (!poolsByTier.get(t).contains(talent)) {
                        poolsByTier.get(t).add(talent);
                    }
                }
            }
        }

        // Replace each tier's talent keys with a shuffled draw of the exact same count
        for (int t = 0; t < hero.talents.size() && t < poolsByTier.size(); t++) {
            LinkedHashMap<Talent, Integer> tierMap = hero.talents.get(t);
            ArrayList<Talent> pool = poolsByTier.get(t);
            if (tierMap == null || tierMap.isEmpty() || pool.size() < tierMap.size()) {
                continue;
            }

            List<Integer> existingPoints = new ArrayList<>(tierMap.values());
            ArrayList<Talent> shuffledPool = new ArrayList<>(pool);
            Collections.shuffle(shuffledPool, rng);

            LinkedHashMap<Talent, Integer> newTier = new LinkedHashMap<>();
            for (int i = 0; i < existingPoints.size(); i++) {
                newTier.put(shuffledPool.get(i), existingPoints.get(i));
            }
            hero.talents.set(t, newTier);
        }
    }

    /**
     * Applies fair random multipliers to Hero stats based on intensity:
     * 1 (Low):  0.85x .. 1.25x
     * 2 (Med):  0.65x .. 1.50x
     * 3 (High): 0.45x .. 1.85x
     */
    public void applyHeroStats(Hero hero, int intensity, Random rng) {
        if (hero == null || rng == null) return;
        if (hero.subClass == null) {
            hero.subClass = HeroSubClass.NONE;
        }

        int clamped = Math.max(1, Math.min(3, intensity));
        float minMult;
        float maxMult;
        if (clamped == 1) {
            minMult = 0.85f;
            maxMult = 1.25f;
        } else if (clamped == 2) {
            minMult = 0.65f;
            maxMult = 1.50f;
        } else {
            minMult = 0.45f;
            maxMult = 1.85f;
        }

        // HP / HT
        float hpMult = nextRange(rng, minMult, maxMult);
        int newHT = Math.max(10, Math.round(hero.HT * hpMult));
        hero.HT = newHT;
        hero.HP = newHT;

        // Strength (always safe >= 8)
        int strDelta;
        if (clamped == 1) {
            strDelta = rng.nextInt(3) - 1; // -1..+1
        } else if (clamped == 2) {
            strDelta = rng.nextInt(5) - 2; // -2..+2
        } else {
            strDelta = rng.nextInt(7) - 3; // -3..+3
        }
        hero.STR = Math.max(8, Math.min(25, hero.STR + strDelta));

        // Attack skill & Defense skill (private int fields on Hero)
        scalePrivateIntField(hero, Hero.class, "attackSkill", nextRange(rng, minMult, maxMult), 5, 60);
        scalePrivateIntField(hero, Hero.class, "defenseSkill", nextRange(rng, minMult, maxMult), 2, 60);

        // Base movement/action speed (protected float on Char)
        scaleProtectedFloatField(hero, Char.class, "baseSpeed", nextRange(rng,
                clamped == 1 ? 0.90f : (clamped == 2 ? 0.80f : 0.70f),
                clamped == 1 ? 1.15f : (clamped == 2 ? 1.30f : 1.50f)),
                0.65f, 1.8f);
    }

    // ========================================================================
    // STATIC BACKWARD-COMPATIBILITY WRAPPERS
    // ========================================================================

    public static void applyInitialRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
        if (hero == null || rand == null) return;
        long s = RandomizationCoordinator.get().getSeed();
        HeroRandomizer hr = new HeroRandomizer(s);
        Random rng = new Random(s ^ 0x4E20L);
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

    public static void applyFloorRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand, int depth) {
        // Per-floor hero stat re-rolls are intentionally handled at run creation
        // so builds remain coherent. Kept as no-op for API compatibility.
    }

    public static void applyRandomStartingGear(Hero hero) {
        CustomRunConfig.RandomizationModifiers rand = new CustomRunConfig.RandomizationModifiers();
        rand.randomStartingGear = true;
        new HeroRandomizer(Dungeon.seed).applyStartingGear(hero, rand, new Random(Dungeon.seed ^ 0x4E21L));
    }

    public static void applyRandomTalentTree(Hero hero) {
        new HeroRandomizer(Dungeon.seed).applyTalentTreeShuffle(hero, new Random(Dungeon.seed ^ 0x4E22L));
    }

    public static void applyRandomHeroStats(Hero hero, int intensity, int depth) {
        new HeroRandomizer(Dungeon.seed).applyHeroStats(hero, intensity, new Random(Dungeon.seed ^ 0x4E23L ^ depth));
    }

    public static String getIntensityDescription(int intensity) {
        switch (intensity) {
            case 1:
                return "Low (0.85x-1.25x)";
            case 2:
                return "Medium (0.65x-1.50x)";
            case 3:
                return "High (0.45x-1.85x)";
            default:
                return "Low (0.85x-1.25x)";
        }
    }

    // ========================================================================
    // HELPERS
    // ========================================================================

    private static MeleeWeapon generateUsableStartingWeapon(Random rng) {
        List<Class<? extends MeleeWeapon>> pool = new ArrayList<>();
        // Only tier 1 and tier 2 melee weapons so the hero can actually wield them early
        int maxTierIndex = Math.min(1, Generator.wepTiers.length - 1);
        for (int t = 0; t <= maxTierIndex; t++) {
            for (Class<?> c : Generator.wepTiers[t].classes) {
                if (c == MagesStaff.class || c == Pickaxe.class) continue;
                pool.add((Class<? extends MeleeWeapon>) c);
            }
        }
        if (pool.isEmpty()) {
            return new WornShortsword();
        }
        Weapon w = Reflection.newInstance(pool.get(rng.nextInt(pool.size())));
        return (w instanceof MeleeWeapon) ? (MeleeWeapon) w : new WornShortsword();
    }

    private static void clearQuickslotIfPresent(Item item) {
        if (item != null && Dungeon.quickslot != null) {
            Dungeon.quickslot.clearItem(item);
        }
    }

    private static float nextRange(Random rng, float min, float max) {
        return min + rng.nextFloat() * (max - min);
    }

    private static void scalePrivateIntField(Object target, Class<?> owner, String fieldName,
                                             float mult, int minVal, int maxVal) {
        try {
            Field f = owner.getDeclaredField(fieldName);
            f.setAccessible(true);
            int cur = f.getInt(target);
            int next = Math.max(minVal, Math.min(maxVal, Math.round(cur * mult)));
            f.setInt(target, next);
        } catch (Throwable ignored) {
            // Safe fallback if field signature ever changes
        }
    }

    private static void scaleProtectedFloatField(Object target, Class<?> owner, String fieldName,
                                                 float mult, float minVal, float maxVal) {
        try {
            Field f = owner.getDeclaredField(fieldName);
            f.setAccessible(true);
            float cur = f.getFloat(target);
            float next = Math.max(minVal, Math.min(maxVal, cur * mult));
            f.setFloat(target, next);
        } catch (Throwable ignored) {
        }
    }
}
