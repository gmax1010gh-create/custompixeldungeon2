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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Performance & Diagnostics customization window built on WndCustomizationBase.
 * Every control maps 1:1 to a real, runtime-wired engine or HUD behavior.
 */
public class WndPerformance extends WndCustomizationBase {

	private static final String[] FPS_LABELS = { "30 FPS", "60 FPS", "120 FPS", "240 FPS", "Unlimited" };
	private static final int[] FPS_VALUES = { 30, 60, 120, 240, 0 };

	private static final String[] PARTICLE_LABELS = { "Off", "Low (35%)", "Normal (100%)", "High (150%)" };

	private static final String[] PRESET_LABELS = { "Battery Saver", "Balanced", "Max Performance" };

	private StyledButton fpsDropdownBtn;

	public WndPerformance() {
		super("Performance", Icons.PREFS);
		initUI();
	}

	@Override
	protected String getCategoryId() {
		return CustomizationKeys.CAT_PERFORMANCE;
	}

	/**
	 * Applies live LibGDX graphics performance settings (FPS cap and VSync) immediately.
	 * Safe to call from any scene or platform (Android/iOS/Desktop).
	 */
	public static void applyRuntimePerformanceSettings() {
		if (Gdx.graphics == null) return;
		try {
			if (SPDSettings.customMode()) {
				int cap = CustomizerSettings.getFPSCap();
				boolean vsync = CustomizerSettings.isVSyncEnabled();
				Gdx.graphics.setVSync(vsync);
				Gdx.graphics.setForegroundFPS(cap);
			} else {
				Gdx.graphics.setVSync(true);
				Gdx.graphics.setForegroundFPS(60);
			}
		} catch (Throwable ignored) {
			// Some mobile GL backends ignore desktop foreground FPS / VSync calls
		}
	}

	private static int fpsValueToIndex(int fps) {
		if (fps <= 0) return 4; // Unlimited
		for (int i = 0; i < FPS_VALUES.length - 1; i++) {
			if (FPS_VALUES[i] == fps) return i;
		}
		if (fps <= 45) return 0;
		if (fps <= 90) return 1;
		if (fps <= 180) return 2;
		return 3;
	}

	private int detectActivePreset() {
		int fps = CustomizerSettings.getFPSCap();
		boolean vsync = CustomizerSettings.isVSyncEnabled();
		int particles = CustomizerSettings.getParticleEffects();
		boolean shake = CustomizerSettings.isScreenShakeEnabled();
		boolean water = CustomizerSettings.isWaterRipplesEnabled();
		boolean clearCache = CustomizerSettings.shouldClearCacheOnFloorChange();

		if (fps == 30 && vsync && particles == 1 && !shake && !water && clearCache) {
			return 0; // Battery Saver
		}
		if (fps == 60 && vsync && particles == 2 && shake && water && !clearCache) {
			return 1; // Balanced
		}
		if (fps == 0 && !vsync && particles == 0 && !shake && !water && clearCache) {
			return 2; // Max Performance
		}
		return -1;
	}

	@Override
	protected float buildSingleContent(Component content, float cw) {
		float y = 6;

		// ===== QUICK PRESETS =====
		y = addSectionHeader(content, y, Icons.TALENT, "Performance Presets");
		y = addButtonGrid(content, y, PRESET_LABELS, detectActivePreset(), 3, 1, this::applyPreset);
		y += 2;

		// ===== FRAME & DISPLAY =====
		y = addSectionHeader(content, y, Icons.DISPLAY, "Frame & Display");
		y = addFpsCapRow(content, y);

		y = addToggleRow(content, y, "VSync", CustomizationKeys.PERF_VSYNC, true, null, val -> {
			SPDSettings.put(CustomizationKeys.PERF_VSYNC, val);
			applyRuntimePerformanceSettings();
		});
		y += 2;

		// ===== VISUAL LOAD =====
		y = addSectionHeader(content, y, Icons.BUFFS, "Visual Effects & Memory");
		y = addDropdownRow(content, y, "Particle Density", CustomizationKeys.PERF_PARTICLES,
				PARTICLE_LABELS, 2, null, val -> SPDSettings.put(CustomizationKeys.PERF_PARTICLES, val));

		y = addToggleRow(content, y, "Screen Shake", CustomizationKeys.PERF_SCREEN_SHAKE, true, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_SCREEN_SHAKE, val));

