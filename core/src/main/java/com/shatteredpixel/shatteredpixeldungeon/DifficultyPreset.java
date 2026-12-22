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

import com.badlogic.gdx.utils.Base64Coder;
import com.shatteredpixel.shatteredpixeldungeon.validation.AtomicPresetApplier;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified preset manager spanning Characters, Items, and Mechanics.
 *
 * Includes:
 * - 8 curated built-in presets (Casual, Vanilla, Hard, Nightmare, Glass Cannon,
 *   Loot Fiesta, Infinite Sandbox, Ironman Hardcore) + CUSTOM state
 * - Accurate full-key preset detection (never falsely reports Vanilla)
 * - Atomic application via AtomicPresetApplier
 * - Custom User Presets (save/load/delete named slots persisted in SPDSettings)
 * - Share Code Export/Import (compact CPD2:<base64> codes)
 */
public enum DifficultyPreset {

	EASY(
			"Casual",
			"Forgiving combat, generous loot, and helpful QoL",
			"Hero 1.5x HP / 1.2x Dmg | Enemies 0.6x HP / 0.7x Dmg | +100g, 1.3x Drops, Auto-ID Consumables",
			0x66EE88
	),
	NORMAL(
			"Vanilla",
			"Standard Shattered Pixel Dungeon balance (all defaults)",
			"All Characters, Items, and Mechanics at 1.0x vanilla defaults",
			0xCCCCCC
	),
	HARD(
			"Hard",
			"Deadlier enemies, stronger bosses, and tighter economy",
			"Hero 0.8x HP | Enemies 1.3x HP / 1.2x Dmg | Bosses 1.5x HP / 1.3x Dmg | 1.2x Shop Prices",
			0xFFAA44
	),
	NIGHTMARE(
			"Nightmare",
			"Brutal combat, dim 6-tile vision, and relentless bosses",
			"Hero 0.6x HP / 0.8x Dmg / 6 Vision | Enemies 2.0x HP / 1.8x Dmg | Bosses 2.5x HP | 1.3x Hunger",
			0xFF4444
	),
	GLASS_CANNON(
			"Glass Cannon",
			"Extreme firepower with razor-thin survivability",
			"Hero 0.5x HP / 2.0x Dmg | Weapons & Wands 1.5x Dmg | +25% Crit | Enhanced Crits",
			0xFF6688
	),
	LOOT_FIESTA(
			"Loot Fiesta",
			"Abundant upgraded, enchanted, curse-free gear & cheap shops",
			"2.0x Drops | +2 Bonus Gear Lvl | 2.5x Enchant & Upgrade Rate | Curse-Free | 0.5x Shop | All Bags",
			0xFFDD44
	),
	INFINITE_SANDBOX(
			"Infinite Sandbox",
			"God-mode playground to test builds, wands, and artifacts",
			"Invulnerable | No Hunger | Infinite Wands, Artifacts, Consumables, Keys, Ankhs | +5 SoU & All Bags",
			0x66CCFF
	),
	IRONMAN_HARDCORE(
			"Ironman Hardcore",
			"One life, no revives, lethal starvation, and stronger foes",
			"Ironman | No Revives | Enemies 1.3x HP/Dmg | Bosses 1.5x | Double Starvation Dmg",
			0xCC44FF
	),
	CUSTOM(
			"Custom",
			"User-defined configuration",
			"Customized settings across one or more categories",
			0xAAAAAA
	);

	public static final String USER_PRESETS_KEY = "custom_user_presets_v1";
	private static final String SHARE_PREFIX = "CPD2:";

	public final String label;
	public final String description;
	public final String summary;
	public final int accentColor;

	DifficultyPreset(String label, String description, String summary, int accentColor) {
		this.label = label;
		this.description = description;
		this.summary = summary;
		this.accentColor = accentColor;
	}

	/** All 8 curated playable presets (excluding CUSTOM). */
	public static DifficultyPreset[] curatedPresets() {
		return new DifficultyPreset[] {
				EASY, NORMAL, HARD, NIGHTMARE,
				GLASS_CANNON, LOOT_FIESTA, INFINITE_SANDBOX, IRONMAN_HARDCORE
		};
	}

