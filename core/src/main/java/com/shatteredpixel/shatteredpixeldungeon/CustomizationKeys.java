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

/**
 * Centralized canonical constants for ALL customization setting keys across every category.
 * Prevents magic string drift and ensures compiler-checked references between UI,
 * per-run snapshots, presets, validation, and gameplay backends.
 */
public class CustomizationKeys {

	// ===== CATEGORY IDENTIFIERS =====
	public static final String CAT_CHARACTERS  = "characters";
	public static final String CAT_ITEMS       = "items";
	public static final String CAT_MECHANICS   = "mechanics";
	public static final String CAT_VISUALS     = "visuals";
	public static final String CAT_AUDIO       = "audio";
	public static final String CAT_PERFORMANCE = "performance";

	// =========================================================================
	// 1. CHARACTERS (Hero, Allies, Enemies, Bosses)
	// =========================================================================

	// Hero Core (legacy SPDSettings keys kept for save compatibility)
	public static final String HERO_ATTACK_STRENGTH     = SPDSettings.KEY_HERO_ATTACK_STRENGTH;
	public static final String HERO_HEALTH_MULTIPLIER   = SPDSettings.KEY_HERO_HEALTH_MULTIPLIER;
	public static final String HERO_SPEED_MULTIPLIER    = SPDSettings.KEY_HERO_SPEED_MULTIPLIER;
	public static final String HERO_INVULNERABLE        = SPDSettings.KEY_HERO_INVULNERABLE;
	public static final String HERO_INFINITE_HUNGER     = SPDSettings.KEY_HERO_INFINITE_HUNGER;

	// Hero Extended
	public static final String HERO_STARTING_LEVEL      = "custom_hero_starting_level";
	public static final String HERO_STARTING_STRENGTH   = "custom_hero_starting_strength";
	public static final String HERO_EXP_GAIN_MULTIPLIER = "custom_hero_exp_gain_multiplier";
	public static final String HERO_ACCURACY            = "custom_hero_accuracy";
	public static final String HERO_EVASION             = "custom_hero_evasion";
	public static final String HERO_DEFENSE_MULTIPLIER  = "custom_hero_defense_multiplier";
	public static final String HERO_VISION              = "custom_hero_vision";
	public static final String HERO_GOLD                = "custom_hero_gold";
	public static final String HERO_NO_FALL_DAMAGE      = "custom_hero_no_fall_damage";
	public static final String HERO_SEE_ALL             = "custom_hero_see_all";
	public static final String HERO_NO_TRAP_DAMAGE      = "custom_hero_no_trap_damage";

	// Allies
	public static final String ALLY_HEALTH              = "custom_ally_health";
	public static final String ALLY_DAMAGE              = "custom_ally_damage";
	public static final String ALLY_SPEED               = "custom_ally_speed";
	public static final String MAX_ALLIES               = "custom_max_allies";
	public static final String ALLY_INVULNERABLE        = "custom_ally_invulnerable";
	public static final String ALLY_FAST_REGEN          = "custom_ally_fast_regen";

	// Enemies & Bosses
	public static final String ENEMY_HEALTH                  = "custom_enemy_health";
	public static final String ENEMY_DAMAGE                  = "custom_enemy_damage";
	public static final String ENEMY_MAGIC_DAMAGE            = "custom_enemy_magic_damage";
	public static final String ENEMY_SPEED                   = "custom_enemy_speed";
	public static final String ENEMY_ACCURACY                = "custom_enemy_accuracy";
	public static final String ENEMY_EVASION_MULTIPLIER      = "custom_enemy_evasion_multiplier";
	public static final String ENEMY_SPAWN_RATE              = "custom_enemy_spawn_rate";
	public static final String ENEMY_DROP_RATE               = "custom_enemy_drop_rate";
	public static final String CHAMPION_FREQUENCY_MULTIPLIER = "custom_champion_frequency";
	public static final String BOSS_HEALTH                   = "custom_boss_health";
	public static final String BOSS_DAMAGE                   = "custom_boss_damage";
	public static final String DISABLE_ENEMIES               = "custom_disable_enemies";
	public static final String PASSIVE_ENEMIES               = "custom_passive_enemies";

	// =========================================================================
	// 2. ITEMS (Gear, Weapons & Wands, Consumables, Loot & Starting Gear)
	// =========================================================================

