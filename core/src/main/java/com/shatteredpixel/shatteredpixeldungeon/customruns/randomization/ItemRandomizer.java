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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.*;
import com.watabou.utils.Random;

import java.util.*;

/**
 * ItemRandomizer - Backend for Item Randomization Options
 * 
 * Handles:
 * 1. Random Drop Tables - Randomizes loot pools
 * 2. Random Enchants/Glyphs - Randomizes or rerolls enchantments
 * 3. Random Consumable Effects - Shuffles potion/scroll identities
 * 4. Shuffle Artifact Pool - Redistributes artifact appearances
 * 5. Shuffle Ring Pool - Redistributes ring appearances
 * 6. Shuffle Weapon Types - Mixes weapon types across tiers
 * 
 * Uses seeded RNG for reproducible randomization.
 */
public class ItemRandomizer {

    // Consumable identity mapping (for Random Consumable Effects)
    private static HashMap<Class<? extends Potion>, Class<? extends Potion>> potionMapping;
    private static HashMap<Class<? extends Scroll>, Class<? extends Scroll>> scrollMapping;

    // Pool shuffles
    private static ArrayList<Class<? extends Artifact>> shuffledArtifacts;
    private static ArrayList<Class<? extends Ring>> shuffledRings;
    private static HashMap<Integer, ArrayList<Class<? extends MeleeWeapon>>> shuffledWeaponsByTier;

    // All potion classes
    private static final Class<?>[] ALL_POTIONS = {
            PotionOfHealing.class,
            PotionOfStrength.class,
            PotionOfToxicGas.class,
            PotionOfLiquidFlame.class,
            PotionOfParalyticGas.class,
            PotionOfLevitation.class,
            PotionOfMindVision.class,
            PotionOfPurity.class,
            PotionOfInvisibility.class,
            PotionOfExperience.class,
            PotionOfFrost.class,
            PotionOfHaste.class
    };

    // All scroll classes
    private static final Class<?>[] ALL_SCROLLS = {
            ScrollOfIdentify.class,
            ScrollOfRemoveCurse.class,
            ScrollOfUpgrade.class,
            ScrollOfRecharging.class,
            ScrollOfMagicMapping.class,
            ScrollOfTeleportation.class,
            ScrollOfLullaby.class,
            ScrollOfMirrorImage.class,
            ScrollOfRage.class,
            ScrollOfRetribution.class,
            ScrollOfTerror.class,
            ScrollOfTransmutation.class
    };

    // All artifact classes
    private static final Class<?>[] ALL_ARTIFACTS = {
            CloakOfShadows.class,
            AlchemistsToolkit.class,
            DriedRose.class,
            EtherealChains.class,
            HornOfPlenty.class,
            MasterThievesArmband.class,
            SandalsOfNature.class,
            TalismanOfForesight.class,
            TimekeepersHourglass.class,
            UnstableSpellbook.class,
            ChaliceOfBlood.class
    };

    // All ring classes
    private static final Class<?>[] ALL_RINGS = {
            RingOfAccuracy.class,
            RingOfElements.class,
            RingOfEnergy.class,
            RingOfEvasion.class,
            RingOfForce.class,
            RingOfFuror.class,
            RingOfHaste.class,
            RingOfMight.class,
            RingOfSharpshooting.class,
            RingOfTenacity.class,
            RingOfWealth.class
    };

    // Weapon enchantment classes
    private static final Class<?>[] ALL_ENCHANTS = {
            Blazing.class,
            Chilling.class,
            Kinetic.class,
            Shocking.class,
            Blocking.class,
            Blooming.class,
            Elastic.class,
            Lucky.class,
            Projecting.class,
            Unstable.class,
            Corrupting.class,
            Grim.class,
            Vampiric.class
    };

    // Weapon curse classes
    private static final Class<?>[] ALL_CURSES = {
            Annoying.class,
            Displacing.class,
            Dazzling.class,
            Explosive.class,
            Sacrificial.class,
            Wayward.class,
            Polarized.class,
            Friendly.class
    };

