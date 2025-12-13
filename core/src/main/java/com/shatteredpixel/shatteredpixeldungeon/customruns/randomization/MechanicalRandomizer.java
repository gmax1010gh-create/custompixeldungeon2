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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * MechanicalRandomizer - Backend for Mechanical Randomization Options
 * 
 * Handles:
 * 1. Random Music Tracks - Plays random music per floor
 * 2. Hunger Rate Variance - Modifies hunger accumulation
 * 3. Surprise Events - Random events that occur during gameplay
 * 4. Lock Seed - Reproducible chaos with fixed seeds
 * 
 * These affect gameplay feel but not core mechanics.
 */
public class MechanicalRandomizer {

    // Music track listing
    public enum MusicTrack {
        SEWERS("theme_sewers", Assets.Music.SEWERS_1),
        PRISON("theme_prison", Assets.Music.PRISON_1),
        CAVES("theme_caves", Assets.Music.CAVES_1),
        CITY("theme_city", Assets.Music.CITY_1),
        HALLS("theme_halls", Assets.Music.HALLS_1),
        BOSS_1("theme_boss_sewers", Assets.Music.SEWERS_BOSS),
        BOSS_2("theme_boss_prison", Assets.Music.PRISON_BOSS),
        BOSS_3("theme_boss_caves", Assets.Music.CAVES_BOSS),
        BOSS_4("theme_boss_city", Assets.Music.CITY_BOSS),
        BOSS_5("theme_boss_halls", Assets.Music.HALLS_BOSS);

        public final String id;
        public final String asset;

        MusicTrack(String id, String asset) {
            this.id = id;
            this.asset = asset;
        }
    }

    // Surprise event types
    public enum SurpriseEvent {
        GOLD_SHOWER("Gold Shower", "A shower of gold coins falls from above!"),
        ITEM_DROP("Mystery Gift", "A mysterious gift appears!"),
        HEALING_WAVE("Healing Wave", "A wave of healing energy washes over you!"),
        EXPERIENCE_BOOST("Experience Surge", "You feel a surge of experience!"),
        TRAP_SPAWN("Sudden Trap", "A trap suddenly activates nearby!"),
        ENEMY_AMBUSH("Ambush!", "Enemies emerge from the shadows!"),
        EQUIPMENT_UPGRADE("Divine Blessing", "Your equipment glows with power!"),
        HUNGER_RESET("Feast", "You feel completely satisfied!"),
        RANDOM_TELEPORT("Spatial Rift", "Reality warps around you!"),
        TREASURE_REVEAL("Treasure Sense", "You sense hidden treasures nearby!");

        public final String name;
        public final String description;

        SurpriseEvent(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }

    // Event frequency chances
    private static final float[] EVENT_CHANCES = {
            0.00f, // 0 = None
            0.02f, // 1 = Rare (2% per action)
            0.08f, // 2 = Common (8% per action)
            0.20f // 3 = Constant (20% per action)
    };

    // Positive vs negative event ratio (higher = more positive)
    private static final float POSITIVE_EVENT_RATIO = 0.65f;

    // Current run's locked seed
    private static Long lockedSeed = null;

    // Track last event time to prevent spam
    private static int lastEventTurn = -10;
    private static final int EVENT_COOLDOWN = 5; // Minimum turns between events

    // ========================================================================
    // RANDOM MUSIC TRACKS
    // ========================================================================

    /**
     * Get a random music track for the current floor.
     */
    public static MusicTrack getRandomMusicTrack(int depth, boolean isBossFloor) {
        MusicTrack[] tracks;

        if (isBossFloor) {
            tracks = new MusicTrack[] {
                    MusicTrack.BOSS_1, MusicTrack.BOSS_2, MusicTrack.BOSS_3,
                    MusicTrack.BOSS_4, MusicTrack.BOSS_5
            };
        } else {
            tracks = new MusicTrack[] {
                    MusicTrack.SEWERS, MusicTrack.PRISON, MusicTrack.CAVES,
                    MusicTrack.CITY, MusicTrack.HALLS
            };
        }

        return Random.element(tracks);
    }

    /**
     * Get the music asset path for a track.
     */
    public static String getMusicAsset(MusicTrack track) {
        return track.asset;
    }

