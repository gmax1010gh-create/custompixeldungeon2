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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.InvertibleImage;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.ColorMath;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.RectF;

import java.util.ArrayList;

public class TitleScene extends PixelScene {

	@Override
	public void create() {

		super.create();

		Music.INSTANCE.playTracks(
				new String[] { Assets.Music.THEME_1, Assets.Music.THEME_2 },
				new float[] { 1, 1 },
				false);

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;

		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground(w, h);
		add(BG);

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		// Add background banner (banner2.png) - rendered first so it appears behind
		Image backgroundBanner = new Image(Assets.Interfaces.BANNER2);
		add(backgroundBanner);

		Image title = BannerSprites.get(landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		add(title);

		float topRegion = Math.max(title.height - 6, h * 0.45f);

		title.x = insets.left + (w - title.width()) / 2f;
		title.y = insets.top + 2 + (topRegion - title.height()) / 2f;

		align(title);

		// Position and scale background banner to be slightly larger and centered
		// behind main banner
		float bgScale = 0.38f; // 38% of main banner size
		backgroundBanner.scale.set(bgScale);
		backgroundBanner.x = title.x + (title.width() - backgroundBanner.width()) / 2f;
		backgroundBanner.y = title.y + (title.height() - backgroundBanner.height()) / 2f;

		align(backgroundBanner);

		if (landscape()) {
			placeTorch(title.x + 30, title.y + 35);
			placeTorch(title.x + title.width - 30, title.y + 35);
		} else {
			placeTorch(title.x + 16, title.y + 70);
			placeTorch(title.x + title.width - 16, title.y + 70);
		}

		Image signs = new Image(BannerSprites
				.get(landscape() ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)) {
			private float time = 0;

			@Override
			public void update() {
				super.update();
				am = Math.max(0f, (float) Math.sin(time += Game.elapsed));
				if (time >= 1.5f * Math.PI)
					time = 0;
			}

			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		signs.x = title.x + (title.width() - signs.width()) / 2f;
		signs.y = title.y;
		add(signs);

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;

		StyledButton btnPlay = new StyledButton(GREY_TR, Messages.get(this, "enter")) {
			@Override
			protected void onClick() {
				// Ensure custom mode is disabled for regular play
				SPDSettings.customMode(false);

				// Check only regular game slots (1-4)
				ArrayList<GamesInProgress.Info> regularGames = new ArrayList<>();
				for (int i = 1; i <= GamesInProgress.MAX_SLOTS; i++) {
					GamesInProgress.Info info = GamesInProgress.check(i);
					if (info != null)
						regularGames.add(info);
				}

				if (regularGames.size() == 0) {
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = 1;
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
				} else {
					ShatteredPixelDungeon.switchNoFade(StartScene.class);
				}
			}

			@Override
			protected boolean onLongClick() {
				// making it easier to start runs quickly while debugging
				if (DeviceCompat.isDebug()) {
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = 1;
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
					return true;
				}
				return super.onLongClick();
			}
		};
		btnPlay.icon(Icons.get(Icons.ENTER));
		add(btnPlay);

		StyledButton btnCustomizer = new CustomizerButton(GREY_TR, "Enter Custom Mode");
		add(btnCustomizer);

		StyledButton btnRankings = new StyledButton(GREY_TR, Messages.get(this, "rankings")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(RankingsScene.class);
			}
		};
		btnRankings.icon(Icons.get(Icons.RANKINGS));
		add(btnRankings);
		Dungeon.daily = Dungeon.dailyReplay = false;

		StyledButton btnBadges = new StyledButton(GREY_TR, Messages.get(this, "journal")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(JournalScene.class);
			}
		};
		btnBadges.icon(Icons.get(Icons.JOURNAL));
		add(btnBadges);

		StyledButton btnSettings = new SettingsButton(GREY_TR, Messages.get(this, "settings"));
		add(btnSettings);

		StyledButton btnAbout = new StyledButton(GREY_TR, Messages.get(this, "about")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchScene(AboutScene.class);
			}
		};
		btnAbout.icon(Icons.get(Icons.SHPX));
		add(btnAbout);

		final int BTN_HEIGHT = 20;
		int GAP = (int) (h - topRegion - (landscape() ? 3 : 4) * BTN_HEIGHT) / 3;
		GAP /= landscape() ? 3 : 5;
		GAP = Math.max(GAP, 2);

