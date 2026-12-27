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

package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Safe Lua API exposed to mod scripts under the {@code spd} global.
 *
 * Provides:
 * - Hero, dungeon, and inventory read getters
 * - Hero mutators (HP, HT, STR, gold, exp, buffs)
 * - Global stat multipliers aggregated across enabled mods (player damage, enemy damage, enemy HP, drop rate)
 * - Item & mob spawners via reflection-backed safe class lookup
 * - Sound playback, HUD logging, hook registration
 * - Real Bundle-persisted per-mod data storage
 */
public class LuaGameAPI {

    private static final String MOD_DATA_PREFIX = "mod_data_";

    // Aggregated multipliers across active mods (modId -> multiplier)
    private static final Map<String, Float> PLAYER_DAMAGE_MODS = new ConcurrentHashMap<>();
    private static final Map<String, Float> ENEMY_DAMAGE_MODS = new ConcurrentHashMap<>();
    private static final Map<String, Float> ENEMY_HEALTH_MODS = new ConcurrentHashMap<>();
    private static final Map<String, Float> DROP_RATE_MODS = new ConcurrentHashMap<>();

    private static final Set<String> ALLOWED_SOUNDS = new HashSet<>(Arrays.asList(
            Assets.Sounds.CLICK, Assets.Sounds.BADGE, Assets.Sounds.GOLD,
            Assets.Sounds.ITEM, Assets.Sounds.STEP, Assets.Sounds.DEWDROP,
            Assets.Sounds.HIT, Assets.Sounds.MISS, Assets.Sounds.LEVELUP,
            Assets.Sounds.READ, Assets.Sounds.EAT, Assets.Sounds.DRINK,
            Assets.Sounds.SHATTER, Assets.Sounds.EVOKE, Assets.Sounds.SECRET,
            Assets.Sounds.ALERT, Assets.Sounds.TELEPORT, Assets.Sounds.BLAST,
            Assets.Sounds.PUFF, Assets.Sounds.ROCKS, Assets.Sounds.BURNING
    ));

    private static final String[] ITEM_PACKAGES = {
            "com.shatteredpixel.shatteredpixeldungeon.items.",
            "com.shatteredpixel.shatteredpixeldungeon.items.potions.",
            "com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.",
            "com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.",
            "com.shatteredpixel.shatteredpixeldungeon.items.scrolls.",
            "com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.",
            "com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.",
            "com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.",
            "com.shatteredpixel.shatteredpixeldungeon.items.armor.",
            "com.shatteredpixel.shatteredpixeldungeon.items.wands.",
            "com.shatteredpixel.shatteredpixeldungeon.items.rings.",
            "com.shatteredpixel.shatteredpixeldungeon.items.artifacts.",
            "com.shatteredpixel.shatteredpixeldungeon.items.food.",
            "com.shatteredpixel.shatteredpixeldungeon.items.bombs.",
            "com.shatteredpixel.shatteredpixeldungeon.items.stones.",
            "com.shatteredpixel.shatteredpixeldungeon.items.keys.",
            "com.shatteredpixel.shatteredpixeldungeon.items.bags.",
            "com.shatteredpixel.shatteredpixeldungeon.items.trinkets."
    };

    private static final String[] MOB_PACKAGES = {
            "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.",
            "com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs."
    };

    private static final Map<String, String> ITEM_ALIASES = new HashMap<>();
    static {
        ITEM_ALIASES.put("HealthPotion", "PotionOfHealing");
        ITEM_ALIASES.put("UpgradeScroll", "ScrollOfUpgrade");
        ITEM_ALIASES.put("IdentifyScroll", "ScrollOfIdentify");
        ITEM_ALIASES.put("Food", "Food");
        ITEM_ALIASES.put("Ration", "Food");
        ITEM_ALIASES.put("Pasty", "Pasty");
        ITEM_ALIASES.put("Gold", "Gold");
        ITEM_ALIASES.put("Torch", "Torch");
        ITEM_ALIASES.put("Ankh", "Ankh");
        ITEM_ALIASES.put("SkeletonKey", "WornKey");
    }

    private final String modId;
    private final Map<String, Object> modData;
    private float playerDamageMultiplier = 1.0f;
    private float enemyDamageMultiplier = 1.0f;
    private float enemyHealthMultiplier = 1.0f;
    private float dropRateMultiplier = 1.0f;

    public LuaGameAPI(String modId) {
        if (modId == null || modId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mod ID cannot be null or empty");
        }
        this.modId = modId;
        this.modData = new HashMap<>();
        loadModData();
    }

    // ==================== STATIC MODIFIER AGGREGATION ====================