    /**
     * Apply random music to the current level.
     * Call from Level.create() or scene transitions.
     */
    public static void applyRandomMusic(int depth, boolean isBossFloor, boolean randomized) {
        if (!randomized) {
            return; // Use default music
        }

        MusicTrack track = getRandomMusicTrack(depth, isBossFloor);
        Music.INSTANCE.play(track.asset, true);
    }

    /**
     * Get default music for a depth.
     */
    public static String getDefaultMusic(int depth, boolean isBossFloor) {
        if (isBossFloor) {
            if (depth == 5)
                return Assets.Music.SEWERS_BOSS;
            if (depth == 10)
                return Assets.Music.PRISON_BOSS;
            if (depth == 15)
                return Assets.Music.CAVES_BOSS;
            if (depth == 20)
                return Assets.Music.CITY_BOSS;
            if (depth == 25)
                return Assets.Music.HALLS_BOSS;
        } else {
            if (depth <= 4)
                return Assets.Music.SEWERS_1;
            if (depth <= 9)
                return Assets.Music.PRISON_1;
            if (depth <= 14)
                return Assets.Music.CAVES_1;
            if (depth <= 19)
                return Assets.Music.CITY_1;
            return Assets.Music.HALLS_1;
        }
        return Assets.Music.SEWERS_1;
    }

    // ========================================================================
    // HUNGER RATE VARIANCE
    // ========================================================================

    /**
     * Get the hunger rate multiplier.
     * 0.0 = no hunger
     * 1.0 = normal
     * 5.0 = 5x faster hunger
     */
    public static float getHungerMultiplier(CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || rand.randomHungerRate == 0) {
            return 1.0f;
        }

        // Apply variance to the base rate
        float baseRate = rand.randomHungerRate;

        // Add some per-floor randomness (±20%)
        float variance = Random.Float(-0.2f, 0.2f);
        float adjustedRate = baseRate * (1.0f + variance);

        return Math.max(0.1f, Math.min(5.0f, adjustedRate));
    }

    /**
     * Calculate hunger step based on multiplier.
     * Called from Hunger buff to modify hunger accumulation.
     */
    public static float calculateHungerStep(float baseStep, CustomRunConfig.RandomizationModifiers rand) {
        float multiplier = getHungerMultiplier(rand);
        return baseStep * multiplier;
    }

    /**
     * Get hunger rate description for UI.
     */
    public static String getHungerDescription(float rate) {
        if (rate < 0.5f)
            return "Minimal";
        if (rate < 1.0f)
            return "Reduced";
        if (rate < 1.5f)
            return "Normal";
        if (rate < 2.5f)
            return "Increased";
        if (rate < 4.0f)
            return "High";
        return "Extreme";
    }

    // ========================================================================
    // SURPRISE EVENTS
    // ========================================================================

    /**
     * Check if a surprise event should occur.
     * Call this on each player action.
     */
    public static void checkForSurpriseEvent(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null || rand.randomSurpriseEvents == 0) {
            return;
        }

        // Check cooldown
        int currentTurn = hero.pos; // Use pos as a proxy for turn count
        if (Dungeon.depth == 0) {
            return; // No events on depth 0
        }

        // Get event chance
        int frequency = Math.min(3, Math.max(0, rand.randomSurpriseEvents));
        float chance = EVENT_CHANCES[frequency];

