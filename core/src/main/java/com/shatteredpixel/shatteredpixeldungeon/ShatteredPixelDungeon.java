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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PlatformSupport;

public class ShatteredPixelDungeon extends Game {

	// rankings from v1.2.3 and older use a different score formula, so this
	// reference is kept
	public static final int v1_2_3 = 628;

	// savegames from versions older than v2.4.2 are no longer supported, and data
	// from them is ignored
	public static final int v2_4_2 = 782;
	public static final int v2_5_4 = 802;

	public static final int v3_0_2 = 833;
	public static final int v3_1_1 = 850;
	public static final int v3_2_0 = 859;

	public ShatteredPixelDungeon(PlatformSupport platform) {
		super(sceneClass == null ? WelcomeScene.class : sceneClass, platform);

		// pre-v2.5.3
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDetectMagic.class,
				"com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDisarming");

		// pre-v2.5.2
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.items.bombs.FlashBangBomb.class,
				"com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShockBomb");
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.items.bombs.SmokeBomb.class,
				"com.shatteredpixel.shatteredpixeldungeon.items.bombs.Flashbang");

		// pre-v2.5.0
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner.class,
				"com.shatteredpixel.shatteredpixeldungeon.levels.Level$Respawner");
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class,
				"com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnkhInvulnerability");
	}

	@Override
	public void create() {
		// Ensure we never show Custom Mode visuals on startup scenes
		SPDSettings.customMode(false);

		super.create();

		Game.assetRemapper = new AssetRemapper() {
			@Override
			public String remap(String path) {
				if (!SPDSettings.customMode())
					return path;

				String customPath = null;
				String filename = path.substring(path.lastIndexOf('/') + 1);

				if (path.startsWith("sprites/")) {
					customPath = "sprites/custom sprites/" + filename;
				} else if (path.startsWith("interfaces/")) {
					customPath = "interfaces/custom interfaces/" + filename;
				} else if (path.startsWith("environment/")) {
					customPath = "environment/custom environment/" + filename;
				} else if (path.startsWith("effects/")) {
					customPath = "effects/custom effects/" + filename;
				} else if (path.startsWith("music/")) {
					customPath = "music/custom music/" + filename;
				}

				if (customPath != null && com.badlogic.gdx.Gdx.files.internal(customPath).exists()) {
					return customPath;
				}
				return path;
			}
		};

		updateSystemUI();
		SPDAction.loadBindings();

		// Initialize theme system
		ThemeManager.init();

		Music.INSTANCE.enable(SPDSettings.music());
		Music.INSTANCE.volume(SPDSettings.musicVol() * SPDSettings.musicVol() / 100f);
		Sample.INSTANCE.enable(SPDSettings.soundFx());
		Sample.INSTANCE.volume(SPDSettings.SFXVol() * SPDSettings.SFXVol() / 100f);

		Sample.INSTANCE.load(Assets.Sounds.all);

	}

	@Override
	public void finish() {
		if (!DeviceCompat.isiOS()) {
			super.finish();
		} else {
			// can't exit on iOS (Apple guidelines), so just go to title screen
			// Clear any lingering button press state before transitioning scenes
			com.shatteredpixel.shatteredpixeldungeon.ui.Button.resetGlobalPress();
			switchScene(TitleScene.class);
		}
	}

	public static void switchNoFade(Class<? extends PixelScene> c) {
		switchNoFade(c, null);
	}

	public static void switchNoFade(Class<? extends PixelScene> c, SceneChangeCallback callback) {
		// Clear any lingering button press state before transitioning scenes
		// This prevents buttons from the old scene blocking clicks in the new scene
		com.shatteredpixel.shatteredpixeldungeon.ui.Button.resetGlobalPress();
		PixelScene.noFade = true;
		switchScene(c, callback);
	}

	public static void seamlessResetScene(SceneChangeCallback callback) {
		if (scene() instanceof PixelScene) {
			((PixelScene) scene()).saveWindows();
			// Clear any lingering button press state before transitioning scenes
			com.shatteredpixel.shatteredpixeldungeon.ui.Button.resetGlobalPress();
			switchNoFade((Class<? extends PixelScene>) sceneClass, callback);
		} else {
			resetScene();
		}
	}

	public static void seamlessResetScene() {
		seamlessResetScene(null);
	}

	@Override
	protected void switchScene() {
		// Clear any lingering button press state to prevent stuck buttons
		com.shatteredpixel.shatteredpixeldungeon.ui.Button.resetGlobalPress();

		super.switchScene();
		if (scene instanceof PixelScene) {
			((PixelScene) scene).restoreWindows();
		}
	}

	@Override
	public void resize(int width, int height) {
		if (width == 0 || height == 0) {
			return;
		}

		if (scene instanceof PixelScene &&
				(height != Game.height || width != Game.width)) {
			PixelScene.noFade = true;
			((PixelScene) scene).saveWindows();
		}

		super.resize(width, height);

		updateDisplaySize();

	}

	@Override
	public void destroy() {
		super.destroy();
		GameScene.endActorThread();
	}

	public void updateDisplaySize() {
		platform.updateDisplaySize();
	}

	public static void updateSystemUI() {
		platform.updateSystemUI();
	}
}