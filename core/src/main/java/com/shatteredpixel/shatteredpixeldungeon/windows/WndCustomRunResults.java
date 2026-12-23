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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunRewards;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunStatistics;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AchievementsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Display-only post-run results window built on WndCustomizationBase.
 * Shows final computed score, chaos multiplier, run stats, achievements earned,
 * and quick links to Leaderboard, Rewards, and Active Randomizations.
 *
 * Intentionally performs ZERO side effects (no awardPoints / submitScore mutations).
 */
public class WndCustomRunResults extends WndCustomizationBase {

	private final CustomRunConfig config;
	private final CustomRunStatistics stats;
	private final boolean victory;

	public WndCustomRunResults(CustomRunConfig config, CustomRunStatistics stats, boolean victory) {
		super(victory ? ((stats != null && stats.ascended) ? "ASCENDED!" : "VICTORY!") : "RUN ENDED",
				victory ? Icons.RANKINGS : Icons.SKULL);
		this.config = config;
		this.stats = stats != null ? stats : new CustomRunStatistics();
		this.victory = victory;
		initUI();
	}

	@Override
	protected boolean requiresCustomMode() {
		return false;
	}

	@Override
	protected boolean showResetButton() {
		return false;
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 300;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected int getModifiedCount() {
		if (config != null && config.randomization != null) {
			return config.randomization.getActiveCount();
		}
		return 0;
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		int finalScore = 0;
		float multiplier = 1.0f;
		if (config != null) {
			finalScore = CustomRunScoring.calculateScore(config, stats, victory);
			multiplier = config.isRandomizerRun
					? CustomRunScoring.getRandomizationMultiplier(config)
					: CustomRunScoring.getScoreMultiplier(config);
		}

		// === HERO SCORE CARD ===
		int accentColor = victory ? 0xFFFFCC44 : (finalScore > 0 ? 0xFFBB77FF : 0xFFFF5555);
		float cardH = 44f;

		ColorBlock scoreBg = new ColorBlock(cw, cardH, 0xCC1E1430);
		scoreBg.x = px;
		scoreBg.y = y;
		content.add(scoreBg);

		ColorBlock accent = new ColorBlock(3f, cardH, accentColor);
		accent.x = px;
		accent.y = y;
		content.add(accent);

		String outcomeStr = stats.ascended ? "ASCENDED VICTORY" : (victory ? "VICTORY" : "RUN ENDED");
		RenderedTextBlock outcomeTxt = PixelScene.renderTextBlock(outcomeStr, 6);
		outcomeTxt.hardlight(accentColor);
		outcomeTxt.setPos(px + (cw - outcomeTxt.width()) / 2f, y + 4f);
		PixelScene.align(outcomeTxt);
		content.add(outcomeTxt);

		RenderedTextBlock scoreVal = PixelScene.renderTextBlock(String.valueOf(finalScore), isCompact() ? 12 : 14);
		scoreVal.hardlight(finalScore > 0 ? 0xFFFFD700 : 0xFFFF5555);
		scoreVal.setPos(px + (cw - scoreVal.width()) / 2f, outcomeTxt.bottom() + 2f);
		PixelScene.align(scoreVal);
		content.add(scoreVal);

		String multStr = String.format(Locale.ROOT, "Multiplier: %.2fx", multiplier);
		if (config != null && config.randomization != null && config.isRandomizerRun) {
			multStr += " \u2022 Chaos " + config.randomization.getChaosPercentage() + "%";
		}
		RenderedTextBlock multTxt = PixelScene.renderTextBlock(multStr, 6);
		multTxt.hardlight(multiplier >= 1.5f ? 0xFFFFCC44 : 0xFFCCCCCC);
		multTxt.setPos(px + (cw - multTxt.width()) / 2f, scoreVal.bottom() + 1f);
		PixelScene.align(multTxt);
		content.add(multTxt);

		y += cardH + 6f;

		// === POINTS SUMMARY (read-only) ===
		if (finalScore > 0) {
			int available = CustomRunRewards.getAvailablePoints();
			y = addInfoBanner(content, y,
					"Score value: " + finalScore + " pts  \u2022  Balance: " + available + " pts",
					0xFF55FF88);
		} else {
			y = addInfoBanner(content, y,
					"No score recorded (run disqualified or zero progress).",
					0xFFFF6666);
		}

		// === STATS BREAKDOWN ===
		y = addSectionHeader(content, y + 1f, Icons.STATS, "RUN STATISTICS");
		y = addStatRow(content, y, px, cw, "Deepest Floor", String.valueOf(stats.deepestFloor));
		y = addStatRow(content, y, px, cw, "Enemies Slain", String.valueOf(stats.enemiesSlain));
		y = addStatRow(content, y, px, cw, "Bosses Defeated", String.valueOf(stats.bossesDefeated));
		y = addStatRow(content, y, px, cw, "Gold Collected", String.valueOf(stats.goldCollected));
		y = addStatRow(content, y, px, cw, "Turns Taken", String.valueOf(stats.turnsTaken));
		y = addStatRow(content, y, px, cw, "Duration", stats.getFormattedDuration());
		if (Dungeon.seed > 0 && Dungeon.seed < DungeonSeed.TOTAL_SEEDS) {
			y = addStatRow(content, y, px, cw, "Seed", DungeonSeed.convertToCode(Dungeon.seed));
		}
		y += 4f;

		// === REAL NEWLY UNLOCKED ACHIEVEMENTS ===
		List<Achievement> earnedList = new ArrayList<>();
		if (stats.newlyUnlockedAchievementIds != null) {
			for (String id : stats.newlyUnlockedAchievementIds) {
				Achievement a = Achievement.getById(id);
				if (a != null && !earnedList.contains(a)) {
					earnedList.add(a);
				}
			}
		}

		if (!earnedList.isEmpty()) {
			y = addSectionHeader(content, y, Icons.BADGES,
					"ACHIEVEMENTS UNLOCKED (" + earnedList.size() + ")");
			for (Achievement ach : earnedList) {
				y = addAchievementRow(content, y, px, cw, ach);
			}
			y += 3f;
		}

		// === NAVIGATION BUTTONS ===
		final String cfgHash = config != null ? config.generateConfigHash() : null;
		y = addTwoButtonRow(content, y,
				"Leaderboard", () -> showModal(new WndLeaderboard(null, cfgHash)),
				"Rewards", () -> showModal(new WndRewards()));

		y = addButtonRow(content, y, "View All Achievements", 0xFFFFD700,
				() -> showModal(new WndAchievements()));

		if (config != null && config.randomization != null && config.randomization.hasAnyRandomization()) {
			y = addButtonRow(content, y, "View Active Randomizations", 0xFFBB77FF,
					() -> showModal(new WndActiveRandomizations(config, Dungeon.seed)));
		}

		return y + 4f;
	}

	private float addStatRow(Component content, float y, float px, float cw, String label, String value) {
		ColorBlock bg = new ColorBlock(cw, 13f, 0x55181028);
		bg.x = px;
		bg.y = y;
		content.add(bg);

		RenderedTextBlock l = PixelScene.renderTextBlock(label, 6);
		l.hardlight(0xFFCCCCCC);
		l.setPos(px + 5f, y + (13f - l.height()) / 2f);
		PixelScene.align(l);
		content.add(l);

		RenderedTextBlock v = PixelScene.renderTextBlock(value, 6);
		v.hardlight(0xFFFFFFFF);
		v.setPos(px + cw - v.width() - 5f, y + (13f - v.height()) / 2f);
		PixelScene.align(v);
		content.add(v);

		return y + 14f;
	}

	private float addAchievementRow(Component content, float y, float px, float cw, Achievement ach) {
		int diffColor = ach.getDifficultyColor() | 0xFF000000;
		float rowH = 18f;

		ColorBlock bg = new ColorBlock(cw, rowH, 0x88282010);
		bg.x = px;
		bg.y = y;
		content.add(bg);

		ColorBlock accent = new ColorBlock(3f, rowH, diffColor);
		accent.x = px;
		accent.y = y;
		content.add(accent);

		Image ic = AchievementsScene.scaledIcon(AchievementsScene.iconForCategory(ach.category), 11f);
		ic.hardlight(0xFFFFD700);
		ic.x = px + 6f;
		ic.y = y + (rowH - ic.height()) / 2f;
		PixelScene.align(ic);
		content.add(ic);

		RenderedTextBlock pts = PixelScene.renderTextBlock("+" + ach.getPoints() + " pts", 6);
		pts.hardlight(0xFFFFCC44);
		pts.setPos(px + cw - pts.width() - 4f, y + (rowH - pts.height()) / 2f);
		PixelScene.align(pts);
		content.add(pts);

		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(ach.displayName, 7);
		float maxNameW = Math.max(30f, pts.left() - (ic.x + ic.width() + 4f) - 4f);
		if (nameTxt.width() > maxNameW) {
			nameTxt.maxWidth((int) maxNameW);
		}
		nameTxt.hardlight(0xFFFFD700);
		nameTxt.setPos(ic.x + ic.width() + 4f, y + (rowH - nameTxt.height()) / 2f);
		PixelScene.align(nameTxt);
		content.add(nameTxt);

		PointerArea tap = new PointerArea(px, y, cw, rowH) {
			@Override
			protected void onClick(PointerEvent event) {
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				showModal(new WndAchievementDetail(ach));
			}
		};
		tap.blockLevel = PointerArea.NEVER_BLOCK;
		content.add(tap);

		return y + rowH + 2f;
	}
}
