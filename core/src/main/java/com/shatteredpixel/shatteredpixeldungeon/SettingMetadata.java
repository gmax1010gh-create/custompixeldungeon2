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

import java.util.HashMap;
import java.util.Map;

/**
 * Metadata for all customization settings including crisp descriptions and danger flags.
 * Used by clickable info tooltips in WndCustomizationBase and its category sub-windows.
 */
public class SettingMetadata {

	public enum DangerLevel {
		SAFE,
		WARNING
	}

	public static class Metadata {
		public final String tooltip;
		public final DangerLevel danger;

		public Metadata(String tooltip, DangerLevel danger) {
			this.tooltip = tooltip;
			this.danger = danger;
		}
	}

	private static final Map<String, Metadata> METADATA = new HashMap<>();

	static {
		// ===== CHARACTERS: HERO =====
		put(CustomizationKeys.HERO_ATTACK_STRENGTH, "Multiplies hero physical damage output. 2.0x = double damage.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_STARTING_LEVEL, "Hero starts a new run at this level with matching HP, stats, and talents.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, "Multiplies hero max HP. 0.5x = half health, 2.0x = double health.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_STARTING_STRENGTH, "Starting Strength stat. Higher STR lets you equip heavy gear earlier.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_SPEED_MULTIPLIER, "Hero movement speed multiplier. 2.0x = moves twice as fast.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, "Experience gain multiplier. 2.0x = levels up twice as fast.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_ACCURACY, "Hit chance multiplier. Higher values land attacks more reliably.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_EVASION, "Dodge chance multiplier. Higher values evade enemy attacks more often.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_DEFENSE_MULTIPLIER, "Multiplies hero damage reduction (DR) from armor and natural defense.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_VISION, "Hero sight radius in tiles. Vanilla is 8 tiles (lower for dark-dungeon challenge).", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_GOLD, "Extra gold granted at the start of a new run.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_INVULNERABLE, "WARNING: Hero takes zero damage from all sources. Trivializes combat.", DangerLevel.WARNING);
		put(CustomizationKeys.HERO_INFINITE_HUNGER, "Hunger never decreases, including from cursed items like Skeleton Key.", DangerLevel.SAFE);
		put(CustomizationKeys.HERO_NO_FALL_DAMAGE, "WARNING: Eliminates chasm fall damage and bleeding.", DangerLevel.WARNING);
		put(CustomizationKeys.HERO_SEE_ALL, "WARNING: Reveals every floor layout, secrets, and enemies automatically.", DangerLevel.WARNING);
		put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, "WARNING: Hero takes zero damage from dungeon traps.", DangerLevel.WARNING);

		// ===== CHARACTERS: ALLIES =====
		put(CustomizationKeys.ALLY_HEALTH, "Multiplies allied creature max HP.", DangerLevel.SAFE);
		put(CustomizationKeys.ALLY_DAMAGE, "Multiplies allied creature attack damage.", DangerLevel.SAFE);
		put(CustomizationKeys.ALLY_SPEED, "Multiplies allied creature movement and action speed.", DangerLevel.SAFE);
		put(CustomizationKeys.MAX_ALLIES, "Maximum concurrent allied creatures before older summons are capped.", DangerLevel.SAFE);
		put(CustomizationKeys.ALLY_INVULNERABLE, "WARNING: Allies take zero damage and act as immortal tanks.", DangerLevel.WARNING);
		put(CustomizationKeys.ALLY_FAST_REGEN, "Allies rapidly regenerate health every turn.", DangerLevel.SAFE);