	// Gear
	public static final String UPGRADE_CHANCE            = "custom_upgrade_chance";
	public static final String ENCHANT_CHANCE            = "custom_enchant_chance";
	public static final String IDENTIFY_CHANCE           = "custom_identify_chance";
	public static final String ARMOR_DEFENSE             = "custom_armor_defense";
	public static final String ARMOR_EVASION             = "custom_armor_evasion";
	public static final String ARMOR_STR_REQ             = "custom_armor_str_req";
	public static final String RING_EFFECT               = "custom_ring_effect";
	public static final String ARTIFACT_CHARGE           = "custom_artifact_charge";
	public static final String TRINKET_EFFECT            = "custom_trinket_effect";
	public static final String AUTO_IDENTIFY             = "custom_auto_identify";
	public static final String ARTIFACT_INFINITE_CHARGES = "custom_artifact_infinite_charges";
	public static final String NEVER_LOSE_ENCHANT        = "custom_never_lose_enchant";
	public static final String CURSE_FREE_LOOT           = "custom_curse_free_loot";

	// Weapons & Wands
	public static final String WEAPON_DAMAGE         = "custom_weapon_damage";
	public static final String WEAPON_ACCURACY       = "custom_weapon_accuracy";
	public static final String WEAPON_DURABILITY     = "custom_weapon_durability";
	public static final String WEAPON_SPEED          = "custom_weapon_speed";
	public static final String CRIT_CHANCE           = "custom_crit_chance";
	public static final String WAND_DAMAGE           = "custom_wand_damage";
	public static final String WAND_CHARGES          = "custom_wand_charges";
	public static final String WAND_RECHARGE         = "custom_wand_recharge";
	public static final String WAND_INFINITE_CHARGES = "custom_wand_infinite_charges";

	// Consumables
	public static final String POTION_EFFECT             = "custom_potion_effect";
	public static final String SCROLL_EFFECT             = "custom_scroll_effect";
	public static final String FOOD_EFFECT               = "custom_food_effect";
	public static final String SEED_EFFECT               = "custom_seed_effect";
	public static final String GOLD_DROP                 = "custom_gold_drop";
	public static final String DEWDROP_EFFECT            = "custom_dewdrop_effect";
	public static final String TORCH_DURATION            = "custom_torch_duration";
	public static final String HONEYPOT_EFFECT           = "custom_honeypot_effect";
	public static final String INFINITE_CONSUMABLES      = "custom_infinite_consumables";
	public static final String AUTO_IDENTIFY_CONSUMABLES = "custom_auto_identify_consumables";
	public static final String INFINITE_KEYS             = "custom_infinite_keys";
	public static final String INFINITE_ANKH             = "custom_infinite_ankh";
	public static final String INFINITE_STONES           = "custom_infinite_stones";
	public static final String INFINITE_STYLUS           = "custom_infinite_stylus";

	// Loot, Shops & Starting Gear
	public static final String SHOP_PRICE_MULTIPLIER    = "custom_shop_price_multiplier";
	public static final String ITEM_DROP_RATE           = "custom_item_drop_rate";
	public static final String BONUS_ITEM_UPGRADE_LEVEL = "custom_bonus_item_upgrade_level";
	public static final String START_BONUS_UPGRADES     = "custom_start_bonus_upgrades";
	public static final String START_BONUS_HEALING      = "custom_start_bonus_healing";
	public static final String START_ALL_BAGS           = "custom_start_all_bags";

	// =========================================================================
	// 3. MECHANICS (Combat, Progression, Survival, QoL, Challenges)
	// =========================================================================

	// Combat
	public static final String MECH_FRIENDLY_FIRE      = "custom_mech_friendly_fire";
	public static final String MECH_CRIT_SYSTEM        = "custom_mech_crit_system";
	public static final String MECH_STEALTH_MULTIPLIER = "custom_mech_stealth_multiplier";
	public static final String MECH_KNOCKBACK_STRENGTH = "custom_mech_knockback_strength";

	// Progression
	public static final String MECH_XP_CURVE           = "custom_mech_xp_curve";
	public static final String MECH_TALENT_BONUS       = "custom_mech_talent_bonus";
	public static final String MECH_STRENGTH_CAP       = "custom_mech_strength_cap";

