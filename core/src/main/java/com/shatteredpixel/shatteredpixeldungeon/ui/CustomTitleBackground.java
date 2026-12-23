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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

/**
 * Atmospheric scrolling background matching Shattered Pixel Dungeon's TitleScene
 * aesthetic for Custom Mode hubs (CustomizerScene, AchievementsScene, etc.).
 *
 * Wraps the shared animated {@link TitleBackground} without mutating its shared
 * static sprite tinting, adding a non-destructive color wash, top/bottom
 * contrast vignettes, and sparse rising pixel-art embers/arcane motes.
 */
public class CustomTitleBackground extends Component {

	public static final int DEFAULT_WASH_COLOR = 0x2C18102A;
	public static final int DEFAULT_EMBER_PRIMARY = 0xFFAA44;
	public static final int DEFAULT_EMBER_SECONDARY = 0xEE7722;

	public static final int MODS_WASH_COLOR = 0x30091E2C;
	public static final int MODS_EMBER_PRIMARY = 0x66DDFF;
	public static final int MODS_EMBER_SECONDARY = 0xAA77FF;

	private static final float EMBER_SPAWN_MIN = 0.28f;
	private static final float EMBER_SPAWN_MAX = 0.48f;

	private TitleBackground titleBg;
	private ColorBlock wash;
	private Image topVignette;
	private Image bottomVignette;
	private Group emberGroup;

	private int emberColorPrimary;
	private int emberColorSecondary;
	private int maxEmbers;
	private float spawnTimer;

	public CustomTitleBackground(int width, int height) {
		this(width, height, DEFAULT_WASH_COLOR, DEFAULT_EMBER_PRIMARY, DEFAULT_EMBER_SECONDARY);
	}

	public CustomTitleBackground(int width, int height, boolean modsActive) {
		this(
				width,
				height,
				modsActive ? MODS_WASH_COLOR : DEFAULT_WASH_COLOR,
				modsActive ? MODS_EMBER_PRIMARY : DEFAULT_EMBER_PRIMARY,
				modsActive ? MODS_EMBER_SECONDARY : DEFAULT_EMBER_SECONDARY
		);
	}

	public CustomTitleBackground(int width, int height, int washColor, int emberColorPrimary, int emberColorSecondary) {
		super();
		init(width, height, washColor, emberColorPrimary, emberColorSecondary);
	}