    public static float getAggregatePlayerDamageMultiplier() {
        return aggregateMultiplier(PLAYER_DAMAGE_MODS);
    }

    public static float getAggregateEnemyDamageMultiplier() {
        return aggregateMultiplier(ENEMY_DAMAGE_MODS);
    }

    public static float getAggregateEnemyHealthMultiplier() {
        return aggregateMultiplier(ENEMY_HEALTH_MODS);
    }

    public static float getAggregateDropRateMultiplier() {
        return aggregateMultiplier(DROP_RATE_MODS);
    }

    private static float aggregateMultiplier(Map<String, Float> map) {
        if (map.isEmpty()) return 1.0f;
        float mult = 1.0f;
        for (Float v : map.values()) {
            if (v != null && v > 0f) {
                mult *= v;
            }
        }
        return Math.max(0.05f, Math.min(20.0f, mult));
    }

    public static void clearModifiersForMod(String modId) {
        if (modId == null) return;
        PLAYER_DAMAGE_MODS.remove(modId);
        ENEMY_DAMAGE_MODS.remove(modId);
        ENEMY_HEALTH_MODS.remove(modId);
        DROP_RATE_MODS.remove(modId);
        EndlessModeHelper.clearForMod(modId);
    }

    public static void clearAllModifiers() {
        PLAYER_DAMAGE_MODS.clear();
        ENEMY_DAMAGE_MODS.clear();
        ENEMY_HEALTH_MODS.clear();
        DROP_RATE_MODS.clear();
        EndlessModeHelper.clearAll();
    }

    // ==================== HERO INFORMATION ====================

