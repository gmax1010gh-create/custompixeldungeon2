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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages per-run snapshots of customization settings, category modification counts,
 * category/global resets, and starting bonus items.
 */
public class Customizations {

	// Active per-run snapshot of customization values. When non-null, getters use this
	// instead of global SPDSettings so that a save retains the settings it started with.
	private static Snapshot activeSnapshot = null;

	private static final String K_ATTACK     = "attack";
	private static final String K_HEALTH     = "health";
	private static final String K_SPEED      = "speed";
	private static final String K_INVULN     = "invuln";
	private static final String K_INF_HUNGER = "inf_hunger";
	private static final String K_THEME      = "theme";

	// Bundling keys for extended maps
	private static final String K_FLOATS = "floats";
	private static final String K_INTS   = "ints";
	private static final String K_BOOLS  = "bools";
	private static final String K_STRS   = "strings";

	private static final String KEY_THEME             = SPDSettings.KEY_THEME;
	private static final String KEY_CUSTOM_MODE       = SPDSettings.KEY_CUSTOM_MODE;
	private static final String KEY_INVERT_COLORS     = SPDSettings.KEY_INVERT_COLORS;
	private static final String KEY_CUSTOM_TEXT_COLOR = SPDSettings.KEY_CUSTOM_TEXT_COLOR;

	// Categories frozen into per-run save snapshots.
	// Global audio/performance preferences (custom_audio_*, custom_perf_*) are intentionally excluded.
	private static final String[][] SNAPSHOT_CATEGORY_GROUPS = {
			CustomizationKeys.CHARACTER_KEYS,
			CustomizationKeys.ITEM_KEYS,
			CustomizationKeys.MECHANICS_KEYS,
			CustomizationKeys.VISUAL_KEYS
	};

	private static class Snapshot {
		float attack;
		float health;
		float speed;
		boolean invulnerable;
		boolean infiniteHunger;
		String theme;

		Map<String, Float> floats = new HashMap<>();
		Map<String, Integer> ints = new HashMap<>();
		Map<String, Boolean> bools = new HashMap<>();
		Map<String, String> strings = new HashMap<>();

		Bundle toBundle() {
			Bundle b = new Bundle();
			b.put(K_ATTACK, attack);
			b.put(K_HEALTH, health);
			b.put(K_SPEED, speed);
			b.put(K_INVULN, invulnerable);
			b.put(K_INF_HUNGER, infiniteHunger);
			if (theme != null) b.put(K_THEME, theme);

			if (!floats.isEmpty()) {
				Bundle fb = new Bundle();
				for (Map.Entry<String, Float> e : floats.entrySet()) {
					fb.put(e.getKey(), e.getValue());
				}
				b.put(K_FLOATS, fb);
			}
			if (!ints.isEmpty()) {
				Bundle ib = new Bundle();
				for (Map.Entry<String, Integer> e : ints.entrySet()) {
					ib.put(e.getKey(), e.getValue());
				}
				b.put(K_INTS, ib);
			}
			if (!bools.isEmpty()) {
				Bundle bb = new Bundle();
				for (Map.Entry<String, Boolean> e : bools.entrySet()) {
					bb.put(e.getKey(), e.getValue());
				}
				b.put(K_BOOLS, bb);
			}
			if (!strings.isEmpty()) {
				Bundle sb = new Bundle();
				for (Map.Entry<String, String> e : strings.entrySet()) {
					sb.put(e.getKey(), e.getValue());
				}
				b.put(K_STRS, sb);
			}
			return b;
		}

		static Snapshot fromBundle(Bundle b) {
			if (b == null || b.isNull()) return null;
			Snapshot s = new Snapshot();
			s.attack = b.getFloat(K_ATTACK);
			s.health = b.getFloat(K_HEALTH);
			s.speed = b.getFloat(K_SPEED);
			s.invulnerable = b.getBoolean(K_INVULN);
			s.infiniteHunger = b.getBoolean(K_INF_HUNGER);
			s.theme = b.getString(K_THEME);

			Bundle fb = b.getBundle(K_FLOATS);
			if (fb != null && !fb.isNull()) {
				for (String key : fb.getKeys()) {
					if (!CustomizationKeys.isGlobalPreference(key)) {
						s.floats.put(key, fb.getFloat(key));
					}
				}
			}
			Bundle ib = b.getBundle(K_INTS);
			if (ib != null && !ib.isNull()) {
				for (String key : ib.getKeys()) {
					if (!CustomizationKeys.isGlobalPreference(key)) {
						int val = ib.getInt(key);
						// Fix legacy saves where 0x00FFFFFF was stored for custom_text_color
						if (KEY_CUSTOM_TEXT_COLOR.equals(key) && val == 0x00FFFFFF) {
							val = 0xFFFFFFFF;
						}
						s.ints.put(key, val);
					}
				}
			}
			Bundle bb = b.getBundle(K_BOOLS);
			if (bb != null && !bb.isNull()) {
				for (String key : bb.getKeys()) {
					if (!CustomizationKeys.isGlobalPreference(key)) {
						s.bools.put(key, bb.getBoolean(key));
					}
				}
			}
			Bundle sb = b.getBundle(K_STRS);
			if (sb != null && !sb.isNull()) {
				for (String key : sb.getKeys()) {
					if (!CustomizationKeys.isGlobalPreference(key)) {
						s.strings.put(key, sb.getString(key));
					}
				}
			}
			return s;
		}
	}