	private void init(int width, int height, int washColor, int emberColorPrimary, int emberColorSecondary) {
		this.emberColorPrimary = emberColorPrimary & 0xFFFFFF;
		this.emberColorSecondary = emberColorSecondary & 0xFFFFFF;

		// Layer 1: Full 7-layer animated dungeon tunnel (never mutate rm/gm/bm on its shared sprites)
		titleBg = new TitleBackground(width, height);
		add(titleBg);

		// Layer 2: Non-destructive atmospheric color wash
		wash = new ColorBlock(Math.max(1, width), Math.max(1, height), washColor);
		add(wash);

		// Layer 3: Subtle top + bottom vertical contrast vignettes for text/button legibility
		topVignette = new Image(TextureCache.createGradient(0x66000000, 0x26000000, 0x00000000));
		topVignette.angle = 90;
		add(topVignette);

		bottomVignette = new Image(TextureCache.createGradient(0x00000000, 0x33000000, 0x88000000));
		bottomVignette.angle = 90;
		add(bottomVignette);

		// Layer 4: Sparse, tasteful rising pixel-art embers / arcane motes (light-mode additive)
		emberGroup = new Group() {
			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		add(emberGroup);

		this.x = 0;
		this.y = 0;
		this.width = width;
		this.height = height;
		layout();

		seedInitialEmbers();
		spawnTimer = Random.Float(EMBER_SPAWN_MIN, EMBER_SPAWN_MAX);
	}

	@Override
	protected void layout() {
		super.layout();
		if (titleBg == null) return;

		float w = Math.max(1f, width);
		float h = Math.max(1f, height);

		titleBg.setRect(x, y, w, h);

		wash.x = x;
		wash.y = y;
		wash.size(w, h);

		float topH = Math.max(24f, Math.min(h * 0.30f, 84f));
		topVignette.x = x + w;
		topVignette.y = y;
		topVignette.scale.x = topH / 3f;
		topVignette.scale.y = w;

		float bottomH = Math.max(36f, Math.min(h * 0.45f, 128f));
		bottomVignette.x = x + w;
		bottomVignette.y = y + h - bottomH;
		bottomVignette.scale.x = bottomH / 3f;
		bottomVignette.scale.y = w;

		maxEmbers = Math.max(10, Math.min(20, Math.round(w / 26f)));
	}

	@Override
	public void update() {
		if (CustomizerSettings.shouldReduceMotion()) {
			// Keep TitleBackground synced to reduced-motion speed (0f) and pause ember motion/spawning
			if (titleBg != null) {
				titleBg.update();
			}
			return;
		}

		super.update();

		spawnTimer -= Game.elapsed;
		if (spawnTimer <= 0f) {
			spawnTimer = Random.Float(EMBER_SPAWN_MIN, EMBER_SPAWN_MAX);
			if (emberGroup.countLiving() < maxEmbers) {
				spawnEmber(false);
			}
		}
	}

	private void seedInitialEmbers() {
		int initialCount = Math.max(4, maxEmbers / 2);
		for (int i = 0; i < initialCount; i++) {
			spawnEmber(true);
		}
	}

	private void spawnEmber(boolean distributeVertically) {
		EmberMote mote = (EmberMote) emberGroup.recycle(EmberMote.class);
		int color = Random.Int(2) == 0 ? emberColorPrimary : emberColorSecondary;
		float startX = x + Random.Float(4f, Math.max(5f, width - 4f));
		float startY = distributeVertically
				? y + Random.Float(height * 0.10f, height * 0.96f)
				: y + Random.Float(height * 0.35f, height + 2f);
		float size = Random.Float(1.0f, 2.2f);
		float lifespan = Random.Float(3.6f, 6.2f);
		float peakAlpha = Random.Float(0.30f, 0.60f);

		mote.resetMote(startX, startY, color, size, lifespan, peakAlpha);
		if (distributeVertically) {
			mote.advanceFraction(Random.Float(0.15f, 0.80f));
		}
	}

	public static class EmberMote extends PixelParticle {

		private float baseX;
		private float phase;
		private float swayAmp;
		private float swayFreq;
		private float peakAlpha;

		public void resetMote(float x, float y, int color, float size, float lifespan, float peakAlpha) {
			reset(x, y, color, size, lifespan);
			this.baseX = x;
			this.phase = Random.Float(0f, (float) (Math.PI * 2.0));
			this.swayAmp = Random.Float(3.0f, 9.0f);
			this.swayFreq = Random.Float(0.9f, 2.0f);
			this.peakAlpha = peakAlpha;

			speed.set(0f, -Random.Float(7f, 16f));
			acc.set(0f, 0f);
			am = 0f;
		}

		void advanceFraction(float fraction) {
			float dt = lifespan * fraction;
			left = Math.max(0.05f, lifespan - dt);
			y += speed.y * dt;
			phase += swayFreq * dt;
			x = baseX + (float) Math.sin(phase) * swayAmp;
			updateAlpha();
		}

		@Override
		public void update() {
			super.update();
			if (!alive) return;

			phase += swayFreq * Game.elapsed;
			x = baseX + (float) Math.sin(phase) * swayAmp;
			updateAlpha();
		}

		private void updateAlpha() {
			if (lifespan <= 0f) {
				am = 0f;
				return;
			}
			float progress = 1f - (left / lifespan);
			float envelope = (float) Math.sin(Math.PI * Math.max(0f, Math.min(1f, progress)));
			am = peakAlpha * envelope;
		}
	}
}
