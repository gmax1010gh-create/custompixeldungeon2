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
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Character customization window built on WndCustomizationBase.
 * Covers all 35 canonical Character settings across 3 tabs:
 * Hero, Allies, and Enemies & Bosses.
 */
public class WndCharacters extends WndCustomizationBase {

	public WndCharacters() {
		super("CHARACTERS", Icons.DEPTH);

		addTab("Hero", this::buildHeroTab);
		addTab("Allies", this::buildAlliesTab);
		addTab("Enemies", this::buildEnemiesTab);

		initUI();
	}

	@Override
	protected String getCategoryId() {
		return CustomizationKeys.CAT_CHARACTERS;
	}

	@Override
	protected void onResetDefaults() {
		Customizations.resetCategory(CustomizationKeys.CAT_CHARACTERS);
		if (Dungeon.hero != null) {
			Dungeon.hero.updateHT(true);
		}
		rebuildContent();
		updateModifiedBadge();
	}

	private float buildHeroTab(Component content, float width) {
		float y = 2f;

		// Difficulty Preset quick strip
		y = addSectionHeader(content, y, Icons.CHALLENGE_COLOR, "Difficulty Presets");
		DifficultyPreset[] presets = DifficultyPreset.difficultyPresets();
		DifficultyPreset current = DifficultyPreset.detectCurrentPreset();
		String[] labels = new String[presets.length];
		int activeIdx = -1;
		for (int i = 0; i < presets.length; i++) {
			labels[i] = presets[i].label;
			if (presets[i] == current) {
				activeIdx = i;
			}
		}
		y = addButtonGrid(content, y, labels, activeIdx, 5, 3, idx -> {
			DifficultyPreset chosen = presets[idx];
			if (chosen == DifficultyPreset.CUSTOM) {
				showModal(new WndTitledMessage(
						Icons.get(Icons.INFO),
						"Custom Preset",
						"Your settings differ from the built-in difficulty presets.\n\n"
								+ "Use the Presets button in the Customization Hub to browse all 8 curated presets, "
								+ "save custom slots, or import/export share codes."
				));
			} else {
				chosen.apply();
				rebuildContent();
				updateModifiedBadge();
			}
		});
		y = addInfoBanner(content, y,
				"Active: " + current.label + " — " + current.description,
				current.getAccentColor());

		// Hero Combat & Movement
		y = addSectionHeader(content, y, Icons.TARGET, "Hero Combat & Movement");
		y = addMultiplierSliderRow(content, y, "Attack Strength",
				CustomizationKeys.HERO_ATTACK_STRENGTH,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_ATTACK_STRENGTH),
				v -> Customizations.heroAttackStrength(v));

