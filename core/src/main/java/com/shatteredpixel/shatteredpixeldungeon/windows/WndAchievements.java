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
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AchievementsScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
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
 * Responsive in-run / post-run quick-viewer modal for Achievements, built on
 * WndCustomizationBase with All / Unlocked / Locked filter tabs, dynamic card
 * heights, cumulative progress bars, and tap-to-inspect detail modals.
 */
public class WndAchievements extends WndCustomizationBase {

	private static final int FILTER_ALL = 0;
	private static final int FILTER_UNLOCKED = 1;
	private static final int FILTER_LOCKED = 2;

	public WndAchievements() {
		super("ACHIEVEMENTS", Icons.BADGES);
		AchievementUnlock.load();

		addTab("All", (content, w) -> buildFilteredList(content, w, FILTER_ALL));
		addTab("Unlocked", (content, w) -> buildFilteredList(content, w, FILTER_UNLOCKED));
		addTab("Locked", (content, w) -> buildFilteredList(content, w, FILTER_LOCKED));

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
		return 310;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected int getModifiedCount() {
		return 0;
	}

	private float buildFilteredList(Component content, float width, int filter) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		// === SUMMARY STRIP ===
		int unlockedCount = AchievementUnlock.getUnlockedCount();
		int totalCount = AchievementUnlock.getTotalCount();
		int pct = AchievementUnlock.getCompletionPercentage();
		int pts = AchievementUnlock.getTotalAchievementPoints();
		String tier = AchievementUnlock.getRewardTier();
		int tierColor = AchievementUnlock.getRewardTierColor() | 0xFF000000;

		float sumH = 26f;
		ColorBlock sumBg = new ColorBlock(cw, sumH, 0xCC1E1830);
		sumBg.x = px;
		sumBg.y = y;
		content.add(sumBg);

		ColorBlock sumAccent = new ColorBlock(3f, sumH, 0xFFFFD700);
		sumAccent.x = px;
		sumAccent.y = y;
		content.add(sumAccent);

		RenderedTextBlock tierTxt = PixelScene.renderTextBlock(tier, 6);
		tierTxt.hardlight(tierColor);
		tierTxt.setPos(px + cw - tierTxt.width() - 4f, y + 3.5f);
		PixelScene.align(tierTxt);
		content.add(tierTxt);

		RenderedTextBlock statsTxt = PixelScene.renderTextBlock(
				unlockedCount + "/" + totalCount + " (" + pct + "%)", 6);
		statsTxt.hardlight(0xFFFFFFFF);
		statsTxt.setPos(px + 6f, y + 3.5f);
		PixelScene.align(statsTxt);
		content.add(statsTxt);

		RenderedTextBlock ptsTxt = PixelScene.renderTextBlock(pts + " pts", 6);
		ptsTxt.hardlight(0xFFFFCC44);
		ptsTxt.setPos(px + cw - ptsTxt.width() - 4f, y + 14f);
		PixelScene.align(ptsTxt);
		content.add(ptsTxt);

		float barW = Math.max(24f, ptsTxt.left() - (px + 6f) - 4f);
		ColorBlock barBg = new ColorBlock(barW, 4f, 0xFF2B243D);
		barBg.x = px + 6f;
		barBg.y = y + 15.5f;
		content.add(barBg);

		if (unlockedCount > 0 && totalCount > 0) {
			ColorBlock barFill = new ColorBlock(
					Math.min(barW, barW * ((float) unlockedCount / (float) totalCount)),
					4f, 0xFF55CC66);
			barFill.x = px + 6f;
			barFill.y = y + 15.5f;
			content.add(barFill);
		}

		y += sumH + 5f;

		// === CATEGORY SECTIONS & DYNAMIC CARDS ===
		int rendered = 0;
		for (String cat : Achievement.getAllCategories()) {
			Achievement[] allInCat = Achievement.getByCategory(cat);
			List<Achievement> items = new ArrayList<>();
			int catUnlocked = 0;

			for (Achievement a : allInCat) {
				boolean u = AchievementUnlock.isUnlocked(a);
				if (u) catUnlocked++;
				if (filter == FILTER_UNLOCKED && !u) continue;
				if (filter == FILTER_LOCKED && u) continue;
				items.add(a);
			}
			if (items.isEmpty()) continue;

			y = addSectionHeader(content, y,
					AchievementsScene.iconForCategory(cat),
					cat.toUpperCase(Locale.ROOT) + " (" + catUnlocked + "/" + allInCat.length + ")");

			for (Achievement ach : items) {
				y = addAchievementCard(content, ach, px, y, cw);
				y += 3f;
				rendered++;
			}
			y += 2f;
		}

		if (rendered == 0) {
			RenderedTextBlock empty = PixelScene.renderTextBlock(
					filter == FILTER_UNLOCKED
							? "No achievements unlocked yet."
							: "All achievements unlocked!",
					7);
			empty.hardlight(COLOR_MUTED);
			empty.maxWidth((int) Math.max(60f, cw - 8f));
			empty.align(RenderedTextBlock.CENTER_ALIGN);
			empty.setPos(px + (cw - empty.width()) / 2f, y + 14f);
			PixelScene.align(empty);
			content.add(empty);
			y = empty.bottom() + 18f;
		}

		return y + 4f;
	}

