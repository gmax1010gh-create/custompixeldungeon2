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
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Wayward;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Random;

/**
 * ItemRandomizer - Deterministic Backend for Item & Shop Randomization (SPD v4.0.4).
 *
 * Uses strictly seeded {@link java.util.Random} instances (never unseeded Collections.shuffle)
 * and pulls live pools from SPD v4.0.4 registries while keeping progression safe:
 * - Excludes {@link PotionOfStrength} and {@link ScrollOfUpgrade} from consumable shuffles
 * - Excludes {@link MagesStaff} and {@link Pickaxe} from weapon shuffles
 * - Excludes class-unique {@link CloakOfShadows} and {@link HolyTome} from artifact shuffles
 * - Provides deterministic randomized shop inventory and price multipliers
 */
public class ItemRandomizer {

    // Deterministic salts per pool
    private static final long SALT_POTION = 0x504F54494F4EL;
    private static final long SALT_SCROLL = 0x5343524F4C4CL;
    private static final long SALT_ARTIFACT = 0x415254494641L;
    private static final long SALT_RING = 0x52494E475331L;
    private static final long SALT_TRINKET = 0x5452494E4B31L;
    private static final long SALT_WEAPON = 0x574541504F4EL;

    // Static mappings kept synchronized for Generator.java & static callers
    private static long currentSeed = 0L;
    private static HashMap<Class<? extends Potion>, Class<? extends Potion>> potionMapping;
    private static HashMap<Class<? extends Scroll>, Class<? extends Scroll>> scrollMapping;
    private static ArrayList<Class<? extends Artifact>> shuffledArtifacts;
    private static ArrayList<Class<? extends Ring>> shuffledRings;
    private static ArrayList<Class<? extends Trinket>> shuffledTrinkets;
    private static HashMap<Integer, ArrayList<Class<? extends MeleeWeapon>>> shuffledWeaponsByTier;

    private long seed;

    public ItemRandomizer() {
        this(currentSeed);
    }

