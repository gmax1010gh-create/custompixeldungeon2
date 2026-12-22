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

package com.shatteredpixel.shatteredpixeldungeon;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single source of truth for all customization default values and value types.
 * Used by Customizations, Presets, SettingsValidator, AtomicPresetApplier, and all UI windows.
 */
public class CustomizationDefaults {

	public enum ValueType {
		FLOAT,
		INT,
		BOOL,
		STRING
	}

	private static final Map<String, Float> FLOAT_DEFAULTS = new LinkedHashMap<>();
	private static final Map<String, Integer> INT_DEFAULTS = new LinkedHashMap<>();
	private static final Map<String, Boolean> BOOL_DEFAULTS = new LinkedHashMap<>();
	private static final Map<String, String> STRING_DEFAULTS = new LinkedHashMap<>();

	static {
		// =====================================================================
		// 1. CHARACTERS
		// =====================================================================
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_ACCURACY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_EVASION, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HERO_DEFENSE_MULTIPLIER, 1.0f);

		INT_DEFAULTS.put(CustomizationKeys.HERO_STARTING_LEVEL, 1);
		INT_DEFAULTS.put(CustomizationKeys.HERO_STARTING_STRENGTH, 10);
		INT_DEFAULTS.put(CustomizationKeys.HERO_VISION, 8);
		INT_DEFAULTS.put(CustomizationKeys.HERO_GOLD, 0);

