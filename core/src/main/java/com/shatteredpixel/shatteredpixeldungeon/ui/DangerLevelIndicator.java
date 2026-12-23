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

/**
 * Compact HUD danger-level badge showing current combat danger (1-5).
 * Gated on Custom Mode and hidden when danger level is 0 (safe).
 */
public class DangerLevelIndicator extends Component {

	private static final float WIDTH = 14f;
	private static final float HEIGHT = 14f;

	private ColorBlock border;
	private ColorBlock fill;
	private RenderedTextBlock label;
	private int lastDangerLevel = -1;

	public DangerLevelIndicator() {
		super();

		border = new ColorBlock(WIDTH, HEIGHT, 0xCC111111);
		add(border);

		fill = new ColorBlock(WIDTH - 2, HEIGHT - 2, 0xFF000000);
		add(fill);

		label = PixelScene.renderTextBlock("!", 7);
		add(label);

		setSize(WIDTH, HEIGHT);
		visible = false;
	}

	@Override
	protected void layout() {
		super.layout();
		border.size(WIDTH, HEIGHT);
		border.x = x;
		border.y = y;

		fill.size(WIDTH - 2, HEIGHT - 2);
		fill.x = x + 1;
		fill.y = y + 1;

		label.setPos(
				x + (WIDTH - label.width()) / 2f,
				y + (HEIGHT - label.height()) / 2f);
		PixelScene.align(label);
	}

	@Override
	public void update() {
		super.update();

		if (!SPDSettings.customMode() || SPDSettings.moddedMode() || !CustomizerSettings.isDangerIndicatorsEnabled()) {
			visible = false;
			return;
		}

		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) {
			visible = false;
			return;
		}

		int dangerLevel = Dungeon.hero.getDangerLevel();
		if (dangerLevel <= 0) {
			visible = false;
			lastDangerLevel = 0;
			return;
		}

		visible = true;

		if (dangerLevel != lastDangerLevel) {
			lastDangerLevel = dangerLevel;

			int fillColor;
			String glyph;
			switch (dangerLevel) {
				case 1:
					fillColor = 0xCC228833; // Green - caution
					glyph = "1";
					break;
				case 2:
					fillColor = 0xCCAA9900; // Yellow - warning
					glyph = "2";
					break;
				case 3:
					fillColor = 0xCCCC6600; // Orange - danger
					glyph = "!";
					break;
				case 4:
					fillColor = 0xCCDD3300; // Red-orange - high danger
					glyph = "!";
					break;
				case 5:
				default:
					fillColor = 0xCCDD0000; // Red - critical
					glyph = "!!";
					break;
			}

			fill.color(fillColor);
			label.text(glyph);
			label.hardlight(0xFFFFFF);
			layout();
		}
	}
}
