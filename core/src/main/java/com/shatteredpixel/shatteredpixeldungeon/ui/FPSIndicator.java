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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.TimeUtils;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * HUD component that displays real wall-clock FPS and optional JVM heap memory usage.
 * Gated on Custom Mode so vanilla runs remain completely clean.
 */
public class FPSIndicator extends Component {

	private static final float MIN_WIDTH = 42f;
	private static final float HEIGHT = 10f;
	private static final long UPDATE_INTERVAL_MS = 500L;
	private static final long PERF_LOG_INTERVAL_MS = 10_000L;

	private ColorBlock background;
	private RenderedTextBlock infoText;

	private long lastUpdateMs = 0L;
	private long lastPerfLogMs = 0L;
	private String lastDisplayed = "";

	public FPSIndicator() {
		super();

		background = new ColorBlock(MIN_WIDTH, HEIGHT, 0xAA000000);
		add(background);

		infoText = PixelScene.renderTextBlock(6);
		add(infoText);

		setSize(MIN_WIDTH, HEIGHT);
		updateFPS();
	}

	@Override
	protected void layout() {
		super.layout();

		float targetW = Math.max(MIN_WIDTH, infoText.width() + 6f);
		width = targetW;
		height = HEIGHT;

		background.size(width, height);
		background.x = x;
		background.y = y;

		infoText.setPos(
				x + (width - infoText.width()) / 2f,
				y + (height - infoText.height()) / 2f);
		PixelScene.align(infoText);
	}

	@Override
	public void update() {
		super.update();

		if (!SPDSettings.customMode() || SPDSettings.moddedMode()) {
			visible = false;
			return;
		}

		boolean showFps = CustomizerSettings.shouldShowFPS();
		boolean showMem = CustomizerSettings.shouldShowMemory();
		boolean logPerf = CustomizerSettings.isPerfLoggingEnabled();

		long now = TimeUtils.millis();
		if (logPerf && now - lastPerfLogMs >= PERF_LOG_INTERVAL_MS) {
			lastPerfLogMs = now;
			int fps = readRealFPS();
			long usedMb = getUsedHeapMB();
			long maxMb = getMaxHeapMB();
			GLog.i(String.format(Locale.ROOT, "[Perf] %d FPS | Heap %d/%d MB", fps, usedMb, maxMb));
		}

		if (!showFps && !showMem) {
			visible = false;
			return;
		}

		visible = true;

		if (now - lastUpdateMs >= UPDATE_INTERVAL_MS) {
			lastUpdateMs = now;
			refreshDisplay(showFps, showMem);
		}
	}

	/**
	 * Immediately refreshes the HUD readout.
	 */
	public void updateFPS() {
		if (!SPDSettings.customMode() || SPDSettings.moddedMode()) {
			visible = false;
			return;
		}
		boolean showFps = CustomizerSettings.shouldShowFPS();
		boolean showMem = CustomizerSettings.shouldShowMemory();
		if (!showFps && !showMem) {
			visible = false;
			return;
		}
		visible = true;
		refreshDisplay(showFps, showMem);
	}

	private void refreshDisplay(boolean showFps, boolean showMem) {
		int fps = readRealFPS();
		long usedMb = getUsedHeapMB();

		String text;
		int color;
		if (showFps && showMem) {
			text = String.format(Locale.ROOT, "%d FPS | %dMB", fps, usedMb);
			color = getFPSColor(fps);
		} else if (showFps) {
			text = String.format(Locale.ROOT, "FPS: %d", fps);
			color = getFPSColor(fps);
		} else {
			long maxMb = getMaxHeapMB();
			text = String.format(Locale.ROOT, "MEM: %d/%dMB", usedMb, maxMb);
			color = getMemoryColor(usedMb, maxMb);
		}

		if (!text.equals(lastDisplayed)) {
			lastDisplayed = text;
			infoText.text(text);
			infoText.hardlight(color);
			background.color(darkenForBackground(color));
			layout();
		}
	}

	private static int readRealFPS() {
		return Gdx.graphics != null ? Gdx.graphics.getFramesPerSecond() : 0;
	}

	private static long getUsedHeapMB() {
		Runtime rt = Runtime.getRuntime();
		return Math.max(0L, (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L));
	}

	private static long getMaxHeapMB() {
		return Math.max(1L, Runtime.getRuntime().maxMemory() / (1024L * 1024L));
	}

	private static int getFPSColor(int fps) {
		if (fps >= 55) {
			return 0x44FF44; // Green
		} else if (fps >= 30) {
			return 0xFFCC44; // Yellow
		} else {
			return 0xFF4444; // Red
		}
	}

	private static int getMemoryColor(long usedMb, long maxMb) {
		float ratio = usedMb / (float) Math.max(1L, maxMb);
		if (ratio < 0.65f) {
			return 0x66CCFF;
		} else if (ratio < 0.85f) {
			return 0xFFCC44;
		} else {
			return 0xFF4444;
		}
	}

	/**
	 * Safely darkens an RGB color to a 25%-brightness tinted translucent background without RGB channel bleed.
	 */
	private static int darkenForBackground(int rgb) {
		int r = ((rgb >> 16) & 0xFF) >> 2;
		int g = ((rgb >> 8) & 0xFF) >> 2;
		int b = (rgb & 0xFF) >> 2;
		return 0xBB000000 | (r << 16) | (g << 8) | b;
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}
}
