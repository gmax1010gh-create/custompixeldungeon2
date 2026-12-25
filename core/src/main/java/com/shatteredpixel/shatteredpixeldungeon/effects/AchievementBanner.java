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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.Scene;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Sleek top-center slide-down toast banner for newly unlocked achievements.
 * Queued cleanly on uiCamera so simultaneous unlocks never overlap, and
 * positioned below StatusPane safe insets in GameScene.
 */
public class AchievementBanner extends Component {

	private enum State {
		SLIDE_IN, HOLD, SLIDE_OUT
	}

	private static final float SLIDE_IN_TIME = 0.25f;
	private static final float HOLD_TIME = 2.8f;
	private static final float SLIDE_OUT_TIME = 0.35f;

	private static final float MAX_BANNER_W = 160f;
	private static final float MIN_BANNER_W = 112f;
	private static final float BANNER_H = 26f;

	private static final int COLOR_BG = 0xEE181226;
	private static final int COLOR_BORDER = 0xFF55427A;
	private static final int COLOR_HEADER = 0xFFFFD700;
	private static final int COLOR_POINTS = 0xFFFFCC44;

	private static final Deque<Achievement> queue = new ArrayDeque<>();
	private static AchievementBanner activeBanner;

	private final Achievement achievement;
	private State state = State.SLIDE_IN;
	private float timer = SLIDE_IN_TIME;

	private ColorBlock bg;
	private ColorBlock borderTop;
	private ColorBlock borderBottom;
	private ColorBlock accentStripe;
	private Image icon;
	private RenderedTextBlock headerTxt;
	private RenderedTextBlock nameTxt;
	private RenderedTextBlock ptsTxt;
	private PointerArea tapArea;

	private float targetX;
	private float targetY;
	private float hiddenY;
	private float bannerW;

	public AchievementBanner(Achievement ach) {
		super();
		this.achievement = ach;

		Camera cam = PixelScene.uiCamera != null ? PixelScene.uiCamera : Camera.main;
		camera = cam;

		float camW = cam != null ? cam.width : 135f;
		float camH = cam != null ? cam.height : 240f;
		float safeTop = getSafeTopInset();

		bannerW = Math.max(Math.min(camW - 12f, MAX_BANNER_W), Math.min(camW - 4f, MIN_BANNER_W));
		targetX = PixelScene.align(cam, (camW - bannerW) / 2f);

		Scene s = Game.scene();
		float topOffset = (s instanceof GameScene) ? (safeTop + 40f) : (safeTop + 6f);
		targetY = PixelScene.align(cam, Math.min(topOffset, Math.max(4f, camH - BANNER_H - 4f)));
		hiddenY = -BANNER_H - 4f;

		int tierColor = ach.getDifficultyColor();

		bg = new ColorBlock(bannerW, BANNER_H, COLOR_BG);
		bg.camera = cam;
		add(bg);

		borderTop = new ColorBlock(bannerW, 1f, COLOR_BORDER);
		borderTop.camera = cam;
		add(borderTop);

		borderBottom = new ColorBlock(bannerW, 1f, COLOR_BORDER);
		borderBottom.camera = cam;
		add(borderBottom);

		accentStripe = new ColorBlock(3f, BANNER_H, tierColor | 0xFF000000);
		accentStripe.camera = cam;
		add(accentStripe);

		icon = Icons.get(Icons.BADGES);
		if (icon.height() > 14f) {
			icon.scale.set(14f / icon.height());
		}
		icon.hardlight(0xFFFFD700);
		icon.camera = cam;
		add(icon);

		headerTxt = PixelScene.renderTextBlock("ACHIEVEMENT UNLOCKED", 6);
		headerTxt.hardlight(COLOR_HEADER);
		headerTxt.camera = cam;
		add(headerTxt);

		ptsTxt = PixelScene.renderTextBlock("+" + ach.getPoints() + " pts", 6);
		ptsTxt.hardlight(COLOR_POINTS);
		ptsTxt.camera = cam;
		add(ptsTxt);

		nameTxt = PixelScene.renderTextBlock(ach.displayName, 7);
		float textLeft = 3f + 4f + icon.width() + 4f;
		float maxNameW = Math.max(36f, bannerW - textLeft - ptsTxt.width() - 8f);
		if (nameTxt.width() > maxNameW) {
			nameTxt.maxWidth((int) maxNameW);
		}
		nameTxt.hardlight(0xFFFFFFFF);
		nameTxt.camera = cam;
		add(nameTxt);

		tapArea = new PointerArea(targetX, targetY, bannerW, BANNER_H) {
			@Override
			protected void onClick(PointerEvent event) {
				dismiss();
			}
		};
		tapArea.camera = cam;
		add(tapArea);

		positionAt(hiddenY, 0f);
		Sample.INSTANCE.play(Assets.Sounds.BADGE);
	}