    public int getHeroLevel() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.lvl : 0;
        } catch (Exception e) {
            logError("getHeroLevel", e);
            return 0;
        }
    }

    public int getHeroHealth() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.HP : 0;
        } catch (Exception e) {
            logError("getHeroHealth", e);
            return 0;
        }
    }

    public int getHeroMaxHealth() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.HT : 0;
        } catch (Exception e) {
            logError("getHeroMaxHealth", e);
            return 0;
        }
    }

    public int getHeroExperience() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.exp : 0;
        } catch (Exception e) {
            logError("getHeroExperience", e);
            return 0;
        }
    }

    public int getHeroStrength() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.STR : 0;
        } catch (Exception e) {
            logError("getHeroStrength", e);
            return 0;
        }
    }

    public int getHeroGold() {
        try {
            return Dungeon.hero != null ? Dungeon.gold : 0;
        } catch (Exception e) {
            logError("getHeroGold", e);
            return 0;
        }
    }

    public int getHeroPos() {
        try {
            return Dungeon.hero != null ? Dungeon.hero.pos : -1;
        } catch (Exception e) {
            logError("getHeroPos", e);
            return -1;
        }
    }

    public String getHeroClass() {
        try {
            return (Dungeon.hero != null && Dungeon.hero.heroClass != null)
                    ? Dungeon.hero.heroClass.name() : "UNKNOWN";
        } catch (Exception e) {
            logError("getHeroClass", e);
            return "UNKNOWN";
        }
    }

    // ==================== HERO MUTATORS ====================

    public boolean setHeroHP(int hp) {
        try {
            if (Dungeon.hero == null) return false;
            Dungeon.hero.HP = Math.max(0, Math.min(Dungeon.hero.HT, hp));
            return true;
        } catch (Exception e) {
            logError("setHeroHP", e);
            return false;
        }
    }

    public boolean healHero(int amount) {
        try {
            if (Dungeon.hero == null || amount <= 0) return false;
            Dungeon.hero.HP = Math.min(Dungeon.hero.HT, Dungeon.hero.HP + amount);
            return true;
        } catch (Exception e) {
            logError("healHero", e);
            return false;
        }
    }

    public boolean damageHero(int amount) {
        try {
            if (Dungeon.hero == null || amount <= 0) return false;
            Dungeon.hero.damage(amount, this);
            return true;
        } catch (Exception e) {
            logError("damageHero", e);
            return false;
        }
    }

    public boolean setHeroHT(int ht) {
        try {
            if (Dungeon.hero == null || ht < 1) return false;
            Dungeon.hero.HT = Math.min(9999, ht);
            if (Dungeon.hero.HP > Dungeon.hero.HT) {
                Dungeon.hero.HP = Dungeon.hero.HT;
            }
            return true;
        } catch (Exception e) {
            logError("setHeroHT", e);
            return false;
        }
    }

    public boolean setHeroSTR(int str) {
        try {
            if (Dungeon.hero == null || str < 1) return false;
            Dungeon.hero.STR = Math.min(99, str);
            return true;
        } catch (Exception e) {
            logError("setHeroSTR", e);
            return false;
        }
    }

    public boolean giveGold(int amount) {
        try {
            if (Dungeon.hero == null) return false;
            Dungeon.gold = Math.max(0, Dungeon.gold + amount);
            return true;
        } catch (Exception e) {
            logError("giveGold", e);
            return false;
        }
    }

    public boolean giveExp(int amount) {
        try {
            if (Dungeon.hero == null || amount <= 0) return false;
            Dungeon.hero.earnExp(amount, this.getClass());
            return true;
        } catch (Exception e) {
            logError("giveExp", e);
            return false;
        }
    }

    public boolean grantBuff(String buffName, float duration) {
        if (buffName == null || buffName.trim().isEmpty() || Dungeon.hero == null) {
            return false;
        }
        try {
            Hero hero = Dungeon.hero;
            float dur = Math.max(1f, duration);
            String key = buffName.trim().toLowerCase(Locale.ROOT);
            switch (key) {
                case "haste":
                    Buff.prolong(hero, Haste.class, dur);
                    return true;
                case "bless":
                    Buff.prolong(hero, Bless.class, dur);
                    return true;
                case "invisibility":
                    Buff.prolong(hero, Invisibility.class, dur);
                    return true;
                case "mindvision":
                case "mind_vision":
                    Buff.prolong(hero, MindVision.class, dur);
                    return true;
                case "levitation":
                    Buff.prolong(hero, Levitation.class, dur);
                    return true;
                case "recharging":
                    Buff.prolong(hero, Recharging.class, dur);
                    return true;
                case "adrenaline":
                    Buff.prolong(hero, Adrenaline.class, dur);
                    return true;
                case "light":
                    Buff.prolong(hero, Light.class, dur);
                    return true;
                case "stamina":
                    Buff.prolong(hero, Stamina.class, dur);
                    return true;
                case "foresight":
                    Buff.prolong(hero, Foresight.class, dur);
                    return true;
                case "magicimmune":
                case "magic_immune":
                    Buff.prolong(hero, MagicImmune.class, dur);
                    return true;
                case "blobimmunity":
                case "blob_immunity":
                    Buff.prolong(hero, BlobImmunity.class, dur);
                    return true;
                case "fireimbue":
                case "fire_imbue":
                    Buff.affect(hero, FireImbue.class).set(dur);
                    return true;
                case "frostimbue":
                case "frost_imbue":
                    Buff.affect(hero, FrostImbue.class, dur);
                    return true;
                case "toxicimbue":
                case "toxic_imbue":
                    Buff.affect(hero, ToxicImbue.class).set(dur);
                    return true;
                case "barkskin":
                    Buff.affect(hero, Barkskin.class).set(Math.max(1, (int) (dur / 2f)), (int) dur);
                    return true;
                case "shield":
                case "barrier":
                    Buff.affect(hero, Barrier.class).setShield((int) dur);
                    return true;
                case "healing":
                    Buff.affect(hero, Healing.class).setHeal((int) dur, 0.25f, 0);
                    return true;
                case "poison":
                    Buff.affect(hero, Poison.class).set(dur);
                    return true;
                case "burning":
                    Buff.affect(hero, Burning.class).reignite(hero, dur);
                    return true;
                case "frost":
                    Buff.prolong(hero, Frost.class, dur);
                    return true;
                case "paralysis":
                    Buff.prolong(hero, Paralysis.class, dur);
                    return true;
                case "roots":
                    Buff.prolong(hero, Roots.class, dur);
                    return true;
                case "weakness":
                    Buff.prolong(hero, Weakness.class, dur);
                    return true;
                case "vulnerable":
                    Buff.prolong(hero, Vulnerable.class, dur);
                    return true;
                case "slow":
                    Buff.prolong(hero, Slow.class, dur);
                    return true;
                default:
                    logWarning("Unknown buff name: " + buffName);
                    return false;
            }
        } catch (Exception e) {
            logError("grantBuff", e);
            return false;
        }
    }

    // ==================== ITEM & MOB SPAWNERS ====================

    public boolean giveItem(String className) {
        return giveItem(className, 0);
    }

    public boolean giveItem(String className, int level) {
        try {
            if (Dungeon.hero == null || className == null || className.trim().isEmpty()) {
                return false;
            }
            Item item = instantiateItem(className.trim(), level);
            if (item == null) {
                logWarning("Unknown item class: " + className);
                return false;
            }
            if (!item.collect(Dungeon.hero.belongings.backpack)) {
                if (Dungeon.level != null) {
                    Dungeon.level.drop(item, Dungeon.hero.pos).sprite.drop();
                }
            }
            return true;
        } catch (Exception e) {
            logError("giveItem", e);
            return false;
        }
    }

    public boolean dropItem(String className, int pos, int level) {
        try {
            if (Dungeon.level == null || className == null || className.trim().isEmpty()) {
                return false;
            }
            Item item = instantiateItem(className.trim(), level);
            if (item == null) {
                logWarning("Unknown item class: " + className);
                return false;
            }
            int cell = (pos >= 0 && pos < Dungeon.level.length()) ? pos :
                    (Dungeon.hero != null ? Dungeon.hero.pos : 0);
            Dungeon.level.drop(item, cell).sprite.drop();
            return true;
        } catch (Exception e) {
            logError("dropItem", e);
            return false;
        }
    }

    private Item instantiateItem(String name, int level) {
        String resolved = ITEM_ALIASES.getOrDefault(name, name);
        Class<?> cls = findClass(resolved, ITEM_PACKAGES);
        if (cls == null && !resolved.equals(name)) {
            cls = findClass(name, ITEM_PACKAGES);
        }
        if (cls == null || !Item.class.isAssignableFrom(cls)) {
            return null;
        }
        try {
            Item item = (Item) cls.getDeclaredConstructor().newInstance();
            if (level > 0 && item.isUpgradable()) {
                item.upgrade(Math.min(level, 30));
            }
            item.identify(false);
            return item;
        } catch (Exception e) {
            logError("instantiateItem(" + name + ")", e);
            return null;
        }
    }

    public boolean spawnMob(String className, int pos) {
        try {
            if (Dungeon.level == null || className == null || className.trim().isEmpty()) {
                return false;
            }
            Class<?> cls = findClass(className.trim(), MOB_PACKAGES);
            if (cls == null || !Mob.class.isAssignableFrom(cls)) {
                logWarning("Unknown mob class: " + className);
                return false;
            }
            Mob mob = (Mob) cls.getDeclaredConstructor().newInstance();
            int spawnPos = pos;
            if (spawnPos < 0 || spawnPos >= Dungeon.level.length()
                    || !Dungeon.level.passable[spawnPos] || Actor.findChar(spawnPos) != null) {
                // Find an open adjacent cell around hero or requested pos
                int origin = (pos >= 0 && pos < Dungeon.level.length()) ? pos :
                        (Dungeon.hero != null ? Dungeon.hero.pos : Dungeon.level.entrance());
                List<Integer> candidates = new ArrayList<>();
                for (int n : PathFinder.NEIGHBOURS8) {
                    int c = origin + n;
                    if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c] && Actor.findChar(c) == null) {
                        candidates.add(c);
                    }
                }
                if (candidates.isEmpty()) {
                    spawnPos = Dungeon.level.randomRespawnCell(mob);
                } else {
                    spawnPos = Random.element(candidates);
                }
            }
            if (spawnPos < 0) return false;
            mob.pos = spawnPos;
            mob.state = mob.HUNTING;
            GameScene.add(mob);
            return true;
        } catch (Exception e) {
            logError("spawnMob", e);
            return false;
        }
    }

    private Class<?> findClass(String name, String[] packages) {
        try {
            if (name.contains(".")) {
                return Class.forName(name);
            }
        } catch (ClassNotFoundException ignored) {}

        for (String pkg : packages) {
            try {
                return Class.forName(pkg + name);
            } catch (ClassNotFoundException ignored) {}
        }
        return null;
    }

    // ==================== DUNGEON INFORMATION ====================

    public int getCurrentDepth() {
        try {
            return Dungeon.depth;
        } catch (Exception e) {
            logError("getCurrentDepth", e);
            return 0;
        }
    }

    public int getCurrentBranch() {
        try {
            return Dungeon.branch;
        } catch (Exception e) {
            logError("getCurrentBranch", e);
            return 0;
        }
    }

    public String getCurrentLevelType() {
        try {
            if (Dungeon.level == null) {
                return "UNKNOWN";
            }
            String className = Dungeon.level.getClass().getSimpleName();
            if (className.contains("Sewer")) return "SEWERS";
            if (className.contains("Prison")) return "PRISON";
            if (className.contains("Caves")) return "CAVES";
            if (className.contains("City")) return "CITY";
            if (className.contains("Halls")) return "HALLS";
            if (className.contains("Mining")) return "MINING";
            if (className.contains("DeadEnd")) return "DEAD_END";
            if (className.contains("LastLevel")) return "LAST_LEVEL";
            return className;
        } catch (Exception e) {
            logError("getCurrentLevelType", e);
            return "UNKNOWN";
        }
    }

    public boolean isBossLevel() {
        try {
            return Dungeon.bossLevel(Dungeon.depth);
        } catch (Exception e) {
            logError("isBossLevel", e);
            return false;
        }
    }

    // ==================== INVENTORY INFORMATION ====================

    public int getItemCount(String itemType) {
        if (itemType == null || itemType.trim().isEmpty()) {
            return 0;
        }
        try {
            if (Dungeon.hero == null) return 0;
            String alias = ITEM_ALIASES.getOrDefault(itemType.trim(), itemType.trim());
            int count = 0;
            for (Item item : Dungeon.hero.belongings) {
                if (item != null) {
                    String sn = item.getClass().getSimpleName();
                    if (sn.equalsIgnoreCase(itemType) || sn.equalsIgnoreCase(alias)) {
                        count += item.quantity();
                    }
                }
            }
            return count;
        } catch (Exception e) {
            logError("getItemCount", e);
            return 0;
        }
    }

    public String getEquippedWeapon() {
        try {
            return (Dungeon.hero != null && Dungeon.hero.belongings.weapon != null)
                    ? Dungeon.hero.belongings.weapon.name() : "None";
        } catch (Exception e) {
            logError("getEquippedWeapon", e);
            return "None";
        }
    }

    public String getEquippedArmor() {
        try {
            return (Dungeon.hero != null && Dungeon.hero.belongings.armor != null)
                    ? Dungeon.hero.belongings.armor.name() : "None";
        } catch (Exception e) {
            logError("getEquippedArmor", e);
            return "None";
        }
    }

    public String getEquippedArtifact() {
        try {
            return (Dungeon.hero != null && Dungeon.hero.belongings.artifact != null)
                    ? Dungeon.hero.belongings.artifact.name() : "None";
        } catch (Exception e) {
            logError("getEquippedArtifact", e);
            return "None";
        }
    }

    public String getEquippedRings() {
        try {
            if (Dungeon.hero == null) return "None";
            List<String> ringNames = new ArrayList<>();
            if (Dungeon.hero.belongings.ring != null) {
                ringNames.add(Dungeon.hero.belongings.ring.name());
            }
            if (Dungeon.hero.belongings.misc != null) {
                ringNames.add(Dungeon.hero.belongings.misc.name());
            }
            return ringNames.isEmpty() ? "None" : String.join(", ", ringNames);
        } catch (Exception e) {
            logError("getEquippedRings", e);
            return "None";
        }
    }

    // ==================== GAME STATE ====================

    public boolean isCustomRun() {
        try {
            return Dungeon.customRunConfig != null;
        } catch (Exception e) {
            logError("isCustomRun", e);
            return false;
        }
    }

    // ==================== ENDLESS MODE API ====================

    /**
     * Enable or disable Endless Mode for this mod with all default Endless Mode rules enabled:
     * no floor theme, no hero level cap, no boss floors, scaling floors, and scaling enemies.
     */
    public boolean setEndlessMode(boolean enabled) {
        return setEndlessMode(enabled, true, true, true, true, true);
    }

    /**
     * Enable or disable Endless Mode for this mod with explicit per-rule configuration.
     */
    public boolean setEndlessMode(boolean enabled, boolean noFloorTheme, boolean noLevelCap,
                                  boolean noBosses, boolean scalingFloors, boolean scalingEnemies) {
        try {
            EndlessModeHelper.setModEnabled(modId, enabled, noFloorTheme, noLevelCap, noBosses, scalingFloors, scalingEnemies);
            logMessage("Endless Mode " + (enabled ? "enabled" : "disabled")
                    + " (theme=" + !noFloorTheme + ", lvlCap=" + !noLevelCap
                    + ", bosses=" + !noBosses + ", scaleFloors=" + scalingFloors
                    + ", scaleEnemies=" + scalingEnemies + ")");
            return true;
        } catch (Exception e) {
            logError("setEndlessMode", e);
            return false;
        }
    }

    public boolean isEndlessMode() {
        try {
            return EndlessModeHelper.isActive();
        } catch (Exception e) {
            logError("isEndlessMode", e);
            return false;
        }
    }

    public float getEndlessScale() {
        try {
            return EndlessModeHelper.getCurrentCombinedScale();
        } catch (Exception e) {
            logError("getEndlessScale", e);
            return 1.0f;
        }
    }

    public float getEndlessFloorScale() {
        try {
            return EndlessModeHelper.getCurrentFloorScale();
        } catch (Exception e) {
            logError("getEndlessFloorScale", e);
            return 1.0f;
        }
    }

    public float getEndlessLevelScale() {
        try {
            return EndlessModeHelper.getCurrentLevelScale();
        } catch (Exception e) {
            logError("getEndlessLevelScale", e);
            return 1.0f;
        }
    }

    public Map<String, Object> getModConfig() {
        try {
            Mod mod = ModRegistry.getInstance().getModById(modId);
            if (mod == null) return Collections.emptyMap();
            Map<String, Object> config = new HashMap<>();
            config.put("id", mod.id);
            config.put("name", mod.name);
            config.put("version", mod.version);
            config.put("enabled", mod.enabled);
            return config;
        } catch (Exception e) {
            logError("getModConfig", e);
            return Collections.emptyMap();
        }
    }

    // ==================== ACTIONS & LOGGING ====================

    public boolean playSound(String soundId) {
        if (soundId == null || soundId.trim().isEmpty()) {
            return false;
        }
        try {
            if (!ALLOWED_SOUNDS.contains(soundId)) {
                logWarning("Attempted to play non-whitelisted sound: " + soundId);
                return false;
            }
            Sample.INSTANCE.play(soundId);
            return true;
        } catch (Exception e) {
            logError("playSound", e);
            return false;
        }
    }

    public void log(String message) {
        logMessage(message);
    }

    public void log(String level, String message) {
        if ("WARN".equalsIgnoreCase(level) || "WARNING".equalsIgnoreCase(level) || "ERROR".equalsIgnoreCase(level)) {
            logWarning(message);
        } else {
            logMessage(message);
        }
    }

    public void logMessage(String message) {
        if (message == null) return;
        try {
            if (Gdx.app != null) {
                GLog.i("[" + modId + "] " + message);
            } else {
                System.out.println("[MOD:" + modId + "] " + message);
            }
        } catch (Throwable e) {
            System.out.println("[MOD:" + modId + "] " + message);
        }
    }

    public void logWarning(String message) {
        if (message == null) return;
        try {
            if (Gdx.app != null) {
                GLog.w("[" + modId + "] " + message);
            } else {
                System.err.println("[MOD:" + modId + " WARNING] " + message);
            }
        } catch (Throwable e) {
            System.err.println("[MOD:" + modId + " WARNING] " + message);
        }
    }

    public void glog(String message) {
        if (message != null && Gdx.app != null) GLog.i(message);
    }

    public void glogPositive(String message) {
        if (message != null && Gdx.app != null) GLog.p(message);
    }

    public void glogWarning(String message) {
        if (message != null && Gdx.app != null) GLog.w(message);
    }

    public void glogNegative(String message) {
        if (message != null && Gdx.app != null) GLog.n(message);
    }

    // ==================== STAT MULTIPLIERS ====================

    public void modifyPlayerDamage(float multiplier) {
        if (multiplier < 0.1f || multiplier > 10.0f) {
            logWarning("Player damage multiplier out of range (0.1-10.0): " + multiplier);
            return;
        }
        this.playerDamageMultiplier = multiplier;
        PLAYER_DAMAGE_MODS.put(modId, multiplier);
        logMessage("Player damage multiplier set to: " + multiplier);
    }

    public float getPlayerDamageMultiplier() {
        return playerDamageMultiplier;
    }

    public void modifyEnemyDamage(float multiplier) {
        if (multiplier < 0.1f || multiplier > 10.0f) {
            logWarning("Enemy damage multiplier out of range (0.1-10.0): " + multiplier);
            return;
        }
        this.enemyDamageMultiplier = multiplier;
        ENEMY_DAMAGE_MODS.put(modId, multiplier);
        logMessage("Enemy damage multiplier set to: " + multiplier);
    }

    public float getEnemyDamageMultiplier() {
        return enemyDamageMultiplier;
    }

    public void modifyEnemyHealth(float multiplier) {
        if (multiplier < 0.1f || multiplier > 10.0f) {
            logWarning("Enemy health multiplier out of range (0.1-10.0): " + multiplier);
            return;
        }
        this.enemyHealthMultiplier = multiplier;
        ENEMY_HEALTH_MODS.put(modId, multiplier);
        logMessage("Enemy health multiplier set to: " + multiplier);
    }

    public float getEnemyHealthMultiplier() {
        return enemyHealthMultiplier;
    }

    public void modifyDropRate(float multiplier) {
        if (multiplier < 0.0f || multiplier > 10.0f) {
            logWarning("Drop rate multiplier out of range (0.0-10.0): " + multiplier);
            return;
        }
        this.dropRateMultiplier = multiplier;
        DROP_RATE_MODS.put(modId, multiplier);
        logMessage("Drop rate multiplier set to: " + multiplier);
    }

    public float getDropRateMultiplier() {
        return dropRateMultiplier;
    }

    // ==================== HOOK REGISTRATION ====================

    public boolean registerHook(String hookPoint, String functionName) {
        return registerHookWithPriority(hookPoint, functionName, 50);
    }

    public boolean registerHookWithPriority(String hookPoint, String functionName, int priority) {
        if (hookPoint == null || hookPoint.trim().isEmpty()) {
            logWarning("Cannot register hook with null or empty hook point");
            return false;
        }
        if (functionName == null || functionName.trim().isEmpty()) {
            logWarning("Cannot register hook with null or empty function name");
            return false;
        }
        if (priority < 0 || priority > 100) {
            logWarning("Hook priority must be between 0 and 100: " + priority);
            return false;
        }
        try {
            HookPoint point = Mod.resolveHookPoint(hookPoint);
            if (point == null) {
                logWarning("Invalid hook point: " + hookPoint);
                return false;
            }
            HookManager.getInstance().registerHook(modId, point, functionName, priority);
            logMessage("Registered hook: " + point + " -> " + functionName + " (priority " + priority + ")");
            return true;
        } catch (Exception e) {
            logError("registerHook", e);
            return false;
        }
    }

    // ==================== PERSISTENCE (BUNDLE-BACKED) ====================

    public Map<String, Object> getModData() {
        return new HashMap<>(modData);
    }

    public boolean setModData(String key, Object value) {
        if (key == null || key.trim().isEmpty()) {
            logWarning("Cannot set mod data with null or empty key");
            return false;
        }
        if (value != null && !(value instanceof String || value instanceof Number || value instanceof Boolean)) {
            logWarning("Mod data values must be String, Number, or Boolean");
            return false;
        }
        if (value == null) {
            modData.remove(key);
        } else {
            modData.put(key, value);
        }
        saveModData();
        return true;
    }

    public Object getModDataValue(String key) {
        if (key == null || key.trim().isEmpty()) return null;
        return modData.get(key);
    }

    public void clearModData() {
        modData.clear();
        saveModData();
        logMessage("Mod data cleared");
    }

    public void saveModData() {
        try {
            if (Gdx.app == null) return;
            Bundle bundle = new Bundle();
            List<String> keys = new ArrayList<>(modData.keySet());
            bundle.put("_keys", keys.toArray(new String[0]));
            for (String k : keys) {
                Object v = modData.get(k);
                if (v instanceof Boolean) {
                    bundle.put("t_" + k, "B");
                    bundle.put("v_" + k, (Boolean) v);
                } else if (v instanceof Integer || v instanceof Long) {
                    bundle.put("t_" + k, "L");
                    bundle.put("v_" + k, ((Number) v).longValue());
                } else if (v instanceof Number) {
                    bundle.put("t_" + k, "D");
                    bundle.put("v_" + k, ((Number) v).floatValue());
                } else if (v instanceof String) {
                    bundle.put("t_" + k, "S");
                    bundle.put("v_" + k, (String) v);
                }
            }
            SPDSettings.put(MOD_DATA_PREFIX + modId, bundle);
        } catch (Throwable ignored) {}
    }

    public void loadModData() {
        try {
            if (Gdx.app == null) return;
            Bundle bundle = SPDSettings.getBundle(MOD_DATA_PREFIX + modId);
            if (bundle == null) return;
            String[] keys = bundle.getStringArray("_keys");
            if (keys == null) return;
            modData.clear();
            for (String k : keys) {
                String type = bundle.getString("t_" + k);
                if ("B".equals(type)) {
                    modData.put(k, bundle.getBoolean("v_" + k));
                } else if ("L".equals(type)) {
                    modData.put(k, bundle.getLong("v_" + k));
                } else if ("D".equals(type)) {
                    modData.put(k, (double) bundle.getFloat("v_" + k));
                } else if ("S".equals(type)) {
                    modData.put(k, bundle.getString("v_" + k));
                }
            }
        } catch (Throwable ignored) {}
    }

    // ==================== UTILITY ====================

    public String getModId() {
        return modId;
    }

    public String getAPIVersion() {
        return "2.0.0";
    }

    public String getAvailableHooks() {
        List<String> hookNames = new ArrayList<>();
        for (HookPoint point : HookPoint.values()) {
            hookNames.add(point.name());
        }
        return String.join(", ", hookNames);
    }

    public List<String> getAllowedSounds() {
        return new ArrayList<>(ALLOWED_SOUNDS);
    }

    /**
     * Build a LuaTable binding all public instance methods of this API to {@code this}.
     * Supports BOTH dot syntax ({@code spd.modifyPlayerDamage(2.0)}) and colon syntax
     * ({@code spd:modifyPlayerDamage(2.0)}), including overloaded methods like {@code log} and {@code giveItem}.
     */
    public org.luaj.vm2.LuaTable toLuaTable() {
        final org.luaj.vm2.LuaTable table = new org.luaj.vm2.LuaTable();
        final LuaGameAPI self = this;
        Map<String, List<java.lang.reflect.Method>> byName = new HashMap<>();

        for (java.lang.reflect.Method m : LuaGameAPI.class.getDeclaredMethods()) {
            int mods = m.getModifiers();
            if (!java.lang.reflect.Modifier.isPublic(mods) || java.lang.reflect.Modifier.isStatic(mods)) {
                continue;
            }
            String name = m.getName();
            if ("toLuaTable".equals(name) || "toString".equals(name)) {
                continue;
            }
            byName.computeIfAbsent(name, k -> new ArrayList<>()).add(m);
        }

        for (Map.Entry<String, List<java.lang.reflect.Method>> entry : byName.entrySet()) {
            final String methodName = entry.getKey();
            final List<java.lang.reflect.Method> overloads = entry.getValue();
            table.set(methodName, new org.luaj.vm2.lib.VarArgFunction() {
                @Override
                public org.luaj.vm2.Varargs invoke(org.luaj.vm2.Varargs args) {
                    // Strip optional leading self if caller used colon syntax (spd:method(...))
                    int offset = 1;
                    int count = args.narg();
                    if (count >= 1) {
                        org.luaj.vm2.LuaValue first = args.arg(1);
                        if (first == table || (first.isuserdata() && first.touserdata() == self)) {
                            offset = 2;
                            count--;
                        }
                    }

                    java.lang.reflect.Method chosen = null;
                    Object[] javaArgs = null;
                    for (java.lang.reflect.Method candidate : overloads) {
                        Class<?>[] params = candidate.getParameterTypes();
                        if (params.length != count) continue;
                        Object[] converted = tryConvertArgs(args, offset, params);
                        if (converted != null) {
                            chosen = candidate;
                            javaArgs = converted;
                            break;
                        }
                    }

                    if (chosen == null) {
                        throw new org.luaj.vm2.LuaError(
                                "Invalid arguments for spd." + methodName + " (got " + count + " arg(s))");
                    }

                    try {
                        Object ret = chosen.invoke(self, javaArgs);
                        return LuaSandbox.toLuaValue(ret);
                    } catch (java.lang.reflect.InvocationTargetException e) {
                        Throwable cause = e.getCause() != null ? e.getCause() : e;
                        logWarning("LuaGameAPI." + methodName + " failed: " + cause.getMessage());
                        return org.luaj.vm2.LuaValue.NIL;
                    } catch (Exception e) {
                        logWarning("LuaGameAPI." + methodName + " invocation error: " + e.getMessage());
                        return org.luaj.vm2.LuaValue.NIL;
                    }
                }
            });
        }

        return table;
    }

    private static Object[] tryConvertArgs(org.luaj.vm2.Varargs args, int offset, Class<?>[] params) {
        Object[] out = new Object[params.length];
        for (int i = 0; i < params.length; i++) {
            org.luaj.vm2.LuaValue v = args.arg(offset + i);
            Class<?> p = params[i];
            if (v.isnil()) {
                if (p.isPrimitive()) return null;
                out[i] = null;
            } else if (p == int.class || p == Integer.class) {
                if (!v.isnumber()) return null;
                out[i] = v.toint();
            } else if (p == long.class || p == Long.class) {
                if (!v.isnumber()) return null;
                out[i] = v.tolong();
            } else if (p == float.class || p == Float.class) {
                if (!v.isnumber()) return null;
                out[i] = (float) v.todouble();
            } else if (p == double.class || p == Double.class) {
                if (!v.isnumber()) return null;
                out[i] = v.todouble();
            } else if (p == boolean.class || p == Boolean.class) {
                if (!v.isboolean()) return null;
                out[i] = v.toboolean();
            } else if (p == String.class) {
                if (!(v.isstring() || v.isnumber() || v.isboolean())) return null;
                out[i] = v.tojstring();
            } else if (p == Object.class) {
                if (v.isboolean()) out[i] = v.toboolean();
                else if (v.isint()) out[i] = v.toint();
                else if (v.isnumber()) out[i] = v.todouble();
                else if (v.isstring()) out[i] = v.tojstring();
                else if (v.isuserdata()) out[i] = v.touserdata();
                else out[i] = v;
            } else if (v.isuserdata() && p.isInstance(v.touserdata())) {
                out[i] = v.touserdata();
            } else {
                return null;
            }
        }
        return out;
    }

    private void logError(String method, Exception e) {
        logWarning("LuaGameAPI." + method + " error: " + e.getMessage());
    }

    @Override
    public String toString() {
        return "LuaGameAPI{modId='" + modId + "', version=" + getAPIVersion() + "}";
    }
}