	// Death & Resurrection
	public static final String MECH_RESURRECTION_MODE  = "custom_mech_resurrection_mode";
	public static final String MECH_FULL_HP_RESURRECT  = "custom_mech_full_hp_resurrect";
	public static final String MECH_DEATH_PENALTY      = "custom_mech_death_penalty";

	// Hunger & Regeneration
	public static final String MECH_REGEN_SYSTEM       = "custom_mech_regen_system";
	public static final String MECH_HUNGER_EFFECT      = "custom_mech_hunger_effect";
	public static final String MECH_FOOD_RESTORATION   = "custom_mech_food_restoration";
	public static final String HUNGER_RATE_MULTIPLIER  = "custom_mech_hunger_rate";

	// Quality of Life
	public static final String MECH_AUTO_PICKUP        = "custom_mech_auto_pickup";
	public static final String MECH_AUTO_EQUIP         = "custom_mech_auto_equip";
	public static final String MECH_AUTO_DEW           = "custom_mech_auto_dew";
	public static final String MECH_QUICKSLOT_REFILL   = "custom_mech_quickslot_refill";

	// Interface & Time Controls
	public static final String MECH_ENEMY_HEALTH_BARS  = "custom_mech_health_bars";
	public static final String MECH_DANGER_INDICATORS  = "custom_mech_danger_indicators";
	public static final String MECH_PATHFIND_WARNING   = "custom_mech_pathfind_warning";
	public static final String MECH_EXAMINE_TOGGLE     = "custom_mech_examine_toggle";
	public static final String MECH_TURN_TIMER_DISPLAY = "custom_mech_turn_timer";
	public static final String MECH_PAUSE_BEFORE_ENEMY = "custom_mech_pause_enemy";
	public static final String MECH_ANIMATION_SPEED    = "custom_mech_animation_speed";

	// Challenge Variants & Dungeon Rules
	public static final String MECH_IRONMAN_MODE       = "custom_mech_ironman";
	public static final String MECH_NO_SAVE_MODE       = "custom_mech_no_save";
	public static final String MECH_TIME_TRIAL         = "custom_mech_time_trial";
	public static final String MECH_TURN_LIMIT         = "custom_mech_turn_limit";
	public static final String MECH_PACIFIST_CHALLENGE = "custom_mech_pacifist";
	public static final String MECH_NO_UPGRADES        = "custom_mech_no_upgrades";
	public static final String MECH_ONE_HP             = "custom_mech_one_hp";
	public static final String MECH_NO_ITEMS           = "custom_mech_no_items";
	public static final String MECH_PERMABLIND         = "custom_mech_permablind";
	public static final String TRAPS_ALWAYS_VISIBLE    = "custom_mech_traps_visible";
	public static final String VAULT_STEALTH_DIFFICULTY = "custom_mech_vault_stealth";

	// =========================================================================
	// 4. VISUALS
	// =========================================================================

	public static final String INVERT_COLORS        = SPDSettings.KEY_INVERT_COLORS;
	public static final String CUSTOM_TEXT_COLOR    = SPDSettings.KEY_CUSTOM_TEXT_COLOR;
	public static final String THEME                = SPDSettings.KEY_THEME;
	public static final String REDUCE_MOTION        = "custom_visual_reduce_motion";
	public static final String FLASH_INTENSITY      = "custom_visual_flash_intensity";
	public static final String FOG_OPACITY          = "custom_visual_fog_opacity";
	public static final String HUD_OPACITY          = "custom_visual_hud_opacity";
	public static final String FLOATING_DAMAGE_TEXT = "custom_visual_floating_damage";

	// =========================================================================
	// 5. AUDIO (Global Preferences - NOT snapshotted per run)
	// =========================================================================

	public static final String AUDIO_MASTER_VOLUME     = "custom_audio_master_volume";
	public static final String AUDIO_MUSIC_VOLUME      = "custom_audio_music_volume";
	public static final String AUDIO_SFX_VOLUME        = "custom_audio_sfx_volume";
	public static final String AUDIO_UI_SOUNDS         = "custom_audio_ui_sounds";
	public static final String AUDIO_MUTE_ALL          = "custom_audio_mute_all";
	public static final String AUDIO_SFX_PITCH         = "custom_audio_sfx_pitch";
	public static final String AUDIO_MUSIC_JUKEBOX     = "custom_audio_music_jukebox";
	public static final String AUDIO_CUSTOM_MUSIC_PACK = "custom_audio_custom_pack";