    /**
     * Initialize all randomization mappings for a new run.
     * Call once at game start with the run seed.
     */
    public static void initialize(long seed) {
        Random.pushGenerator(seed);

        initializePotionMapping();
        initializeScrollMapping();
        initializeArtifactShuffle();
        initializeRingShuffle();
        initializeWeaponShuffle();

        Random.popGenerator();
    }

    /**
     * Reset all mappings (for new game).
     */
    public static void reset() {
        potionMapping = null;
        scrollMapping = null;
        shuffledArtifacts = null;
        shuffledRings = null;
        shuffledWeaponsByTier = null;
    }

    // ========================================================================
    // RANDOM DROP TABLES
    // ========================================================================

    /**
     * Get a random item from any category.
     * Used when drop tables are randomized.
     */
    public static Item getRandomDrop(int depth) {
        // Weight categories by depth appropriateness
        Generator.Category[] categories = {
                Generator.Category.WEAPON,
                Generator.Category.ARMOR,
                Generator.Category.POTION,
                Generator.Category.SCROLL,
                Generator.Category.RING,
                Generator.Category.ARTIFACT,
                Generator.Category.WAND,
                Generator.Category.FOOD,
                Generator.Category.GOLD
        };

        // Select random category with weights
        float roll = Random.Float();
        Generator.Category selected;

        if (roll < 0.20f) {
            selected = Generator.Category.POTION;
        } else if (roll < 0.40f) {
            selected = Generator.Category.SCROLL;
        } else if (roll < 0.50f) {
            selected = Generator.Category.WEAPON;
        } else if (roll < 0.60f) {
            selected = Generator.Category.ARMOR;
        } else if (roll < 0.65f) {
            selected = Generator.Category.RING;
        } else if (roll < 0.70f) {
            selected = Generator.Category.ARTIFACT;
        } else if (roll < 0.75f) {
            selected = Generator.Category.WAND;
        } else if (roll < 0.85f) {
            selected = Generator.Category.FOOD;
        } else {
            selected = Generator.Category.GOLD;
        }

        return Generator.random(selected);
    }

    /**
     * Intercept normal item generation and potentially randomize it.
     * Returns the original item if not randomizing, or a random alternative.
     */
    public static Item maybeRandomizeItem(Item original, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || !rand.randomDropTables) {
            return original;
        }

        // 50% chance to completely randomize the drop
        if (Random.Float() < 0.5f) {
            return getRandomDrop(Dungeon.depth);
        }

