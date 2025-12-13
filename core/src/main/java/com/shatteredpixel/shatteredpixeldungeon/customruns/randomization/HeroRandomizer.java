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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * HeroRandomizer - Backend for Hero Randomization Options
 * 
 * Handles:
 * 1. Random Starting Class - Assigns a random hero class at game start
 * 2. Random Starting Equipment - Generates random starting gear
 * 3. Random Talent Tree - Shuffles talent availability
 * 4. Random Hero Stats - Randomizes base stats per floor
 * 
 * This is a stateless utility class - all state is stored in CustomRunConfig
 */
public class HeroRandomizer {

    // Tier weights for starting gear randomization
    // Lower tier = more common at start
    private static final float[] TIER_WEIGHTS = { 0.40f, 0.30f, 0.18f, 0.08f, 0.04f };

    /**
     * Apply all hero randomization at game start.
     * Called from Dungeon.init() after hero is created.
     */
    public static void applyInitialRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
        if (hero == null || rand == null)
            return;

        // Apply randomizations in order of dependency
        if (rand.randomHeroClass) {
            applyRandomHeroClass(hero);
        }

        if (rand.randomStartingGear) {
            applyRandomStartingGear(hero);
        }

        if (rand.randomTalentTree) {
            applyRandomTalentTree(hero);
        }