	// Short aliases matching spec #11
	public static final String MASTER_VOLUME     = AUDIO_MASTER_VOLUME;
	public static final String MUSIC_VOLUME      = AUDIO_MUSIC_VOLUME;
	public static final String SFX_VOLUME        = AUDIO_SFX_VOLUME;
	public static final String UI_SOUNDS         = AUDIO_UI_SOUNDS;
	public static final String MUTE_ALL          = AUDIO_MUTE_ALL;
	public static final String SFX_PITCH         = AUDIO_SFX_PITCH;
	public static final String MUSIC_JUKEBOX     = AUDIO_MUSIC_JUKEBOX;
	public static final String CUSTOM_MUSIC_PACK = AUDIO_CUSTOM_MUSIC_PACK;

	// =========================================================================
	// 6. PERFORMANCE (Global Preferences - NOT snapshotted per run)
	// =========================================================================

	public static final String PERF_FPS_CAP       = "custom_perf_fps_cap";
	public static final String PERF_VSYNC         = "custom_perf_vsync";
	public static final String PERF_PARTICLES     = "custom_perf_particles";
	public static final String PERF_SCREEN_SHAKE  = "custom_perf_screen_shake";
	public static final String PERF_WATER_RIPPLES = "custom_perf_water_ripples";
	public static final String PERF_CLEAR_CACHE   = "custom_perf_clear_cache";
	public static final String PERF_SHOW_FPS      = "custom_perf_show_fps";
	public static final String PERF_SHOW_MEMORY   = "custom_perf_show_memory";
	public static final String PERF_LOGGING       = "custom_perf_logging";

	// Short aliases matching spec #11
	public static final String FPS_CAP       = PERF_FPS_CAP;
	public static final String VSYNC         = PERF_VSYNC;
	public static final String PARTICLES     = PERF_PARTICLES;
	public static final String SCREEN_SHAKE  = PERF_SCREEN_SHAKE;
	public static final String WATER_RIPPLES = PERF_WATER_RIPPLES;
	public static final String CLEAR_CACHE   = PERF_CLEAR_CACHE;
	public static final String SHOW_FPS      = PERF_SHOW_FPS;
	public static final String SHOW_MEMORY   = PERF_SHOW_MEMORY;
	public static final String PERF_LOG      = PERF_LOGGING;

	// =========================================================================
	// CATEGORY KEY LISTS (used for counting modified settings, resets, presets)
	// =========================================================================

	public static final String[] CHARACTER_KEYS = {
			HERO_ATTACK_STRENGTH, HERO_HEALTH_MULTIPLIER, HERO_SPEED_MULTIPLIER,
			HERO_INVULNERABLE, HERO_INFINITE_HUNGER,
			HERO_STARTING_LEVEL, HERO_STARTING_STRENGTH, HERO_EXP_GAIN_MULTIPLIER,
			HERO_ACCURACY, HERO_EVASION, HERO_DEFENSE_MULTIPLIER, HERO_VISION, HERO_GOLD,
			HERO_NO_FALL_DAMAGE, HERO_SEE_ALL, HERO_NO_TRAP_DAMAGE,
			ALLY_HEALTH, ALLY_DAMAGE, ALLY_SPEED, MAX_ALLIES, ALLY_INVULNERABLE, ALLY_FAST_REGEN,
			ENEMY_HEALTH, ENEMY_DAMAGE, ENEMY_MAGIC_DAMAGE, ENEMY_SPEED, ENEMY_ACCURACY,
			ENEMY_EVASION_MULTIPLIER, ENEMY_SPAWN_RATE, ENEMY_DROP_RATE,
			CHAMPION_FREQUENCY_MULTIPLIER, BOSS_HEALTH, BOSS_DAMAGE,
			DISABLE_ENEMIES, PASSIVE_ENEMIES
	};