        return original;
    }

    // ========================================================================
    // RANDOM ENCHANTS/GLYPHS
    // ========================================================================

    /**
     * Get a random enchantment for a weapon.
     */
    public static Weapon.Enchantment getRandomEnchantment() {
        try {
            Class<?> enchantClass = Random.element(ALL_ENCHANTS);
            return (Weapon.Enchantment) enchantClass.newInstance();
        } catch (Exception e) {
            return new Blazing(); // Fallback
        }
    }

    /**
     * Get a random curse for a weapon.
     */
    public static Weapon.Enchantment getRandomCurse() {
        try {
            Class<?> curseClass = Random.element(ALL_CURSES);
            return (Weapon.Enchantment) curseClass.newInstance();
        } catch (Exception e) {
            return new Wayward(); // Fallback
        }
    }

    /**
     * Get a random glyph for armor.
     */
    public static Armor.Glyph getRandomGlyph() {
        // Use the generator's built-in randomization
        return Armor.Glyph.random();
    }

    /**
     * Maybe randomize an item's enchantment/glyph.
     */
    public static void maybeRandomizeEnchant(Item item, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || !rand.randomEnchantsGlyphs) {
            return;
        }

        if (item instanceof Weapon) {
            Weapon weapon = (Weapon) item;
            // 30% chance to add/change enchantment
            if (Random.Float() < 0.30f) {
                if (Random.Float() < 0.85f) {
                    weapon.enchant(getRandomEnchantment());
                } else {
                    weapon.enchant(getRandomCurse());
                }
            }
        } else if (item instanceof Armor) {
            Armor armor = (Armor) item;
            // 30% chance to add/change glyph
            if (Random.Float() < 0.30f) {
                armor.inscribe(getRandomGlyph());
            }
        }
    }

    // ========================================================================
    // RANDOM CONSUMABLE EFFECTS
    // ========================================================================

    private static void initializePotionMapping() {
        potionMapping = new HashMap<>();

        ArrayList<Class<?>> original = new ArrayList<>(Arrays.asList(ALL_POTIONS));
        ArrayList<Class<?>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled);

        for (int i = 0; i < original.size(); i++) {
            potionMapping.put(
                    (Class<? extends Potion>) original.get(i),
                    (Class<? extends Potion>) shuffled.get(i));
        }
    }

    private static void initializeScrollMapping() {
        scrollMapping = new HashMap<>();

        ArrayList<Class<?>> original = new ArrayList<>(Arrays.asList(ALL_SCROLLS));
        ArrayList<Class<?>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled);

        for (int i = 0; i < original.size(); i++) {
            scrollMapping.put(
                    (Class<? extends Scroll>) original.get(i),
                    (Class<? extends Scroll>) shuffled.get(i));
        }
    }

    /**
     * Get the mapped potion class (for Random Consumable Effects).
     * If a Healing potion is mapped to Toxic Gas, using "Healing" will actually
     * produce Toxic Gas.
     */
    public static Class<? extends Potion> getMappedPotion(Class<? extends Potion> original) {
        if (potionMapping == null || !potionMapping.containsKey(original)) {
            return original;
        }
        return potionMapping.get(original);
    }

    /**
     * Get the mapped scroll class (for Random Consumable Effects).
     */
    public static Class<? extends Scroll> getMappedScroll(Class<? extends Scroll> original) {
        if (scrollMapping == null || !scrollMapping.containsKey(original)) {
            return original;
        }
        return scrollMapping.get(original);
    }

    /**
     * Create a mapped consumable instance.
     * The visual appearance matches the original, but the effect is different.
     */
    public static Potion createMappedPotion(Class<? extends Potion> original, boolean randomized) {
        if (!randomized || potionMapping == null) {
            try {
                return original.newInstance();
            } catch (Exception e) {
                return new PotionOfHealing();
            }
        }

        Class<? extends Potion> mapped = getMappedPotion(original);
        try {
            return mapped.newInstance();
        } catch (Exception e) {
            return new PotionOfHealing();
        }
    }

    /**
     * Create a mapped scroll instance.
     */
    public static Scroll createMappedScroll(Class<? extends Scroll> original, boolean randomized) {
        if (!randomized || scrollMapping == null) {
            try {
                return original.newInstance();
            } catch (Exception e) {
                return new ScrollOfIdentify();
            }
        }

        Class<? extends Scroll> mapped = getMappedScroll(original);
        try {
            return mapped.newInstance();
        } catch (Exception e) {
            return new ScrollOfIdentify();
        }
    }

    // ========================================================================
    // SHUFFLE ARTIFACT POOL
    // ========================================================================

    private static void initializeArtifactShuffle() {
        shuffledArtifacts = new ArrayList<>();
        for (Class<?> cls : ALL_ARTIFACTS) {
            shuffledArtifacts.add((Class<? extends Artifact>) cls);
        }
        Collections.shuffle(shuffledArtifacts);
    }

    /**
     * Get the next artifact from the shuffled pool.
     * Each artifact appears exactly once per run.
     */
    public static Artifact getNextShuffledArtifact(int index) {
        if (shuffledArtifacts == null || index >= shuffledArtifacts.size()) {
            return null;
        }

        try {
            return shuffledArtifacts.get(index).newInstance();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get a random artifact from the pool.
     */
    public static Artifact getRandomArtifact() {
        if (shuffledArtifacts == null || shuffledArtifacts.isEmpty()) {
            try {
                return ((Class<? extends Artifact>) Random.element(ALL_ARTIFACTS)).newInstance();
            } catch (Exception e) {
                return null;
            }
        }

        try {
            return Random.element(shuffledArtifacts).newInstance();
        } catch (Exception e) {
            return null;
        }
    }

    // ========================================================================
    // SHUFFLE RING POOL
    // ========================================================================

    private static void initializeRingShuffle() {
        shuffledRings = new ArrayList<>();
        for (Class<?> cls : ALL_RINGS) {
            shuffledRings.add((Class<? extends Ring>) cls);
        }
        Collections.shuffle(shuffledRings);
    }

    /**
     * Get the next ring from the shuffled pool.
     */
    public static Ring getNextShuffledRing(int index) {
        if (shuffledRings == null || index >= shuffledRings.size()) {
            return null;
        }

        try {
            return shuffledRings.get(index).newInstance();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get a random ring from the pool.
     */
    public static Ring getRandomRing() {
        if (shuffledRings == null || shuffledRings.isEmpty()) {
            try {
                return ((Class<? extends Ring>) Random.element(ALL_RINGS)).newInstance();
            } catch (Exception e) {
                return null;
            }
        }

        try {
            return Random.element(shuffledRings).newInstance();
        } catch (Exception e) {
            return null;
        }
    }

    // ========================================================================
    // SHUFFLE WEAPON TYPES
    // ========================================================================

    private static void initializeWeaponShuffle() {
        shuffledWeaponsByTier = new HashMap<>();

        // Collect all melee weapons by tier
        Class<?>[][] weaponsByTier = {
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

        // Create cross-tier shuffle
        ArrayList<Class<? extends MeleeWeapon>> allWeapons = new ArrayList<>();
        for (Class<?>[] tier : weaponsByTier) {
            for (Class<?> cls : tier) {
                allWeapons.add((Class<? extends MeleeWeapon>) cls);
            }
        }
        Collections.shuffle(allWeapons);

        // Redistribute into tiers
        int index = 0;
        for (int tier = 1; tier <= 5; tier++) {
            ArrayList<Class<? extends MeleeWeapon>> tierList = new ArrayList<>();
            int tierSize = weaponsByTier[tier - 1].length;
            for (int i = 0; i < tierSize && index < allWeapons.size(); i++) {
                tierList.add(allWeapons.get(index++));
            }
            shuffledWeaponsByTier.put(tier, tierList);
        }
    }

    /**
     * Get a random weapon from a shuffled tier.
     */
    public static MeleeWeapon getShuffledWeapon(int tier) {
        if (shuffledWeaponsByTier == null || !shuffledWeaponsByTier.containsKey(tier)) {
            return new WornShortsword(); // Fallback
        }

        ArrayList<Class<? extends MeleeWeapon>> tierWeapons = shuffledWeaponsByTier.get(tier);
        if (tierWeapons == null || tierWeapons.isEmpty()) {
            return new WornShortsword();
        }

        try {
            return Random.element(tierWeapons).newInstance();
        } catch (Exception e) {
            return new WornShortsword();
        }
    }

    /**
     * Check if weapon shuffling should apply.
     */
    public static boolean isWeaponShuffleActive(CustomRunConfig.RandomizationModifiers rand) {
        return rand != null && rand.shuffleWeaponTypes;
    }

    // ========================================================================
    // UTILITY METHODS
    // ========================================================================

    /**
     * Get description of item randomization for UI.
     */
    public static String getRandomizationStatus(CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null)
            return "None";

        ArrayList<String> active = new ArrayList<>();
        if (rand.randomDropTables)
            active.add("Drops");
        if (rand.randomEnchantsGlyphs)
            active.add("Enchants");
        if (rand.shuffleConsumableEffects)
            active.add("Consumables");
        if (rand.shuffleArtifacts)
            active.add("Artifacts");
        if (rand.shuffleRings)
            active.add("Rings");
        if (rand.shuffleWeaponTypes)
            active.add("Weapons");

        if (active.isEmpty())
            return "None";
        return String.join(", ", active);
    }
}
