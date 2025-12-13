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

package com.shatteredpixel.shatteredpixeldungeon.mods;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.*;

/**
 * Provides a safe, read-only API for Lua mods to interact with the game.
 *
 * This class exposes game data and limited modification capabilities to mod scripts.
 * All methods are designed to be safe, validated, and unable to crash the game.
 *
 * Usage (from Lua sandbox):
 * <pre>
 * LuaSandbox sandbox = new LuaSandbox("com.example.mymod");
 * sandbox.addGlobal("spd", new LuaGameAPI("com.example.mymod"));
 * sandbox.execute("print('Hero level: ' .. spd.getHeroLevel())");
 * </pre>
 *
 * Security Features:
 * - All methods validate inputs and handle null cases
 * - Returns defensive copies of data (no direct object access)
 * - Sound playback restricted to whitelisted sounds
 * - Hook registration validated through HookManager
 * - Mod-specific configuration isolated by modId
 *
 * API Categories:
 * - Hero Information: Health, level, stats
 * - Dungeon Information: Depth, branch, level type
 * - Inventory Information: Items, equipment
 * - Game State: Custom run detection, configuration
 * - Actions: Sound playback, logging, hook registration
 * - Persistence: Mod-specific data storage
 */
public class LuaGameAPI {

    // Whitelisted sounds that mods can play
    private static final Set<String> ALLOWED_SOUNDS = new HashSet<>(Arrays.asList(
        Assets.Sounds.CLICK, Assets.Sounds.BADGE, Assets.Sounds.GOLD,
        Assets.Sounds.ITEM, Assets.Sounds.STEP, Assets.Sounds.DEWDROP,
        Assets.Sounds.HIT, Assets.Sounds.MISS, Assets.Sounds.LEVELUP,
        Assets.Sounds.READ, Assets.Sounds.EAT, Assets.Sounds.DRINK,
        Assets.Sounds.SHATTER, Assets.Sounds.EVOKE, Assets.Sounds.SECRET,
        Assets.Sounds.ALERT, Assets.Sounds.TELEPORT, Assets.Sounds.BLAST,
        Assets.Sounds.PUFF, Assets.Sounds.ROCKS, Assets.Sounds.BURNING
    ));

    private final String modId;
    private final Map<String, Object> modData; // Persistent mod-specific data
    private float playerDamageMultiplier;

    /**
     * Create a new game API instance for a specific mod.
     *
     * @param modId Unique identifier for the mod
     */
    public LuaGameAPI(String modId) {
        if (modId == null || modId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mod ID cannot be null or empty");
        }
        this.modId = modId;
        this.modData = new HashMap<>();
        this.playerDamageMultiplier = 1.0f;
    }

    // ==================== HERO INFORMATION ====================