	private static float getSafeTopInset() {
		try {
			if (Game.platform != null && PixelScene.defaultZoom > 0f) {
				RectF all = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
				return all.top / PixelScene.defaultZoom;
			}
		} catch (Throwable ignored) {
		}
		return 0f;
	}

	private void positionAt(float curY, float alphaVal) {
		Camera cam = this.camera;
		float px = targetX;
		float py = PixelScene.align(cam, curY);

		bg.x = px;
		bg.y = py;
		bg.alpha(alphaVal * 0.94f);

		borderTop.x = px;
		borderTop.y = py;
		borderTop.alpha(alphaVal);

		borderBottom.x = px;
		borderBottom.y = py + BANNER_H - 1f;
		borderBottom.alpha(alphaVal);

		accentStripe.x = px;
		accentStripe.y = py;
		accentStripe.alpha(alphaVal);

		icon.x = PixelScene.align(cam, px + 6f);
		icon.y = PixelScene.align(cam, py + (BANNER_H - icon.height()) / 2f);
		icon.alpha(alphaVal);

		float textX = icon.x + icon.width() + 4f;
		headerTxt.setPos(textX, py + 4f);
		PixelScene.align(headerTxt);
		headerTxt.alpha(alphaVal);

		ptsTxt.setPos(px + bannerW - ptsTxt.width() - 4f, py + BANNER_H - ptsTxt.height() - 4f);
		PixelScene.align(ptsTxt);
		ptsTxt.alpha(alphaVal);

		nameTxt.setPos(textX, py + BANNER_H - nameTxt.height() - 4f);
		PixelScene.align(nameTxt);
		nameTxt.alpha(alphaVal);

		tapArea.x = px;
		tapArea.y = py;
		tapArea.width = bannerW;
		tapArea.height = BANNER_H;
	}

	public void dismiss() {
		if (state != State.SLIDE_OUT) {
			state = State.SLIDE_OUT;
			timer = SLIDE_OUT_TIME;
		}
	}

	@Override
	public void update() {
		super.update();

		float dt = Game.elapsed;
		if (dt > 0.1f) dt = 0.1f;
		timer -= dt;

		switch (state) {
			case SLIDE_IN: {
				if (timer <= 0f) {
					state = State.HOLD;
					timer = HOLD_TIME;
					positionAt(targetY, 1f);
				} else {
					float t = 1f - (timer / SLIDE_IN_TIME);
					float ease = 1f - (1f - t) * (1f - t) * (1f - t);
					float curY = hiddenY + (targetY - hiddenY) * ease;
					positionAt(curY, Math.min(1f, t * 1.4f));
				}
				break;
			}
			case HOLD: {
				if (timer <= 0f) {
					state = State.SLIDE_OUT;
					timer = SLIDE_OUT_TIME;
				}
				break;
			}
			case SLIDE_OUT: {
				if (timer <= 0f) {
					finish();
				} else {
					float p = timer / SLIDE_OUT_TIME;
					float t = 1f - p;
					float curY = targetY + (hiddenY - targetY) * (t * t);
					positionAt(curY, p);
				}
				break;
			}
		}
	}

	private void finish() {
		if (activeBanner == this) {
			activeBanner = null;
		}
		killAndErase();
		showNext();
	}

	@Override
	public void destroy() {
		if (activeBanner == this) {
			activeBanner = null;
		}
		super.destroy();
	}

	/**
	 * Enqueue an achievement unlock toast on the active Scene.
	 * Must be called on the render thread.
	 */
	public static void enqueue(Achievement ach) {
		if (ach == null) return;
		queue.addLast(ach);
		// If previous banner belonged to a stale/destroyed scene, clear it.
		if (activeBanner != null && (activeBanner.parent == null || !activeBanner.alive || !activeBanner.exists)) {
			activeBanner = null;
		}
		if (activeBanner == null) {
			showNext();
		}
	}

	private static void showNext() {
		if (queue.isEmpty()) return;
		Scene s = Game.scene();
		if (s == null || (PixelScene.uiCamera == null && Camera.main == null)) return;

		Achievement next = queue.pollFirst();
		if (next == null) return;

		try {
			AchievementBanner banner = new AchievementBanner(next);
			activeBanner = banner;
			s.add(banner);
		} catch (Throwable ignored) {
			activeBanner = null;
		}
	}

	public static boolean isShowing() {
		return activeBanner != null && activeBanner.alive && activeBanner.exists;
	}

	public static void clearQueue() {
		queue.clear();
	}
}
