/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

/**
 * ItemRandomizer - Backend for Item Randomization Options.
 *
 * Pulls live pools directly from SPD v4.0.4 registries (Weapon.Enchantment,
 * Armor.Glyph, Generator.Category) so new items/enchantments/curses/trinkets
 * (Crystal, Eldritch, Venomous, Vorpal, Pressurized, Wondrous, SkeletonKey artifact,
 * RingOfArcana, Rapier, Cudgel, Sickle, Katana, WarScythe, CrackedSpyglass) are
 * automatically included and never drift out of sync.
 */
public class ItemRandomizer {

    // Consumable identity mapping (for Random Consumable Effects)
    private static HashMap<Class<? extends Potion>, Class<? extends Potion>> potionMapping;
    private static HashMap<Class<? extends Scroll>, Class<? extends Scroll>> scrollMapping;

    // Pool shuffles
    private static ArrayList<Class<? extends Artifact>> shuffledArtifacts;
    private static ArrayList<Class<? extends Ring>> shuffledRings;
    private static ArrayList<Class<? extends Trinket>> shuffledTrinkets;
    private static HashMap<Integer, ArrayList<Class<? extends MeleeWeapon>>> shuffledWeaponsByTier;

    /** Build live weapon enchantment pool from Weapon.Enchantment (includes v4.0.4 additions). */
    private static ArrayList<Class<? extends Weapon.Enchantment>> getAllEnchantClasses() {
        ArrayList<Class<? extends Weapon.Enchantment>> list = new ArrayList<>();
        for (Class<?> c : Weapon.Enchantment.common) {
            list.add((Class<? extends Weapon.Enchantment>) c);
        }
        for (Class<?> c : Weapon.Enchantment.uncommon) {
            list.add((Class<? extends Weapon.Enchantment>) c);
        }
        for (Class<?> c : Weapon.Enchantment.rare) {
            list.add((Class<? extends Weapon.Enchantment>) c);
        }
        return list;
    }

    /** Build live weapon curse pool from Weapon.Enchantment.curses (includes v4.0.4 additions). */
    private static ArrayList<Class<? extends Weapon.Enchantment>> getAllCurseClasses() {
        ArrayList<Class<? extends Weapon.Enchantment>> list = new ArrayList<>();
        for (Class<?> c : Weapon.Enchantment.curses) {
            list.add((Class<? extends Weapon.Enchantment>) c);
        }
        return list;
    }

