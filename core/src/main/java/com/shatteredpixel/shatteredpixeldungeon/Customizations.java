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

package com.shatteredpixel.shatteredpixeldungeon;

import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Customizations {
    
    // Active per-run snapshot of customization values. When non-null, getters use this
    // instead of global SPDSettings so that a save retains the settings it started with.
    private static Snapshot activeSnapshot = null;

    private static final String K_ATTACK = "attack";
    private static final String K_HEALTH = "health";
    private static final String K_SPEED = "speed";
    private static final String K_INVULN = "invuln";
    private static final String K_INF_HUNGER = "inf_hunger";
    private static final String K_THEME = "theme";

    // Bundling keys for extended maps
    private static final String K_FLOATS = "floats";
    private static final String K_INTS   = "ints";
    private static final String K_BOOLS  = "bools";
    private static final String K_STRS   = "strings";

    // Allowlist of keys that should be snapshotted per-run in addition to hero multipliers and theme
    // Visuals
    private static final String KEY_THEME = SPDSettings.KEY_THEME;
    private static final String KEY_CUSTOM_MODE = SPDSettings.KEY_CUSTOM_MODE;
    private static final String KEY_INVERT_COLORS = SPDSettings.KEY_INVERT_COLORS;
    private static final String KEY_CUSTOM_TEXT_COLOR = SPDSettings.KEY_CUSTOM_TEXT_COLOR;

    // Characters (custom hero settings)
    private static final String[] SNAP_INT_KEYS = new String[]{
            "custom_hero_starting_level",
            "custom_hero_starting_strength",
            "custom_hero_vision",
            "custom_hero_gold",
            // items/weapons
            "custom_crit_chance",
            // visuals
            KEY_CUSTOM_TEXT_COLOR
    };

    private static final String[] SNAP_FLOAT_KEYS = new String[]{
            // hero tuning
            "custom_hero_exp_gain_multiplier",
            "custom_hero_accuracy",
            "custom_hero_evasion",
            // items - gear
            "custom_upgrade_chance",
            "custom_enchant_chance",
            "custom_identify_chance",
            "custom_armor_defense",
            "custom_armor_evasion",
            "custom_armor_str_req",
            "custom_ring_effect",
            "custom_artifact_charge",
            "custom_trinket_effect",
            // weapons
            "custom_weapon_damage",
            "custom_weapon_accuracy",
            "custom_weapon_durability",
            "custom_weapon_speed",
            "custom_wand_damage",
            "custom_wand_charges",
            "custom_wand_recharge",
            // consumables
            "custom_potion_effect",
            "custom_scroll_effect",
            "custom_food_effect",
            "custom_seed_effect",
            "custom_gold_drop",
            "custom_dewdrop_effect",
            "custom_torch_duration",
            "custom_honeypot_effect"
    };

    private static final String[] SNAP_BOOL_KEYS = new String[]{
            // hero toggles
            "custom_hero_no_fall_damage",
            "custom_hero_see_all",
            "custom_hero_no_trap_damage",
            // items/gear/consumables toggles
            "custom_auto_identify",
            "custom_artifact_infinite_charges",
            "custom_wand_infinite_charges",
            "custom_infinite_consumables",
            "custom_auto_identify_consumables",
            "custom_infinite_keys",
            "custom_infinite_ankh",
            "custom_infinite_stones",
            // visuals toggles
            KEY_CUSTOM_MODE,
            KEY_INVERT_COLORS
    };

    private static final String[] SNAP_STRING_KEYS = new String[]{
            KEY_THEME
    };

    private static class Snapshot {
        float attack;
        float health;
        float speed;
        boolean invulnerable;
        boolean infiniteHunger;
        String theme;

        // Extended: arbitrary key/value overrides by type
        Map<String, Float> floats = new HashMap<>();
        Map<String, Integer> ints = new HashMap<>();
        Map<String, Boolean> bools = new HashMap<>();
        Map<String, String> strings = new HashMap<>();

        Bundle toBundle(){
            Bundle b = new Bundle();
            b.put(K_ATTACK, attack);
            b.put(K_HEALTH, health);
            b.put(K_SPEED, speed);
            b.put(K_INVULN, invulnerable);
            b.put(K_INF_HUNGER, infiniteHunger);
            if (theme != null) b.put(K_THEME, theme);

            // pack maps
            if (!floats.isEmpty()){
                Bundle fb = new Bundle();
                for (Map.Entry<String, Float> e : floats.entrySet()){
                    fb.put(e.getKey(), e.getValue());
                }
                b.put(K_FLOATS, fb);
            }
            if (!ints.isEmpty()){
                Bundle ib = new Bundle();
                for (Map.Entry<String, Integer> e : ints.entrySet()){
                    ib.put(e.getKey(), e.getValue());
                }
                b.put(K_INTS, ib);
            }
            if (!bools.isEmpty()){
                Bundle bb = new Bundle();
                for (Map.Entry<String, Boolean> e : bools.entrySet()){
                    bb.put(e.getKey(), e.getValue());
                }
                b.put(K_BOOLS, bb);
            }
            if (!strings.isEmpty()){
                Bundle sb = new Bundle();
                for (Map.Entry<String, String> e : strings.entrySet()){
                    sb.put(e.getKey(), e.getValue());
                }
                b.put(K_STRS, sb);
            }
            return b;
        }

        static Snapshot fromBundle(Bundle b){
            if (b == null || b.isNull()) return null;
            Snapshot s = new Snapshot();
            s.attack = b.getFloat(K_ATTACK);
            s.health = b.getFloat(K_HEALTH);
            s.speed = b.getFloat(K_SPEED);
            s.invulnerable = b.getBoolean(K_INVULN);
            s.infiniteHunger = b.getBoolean(K_INF_HUNGER);
            s.theme = b.getString(K_THEME);

            // restore maps
            Bundle fb = b.getBundle(K_FLOATS);
            if (fb != null && !fb.isNull()){
                for (String key : fb.getKeys()){
                    s.floats.put(key, fb.getFloat(key));
                }
            }
            Bundle ib = b.getBundle(K_INTS);
            if (ib != null && !ib.isNull()){
                for (String key : ib.getKeys()){
                    s.ints.put(key, ib.getInt(key));
                }
            }
            Bundle bb = b.getBundle(K_BOOLS);
            if (bb != null && !bb.isNull()){
                for (String key : bb.getKeys()){
                    s.bools.put(key, bb.getBoolean(key));
                }
            }
            Bundle sb = b.getBundle(K_STRS);
            if (sb != null && !sb.isNull()){
                for (String key : sb.getKeys()){
                    s.strings.put(key, sb.getString(key));
                }
            }
            return s;
        }
    }

    // Call when a new run starts to freeze current settings into the run.
    public static void beginRunFromSettings(){
        Snapshot s = new Snapshot();
        s.attack = SPDSettings.getFloat(SPDSettings.KEY_HERO_ATTACK_STRENGTH, 1.0f);
        s.health = SPDSettings.getFloat(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, 1.0f);
        s.speed  = SPDSettings.getFloat(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, 1.0f);
        s.invulnerable = SPDSettings.getBoolean(SPDSettings.KEY_HERO_INVULNERABLE, false);
        s.infiniteHunger = SPDSettings.getBoolean(SPDSettings.KEY_HERO_INFINITE_HUNGER, false);
        s.theme = SPDSettings.theme();

        // Capture extended keys
        // Floats
        for (String k : SNAP_FLOAT_KEYS){
            float v = SPDSettings.getFloat(k, defaultFloatFor(k));
            s.floats.put(k, v);
        }
        // Ints
        for (String k : SNAP_INT_KEYS){
            int v = SPDSettings.getInt(k, defaultIntFor(k));
            s.ints.put(k, v);
        }
        // Bools
        for (String k : SNAP_BOOL_KEYS){
            boolean v = SPDSettings.getBoolean(k, defaultBoolFor(k));
            s.bools.put(k, v);
        }
        // Strings
        for (String k : SNAP_STRING_KEYS){
            String v = SPDSettings.getString(k, defaultStringFor(k));
            if (v != null) s.strings.put(k, v);
        }

        activeSnapshot = s;
    }

    // Defaults matching UI assumptions
    private static float defaultFloatFor(String key){
        // Most multipliers default to 1.0
        if ("custom_identify_chance".equals(key)) return 0.0f;
        return 1.0f;
    }
    private static int defaultIntFor(String key){
        if ("custom_hero_starting_level".equals(key)) return 1;
        if ("custom_hero_starting_strength".equals(key)) return 10;
        if ("custom_hero_vision".equals(key)) return 8;
        if (KEY_CUSTOM_TEXT_COLOR.equals(key)) return 0xFFFFFF;
        return 0;
    }
    private static boolean defaultBoolFor(String key){
        return false;
    }
    private static String defaultStringFor(String key){
        if (KEY_THEME.equals(key)) return "default";
        return null;
    }

    public static void clearActive(){
        activeSnapshot = null;
    }

    // Save/load helpers used by Dungeon.saveGame/loadGame
    public static Bundle saveActiveToBundle(){
        return activeSnapshot == null ? null : activeSnapshot.toBundle();
    }

    public static void restoreActiveFromBundle(Bundle b){
        activeSnapshot = Snapshot.fromBundle(b);
    }

    public static float heroAttackStrength() {
        return activeSnapshot != null ? activeSnapshot.attack
                : SPDSettings.getFloat(SPDSettings.KEY_HERO_ATTACK_STRENGTH, 1.0f);
    }
    
    public static void heroAttackStrength(float value) {
        // pre-run UI writes to global settings
        SPDSettings.put(SPDSettings.KEY_HERO_ATTACK_STRENGTH, value);
    }
    
    public static float heroHealthMultiplier() {
        return activeSnapshot != null ? activeSnapshot.health
                : SPDSettings.getFloat(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, 1.0f);
    }
    
    public static void heroHealthMultiplier(float value) {
        SPDSettings.put(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, value);
    }
    
    public static float heroSpeedMultiplier() {
        return activeSnapshot != null ? activeSnapshot.speed
                : SPDSettings.getFloat(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, 1.0f);
    }
    
    public static void heroSpeedMultiplier(float value) {
        SPDSettings.put(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, value);
    }
    
    public static boolean heroInvulnerable() {
        return activeSnapshot != null ? activeSnapshot.invulnerable
                : SPDSettings.getBoolean(SPDSettings.KEY_HERO_INVULNERABLE, false);
    }
    
    public static void heroInvulnerable(boolean value) {
        SPDSettings.put(SPDSettings.KEY_HERO_INVULNERABLE, value);
    }
    
    public static boolean heroInfiniteHunger() {
        return activeSnapshot != null ? activeSnapshot.infiniteHunger
                : SPDSettings.getBoolean(SPDSettings.KEY_HERO_INFINITE_HUNGER, false);
    }
    
    public static void heroInfiniteHunger(boolean value) {
        SPDSettings.put(SPDSettings.KEY_HERO_INFINITE_HUNGER, value);
    }

    // Theme accessor used throughout gameplay to avoid global leakage between saves
    public static String theme(){
        if (activeSnapshot != null){
            if (activeSnapshot.theme != null) return activeSnapshot.theme;
            // also consider extended strings map
            String t = activeSnapshot.strings.get(KEY_THEME);
            if (t != null) return t;
        }
        return SPDSettings.theme();
    }

    // Snapshot override lookups used by SPDSettings wrappers
    public static boolean hasActive(){ return activeSnapshot != null; }

    public static Boolean overrideBool(String key){
        if (activeSnapshot == null) return null;
        return activeSnapshot.bools.get(key);
    }

    public static Integer overrideInt(String key){
        if (activeSnapshot == null) return null;
        return activeSnapshot.ints.get(key);
    }

    public static Float overrideFloat(String key){
        if (activeSnapshot == null) return null;
        return activeSnapshot.floats.get(key);
    }

    public static String overrideString(String key){
        if (activeSnapshot == null) return null;
        if (SPDSettings.KEY_THEME.equals(key)){
            if (activeSnapshot.theme != null) return activeSnapshot.theme;
            return activeSnapshot.strings.get(SPDSettings.KEY_THEME);
        }
        return activeSnapshot.strings.get(key);
    }

    // Update a string value in the active snapshot (e.g., theme) so in-run UI reflects changes
    public static void setActiveString(String key, String value){
        if (activeSnapshot == null) return;
        if (SPDSettings.KEY_THEME.equals(key)){
            activeSnapshot.theme = value;
        }
        activeSnapshot.strings.put(key, value);
    }

    public static void setActiveInt(String key, int value){
        if (activeSnapshot == null) return;
        activeSnapshot.ints.put(key, value);
    }

    public static void setActiveFloat(String key, float value){
        if (activeSnapshot == null) return;
        activeSnapshot.floats.put(key, value);
    }

    public static void setActiveBool(String key, boolean value){
        if (activeSnapshot == null) return;
        activeSnapshot.bools.put(key, value);
    }

    // Setter helpers for hero fields when changed mid-run
    public static void setActiveHeroAttack(float value){ if (activeSnapshot != null) activeSnapshot.attack = value; }
    public static void setActiveHeroHealth(float value){ if (activeSnapshot != null) activeSnapshot.health = value; }
    public static void setActiveHeroSpeed(float value){ if (activeSnapshot != null) activeSnapshot.speed = value; }
    public static void setActiveHeroInvulnerable(boolean value){ if (activeSnapshot != null) activeSnapshot.invulnerable = value; }
    public static void setActiveHeroInfiniteHunger(boolean value){ if (activeSnapshot != null) activeSnapshot.infiniteHunger = value; }
}