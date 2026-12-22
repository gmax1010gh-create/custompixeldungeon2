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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.Locale;

/**
 * Responsive CustomRunConfig preview & apply modal built on WndCustomizationBase.
 * Fixes the legacy GameScene.show() no-op bug and properly assigns Dungeon.customRunConfig.
 */
public class WndCustomRunConfig extends WndCustomizationBase {

	private final CustomRunConfig config;
	private final Callback onApply;

	public WndCustomRunConfig(CustomRunConfig config, Callback onApply) {
		super("RUN CONFIG", Icons.PREFS);
		this.config = config != null ? config : new CustomRunConfig();
		this.onApply = onApply;

		initUI();
	}

	@Override
	protected boolean requiresCustomMode() {
		return false;
	}

	@Override
	protected boolean showResetButton() {
		return true;
	}

	@Override
	protected String getResetButtonLabel() {
		return "Defaults";
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 260;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 220;
	}

	@Override
	protected int getModifiedCount() {
		return config.isCustomRun ? 1 : 0;
	}

	@Override
	protected void onResetDefaults() {
		resetConfig();
		rebuildContent();
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		float y = 4f;

		y = addSectionHeader(content, y, Icons.INFO, "CURRENT MODIFIERS");
		StringBuilder summary = new StringBuilder();
		summary.append("Combat: ")
				.append(String.format(Locale.US, "%.1fx HP, %.1fx Dmg",
						config.combat.enemyHealthMultiplier, config.combat.enemyDamageMultiplier))
				.append('\n');
		summary.append("Resources: ")
				.append(String.format(Locale.US, "%.1fx Drops, %.1fx Gold",
						config.resources.itemDropRateMultiplier, config.resources.goldDropMultiplier))
				.append('\n');
		summary.append("Hero: ")
				.append(String.format(Locale.US, "%.1fx HP, %.1fx Dmg",
						config.hero.healthMultiplier, config.hero.damageMultiplier));
		if (config.meta.chaosMode) {
			summary.append("\nCHAOS MODE ACTIVE (Intensity ").append(config.meta.chaosIntensity).append(')');
		}
		y = addInfoBanner(content, y, summary.toString(), 0xDDDDDD);

		y = addSectionHeader(content, y + 4f, Icons.CHANGES, "ACTIONS");
		y = addButtonRow(content, y, "Randomize Modifiers", () -> {
			randomizeConfig();
			rebuildContent();
		});
		y = addButtonRow(content, y, "Apply & Activate Config", 0x88FF88, () -> {
			config.isCustomRun = true;
			Dungeon.customRunConfig = config;
			hide();
			if (onApply != null) {
				onApply.call();
			}
		});

		return y + 6f;
	}

	private void randomizeConfig() {
		config.isCustomRun = true;
		config.combat.enemyHealthMultiplier = randomFloat(0.5f, 2.0f);
		config.combat.enemyDamageMultiplier = randomFloat(0.5f, 2.0f);
		config.combat.spawnRateMultiplier = randomFloat(0.5f, 2.0f);
		config.resources.itemDropRateMultiplier = randomFloat(0.5f, 2.0f);
		config.resources.goldDropMultiplier = randomFloat(0.5f, 2.0f);
		config.hero.healthMultiplier = randomFloat(0.5f, 1.5f);
		config.hero.damageMultiplier = randomFloat(0.5f, 1.5f);
		config.meta.chaosMode = Random.Int(2) == 0;
	}

	private void resetConfig() {
		CustomRunConfig fresh = new CustomRunConfig();
		config.isCustomRun = false;
		config.combat = fresh.combat;
		config.resources = fresh.resources;
		config.environment = fresh.environment;
		config.hero = fresh.hero;
		config.items = fresh.items;
		config.meta = fresh.meta;
		config.randomization = fresh.randomization;
	}

	private float randomFloat(float min, float max) {
		return Math.round((min + Random.Float() * (max - min)) * 10f) / 10f;
	}
}
