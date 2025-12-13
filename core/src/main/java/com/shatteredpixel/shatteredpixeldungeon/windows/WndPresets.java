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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.utils.Callback;

/**
 * Window showing pre-configured custom run templates.
 * Provides quick access to popular challenge configurations.
 */
public class WndPresets extends Window {

	private static final int WIDTH = 120;
	private static final int HEIGHT = 160;
	private static final int PRESET_HEIGHT = 52;

	private Callback onPresetSelected;

	public WndPresets(Callback onPresetSelected) {
		super();

		this.onPresetSelected = onPresetSelected;

		resize(WIDTH, HEIGHT);

		float pos = 2;

		// === TITLE ===
		RenderedTextBlock title = PixelScene.renderTextBlock("PRESET CHALLENGES", 10);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + 4;

		RenderedTextBlock subtitle = PixelScene.renderTextBlock(
				"Quick-start configurations for popular challenge modes", 7);
		subtitle.hardlight(0xCCCCCC);
		subtitle.maxWidth(WIDTH - 8);
		subtitle.setPos((WIDTH - subtitle.width()) / 2, pos);
		add(subtitle);
		pos = subtitle.bottom() + 6;

		// === PRESETS ===
		pos = addPreset(
				"Glass Cannon",
				"High damage, low health\nRisk and reward in perfect balance",
				"GLASS_CANNON",
				0xFF4444,
				Icons.TARGET,
				pos);

		pos = addPreset(
				"Horde Mode",
				"Face overwhelming numbers\nCan you survive the swarm?",
				"HORDE_MODE",
				0xFF8800,
				Icons.CHALLENGE_COLOR,
				pos);

		pos = addPreset(
				"Speedrun",
				"Beat the dungeon in limited turns\nEvery second counts!",
				"SPEEDRUN",
				0x00AAFF,
				Icons.TALENT,
				pos);

		pos = addPreset(
				"Hardcore",
				"No second chances, brutal difficulty\nOnly for the truly skilled",
				"HARDCORE",
				0xFF0000,
				Icons.SKULL,
				pos);

		pos = addPreset(
				"Chaos Mode",
				"Unpredictable randomness\nExpect the unexpected!",
				"CHAOS",
				0xFF00FF,
				Icons.PREFS,
				pos);

		pos += 4;

		// === CUSTOM BUTTON ===
		int btnHeight = AccessibilityConstants.getButtonHeight();
		RedButton btnCustom = new RedButton("Create Custom Configuration") {
			@Override
			protected void onClick() {
				hide();
				if (onPresetSelected != null) {
					CustomRunConfig customConfig = new CustomRunConfig();
					customConfig.isCustomRun = true;
					ShatteredPixelDungeon.scene().add(
							new WndCustomRunConfig(customConfig, () -> {
								if (onPresetSelected != null) {
									onPresetSelected.call();
								}
							}));
				}
			}
		};
		btnCustom.setRect(0, pos, WIDTH, btnHeight);
		add(btnCustom);
		pos = btnCustom.bottom() + 2;
		RedButton btnClose = new RedButton("Cancel") {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnClose.setRect(0, pos, WIDTH, btnHeight);
		add(btnClose);
	}

	private float addPreset(String name, String description, String presetId, int color, Icons iconType, float pos) {
		// Background
		ColorBlock bg = new ColorBlock(WIDTH - 4, PRESET_HEIGHT, 0xFF1A1A1A);
		bg.x = 2;
		bg.y = pos;
		add(bg);

		// Icon
		Image icon = Icons.get(iconType);
		icon.hardlight(color);
		icon.x = 6;
		icon.y = pos + 4;
		add(icon);

		// Name
		RenderedTextBlock nameText = PixelScene.renderTextBlock(name, 9);
		nameText.hardlight(color);
		nameText.setPos(icon.x + icon.width() + 4, pos + 2);
		add(nameText);

		// Description
		RenderedTextBlock descText = PixelScene.renderTextBlock(description, 6);
		descText.hardlight(0xCCCCCC);
		descText.maxWidth(WIDTH - 16);
		descText.setPos(6, nameText.bottom() + 2);
		add(descText);

		// Multiplier preview
		CustomRunConfig previewConfig = CustomRunConfig.createPreset(presetId);
		float multiplier = CustomRunScoring.getScoreMultiplier(previewConfig);
		String multText = String.format("Difficulty: %.2fx", multiplier);
		RenderedTextBlock multLabel = PixelScene.renderTextBlock(multText, 6);
		if (multiplier >= 2.0f) {
			multLabel.hardlight(0xFFD700);
		} else if (multiplier >= 1.5f) {
			multLabel.hardlight(0xC0C0C0);
		} else {
			multLabel.hardlight(0xFFFFFF);
		}
		multLabel.setPos(6, pos + PRESET_HEIGHT - 14);
		add(multLabel);

		// Load button
		int loadBtnHeight = Math.min(AccessibilityConstants.getButtonHeight(), 18); // Cap at 18px to fit in preset row
		RedButton btnLoad = new RedButton("Load", 7) {
			@Override
			protected void onClick() {
				CustomRunConfig config = CustomRunConfig.createPreset(presetId);
				config.isCustomRun = true;

				hide();

				// Show modifications window with loaded preset
				ShatteredPixelDungeon.scene().add(
						new WndCustomRunConfig(config, () -> {
							if (onPresetSelected != null) {
								onPresetSelected.call();
							}
						}));
			}
		};
		btnLoad.setRect(WIDTH - 42, pos + PRESET_HEIGHT - loadBtnHeight - 2, 36, loadBtnHeight);
		add(btnLoad);

		return pos + PRESET_HEIGHT + 2;
	}
}