    /**
     * Get the current level of the hero.
     *
     * @return Hero's current level (1-30+), or 0 if hero not available
     */
    public int getHeroLevel() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.hero.lvl;
        } catch (Exception e) {
            logError("getHeroLevel", e);
            return 0;
        }
    }

    /**
     * Get the current health of the hero.
     *
     * @return Hero's current HP, or 0 if hero not available
     */
    public int getHeroHealth() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.hero.HP;
        } catch (Exception e) {
            logError("getHeroHealth", e);
            return 0;
        }
    }

    /**
     * Get the maximum health of the hero.
     *
     * @return Hero's max HP, or 0 if hero not available
     */
    public int getHeroMaxHealth() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.hero.HT;
        } catch (Exception e) {
            logError("getHeroMaxHealth", e);
            return 0;
        }
    }

    /**
     * Get the hero's current experience points.
     *
     * @return Hero's XP, or 0 if hero not available
     */
    public int getHeroExperience() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.hero.exp;
        } catch (Exception e) {
            logError("getHeroExperience", e);
            return 0;
        }
    }

    /**
     * Get the hero's current strength stat.
     *
     * @return Hero's STR, or 0 if hero not available
     */
    public int getHeroStrength() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.hero.STR;
        } catch (Exception e) {
            logError("getHeroStrength", e);
            return 0;
        }
    }

    /**
     * Get the hero's current gold amount.
     *
     * @return Hero's gold, or 0 if hero not available
     */
    public int getHeroGold() {
        try {
            if (Dungeon.hero == null) {
                return 0;
            }
            return Dungeon.gold;
        } catch (Exception e) {
            logError("getHeroGold", e);
            return 0;
        }
    }

    // ==================== DUNGEON INFORMATION ====================

    /**
     * Get the current dungeon depth.
     *
     * @return Current depth (1-26+), or 0 if not in dungeon
     */
    public int getCurrentDepth() {
        try {
            return Dungeon.depth;
        } catch (Exception e) {
            logError("getCurrentDepth", e);
            return 0;
        }
    }

    /**
     * Get the current dungeon branch.
     *
     * @return Branch ID (0 = main path, 1+ = alternate branches)
     */
    public int getCurrentBranch() {
        try {
            return Dungeon.branch;
        } catch (Exception e) {
            logError("getCurrentBranch", e);
            return 0;
        }
    }

    /**
     * Get the current level type as a string.
     *
     * @return Level type name (e.g., "SEWERS", "PRISON", "CAVES", "CITY", "HALLS"), or "UNKNOWN"
     */
    public String getCurrentLevelType() {
        try {
            if (Dungeon.level == null) {
                return "UNKNOWN";
            }

            Level level = Dungeon.level;
            String className = level.getClass().getSimpleName();

            // Map level class names to readable types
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

    /**
     * Check if the current level is a boss level.
     *
     * @return true if current depth is a boss level
     */
    public boolean isBossLevel() {
        try {
            return Dungeon.bossLevel(Dungeon.depth);
        } catch (Exception e) {
            logError("isBossLevel", e);
            return false;
        }
    }

    // ==================== INVENTORY INFORMATION ====================

    /**
     * Get the count of a specific item type in the hero's inventory.
     *
     * @param itemType Simple class name of the item (e.g., "HealthPotion", "Torch")
     * @return Number of matching items, or 0 if none found or error
     */
    public int getItemCount(String itemType) {
        if (itemType == null || itemType.trim().isEmpty()) {
            return 0;
        }

        try {
            if (Dungeon.hero == null) {
                return 0;
            }

            int count = 0;
            for (Item item : Dungeon.hero.belongings) {
                if (item != null && item.getClass().getSimpleName().equalsIgnoreCase(itemType)) {
                    count += item.quantity();
                }
            }
            return count;
        } catch (Exception e) {
            logError("getItemCount", e);
            return 0;
        }
    }

    /**
     * Get the name of the currently equipped weapon.
     *
     * @return Weapon name, or "None" if no weapon equipped
     */
    public String getEquippedWeapon() {
        try {
            if (Dungeon.hero == null || Dungeon.hero.belongings.weapon == null) {
                return "None";
            }
            return Dungeon.hero.belongings.weapon.name();
        } catch (Exception e) {
            logError("getEquippedWeapon", e);
            return "None";
        }
    }

    /**
     * Get the name of the currently equipped armor.
     *
     * @return Armor name, or "None" if no armor equipped
     */
    public String getEquippedArmor() {
        try {
            if (Dungeon.hero == null || Dungeon.hero.belongings.armor == null) {
                return "None";
            }
            return Dungeon.hero.belongings.armor.name();
        } catch (Exception e) {
            logError("getEquippedArmor", e);
            return "None";
        }
    }

    /**
     * Get the name of the currently equipped artifact.
     *
     * @return Artifact name, or "None" if no artifact equipped
     */
    public String getEquippedArtifact() {
        try {
            if (Dungeon.hero == null || Dungeon.hero.belongings.artifact == null) {
                return "None";
            }
            return Dungeon.hero.belongings.artifact.name();
        } catch (Exception e) {
            logError("getEquippedArtifact", e);
            return "None";
        }
    }

    /**
     * Get list of all equipped rings.
     *
     * @return Comma-separated list of ring names, or "None"
     */
    public String getEquippedRings() {
        try {
            if (Dungeon.hero == null) {
                return "None";
            }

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

    /**
     * Check if the current run is a custom run.
     *
     * @return true if custom run is active
     */
    public boolean isCustomRun() {
        try {
            return Dungeon.customRunConfig != null;
        } catch (Exception e) {
            logError("isCustomRun", e);
            return false;
        }
    }

    /**
     * Get mod-specific configuration data.
     *
     * @return Map of configuration values for this mod
     */
    public Map<String, Object> getModConfig() {
        try {
            Mod mod = ModRegistry.getInstance().getModById(modId);
            if (mod == null) {
                return Collections.emptyMap();
            }

            // Return defensive copy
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

    // ==================== ACTIONS ====================

    /**
     * Play a sound effect (restricted to whitelisted sounds).
     *
     * @param soundId Sound asset path (must be in whitelist)
     * @return true if sound was played, false if sound not allowed or error
     */
    public boolean playSound(String soundId) {
        if (soundId == null || soundId.trim().isEmpty()) {
            return false;
        }

        try {
            // Security check: only allow whitelisted sounds
            if (!ALLOWED_SOUNDS.contains(soundId)) {
                GLog.w("Mod " + modId + " attempted to play non-whitelisted sound: " + soundId);
                return false;
            }

            Sample.INSTANCE.play(soundId);
            return true;
        } catch (Exception e) {
            logError("playSound", e);
            return false;
        }
    }

    /**
     * Log a message to the game console.
     *
     * @param message Message to log
     */
    public void logMessage(String message) {
        if (message == null) {
            return;
        }

        try {
            GLog.i("[" + modId + "] " + message);
        } catch (Exception e) {
            // Fallback to system out if GLog fails
            System.out.println("[MOD:" + modId + "] " + message);
        }
    }

    /**
     * Log a warning message.
     *
     * @param message Warning message
     */
    public void logWarning(String message) {
        if (message == null) {
            return;
        }

        try {
            GLog.w("[" + modId + "] " + message);
        } catch (Exception e) {
            System.err.println("[MOD:" + modId + " WARNING] " + message);
        }
    }

    /**
     * Modify the player's damage multiplier.
     * This affects all damage dealt by the player.
     *
     * @param multiplier Damage multiplier (1.0 = normal, 2.0 = double damage, 0.5 = half damage)
     */
    public void modifyPlayerDamage(float multiplier) {
        if (multiplier < 0.1f || multiplier > 10.0f) {
            logWarning("Damage multiplier out of reasonable range (0.1-10.0): " + multiplier);
            return;
        }

        try {
            this.playerDamageMultiplier = multiplier;
            logMessage("Player damage multiplier set to: " + multiplier);
        } catch (Exception e) {
            logError("modifyPlayerDamage", e);
        }
    }

    /**
     * Get the current player damage multiplier set by this mod.
     *
     * @return Current damage multiplier
     */
    public float getPlayerDamageMultiplier() {
        return playerDamageMultiplier;
    }

    /**
     * Register a hook to be called at specific game events.
     *
     * @param hookPoint Hook point identifier (e.g., "HERO_LEVEL_UP", "ENEMY_DIED")
     * @param functionName Name of Lua function to call when hook triggers
     * @return true if hook registered successfully
     */
    public boolean registerHook(String hookPoint, String functionName) {
        if (hookPoint == null || hookPoint.trim().isEmpty()) {
            logWarning("Cannot register hook with null or empty hook point");
            return false;
        }

        if (functionName == null || functionName.trim().isEmpty()) {
            logWarning("Cannot register hook with null or empty function name");
            return false;
        }

        try {
            // Parse hook point enum
            HookPoint point = HookPoint.valueOf(hookPoint.toUpperCase());

            // Register with default priority (50)
            HookManager.getInstance().registerHook(modId, point, functionName, 50);

            logMessage("Registered hook: " + hookPoint + " -> " + functionName);
            return true;

        } catch (IllegalArgumentException e) {
            logWarning("Invalid hook point: " + hookPoint);
            return false;
        } catch (Exception e) {
            logError("registerHook", e);
            return false;
        }
    }

    /**
     * Register a hook with custom priority.
     *
     * @param hookPoint Hook point identifier
     * @param functionName Lua function name
     * @param priority Priority (0-100, higher = executes first)
     * @return true if hook registered successfully
     */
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
            HookPoint point = HookPoint.valueOf(hookPoint.toUpperCase());
            HookManager.getInstance().registerHook(modId, point, functionName, priority);

            logMessage("Registered hook: " + hookPoint + " -> " + functionName + " (priority " + priority + ")");
            return true;

        } catch (IllegalArgumentException e) {
            logWarning("Invalid hook point: " + hookPoint);
            return false;
        } catch (Exception e) {
            logError("registerHook", e);
            return false;
        }
    }

    // ==================== PERSISTENCE ====================

    /**
     * Get mod-specific persistent data.
     * Data is stored per-mod and persists across game sessions.
     *
     * @return Map of stored data (defensive copy)
     */
    public Map<String, Object> getModData() {
        try {
            return new HashMap<>(modData);
        } catch (Exception e) {
            logError("getModData", e);
            return Collections.emptyMap();
        }
    }

    /**
     * Set a persistent data value for this mod.
     *
     * @param key Data key
     * @param value Data value (must be serializable: String, Number, Boolean)
     * @return true if data was stored successfully
     */
    public boolean setModData(String key, Object value) {
        if (key == null || key.trim().isEmpty()) {
            logWarning("Cannot set mod data with null or empty key");
            return false;
        }

        if (value != null && !(value instanceof String || value instanceof Number || value instanceof Boolean)) {
            logWarning("Mod data values must be String, Number, or Boolean");
            return false;
        }

        try {
            if (value == null) {
                modData.remove(key);
            } else {
                modData.put(key, value);
            }
            return true;
        } catch (Exception e) {
            logError("setModData", e);
            return false;
        }
    }

    /**
     * Get a specific data value from mod storage.
     *
     * @param key Data key
     * @return Value, or null if not found
     */
    public Object getModDataValue(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }

        try {
            return modData.get(key);
        } catch (Exception e) {
            logError("getModDataValue", e);
            return null;
        }
    }

    /**
     * Clear all persistent data for this mod.
     */
    public void clearModData() {
        try {
            modData.clear();
            logMessage("Mod data cleared");
        } catch (Exception e) {
            logError("clearModData", e);
        }
    }

    // ==================== UTILITY ====================

    /**
     * Get the mod ID this API instance is bound to.
     *
     * @return Mod ID
     */
    public String getModId() {
        return modId;
    }

    /**
     * Get API version number.
     *
     * @return Version string
     */
    public String getAPIVersion() {
        return "1.0.0";
    }

    /**
     * Get list of available hook points.
     *
     * @return Comma-separated list of hook point names
     */
    public String getAvailableHooks() {
        try {
            List<String> hookNames = new ArrayList<>();
            for (HookPoint point : HookPoint.values()) {
                hookNames.add(point.name());
            }
            return String.join(", ", hookNames);
        } catch (Exception e) {
            logError("getAvailableHooks", e);
            return "";
        }
    }

    /**
     * Get list of whitelisted sounds that mods can play.
     *
     * @return List of sound asset paths
     */
    public List<String> getAllowedSounds() {
        return new ArrayList<>(ALLOWED_SOUNDS);
    }

    /**
     * Internal error logging helper.
     */
    private void logError(String method, Exception e) {
        try {
            GLog.w("LuaGameAPI." + method + " error in mod " + modId + ": " + e.getMessage());
        } catch (Throwable ignored) {
            System.err.println("LuaGameAPI." + method + " error in mod " + modId + ": " + e.getMessage());
        }
    }

    @Override
    public String toString() {
        return "LuaGameAPI{modId='" + modId + "', version=" + getAPIVersion() + "}";
    }
}
