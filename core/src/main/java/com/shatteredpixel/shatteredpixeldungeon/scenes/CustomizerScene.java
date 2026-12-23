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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.ui.CustomTitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChangelog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPerformance;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.GameMath;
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

		Music.INSTANCE.playTracks(
				new String[] { Assets.Music.THEME_1, Assets.Music.THEME_2 },
				new float[] { 1, 1 },
				false);

		uiCamera.visible = false;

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

		// Authentic animated SPD dungeon tunnel backdrop with atmospheric wash & embers
		add(new CustomTitleBackground(w, h, modsActive));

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

		// Load live achievement completion count for the active mode
		String achLabel = "Achievements";
		try {
			AchievementUnlock.load();
			int unlocked = AchievementUnlock.getUnlockedCount();
			int total = AchievementUnlock.getTotalCount();
			if (total > 0) {
				achLabel = "Achievements (" + unlocked + "/" + total + ")";
			}
		} catch (Throwable ignored) {
		}

		int btnTextSize = portrait ? 7 : 8;
		int achTextSize = portrait ? 6 : (safeW < 340 ? 7 : btnTextSize);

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

		StyledButton btnAchievements = new StyledButton(Chrome.Type.GREY_BUTTON_TR, achLabel, achTextSize) {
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

		StyledButton btnDonate = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Donate", portrait ? 6 : btnTextSize) {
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

		StyledButton btnSupport = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Support", portrait ? 6 : btnTextSize) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(SupportScene.class);
			}
		};
		btnSupport.icon(Icons.get(Icons.INFO));

		StyledButton btnChangelog = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR,
				portrait ? "Changes" : "Changelog",
				portrait ? 6 : btnTextSize) {
			@Override
			protected void onClick() {
				SPDSettings.lastSeenChangelog(Game.versionCode);
				WndCustomizationBase.showModal(new WndChangelog());
			}
		};
		btnChangelog.icon(Icons.get(Icons.NEWS));
		btnChangelog.textColor(0xFF88FFAA);

		// Status pill elements
		RenderedTextBlock statusLabel = renderTextBlock(statusStr, 6);
		statusLabel.hardlight(statusColor);

		float bandTop;
		float bandBottom;
		ColorBlock pillBg;

		if (portrait) {
			// Anchor from bottom up within safe insets so top emblem stays clear and zero buttons overlap
			float btnAreaW = Math.min(safeW - 6f, 184f);
			float left = safeX + (safeW - btnAreaW) / 2f;
			float halfW = (btnAreaW - 2f) / 2f;
			float thirdW = (btnAreaW - 4f) / 3f;
			int btnH = 18;
			int enterH = 20;
			int gap = 3;

			float yDonate = safeY + safeH - btnH - 2;
			btnDonate.setRect(left, yDonate, thirdW, btnH);
			btnChangelog.setRect(btnDonate.right() + 2, yDonate, thirdW, btnH);
			btnSupport.setRect(btnChangelog.right() + 2, yDonate, btnAreaW - thirdW * 2f - 4f, btnH);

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
			pillBg = new ColorBlock(btnAreaW, pillH, 0x99000000);
			pillBg.x = left;
			pillBg.y = pillY;

			statusLabel.setPos(left + (btnAreaW - statusLabel.width()) / 2f, pillY + 2);
			align(statusLabel);

			bandTop = safeY + 2f;
			bandBottom = pillY - 4f;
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

			// Bottom region: Left (Changelog/Achievements), Center (Enter/Exit + Status), Right (Donate/Support)
			float sideW = Math.max(50f, Math.min(82f, safeW * 0.22f));
			float leftW = Math.max(sideW, Math.min(112f, safeW * 0.28f));
			float maxCenterW = Math.max(80f, safeW - leftW - sideW - 20f);
			float centerW = Math.min(200f, maxCenterW);
			float minCenterX = safeX + 6f + leftW + 4f;
			float maxCenterX = safeX + safeW - sideW - 6f - 4f - centerW;
			float centerX = GameMath.gate(minCenterX, safeX + (safeW - centerW) / 2f, maxCenterX);
			float bottomY = safeY + safeH - 6f;

			btnExit.setRect(centerX, bottomY - btnH, centerW, btnH);
			btnEnter.setRect(centerX, btnExit.top() - gap - btnH, centerW, btnH);

			btnAchievements.setRect(safeX + 6f, bottomY - btnH, leftW, btnH);
			btnChangelog.setRect(safeX + 6f, btnAchievements.top() - gap - btnH, leftW, btnH);

			float rightX = safeX + safeW - sideW - 6f;
			btnSupport.setRect(rightX, bottomY - btnH, sideW, btnH);
			btnDonate.setRect(rightX, btnSupport.top() - gap - btnH, sideW, btnH);

			// Status summary pill centered just above Enter Custom/Modded Dungeon
			float pillW = Math.min(Math.max(centerW, statusLabel.width() + 12f), safeW - 20f);
			statusLabel.maxWidth((int) (pillW - 8f));
			float pillH = statusLabel.height() + 4f;
			float pillX = safeX + (safeW - pillW) / 2f;
			float pillY = btnEnter.top() - pillH - 4f;
			pillBg = new ColorBlock(pillW, pillH, 0x99000000);
			pillBg.x = pillX;
			pillBg.y = pillY;

			statusLabel.setPos(pillX + (pillW - statusLabel.width()) / 2f, pillY + 2f);
			align(statusLabel);

			bandTop = btnSettings.bottom() + 4f;
			bandBottom = pillY - 4f;
		}

		// Crisp SPD-native carved-stone centerpiece framing ("CUSTOM PIXEL DUNGEON 2")
		// Match banner orientation to PixelScene.landscape() so Fireball sprite dimensions match
		boolean isLandBanner = landscape();
		final Image backgroundBanner = new Image(Assets.Interfaces.BANNER2);
		final Image title = BannerSprites.get(
				isLandBanner ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		final int glowColor = modsActive ? 0x66DDFF : 0xFFDD88;
		final Image signs = new Image(BannerSprites.get(
				isLandBanner ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)) {
			private float time = 0;

			@Override
			public void update() {
				super.update();
				if (CustomizerSettings.shouldReduceMotion()) {
					am = Math.min(0.55f, title.am);
				} else {
					am = Math.max(0f, (float) Math.sin(time += Game.elapsed));
					am = Math.min(am, title.am);
					if (time >= 1.5f * Math.PI) time = 0;
				}
			}

			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		signs.color(glowColor);

		float baseBgRatio = isLandBanner ? 0.38f : 0.32f;
		float availW = Math.max(40f, safeW - 8f);
		float availH = Math.max(24f, bandBottom - bandTop);
		float refW = title.width + (isLandBanner ? 8f : 6f);
		// BANNER2 opaque rune height is ~324px inside its 373px canvas
		float refH = Math.max(title.height + (isLandBanner ? 24f : 8f), 324f * baseBgRatio);
		float emblemScale = GameMath.gate(0.25f, Math.min(availW / refW, availH / refH), 1.0f);

		float emblemCenterX = safeX + safeW / 2f;
		float emblemCenterY = (bandTop + bandBottom) / 2f;

		title.scale.set(emblemScale);
		title.x = emblemCenterX - title.width() / 2f;
		title.y = emblemCenterY - title.height() / 2f;
		align(title);

		backgroundBanner.scale.set(baseBgRatio * emblemScale);
		backgroundBanner.x = title.x + (title.width() - backgroundBanner.width()) / 2f;
		backgroundBanner.y = title.y + (title.height() - backgroundBanner.height()) / 2f;
		align(backgroundBanner);

		signs.scale.set(emblemScale);
		signs.x = title.x + (title.width() - signs.width()) / 2f;
		signs.y = title.y;
		align(signs);

		float torchOffsetX = (isLandBanner ? 30f : 16f) * emblemScale;
		float torchOffsetY = (isLandBanner ? 35f : 70f) * emblemScale;
		Fireball leftFB = createTorch(title.x + torchOffsetX, title.y + torchOffsetY, emblemScale, false);
		Fireball rightFB = createTorch(title.x + title.width() - torchOffsetX, title.y + torchOffsetY, emblemScale, true);

		// Z-order matches TitleScene: BANNER2 -> TITLE -> torches -> additive glowing runes -> UI
		add(backgroundBanner);
		add(title);
		add(leftFB);
		add(rightFB);
		add(signs);

		add(pillBg);
		add(statusLabel);

		add(btnSettings);
		add(btnMods);
		add(btnRandomizations);
		add(btnAchievements);
		add(btnChangelog);
		add(btnEnter);
		add(btnExit);
		add(btnDonate);
		add(btnSupport);

		fadeIn();

		// Automatically show What's New changelog once after updating to a new version
		if (Game.versionCode > 0 && SPDSettings.lastSeenChangelog() < Game.versionCode) {
			SPDSettings.lastSeenChangelog(Game.versionCode);
			WndCustomizationBase.showModal(new WndChangelog());
		}
	}

	private Fireball createTorch(float x, float y, float scale, boolean second) {
		Fireball fb = new Fireball(second);
		fb.scale.set(scale);
		fb.x = x - fb.width() / 2f;
		fb.y = y - fb.height();
		fb.paused = CustomizerSettings.shouldReduceMotion();
		align(fb);
		return fb;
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