		BOOL_DEFAULTS.put(CustomizationKeys.HERO_INVULNERABLE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_INFINITE_HUNGER, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_SEE_ALL, false);
		BOOL_DEFAULTS.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, false);

		// Allies
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ALLY_SPEED, 1.0f);
		INT_DEFAULTS.put(CustomizationKeys.MAX_ALLIES, 1);
		BOOL_DEFAULTS.put(CustomizationKeys.ALLY_INVULNERABLE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.ALLY_FAST_REGEN, false);

		// Enemies & Bosses
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_SPEED, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_ACCURACY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_EVASION_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENEMY_DROP_RATE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.BOSS_HEALTH, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.BOSS_DAMAGE, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.DISABLE_ENEMIES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.PASSIVE_ENEMIES, false);

		// =====================================================================
		// 2. ITEMS
		// =====================================================================
		FLOAT_DEFAULTS.put(CustomizationKeys.UPGRADE_CHANCE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ENCHANT_CHANCE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.IDENTIFY_CHANCE, 0.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ARMOR_DEFENSE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ARMOR_EVASION, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ARMOR_STR_REQ, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.RING_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ARTIFACT_CHARGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.TRINKET_EFFECT, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.AUTO_IDENTIFY, false);
		BOOL_DEFAULTS.put(CustomizationKeys.ARTIFACT_INFINITE_CHARGES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.NEVER_LOSE_ENCHANT, false);
		BOOL_DEFAULTS.put(CustomizationKeys.CURSE_FREE_LOOT, false);

		// Weapons & Wands
		FLOAT_DEFAULTS.put(CustomizationKeys.WEAPON_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.WEAPON_ACCURACY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.WEAPON_DURABILITY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.WEAPON_SPEED, 1.0f);
		INT_DEFAULTS.put(CustomizationKeys.CRIT_CHANCE, 0);
		FLOAT_DEFAULTS.put(CustomizationKeys.WAND_DAMAGE, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.WAND_CHARGES, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.WAND_RECHARGE, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.WAND_INFINITE_CHARGES, false);

		// Consumables
		FLOAT_DEFAULTS.put(CustomizationKeys.POTION_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.SCROLL_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.FOOD_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.SEED_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.GOLD_DROP, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.DEWDROP_EFFECT, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.TORCH_DURATION, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HONEYPOT_EFFECT, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.INFINITE_CONSUMABLES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.INFINITE_KEYS, false);
		BOOL_DEFAULTS.put(CustomizationKeys.INFINITE_ANKH, false);
		BOOL_DEFAULTS.put(CustomizationKeys.INFINITE_STONES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.INFINITE_STYLUS, false);

		// Loot, Shops & Starting Gear
		FLOAT_DEFAULTS.put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.ITEM_DROP_RATE, 1.0f);
		INT_DEFAULTS.put(CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL, 0);
		INT_DEFAULTS.put(CustomizationKeys.START_BONUS_UPGRADES, 0);
		INT_DEFAULTS.put(CustomizationKeys.START_BONUS_HEALING, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.START_ALL_BAGS, false);

		// =====================================================================
		// 3. MECHANICS
		// =====================================================================
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_FRIENDLY_FIRE, false);
		INT_DEFAULTS.put(CustomizationKeys.MECH_CRIT_SYSTEM, 1); // 1 = Vanilla
		FLOAT_DEFAULTS.put(CustomizationKeys.MECH_STEALTH_MULTIPLIER, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.MECH_KNOCKBACK_STRENGTH, 1.0f);

		INT_DEFAULTS.put(CustomizationKeys.MECH_XP_CURVE, 1); // 1 = Normal
		INT_DEFAULTS.put(CustomizationKeys.MECH_TALENT_BONUS, 0);
		INT_DEFAULTS.put(CustomizationKeys.MECH_STRENGTH_CAP, 20);

		INT_DEFAULTS.put(CustomizationKeys.MECH_RESURRECTION_MODE, 1); // 1 = Normal (Ankh)
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_FULL_HP_RESURRECT, false);
		INT_DEFAULTS.put(CustomizationKeys.MECH_DEATH_PENALTY, 0);

		INT_DEFAULTS.put(CustomizationKeys.MECH_REGEN_SYSTEM, 0);
		INT_DEFAULTS.put(CustomizationKeys.MECH_HUNGER_EFFECT, 0);
		INT_DEFAULTS.put(CustomizationKeys.MECH_FOOD_RESTORATION, 0); // 0 = Hunger only (vanilla)
		FLOAT_DEFAULTS.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.0f);

		INT_DEFAULTS.put(CustomizationKeys.MECH_AUTO_PICKUP, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_AUTO_EQUIP, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_AUTO_DEW, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_QUICKSLOT_REFILL, false);

		INT_DEFAULTS.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_DANGER_INDICATORS, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_PATHFIND_WARNING, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_EXAMINE_TOGGLE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_TURN_TIMER_DISPLAY, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_PAUSE_BEFORE_ENEMY, false);
		FLOAT_DEFAULTS.put(CustomizationKeys.MECH_ANIMATION_SPEED, 1.0f);

		BOOL_DEFAULTS.put(CustomizationKeys.MECH_IRONMAN_MODE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_NO_SAVE_MODE, false);
		INT_DEFAULTS.put(CustomizationKeys.MECH_TIME_TRIAL, 0);
		INT_DEFAULTS.put(CustomizationKeys.MECH_TURN_LIMIT, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_PACIFIST_CHALLENGE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_NO_UPGRADES, false);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_ONE_HP, false);
		INT_DEFAULTS.put(CustomizationKeys.MECH_NO_ITEMS, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.MECH_PERMABLIND, false);
		BOOL_DEFAULTS.put(CustomizationKeys.TRAPS_ALWAYS_VISIBLE, false);
		FLOAT_DEFAULTS.put(CustomizationKeys.VAULT_STEALTH_DIFFICULTY, 1.0f);

		// =====================================================================
		// 4. VISUALS
		// =====================================================================
		BOOL_DEFAULTS.put(CustomizationKeys.INVERT_COLORS, false);
		INT_DEFAULTS.put(CustomizationKeys.CUSTOM_TEXT_COLOR, 0xFFFFFFFF);
		STRING_DEFAULTS.put(CustomizationKeys.THEME, "default");
		BOOL_DEFAULTS.put(CustomizationKeys.REDUCE_MOTION, false);
		FLOAT_DEFAULTS.put(CustomizationKeys.FLASH_INTENSITY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.FOG_OPACITY, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.HUD_OPACITY, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.FLOATING_DAMAGE_TEXT, true);

		// =====================================================================
		// 5. AUDIO
		// =====================================================================
		FLOAT_DEFAULTS.put(CustomizationKeys.AUDIO_MASTER_VOLUME, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.AUDIO_MUSIC_VOLUME, 1.0f);
		FLOAT_DEFAULTS.put(CustomizationKeys.AUDIO_SFX_VOLUME, 1.0f);
		BOOL_DEFAULTS.put(CustomizationKeys.AUDIO_UI_SOUNDS, true);
		BOOL_DEFAULTS.put(CustomizationKeys.AUDIO_MUTE_ALL, false);
		FLOAT_DEFAULTS.put(CustomizationKeys.AUDIO_SFX_PITCH, 1.0f);
		INT_DEFAULTS.put(CustomizationKeys.AUDIO_MUSIC_JUKEBOX, 0);
		BOOL_DEFAULTS.put(CustomizationKeys.AUDIO_CUSTOM_MUSIC_PACK, true);

		// =====================================================================
		// 6. PERFORMANCE
		// =====================================================================
		INT_DEFAULTS.put(CustomizationKeys.PERF_FPS_CAP, 60);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_VSYNC, true);
		INT_DEFAULTS.put(CustomizationKeys.PERF_PARTICLES, 2); // 2 = Normal
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_SCREEN_SHAKE, true);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_WATER_RIPPLES, true);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_CLEAR_CACHE, false);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_SHOW_FPS, false);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_SHOW_MEMORY, false);
		BOOL_DEFAULTS.put(CustomizationKeys.PERF_LOGGING, false);
	}

	public static float getFloatDefault(String key) {
		return FLOAT_DEFAULTS.getOrDefault(key, 1.0f);
	}

	public static int getIntDefault(String key) {
		return INT_DEFAULTS.getOrDefault(key, 0);
	}

	public static boolean getBoolDefault(String key) {
		return BOOL_DEFAULTS.getOrDefault(key, false);
	}

	public static String getStringDefault(String key) {
		return STRING_DEFAULTS.getOrDefault(key, "");
	}

	public static boolean hasFloatDefault(String key) {
		return FLOAT_DEFAULTS.containsKey(key);
	}

	public static boolean hasIntDefault(String key) {
		return INT_DEFAULTS.containsKey(key);
	}

	public static boolean hasBoolDefault(String key) {
		return BOOL_DEFAULTS.containsKey(key);
	}

	public static boolean hasStringDefault(String key) {
		return STRING_DEFAULTS.containsKey(key);
	}

	public static ValueType getType(String key) {
		if (FLOAT_DEFAULTS.containsKey(key)) return ValueType.FLOAT;
		if (INT_DEFAULTS.containsKey(key)) return ValueType.INT;
		if (BOOL_DEFAULTS.containsKey(key)) return ValueType.BOOL;
		if (STRING_DEFAULTS.containsKey(key)) return ValueType.STRING;
		return null;
	}

	public static Object getDefaultObject(String key) {
		if (FLOAT_DEFAULTS.containsKey(key)) return FLOAT_DEFAULTS.get(key);
		if (INT_DEFAULTS.containsKey(key)) return INT_DEFAULTS.get(key);
		if (BOOL_DEFAULTS.containsKey(key)) return BOOL_DEFAULTS.get(key);
		if (STRING_DEFAULTS.containsKey(key)) return STRING_DEFAULTS.get(key);
		return null;
	}

	public static Map<String, Float> allFloatDefaults() {
		return Collections.unmodifiableMap(FLOAT_DEFAULTS);
	}

	public static Map<String, Integer> allIntDefaults() {
		return Collections.unmodifiableMap(INT_DEFAULTS);
	}

	public static Map<String, Boolean> allBoolDefaults() {
		return Collections.unmodifiableMap(BOOL_DEFAULTS);
	}

	public static Map<String, String> allStringDefaults() {
		return Collections.unmodifiableMap(STRING_DEFAULTS);
	}

	private CustomizationDefaults() {}
}