		float buttonAreaWidth = landscape() ? PixelScene.MIN_WIDTH_L - 6 : PixelScene.MIN_WIDTH_P - 2;
		float btnAreaLeft = insets.left + (w - buttonAreaWidth) / 2f;
		if (landscape()) {
			btnPlay.setRect(btnAreaLeft, insets.top + topRegion + GAP, (buttonAreaWidth / 2) - 1, BTN_HEIGHT);
			align(btnPlay);
			btnCustomizer.setRect(btnPlay.right() + 2, btnPlay.top(), btnPlay.width(), BTN_HEIGHT);
			btnRankings.setRect(btnPlay.left(), btnPlay.bottom() + GAP, (buttonAreaWidth / 2) - 1,
					BTN_HEIGHT);
			btnBadges.setRect(btnRankings.right() + 2, btnRankings.top(), btnRankings.width(), BTN_HEIGHT);
			btnSettings.setRect(btnRankings.left(), btnRankings.bottom() + GAP, btnRankings.width(), BTN_HEIGHT);
			btnAbout.setRect(btnSettings.right() + 2, btnSettings.top(), btnSettings.width(), BTN_HEIGHT);
		} else {
			btnPlay.setRect(btnAreaLeft, insets.top + topRegion + GAP, buttonAreaWidth, BTN_HEIGHT);
			align(btnPlay);
			btnCustomizer.setRect(btnPlay.left(), btnPlay.bottom() + GAP, btnPlay.width(), BTN_HEIGHT);
			btnRankings.setRect(btnPlay.left(), btnCustomizer.bottom() + GAP, (btnPlay.width() / 2) - 1, BTN_HEIGHT);
			btnBadges.setRect(btnRankings.right() + 2, btnRankings.top(), btnRankings.width(), BTN_HEIGHT);
			btnSettings.setRect(btnRankings.left(), btnRankings.bottom() + GAP, btnRankings.width(), BTN_HEIGHT);
			btnAbout.setRect(btnSettings.right() + 2, btnSettings.top(), btnSettings.width(), BTN_HEIGHT);
		}

		// Donate button (bottom left)
		StyledButton btnDonate = new StyledButton(GREY_TR, "Donate") {
			@Override
			protected void onClick() {
				try {
					com.watabou.noosa.Game.platform.openURI("https://paypal.me/custompd2");
				} catch (Exception e) {
					com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("Please visit: paypal.me/custompd2");
				}
			}
		};
		btnDonate.icon(Icons.get(Icons.GOLD));
		btnDonate.setRect(insets.left + 2, h + insets.top - BTN_HEIGHT - 2, 60, BTN_HEIGHT);
		add(btnDonate);

		if (DeviceCompat.isDesktop()) {
			ExitButton btnExit = new ExitButton();
			btnExit.setPos(w - btnExit.width(), 0);
			add(btnExit);
		}

		Badges.loadGlobal();
		if (Badges.isUnlocked(Badges.Badge.VICTORY) && !SPDSettings.victoryNagged()) {
			SPDSettings.victoryNagged(true);
			add(new WndVictoryCongrats());
		}

		// Check for updates
		Updates.checkForUpdate();

		// Update indicator button (top-right, next to exit button)
		// This is an inner class that updates itself to show/hide based on update
		// availability
		add(new UpdateIndicator());

		fadeIn();
	}

	// Update indicator that appears when an update is available
	private class UpdateIndicator extends StyledButton {
		private boolean updateShown = false;

		public UpdateIndicator() {
			super(Chrome.Type.GREY_BUTTON_TR, "");
			icon(Icons.get(Icons.NEWS));
			icon.hardlight(0.2f, 1f, 0.2f); // Green tint
			setSize(24, 24);
			visible = active = false; // Start hidden
		}

		@Override
		public void update() {
			super.update();

			// Check if update became available
			if (!updateShown && Updates.updateAvailable()) {
				updateShown = true;
				visible = active = true;

				// Position in top-right corner
				RectF insets = getCommonInsets();
				float x = Camera.main.width - insets.right - width() - 2;
				if (DeviceCompat.isDesktop()) {
					x -= 18; // Account for exit button
				}
				setPos(x, insets.top + 2);
			}

			// Pulsing effect when visible
			if (visible && icon != null) {
				icon.alpha(0.7f + 0.3f * (float) Math.sin(Game.timeTotal * 3));
			}
		}
	}

	private void placeTorch(float x, float y) {
		Fireball fb = new Fireball();
		fb.x = x - fb.width() / 2f;
		fb.y = y - fb.height();

		align(fb);
		add(fb);
	}

	private static class SettingsButton extends StyledButton {

		public SettingsButton(Chrome.Type type, String label) {
			super(type, label);
			if (Messages.lang().status() == Languages.Status.X_UNFINISH) {
				icon(Icons.get(Icons.LANGS));
				icon.hardlight(1.5f, 0, 0);
			} else {
				icon(Icons.get(Icons.PREFS));
			}
		}

		@Override
		public void update() {
			super.update();

			if (Messages.lang().status() == Languages.Status.X_UNFINISH) {
				textColor(ColorMath.interpolate(0xFFFFFF, CharSprite.NEGATIVE,
						0.5f + (float) Math.sin(Game.timeTotal * 5) / 2f));
			}
		}

		@Override
		protected void onClick() {
			if (Messages.lang().status() == Languages.Status.X_UNFINISH) {
				WndSettings.last_index = 5;
			}
			ShatteredPixelDungeon.scene().add(new WndSettings());
		}
	}

	private static class CustomizerButton extends StyledButton {

		public CustomizerButton(Chrome.Type type, String label) {
			super(type, label);
			InvertibleImage ironKey = new InvertibleImage("sprites/Iron_key.png");
			icon(ironKey);
		}

		@Override
		protected void onClick() {
			SPDSettings.customMode(true);
			System.out.println("Custom mode set to: " + SPDSettings.customMode());
			ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
		}
	}
}
