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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * HUD component that displays turn count and active turn-limit progress.
 * Gated on Custom Mode and uses canonical CustomizerSettings.getTurnLimitTurns().
 */
public class TurnTimerIndicator extends Component {

	private static final float MIN_WIDTH = 52f;
	private static final float HEIGHT = 10f;

	private ColorBlock background;
	private RenderedTextBlock turnText;

	private int lastTurnCount = -1;
	private int lastTurnLimit = -1;
	private int updateCounter = 0;

	public TurnTimerIndicator() {
		super();

		background = new ColorBlock(MIN_WIDTH, HEIGHT, 0xBB000000);
		add(background);

		turnText = PixelScene.renderTextBlock(6);
		add(turnText);

		setSize(MIN_WIDTH, HEIGHT);
		updateTurns();
	}

	@Override
	protected void layout() {
		super.layout();

		float w = Math.max(width > 0 ? width : MIN_WIDTH, turnText.width() + 6f);
		float h = height > 0 ? height : HEIGHT;

		background.size(w, h);
		background.x = x;
		background.y = y;

		turnText.setPos(
				x + (w - turnText.width()) / 2f,
				y + (h - turnText.height()) / 2f);
		PixelScene.align(turnText);
	}

	@Override
	public void update() {
		super.update();

		if (!isEnabled()) {
			visible = false;
			return;
		}

		visible = true;

		updateCounter++;
		if (updateCounter % 10 == 0) {
			updateTurns();
		}
	}

	private static boolean isEnabled() {
		return SPDSettings.customMode() && !SPDSettings.moddedMode()
				&& CustomizerSettings.getBooleanSafe(CustomizerSettings.KEY_TURN_TIMER_DISPLAY, false);
	}

	/**
	 * Update the turn display immediately.
	 */
	public void updateTurns() {
		if (!isEnabled()) {
			visible = false;
			return;
		}

		visible = true;

		int currentTurns = Dungeon.turnCount;
		int turnLimit = CustomizerSettings.getTurnLimitTurns();

		if (currentTurns == lastTurnCount && turnLimit == lastTurnLimit) {
			return;
		}

		lastTurnCount = currentTurns;
		lastTurnLimit = turnLimit;

		if (turnLimit > 0) {
			turnText.text(String.format(Locale.ROOT, "T:%d/%d", currentTurns, turnLimit));
		} else {
			turnText.text(String.format(Locale.ROOT, "Turns: %d", currentTurns));
		}

		int color = getTurnColor(currentTurns, turnLimit);
		turnText.hardlight(color);
		background.color(darkenForBackground(color));

		layout();
	}

	private static int getTurnColor(int currentTurns, int turnLimit) {
		if (turnLimit <= 0) {
			return 0xFFFFFF;
		}

		int remaining = turnLimit - currentTurns;
		if (remaining <= 100) {
			return 0xFF4444; // Critical
		} else if (remaining <= 500) {
			return 0xFFCC44; // Warning
		} else {
			return 0xFFFFFF; // Safe
		}
	}

	private static int darkenForBackground(int rgb) {
		int r = ((rgb >> 16) & 0xFF) >> 2;
		int g = ((rgb >> 8) & 0xFF) >> 2;
		int b = (rgb & 0xFF) >> 2;
		return 0xBB000000 | (r << 16) | (g << 8) | b;
	}

	public void forceUpdate() {
		lastTurnCount = -1;
		lastTurnLimit = -1;
		updateTurns();
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}
}