	/** Compact 5-button difficulty strip for WndCharacters. */
	public static DifficultyPreset[] difficultyPresets() {
		return new DifficultyPreset[] { EASY, NORMAL, HARD, NIGHTMARE, CUSTOM };
	}

	public String getSummary() {
		return summary;
	}

	public int getAccentColor() {
		return accentColor;
	}

	/**
	 * Build the non-default override map for this curated preset.
	 */
	public Map<String, Object> getOverrides() {
		Map<String, Object> m = new LinkedHashMap<>();
		switch (this) {
			case EASY:
				// Characters
				m.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1.5f);
				m.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 1.2f);
				m.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.2f);
				m.put(CustomizationKeys.HERO_ACCURACY, 1.2f);
				m.put(CustomizationKeys.HERO_EVASION, 1.2f);
				m.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 1.3f);
				m.put(CustomizationKeys.HERO_GOLD, 100);
				m.put(CustomizationKeys.ALLY_HEALTH, 1.5f);
				m.put(CustomizationKeys.ALLY_DAMAGE, 1.2f);
				m.put(CustomizationKeys.MAX_ALLIES, 2);
				m.put(CustomizationKeys.ALLY_FAST_REGEN, true);
				m.put(CustomizationKeys.ENEMY_HEALTH, 0.6f);
				m.put(CustomizationKeys.ENEMY_DAMAGE, 0.7f);
				m.put(CustomizationKeys.ENEMY_SPEED, 0.9f);
				m.put(CustomizationKeys.ENEMY_ACCURACY, 0.8f);
				m.put(CustomizationKeys.ENEMY_SPAWN_RATE, 0.8f);
				m.put(CustomizationKeys.ENEMY_DROP_RATE, 1.3f);
				m.put(CustomizationKeys.BOSS_HEALTH, 0.7f);
				m.put(CustomizationKeys.BOSS_DAMAGE, 0.8f);
				// Items
				m.put(CustomizationKeys.GOLD_DROP, 1.3f);
				m.put(CustomizationKeys.POTION_EFFECT, 1.2f);
				m.put(CustomizationKeys.FOOD_EFFECT, 1.2f);
				m.put(CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES, true);
				m.put(CustomizationKeys.START_BONUS_HEALING, 2);
				// Mechanics
				m.put(CustomizationKeys.MECH_FOOD_RESTORATION, 1);
				m.put(CustomizationKeys.MECH_AUTO_PICKUP, 1);
				break;

			case NORMAL:
				// Pure defaults (empty overrides)
				break;

			case HARD:
				// Characters
				m.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.8f);
				m.put(CustomizationKeys.HERO_EVASION, 0.9f);
				m.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 0.9f);
				m.put(CustomizationKeys.ALLY_HEALTH, 0.8f);
				m.put(CustomizationKeys.ENEMY_HEALTH, 1.3f);
				m.put(CustomizationKeys.ENEMY_DAMAGE, 1.2f);
				m.put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, 1.2f);
				m.put(CustomizationKeys.ENEMY_SPEED, 1.1f);
				m.put(CustomizationKeys.ENEMY_ACCURACY, 1.2f);
				m.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.2f);
				m.put(CustomizationKeys.ENEMY_DROP_RATE, 0.9f);
				m.put(CustomizationKeys.BOSS_HEALTH, 1.5f);
				m.put(CustomizationKeys.BOSS_DAMAGE, 1.3f);
				// Items
				m.put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, 1.2f);
				// Mechanics
				m.put(CustomizationKeys.MECH_HUNGER_EFFECT, 1);
				break;

			case NIGHTMARE:
				// Characters
				m.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.6f);
				m.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 0.8f);
				m.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 0.9f);
				m.put(CustomizationKeys.HERO_ACCURACY, 0.8f);
				m.put(CustomizationKeys.HERO_EVASION, 0.8f);
				m.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 0.7f);
				m.put(CustomizationKeys.HERO_VISION, 6);
				m.put(CustomizationKeys.ALLY_HEALTH, 0.6f);
				m.put(CustomizationKeys.ALLY_DAMAGE, 0.8f);
				m.put(CustomizationKeys.ALLY_SPEED, 0.9f);
				m.put(CustomizationKeys.ENEMY_HEALTH, 2.0f);
				m.put(CustomizationKeys.ENEMY_DAMAGE, 1.8f);
				m.put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, 1.8f);
				m.put(CustomizationKeys.ENEMY_SPEED, 1.3f);
				m.put(CustomizationKeys.ENEMY_ACCURACY, 1.5f);
				m.put(CustomizationKeys.ENEMY_SPAWN_RATE, 1.5f);
				m.put(CustomizationKeys.ENEMY_DROP_RATE, 0.7f);
				m.put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, 2.0f);
				m.put(CustomizationKeys.BOSS_HEALTH, 2.5f);
				m.put(CustomizationKeys.BOSS_DAMAGE, 2.0f);
				// Items
				m.put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, 1.5f);
				// Mechanics
				m.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.3f);
				m.put(CustomizationKeys.MECH_HUNGER_EFFECT, 2);
				m.put(CustomizationKeys.MECH_REGEN_SYSTEM, 2);
				break;

			case GLASS_CANNON:
				// Characters
				m.put(CustomizationKeys.HERO_HEALTH_MULTIPLIER, 0.5f);
				m.put(CustomizationKeys.HERO_ATTACK_STRENGTH, 2.0f);
				m.put(CustomizationKeys.HERO_SPEED_MULTIPLIER, 1.2f);
				// Items
				m.put(CustomizationKeys.WEAPON_DAMAGE, 1.5f);
				m.put(CustomizationKeys.WAND_DAMAGE, 1.5f);
				m.put(CustomizationKeys.CRIT_CHANCE, 25);
				// Mechanics
				m.put(CustomizationKeys.MECH_CRIT_SYSTEM, 2); // Enhanced
				m.put(CustomizationKeys.MECH_STEALTH_MULTIPLIER, 1.5f);
				break;

			case LOOT_FIESTA:
				// Characters
				m.put(CustomizationKeys.ENEMY_DROP_RATE, 2.0f);
				m.put(CustomizationKeys.HERO_GOLD, 500);
				// Items
				m.put(CustomizationKeys.ITEM_DROP_RATE, 2.0f);
				m.put(CustomizationKeys.BONUS_ITEM_UPGRADE_LEVEL, 2);
				m.put(CustomizationKeys.UPGRADE_CHANCE, 2.5f);
				m.put(CustomizationKeys.ENCHANT_CHANCE, 2.5f);
				m.put(CustomizationKeys.NEVER_LOSE_ENCHANT, true);
				m.put(CustomizationKeys.CURSE_FREE_LOOT, true);
				m.put(CustomizationKeys.AUTO_IDENTIFY, true);
				m.put(CustomizationKeys.GOLD_DROP, 2.0f);
				m.put(CustomizationKeys.SHOP_PRICE_MULTIPLIER, 0.5f);
				m.put(CustomizationKeys.START_ALL_BAGS, true);
				m.put(CustomizationKeys.START_BONUS_UPGRADES, 2);
				break;

			case INFINITE_SANDBOX:
				// Characters
				m.put(CustomizationKeys.HERO_INVULNERABLE, true);
				m.put(CustomizationKeys.HERO_INFINITE_HUNGER, true);
				m.put(CustomizationKeys.HERO_GOLD, 2500);
				// Items
				m.put(CustomizationKeys.AUTO_IDENTIFY, true);
				m.put(CustomizationKeys.CURSE_FREE_LOOT, true);
				m.put(CustomizationKeys.NEVER_LOSE_ENCHANT, true);
				m.put(CustomizationKeys.ARTIFACT_INFINITE_CHARGES, true);
				m.put(CustomizationKeys.WAND_INFINITE_CHARGES, true);
				m.put(CustomizationKeys.INFINITE_CONSUMABLES, true);
				m.put(CustomizationKeys.INFINITE_KEYS, true);
				m.put(CustomizationKeys.INFINITE_ANKH, true);
				m.put(CustomizationKeys.INFINITE_STONES, true);
				m.put(CustomizationKeys.INFINITE_STYLUS, true);
				m.put(CustomizationKeys.START_ALL_BAGS, true);
				m.put(CustomizationKeys.START_BONUS_UPGRADES, 5);
				m.put(CustomizationKeys.START_BONUS_HEALING, 5);
				break;

			case IRONMAN_HARDCORE:
				// Characters
				m.put(CustomizationKeys.ENEMY_HEALTH, 1.3f);
				m.put(CustomizationKeys.ENEMY_DAMAGE, 1.3f);
				m.put(CustomizationKeys.BOSS_HEALTH, 1.5f);
				m.put(CustomizationKeys.BOSS_DAMAGE, 1.5f);
				m.put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, 1.5f);
				// Mechanics
				m.put(CustomizationKeys.MECH_IRONMAN_MODE, true);
				m.put(CustomizationKeys.MECH_RESURRECTION_MODE, 0); // Disabled
				m.put(CustomizationKeys.MECH_HUNGER_EFFECT, 2); // Double damage
				m.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.3f);
				break;

			case CUSTOM:
			default:
				break;
		}
		return m;
	}

	/**
	 * Atomically reset Characters, Items, and Mechanics to defaults and apply this preset.
	 */
	public void apply() {
		if (this == CUSTOM) return;

		Customizations.resetCategory(CustomizationKeys.CAT_CHARACTERS);
		Customizations.resetCategory(CustomizationKeys.CAT_ITEMS);
		Customizations.resetCategory(CustomizationKeys.CAT_MECHANICS);

		Map<String, Object> overrides = getOverrides();
		if (!overrides.isEmpty()) {
			AtomicPresetApplier applier = new AtomicPresetApplier();
			applier.applyPresetWithSettings(name(), overrides);
		}

		// Sync runtime hero HP if mid-run
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	/**
	 * Accurately detect which curated preset matches ALL current Characters, Items,
	 * and Mechanics settings (returns CUSTOM if anything deviates).
	 */
	public static DifficultyPreset detectCurrentPreset() {
		for (DifficultyPreset preset : curatedPresets()) {
			if (matchesPreset(preset)) {
				return preset;
			}
		}
		return CUSTOM;
	}

	private static boolean matchesPreset(DifficultyPreset preset) {
		Map<String, Object> expected = preset.getOverrides();
		String[][] groups = {
				CustomizationKeys.CHARACTER_KEYS,
				CustomizationKeys.ITEM_KEYS,
				CustomizationKeys.MECHANICS_KEYS
		};

		for (String[] group : groups) {
			for (String key : group) {
				CustomizationDefaults.ValueType type = CustomizationDefaults.getType(key);
				if (type == null) continue;
				Object target = expected.containsKey(key)
						? expected.get(key)
						: CustomizationDefaults.getDefaultObject(key);

				switch (type) {
					case FLOAT: {
						float cur = SPDSettings.getFloat(key, CustomizationDefaults.getFloatDefault(key));
						float exp = target instanceof Float ? (Float) target : CustomizationDefaults.getFloatDefault(key);
						if (!closeEnough(cur, exp)) return false;
						break;
					}
					case INT: {
						int cur = SPDSettings.getInt(key, CustomizationDefaults.getIntDefault(key));
						int exp = target instanceof Integer ? (Integer) target : CustomizationDefaults.getIntDefault(key);
						if (cur != exp) return false;
						break;
					}
					case BOOL: {
						boolean cur = SPDSettings.getBoolean(key, CustomizationDefaults.getBoolDefault(key));
						boolean exp = target instanceof Boolean ? (Boolean) target : CustomizationDefaults.getBoolDefault(key);
						if (cur != exp) return false;
						break;
					}
					case STRING: {
						String cur = SPDSettings.getString(key, CustomizationDefaults.getStringDefault(key));
						String exp = target instanceof String ? (String) target : CustomizationDefaults.getStringDefault(key);
						if (exp == null ? cur != null : !exp.equals(cur)) return false;
						break;
					}
				}
			}
		}
		return true;
	}

	private static boolean closeEnough(float a, float b) {
		return Math.abs(a - b) < 0.02f;
	}

	// =========================================================================
	// SHARE CODE EXPORT / IMPORT (CPD2:<base64>)
	// =========================================================================

	/**
	 * Export all non-default Characters, Items, Mechanics, and Visuals settings
	 * into a compact shareable code string.
	 */
	public static String exportShareCode() {
		StringBuilder sb = new StringBuilder();
		String[][] groups = {
				CustomizationKeys.CHARACTER_KEYS,
				CustomizationKeys.ITEM_KEYS,
				CustomizationKeys.MECHANICS_KEYS,
				CustomizationKeys.VISUAL_KEYS
		};

		for (String[] group : groups) {
			for (String key : group) {
				if (!Customizations.isModified(key)) continue;
				CustomizationDefaults.ValueType type = CustomizationDefaults.getType(key);
				if (type == null) continue;
				if (sb.length() > 0) sb.append(';');
				switch (type) {
					case FLOAT:
						sb.append(key).append("=f:").append(
								String.format(java.util.Locale.US, "%.2f",
										SPDSettings.getFloat(key, CustomizationDefaults.getFloatDefault(key))));
						break;
					case INT:
						sb.append(key).append("=i:").append(
								SPDSettings.getInt(key, CustomizationDefaults.getIntDefault(key)));
						break;
					case BOOL:
						sb.append(key).append("=b:").append(
								SPDSettings.getBoolean(key, CustomizationDefaults.getBoolDefault(key)) ? "1" : "0");
						break;
					case STRING:
						String val = SPDSettings.getString(key, CustomizationDefaults.getStringDefault(key));
						if (val != null) {
							sb.append(key).append("=s:").append(val.replace(";", "").replace("=", ""));
						}
						break;
				}
			}
		}

		return SHARE_PREFIX + Base64Coder.encodeString(sb.toString());
	}

	/**
	 * Parse and atomically apply a share code.
	 *
	 * @return null on success, or a human-readable error message on failure.
	 */
	public static String importShareCode(String rawCode) {
		if (rawCode == null || rawCode.trim().isEmpty()) {
			return "Preset code is empty.";
		}
		String trimmed = rawCode.trim();
		if (!trimmed.startsWith(SHARE_PREFIX)) {
			return "Invalid code prefix (expected " + SHARE_PREFIX + ").";
		}

		String decoded;
		try {
			decoded = Base64Coder.decodeString(trimmed.substring(SHARE_PREFIX.length()));
		} catch (Exception e) {
			return "Malformed Base64 preset code.";
		}

		Map<String, Object> parsed = new LinkedHashMap<>();
		if (!decoded.isEmpty()) {
			String[] entries = decoded.split(";");
			for (String entry : entries) {
				if (entry.isEmpty()) continue;
				int eq = entry.indexOf('=');
				if (eq <= 0 || eq + 2 >= entry.length() || entry.charAt(eq + 2) != ':') {
					return "Corrupted entry in preset code.";
				}
				String key = entry.substring(0, eq);
				char typeCode = entry.charAt(eq + 1);
				String valStr = entry.substring(eq + 3);

				CustomizationDefaults.ValueType expectedType = CustomizationDefaults.getType(key);
				if (expectedType == null) {
					continue; // Ignore unknown keys from newer versions safely
				}
				try {
					switch (typeCode) {
						case 'f':
							if (expectedType == CustomizationDefaults.ValueType.FLOAT) {
								parsed.put(key, Float.parseFloat(valStr));
							}
							break;
						case 'i':
							if (expectedType == CustomizationDefaults.ValueType.INT) {
								parsed.put(key, Integer.parseInt(valStr));
							}
							break;
						case 'b':
							if (expectedType == CustomizationDefaults.ValueType.BOOL) {
								parsed.put(key, "1".equals(valStr) || "true".equalsIgnoreCase(valStr));
							}
							break;
						case 's':
							if (expectedType == CustomizationDefaults.ValueType.STRING) {
								parsed.put(key, valStr);
							}
							break;
						default:
							return "Unknown value type '" + typeCode + "' for key " + key;
					}
				} catch (NumberFormatException nfe) {
					return "Invalid number for " + key + ": " + valStr;
				}
			}
		}

		// Reset gameplay categories first so imported preset is deterministic
		Customizations.resetCategory(CustomizationKeys.CAT_CHARACTERS);
		Customizations.resetCategory(CustomizationKeys.CAT_ITEMS);
		Customizations.resetCategory(CustomizationKeys.CAT_MECHANICS);

		if (!parsed.isEmpty()) {
			AtomicPresetApplier applier = new AtomicPresetApplier();
			if (!applier.applyPresetWithSettings("imported_code", parsed)) {
				return applier.getLastError() != null ? applier.getLastError() : "Validation failed.";
			}
		}

		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
		return null;
	}

	// =========================================================================
	// CUSTOM USER PRESETS (persisted in SPDSettings)
	// =========================================================================

	public static class UserPreset {
		public final String name;
		public final String code;
		public final int modifiedCount;
		public final long savedAt;

		public UserPreset(String name, String code, int modifiedCount, long savedAt) {
			this.name = name;
			this.code = code;
			this.modifiedCount = modifiedCount;
			this.savedAt = savedAt;
		}
	}

	public static List<UserPreset> listUserPresets() {
		List<UserPreset> result = new ArrayList<>();
		Bundle root = SPDSettings.getBundle(USER_PRESETS_KEY);
		if (root == null || root.isNull()) return result;

		for (String name : root.getKeys()) {
			Bundle entry = root.getBundle(name);
			if (entry == null || entry.isNull()) continue;
			String code = entry.getString("code");
			int count = entry.getInt("count");
			long ts = entry.getLong("ts");
			if (code != null && !code.isEmpty()) {
				result.add(new UserPreset(name, code, count, ts));
			}
		}
		Collections.sort(result, (a, b) -> Long.compare(b.savedAt, a.savedAt));
		return result;
	}

	public static boolean saveUserPreset(String rawName) {
		if (rawName == null) return false;
		String name = rawName.trim();
		if (name.isEmpty()) return false;
		if (name.length() > 28) name = name.substring(0, 28);

		Bundle root = SPDSettings.getBundle(USER_PRESETS_KEY);
		if (root == null || root.isNull()) {
			root = new Bundle();
		}

		String code = exportShareCode();
		int modCount = Customizations.countModifiedInCategory(CustomizationKeys.CAT_CHARACTERS)
				+ Customizations.countModifiedInCategory(CustomizationKeys.CAT_ITEMS)
				+ Customizations.countModifiedInCategory(CustomizationKeys.CAT_MECHANICS)
				+ Customizations.countModifiedInCategory(CustomizationKeys.CAT_VISUALS);

		Bundle entry = new Bundle();
		entry.put("code", code);
		entry.put("count", modCount);
		entry.put("ts", System.currentTimeMillis());
		root.put(name, entry);

		SPDSettings.put(USER_PRESETS_KEY, root);
		return true;
	}

	public static String loadUserPreset(String name) {
		if (name == null || name.isEmpty()) return "Invalid preset name.";
		Bundle root = SPDSettings.getBundle(USER_PRESETS_KEY);
		if (root == null || root.isNull() || !root.contains(name)) {
			return "Preset '" + name + "' not found.";
		}
		Bundle entry = root.getBundle(name);
		if (entry == null || entry.isNull()) return "Preset data corrupted.";
		return importShareCode(entry.getString("code"));
	}

	public static boolean deleteUserPreset(String name) {
		if (name == null || name.isEmpty()) return false;
		Bundle root = SPDSettings.getBundle(USER_PRESETS_KEY);
		if (root == null || root.isNull() || !root.contains(name)) return false;

		Bundle updated = new Bundle();
		for (String key : root.getKeys()) {
			if (!key.equals(name)) {
				updated.put(key, root.getBundle(key));
			}
		}
		SPDSettings.put(USER_PRESETS_KEY, updated);
		return true;
	}
}