    public ItemRandomizer(long seed) {
        this.seed = seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public void resetInstance() {
        this.seed = 0L;
    }

    /** Build live weapon enchantment pool from Weapon.Enchantment (includes v4.0.4 additions). */
    @SuppressWarnings("unchecked")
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

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Weapon.Enchantment>> getAllCurseClasses() {
        ArrayList<Class<? extends Weapon.Enchantment>> list = new ArrayList<>();
        for (Class<?> c : Weapon.Enchantment.curses) {
            list.add((Class<? extends Weapon.Enchantment>) c);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Artifact>> getAllArtifactClasses() {
        ArrayList<Class<? extends Artifact>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.ARTIFACT.classes) {
            if (c == CloakOfShadows.class || c == HolyTome.class) continue;
            list.add((Class<? extends Artifact>) c);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Ring>> getAllRingClasses() {
        ArrayList<Class<? extends Ring>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.RING.classes) {
            list.add((Class<? extends Ring>) c);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Trinket>> getAllTrinketClasses() {
        ArrayList<Class<? extends Trinket>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.TRINKET.classes) {
            list.add((Class<? extends Trinket>) c);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Potion>> getAllPotionClasses() {
        ArrayList<Class<? extends Potion>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.POTION.classes) {
            if (c == PotionOfStrength.class) continue; // Keep progression safe
            list.add((Class<? extends Potion>) c);
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static ArrayList<Class<? extends Scroll>> getAllScrollClasses() {
        ArrayList<Class<? extends Scroll>> list = new ArrayList<>();
        for (Class<?> c : Generator.Category.SCROLL.classes) {
            if (c == ScrollOfUpgrade.class) continue; // Keep progression safe
            list.add((Class<? extends Scroll>) c);
        }
        return list;
    }

    /**
     * Deterministically initialize all randomization mappings for a run seed.
     */
    public static void initialize(long seed) {
        currentSeed = seed;
        initializePotionMapping(seed);
        initializeScrollMapping(seed);
        initializeArtifactShuffle(seed);
        initializeRingShuffle(seed);
        initializeTrinketShuffle(seed);
        initializeWeaponShuffle(seed);
    }

    public static void reset() {
        currentSeed = 0L;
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
        float roll = com.watabou.utils.Random.Float();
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
        if (com.watabou.utils.Random.Float() < 0.5f) {
            return getRandomDrop(Dungeon.depth);
        }
        return original;
    }

    // ========================================================================
    // RANDOM ENCHANTS / GLYPHS / CURSES
    // ========================================================================

    public static Weapon.Enchantment getRandomEnchantment() {
        ArrayList<Class<? extends Weapon.Enchantment>> pool = getAllEnchantClasses();
        Weapon.Enchantment ench = Reflection.newInstance(com.watabou.utils.Random.element(pool));
        return ench != null ? ench : new Blazing();
    }

    public static Weapon.Enchantment getRandomCurse() {
        ArrayList<Class<? extends Weapon.Enchantment>> pool = getAllCurseClasses();
        Weapon.Enchantment curse = Reflection.newInstance(com.watabou.utils.Random.element(pool));
        return curse != null ? curse : new Wayward();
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
            if (com.watabou.utils.Random.Float() < 0.40f) {
                if (com.watabou.utils.Random.Float() < 0.73f) {
                    weapon.enchant(getRandomEnchantment());
                } else {
                    weapon.enchant(getRandomCurse());
                }
            }
        } else if (item instanceof Armor) {
            Armor armor = (Armor) item;
            if (com.watabou.utils.Random.Float() < 0.40f) {
                armor.inscribe(getRandomGlyph());
            }
        }
    }

    // ========================================================================
    // RANDOM CONSUMABLE EFFECTS (EXCLUDES STRENGTH & UPGRADE)
    // ========================================================================

    private static void initializePotionMapping(long seed) {
        potionMapping = new HashMap<>();
        ArrayList<Class<? extends Potion>> original = getAllPotionClasses();
        ArrayList<Class<? extends Potion>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled, new Random(seed ^ SALT_POTION));
        for (int i = 0; i < original.size(); i++) {
            potionMapping.put(original.get(i), shuffled.get(i));
        }
    }

    private static void initializeScrollMapping(long seed) {
        scrollMapping = new HashMap<>();
        ArrayList<Class<? extends Scroll>> original = getAllScrollClasses();
        ArrayList<Class<? extends Scroll>> shuffled = new ArrayList<>(original);
        Collections.shuffle(shuffled, new Random(seed ^ SALT_SCROLL));
        for (int i = 0; i < original.size(); i++) {
            scrollMapping.put(original.get(i), shuffled.get(i));
        }
    }

    public static Class<? extends Potion> getMappedPotion(Class<? extends Potion> original) {
        if (original == PotionOfStrength.class || potionMapping == null || !potionMapping.containsKey(original)) {
            return original;
        }
        return potionMapping.get(original);
    }

    public static Class<? extends Scroll> getMappedScroll(Class<? extends Scroll> original) {
        if (original == ScrollOfUpgrade.class || scrollMapping == null || !scrollMapping.containsKey(original)) {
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

    private static void initializeArtifactShuffle(long seed) {
        shuffledArtifacts = getAllArtifactClasses();
        Collections.shuffle(shuffledArtifacts, new Random(seed ^ SALT_ARTIFACT));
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
        return pool.isEmpty() ? null : Reflection.newInstance(com.watabou.utils.Random.element(pool));
    }

    private static void initializeRingShuffle(long seed) {
        shuffledRings = getAllRingClasses();
        Collections.shuffle(shuffledRings, new Random(seed ^ SALT_RING));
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
        return pool.isEmpty() ? null : Reflection.newInstance(com.watabou.utils.Random.element(pool));
    }

    private static void initializeTrinketShuffle(long seed) {
        shuffledTrinkets = getAllTrinketClasses();
        Collections.shuffle(shuffledTrinkets, new Random(seed ^ SALT_TRINKET));
    }

    public static Trinket getRandomTrinket() {
        ArrayList<Class<? extends Trinket>> pool =
                (shuffledTrinkets != null && !shuffledTrinkets.isEmpty())
                        ? shuffledTrinkets : getAllTrinketClasses();
        return pool.isEmpty() ? null : Reflection.newInstance(com.watabou.utils.Random.element(pool));
    }

    // ========================================================================
    // SHUFFLE WEAPON TYPES (EXCLUDES MagesStaff & Pickaxe)
    // ========================================================================

    @SuppressWarnings("unchecked")
    private static void initializeWeaponShuffle(long seed) {
        shuffledWeaponsByTier = new HashMap<>();
        int[] tierSizes = new int[Generator.wepTiers.length];
        ArrayList<Class<? extends MeleeWeapon>> allWeapons = new ArrayList<>();

        for (int t = 0; t < Generator.wepTiers.length; t++) {
            Generator.Category cat = Generator.wepTiers[t];
            int count = 0;
            for (Class<?> c : cat.classes) {
                if (c == MagesStaff.class || c == Pickaxe.class) continue;
                allWeapons.add((Class<? extends MeleeWeapon>) c);
                count++;
            }
            tierSizes[t] = count;
        }
        Collections.shuffle(allWeapons, new Random(seed ^ SALT_WEAPON));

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
        MeleeWeapon w = Reflection.newInstance(com.watabou.utils.Random.element(tierWeapons));
        return w != null ? w : new WornShortsword();
    }

    // ========================================================================
    // RANDOMIZED SHOP INVENTORY & PRICING
    // ========================================================================

    /**
     * Generates a fun, balanced supplementary/replacement shop inventory for {@code depth}.
     * Callers (ShopRoom) should keep essential progression items like Ankh and bags.
     */
    public ArrayList<Item> generateRandomShopInventory(int depth, Random rng) {
        ArrayList<Item> stock = new ArrayList<>();
        Random r = (rng != null) ? rng : new Random((seed != 0L ? seed : currentSeed) ^ (depth * 0x5EED540BL));
        int count = 4 + r.nextInt(4); // 4-7 randomized bonus/replacement wares

        for (int i = 0; i < count; i++) {
            float roll = r.nextFloat();
            Item item = null;
            if (roll < 0.22f) {
                item = Generator.random(Generator.Category.POTION);
                if (item instanceof PotionOfStrength) item = new PotionOfHealing();
            } else if (roll < 0.42f) {
                item = Generator.random(Generator.Category.SCROLL);
                if (item instanceof ScrollOfUpgrade) item = new ScrollOfIdentify();
            } else if (roll < 0.54f) {
                item = Generator.random(Generator.Category.STONE);
            } else if (roll < 0.66f) {
                item = Generator.random(Generator.Category.SEED);
            } else if (roll < 0.78f) {
                item = Generator.random(Generator.Category.WAND);
            } else if (roll < 0.88f) {
                item = getRandomRing();
            } else {
                item = getRandomArtifact();
            }

            if (item != null) {
                if (item instanceof MagesStaff || item instanceof Pickaxe) {
                    continue;
                }
                item.identify(false);
                stock.add(item);
            }
        }
        return stock;
    }

    /**
     * Returns a deterministic shop price multiplier in [0.6f .. 1.6f] per item & depth.
     */
    public float getShopPriceMultiplier(Item item) {
        if (item == null) {
            return 1.0f;
        }
        long baseSeed = (seed != 0L ? seed : currentSeed);
        long hash = baseSeed ^ (item.getClass().getName().hashCode() * 0x9E3779B9L) ^ (Dungeon.depth * 31L);
        Random r = new Random(hash);
        return 0.6f + r.nextFloat(); // [0.6, 1.6)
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
        if (rand.randomShopInventory) active.add("Shops");
        return active.isEmpty() ? "None" : String.join(", ", active);
    }
}
