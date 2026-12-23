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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPerformance;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

import java.util.ArrayList;

/**
 * Custom Mode Home Hub scene.
 * Provides navigation to Customizations, Modifications, Randomizations, Achievements,
 * Support, and launching/resuming Custom Mode runs (save slots 101-105).
 */
public class CustomizerScene extends PixelScene {

	@Override
	public void create() {
		super.create();

		int enabledModCount = 0;
		try {
			enabledModCount = com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry.getInstance().getEnabledModCount();
		} catch (Throwable ignored) {
		}
		final boolean modsActive = enabledModCount > 0;

		if (modsActive) {
			SPDSettings.moddedMode(true);
		} else {
			if (!SPDSettings.customMode()) {
				SPDSettings.customMode(true);
			}
			SPDSettings.randomizerMode(false);
		}
		WndPerformance.applyRuntimePerformanceSettings();

		Camera cam = Camera.main != null ? Camera.main : uiCamera;
		int w = cam.width;
		int h = cam.height;

		RectF insets = getCommonInsets();
		float safeX = insets.left;
		float safeY = insets.top;
		float safeW = w - insets.left - insets.right;
		float safeH = h - insets.top - insets.bottom;
		boolean portrait = safeW < 220;

		// Background splash art
		String bgPath = portrait ? "splashes/customtitle.png" : "splashes/custom.png";
		try {
			Image bg = new Image(bgPath);
			bg.scale.set(Math.max(w / bg.width, h / bg.height));
			bg.x = (w - bg.width * bg.scale.x) / 2f;
			bg.y = portrait ? safeY : (h - bg.height * bg.scale.y) / 2f;
			add(bg);
		} catch (Exception e) {
			ColorBlock fallback = new ColorBlock(w, h, 0xFF181828);
			add(fallback);
		}

		// Compute live summary status text
		int modifiedCount = Customizations.countAllModified();
		DifficultyPreset detectedPreset = DifficultyPreset.detectCurrentPreset();
		String statusStr;
		int statusColor;
		if (modsActive) {
			String modLabel = enabledModCount == 1 ? "1 Mod Active" : (enabledModCount + " Mods Active");
			int issueCount = 0;
			try {
				com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver.ConflictReport report =
						com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry.getInstance()
								.getConflictResolver()
								.detectConflicts(com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry.getInstance().getEnabledMods());
				if (report != null) {
					issueCount = report.getAllIssues().size();
				}
			} catch (Throwable ignored) {
			}
			statusStr = modLabel + "  |  Customizations Locked"
					+ (issueCount > 0 ? ("  |  " + issueCount + (issueCount == 1 ? " conflict" : " conflicts")) : "")
					+ "\nRandomizer uses own saves & gameplay (mods off)";
			statusColor = issueCount > 0 ? 0xFFFF8844 : 0xFF66DDFF;
		} else {
			statusStr = modifiedCount == 0
					? "Custom Mode  |  Default Settings"
					: ("Preset: " + detectedPreset.label + "  |  " + modifiedCount
							+ (modifiedCount == 1 ? " tweak active" : " tweaks active"));
			statusColor = modifiedCount > 0 ? Window.TITLE_COLOR : 0xCCCCCC;
		}

		int btnTextSize = portrait ? 7 : 8;

		StyledButton btnSettings = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR,
				modsActive ? "Customizations (Locked)" : "Customizations",
				btnTextSize) {
			@Override
			protected void onClick() {
				if (modsActive) {
					ShatteredPixelDungeon.scene().addToFront(new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
							Icons.get(Icons.WARNING),
							"Customizations Deactivated",
							"Disabled while mods are active — disable all mods in Modifications to edit or play Customizations.",
							"Open Modifications",
							"Cancel") {
						@Override
						protected void onSelect(int index) {
							if (index == 0) {
								ShatteredPixelDungeon.switchNoFade(ModificationsScene.class);
							}
						}
					});
					return;
				}
				ShatteredPixelDungeon.switchNoFade(CustomizationScene.class);
			}
		};
		btnSettings.icon(Icons.get(modsActive ? Icons.WARNING : Icons.PREFS));
		if (modsActive) {
			btnSettings.alpha(0.6f);
			btnSettings.textColor(0xAAAAAA);
		}

		String modsBtnLabel = modsActive ? ("Modifications (" + enabledModCount + ")") : "Modifications";
		StyledButton btnMods = new StyledButton(Chrome.Type.GREY_BUTTON_TR, modsBtnLabel, btnTextSize) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(ModificationsScene.class);
			}
		};
		btnMods.icon(Icons.get(Icons.CHANGES));
		if (modsActive) {
			btnMods.textColor(0x66DDFF);
		}

		StyledButton btnRandomizations = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR,
				modsActive ? "Randomizer (Own Saves)" : "Randomizations",
				btnTextSize) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(RandomizerScene.class);
			}
		};
		btnRandomizations.icon(Icons.get(Icons.SHUFFLE));
		btnRandomizations.textColor(0xFFBB77FF);

		StyledButton btnAchievements = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Achievements", btnTextSize) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(AchievementsScene.class);
			}
		};
		btnAchievements.icon(Icons.get(Icons.BADGES));

		StyledButton btnEnter = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR,
				modsActive ? "Enter Modded Dungeon" : "Enter Custom Dungeon",
				btnTextSize) {
			@Override
			protected void onClick() {
				if (modsActive) {
					enterModdedDungeon();
				} else {
					enterCustomDungeon();
				}
			}
		};
		btnEnter.icon(Icons.get(Icons.ENTER));
		btnEnter.textColor(modsActive ? 0x66DDFF : Window.TITLE_COLOR);

		StyledButton btnExit = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR,
				modsActive ? "Return to Title" : "Exit Custom Mode",
				btnTextSize) {
			@Override
			protected void onClick() {
				exitCustomMode();
			}
		};
		btnExit.icon(Icons.get(Icons.EXIT));

		StyledButton btnDonate = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Donate", btnTextSize) {
			@Override
			protected void onClick() {
				try {
					Game.platform.openURI("https://paypal.me/custompd2");
				} catch (Exception e) {
					GLog.i("Please visit: paypal.me/custompd2");
				}
			}
		};
		btnDonate.icon(Icons.get(Icons.GOLD));

		StyledButton btnSupport = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Support", btnTextSize) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(SupportScene.class);
			}
		};
		btnSupport.icon(Icons.get(Icons.INFO));

		// Status pill elements
		RenderedTextBlock statusLabel = renderTextBlock(statusStr, 6);
		statusLabel.hardlight(statusColor);

		if (portrait) {
			// Anchor from bottom up within safe insets so top splash stays clear and zero buttons overlap
			float btnAreaW = Math.min(safeW - 6f, 184f);
			float left = safeX + (safeW - btnAreaW) / 2f;
			float halfW = (btnAreaW - 2f) / 2f;
			int btnH = 18;
			int enterH = 20;
			int gap = 3;

			float yDonate = safeY + safeH - btnH - 2;
			btnDonate.setRect(left, yDonate, halfW, btnH);
			btnSupport.setRect(btnDonate.right() + 2, yDonate, btnAreaW - halfW - 2, btnH);

			float yExit = yDonate - gap - btnH;
			btnExit.setRect(left, yExit, btnAreaW, btnH);

			float yEnter = yExit - gap - enterH;
			btnEnter.setRect(left, yEnter, btnAreaW, enterH);

			float yRow2 = yEnter - (gap + 4) - btnH;
			btnRandomizations.setRect(left, yRow2, halfW, btnH);
			btnAchievements.setRect(btnRandomizations.right() + 2, yRow2, btnAreaW - halfW - 2, btnH);

			float yRow1 = yRow2 - gap - btnH;
			btnSettings.setRect(left, yRow1, halfW, btnH);
			btnMods.setRect(btnSettings.right() + 2, yRow1, btnAreaW - halfW - 2, btnH);

			// Status summary pill above the menu grid
			statusLabel.maxWidth((int) (btnAreaW - 6));
			float pillH = statusLabel.height() + 4;
			float pillY = Math.max(safeY + 2, yRow1 - pillH - 4);
			ColorBlock pillBg = new ColorBlock(btnAreaW, pillH, 0x99000000);
			pillBg.x = left;
			pillBg.y = pillY;
			add(pillBg);

			statusLabel.setPos(left + (btnAreaW - statusLabel.width()) / 2f, pillY + 2);
			align(statusLabel);
			add(statusLabel);
		} else {
			// Responsive landscape/desktop layout: guaranteed zero overlap from 220px to 1920px+
			int btnH = 20;
			int gap = 4;

			// Top navigation row (3 evenly scaled buttons)
			float topMaxW = Math.min(safeW - 16f, 360f);
			float topBtnW = (topMaxW - gap * 2f) / 3f;
			float topStartX = safeX + (safeW - topMaxW) / 2f;
			float topY = safeY + 8f;

			btnSettings.setRect(topStartX, topY, topBtnW, btnH);
			btnMods.setRect(btnSettings.right() + gap, topY, topBtnW, btnH);
			btnRandomizations.setRect(btnMods.right() + gap, topY, topBtnW, btnH);

			// Bottom region: Left (Achievements), Center (Enter/Exit + Status), Right (Donate/Support)
			float sideW = Math.max(54f, Math.min(82f, safeW * 0.22f));
			float centerW = Math.min(200f, Math.max(96f, safeW - sideW * 2f - 20f));
			float centerX = safeX + (safeW - centerW) / 2f;
			float bottomY = safeY + safeH - 6f;

			btnExit.setRect(centerX, bottomY - btnH, centerW, btnH);
			btnEnter.setRect(centerX, btnExit.top() - gap - btnH, centerW, btnH);

			btnAchievements.setRect(safeX + 6f, bottomY - btnH, sideW, btnH);

			float rightX = safeX + safeW - sideW - 6f;
			btnSupport.setRect(rightX, bottomY - btnH, sideW, btnH);
			btnDonate.setRect(rightX, btnSupport.top() - gap - btnH, sideW, btnH);

			// Status summary pill centered just above Enter Custom/Modded Dungeon
			float pillW = Math.min(Math.max(centerW, statusLabel.width() + 12f), safeW - 20f);
			statusLabel.maxWidth((int) (pillW - 8f));
			float pillH = statusLabel.height() + 4f;
			float pillX = safeX + (safeW - pillW) / 2f;
			float pillY = btnEnter.top() - pillH - 4f;
			ColorBlock pillBg = new ColorBlock(pillW, pillH, 0x99000000);
			pillBg.x = pillX;
			pillBg.y = pillY;
			add(pillBg);

			statusLabel.setPos(pillX + (pillW - statusLabel.width()) / 2f, pillY + 2f);
			align(statusLabel);
			add(statusLabel);
		}

		add(btnSettings);
		add(btnMods);
		add(btnRandomizations);
		add(btnAchievements);
		add(btnEnter);
		add(btnExit);
		add(btnDonate);
		add(btnSupport);

		fadeIn();
	}

	private void enterCustomDungeon() {
		SPDSettings.customMode(true);
		GamesInProgress.clearCache();

		ArrayList<GamesInProgress.Info> customGames = GamesInProgress.checkRange(
				GamesInProgress.CUSTOM_SLOT_START, GamesInProgress.CUSTOM_SLOT_END);
		if (customGames.isEmpty()) {
			GamesInProgress.selectedClass = null;
			GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
			ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
		} else {
			ShatteredPixelDungeon.switchNoFade(StartScene.class);
		}
	}

	private void enterModdedDungeon() {
		SPDSettings.moddedMode(true);
		GamesInProgress.clearCache();

		ArrayList<GamesInProgress.Info> moddedGames = GamesInProgress.checkRange(
				GamesInProgress.MODDED_SLOT_START, GamesInProgress.MODDED_SLOT_END);
		if (moddedGames.isEmpty()) {
			GamesInProgress.selectedClass = null;
			GamesInProgress.curSlot = GamesInProgress.MODDED_SLOT_START;
			ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
		} else {
			ShatteredPixelDungeon.switchNoFade(StartScene.class);
		}
	}

	private void exitCustomMode() {
		SPDSettings.clearAllModes();
		GamesInProgress.clearCache();
		WndPerformance.applyRuntimePerformanceSettings();
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}

	@Override
	protected void onBackPressed() {
		exitCustomMode();
	}
}