		y = addMultiplierSliderRow(content, y, "Health Multiplier",
				CustomizationKeys.HERO_HEALTH_MULTIPLIER,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_HEALTH_MULTIPLIER),
				v -> {
					Customizations.heroHealthMultiplier(v);
					if (Dungeon.hero != null) {
						Dungeon.hero.updateHT(true);
					}
				});

		y = addMultiplierSliderRow(content, y, "Speed Multiplier",
				CustomizationKeys.HERO_SPEED_MULTIPLIER,
				0.1f, 3.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_SPEED_MULTIPLIER),
				v -> Customizations.heroSpeedMultiplier(v));

		y = addMultiplierSliderRow(content, y, "Accuracy Multiplier",
				CustomizationKeys.HERO_ACCURACY,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_ACCURACY),
				v -> SPDSettings.put(CustomizationKeys.HERO_ACCURACY, v));

		y = addMultiplierSliderRow(content, y, "Evasion Multiplier",
				CustomizationKeys.HERO_EVASION,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_EVASION),
				v -> SPDSettings.put(CustomizationKeys.HERO_EVASION, v));

		y = addMultiplierSliderRow(content, y, "Defense (DR) Multiplier",
				CustomizationKeys.HERO_DEFENSE_MULTIPLIER,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_DEFENSE_MULTIPLIER),
				v -> SPDSettings.put(CustomizationKeys.HERO_DEFENSE_MULTIPLIER, v));

		// Starting Stats & Vision
		y = addSectionHeader(content, y, Icons.ENTER, "Starting Stats & Vision");
		y = addIntSliderRow(content, y, "Starting Level",
				CustomizationKeys.HERO_STARTING_LEVEL,
				1, 30, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_STARTING_LEVEL),
				"1", "30", v -> "Lv " + v, null,
				v -> SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, v));

		y = addIntSliderRow(content, y, "Starting Strength",
				CustomizationKeys.HERO_STARTING_STRENGTH,
				1, 30, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_STARTING_STRENGTH),
				"1", "30", v -> v + " STR", null,
				v -> SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, v));

		y = addMultiplierSliderRow(content, y, "EXP Gain Multiplier",
				CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER),
				v -> SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, v));

		y = addIntSliderRow(content, y, "Vision Range",
				CustomizationKeys.HERO_VISION,
				1, 20, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_VISION),
				"1", "20", v -> v + (v == 1 ? " tile" : " tiles"), null,
				v -> SPDSettings.put(CustomizationKeys.HERO_VISION, v));

		y = addIntSliderRow(content, y, "Starting Gold",
				CustomizationKeys.HERO_GOLD,
				0, 5000, 100, CustomizationDefaults.getIntDefault(CustomizationKeys.HERO_GOLD),
				"0g", "5000g", v -> v + "g", null,
				v -> SPDSettings.put(CustomizationKeys.HERO_GOLD, v));

		// Immunities & Cheats
		y = addSectionHeader(content, y, Icons.BUFFS, "Abilities & Immunities");
		y = addToggleRow(content, y, "Invulnerable",
				CustomizationKeys.HERO_INVULNERABLE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_INVULNERABLE),
				null, v -> Customizations.heroInvulnerable(v));

		y = addToggleRow(content, y, "No Hunger",
				CustomizationKeys.HERO_INFINITE_HUNGER,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_INFINITE_HUNGER),
				null, v -> Customizations.heroInfiniteHunger(v));

		y = addToggleRow(content, y, "No Fall Damage",
				CustomizationKeys.HERO_NO_FALL_DAMAGE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_NO_FALL_DAMAGE),
				null, v -> SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, v));

		y = addToggleRow(content, y, "See All (Map & Enemies)",
				CustomizationKeys.HERO_SEE_ALL,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_SEE_ALL),
				null, v -> SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, v));

		y = addToggleRow(content, y, "No Trap Damage",
				CustomizationKeys.HERO_NO_TRAP_DAMAGE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.HERO_NO_TRAP_DAMAGE),
				null, v -> SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, v));

		return y;
	}

	private float buildAlliesTab(Component content, float width) {
		float y = 2f;

		y = addInfoBanner(content, y,
				"Controls stats and survivability for summoned allies (Ghost, Prismatic Image, Corrupted mobs, Wards).",
				0xAACCFF);

		y = addSectionHeader(content, y, Icons.TALENT, "Ally Stats");
		y = addMultiplierSliderRow(content, y, "Ally Health Multiplier",
				CustomizationKeys.ALLY_HEALTH,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_HEALTH),
				v -> SPDSettings.put(CustomizationKeys.ALLY_HEALTH, v));

		y = addMultiplierSliderRow(content, y, "Ally Damage Multiplier",
				CustomizationKeys.ALLY_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_DAMAGE),
				v -> SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, v));

		y = addMultiplierSliderRow(content, y, "Ally Speed Multiplier",
				CustomizationKeys.ALLY_SPEED,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ALLY_SPEED),
				v -> SPDSettings.put(CustomizationKeys.ALLY_SPEED, v));

		y = addIntSliderRow(content, y, "Max Allies",
				CustomizationKeys.MAX_ALLIES,
				1, 20, 1, CustomizationDefaults.getIntDefault(CustomizationKeys.MAX_ALLIES),
				"1", "20", String::valueOf, null,
				v -> SPDSettings.put(CustomizationKeys.MAX_ALLIES, v));

		y = addSectionHeader(content, y, Icons.BUFFS, "Ally Traits");
		y = addToggleRow(content, y, "Invulnerable Allies",
				CustomizationKeys.ALLY_INVULNERABLE,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.ALLY_INVULNERABLE),
				null, v -> SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, v));

		y = addToggleRow(content, y, "Fast Ally Regeneration",
				CustomizationKeys.ALLY_FAST_REGEN,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.ALLY_FAST_REGEN),
				null, v -> SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, v));

		return y;
	}

	private float buildEnemiesTab(Component content, float width) {
		float y = 2f;

		y = addSectionHeader(content, y, Icons.SKULL, "Enemy Combat");
		y = addMultiplierSliderRow(content, y, "Enemy Health Multiplier",
				CustomizationKeys.ENEMY_HEALTH,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_HEALTH),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, v));

		y = addMultiplierSliderRow(content, y, "Enemy Damage Multiplier",
				CustomizationKeys.ENEMY_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_DAMAGE),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, v));

		y = addMultiplierSliderRow(content, y, "Enemy Magic Damage",
				CustomizationKeys.ENEMY_MAGIC_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_MAGIC_DAMAGE),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_MAGIC_DAMAGE, v));

		y = addMultiplierSliderRow(content, y, "Enemy Speed Multiplier",
				CustomizationKeys.ENEMY_SPEED,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_SPEED),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_SPEED, v));

		y = addMultiplierSliderRow(content, y, "Enemy Accuracy",
				CustomizationKeys.ENEMY_ACCURACY,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_ACCURACY),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, v));

		y = addMultiplierSliderRow(content, y, "Enemy Evasion",
				CustomizationKeys.ENEMY_EVASION_MULTIPLIER,
				0.1f, 5.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_EVASION_MULTIPLIER),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_EVASION_MULTIPLIER, v));

		y = addSectionHeader(content, y, Icons.DEPTH, "Spawning & Champions");
		y = addFloatSliderRow(content, y, "Spawn Rate Multiplier",
				CustomizationKeys.ENEMY_SPAWN_RATE,
				0.0f, 5.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_SPAWN_RATE),
				"0.0x", "5.0x",
				v -> v <= 0.01f ? "Off" : String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, v));

		y = addMultiplierSliderRow(content, y, "Enemy Drop Rate",
				CustomizationKeys.ENEMY_DROP_RATE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.ENEMY_DROP_RATE),
				v -> SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, v));

		y = addFloatSliderRow(content, y, "Champion Frequency",
				CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER,
				0.0f, 5.0f, 0.1f, CustomizationDefaults.getFloatDefault(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER),
				"0.0x", "5.0x",
				v -> v <= 0.01f ? "Off" : String.format(Locale.ROOT, "%.1fx", v),
				null, v -> SPDSettings.put(CustomizationKeys.CHAMPION_FREQUENCY_MULTIPLIER, v));

		y = addSectionHeader(content, y, Icons.WARNING, "Bosses");
		y = addMultiplierSliderRow(content, y, "Boss Health Multiplier",
				CustomizationKeys.BOSS_HEALTH,
				0.1f, 20.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.BOSS_HEALTH),
				v -> SPDSettings.put(CustomizationKeys.BOSS_HEALTH, v));

		y = addMultiplierSliderRow(content, y, "Boss Damage Multiplier",
				CustomizationKeys.BOSS_DAMAGE,
				0.1f, 10.0f, CustomizationDefaults.getFloatDefault(CustomizationKeys.BOSS_DAMAGE),
				v -> SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, v));

		y = addSectionHeader(content, y, Icons.INFO, "Enemy Behavior");
		y = addToggleRow(content, y, "Disable Enemies",
				CustomizationKeys.DISABLE_ENEMIES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.DISABLE_ENEMIES),
				null, v -> SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, v));

		y = addToggleRow(content, y, "Passive Enemies",
				CustomizationKeys.PASSIVE_ENEMIES,
				CustomizationDefaults.getBoolDefault(CustomizationKeys.PASSIVE_ENEMIES),
				null, v -> SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, v));

		return y;
	}
}
