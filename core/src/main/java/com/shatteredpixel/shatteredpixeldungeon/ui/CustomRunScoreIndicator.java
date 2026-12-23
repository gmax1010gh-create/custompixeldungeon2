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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunStatistics;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndActiveRandomizations;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Compact in-game HUD pill shown ONLY during active Randomizer runs.
 * Dynamically sizes width to fit wide scores cleanly, stands 18px tall,
 * and opens WndActiveRandomizations on tap.
 */
public class CustomRunScoreIndicator extends Component {

	private static final float MIN_WIDTH = 48f;
	private static final float HEIGHT = 18f;

	private ColorBlock background;
	private ColorBlock accentStripe;
	private Image icon;
	private RenderedTextBlock scoreText;
	private RenderedTextBlock multiplierText;
	private PointerArea clickArea;

	private int lastScore = Integer.MIN_VALUE;
	private float lastMultiplier = -1f;
	private int lastChaos = -1;
	private int updateCounter = 0;

	public CustomRunScoreIndicator() {
		super();

		background = new ColorBlock(MIN_WIDTH, HEIGHT, 0xCC1E1430);
		add(background);

		accentStripe = new ColorBlock(2f, HEIGHT, 0xFFBB77FF);
		add(accentStripe);

		icon = Icons.get(Icons.SHUFFLE);
		if (icon.height() > 11f) {
			icon.scale.set(11f / icon.height());
		}
		icon.hardlight(0xFFBB77FF);
		add(icon);

		scoreText = PixelScene.renderTextBlock(6);
		add(scoreText);

		multiplierText = PixelScene.renderTextBlock(5);
		add(multiplierText);

		clickArea = new PointerArea(0, 0, MIN_WIDTH, HEIGHT) {
			@Override
			protected void onClick(PointerEvent event) {
				if (Dungeon.isRandomizerRun()) {
					WndCustomizationBase.showModal(new WndActiveRandomizations());
				}
			}
		};
		add(clickArea);

		setSize(MIN_WIDTH, HEIGHT);
		updateScore();
	}

	@Override
	protected void layout() {
		super.layout();

		float textW = Math.max(scoreText.width(), multiplierText.width());
		float dynW = Math.max(MIN_WIDTH, 2f + 4f + icon.width() + 3f + textW + 5f);
		float drawW = width > 0 ? Math.max(dynW, width) : dynW;

		background.x = x;
		background.y = y;
		background.size(drawW, HEIGHT);

		accentStripe.x = x;
		accentStripe.y = y;
		accentStripe.size(2f, HEIGHT);

		icon.x = x + 4f;
		icon.y = y + (HEIGHT - icon.height()) / 2f;
		PixelScene.align(icon);

		float textX = icon.x + icon.width() + 3f;
		float totalTextH = scoreText.height() + 1f + multiplierText.height();
		float textY = y + (HEIGHT - totalTextH) / 2f;

		scoreText.setPos(textX, textY);
		PixelScene.align(scoreText);

		multiplierText.setPos(textX, scoreText.bottom() + 1f);
		PixelScene.align(multiplierText);

		clickArea.x = x;
		clickArea.y = y;
		clickArea.width = drawW;
		clickArea.height = HEIGHT;

		this.width = drawW;
		this.height = HEIGHT;
	}

	@Override
	public void update() {
		super.update();
		updateCounter++;
		if (updateCounter % 15 == 0) {
			updateScore();
		}
	}

	public void updateScore() {
		if (!Dungeon.isRandomizerRun()) {
			visible = false;
			active = false;
			return;
		}

		CustomRunConfig config = Dungeon.customRunConfig;
		if (config == null || config.randomization == null) {
			visible = false;
			active = false;
			return;
		}

		visible = true;
		active = true;

		CustomRunStatistics stats = Dungeon.customRunStats;
		int currentScore = stats != null ? CustomRunScoring.getCurrentScore(config, stats) : 0;
		float multiplier = CustomRunScoring.getRandomizationMultiplier(config);
		int chaosPct = config.randomization.getChaosPercentage();

		if (currentScore == lastScore
				&& Math.abs(multiplier - lastMultiplier) < 0.005f
				&& chaosPct == lastChaos) {
			return;
		}

		lastScore = currentScore;
		lastMultiplier = multiplier;
		lastChaos = chaosPct;

		int tierColor = config.randomization.getChaosTierColor();

		scoreText.text(String.valueOf(currentScore));
		scoreText.hardlight(0xFFFFCC44);

		multiplierText.text(String.format(Locale.ROOT, "%.2fx \u2022 %d%%", multiplier, chaosPct));
		multiplierText.hardlight(tierColor);

		accentStripe.color(tierColor);
		icon.hardlight(tierColor);

		layout();
	}

	public void forceUpdate() {
		lastScore = Integer.MIN_VALUE;
		updateScore();
	}

	public void alpha(float value) {
		background.alpha(0.8f * value);
		accentStripe.alpha(value);
		icon.alpha(value);
		scoreText.alpha(value);
		multiplierText.alpha(value);
	}
}