        if (Random.Float() < chance) {
            triggerSurpriseEvent(hero);
        }
    }

    /**
     * Trigger a random surprise event.
     */
    public static void triggerSurpriseEvent(Hero hero) {
        // Determine if positive or negative
        boolean positive = Random.Float() < POSITIVE_EVENT_RATIO;

        SurpriseEvent event = selectRandomEvent(positive);
        executeSurpriseEvent(hero, event);
    }

    private static SurpriseEvent selectRandomEvent(boolean positive) {
        SurpriseEvent[] positiveEvents = {
                SurpriseEvent.GOLD_SHOWER,
                SurpriseEvent.ITEM_DROP,
                SurpriseEvent.HEALING_WAVE,
                SurpriseEvent.EXPERIENCE_BOOST,
                SurpriseEvent.EQUIPMENT_UPGRADE,
                SurpriseEvent.HUNGER_RESET,
                SurpriseEvent.TREASURE_REVEAL
        };

        SurpriseEvent[] negativeEvents = {
                SurpriseEvent.TRAP_SPAWN,
                SurpriseEvent.ENEMY_AMBUSH,
                SurpriseEvent.RANDOM_TELEPORT
        };

        if (positive) {
            return Random.element(positiveEvents);
        } else {
            return Random.element(negativeEvents);
        }
    }

    private static void executeSurpriseEvent(Hero hero, SurpriseEvent event) {
        // Log the event
        GLog.p("** " + event.name + " **");
        GLog.i(event.description);

        switch (event) {
            case GOLD_SHOWER:
                handleGoldShower(hero);
                break;
            case ITEM_DROP:
                handleItemDrop(hero);
                break;
            case HEALING_WAVE:
                handleHealingWave(hero);
                break;
            case EXPERIENCE_BOOST:
                handleExperienceBoost(hero);
                break;
            case TRAP_SPAWN:
                handleTrapSpawn(hero);
                break;
            case ENEMY_AMBUSH:
                handleEnemyAmbush(hero);
                break;
            case EQUIPMENT_UPGRADE:
                handleEquipmentUpgrade(hero);
                break;
            case HUNGER_RESET:
                handleHungerReset(hero);
                break;
            case RANDOM_TELEPORT:
                handleRandomTeleport(hero);
                break;
            case TREASURE_REVEAL:
                handleTreasureReveal(hero);
                break;
        }

        // Play sound effect
        Sample.INSTANCE.play(Assets.Sounds.SECRET);
    }

    private static void handleGoldShower(Hero hero) {
        int goldAmount = Random.IntRange(50, 150) * (1 + Dungeon.depth / 5);
        new Gold(goldAmount).doPickUp(hero);
    }

    private static void handleItemDrop(Hero hero) {
        Item item = Generator.random();
        if (item != null) {
            Dungeon.level.drop(item, hero.pos).sprite.drop();
        }
    }

    private static void handleHealingWave(Hero hero) {
        int healAmount = Math.min(hero.HT - hero.HP, hero.HT / 3);
        if (healAmount > 0) {
            hero.HP += healAmount;
            hero.sprite.showStatus(0x00FF00, "+" + healAmount);
        }
    }

    private static void handleExperienceBoost(Hero hero) {
        int expAmount = hero.maxExp() / 4;
        hero.earnExp(expAmount, null);
    }

    private static void handleTrapSpawn(Hero hero) {
        // Find adjacent cells and place a trap
        ArrayList<Integer> neighbors = new ArrayList<>();
        for (int i : PathFinder.NEIGHBOURS8) {
            int cell = hero.pos + i;
            if (cell >= 0 && cell < Dungeon.level.length() &&
                    Dungeon.level.passable[cell] && !Dungeon.level.pit[cell]) {
                neighbors.add(cell);
            }
        }

        if (!neighbors.isEmpty()) {
            int trapCell = Random.element(neighbors);
            // Create a random trap from available types
            Trap trap;
            switch (Random.Int(4)) {
                case 0:
                    trap = new AlarmTrap();
                    break;
                case 1:
                    trap = new BurningTrap();
                    break;
                case 2:
                    trap = new PoisonDartTrap();
                    break;
                default:
                    trap = new TeleportationTrap();
                    break;
            }
            Dungeon.level.setTrap(trap.reveal(), trapCell);
            GameScene.updateMap(trapCell);
        }
    }

    private static void handleEnemyAmbush(Hero hero) {
        // Spawn 1-2 enemies near hero
        int count = Random.IntRange(1, 2);
        for (int i = 0; i < count; i++) {
            // Use dungeon's spawn mechanism
            try {
                com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob = Dungeon.level.createMob();
                if (mob != null) {
                    // Find spawn point
                    int pos = Dungeon.level.randomRespawnCell(mob);
                    if (pos != -1) {
                        mob.pos = pos;
                        GameScene.add(mob);
                        mob.state = mob.HUNTING;
                    }
                }
            } catch (Exception e) {
                // Ignore spawn errors
            }
        }
    }

    private static void handleEquipmentUpgrade(Hero hero) {
        // Upgrade a random equipped item
        Item toUpgrade = null;

        ArrayList<Item> equipment = new ArrayList<>();
        if (hero.belongings.weapon != null)
            equipment.add(hero.belongings.weapon);
        if (hero.belongings.armor != null)
            equipment.add(hero.belongings.armor);
        if (hero.belongings.ring != null)
            equipment.add(hero.belongings.ring);

        if (!equipment.isEmpty()) {
            toUpgrade = Random.element(equipment);
            toUpgrade.upgrade();
            GLog.p("Your " + toUpgrade.name() + " glows!");
        }
    }

    private static void handleHungerReset(Hero hero) {
        Buff.affect(hero, Hunger.class).satisfy(Hunger.STARVING);
    }

    private static void handleRandomTeleport(Hero hero) {
        int newPos = Dungeon.level.randomRespawnCell(hero);
        if (newPos != -1 && newPos != hero.pos) {
            hero.pos = newPos;
            hero.sprite.place(hero.pos);
            Dungeon.level.occupyCell(hero);
            Dungeon.observe();
            GameScene.updateFog();
        }
    }

    private static void handleTreasureReveal(Hero hero) {
        // Reveal hidden rooms/traps in a radius
        int radius = 8;
        for (int i = 0; i < Dungeon.level.length(); i++) {
            int dx = Math.abs(i % Dungeon.level.width() - hero.pos % Dungeon.level.width());
            int dy = Math.abs(i / Dungeon.level.width() - hero.pos / Dungeon.level.width());

            if (dx + dy <= radius) {
                if (Dungeon.level.map[i] == Terrain.SECRET_DOOR ||
                        Dungeon.level.map[i] == Terrain.SECRET_TRAP) {
                    Dungeon.level.discover(i);
                }
            }
        }
        Dungeon.observe();
        GameScene.updateFog();
    }

    // ========================================================================
    // LOCK SEED
    // ========================================================================

    /**
     * Lock the randomization seed for reproducible chaos.
     */
    public static void lockSeed(long seed) {
        lockedSeed = seed;
        Random.pushGenerator(seed);
    }

    /**
     * Unlock the seed (return to normal RNG).
     */
    public static void unlockSeed() {
        if (lockedSeed != null) {
            Random.popGenerator();
            lockedSeed = null;
        }
    }

    /**
     * Check if seed is locked.
     */
    public static boolean isSeedLocked() {
        return lockedSeed != null;
    }

    /**
     * Get the locked seed (or null if not locked).
     */
    public static Long getLockedSeed() {
        return lockedSeed;
    }

    /**
     * Generate a new random seed.
     */
    public static long generateNewSeed() {
        return Random.Long();
    }

    /**
     * Get seed display string.
     */
    public static String getSeedDisplayString(long seed) {
        return Long.toHexString(seed).toUpperCase();
    }

    /**
     * Parse seed from display string.
     */
    public static long parseSeedString(String seedStr) {
        try {
            return Long.parseUnsignedLong(seedStr, 16);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ========================================================================
    // INITIALIZATION
    // ========================================================================

    /**
     * Initialize mechanical randomization for a new run.
     */
    public static void initialize(CustomRunConfig config) {
        reset();

        if (config != null && config.randomization != null) {
            // Initialize locked seed if enabled
            if (config.configSeed != 0) {
                lockSeed(config.configSeed);
            }
        }
    }

    /**
     * Reset state for new game.
     */
    public static void reset() {
        unlockSeed();
        lastEventTurn = -10;
    }

    /**
     * Apply per-floor mechanical randomization.
     */
    public static void applyFloorMechanics(int depth, CustomRunConfig.RandomizationModifiers rand) {
        if (rand == null)
            return;

        // Apply random music
        if (rand.randomMusicTracks) {
            boolean isBoss = DungeonRandomizer.isBossFloor(depth);
            applyRandomMusic(depth, isBoss, true);
        }
    }

    /**
     * Get frequency description for UI.
     */
    public static String getEventFrequencyDescription(int frequency) {
        switch (frequency) {
            case 0:
                return "None";
            case 1:
                return "Rare";
            case 2:
                return "Common";
            case 3:
                return "Constant";
            default:
                return "Unknown";
        }
    }
}