    /** Build live lootable artifact pool (includes v4.0.4 SkeletonKey, excludes class-unique CloakOfShadows/HolyTome). */
    private static ArrayList<Class<? extends Artifact>> getAllArtifactClasses() {
        ArrayList<Class<? extends Artifact>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.ARTIFACT.classes) {
            if (c == CloakOfShadows.class || c == HolyTome.class) continue;
            list.add((Class<? extends Artifact>) c);
        }
        return list;
    }

    /** Build live ring pool (includes RingOfArcana). */
    private static ArrayList<Class<? extends Ring>> getAllRingClasses() {
        ArrayList<Class<? extends Ring>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.RING.classes) {
            list.add((Class<? extends Ring>) c);
        }
        return list;
    }

    /** Build live trinket pool (includes v4.0.4 CrackedSpyglass). */
    private static ArrayList<Class<? extends Trinket>> getAllTrinketClasses() {
        ArrayList<Class<? extends Trinket>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.TRINKET.classes) {
            list.add((Class<? extends Trinket>) c);
        }
        return list;
    }

    private static ArrayList<Class<? extends Potion>> getAllPotionClasses() {
        ArrayList<Class<? extends Potion>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.POTION.classes) {
            list.add((Class<? extends Potion>) c);
        }
        return list;
    }

    private static ArrayList<Class<? extends Scroll>> getAllScrollClasses() {
        ArrayList<Class<? extends Scroll>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.SCROLL.classes) {
            list.add((Class<? extends Scroll>) c);
        }
        return list;
    }

    /**
     * Initialize all randomization mappings for a new run.
     */
    public static void initialize(long seed) {
        Random.pushGenerator(seed);

        initializePotionMapping();
        initializeScrollMapping();
        initializeArtifactShuffle();
        initializeRingShuffle();
        initializeTrinketShuffle();
        initializeWeaponShuffle();

        Random.popGenerator();
    }

    public static void reset() {
        potionMapping = null;
        scrollMapping = null;
        shuffledArtifacts = null;
        shuffledRings = null;
        shuffledTrinkets = null;
        shuffledWeaponsByTier = null;
    }

    // ========================================================================
    // RANDOM DROP TABLES
    // ========================================================================

    public static Item getRandomDrop(int depth) {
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

    public static Item maybeRandomizeItem(Item original, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || !rand.randomDropTables) {
            return original;
        }
        if (Random.Float() < 0.5f) {
            return getRandomDrop(Dungeon.depth);
        }
        return original;
    }

    // ========================================================================
    // RANDOM ENCHANTS / GLYPHS / CURSES
    // ========================================================================

    public static Weapon.Enchantment getRandomEnchantment() {
        try {
            ArrayList<Class<? extends Weapon.Enchantment>> pool = getAllEnchantClasses();
            return Reflection.newInstance(Random.element(pool));
        } catch (Exception e) {
            return new Blazing();
        }
    }

    public static Weapon.Enchantment getRandomCurse() {
        try {
            ArrayList<Class<? extends Weapon.Enchantment>> pool = getAllCurseClasses();
            return Reflection.newInstance(Random.element(pool));
        } catch (Exception e) {
            return new Wayward();
        }
    }

    public static Armor.Glyph getRandomGlyph() {
        return Armor.Glyph.random();
    }

    public static void maybeRandomizeEnchant(Item item, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || !rand.randomEnchantsGlyphs) {
            return;
        }
        if (item instanceof Weapon) {
            Weapon weapon = (Weapon) item;
            if (Random.Float() < 0.30f) {
                if (Random.Float() < 0.85f) {
                    weapon.enchant(getRandomEnchantment());
                } else {
                    weapon.enchant(getRandomCurse());
                }
            }
        } else if (item instanceof Armor) {
            Armor armor = (Armor) item;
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
        ArrayList<Class<? extends Potion>> original = getAllPotionClasses();
        ArrayList<Class<? extends Potion>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled);
        for (int i = 0; i < original.size(); i++) {
            potionMapping.put(original.get(i), shuffled.get(i));
        }
    }

    private static void initializeScrollMapping() {
        scrollMapping = new HashMap<>();
        ArrayList<Class<? extends Scroll>> original = getAllScrollClasses();
        ArrayList<Class<? extends Scroll>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled);
        for (int i = 0; i < original.size(); i++) {
            scrollMapping.put(original.get(i), shuffled.get(i));
        }
    }

    public static Class<? extends Potion> getMappedPotion(Class<? extends Potion> original) {
        if (potionMapping == null || !potionMapping.containsKey(original)) {
            return original;
        }
        return potionMapping.get(original);
    }

    public static Class<? extends Scroll> getMappedScroll(Class<? extends Scroll> original) {
        if (scrollMapping == null || !scrollMapping.containsKey(original)) {
            return original;
        }
        return scrollMapping.get(original);
    }

    public static Potion createMappedPotion(Class<? extends Potion> original, boolean randomized) {
        Class<? extends Potion> cls = (randomized && potionMapping != null) ? getMappedPotion(original) : original;
        Potion p = Reflection.newInstance(cls);
        return p != null ? p : new PotionOfHealing();
    }

    public static Scroll createMappedScroll(Class<? extends Scroll> original, boolean randomized) {
        Class<? extends Scroll> cls = (randomized && scrollMapping != null) ? getMappedScroll(original) : original;
        Scroll s = Reflection.newInstance(cls);
        return s != null ? s : new ScrollOfIdentify();
    }

    // ========================================================================
    // SHUFFLE ARTIFACT / RING / TRINKET POOLS
    // ========================================================================

    private static void initializeArtifactShuffle() {
        shuffledArtifacts = getAllArtifactClasses();
        Collections.shuffle(shuffledArtifacts);
    }

    public static Artifact getNextShuffledArtifact(int index) {
        if (shuffledArtifacts == null || index < 0 || index >= shuffledArtifacts.size()) {
            return null;
        }
        return Reflection.newInstance(shuffledArtifacts.get(index));
    }

    public static Artifact getRandomArtifact() {
        ArrayList<Class<? extends Artifact>> pool =
                (shuffledArtifacts != null && !shuffledArtifacts.isEmpty())
                        ? shuffledArtifacts : getAllArtifactClasses();
        return pool.isEmpty() ? null : Reflection.newInstance(Random.element(pool));
    }

    private static void initializeRingShuffle() {
        shuffledRings = getAllRingClasses();
        Collections.shuffle(shuffledRings);
    }

    public static Ring getNextShuffledRing(int index) {
        if (shuffledRings == null || index < 0 || index >= shuffledRings.size()) {
            return null;
        }
        return Reflection.newInstance(shuffledRings.get(index));
    }

    public static Ring getRandomRing() {
        ArrayList<Class<? extends Ring>> pool =
                (shuffledRings != null && !shuffledRings.isEmpty())
                        ? shuffledRings : getAllRingClasses();
        return pool.isEmpty() ? null : Reflection.newInstance(Random.element(pool));
    }

    private static void initializeTrinketShuffle() {
        shuffledTrinkets = getAllTrinketClasses();
        Collections.shuffle(shuffledTrinkets);
    }

    public static Trinket getRandomTrinket() {
        ArrayList<Class<? extends Trinket>> pool =
                (shuffledTrinkets != null && !shuffledTrinkets.isEmpty())
                        ? shuffledTrinkets : getAllTrinketClasses();
        return pool.isEmpty() ? null : Reflection.newInstance(Random.element(pool));
    }

    // ========================================================================
    // SHUFFLE WEAPON TYPES (uses live Generator.wepTiers incl. Rapier/Cudgel/Sickle/Katana/WarScythe)
    // ========================================================================

    private static void initializeWeaponShuffle() {
        shuffledWeaponsByTier = new HashMap<>();
        int[] tierSizes = new int[Generator.wepTiers.length];
        ArrayList<Class<? extends MeleeWeapon>> allWeapons = new ArrayList<>();

        for (int t = 0; t < Generator.wepTiers.length; t++) {
            Generator.Category cat = Generator.wepTiers[t];
            tierSizes[t] = cat.classes.length;
            for (Class<?> c : cat.classes) {
                allWeapons.add((Class<? extends MeleeWeapon>) c);
            }
        }
        Collections.shuffle(allWeapons);

        int index = 0;
        for (int t = 0; t < Generator.wepTiers.length; t++) {
            ArrayList<Class<? extends MeleeWeapon>> tierList = new ArrayList<>();
            for (int i = 0; i < tierSizes[t] && index < allWeapons.size(); i++) {
                tierList.add(allWeapons.get(index++));
            }
            shuffledWeaponsByTier.put(t + 1, tierList);
        }
    }

    public static MeleeWeapon getShuffledWeapon(int tier) {
        if (shuffledWeaponsByTier == null || !shuffledWeaponsByTier.containsKey(tier)) {
            return new WornShortsword();
        }
        ArrayList<Class<? extends MeleeWeapon>> tierWeapons = shuffledWeaponsByTier.get(tier);
        if (tierWeapons == null || tierWeapons.isEmpty()) {
            return new WornShortsword();
        }
        MeleeWeapon w = Reflection.newInstance(Random.element(tierWeapons));
        return w != null ? w : new WornShortsword();
    }

    public static boolean isWeaponShuffleActive(CustomRunConfig.RandomizationModifiers rand) {
        return rand != null && rand.shuffleWeaponTypes;
    }

    public static String getRandomizationStatus(CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null) return "None";
        ArrayList<String> active = new ArrayList<>();
        if (rand.randomDropTables) active.add("Drops");
        if (rand.randomEnchantsGlyphs) active.add("Enchants");
        if (rand.shuffleConsumableEffects) active.add("Consumables");
        if (rand.shuffleArtifacts) active.add("Artifacts");
        if (rand.shuffleRings) active.add("Rings");
        if (rand.shuffleWeaponTypes) active.add("Weapons");
        return active.isEmpty() ? "None" : String.join(", ", active);
    }
}
