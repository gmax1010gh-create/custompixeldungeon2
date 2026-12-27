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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central state and pure scaling math for the free Endless Mode mod.
 *
 * Strictly mod-isolated: {@link #isActive()} ALWAYS returns {@code false} on
 * Normal (slots 1-6), Custom (slots 101-105), Randomizer (slots 201-205),
 * and Modded runs that do not have Endless Mode enabled via either
 * {@code spd.setEndlessMode(true, ...)} or enabled mod ID {@code "endlessmode"}
 * in {@link ModRegistry}.
 */
public final class EndlessModeHelper {

	public static final String ENDLESS_MOD_ID = "endlessmode";

	/** Neutral stone visual stage index (matches Prison neutral masonry spritesheet row). */
	public static final int NEUTRAL_REGION_INDEX = 1;

	/** Safe memory/generation caps so Android never OOMs or hangs even at depth 100+. */
	public static final int MIN_STANDARD_ROOMS = 6;
	public static final int MAX_STANDARD_ROOMS = 18;
	public static final int MAX_STANDARD_ROOMS_LARGE = 20;
	public static final int MIN_SPECIAL_ROOMS = 2;
	public static final int MAX_SPECIAL_ROOMS = 6;
	public static final int MAX_SECRET_ROOMS = 4;
	public static final int MAX_MOB_LIMIT = 28;
	public static final int MAX_TRAPS = 20;

	/** Upper bound for single-level XP requirement to avoid int overflow past extreme levels. */
	public static final int MAX_EXP_REQUIREMENT = Integer.MAX_VALUE / 4;

	/** Upper bound for enemy multiplier to prevent Infinity/NaN at extreme depths/levels. */
	public static final float MAX_SCALE_MULTIPLIER = 10_000f;

	/** Per-mod Endless Mode configuration registered via LuaGameAPI. */
	public static final class Config {
		public final boolean enabled;
		public final boolean noFloorTheme;
		public final boolean noLevelCap;
		public final boolean noBosses;
		public final boolean scalingFloors;
		public final boolean scalingEnemies;

		public Config(boolean enabled, boolean noFloorTheme, boolean noLevelCap,
					  boolean noBosses, boolean scalingFloors, boolean scalingEnemies) {
			this.enabled = enabled;
			this.noFloorTheme = noFloorTheme;
			this.noLevelCap = noLevelCap;
			this.noBosses = noBosses;
			this.scalingFloors = scalingFloors;
			this.scalingEnemies = scalingEnemies;
		}

		public static Config allEnabled() {
			return new Config(true, true, true, true, true, true);
		}

		public static Config disabled() {
			return new Config(false, false, false, false, false, false);
		}
	}

	private static final Map<String, Config> MOD_CONFIGS = new ConcurrentHashMap<>();

	/** Used strictly by headless unit tests to simulate modded vs non-modded run contexts. */
	private static volatile Boolean testModdedContextOverride = null;

	private EndlessModeHelper() {}

	// ==================== STATE MANAGEMENT ====================

	public static void setModEnabled(String modId, boolean enabled) {
		setModEnabled(modId, enabled, true, true, true, true, true);
	}

	public static void setModEnabled(String modId, boolean enabled,
									 boolean noFloorTheme, boolean noLevelCap,
									 boolean noBosses, boolean scalingFloors,
									 boolean scalingEnemies) {
		if (modId == null || modId.trim().isEmpty()) {
			return;
		}
		String key = modId.trim();
		if (enabled) {
			MOD_CONFIGS.put(key, new Config(true, noFloorTheme, noLevelCap, noBosses, scalingFloors, scalingEnemies));
		} else {
			MOD_CONFIGS.put(key, Config.disabled());
		}
	}

	public static void clearForMod(String modId) {
		if (modId == null) return;
		MOD_CONFIGS.remove(modId.trim());
	}

	public static void clearAll() {
		MOD_CONFIGS.clear();
	}

	public static void setTestModdedContextOverride(Boolean modded) {
		testModdedContextOverride = modded;
	}

	public static void resetForTests() {
		MOD_CONFIGS.clear();
		testModdedContextOverride = null;
	}

	// ==================== ISOLATION & FEATURE FLAGS ====================

	private static boolean isModdedRunContext() {
		Boolean override = testModdedContextOverride;
		if (override != null) {
			return override;
		}
		try {
			return Dungeon.moddedRun
					|| GamesInProgress.isModdedSlot(GamesInProgress.curSlot)
					|| SPDSettings.moddedMode();
		} catch (Throwable ignored) {
			return false;
		}
	}

	private static Config getEffectiveConfig() {
		if (!isModdedRunContext()) {
			return null;
		}

		boolean anyEnabled = false;
		boolean noFloorTheme = false;
		boolean noLevelCap = false;
		boolean noBosses = false;
		boolean scalingFloors = false;
		boolean scalingEnemies = false;

		for (Config cfg : MOD_CONFIGS.values()) {
			if (cfg != null && cfg.enabled) {
				anyEnabled = true;
				noFloorTheme |= cfg.noFloorTheme;
				noLevelCap |= cfg.noLevelCap;
				noBosses |= cfg.noBosses;
				scalingFloors |= cfg.scalingFloors;
				scalingEnemies |= cfg.scalingEnemies;
			}
		}

		if (anyEnabled) {
			return new Config(true, noFloorTheme, noLevelCap, noBosses, scalingFloors, scalingEnemies);
		}

		// Fallback auto-detection: enabled "endlessmode" mod in ModRegistry (unless explicitly disabled by Lua)
		Config explicitEndless = MOD_CONFIGS.get(ENDLESS_MOD_ID);
		if (explicitEndless != null && !explicitEndless.enabled) {
			return null;
		}
		if (isEndlessModEnabledInRegistry()) {
			return Config.allEnabled();
		}
		return null;
	}

	private static boolean isEndlessModEnabledInRegistry() {
		try {
			ModRegistry registry = ModRegistry.getInstance();
			if (registry == null) return false;
			Mod mod = registry.getModById(ENDLESS_MOD_ID);
			return mod != null && mod.enabled;
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static boolean isActive() {
		return getEffectiveConfig() != null;
	}

	public static boolean isNoFloorTheme() {
		Config cfg = getEffectiveConfig();
		return cfg != null && cfg.noFloorTheme;
	}

	public static boolean isNoLevelCap() {
		Config cfg = getEffectiveConfig();
		return cfg != null && cfg.noLevelCap;
	}

	public static boolean isNoBosses() {
		Config cfg = getEffectiveConfig();
		return cfg != null && cfg.noBosses;
	}

	public static boolean isScalingFloors() {
		Config cfg = getEffectiveConfig();
		return cfg != null && cfg.scalingFloors;
	}

	public static boolean isScalingEnemies() {
		Config cfg = getEffectiveConfig();
		return cfg != null && cfg.scalingEnemies;
	}

	// ==================== FLOOR & LEVEL SCALING ====================

	public static int getEndlessStandardRooms(int depth) {
		int d = Math.max(1, depth);
		int count = MIN_STANDARD_ROOMS + (d - 1) / 4;
		return Math.min(MAX_STANDARD_ROOMS, count);
	}

	public static int getEndlessSpecialRooms(int depth) {
		int d = Math.max(1, depth);
		int count = MIN_SPECIAL_ROOMS + (d - 1) / 10;
		return Math.min(MAX_SPECIAL_ROOMS, count);
	}

	public static int getEndlessSecretRooms(int depth) {
		int d = Math.max(1, depth);
		if (d <= 1) return 0;
		return Math.min(MAX_SECRET_ROOMS, 1 + (d - 1) / 12);
	}

	public static int getEndlessMobLimit(int depth) {
		int d = Math.max(1, depth);
		return Math.min(MAX_MOB_LIMIT, 6 + (d - 1) / 3);
	}

	public static int getEndlessMaxTraps(int depth) {
		int d = Math.max(1, depth);
		return Math.min(MAX_TRAPS, 4 + d / 3);
	}

	/**
	 * Safely clamps a depth-derived region index (0..4) for vanilla tables/textures
	 * when depth exceeds 25. Returns {@link #NEUTRAL_REGION_INDEX} when no-floor-theme is active.
	 */
	public static int safeRegionIndex(int depth) {
		if (isNoFloorTheme()) {
			return NEUTRAL_REGION_INDEX;
		}
		int region = (Math.max(1, depth) - 1) / 5;
		return Math.max(0, Math.min(4, region));
	}

	/**
	 * Safely clamps a {@code depth / 5} index (0..4) for vanilla tables/textures.
	 * Returns {@link #NEUTRAL_REGION_INDEX} when no-floor-theme is active.
	 */
	public static int safeFloorSetIndex(int depth) {
		if (isNoFloorTheme()) {
			return NEUTRAL_REGION_INDEX;
		}
		return Math.max(0, Math.min(4, Math.max(0, depth) / 5));
	}

	// ==================== HERO ENDLESS XP CURVE ====================

	/**
	 * Finite, strictly increasing XP requirement for leveling up in Endless Mode.
	 * Matches vanilla up to level 30 ({@code 5 + lvl * 5}) and continues smoothly beyond 30.
	 */
	public static int endlessMaxExp(int lvl) {
		int l = Math.max(1, lvl);
		if (l <= 30) {
			return 5 + l * 5;
		}
		long over = l - 30L;
		long req = 155L + over * 10L + (over * over) / 4L;
		if (req < 165L) req = 165L;
		if (req > MAX_EXP_REQUIREMENT) req = MAX_EXP_REQUIREMENT;
		return (int) req;
	}

	// ==================== ENEMY SCALING (FLOOR + HERO LEVEL) ====================

	public static float floorScale(int depth) {
		int d = Math.max(1, depth);
		float s = 1.0f + (d - 1) * 0.08f + (float) Math.pow(d - 1, 1.25) * 0.015f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float heroLevelScale(int heroLvl) {
		int l = Math.max(1, heroLvl);
		float s = 1.0f + (l - 1) * 0.035f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	/** Combined continuous enemy scaling factor driven by BOTH floor depth and hero level. */
	public static float combinedScale(int depth, int heroLvl) {
		return clampFinite(floorScale(depth) * heroLevelScale(heroLvl), 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float enemyHpScale(int depth, int heroLvl) {
		return combinedScale(depth, heroLvl);
	}

	public static float enemyDamageScale(int depth, int heroLvl) {
		float combined = combinedScale(depth, heroLvl);
		float s = 1.0f + (combined - 1.0f) * 0.45f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float enemyAccuracyScale(int depth, int heroLvl) {
		int d = Math.max(1, depth);
		int l = Math.max(1, heroLvl);
		float s = 1.0f + (d - 1) * 0.035f + (l - 1) * 0.025f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float enemyEvasionScale(int depth, int heroLvl) {
		int d = Math.max(1, depth);
		int l = Math.max(1, heroLvl);
		float s = 1.0f + (d - 1) * 0.030f + (l - 1) * 0.020f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float enemyDefenseScale(int depth, int heroLvl) {
		int d = Math.max(1, depth);
		int l = Math.max(1, heroLvl);
		float s = 1.0f + (d - 1) * 0.045f + (l - 1) * 0.025f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	public static float enemyExpScale(int depth, int heroLvl) {
		int d = Math.max(1, depth);
		int l = Math.max(1, heroLvl);
		float s = 1.0f + (d - 1) * 0.08f + (l - 1) * 0.03f;
		return clampFinite(s, 1.0f, MAX_SCALE_MULTIPLIER);
	}

	/**
	 * Applies Endless Mode scaling to an enemy {@link Mob} once (guarded by {@code mob.endlessScaled}
	 * so save/load never double-scales).
	 */
	public static void applyScalingToMob(Mob mob, int depth, int heroLvl) {
		if (mob == null || mob.endlessScaled) {
			return;
		}
		if (mob.alignment != Mob.Alignment.ENEMY || mob.properties().contains(Mob.Property.OBJECT)) {
			return;
		}

		float hpMult = enemyHpScale(depth, heroLvl);
		float dmgMult = enemyDamageScale(depth, heroLvl);
		float accMult = enemyAccuracyScale(depth, heroLvl);
		float evaMult = enemyEvasionScale(depth, heroLvl);
		float defMult = enemyDefenseScale(depth, heroLvl);
		float expMult = enemyExpScale(depth, heroLvl);

		float hpPercent = mob.HT > 0 ? mob.HP / (float) mob.HT : 1f;
		long scaledHT = Math.round((double) mob.HT * hpMult);
		mob.HT = (int) Math.max(1L, Math.min(Integer.MAX_VALUE / 4, scaledHT));
		mob.HP = Math.max(1, Math.min(mob.HT, Math.round(mob.HT * hpPercent)));

		if (mob.EXP > 0) {
			long scaledExp = Math.round((double) mob.EXP * expMult);
			mob.EXP = (int) Math.max(1L, Math.min(MAX_EXP_REQUIREMENT, scaledExp));
		}

		if (isNoLevelCap() && mob.maxLvl > 0) {
			mob.maxLvl = Integer.MAX_VALUE / 2;
		}

		mob.endlessStatScale = hpMult;
		mob.endlessDmgScale = dmgMult;
		mob.endlessAccScale = accMult;
		mob.endlessEvaScale = evaMult;
		mob.endlessDefScale = defMult;
		mob.endlessScaled = true;
	}

	public static float getCurrentCombinedScale() {
		if (!isActive() || !isScalingEnemies()) {
			return 1.0f;
		}
		int depth = Math.max(1, Dungeon.depth);
		int heroLvl = Dungeon.hero != null ? Math.max(1, Dungeon.hero.lvl) : 1;
		return combinedScale(depth, heroLvl);
	}

	public static float getCurrentFloorScale() {
		if (!isActive() || !isScalingEnemies()) {
			return 1.0f;
		}
		return floorScale(Math.max(1, Dungeon.depth));
	}

	public static float getCurrentLevelScale() {
		if (!isActive() || !isScalingEnemies()) {
			return 1.0f;
		}
		int heroLvl = Dungeon.hero != null ? Math.max(1, Dungeon.hero.lvl) : 1;
		return heroLevelScale(heroLvl);
	}

	private static float clampFinite(float v, float min, float max) {
		if (Float.isNaN(v) || Float.isInfinite(v)) {
			return v == Float.NEGATIVE_INFINITY ? min : max;
		}
		return Math.max(min, Math.min(max, v));
	}
}
