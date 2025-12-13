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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

/**
 * HUD component that displays current FPS (frames per second).
 * Updates every 0.5 seconds with color-coded performance indication.
 */
public class FPSIndicator extends Component {

	private static final float WIDTH = 45;
	private static final float HEIGHT = 10;
	private static final float UPDATE_INTERVAL = 0.5f; // Update twice per second

	private ColorBlock background;
	private RenderedTextBlock fpsText;

	private float updateTimer = 0;
	private int frameCount = 0;
	private int lastFPS = -1;

	public FPSIndicator() {
		super();

		// Background
		background = new ColorBlock(WIDTH, HEIGHT, 0xAA000000);
		add(background);

		// FPS text
		fpsText = PixelScene.renderTextBlock(6);
		add(fpsText);

		setSize(WIDTH, HEIGHT);
		updateFPS();
	}

	@Override
	protected void layout() {
		super.layout();

		background.size(WIDTH, HEIGHT);
		background.x = x;
		background.y = y;

		fpsText.setPos(
			x + (WIDTH - fpsText.width()) / 2,
			y + (HEIGHT - fpsText.height()) / 2
		);
	}

	@Override
	public void update() {
		super.update();

		// Check if FPS display is enabled
		if (!CustomizerSettings.getBooleanSafe(CustomizerSettings.KEY_SHOW_FPS, false)) {
			visible = false;
			return;
		}

		visible = true;

		// Count frames
		frameCount++;

		// Update timer
		updateTimer += Game.elapsed;

		if (updateTimer >= UPDATE_INTERVAL) {
			// Calculate FPS
			int fps = Math.round(frameCount / updateTimer);

			// Update display
			if (fps != lastFPS) {
				lastFPS = fps;
				fpsText.text(String.format("FPS: %d", fps));

				// Color-code by performance
				int color = getFPSColor(fps);
				fpsText.hardlight(color);
				background.color(0xAA000000 | ((color & 0xFF0000) >> 1) | ((color & 0x00FF00) >> 1) | ((color & 0x0000FF) >> 1));

				layout();
			}

			// Reset counters
			frameCount = 0;
			updateTimer = 0;
		}
	}

	/**
	 * Update the FPS display immediately.
	 */
	public void updateFPS() {
		// Check if FPS display is enabled
		if (!CustomizerSettings.getBooleanSafe(CustomizerSettings.KEY_SHOW_FPS, false)) {
			visible = false;
			return;
		}

		visible = true;

		// Initial display
		fpsText.text("FPS: --");
		fpsText.hardlight(0xFFFFFF);
		layout();
	}

	/**
	 * Get color based on FPS performance.
	 */
	private int getFPSColor(int fps) {
		if (fps >= 55) {
			return 0x00FF00; // Green (excellent)
		} else if (fps >= 30) {
			return 0xFFAA00; // Yellow (acceptable)
		} else {
			return 0xFF4444; // Red (poor)
		}
	}

	/**
	 * Show/hide the indicator.
	 */
	public void setVisible(boolean visible) {
		this.visible = visible;
	}
}
