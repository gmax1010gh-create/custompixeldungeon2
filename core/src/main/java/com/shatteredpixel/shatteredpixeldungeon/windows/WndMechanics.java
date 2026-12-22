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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.CustomizationDefaults;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Mechanics & Challenges window built on WndCustomizationBase.
 * Uses canonical CustomizationKeys constants everywhere, safe showModal() popups,
 * and exposes only 100% wired gameplay mechanics across 3 tabs:
 * Combat & Survival, QoL & HUD, and Challenges.
 */
public class WndMechanics extends WndCustomizationBase {

	private static final String[] CRIT_OPTIONS = {
			"Disabled", "Vanilla", "Enhanced (15% / 1.5x)", "Brutal (25% / 2.0x)"
	};
	private static final String[] XP_CURVE_OPTIONS = {
			"Linear (Fast)", "Normal", "Steep (Slow)", "Exponential"
	};
	private static final String[] RESURRECT_OPTIONS = {
			"Disabled", "Normal (Ankh)", "Guaranteed (Free)", "Limited (3x)"
	};
	private static final String[] DEATH_PENALTY_OPTIONS = {
			"None", "Lose Equipment", "Lose Gold (25%)", "Lose XP (25%)"
	};
	private static final String[] REGEN_OPTIONS = {
			"Normal", "Fast (2x)", "Slow (0.5x)", "Combat Only", "Out of Combat", "Disabled"
	};
	private static final String[] HUNGER_EFFECT_OPTIONS = {
			"Normal", "Weakness Only", "Double Damage", "Instant Death"
	};
	private static final String[] FOOD_RESTORE_OPTIONS = {
			"Hunger Only", "Hunger + 15% HP", "Hunger + HP + Buff"
	};
	private static final String[] AUTO_PICKUP_OPTIONS = {
			"Disabled", "Gold Only", "Consumables", "All Items"
	};
	private static final String[] HEALTH_BAR_OPTIONS = {
			"Vanilla", "After Hit", "Always", "Numeric (HP/Max)"
	};
	private static final String[] TIME_TRIAL_OPTIONS = {
			"Disabled", "1 Hour", "2 Hours", "4 Hours", "8 Hours"
	};
	private static final String[] TURN_LIMIT_OPTIONS = {
			"Disabled", "1000 Turns", "2500 Turns", "5000 Turns", "10000 Turns"
	};
	private static final String[] NO_ITEMS_OPTIONS = {
			"Disabled", "No Consumables", "No Gear", "Nothing (Keys OK)"
	};

	public WndMechanics() {
		super("MECHANICS", Icons.CHALLENGE_COLOR);

		addTab("Combat", this::buildCombatTab);
		addTab("QoL & HUD", this::buildQoLTab);
		addTab("Challenges", this::buildChallengesTab);

		initUI();
	}

	@Override
	protected String getCategoryId() {
		return CustomizationKeys.CAT_MECHANICS;
	}

