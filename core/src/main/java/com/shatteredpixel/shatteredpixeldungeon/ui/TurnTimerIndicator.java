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
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * HUD component that displays turn count and time trial information.
 * Shows turn count with color-coded warnings when approaching turn limit.
 */
public class TurnTimerIndicator extends Component {

	private static final float WIDTH = 60;
	private static final float HEIGHT = 10;

	private ColorBlock background;
	private RenderedTextBlock turnText;

	private int lastTurnCount = -1;
	private int updateCounter = 0;

	public TurnTimerIndicator() {
		super();

		// Background
		background = new ColorBlock(WIDTH, HEIGHT, 0xAA000000);
		add(background);

		// Turn text
		turnText = PixelScene.renderTextBlock(6);
		add(turnText);

		setSize(WIDTH, HEIGHT);
		updateTurns();
	}

	@Override
	protected void layout() {
		super.layout();

		background.size(WIDTH, HEIGHT);
		background.x = x;
		background.y = y;

		turnText.setPos(
			x + (WIDTH - turnText.width()) / 2,
			y + (HEIGHT - turnText.height()) / 2
		);
	}

	@Override
	public void update() {
		super.update();

		// Check if turn timer display is enabled
		if (!CustomizerSettings.getBooleanSafe(CustomizerSettings.KEY_TURN_TIMER_DISPLAY, false)) {
			visible = false;
			return;
		}

		visible = true;

		// Update every 10 frames for performance
		updateCounter++;
		if (updateCounter % 10 == 0) {
			updateTurns();
		}
	}

	/**
	 * Update the turn display.
	 * Called automatically, but can be called manually for immediate update.
	 */
	public void updateTurns() {
		// Check if turn timer display is enabled
		if (!CustomizerSettings.getBooleanSafe(CustomizerSettings.KEY_TURN_TIMER_DISPLAY, false)) {
			visible = false;
			return;
		}

		visible = true;

		// Get current turn count
		int currentTurns = Dungeon.turnCount;

		// Only update if changed
		if (currentTurns == lastTurnCount) {
			return;
		}

		lastTurnCount = currentTurns;

		// Get turn limit
		int turnLimit = SPDSettings.getInt(CustomizerSettings.KEY_TURN_LIMIT, 0);

		// Update turn text
		if (turnLimit > 0) {
			int remaining = turnLimit - currentTurns;
			turnText.text(String.format("Turns: %d/%d", currentTurns, turnLimit));
		} else {
			turnText.text(String.format("Turns: %d", currentTurns));
		}

		// Color-code by remaining turns
		int color = getTurnColor(currentTurns, turnLimit);
		turnText.hardlight(color);
		background.color(0xAA000000 | ((color & 0xFF0000) >> 1) | ((color & 0x00FF00) >> 1) | ((color & 0x0000FF) >> 1));

		layout();
	}

	/**
	 * Get color based on remaining turns.
	 */
	private int getTurnColor(int currentTurns, int turnLimit) {
		if (turnLimit <= 0) {
			return 0xFFFFFF; // White (no limit)
		}

		int remaining = turnLimit - currentTurns;

		if (remaining < 100) {
			return 0xFF4444; // Red (critical)
		} else if (remaining < 500) {
			return 0xFFAA00; // Yellow (warning)
		} else {
			return 0xFFFFFF; // White (safe)
		}
	}

	/**
	 * Force a turn update (call after actions that might change turn count).
	 */
	public void forceUpdate() {
		lastTurnCount = -1; // Reset to force update
		updateTurns();
	}

	/**
	 * Show/hide the indicator.
	 */
	public void setVisible(boolean visible) {
		this.visible = visible;
	}
}