		// ===== CHARACTERS: ENEMIES & BOSSES =====
		put(CustomizationKeys.ENEMY_HEALTH, "Multiplies regular enemy max HP.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_DAMAGE, "Multiplies regular enemy physical attack damage.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, "Multiplies enemy ranged magic zaps, beams, and spell damage.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_SPEED, "Multiplies enemy movement and attack speed.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_ACCURACY, "Multiplies enemy hit accuracy.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_EVASION_MULTIPLIER, "Multiplies enemy evasion/dodge rating.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_SPAWN_RATE, "Scales floor mob density and respawn frequency.", DangerLevel.SAFE);
		put(CustomizationKeys.ENEMY_DROP_RATE, "Multiplies chance for defeated enemies to drop loot.", DangerLevel.SAFE);
		put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, "Scales how frequently Hostile Champions spawn (when enabled or >1x).", DangerLevel.SAFE);
		put(CustomizationKeys.BOSS_HEALTH, "Multiplies boss max HP (including Quest bosses like Vault Elemental).", DangerLevel.SAFE);
		put(CustomizationKeys.BOSS_DAMAGE, "Multiplies boss attack damage.", DangerLevel.SAFE);
		put(CustomizationKeys.DISABLE_ENEMIES, "WARNING: Prevents normal enemies from spawning on regular floors.", DangerLevel.WARNING);
		put(CustomizationKeys.PASSIVE_ENEMIES, "Enemies remain peaceful until provoked by the hero.", DangerLevel.SAFE);

		// ===== ITEMS: GEAR =====
		put(CustomizationKeys.UPGRADE_CHANCE, "Scales chance for loot to spawn upgraded and for Scrolls of Upgrade to grant a bonus +1.", DangerLevel.SAFE);
		put(CustomizationKeys.ENCHANT_CHANCE, "Multiplies weapon enchantment and armor glyph drop/proc rates (incl. v4.0.4 Crystal, Eldritch, Venomous, Vorpal).", DangerLevel.SAFE);
		put(CustomizationKeys.IDENTIFY_CHANCE, "Percentage chance (0–100%) that any newly picked-up item is immediately identified.", DangerLevel.SAFE);
		put(CustomizationKeys.ARMOR_DEFENSE, "Multiplies armor minimum and maximum damage blocking (DR).", DangerLevel.SAFE);
		put(CustomizationKeys.ARMOR_EVASION, "Multiplies armor evasion factor (and augments).", DangerLevel.SAFE);
		put(CustomizationKeys.ARMOR_STR_REQ, "Multiplies armor Strength requirements. Lower = wear plate earlier; higher = heavier.", DangerLevel.SAFE);
		put(CustomizationKeys.RING_EFFECT, "Multiplies effective ring bonus levels across all equipped rings.", DangerLevel.SAFE);
		put(CustomizationKeys.ARTIFACT_CHARGE, "Multiplies recharge speed for all artifacts (including v4.0.4 Skeleton Key).", DangerLevel.SAFE);
		put(CustomizationKeys.TRINKET_EFFECT, "Multiplies effective trinket bonus level (including v4.0.4 Cracked Spyglass).", DangerLevel.SAFE);
		put(CustomizationKeys.AUTO_IDENTIFY, "WARNING: Every item you collect is automatically identified and its curse status revealed.", DangerLevel.WARNING);
		put(CustomizationKeys.ARTIFACT_INFINITE_CHARGES, "WARNING: Equipped artifacts always stay at full charge.", DangerLevel.WARNING);
		put(CustomizationKeys.NEVER_LOSE_ENCHANT, "Upgrading weapons or armor past +4 never strips their enchantment or glyph.", DangerLevel.SAFE);
		put(CustomizationKeys.CURSE_FREE_LOOT, "Generated weapons, armor, rings, wands, and artifacts never spawn cursed.", DangerLevel.SAFE);

		// ===== ITEMS: WEAPONS & WANDS =====
		put(CustomizationKeys.WEAPON_DAMAGE, "Multiplies melee and thrown weapon min/max damage.", DangerLevel.SAFE);
		put(CustomizationKeys.WEAPON_ACCURACY, "Multiplies weapon accuracy factor.", DangerLevel.SAFE);
		put(CustomizationKeys.WEAPON_DURABILITY, "Multiplies thrown missile weapon durability (uses before breaking).", DangerLevel.SAFE);
		put(CustomizationKeys.WEAPON_SPEED, "Multiplies weapon attack speed (higher = faster swings).", DangerLevel.SAFE);
		put(CustomizationKeys.CRIT_CHANCE, "Bonus flat critical hit chance (0–100%) on hero weapon attacks.", DangerLevel.SAFE);
		put(CustomizationKeys.WAND_DAMAGE, "Multiplies damage dealt by all offensive wands.", DangerLevel.SAFE);
		put(CustomizationKeys.WAND_CHARGES, "Multiplies maximum charge capacity of all wands.", DangerLevel.SAFE);
		put(CustomizationKeys.WAND_RECHARGE, "Multiplies passive wand recharge speed.", DangerLevel.SAFE);
		put(CustomizationKeys.WAND_INFINITE_CHARGES, "WARNING: Wands never spend charges when zapped.", DangerLevel.WARNING);

		// ===== ITEMS: CONSUMABLES =====
		put(CustomizationKeys.POTION_EFFECT, "Multiplies potion healing, shielding, and buff durations.", DangerLevel.SAFE);
		put(CustomizationKeys.SCROLL_EFFECT, "Multiplies scroll damage, shield, recharge, and effect durations.", DangerLevel.SAFE);
		put(CustomizationKeys.FOOD_EFFECT, "Multiplies satiety and healing restored when eating food.", DangerLevel.SAFE);
		put(CustomizationKeys.SEED_EFFECT, "Multiplies plant/seed healing and effect durations.", DangerLevel.SAFE);
		put(CustomizationKeys.GOLD_DROP, "Multiplies gold pile amounts dropped throughout the dungeon.", DangerLevel.SAFE);
		put(CustomizationKeys.DEWDROP_EFFECT, "Multiplies healing and Waterskin charge gained from dewdrops.", DangerLevel.SAFE);
		put(CustomizationKeys.TORCH_DURATION, "Multiplies light duration granted by torches.", DangerLevel.SAFE);
		put(CustomizationKeys.HONEYPOT_EFFECT, "Multiplies Golden Bee HP and damage spawned from shattered honeypots.", DangerLevel.SAFE);
		put(CustomizationKeys.INFINITE_CONSUMABLES, "WARNING: Potions, scrolls, food, seeds, and torches are not consumed on use.", DangerLevel.WARNING);
		put(CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES, "Potions, scrolls, and runestones are identified automatically upon collection.", DangerLevel.SAFE);
		put(CustomizationKeys.INFINITE_KEYS, "WARNING: Floor keys (Iron, Golden, Crystal, Worn) are not spent when unlocking doors or chests.", DangerLevel.WARNING);
		put(CustomizationKeys.INFINITE_ANKH, "WARNING: Ankhs survive resurrection and can revive the hero repeatedly.", DangerLevel.WARNING);
		put(CustomizationKeys.INFINITE_STONES, "WARNING: Runestones are not consumed when thrown or used.", DangerLevel.WARNING);
		put(CustomizationKeys.INFINITE_STYLUS, "WARNING: Arcane Styli are not consumed when inscribing armor.", DangerLevel.WARNING);

		// ===== ITEMS: LOOT, SHOPS & STARTING GEAR =====
		put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, "Multiplies shopkeeper item buy prices. 0.5x = half price, 2.0x = double price.", DangerLevel.SAFE);
		put(CustomizationKeys.ITEM_DROP_RATE, "Scales extra random item drops spawned across dungeon floors.", DangerLevel.SAFE);
		put(CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL, "Adds flat bonus +levels (0 to +5) to generated weapons, armor, rings, and wands.", DangerLevel.SAFE);
		put(CustomizationKeys.START_BONUS_UPGRADES, "Grants extra identified Scrolls of Upgrade at the start of a new run.", DangerLevel.SAFE);
		put(CustomizationKeys.START_BONUS_HEALING, "Grants extra identified Potions of Healing at the start of a new run.", DangerLevel.SAFE);
		put(CustomizationKeys.START_ALL_BAGS, "Start every new run with Scroll Holder, Potion Bandolier, and Magical Holster.", DangerLevel.SAFE);

		// ===== MECHANICS =====
		put(CustomizationKeys.MECH_FRIENDLY_FIRE, "WARNING: Your attacks and abilities can damage your own allies.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_CRIT_SYSTEM, "Controls critical hit scaling: Disabled, Vanilla, Enhanced (15% / 1.5x), or Brutal (25% / 2.0x).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_STEALTH_MULTIPLIER, "Damage multiplier on surprise attacks (including doorways, grass, and v4.0.4 Vault stealth).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_KNOCKBACK_STRENGTH, "Scales knockback distance from Blast Wave and knockback effects.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_XP_CURVE, "Controls XP required per level: Linear (faster), Normal, Steep, or Exponential.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_TALENT_BONUS, "Adds or removes bonus talent points per tier (clamped safely at >= 0).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_STRENGTH_CAP, "Maximum hero Strength achievable from Potions of Strength (10–50).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_RESURRECTION_MODE, "Controls revival: Disabled (no revives), Normal (Ankh), Guaranteed (free), or Limited (3x).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_FULL_HP_RESURRECT, "Restore 100% HP upon any resurrection (including Blessed Ankhs).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_DEATH_PENALTY, "Extra penalty applied when reviving: None, Lose Equipment, Lose Gold, or Lose XP.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_REGEN_SYSTEM, "Controls natural HP regeneration speed and combat conditions.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_HUNGER_EFFECT, "Controls starvation severity: Normal, Weakness debuff, Double Damage, or Instant Death.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_FOOD_RESTORATION, "Food bonus: Hunger Only (vanilla), Hunger + 15% HP, or Hunger + HP + Well Fed/Bless.", DangerLevel.SAFE);
		put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, "Scales how fast hunger drains (0.0x = never hungry, 2.0x = twice as fast).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_AUTO_PICKUP, "Automatically picks up gold, consumables, or all items you step over.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_AUTO_EQUIP, "Automatically equips clearly stronger identified, uncursed weapons and armor.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_AUTO_DEW, "Automatically drinks from your Waterskin when hero HP drops critically low.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_QUICKSLOT_REFILL, "Automatically refills depleted quickslots with matching consumables from your bags.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, "Controls enemy HP bar visibility (Vanilla, After Hit, Always, Numeric).", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_DANGER_INDICATORS, "Shows a compact HUD threat badge when enemies are nearby or HP is critical.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_PATHFIND_WARNING, "Warns before walking onto visible traps or environmental hazards.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_TURN_TIMER_DISPLAY, "Displays live turn counter (and Turn Limit progress) on the HUD.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_ANIMATION_SPEED, "Speeds up or slows down visual sprite animations without altering turn balance.", DangerLevel.SAFE);
		put(CustomizationKeys.MECH_IRONMAN_MODE, "WARNING: Strict permadeath — disables Ankhs and deletes save on death.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_NO_SAVE_MODE, "WARNING: Single-session challenge — exiting the run deletes the save.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_TIME_TRIAL, "Real-time speedrun limit (1h / 2h / 4h / 8h). Exceeding the timer ends the run.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_TURN_LIMIT, "Maximum turns allowed to finish the dungeon (1000 to 10000 turns).", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_PACIFIST_CHALLENGE, "WARNING: Killing any enemy immediately fails the challenge.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_NO_UPGRADES, "WARNING: Blocks Scrolls of Upgrade, Blacksmith upgrades, and upgrade gains.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_ONE_HP, "WARNING: Caps hero maximum HP at 1 from Floor 1 onward.", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_NO_ITEMS, "WARNING: Restricts picking up consumables, gear, or non-essential items (keys & quest items stay usable).", DangerLevel.WARNING);
		put(CustomizationKeys.MECH_PERMABLIND, "WARNING: Permanent uncurable blindness throughout the run.", DangerLevel.WARNING);
		put(CustomizationKeys.TRAPS_ALWAYS_VISIBLE, "All hidden floor traps spawn already revealed.", DangerLevel.SAFE);
		put(CustomizationKeys.VAULT_STEALTH_DIFFICULTY, "Scales v4.0.4 Vault quest guard patrol speed and detection sensitivity.", DangerLevel.SAFE);

		// ===== VISUALS =====
		put(CustomizationKeys.INVERT_COLORS, "Inverts scene colors for an eerie high-contrast look (keeps unexplored fog dark).", DangerLevel.SAFE);
		put(CustomizationKeys.CUSTOM_TEXT_COLOR, "Overrides UI text fill color across Custom Mode.", DangerLevel.SAFE);
		put(CustomizationKeys.THEME, "Selects UI chrome, HUD, and seasonal visual theme.", DangerLevel.SAFE);
		put(CustomizationKeys.REDUCE_MOTION, "Disables camera shake and reduces title/background scrolling motion.", DangerLevel.SAFE);
		put(CustomizationKeys.FLASH_INTENSITY, "Scales intensity of screen flashes on damage, lightning, and scrolls (0–100%).", DangerLevel.SAFE);
		put(CustomizationKeys.FOG_OPACITY, "Adjusts Fog of War darkness/opacity (50–120%).", DangerLevel.SAFE);
		put(CustomizationKeys.HUD_OPACITY, "Adjusts HUD panel transparency (50–100%).", DangerLevel.SAFE);
		put(CustomizationKeys.FLOATING_DAMAGE_TEXT, "Toggle floating damage and status numbers above characters.", DangerLevel.SAFE);

		// ===== AUDIO =====
		put(CustomizationKeys.AUDIO_MASTER_VOLUME, "Master volume multiplier applied to both music and sound effects.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_MUSIC_VOLUME, "Music volume multiplier in Custom Mode.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_SFX_VOLUME, "Sound effects volume multiplier in Custom Mode.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_UI_SOUNDS, "Enable or mute UI button click sounds.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_MUTE_ALL, "Immediately mutes all Custom Mode music and sound effects.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_SFX_PITCH, "Shifts sound effect playback pitch (0.5x deep to 1.5x bright).", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_MUSIC_JUKEBOX, "Override dungeon music with Shuffle or any specific region/boss soundtrack.", DangerLevel.SAFE);
		put(CustomizationKeys.AUDIO_CUSTOM_MUSIC_PACK, "Use custom soundtrack files when available in Custom Mode.", DangerLevel.SAFE);

		// ===== PERFORMANCE =====
		put(CustomizationKeys.PERF_FPS_CAP, "Target foreground framerate cap (30, 60, 120, 240, or Unlimited).", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_VSYNC, "Synchronize frames with display refresh to reduce tearing.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_PARTICLES, "Controls emitted particle density (Off, Low, Normal, High).", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_SCREEN_SHAKE, "Enable or disable combat and explosion camera shake.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_WATER_RIPPLES, "Toggle animated water tile scrolling.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_CLEAR_CACHE, "Free unused texture caches when transitioning between dungeon floors.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_SHOW_FPS, "Display a live frames-per-second counter on the HUD.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_SHOW_MEMORY, "Show Java heap memory usage alongside the FPS indicator.", DangerLevel.SAFE);
		put(CustomizationKeys.PERF_LOGGING, "Log floor transition and frame timing stats to the debug log.", DangerLevel.SAFE);
	}

	private static void put(String key, String tooltip, DangerLevel danger) {
		METADATA.put(key, new Metadata(tooltip, danger));
	}

	public static Metadata get(String key) {
		return METADATA.get(key);
	}

	public static boolean isDangerous(String key) {
		Metadata meta = METADATA.get(key);
		return meta != null && meta.danger == DangerLevel.WARNING;
	}

	public static String getTooltip(String key) {
		Metadata meta = METADATA.get(key);
		return meta != null ? meta.tooltip : "";
	}

	private SettingMetadata() {}
}
