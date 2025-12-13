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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunLeaderboard;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunRewards;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunStatistics;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/**
 * Post-run results screen showing final score, stats, and rewards.
 * Displayed after a custom run ends (win or loss).
 */
public class WndCustomRunResults extends Window {

	private static final int GAP = 4;
	private int w;  // Window width (responsive)
	private int h;  // Window height (responsive)

	public WndCustomRunResults(CustomRunConfig config, CustomRunStatistics stats, String heroClass) {
		super();

		// CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
		Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

		// Calculate responsive window size with safe insets
		RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
		RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		all.left = blk.left;
		all.right = blk.right;
		RectF scaled = all.scale(1f / PixelScene.defaultZoom);
		int availW = (int) (cam.width - scaled.left - scaled.right);
		int availH = (int) (cam.height - scaled.top - scaled.bottom);
		w = (int) (availW * 0.90f);
		h = (int) (availH * 0.90f);
		resize(w, h);

		float pos = 2;

		// Calculate final score
		int finalScore = CustomRunScoring.calculateRunScore(config, stats);
		float multiplier = CustomRunScoring.getScoreMultiplier(config);

		// Award points and submit to leaderboard
		if (finalScore > 0) {
			CustomRunRewards.awardPoints(finalScore, stats.gameWon);
			CustomRunLeaderboard.submitScore(finalScore, config, stats, heroClass);
		}

		// === TITLE ===
		String titleText = stats.ascended ? "ASCENDED!" : stats.gameWon ? "VICTORY!" : "RUN ENDED";
		RenderedTextBlock title = PixelScene.renderTextBlock(titleText, 12);
		title.hardlight(stats.gameWon ? SHPX_COLOR : TITLE_COLOR);
		title.setPos((w - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + GAP;

		// === FINAL SCORE (Large, prominent) ===
		ColorBlock scoreBg = new ColorBlock(w - 8, 32, 0xFF1A1A1A);
		scoreBg.x = 4;
		scoreBg.y = pos;
		add(scoreBg);

		RenderedTextBlock scoreLabel = PixelScene.renderTextBlock("FINAL SCORE", 7);
		scoreLabel.hardlight(0xCCCCCC);
		scoreLabel.setPos((w - scoreLabel.width()) / 2, pos + 2);
		add(scoreLabel);

		RenderedTextBlock scoreValue = PixelScene.renderTextBlock(String.valueOf(finalScore), 14);
		if (finalScore > 0) {
			scoreValue.hardlight(0xFFD700); // Gold
		} else {
			scoreValue.hardlight(0xFF4444); // Red
		}
		scoreValue.setPos((w - scoreValue.width()) / 2, scoreLabel.bottom() + 1);
		add(scoreValue);

		pos = scoreBg.y + scoreBg.height() + GAP;

		// === MULTIPLIER ===
		String multText = String.format("Difficulty Multiplier: %.2fx", multiplier);
		RenderedTextBlock multLabel = PixelScene.renderTextBlock(multText, 7);
		multLabel.hardlight(multiplier >= 1.5f ? 0xFFD700 : 0xFFFFFF);
		multLabel.setPos((w - multLabel.width()) / 2, pos);
		add(multLabel);
		pos = multLabel.bottom() + GAP + 2;

		// === STATS BREAKDOWN ===
		RenderedTextBlock statsTitle = PixelScene.renderTextBlock("Run Statistics", 8);
		statsTitle.hardlight(TITLE_COLOR);
		statsTitle.setPos(0, pos);
		add(statsTitle);
		pos = statsTitle.bottom() + 2;

		pos = addStatLine("Deepest Floor:", String.valueOf(stats.deepestFloor), pos);
		pos = addStatLine("Enemies Slain:", String.valueOf(stats.enemiesSlain), pos);
		pos = addStatLine("Bosses Defeated:", String.valueOf(stats.bossesDefeated), pos);
		pos = addStatLine("Gold Collected:", String.valueOf(stats.goldCollected), pos);
		pos = addStatLine("Time:", stats.getFormattedDuration(), pos);
		pos = addStatLine("Turns:", String.valueOf(stats.turnsTaken), pos);

		pos += GAP;

		// === ACHIEVEMENTS EARNED ===
		if (stats.noDamageTaken && stats.gameWon) {
			pos = addAchievementBadge("Flawless Victory!", pos);
		}
		if (stats.noMobsKilled && stats.gameWon) {
			pos = addAchievementBadge("Pacifist Run!", pos);
		}
		if (stats.noUpgradesUsed && stats.gameWon) {
			pos = addAchievementBadge("No Upgrades!", pos);
		}
		if (stats.speedRunUnderXTurns(3000)) {
			pos = addAchievementBadge("Speed Demon!", pos);
		}

		pos += GAP;

		// === POINTS AWARDED ===
		if (finalScore > 0) {
			int availablePoints = CustomRunRewards.getAvailablePoints();
			RenderedTextBlock pointsText = PixelScene.renderTextBlock(
				String.format("+%d Points Earned!", finalScore), 8
			);
			pointsText.hardlight(0x00FF00); // Green
			pointsText.setPos((w - pointsText.width()) / 2, pos);
			add(pointsText);
			pos = pointsText.bottom() + 1;

			RenderedTextBlock totalText = PixelScene.renderTextBlock(
				String.format("Total Available: %d", availablePoints), 7
			);
			totalText.hardlight(0xCCCCCC);
			totalText.setPos((w - totalText.width()) / 2, pos);
			add(totalText);
			pos = totalText.bottom() + GAP + 2;
		} else {
			RenderedTextBlock disqualText = PixelScene.renderTextBlock(
				"Run Disqualified - No Points", 7
			);
			disqualText.hardlight(0xFF4444);
			disqualText.setPos((w - disqualText.width()) / 2, pos);
			add(disqualText);
			pos = disqualText.bottom() + GAP + 2;
		}

		// === BUTTONS ===
		int btnHeight = AccessibilityConstants.getButtonHeight();
		RedButton btnLeaderboard = new RedButton("View Leaderboard") {
			@Override
			protected void onClick() {
				hide();
				ShatteredPixelDungeon.scene().add(new WndLeaderboard());
			}
		};
		btnLeaderboard.setRect(0, pos, w, btnHeight);
		add(btnLeaderboard);
		pos = btnLeaderboard.bottom() + 1;

		RedButton btnRewards = new RedButton("View Rewards") {
			@Override
			protected void onClick() {
				hide();
				ShatteredPixelDungeon.scene().add(new WndRewards());
			}
		};
		btnRewards.setRect(0, pos, w, btnHeight);
		add(btnRewards);
		pos = btnRewards.bottom() + 1;

		RedButton btnClose = new RedButton("Close") {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnClose.setRect(0, pos, w, btnHeight);
		add(btnClose);
	}

	private float addStatLine(String label, String value, float pos) {
		RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 7);
		labelText.hardlight(0xCCCCCC);
		labelText.setPos(4, pos);
		add(labelText);

		RenderedTextBlock valueText = PixelScene.renderTextBlock(value, 7);
		valueText.hardlight(0xFFFFFF);
		valueText.setPos(w - valueText.width() - 4, pos);
		add(valueText);

		return Math.max(labelText.bottom(), valueText.bottom()) + 1;
	}

	private float addAchievementBadge(String text, float pos) {
		ColorBlock badgeBg = new ColorBlock(w - 8, 14, 0xFF2A2A2A);
		badgeBg.x = 4;
		badgeBg.y = pos;
		add(badgeBg);

		Image icon = Icons.get(Icons.TALENT);
		icon.hardlight(0xFFD700);
		icon.x = 6;
		icon.y = pos + 2;
		add(icon);

		RenderedTextBlock badgeText = PixelScene.renderTextBlock(text, 7);
		badgeText.hardlight(0xFFD700);
		badgeText.setPos(icon.x + icon.width() + 2, pos + 3);
		add(badgeText);

		return badgeBg.y + badgeBg.height() + 1;
	}
}
