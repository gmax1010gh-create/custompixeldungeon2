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
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.InvertibleImage;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.AvailableUpdateData;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChangelog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpdate;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.glwrap.Blending;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.ColorMath;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.RectF;

import java.util.ArrayList;

public class TitleScene extends PixelScene {

	private Image backgroundBanner;
	private Image title;
	private Fireball leftFB;
	private Fireball rightFB;
	private Image signs;

	private StyledButton btnPlay;
	private StyledButton btnCustomizer;
	private StyledButton btnRankings;
	private StyledButton btnJournal;
	private StyledButton btnSettings;
	private StyledButton btnAbout;
	private StyledButton btnDonate;

	private BitmapText version;
	private IconButton btnFade;
	private ExitButton btnExit;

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
		backgroundBanner = new Image(Assets.Interfaces.BANNER2);
		add(backgroundBanner);

		title = BannerSprites.get(landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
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
			leftFB = placeTorch(title.x + 30, title.y + 35);
			rightFB = placeTorch(title.x + title.width - 30, title.y + 35);
		} else {
			leftFB = placeTorch(title.x + 16, title.y + 70);
			rightFB = placeTorch(title.x + title.width - 16, title.y + 70);
		}

		signs = new Image(BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)){
			private float time = 0;

			@Override
			public void update() {
				super.update();
				am = Math.max(0f, (float)Math.sin( time += Game.elapsed ));
				am = Math.min(am, title.am);
				if (time >= 1.5f*Math.PI) time = 0;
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
		
		btnPlay = new StyledButton(GREY_TR, Messages.get(this, "enter")){
			@Override
			protected void onClick() {
				// Ensure all special modes and randomizer runtime state are disabled for regular play
				SPDSettings.clearAllModes();
				Dungeon.clearRandomizerState();
				GamesInProgress.clearCache();

				// Check only regular game slots (1..MAX_SLOTS)
				ArrayList<GamesInProgress.Info> regularGames = GamesInProgress.checkRange(
						GamesInProgress.NORMAL_SLOT_START, GamesInProgress.NORMAL_SLOT_END);

				if (regularGames.size() == 0) {
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = GamesInProgress.NORMAL_SLOT_START;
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

		btnCustomizer = new CustomizerButton(GREY_TR, "Enter Custom Mode");
		add(btnCustomizer);

		btnRankings = new StyledButton(GREY_TR,Messages.get(this, "rankings")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(RankingsScene.class);
			}
		};
		btnRankings.icon(Icons.get(Icons.RANKINGS));
		add(btnRankings);
		Dungeon.daily = Dungeon.dailyReplay = false;

		btnJournal = new StyledButton(GREY_TR, Messages.get(this, "journal")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(JournalScene.class);
			}
		};
		btnJournal.icon(Icons.get(Icons.JOURNAL));
		add(btnJournal);

		btnSettings = new SettingsButton(GREY_TR, Messages.get(this, "settings"));
		add(btnSettings);

		btnAbout = new StyledButton(GREY_TR, Messages.get(this, "about")){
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
			btnJournal.setRect(btnRankings.right() + 2, btnRankings.top(), btnRankings.width(), BTN_HEIGHT);
			btnSettings.setRect(btnRankings.left(), btnRankings.bottom() + GAP, btnRankings.width(), BTN_HEIGHT);
			btnAbout.setRect(btnSettings.right() + 2, btnSettings.top(), btnSettings.width(), BTN_HEIGHT);
		} else {
			btnPlay.setRect(btnAreaLeft, insets.top + topRegion + GAP, buttonAreaWidth, BTN_HEIGHT);
			align(btnPlay);
			btnCustomizer.setRect(btnPlay.left(), btnPlay.bottom() + GAP, btnPlay.width(), BTN_HEIGHT);
			btnRankings.setRect(btnPlay.left(), btnCustomizer.bottom() + GAP, (btnPlay.width() / 2) - 1, BTN_HEIGHT);
			btnJournal.setRect(btnRankings.right() + 2, btnRankings.top(), btnRankings.width(), BTN_HEIGHT);
			btnSettings.setRect(btnRankings.left(), btnRankings.bottom() + GAP, btnRankings.width(), BTN_HEIGHT);
			btnAbout.setRect(btnSettings.right() + 2, btnSettings.top(), btnSettings.width(), BTN_HEIGHT);
		}

		// Donate button (bottom left)
		btnDonate = new StyledButton(GREY_TR, "Donate") {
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

		version = new BitmapText( "v" + Game.version, pixelFont);
		version.measure();
		version.hardlight( 0xAAAAAA );
		version.x = insets.left + w - version.width() - (DeviceCompat.isDesktop() ? 4 : 8);
		version.y = insets.top + h - version.height() - (DeviceCompat.isDesktop() ? 2 : 4);
		add( version );

		PointerArea versionTap = new PointerArea(
				version.x - 4, version.y - 4, version.width() + 8, version.height() + 8) {
			@Override
			protected void onClick(PointerEvent event) {
				SPDSettings.lastSeenChangelog(Game.versionCode);
				WndCustomizationBase.showModal(new WndChangelog());
			}
		};
		add(versionTap);

		btnFade = new IconButton(Icons.CHEVRON.get()){
			@Override
			protected void onClick() {
				enable(false);
				parent.add(new Tweener(parent, 0.5f) {
					@Override
					protected void updateValues(float progress) {
						if (!btnFade.active) {
							uiAlpha = 1 - progress;
							updateFade();
						}
					}
				});
			}
		};
		btnFade.icon().originToCenter();
		btnFade.icon().angle = 180f;
		btnFade.setRect(btnAreaLeft + (buttonAreaWidth-16)/2, camera.main.height - 16 - insets.bottom, 16, 16);
		add(btnFade);

		PointerArea fadeResetter = new PointerArea(0, 0, Camera.main.width, Camera.main.height){
			@Override
			public boolean onSignal(PointerEvent event) {
				if (event != null && event.type == PointerEvent.Type.UP && !btnPlay.active){
					parent.add(new Tweener(parent, 0.5f) {
						@Override
						protected void updateValues(float progress) {
							uiAlpha = progress;
							updateFade();
							if (progress >= 1){
								btnFade.enable(true);
							}
						}
					});
				}
				return false;
			}
		};
		add(fadeResetter);

		if (DeviceCompat.isDesktop()) {
			btnExit = new ExitButton();
			btnExit.setPos( w - btnExit.width(), 0 );
			add( btnExit );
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

	private float uiAlpha;

	public void updateFade() {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);

		backgroundBanner.am = alpha;
		title.am = alpha;
		leftFB.am = alpha;
		rightFB.am = alpha;
		//signs.am = alpha; handles this itself

		btnPlay.enable(alpha != 0);
		btnCustomizer.enable(alpha != 0);
		btnRankings.enable(alpha != 0);
		btnJournal.enable(alpha != 0);
		btnSettings.enable(alpha != 0);
		btnAbout.enable(alpha != 0);
		btnDonate.enable(alpha != 0);

		btnPlay.alpha(alpha);
		btnCustomizer.alpha(alpha);
		btnRankings.alpha(alpha);
		btnJournal.alpha(alpha);
		btnSettings.alpha(alpha);
		btnAbout.alpha(alpha);
		btnDonate.alpha(alpha);

		version.alpha(alpha);
		btnFade.icon().alpha(alpha);
		if (btnExit != null){
			btnExit.enable(alpha != 0);
			btnExit.icon().alpha(alpha);
		}

	}

	private Fireball placeTorch(float x, float y ) {
		Fireball fb = new Fireball();
		fb.x = x - fb.width()/2f;
		fb.y = y - fb.height();

		align(fb);
		add( fb );
		return fb;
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

				AvailableUpdateData data = Updates.updateData();
				if (data != null && SPDSettings.lastNotifiedUpdate() < data.versionCode) {
					SPDSettings.lastNotifiedUpdate(data.versionCode);
					WndCustomizationBase.showModal(new WndUpdate(data));
				}
			}

			// Pulsing effect when visible
			if (visible && icon != null) {
				icon.alpha(0.7f + 0.3f * (float) Math.sin(Game.timeTotal * 3));
			}
		}

		@Override
		protected void onClick() {
			AvailableUpdateData data = Updates.updateData();
			if (data != null) {
				SPDSettings.lastNotifiedUpdate(data.versionCode);
				WndCustomizationBase.showModal(new WndUpdate(data));
			}
		}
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
			if (com.shatteredpixel.shatteredpixeldungeon.Customizations.hasActiveEnabledMods()) {
				SPDSettings.moddedMode(true);
			} else {
				SPDSettings.customMode(true);
			}
			ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
		}
	}
}