	/**
	 * Call when a new run starts to freeze current settings into the run.
	 */
	public static void beginRunFromSettings() {
		Snapshot s = new Snapshot();
		s.attack = SPDSettings.getFloat(SPDSettings.KEY_HERO_ATTACK_STRENGTH, 1.0f);
		s.health = SPDSettings.getFloat(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, 1.0f);
		s.speed = SPDSettings.getFloat(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, 1.0f);
		s.invulnerable = SPDSettings.getBoolean(SPDSettings.KEY_HERO_INVULNERABLE, false);
		s.infiniteHunger = SPDSettings.getBoolean(SPDSettings.KEY_HERO_INFINITE_HUNGER, false);
		s.theme = SPDSettings.theme();

		s.bools.put(KEY_CUSTOM_MODE, SPDSettings.getBoolean(KEY_CUSTOM_MODE, false));

		for (String[] group : SNAPSHOT_CATEGORY_GROUPS) {
			for (String k : group) {
				if (CustomizationKeys.isGlobalPreference(k)) continue;
				// Skip legacy 5 core hero keys handled in dedicated fields
				if (SPDSettings.KEY_HERO_ATTACK_STRENGTH.equals(k)
						|| SPDSettings.KEY_HERO_HEALTH_MULTIPLIER.equals(k)
						|| SPDSettings.KEY_HERO_SPEED_MULTIPLIER.equals(k)
						|| SPDSettings.KEY_HERO_INVULNERABLE.equals(k)
						|| SPDSettings.KEY_HERO_INFINITE_HUNGER.equals(k)) {
					continue;
				}
				CustomizationDefaults.ValueType type = CustomizationDefaults.getType(k);
				if (type == null) continue;
				switch (type) {
					case FLOAT:
						s.floats.put(k, SPDSettings.getFloat(k, defaultFloatFor(k)));
						break;
					case INT:
						s.ints.put(k, SPDSettings.getInt(k, defaultIntFor(k)));
						break;
					case BOOL:
						s.bools.put(k, SPDSettings.getBoolean(k, defaultBoolFor(k)));
						break;
					case STRING:
						String v = SPDSettings.getString(k, defaultStringFor(k));
						if (v != null) s.strings.put(k, v);
						break;
				}
			}
		}

		activeSnapshot = s;
	}

	private static float defaultFloatFor(String key) {
		return CustomizationDefaults.getFloatDefault(key);
	}

	private static int defaultIntFor(String key) {
		if (KEY_CUSTOM_TEXT_COLOR.equals(key)) return 0xFFFFFFFF;
		return CustomizationDefaults.getIntDefault(key);
	}

	private static boolean defaultBoolFor(String key) {
		return CustomizationDefaults.getBoolDefault(key);
	}

	private static String defaultStringFor(String key) {
		if (KEY_THEME.equals(key)) return "default";
		return CustomizationDefaults.getStringDefault(key);
	}

	public static void clearActive() {
		activeSnapshot = null;
	}

	// Save/load helpers used by Dungeon.saveGame/loadGame
	public static Bundle saveActiveToBundle() {
		return activeSnapshot == null ? null : activeSnapshot.toBundle();
	}

	public static void restoreActiveFromBundle(Bundle b) {
		activeSnapshot = Snapshot.fromBundle(b);
	}

	// =========================================================================
	// TYPE-SAFE SNAPSHOT-AWARE & CUSTOM-MODE-ISOLATED GETTERS
	// =========================================================================

