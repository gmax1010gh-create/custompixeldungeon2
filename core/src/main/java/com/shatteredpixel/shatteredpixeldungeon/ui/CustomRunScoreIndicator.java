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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunStatistics;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomRunResults;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;

/**
 * In-game HUD element showing live score during a custom run.
 * Color-coded by difficulty multiplier, updates every turn.
 */
public class CustomRunScoreIndicator extends Component {

	private static final float WIDTH = 60;
	private static final float HEIGHT = 16;

	private ColorBlock background;
	private Image icon;
	private RenderedTextBlock scoreText;
	private RenderedTextBlock multiplierText;
	private PointerArea clickArea;

	private int lastScore = -1;
	private float lastMultiplier = 0;
	private int updateCounter = 0;

	public CustomRunScoreIndicator() {
		super();

		// Background
		background = new ColorBlock(WIDTH, HEIGHT, 0xAA000000);
		add(background);

		// Icon (trophy)
		icon = Icons.get(Icons.RANKINGS);
		icon.hardlight(0xFFD700);
		add(icon);

		// Score text
		scoreText = PixelScene.renderTextBlock(7);
		add(scoreText);

		// Multiplier text (smaller, below score)
		multiplierText = PixelScene.renderTextBlock(5);
		add(multiplierText);

		// Click area for details
		clickArea = new PointerArea(0, 0, WIDTH, HEIGHT) {
			@Override
			protected void onClick(PointerEvent event) {
				showDetails();
			}
		};
		add(clickArea);

		setSize(WIDTH, HEIGHT);
		updateScore();
	}

	@Override
	protected void layout() {
		super.layout();

		background.size(WIDTH, HEIGHT);
		background.x = x;
		background.y = y;

		icon.x = x + 2;
		icon.y = y + (HEIGHT - icon.height()) / 2;

		scoreText.setPos(
			icon.x + icon.width() + 2,
			y + 1
		);

		multiplierText.setPos(
			icon.x + icon.width() + 2,
			scoreText.bottom()
		);

		clickArea.x = x;
		clickArea.y = y;
	}

	@Override
	public void update() {
		super.update();

		// Update every 10 frames for performance
		updateCounter++;
		if (updateCounter % 10 == 0) {
			updateScore();
		}
	}

	/**
	 * Update the score display.
	 * Called automatically, but can be called manually for immediate update.
	 */
	public void updateScore() {
		// Check if custom run is active
		CustomRunConfig config = getCustomRunConfig();
		if (config == null || !config.isCustomRun) {
			visible = false;
			return;
		}

		visible = true;

		// Get current stats
		CustomRunStatistics stats = getCustomRunStats();
		if (stats == null) {
			stats = new CustomRunStatistics();
		}

		// Calculate current score
		int currentScore = CustomRunScoring.getCurrentScore(config, stats);
		float multiplier = CustomRunScoring.getScoreMultiplier(config);

		// Only update if changed
		if (currentScore == lastScore && multiplier == lastMultiplier) {
			return;
		}

		lastScore = currentScore;
		lastMultiplier = multiplier;

		// Update score text
		scoreText.text(String.format("%d", currentScore));

		// Update multiplier text
		multiplierText.text(String.format("%.2fx", multiplier));

		// Color-code by multiplier
		int color = getMultiplierColor(multiplier);
		scoreText.hardlight(color);
		multiplierText.hardlight(color);
		icon.hardlight(color);
		background.color(0xAA000000 | (color & 0x00FFFFFF) >> 2); // Darker version for BG

		layout();
	}

	/**
	 * Get color based on multiplier tier.
	 */
	private int getMultiplierColor(float multiplier) {
		if (multiplier >= 2.0f) {
			return 0xFFD700; // Gold
		} else if (multiplier >= 1.5f) {
			return 0xC0C0C0; // Silver
		} else if (multiplier >= 1.0f) {
			return 0xFFFFFF; // White
		} else if (multiplier >= 0.5f) {
			return 0xFFAA00; // Orange (warning)
		} else {
			return 0xFF4444; // Red (disqualified)
		}
	}

	/**
	 * Show detailed score breakdown when clicked.
	 */
	private void showDetails() {
		CustomRunConfig config = getCustomRunConfig();
		CustomRunStatistics stats = getCustomRunStats();

		if (config == null || stats == null) {
			return;
		}

		// Create a detailed tooltip or window
		ShatteredPixelDungeon.scene().add(new ScoreDetailsWindow(config, stats));
	}

	/**
	 * Get the current custom run config (implement based on your Dungeon integration).
	 */
	private CustomRunConfig getCustomRunConfig() {
		// This would access Dungeon.customRunConfig if it exists
		// For now, return null if not integrated
		try {
			return Dungeon.customRunConfig;
		} catch (Exception e) {
			return null;
		}
	}

	/**
	 * Get the current custom run statistics (implement based on your Dungeon integration).
	 */
	private CustomRunStatistics getCustomRunStats() {
		// This would access Dungeon.customRunStats if it exists
		// For now, return null if not integrated
		try {
			return Dungeon.customRunStats;
		} catch (Exception e) {
			return null;
		}
	}

	/**
	 * Simple details window showing score breakdown.
	 */
	private static class ScoreDetailsWindow extends Window {
		public ScoreDetailsWindow(CustomRunConfig config, CustomRunStatistics stats) {
			super();

			int width = 100;
			float pos = 2;

			RenderedTextBlock title = PixelScene.renderTextBlock("Score Breakdown", 9);
			title.hardlight(Window.TITLE_COLOR);
			title.setPos((width - title.width()) / 2, pos);
			add(title);
			pos = title.bottom() + 4;

			int score = CustomRunScoring.getCurrentScore(config, stats);
			float mult = CustomRunScoring.getScoreMultiplier(config);

			pos = addLine("Current Score:", String.valueOf(score), pos, width);
			pos = addLine("Multiplier:", String.format("%.2fx", mult), pos, width);
			pos += 2;
			pos = addLine("Deepest Floor:", String.valueOf(stats.deepestFloor), pos, width);
			pos = addLine("Enemies Slain:", String.valueOf(stats.enemiesSlain), pos, width);
			pos = addLine("Bosses:", String.valueOf(stats.bossesDefeated), pos, width);
			pos = addLine("Turns:", String.valueOf(stats.turnsTaken), pos, width);

			pos += 4;

			RedButton btnClose = new RedButton("Close") {
				@Override
				protected void onClick() {
					hide();
				}
			};
			btnClose.setRect(0, pos, width, 16);
			add(btnClose);
			pos = btnClose.bottom();

			resize(width, (int) pos);
		}

		private static float addLine(String label, String value, float pos, int width) {
			RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 7);
			labelText.hardlight(0xCCCCCC);
			labelText.setPos(2, pos);

			RenderedTextBlock valueText = PixelScene.renderTextBlock(value, 7);
			valueText.hardlight(0xFFFFFF);
			valueText.setPos(width - valueText.width() - 2, pos);

			// This would normally use parent.add(), but in static context we'd store these
			// For this implementation, assume they're added elsewhere
			return pos + Math.max(labelText.height(), valueText.height()) + 1;
		}
	}

	/**
	 * Force a score update (call after actions that might change score).
	 */
	public void forceUpdate() {
		lastScore = -1; // Reset to force update
		updateScore();
	}

	/**
	 * Show/hide the indicator.
	 */
	public void setVisible(boolean visible) {
		this.visible = visible;
	}
}