	public static final String[] ITEM_KEYS = {
			UPGRADE_CHANCE, ENCHANT_CHANCE, IDENTIFY_CHANCE,
			ARMOR_DEFENSE, ARMOR_EVASION, ARMOR_STR_REQ,
			RING_EFFECT, ARTIFACT_CHARGE, TRINKET_EFFECT,
			AUTO_IDENTIFY, ARTIFACT_INFINITE_CHARGES, NEVER_LOSE_ENCHANT, CURSE_FREE_LOOT,
			WEAPON_DAMAGE, WEAPON_ACCURACY, WEAPON_DURABILITY, WEAPON_SPEED, CRIT_CHANCE,
			WAND_DAMAGE, WAND_CHARGES, WAND_RECHARGE, WAND_INFINITE_CHARGES,
			POTION_EFFECT, SCROLL_EFFECT, FOOD_EFFECT, SEED_EFFECT, GOLD_DROP,
			DEWDROP_EFFECT, TORCH_DURATION, HONEYPOT_EFFECT,
			INFINITE_CONSUMABLES, AUTO_IDENTIFY_CONSUMABLES,
			INFINITE_KEYS, INFINITE_ANKH, INFINITE_STONES, INFINITE_STYLUS,
			SHOP_PRICE_MULTIPLIER, ITEM_DROP_RATE, BONUS_ITEM_UPGRADE_LEVEL,
			START_BONUS_UPGRADES, START_BONUS_HEALING, START_ALL_BAGS
	};

	public static final String[] MECHANICS_KEYS = {
			MECH_FRIENDLY_FIRE, MECH_CRIT_SYSTEM, MECH_STEALTH_MULTIPLIER, MECH_KNOCKBACK_STRENGTH,
			MECH_XP_CURVE, MECH_TALENT_BONUS, MECH_STRENGTH_CAP,
			MECH_RESURRECTION_MODE, MECH_FULL_HP_RESURRECT, MECH_DEATH_PENALTY,
			MECH_REGEN_SYSTEM, MECH_HUNGER_EFFECT, MECH_FOOD_RESTORATION, HUNGER_RATE_MULTIPLIER,
			MECH_AUTO_PICKUP, MECH_AUTO_EQUIP, MECH_AUTO_DEW, MECH_QUICKSLOT_REFILL,
			MECH_ENEMY_HEALTH_BARS, MECH_DANGER_INDICATORS, MECH_PATHFIND_WARNING,
			MECH_TURN_TIMER_DISPLAY, MECH_ANIMATION_SPEED,
			MECH_IRONMAN_MODE, MECH_NO_SAVE_MODE, MECH_TIME_TRIAL, MECH_TURN_LIMIT,
			MECH_PACIFIST_CHALLENGE, MECH_NO_UPGRADES, MECH_ONE_HP, MECH_NO_ITEMS,
			MECH_PERMABLIND, TRAPS_ALWAYS_VISIBLE, VAULT_STEALTH_DIFFICULTY
	};

	public static final String[] VISUAL_KEYS = {
			INVERT_COLORS, CUSTOM_TEXT_COLOR, THEME,
			REDUCE_MOTION, FLASH_INTENSITY, FOG_OPACITY, HUD_OPACITY, FLOATING_DAMAGE_TEXT
	};

	public static final String[] AUDIO_KEYS = {
			AUDIO_MASTER_VOLUME, AUDIO_MUSIC_VOLUME, AUDIO_SFX_VOLUME,
			AUDIO_UI_SOUNDS, AUDIO_MUTE_ALL, AUDIO_SFX_PITCH,
			AUDIO_MUSIC_JUKEBOX, AUDIO_CUSTOM_MUSIC_PACK
	};

	public static final String[] PERFORMANCE_KEYS = {
			PERF_FPS_CAP, PERF_VSYNC, PERF_PARTICLES, PERF_SCREEN_SHAKE,
			PERF_WATER_RIPPLES, PERF_CLEAR_CACHE, PERF_SHOW_FPS,
			PERF_SHOW_MEMORY, PERF_LOGGING
	};

	/**
	 * Returns true for global UI/audio/performance preferences that must NOT be frozen
	 * into per-run save snapshots.
	 */
	public static boolean isGlobalPreference(String key) {
		return key != null && (key.startsWith("custom_audio_") || key.startsWith("custom_perf_"));
	}

	public static String[] keysForCategory(String category) {
		if (category == null) return new String[0];
		switch (category.toLowerCase()) {
			case CAT_CHARACTERS:  return CHARACTER_KEYS;
			case CAT_ITEMS:       return ITEM_KEYS;
			case CAT_MECHANICS:   return MECHANICS_KEYS;
			case CAT_VISUALS:     return VISUAL_KEYS;
			case CAT_AUDIO:       return AUDIO_KEYS;
			case CAT_PERFORMANCE: return PERFORMANCE_KEYS;
			default:              return new String[0];
		}
	}

	private CustomizationKeys() {}
}
