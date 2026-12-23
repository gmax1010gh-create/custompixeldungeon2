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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AchievementsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Detail inspection modal for a single Achievement, styled like SPD's WndBadge
 * inside the responsive WndCustomizationBase frame.
 */
public class WndAchievementDetail extends WndCustomizationBase {

	private final Achievement achievement;

	public WndAchievementDetail(Achievement achievement) {
		super(achievement != null && achievement.isSecret() && !AchievementUnlock.isUnlocked(achievement)
						? "SECRET"
						: "ACHIEVEMENT",
				Icons.BADGES);
		this.achievement = achievement;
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
		return 230;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 220;
	}

	@Override
	protected int getModifiedCount() {
		return 0;
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		if (achievement == null) return 0f;

		float px = padX();
		float cw = contentWidth();
		float y = 6f;

		boolean unlocked = AchievementUnlock.isUnlocked(achievement);
		boolean hideSecret = achievement.isSecret() && !unlocked;
		int diffColor = achievement.getDifficultyColor() | 0xFF000000;
		Achievement.Progress prog = AchievementUnlock.getProgress(
				achievement, Dungeon.customRunStats, Dungeon.customRunConfig);

		// === HERO TROPHY CARD ===
		float heroPad = 8f;
		Icons catIc = hideSecret ? Icons.INFO : AchievementsScene.iconForCategory(achievement.category);
		Image icon = AchievementsScene.scaledIcon(catIc, 28f);
		if (unlocked) {
			icon.hardlight(0xFFFFD700);
		} else {
			icon.brightness(0.45f);
		}

		float heroBoxH = icon.height() + heroPad * 2f;
		ColorBlock heroBg = new ColorBlock(cw, heroBoxH, unlocked ? 0xCC1E281E : 0xCC1E1830);
		heroBg.x = px;
		heroBg.y = y;
		content.add(heroBg);

		ColorBlock topStripe = new ColorBlock(cw, 2f, diffColor);
		topStripe.x = px;
		topStripe.y = y;
		content.add(topStripe);

		icon.x = px + (cw - icon.width()) / 2f;
		icon.y = y + heroPad;
		PixelScene.align(icon);
		content.add(icon);

		if (unlocked) {
			// Subtle glow badge & SPD sparkle burst
			Image checkBadge = AchievementsScene.scaledIcon(Icons.CHECKED, 11f);
			checkBadge.hardlight(0xFF66FF88);
			checkBadge.x = icon.x + icon.width() - 2f;
			checkBadge.y = icon.y + icon.height() - checkBadge.height() + 2f;
			PixelScene.align(checkBadge);
			content.add(checkBadge);

			Speck star = new Speck();
			star.reset(0, icon.x + icon.width() * 0.3f, icon.y + icon.height() * 0.3f, Speck.DISCOVER);
			content.add(star);
		}

		y += heroBoxH + 6f;

		// === TITLE ===
		RenderedTextBlock titleTxt = PixelScene.renderTextBlock(
				hideSecret ? "???" : achievement.displayName, isCompact() ? 9 : 10);
		titleTxt.maxWidth((int) cw);
		titleTxt.align(RenderedTextBlock.CENTER_ALIGN);
		titleTxt.hardlight(unlocked ? 0xFFFFD700 : 0xFFD0CADE);
		titleTxt.setPos(px + (cw - titleTxt.width()) / 2f, y);
		PixelScene.align(titleTxt);
		content.add(titleTxt);
		y = titleTxt.bottom() + 6f;

		// === CATEGORY / DIFFICULTY / POINTS PILLS ===
		String catLabel = achievement.category;
		String diffLabel = AchievementsScene.difficultyLabel(achievement.difficulty);
		String ptsLabel = "+" + achievement.getPoints() + " pts";

		float pillGap = 3f;
		float pillH = 14f;
		float pw = (cw - pillGap * 2f) / 3f;
		addPill(content, px, y, pw, pillH, catLabel, 0xFFCCC6DD, 0x88241C38);
		addPill(content, px + pw + pillGap, y, pw, pillH, diffLabel, diffColor, 0x88241C38);
		addPill(content, px + (pw + pillGap) * 2f, y, cw - (pw + pillGap) * 2f, pillH,
				ptsLabel, 0xFFFFCC44, 0x882B2214);
		y += pillH + 7f;

		// === DESCRIPTION / SECRET HINT ===
		String descStr = hideSecret ? AchievementsScene.safeHint(achievement) : achievement.description;
		RenderedTextBlock descTxt = PixelScene.renderTextBlock(descStr, 7);
		descTxt.maxWidth((int) (cw - 8f));
		descTxt.align(RenderedTextBlock.CENTER_ALIGN);
		descTxt.hardlight(hideSecret ? 0xFFB8A8D8 : (unlocked ? 0xFFEEEEEE : 0xFFCCCCCC));

		float descBoxH = descTxt.height() + 10f;
		ColorBlock descBg = new ColorBlock(cw, descBoxH, 0x55120E1E);
		descBg.x = px;
		descBg.y = y;
		content.add(descBg);

		descTxt.setPos(px + (cw - descTxt.width()) / 2f, y + 5f);
		PixelScene.align(descTxt);
		content.add(descTxt);
		y += descBoxH + 7f;

		// === LIVE PROGRESS BAR ===
		if (prog != null && prog.target > 1) {
			y = addSectionHeader(content, y, Icons.STATS, "PROGRESS");

			String pLabel = prog.label();
			RenderedTextBlock pTxt = PixelScene.renderTextBlock(pLabel, 7);
			pTxt.hardlight(unlocked ? 0xFF66FF88 : 0xFFFFFFFF);
			pTxt.setPos(px + (cw - pTxt.width()) / 2f, y);
			PixelScene.align(pTxt);
			content.add(pTxt);
			y = pTxt.bottom() + 3f;

			float barH = 7f;
			ColorBlock barBg = new ColorBlock(cw, barH, 0xFF2B243D);
			barBg.x = px;
			barBg.y = y;
			content.add(barBg);

			float frac = unlocked ? 1f : prog.fraction();
			if (frac > 0f) {
				ColorBlock barFill = new ColorBlock(Math.min(cw, cw * frac), barH, unlocked ? 0xFF55CC66 : diffColor);
				barFill.x = px;
				barFill.y = y;
				content.add(barFill);
			}
			y += barH + 7f;
		}

		// === UNLOCK STATUS ===
		if (unlocked) {
			long ts = AchievementUnlock.getUnlockedTimestamp(achievement);
			String mode = AchievementsScene.formatMode(AchievementUnlock.getUnlockedMode(achievement));
			StringBuilder status = new StringBuilder("Unlocked");
			String fullDate = formatFullDate(ts);
			if (!fullDate.isEmpty()) {
				status.append(" on ").append(fullDate);
			}
			if (!mode.isEmpty()) {
				status.append(" \u2022 ").append(mode);
			}
			y = addInfoBanner(content, y, status.toString(), 0xFF66FF88);
		} else {
			y = addInfoBanner(content, y,
					hideSecret ? "Locked \u2022 Secret Achievement" : "Locked \u2022 Not yet earned",
					0xFFAAA4BC);
		}

		return y + 4f;
	}

	private void addPill(Component content, float x, float y, float w, float h,
			String text, int textColor, int bgColor) {
		ColorBlock bg = new ColorBlock(w, h, bgColor);
		bg.x = x;
		bg.y = y;
		content.add(bg);

		ColorBlock bottom = new ColorBlock(w, 1f, 0xFF42365E);
		bottom.x = x;
		bottom.y = y + h - 1f;
		content.add(bottom);

		RenderedTextBlock lbl = PixelScene.renderTextBlock(text, 6);
		lbl.hardlight(textColor);
		if (lbl.width() > w - 4f) {
			lbl.maxWidth((int) Math.max(20f, w - 4f));
		}
		lbl.setPos(x + (w - lbl.width()) / 2f, y + (h - lbl.height()) / 2f);
		PixelScene.align(lbl);
		content.add(lbl);
	}

	private static String formatFullDate(long epochMs) {
		if (epochMs <= 0L) return "";
		try {
			return new SimpleDateFormat("MMM d, yyyy", Locale.ROOT).format(new Date(epochMs));
		} catch (Exception e) {
			return "";
		}
	}
}