	@Override
	protected void onResetDefaults() {
		Customizations.resetCategory(CustomizationKeys.CAT_MECHANICS);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(false);
		}
		rebuildContent();
		updateModifiedBadge();
	}

	private float buildCombatTab(Component content, float width) {
		float y = 2f;

		// Combat Rules
		y = addSectionHeader(content, y, Icons.TARGET, "Combat Rules");
		y = addToggleRow(content, y, "Allow Friendly Fire",
				CustomizationKeys.MECH_FRIENDLY_FIRE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_FRIENDLY_FIRE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_FRIENDLY_FIRE, v));

		y = addDropdownRow(content, y, "Critical Hit System",
				CustomizationKeys.MECH_CRIT_SYSTEM,
				CRIT_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_CRIT_SYSTEM),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_CRIT_SYSTEM, v));

		y = addMultiplierSliderRow(content, y, "Stealth Attack Multiplier",
				CustomizationKeys.MECH_STEALTH_MULTIPLIER,
				0.5f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.MECH_STEALTH_MULTIPLIER),
				v -> SPDSettings.put(CustomizationKeys.MECH_STEALTH_MULTIPLIER, v));

		y = addFloatSliderRow(content, y, "Knockback Strength",
				CustomizationKeys.MECH_KNOCKBACK_STRENGTH,
				0.0f, 3.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.MECH_KNOCKBACK_STRENGTH),
				"0.0x", "3.0x",
				v -> String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_KNOCKBACK_STRENGTH, v));

		// Progression
		y = addSectionHeader(content, y, Icons.TALENT, "Progression");
		y = addDropdownRow(content, y, "Experience Curve",
				CustomizationKeys.MECH_XP_CURVE,
				XP_CURVE_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_XP_CURVE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_XP_CURVE, v));

		y = addIntSliderRow(content, y, "Talent Point Bonus",
				CustomizationKeys.MECH_TALENT_BONUS,
				-5, 10, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_TALENT_BONUS),
				"-5", "+10", v -> (v > 0 ? "+" : "") + v, null,
				v -> SPDSettings.put(CustomizationKeys.MECH_TALENT_BONUS, v));

		y = addIntSliderRow(content, y, "Strength Potion Cap",
				CustomizationKeys.MECH_STRENGTH_CAP,
				10, 50, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_STRENGTH_CAP),
				"10", "50", String::valueOf, null,
				v -> SPDSettings.put(CustomizationKeys.MECH_STRENGTH_CAP, v));

		// Death & Resurrection
		y = addSectionHeader(content, y, Icons.SKULL, "Death & Resurrection");
		y = addDropdownRow(content, y, "Resurrection Mode",
				CustomizationKeys.MECH_RESURRECTION_MODE,
				RESURRECT_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_RESURRECTION_MODE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_RESURRECTION_MODE, v));

		y = addToggleRow(content, y, "Resurrect with Full HP",
				CustomizationKeys.MECH_FULL_HP_RESURRECT,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_FULL_HP_RESURRECT),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_FULL_HP_RESURRECT, v));

		y = addDropdownRow(content, y, "Death / Revive Penalty",
				CustomizationKeys.MECH_DEATH_PENALTY,
				DEATH_PENALTY_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_DEATH_PENALTY),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_DEATH_PENALTY, v));

		// Hunger & Regeneration
		y = addSectionHeader(content, y, Icons.WELL_HEALTH, "Hunger & Regeneration");
		y = addDropdownRow(content, y, "Regeneration System",
				CustomizationKeys.MECH_REGEN_SYSTEM,
				REGEN_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_REGEN_SYSTEM),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_REGEN_SYSTEM, v));

		y = addFloatSliderRow(content, y, "Hunger Rate Multiplier",
				CustomizationKeys.HUNGER_RATE_MULTIPLIER,
				0.0f, 3.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HUNGER_RATE_MULTIPLIER),
				"0.0x", "3.0x",
				v -> v <= 0.01f ? "Off" : String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, v));

		y = addDropdownRow(content, y, "Hunger Effects (Starving)",
				CustomizationKeys.MECH_HUNGER_EFFECT,
				HUNGER_EFFECT_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_HUNGER_EFFECT),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_HUNGER_EFFECT, v));

		y = addDropdownRow(content, y, "Food Restoration",
				CustomizationKeys.MECH_FOOD_RESTORATION,
				FOOD_RESTORE_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_FOOD_RESTORATION),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_FOOD_RESTORATION, v));

		return y;
	}

	private float buildQoLTab(Component content, float width) {
		float y = 2f;

		// Automation
		y = addSectionHeader(content, y, Icons.BACKPACK, "Automation");
		y = addDropdownRow(content, y, "Auto-Pickup",
				CustomizationKeys.MECH_AUTO_PICKUP,
				AUTO_PICKUP_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_AUTO_PICKUP),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_AUTO_PICKUP, v));

		y = addToggleRow(content, y, "Auto-Equip Better Gear",
				CustomizationKeys.MECH_AUTO_EQUIP,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_AUTO_EQUIP),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_AUTO_EQUIP, v));

		y = addToggleRow(content, y, "Auto-Drink Waterskin",
				CustomizationKeys.MECH_AUTO_DEW,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_AUTO_DEW),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_AUTO_DEW, v));

		y = addToggleRow(content, y, "Quick-Slot Auto-Refill",
				CustomizationKeys.MECH_QUICKSLOT_REFILL,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_QUICKSLOT_REFILL),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_QUICKSLOT_REFILL, v));

		// Interface & Feedback
		y = addSectionHeader(content, y, Icons.DISPLAY, "Interface & Timing");
		y = addDropdownRow(content, y, "Enemy Health Bars",
				CustomizationKeys.MECH_ENEMY_HEALTH_BARS,
				HEALTH_BAR_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_ENEMY_HEALTH_BARS),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, v));

		y = addToggleRow(content, y, "Danger Indicators",
				CustomizationKeys.MECH_DANGER_INDICATORS,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_DANGER_INDICATORS),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_DANGER_INDICATORS, v));

		y = addToggleRow(content, y, "Trap Path-Finding Warning",
				CustomizationKeys.MECH_PATHFIND_WARNING,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_PATHFIND_WARNING),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_PATHFIND_WARNING, v));

		y = addToggleRow(content, y, "Turn Timer Display",
				CustomizationKeys.MECH_TURN_TIMER_DISPLAY,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_TURN_TIMER_DISPLAY),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_TURN_TIMER_DISPLAY, v));

		y = addFloatSliderRow(content, y, "Animation Speed",
				CustomizationKeys.MECH_ANIMATION_SPEED,
				0.5f, 3.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.MECH_ANIMATION_SPEED),
				"0.5x", "3.0x",
				v -> String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_ANIMATION_SPEED, v));

		// Dungeon & Vault Rules (v4.0.4)
		y = addSectionHeader(content, y, Icons.DEPTH, "Dungeon & Vault Rules (v4.0.4)");
		y = addToggleRow(content, y, "Traps Always Visible",
				CustomizationKeys.TRAPS_ALWAYS_VISIBLE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.TRAPS_ALWAYS_VISIBLE),
				null, v -> SPDSettings.put(CustomizationKeys.TRAPS_ALWAYS_VISIBLE, v));

		y = addFloatSliderRow(content, y, "Vault Stealth Difficulty",
				CustomizationKeys.VAULT_STEALTH_DIFFICULTY,
				0.5f, 2.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.VAULT_STEALTH_DIFFICULTY),
				"0.5x", "2.0x",
				v -> String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.VAULT_STEALTH_DIFFICULTY, v));

		return y;
	}

	private float buildChallengesTab(Component content, float width) {
		float y = 2f;

		// Quick Mechanics Presets
		y = addSectionHeader(content, y, Icons.PREFS, "Quick Mechanics Presets");
		String[] presetLabels = { "Casual QoL", "Speedrun", "Ironman", "Masochist" };
		y = addButtonGrid(content, y, presetLabels, -1, 4, 2, idx -> {
			applyMechanicsPreset(idx);
			if (Dungeon.hero != null) {
				Dungeon.hero.updateHT(false);
			}
			refreshAll();
			checkAndWarnCombinations();
		});

		// Challenge Variants
		y = addSectionHeader(content, y, Icons.CHALLENGE_COLOR, "Challenge Variants");
		y = addToggleRow(content, y, "Ironman Mode",
				CustomizationKeys.MECH_IRONMAN_MODE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_IRONMAN_MODE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_IRONMAN_MODE, v));

		y = addToggleRow(content, y, "No-Save Mode",
				CustomizationKeys.MECH_NO_SAVE_MODE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_NO_SAVE_MODE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_NO_SAVE_MODE, v));

		y = addDropdownRow(content, y, "Time Trial",
				CustomizationKeys.MECH_TIME_TRIAL,
				TIME_TRIAL_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_TIME_TRIAL),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_TIME_TRIAL, v));

		y = addDropdownRow(content, y, "Turn Limit",
				CustomizationKeys.MECH_TURN_LIMIT,
				TURN_LIMIT_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_TURN_LIMIT),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_TURN_LIMIT, v));

		y = addToggleRow(content, y, "Pacifist Challenge",
				CustomizationKeys.MECH_PACIFIST_CHALLENGE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_PACIFIST_CHALLENGE),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_PACIFIST_CHALLENGE, v));

		y = addToggleRow(content, y, "No Upgrades Challenge",
				CustomizationKeys.MECH_NO_UPGRADES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_NO_UPGRADES),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_NO_UPGRADES, v));

		y = addToggleRow(content, y, "One HP Challenge",
				CustomizationKeys.MECH_ONE_HP,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_ONE_HP),
				null, v -> {
					SPDSettings.put(CustomizationKeys.MECH_ONE_HP, v);
					if (Dungeon.hero != null) {
						Dungeon.hero.updateHT(false);
					}
				});

		y = addDropdownRow(content, y, "No Items Challenge",
				CustomizationKeys.MECH_NO_ITEMS,
				NO_ITEMS_OPTIONS,
				CustomizationDefaults.getIntDefault(CustomizationKeys.MECH_NO_ITEMS),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_NO_ITEMS, v));

		y = addToggleRow(content, y, "Permablind Challenge",
				CustomizationKeys.MECH_PERMABLIND,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.MECH_PERMABLIND),
				null, v -> SPDSettings.put(CustomizationKeys.MECH_PERMABLIND, v));

		return y;
	}

	private void applyMechanicsPreset(int index) {
		// Always reset mechanics first so prior preset flags never leak across presets
		Customizations.resetCategory(CustomizationKeys.CAT_MECHANICS);

		switch (index) {
			case 0: // Casual QoL
				SPDSettings.put(CustomizationKeys.MECH_AUTO_PICKUP, 2); // Consumables
				SPDSettings.put(CustomizationKeys.MECH_AUTO_EQUIP, true);
				SPDSettings.put(CustomizationKeys.MECH_AUTO_DEW, true);
				SPDSettings.put(CustomizationKeys.MECH_QUICKSLOT_REFILL, true);
				SPDSettings.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, 2); // Always
				SPDSettings.put(CustomizationKeys.MECH_DANGER_INDICATORS, true);
				SPDSettings.put(CustomizationKeys.MECH_PATHFIND_WARNING, true);
				SPDSettings.put(CustomizationKeys.MECH_FOOD_RESTORATION, 1); // Hunger + 15% HP
				SPDSettings.put(CustomizationKeys.MECH_REGEN_SYSTEM, 1); // Fast
				SPDSettings.put(CustomizationKeys.MECH_FULL_HP_RESURRECT, true);
				SPDSettings.put(CustomizationKeys.MECH_XP_CURVE, 0); // Linear (fast)
				SPDSettings.put(CustomizationKeys.TRAPS_ALWAYS_VISIBLE, true);
				break;

			case 1: // Speedrun
				SPDSettings.put(CustomizationKeys.MECH_TURN_TIMER_DISPLAY, true);
				SPDSettings.put(CustomizationKeys.MECH_TIME_TRIAL, 2); // 2 Hours
				SPDSettings.put(CustomizationKeys.MECH_TURN_LIMIT, 2); // 2500 Turns
				SPDSettings.put(CustomizationKeys.MECH_ANIMATION_SPEED, 2.0f);
				SPDSettings.put(CustomizationKeys.MECH_AUTO_PICKUP, 1); // Gold Only
				SPDSettings.put(CustomizationKeys.MECH_QUICKSLOT_REFILL, true);
				SPDSettings.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, 3); // Numeric
				SPDSettings.put(CustomizationKeys.MECH_PATHFIND_WARNING, true);
				break;

			case 2: // Ironman
				SPDSettings.put(CustomizationKeys.MECH_IRONMAN_MODE, true);
				SPDSettings.put(CustomizationKeys.MECH_RESURRECTION_MODE, 0); // Disabled
				SPDSettings.put(CustomizationKeys.MECH_DEATH_PENALTY, 1); // Lose Equipment
				SPDSettings.put(CustomizationKeys.MECH_HUNGER_EFFECT, 2); // Double Damage
				SPDSettings.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.3f);
				SPDSettings.put(CustomizationKeys.MECH_CRIT_SYSTEM, 2); // Enhanced
				SPDSettings.put(CustomizationKeys.MECH_REGEN_SYSTEM, 2); // Slow
				SPDSettings.put(CustomizationKeys.MECH_ENEMY_HEALTH_BARS, 1); // After Hit
				break;

			case 3: // Masochist
				SPDSettings.put(CustomizationKeys.MECH_IRONMAN_MODE, true);
				SPDSettings.put(CustomizationKeys.MECH_NO_SAVE_MODE, true);
				SPDSettings.put(CustomizationKeys.MECH_ONE_HP, true);
				SPDSettings.put(CustomizationKeys.MECH_PERMABLIND, true);
				SPDSettings.put(CustomizationKeys.MECH_NO_UPGRADES, true);
				SPDSettings.put(CustomizationKeys.MECH_NO_ITEMS, 2); // No Gear
				SPDSettings.put(CustomizationKeys.MECH_RESURRECTION_MODE, 0); // Disabled
				SPDSettings.put(CustomizationKeys.MECH_REGEN_SYSTEM, 5); // Disabled
				SPDSettings.put(CustomizationKeys.MECH_HUNGER_EFFECT, 3); // Instant Death
				SPDSettings.put(CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.5f);
				SPDSettings.put(CustomizationKeys.MECH_FRIENDLY_FIRE, true);
				SPDSettings.put(CustomizationKeys.MECH_CRIT_SYSTEM, 3); // Brutal
				SPDSettings.put(CustomizationKeys.MECH_XP_CURVE, 3); // Exponential
				SPDSettings.put(CustomizationKeys.MECH_KNOCKBACK_STRENGTH, 2.0f);
				SPDSettings.put(CustomizationKeys.VAULT_STEALTH_DIFFICULTY, 1.5f);
				break;
		}
	}

	private void checkAndWarnCombinations() {
		boolean pacifist = SPDSettings.getBoolean(CustomizationKeys.MECH_PACIFIST_CHALLENGE, false);
		boolean oneHp = SPDSettings.getBoolean(CustomizationKeys.MECH_ONE_HP, false);
		boolean permablind = SPDSettings.getBoolean(CustomizationKeys.MECH_PERMABLIND, false);
		int noItems = SPDSettings.getInt(CustomizationKeys.MECH_NO_ITEMS, 0);
		int resMode = SPDSettings.getInt(CustomizationKeys.MECH_RESURRECTION_MODE, 1);
		int hungerEffect = SPDSettings.getInt(CustomizationKeys.MECH_HUNGER_EFFECT, 0);
		boolean fullHpRes = SPDSettings.getBoolean(CustomizationKeys.MECH_FULL_HP_RESURRECT, false);
		int deathPenalty = SPDSettings.getInt(CustomizationKeys.MECH_DEATH_PENALTY, 0);
		int turnLimit = SPDSettings.getInt(CustomizationKeys.MECH_TURN_LIMIT, 0);

		StringBuilder warnings = new StringBuilder();
		if (oneHp && permablind && noItems >= 2) {
			warnings.append("- Extreme Difficulty: 1 HP + Permablind + restricted items leaves very little margin for error.\n");
		}
		if (resMode == 2 && fullHpRes && deathPenalty == 0) {
			warnings.append("- Note: Guaranteed Resurrection + Full HP + No Penalty makes the hero effectively immortal.\n");
		}
		if (oneHp && hungerEffect >= 2) {
			warnings.append("- Note: Starvation damage is instantly fatal with 1 Max HP.\n");
		}
		if (pacifist && turnLimit > 0 && turnLimit <= 2) {
			warnings.append("- Note: Pacifist Challenge with a short Turn Limit is extremely difficult.\n");
		}

		if (warnings.length() > 0) {
			showModal(new WndTitledMessage(
					Icons.get(Icons.WARNING),
					"Preset Notes",
					warnings.toString().trim()
			));
		}
	}
}