		y = addToggleRow(content, y, "Water Ripples", CustomizationKeys.PERF_WATER_RIPPLES, true, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_WATER_RIPPLES, val));

		y = addToggleRow(content, y, "Clear Cache Every Floor", CustomizationKeys.PERF_CLEAR_CACHE, false, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_CLEAR_CACHE, val));
		y += 2;

		// ===== HUD & TELEMETRY =====
		y = addSectionHeader(content, y, Icons.STATS, "HUD & Telemetry");
		y = addToggleRow(content, y, "Show FPS Counter", CustomizationKeys.PERF_SHOW_FPS, false, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_SHOW_FPS, val));

		y = addToggleRow(content, y, "Show Memory Usage", CustomizationKeys.PERF_SHOW_MEMORY, false, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_SHOW_MEMORY, val));

		y = addToggleRow(content, y, "Performance Logging", CustomizationKeys.PERF_LOGGING, false, null,
				val -> SPDSettings.put(CustomizationKeys.PERF_LOGGING, val));
		y += 2;

		// ===== DIAGNOSTICS =====
		y = addSectionHeader(content, y, Icons.INFO, "Diagnostics");
		y = addButtonRow(content, y, "System Info & Live Benchmark", Window.TITLE_COLOR, this::showSystemInfoModal);

		return y + 4;
	}

	/**
	 * Custom dropdown row for Frame Rate Cap that stores canonical raw FPS integers (30/60/120/240/0).
	 */
	private float addFpsCapRow(Component parent, float y) {
		float cw = contentWidth();
		int curFps = CustomizerSettings.getFPSCap();
		int curIdx = fpsValueToIndex(curFps);
		String tooltip = resolveTooltip(CustomizationKeys.PERF_FPS_CAP, null);

		IconButton infoBtn = null;
		float infoW = 0f;
		if (!tooltip.isEmpty()) {
			infoBtn = createInfoButton("Frame Rate Cap", tooltip, false);
			infoW = infoBtn.width() + 2;
		}

		RenderedTextBlock nameLabel = PixelScene.renderTextBlock("Frame Rate Cap", 7);
		int dropH = AccessibilityConstants.getDropDownHeight();
		int dropTextSize = isCompact() ? 7 : 8;

		fpsDropdownBtn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, FPS_LABELS[curIdx], dropTextSize) {
			@Override
			protected void onClick() {
				super.onClick();
				showModal(new WndOptions("Frame Rate Cap",
						!tooltip.isEmpty() ? tooltip : "Choose target foreground framerate:",
						FPS_LABELS) {
					@Override
					protected void onSelect(int index) {
						if (index < 0 || index >= FPS_VALUES.length) return;
						int rawFps = FPS_VALUES[index];
						SPDSettings.put(CustomizationKeys.PERF_FPS_CAP, rawFps);
						applyRuntimePerformanceSettings();
						text(FPS_LABELS[index]);
						textColor(rawFps != 60 ? COLOR_MODIFIED : Window.WHITE);
						updateModifiedBadge();
					}
				});
			}
		};
		fpsDropdownBtn.textColor(curFps != 60 ? COLOR_MODIFIED : Window.WHITE);

		float nextY;
		if (isCompact()) {
			float maxNameW = Math.max(40f, cw - infoW - 2f);
			if (nameLabel.width() > maxNameW) {
				nameLabel.maxWidth((int) maxNameW);
			}
			nameLabel.setPos(padX(), y);
			PixelScene.align(nameLabel);
			parent.add(nameLabel);

			if (infoBtn != null) {
				infoBtn.setPos(nameLabel.right() + 2, y + (nameLabel.height() - infoBtn.height()) / 2f);
				PixelScene.align(infoBtn);
				parent.add(infoBtn);
			}

			float btnY = Math.max(nameLabel.bottom(), infoBtn != null ? infoBtn.bottom() : 0) + 2;
			fpsDropdownBtn.setRect(padX(), btnY, cw, dropH);
			parent.add(fpsDropdownBtn);
			nextY = fpsDropdownBtn.bottom() + 5;
		} else {
			float dropW = Math.max(84f, cw * 0.44f);
			float labelAreaW = cw - dropW - 6f;
			float maxNameW = Math.max(40f, labelAreaW - infoW);
			if (nameLabel.width() > maxNameW) {
				nameLabel.maxWidth((int) maxNameW);
			}
			float rowH = Math.max(dropH, nameLabel.height());
			nameLabel.setPos(padX(), y + (rowH - nameLabel.height()) / 2f);
			PixelScene.align(nameLabel);
			parent.add(nameLabel);

			if (infoBtn != null) {
				infoBtn.setPos(nameLabel.right() + 2, y + (rowH - infoBtn.height()) / 2f);
				PixelScene.align(infoBtn);
				parent.add(infoBtn);
			}

			fpsDropdownBtn.setRect(padX() + cw - dropW, y + (rowH - dropH) / 2f, dropW, dropH);
			parent.add(fpsDropdownBtn);
			nextY = y + rowH + 5;
		}

		return nextY;
	}

	private void applyPreset(int presetIndex) {
		switch (presetIndex) {
			case 0: // Battery Saver
				SPDSettings.put(CustomizationKeys.PERF_FPS_CAP, 30);
				SPDSettings.put(CustomizationKeys.PERF_VSYNC, true);
				SPDSettings.put(CustomizationKeys.PERF_PARTICLES, 1); // Low
				SPDSettings.put(CustomizationKeys.PERF_SCREEN_SHAKE, false);
				SPDSettings.put(CustomizationKeys.PERF_WATER_RIPPLES, false);
				SPDSettings.put(CustomizationKeys.PERF_CLEAR_CACHE, true);
				break;
			case 1: // Balanced (defaults)
				SPDSettings.put(CustomizationKeys.PERF_FPS_CAP, 60);
				SPDSettings.put(CustomizationKeys.PERF_VSYNC, true);
				SPDSettings.put(CustomizationKeys.PERF_PARTICLES, 2); // Normal
				SPDSettings.put(CustomizationKeys.PERF_SCREEN_SHAKE, true);
				SPDSettings.put(CustomizationKeys.PERF_WATER_RIPPLES, true);
				SPDSettings.put(CustomizationKeys.PERF_CLEAR_CACHE, false);
				break;
			case 2: // Max Performance
				SPDSettings.put(CustomizationKeys.PERF_FPS_CAP, 0); // Unlimited
				SPDSettings.put(CustomizationKeys.PERF_VSYNC, false);
				SPDSettings.put(CustomizationKeys.PERF_PARTICLES, 0); // Off
				SPDSettings.put(CustomizationKeys.PERF_SCREEN_SHAKE, false);
				SPDSettings.put(CustomizationKeys.PERF_WATER_RIPPLES, false);
				SPDSettings.put(CustomizationKeys.PERF_CLEAR_CACHE, true);
				SPDSettings.put(CustomizationKeys.PERF_SHOW_FPS, true);
				break;
		}
		applyRuntimePerformanceSettings();
		rebuildContent();
	}

	@Override
	protected void onResetDefaults() {
		Customizations.resetCategory(CustomizationKeys.CAT_PERFORMANCE);
		applyRuntimePerformanceSettings();
		rebuildContent();
	}

	@Override
	protected void onAfterRefresh() {
		if (fpsDropdownBtn != null) {
			int curFps = CustomizerSettings.getFPSCap();
			int idx = fpsValueToIndex(curFps);
			fpsDropdownBtn.text(FPS_LABELS[idx]);
			fpsDropdownBtn.textColor(curFps != 60 ? COLOR_MODIFIED : Window.WHITE);
		}
	}

	private void showSystemInfoModal() {
		Runtime rt = Runtime.getRuntime();
		long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
		long totalMb = rt.totalMemory() / (1024L * 1024L);
		long maxMb = rt.maxMemory() / (1024L * 1024L);

		int liveFps = Gdx.graphics != null ? Gdx.graphics.getFramesPerSecond() : 0;
		float deltaMs = Gdx.graphics != null ? (Gdx.graphics.getDeltaTime() * 1000f) : 0f;
		String platform = Gdx.app != null ? Gdx.app.getType().name() : "Unknown";
		String renderer = "Unknown";
		String glVer = "Unknown";
		try {
			if (Gdx.gl != null) {
				String r = Gdx.gl.glGetString(GL20.GL_RENDERER);
				String v = Gdx.gl.glGetString(GL20.GL_VERSION);
				if (r != null) renderer = r;
				if (v != null) glVer = v;
			}
		} catch (Throwable ignored) {
		}

		int cap = CustomizerSettings.getFPSCap();
		String capText = cap <= 0 ? "Unlimited" : (cap + " FPS");
		String vsyncText = CustomizerSettings.isVSyncEnabled() ? "On" : "Off";

		StringBuilder sb = new StringBuilder();
		sb.append("_Live Performance_\n");
		sb.append(String.format(Locale.ROOT, "FPS: %d (%.1f ms/frame)\n", liveFps, deltaMs));
		sb.append("FPS Cap: ").append(capText).append("  |  VSync: ").append(vsyncText).append("\n\n");
		sb.append("_Memory (JVM Heap)_\n");
		sb.append(String.format(Locale.ROOT, "Used: %d MB / %d MB (Max %d MB)\n", usedMb, totalMb, maxMb));
		sb.append("CPU Cores: ").append(rt.availableProcessors()).append("\n\n");
		sb.append("_Display & Graphics_\n");
		sb.append("Platform: ").append(platform).append("\n");
		sb.append(String.format(Locale.ROOT, "Resolution: %dx%d (Zoom %dx)\n",
				Game.width, Game.height, PixelScene.defaultZoom));
		sb.append("GPU: ").append(renderer).append("\n");
		sb.append("OpenGL: ").append(glVer);

		showModal(new WndTitledMessage(Icons.get(Icons.STATS), "System Info & Telemetry", sb.toString()));
	}
}