	public static boolean hasActiveEnabledMods() {
		try {
			return com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry.getInstance().hasEnabledMods();
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static boolean rawModdedMode() {
		return GameSettings.getBoolean(SPDSettings.KEY_MODDED_MODE, false);
	}

	private static boolean rawRandomizerMode() {
		return GameSettings.getBoolean(SPDSettings.KEY_RANDOMIZER_MODE, false);
	}

	private static boolean rawCustomMode() {
		return GameSettings.getBoolean(SPDSettings.KEY_CUSTOM_MODE, false);
	}

	public static boolean isActiveCustomGameplay() {
		if (rawModdedMode() || rawRandomizerMode()) return false;
		if (!rawCustomMode() && activeSnapshot == null) return false;
		if (hasActiveEnabledMods()) return false;
		return true;
	}

	public static float getFloat(String key) {
		float def = CustomizationDefaults.getFloatDefault(key);
		if (!isActiveCustomGameplay()) return def;
		float val = SPDSettings.getFloat(key, def);
		if (Float.isNaN(val) || Float.isInfinite(val)) return def;
		return val;
	}

	public static float getFloat(String key, float min, float max) {
		float val = getFloat(key);
		return Math.max(min, Math.min(max, val));
	}

	public static int getInt(String key) {
		int def = CustomizationDefaults.getIntDefault(key);
		if (!isActiveCustomGameplay()) return def;
		return SPDSettings.getInt(key, def);
	}

	public static int getInt(String key, int min, int max) {
		int val = getInt(key);
		return Math.max(min, Math.min(max, val));
	}

	public static boolean getBool(String key) {
		boolean def = CustomizationDefaults.getBoolDefault(key);
		if (!isActiveCustomGameplay()) return def;
		return SPDSettings.getBoolean(key, def);
	}

	public static String getString(String key) {
		String def = CustomizationDefaults.getStringDefault(key);
		if (!isActiveCustomGameplay()) return def;
		return SPDSettings.getString(key, def);
	}

	// =========================================================================
	// LEGACY CORE HERO ACCESSORS
	// =========================================================================

	public static float heroAttackStrength() {
		if (!isActiveCustomGameplay()) return 1.0f;
		if (activeSnapshot != null) return activeSnapshot.attack;
		return SPDSettings.getFloat(SPDSettings.KEY_HERO_ATTACK_STRENGTH, 1.0f);
	}

	public static void heroAttackStrength(float value) {
		SPDSettings.put(SPDSettings.KEY_HERO_ATTACK_STRENGTH, value);
	}

	public static float heroHealthMultiplier() {
		if (!isActiveCustomGameplay()) return 1.0f;
		if (activeSnapshot != null) return activeSnapshot.health;
		return SPDSettings.getFloat(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, 1.0f);
	}

	public static void heroHealthMultiplier(float value) {
		SPDSettings.put(SPDSettings.KEY_HERO_HEALTH_MULTIPLIER, value);
	}

	public static float heroSpeedMultiplier() {
		if (!isActiveCustomGameplay()) return 1.0f;
		if (activeSnapshot != null) return activeSnapshot.speed;
		return SPDSettings.getFloat(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, 1.0f);
	}

	public static void heroSpeedMultiplier(float value) {
		SPDSettings.put(SPDSettings.KEY_HERO_SPEED_MULTIPLIER, value);
	}

	public static boolean heroInvulnerable() {
		if (!isActiveCustomGameplay()) return false;
		if (activeSnapshot != null) return activeSnapshot.invulnerable;
		return SPDSettings.getBoolean(SPDSettings.KEY_HERO_INVULNERABLE, false);
	}

	public static void heroInvulnerable(boolean value) {
		SPDSettings.put(SPDSettings.KEY_HERO_INVULNERABLE, value);
	}

	public static boolean heroInfiniteHunger() {
		if (!isActiveCustomGameplay()) return false;
		if (activeSnapshot != null) return activeSnapshot.infiniteHunger;
		return SPDSettings.getBoolean(SPDSettings.KEY_HERO_INFINITE_HUNGER, false);
	}

	public static void heroInfiniteHunger(boolean value) {
		SPDSettings.put(SPDSettings.KEY_HERO_INFINITE_HUNGER, value);
	}

	public static String theme() {
		if (rawModdedMode() || rawRandomizerMode()) return "default";
		if (activeSnapshot != null && !hasActiveEnabledMods()) {
			if (activeSnapshot.theme != null) return activeSnapshot.theme;
			String t = activeSnapshot.strings.get(KEY_THEME);
			if (t != null) return t;
		}
		return SPDSettings.theme();
	}

	// =========================================================================
	// SNAPSHOT OVERRIDE LOOKUPS (used by SPDSettings wrappers)
	// =========================================================================

	public static boolean hasActive() {
		return activeSnapshot != null && !rawModdedMode() && !rawRandomizerMode();
	}

	public static Boolean overrideBool(String key) {
		if (key == null || KEY_CUSTOM_MODE.equals(key) || SPDSettings.KEY_MODDED_MODE.equals(key) || SPDSettings.KEY_RANDOMIZER_MODE.equals(key)) return null;
		if (activeSnapshot == null || CustomizationKeys.isGlobalPreference(key) || rawModdedMode() || rawRandomizerMode()) return null;
		return activeSnapshot.bools.get(key);
	}

	public static Integer overrideInt(String key) {
		if (key == null || activeSnapshot == null || CustomizationKeys.isGlobalPreference(key) || rawModdedMode() || rawRandomizerMode()) return null;
		return activeSnapshot.ints.get(key);
	}

	public static Float overrideFloat(String key) {
		if (key == null || activeSnapshot == null || CustomizationKeys.isGlobalPreference(key) || rawModdedMode() || rawRandomizerMode()) return null;
		return activeSnapshot.floats.get(key);
	}

	public static String overrideString(String key) {
		if (key == null || activeSnapshot == null || CustomizationKeys.isGlobalPreference(key) || rawModdedMode() || rawRandomizerMode()) return null;
		if (SPDSettings.KEY_THEME.equals(key)) {
			if (activeSnapshot.theme != null) return activeSnapshot.theme;
			return activeSnapshot.strings.get(SPDSettings.KEY_THEME);
		}
		return activeSnapshot.strings.get(key);
	}

	public static void setActiveString(String key, String value) {
		if (activeSnapshot == null || CustomizationKeys.isGlobalPreference(key)) return;
		if (SPDSettings.KEY_THEME.equals(key)) {
			activeSnapshot.theme = value;
		}
		activeSnapshot.strings.put(key, value);
	}

	public static void setActiveInt(String key, int value) {
		if (activeSnapshot == null || CustomizationKeys.isGlobalPreference(key)) return;
		activeSnapshot.ints.put(key, value);
	}

	public static void setActiveFloat(String key, float value) {
		if (activeSnapshot == null || CustomizationKeys.isGlobalPreference(key)) return;
		activeSnapshot.floats.put(key, value);
	}

	public static void setActiveBool(String key, boolean value) {
		if (activeSnapshot == null || CustomizationKeys.isGlobalPreference(key)) return;
		activeSnapshot.bools.put(key, value);
	}

	public static void setActiveHeroAttack(float value) { if (activeSnapshot != null) activeSnapshot.attack = value; }
	public static void setActiveHeroHealth(float value) { if (activeSnapshot != null) activeSnapshot.health = value; }
	public static void setActiveHeroSpeed(float value) { if (activeSnapshot != null) activeSnapshot.speed = value; }
	public static void setActiveHeroInvulnerable(boolean value) { if (activeSnapshot != null) activeSnapshot.invulnerable = value; }
	public static void setActiveHeroInfiniteHunger(boolean value) { if (activeSnapshot != null) activeSnapshot.infiniteHunger = value; }

	// =========================================================================
	// HUB & UI HELPERS: MODIFIED COUNTS & RESETS
	// =========================================================================

	public static boolean isModified(String key) {
		CustomizationDefaults.ValueType type = CustomizationDefaults.getType(key);
		if (type == null) return false;
		switch (type) {
			case FLOAT: {
				float def = CustomizationDefaults.getFloatDefault(key);
				float cur = SPDSettings.getFloat(key, def);
				return Math.abs(cur - def) > 0.005f;
			}
			case INT: {
				int def = CustomizationDefaults.getIntDefault(key);
				int cur = SPDSettings.getInt(key, def);
				return cur != def;
			}
			case BOOL: {
				boolean def = CustomizationDefaults.getBoolDefault(key);
				boolean cur = SPDSettings.getBoolean(key, def);
				return cur != def;
			}
			case STRING: {
				String def = CustomizationDefaults.getStringDefault(key);
				String cur = SPDSettings.getString(key, def);
				if (def == null) return cur != null;
				return !def.equals(cur);
			}
			default:
				return false;
		}
	}

	public static int countModifiedInCategory(String category) {
		String[] keys = CustomizationKeys.keysForCategory(category);
		int count = 0;
		for (String k : keys) {
			if (isModified(k)) count++;
		}
		return count;
	}

	public static int countAllModified() {
		return countModifiedInCategory(CustomizationKeys.CAT_CHARACTERS)
				+ countModifiedInCategory(CustomizationKeys.CAT_ITEMS)
				+ countModifiedInCategory(CustomizationKeys.CAT_MECHANICS)
				+ countModifiedInCategory(CustomizationKeys.CAT_VISUALS)
				+ countModifiedInCategory(CustomizationKeys.CAT_AUDIO)
				+ countModifiedInCategory(CustomizationKeys.CAT_PERFORMANCE);
	}

	public static void resetKey(String key) {
		CustomizationDefaults.ValueType type = CustomizationDefaults.getType(key);
		if (type == null) return;
		switch (type) {
			case FLOAT:
				SPDSettings.put(key, CustomizationDefaults.getFloatDefault(key));
				break;
			case INT:
				if (KEY_CUSTOM_TEXT_COLOR.equals(key)) {
					SPDSettings.customTextColor(0xFFFFFFFF);
				} else {
					SPDSettings.put(key, CustomizationDefaults.getIntDefault(key));
				}
				break;
			case BOOL:
				if (KEY_INVERT_COLORS.equals(key)) {
					SPDSettings.invertColors(false);
				} else {
					SPDSettings.put(key, CustomizationDefaults.getBoolDefault(key));
				}
				break;
			case STRING:
				if (KEY_THEME.equals(key)) {
					try {
						com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.setTheme("default");
					} catch (Throwable ignored) {
						SPDSettings.theme("default");
					}
				} else {
					SPDSettings.put(key, CustomizationDefaults.getStringDefault(key));
				}
				break;
		}
	}

	public static void resetCategory(String category) {
		String[] keys = CustomizationKeys.keysForCategory(category);
		for (String k : keys) {
			resetKey(k);
		}
		if (CustomizationKeys.CAT_CHARACTERS.equalsIgnoreCase(category) && Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
	}

	public static void resetAllToDefaults() {
		resetCategory(CustomizationKeys.CAT_CHARACTERS);
		resetCategory(CustomizationKeys.CAT_ITEMS);
		resetCategory(CustomizationKeys.CAT_MECHANICS);
		resetCategory(CustomizationKeys.CAT_VISUALS);
		resetCategory(CustomizationKeys.CAT_AUDIO);
		resetCategory(CustomizationKeys.CAT_PERFORMANCE);
	}

	// =========================================================================
	// STARTING BONUS ITEMS HOOK (called from HeroClass.initHero / initCommon)
	// =========================================================================

	public static void applyStartingBonusItems(Hero hero) {
		if (hero == null || !isActiveCustomGameplay()) return;

		// 1. All Bags
		if (getBool(CustomizationKeys.START_ALL_BAGS)) {
			if (hero.belongings.getItem(ScrollHolder.class) == null) {
				new ScrollHolder().collect(hero.belongings.backpack);
				Dungeon.LimitedDrops.SCROLL_HOLDER.drop();
			}
			if (hero.belongings.getItem(PotionBandolier.class) == null) {
				new PotionBandolier().collect(hero.belongings.backpack);
				Dungeon.LimitedDrops.POTION_BANDOLIER.drop();
			}
			if (hero.belongings.getItem(MagicalHolster.class) == null) {
				new MagicalHolster().collect(hero.belongings.backpack);
				Dungeon.LimitedDrops.MAGICAL_HOLSTER.drop();
			}
		}

		// 2. Bonus Starting Scrolls of Upgrade
		int bonusUpgrades = getInt(CustomizationKeys.START_BONUS_UPGRADES, 0, 10);
		if (bonusUpgrades > 0) {
			ScrollOfUpgrade sou = new ScrollOfUpgrade();
			sou.quantity(bonusUpgrades);
			sou.identify().collect(hero.belongings.backpack);
		}

		// 3. Bonus Starting Potions of Healing
		int bonusHealing = getInt(CustomizationKeys.START_BONUS_HEALING, 0, 10);
		if (bonusHealing > 0) {
			PotionOfHealing poh = new PotionOfHealing();
			poh.quantity(bonusHealing);
			poh.identify().collect(hero.belongings.backpack);
		}

		// 4. Auto-identify starting inventory if enabled
		boolean autoIdAll = getBool(CustomizationKeys.AUTO_IDENTIFY);
		boolean autoIdCons = getBool(CustomizationKeys.AUTO_IDENTIFY_CONSUMABLES);
		if (autoIdAll || autoIdCons) {
			for (Item item : hero.belongings) {
				if (item == null) continue;
				if (autoIdAll || (autoIdCons && (item instanceof Potion || item instanceof Scroll || item instanceof Runestone))) {
					item.identify(false);
				}
			}
		}
	}
}