        if (rand.randomHeroStats) {
            applyRandomHeroStats(hero, rand.randomHeroStatsIntensity, 0);
        }
    }

    /**
     * Apply per-floor hero stat randomization.
     * Called from Dungeon.switchLevel() on floor transitions.
     */
    public static void applyFloorRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand, int depth) {
        if (hero == null || rand == null)
            return;

        if (rand.randomHeroStats) {
            applyRandomHeroStats(hero, rand.randomHeroStatsIntensity, depth);
        }
    }

    // ========================================================================
    // RANDOM HERO CLASS
    // ========================================================================

    /**
     * Assigns a random hero class at game start.
     * Completely resets class-specific features including subclass and talents.
     */
    public static void applyRandomHeroClass(Hero hero) {
        HeroClass[] classes = HeroClass.values();
        HeroClass originalClass = hero.heroClass;

        // Select a different class
        HeroClass newClass;
        do {
            newClass = Random.element(classes);
        } while (newClass == originalClass && classes.length > 1);

        // Apply the new class
        hero.heroClass = newClass;

        // Reset subclass if present (will be chosen again later)
        hero.subClass = null;

        // Clear and reinitialize talents for new class
        hero.talents.clear();
        Talent.initClassTalents(hero);

        // Log the change for debugging
        if (Dungeon.customRunConfig != null) {
            // Could add a message to the game log here
        }
    }

    // ========================================================================
    // RANDOM STARTING GEAR
    // ========================================================================

    /**
     * Generates random starting equipment.
     * Clears existing gear (except keys) and provides randomized alternatives.
     */
    public static void applyRandomStartingGear(Hero hero) {
        // Clear existing gear (preserve keys)
        clearNonKeyItems(hero);

        // Generate random weapon (tier 1-2 most common)
        Weapon startWeapon = generateRandomWeapon();
        if (startWeapon != null) {
            startWeapon.identify();
            startWeapon.collect();
        }

        // Generate random armor (tier 1-2 most common)
        Armor startArmor = generateRandomArmor();
        if (startArmor != null) {
            startArmor.identify();
            startArmor.collect();
        }

        // Generate 2-4 random consumables
        int consumableCount = Random.IntRange(2, 4);
        for (int i = 0; i < consumableCount; i++) {
            Generator.Category category = Random.Int(2) == 0 ? Generator.Category.POTION : Generator.Category.SCROLL;
            Item consumable = Generator.random(category);
            if (consumable != null) {
                consumable.collect();
            }
        }

        // Small chance for a bonus item (ring, artifact, or wand)
        if (Random.Float() < 0.15f) {
            Generator.Category bonusCategory = Random.element(new Generator.Category[] {
                    Generator.Category.RING,
                    Generator.Category.ARTIFACT,
                    Generator.Category.WAND
            });
            Item bonusItem = Generator.random(bonusCategory);
            if (bonusItem != null) {
                bonusItem.collect();
            }
        }
    }

    private static void clearNonKeyItems(Hero hero) {
        ArrayList<Item> toRemove = new ArrayList<>();
        for (Item item : hero.belongings.backpack.items) {
            if (!(item instanceof Key)) {
                toRemove.add(item);
            }
        }
        for (Item item : toRemove) {
            item.detach(hero.belongings.backpack);
        }

        // Also clear equipped items
        if (hero.belongings.weapon != null) {
            hero.belongings.weapon.detach(hero.belongings.backpack);
            hero.belongings.weapon = null;
        }
        if (hero.belongings.armor != null) {
            hero.belongings.armor.detach(hero.belongings.backpack);
            hero.belongings.armor = null;
        }
        if (hero.belongings.artifact != null) {
            hero.belongings.artifact.detach(hero.belongings.backpack);
            hero.belongings.artifact = null;
        }
        if (hero.belongings.misc != null) {
            hero.belongings.misc.detach(hero.belongings.backpack);
            hero.belongings.misc = null;
        }
        if (hero.belongings.ring != null) {
            hero.belongings.ring.detach(hero.belongings.backpack);
            hero.belongings.ring = null;
        }
    }

    private static Weapon generateRandomWeapon() {
        // Weapons by tier
        Class<?>[][] weaponTiers = {
                // Tier 1
                { WornShortsword.class, Gloves.class, Dagger.class, MagesStaff.class },
                // Tier 2
                { Shortsword.class, HandAxe.class, Spear.class, Quarterstaff.class, Dirk.class },
                // Tier 3
                { Sword.class, Mace.class, Scimitar.class, RoundShield.class, Sai.class, Whip.class },
                // Tier 4
                { Longsword.class, BattleAxe.class, Flail.class, RunicBlade.class, AssassinsBlade.class,
                        Crossbow.class },
                // Tier 5
                { Greatsword.class, WarHammer.class, Glaive.class, Greataxe.class, Greatshield.class, Gauntlet.class }
        };

        // Select tier based on weights
        int tier = selectTier();
        Class<?>[] tierWeapons = weaponTiers[tier];

        try {
            Class<?> weaponClass = Random.element(tierWeapons);
            return (Weapon) weaponClass.newInstance();
        } catch (Exception e) {
            // Fallback to basic weapon
            return new WornShortsword();
        }
    }

    private static Armor generateRandomArmor() {
        // Armors by tier
        Class<?>[] armorTiers = {
                ClothArmor.class,
                LeatherArmor.class,
                MailArmor.class,
                ScaleArmor.class,
                PlateArmor.class
        };

        // Select tier based on weights
        int tier = selectTier();

        try {
            return (Armor) armorTiers[tier].newInstance();
        } catch (Exception e) {
            return new ClothArmor();
        }
    }

    private static int selectTier() {
        float roll = Random.Float();
        float cumulative = 0f;

        for (int i = 0; i < TIER_WEIGHTS.length; i++) {
            cumulative += TIER_WEIGHTS[i];
            if (roll < cumulative) {
                return i;
            }
        }
        return 0; // Default to tier 1
    }

    // ========================================================================
    // RANDOM TALENT TREE
    // ========================================================================

    /**
     * Shuffles the talent tree to create unpredictable builds.
     * Talents are randomly reassigned within their tiers.
     */
    public static void applyRandomTalentTree(Hero hero) {
        if (hero.talents.isEmpty()) {
            Talent.initClassTalents(hero);
        }

        // For each talent tier, shuffle the talents
        for (LinkedHashMap<Talent, Integer> tierTalents : hero.talents) {
            if (tierTalents != null && tierTalents.size() > 1) {
                // Get all talents in this tier
                List<Talent> talents = new ArrayList<>(tierTalents.keySet());
                List<Integer> points = new ArrayList<>(tierTalents.values());

                // Shuffle the point assignments
                Collections.shuffle(points);

                // Reassign points in shuffled order
                tierTalents.clear();
                for (int i = 0; i < talents.size(); i++) {
                    tierTalents.put(talents.get(i), points.get(i));
                }
            }
        }
    }

    // ========================================================================
    // RANDOM HERO STATS
    // ========================================================================

    /**
     * Randomizes hero base stats.
     * Intensity: 0=Low, 1=Medium, 2=High
     * Depth affects scaling of variance.
     */
    public static void applyRandomHeroStats(Hero hero, int intensity, int depth) {
        // Calculate variance based on intensity
        // Low: ±1 STR, ±5 HP
        // Medium: ±2 STR, ±10 HP
        // High: ±3 STR, ±15 HP
        int strVariance = intensity + 1;
        int hpVariance = (intensity + 1) * 5;

        // Store original values
        int baseSTR = 10 + (depth / 5); // Approximate expected STR at this depth
        int baseHP = 20 + (depth * 5); // Approximate expected HP at this depth

        // Apply variance
        int strDelta = Random.IntRange(-strVariance, strVariance);
        int hpDelta = Random.IntRange(-hpVariance, hpVariance);

        // For initial randomization (depth 0), use hero's current values as base
        if (depth == 0) {
            hero.STR = hero.STR + strDelta;
            hero.HP = hero.HP + hpDelta;
            hero.HT = hero.HP;
        } else {
            // For per-floor, apply delta to expected values
            hero.STR = baseSTR + strDelta;
            hero.HP = Math.min(hero.HT, hero.HP); // Don't exceed max HP
        }

        // Clamp to safe ranges
        hero.STR = Math.max(8, Math.min(25, hero.STR));
        hero.HP = Math.max(1, Math.min(hero.HT, hero.HP));

        // Ensure HT is at least HP (for initial randomization)
        if (hero.HT < hero.HP) {
            hero.HT = hero.HP;
        }
    }

    /**
     * Get stat variance description for UI display.
     */
    public static String getIntensityDescription(int intensity) {
        switch (intensity) {
            case 0:
                return "Low (±1 STR, ±5 HP)";
            case 1:
                return "Medium (±2 STR, ±10 HP)";
            case 2:
                return "High (±3 STR, ±15 HP)";
            default:
                return "Unknown";
        }
    }
}