	private float addAchievementCard(Component content, Achievement ach, float x, float y, float w) {
		boolean unlocked = AchievementUnlock.isUnlocked(ach);
		boolean hideSecret = ach.isSecret() && !unlocked;
		int diffColor = ach.getDifficultyColor() | 0xFF000000;
		Achievement.Progress prog = AchievementUnlock.getProgress(
				ach, Dungeon.customRunStats, Dungeon.customRunConfig);

		float iconSlot = 16f;
		float textLeft = x + 3f + 3f + iconSlot;
		float rightEdge = x + w - 4f;

		RenderedTextBlock ptsTxt = PixelScene.renderTextBlock("+" + ach.getPoints(), 6);
		ptsTxt.hardlight(unlocked ? 0xFFFFCC44 : diffColor);

		RenderedTextBlock titleTxt = PixelScene.renderTextBlock(hideSecret ? "???" : ach.displayName, 7);
		float maxTitleW = Math.max(30f, rightEdge - ptsTxt.width() - textLeft - 4f);
		if (titleTxt.width() > maxTitleW) {
			titleTxt.maxWidth((int) maxTitleW);
		}
		titleTxt.hardlight(unlocked ? 0xFFFFFFFF : 0xFFBBB6CA);

		String descStr = hideSecret ? AchievementsScene.safeHint(ach) : ach.description;
		RenderedTextBlock descTxt = PixelScene.renderTextBlock(descStr, 6);
		descTxt.maxWidth((int) Math.max(36f, rightEdge - textLeft));
		descTxt.hardlight(unlocked ? 0xFFCCCCCC : 0xFF888299);

		boolean showProgress = !unlocked && prog != null && prog.target > 1;
		float cardH = Math.max(26f, 3f + titleTxt.height() + 2f + descTxt.height() + 4f + (showProgress ? 8f : 0f));

		ColorBlock bg = new ColorBlock(w, cardH, unlocked ? 0xCC1F2820 : 0xCC1E1830);
		bg.x = x;
		bg.y = y;
		content.add(bg);

		ColorBlock border = new ColorBlock(w, 1f, unlocked ? 0xFF557744 : 0xFF3E3258);
		border.x = x;
		border.y = y + cardH - 1f;
		content.add(border);

		ColorBlock stripe = new ColorBlock(3f, cardH, diffColor);
		stripe.x = x;
		stripe.y = y;
		content.add(stripe);

		Image ic = AchievementsScene.scaledIcon(
				unlocked ? Icons.CHECKED : (hideSecret ? Icons.INFO : AchievementsScene.iconForCategory(ach.category)),
				11f);
		if (unlocked) {
			ic.hardlight(0xFF66FF88);
		} else {
			ic.brightness(0.45f);
		}
		ic.x = x + 5.5f;
		ic.y = y + 5f;
		PixelScene.align(ic);
		content.add(ic);

		ptsTxt.setPos(rightEdge - ptsTxt.width(), y + 3f);
		PixelScene.align(ptsTxt);
		content.add(ptsTxt);

		titleTxt.setPos(textLeft, y + 3f);
		PixelScene.align(titleTxt);
		content.add(titleTxt);

		descTxt.setPos(textLeft, titleTxt.bottom() + 2f);
		PixelScene.align(descTxt);
		content.add(descTxt);

		if (showProgress) {
			float barY = descTxt.bottom() + 3f;
			RenderedTextBlock pLbl = PixelScene.renderTextBlock(prog.label(), 6);
			pLbl.hardlight(0xFFAAA4BC);
			pLbl.setPos(rightEdge - pLbl.width(), barY - 1f);
			PixelScene.align(pLbl);
			content.add(pLbl);

			float pbW = Math.max(18f, pLbl.left() - textLeft - 4f);
			ColorBlock pbBg = new ColorBlock(pbW, 4f, 0xFF2B243D);
			pbBg.x = textLeft;
			pbBg.y = barY + 1f;
			content.add(pbBg);

			float frac = prog.fraction();
			if (frac > 0f) {
				ColorBlock pbFill = new ColorBlock(Math.min(pbW, pbW * frac), 4f, diffColor);
				pbFill.x = textLeft;
				pbFill.y = barY + 1f;
				content.add(pbFill);
			}
		}

		// Tap card to open WndAchievementDetail (never steals vertical scroll drag)
		PointerArea tap = new PointerArea(x, y, w, cardH) {
			@Override
			protected void onClick(PointerEvent event) {
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				showModal(new WndAchievementDetail(ach));
			}
		};
		tap.blockLevel = PointerArea.NEVER_BLOCK;
		content.add(tap);

		return y + cardH;
	}
}
