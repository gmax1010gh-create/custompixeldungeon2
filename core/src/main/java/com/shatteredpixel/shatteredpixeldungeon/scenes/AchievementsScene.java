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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.CustomTitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndAchievementDetail;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Full-screen Achievement trophy hall scene shared across Custom, Randomizer,
 * and Modded runs. Responsive across ~135px narrow portrait mobile and wide desktop.
 */
public class AchievementsScene extends PixelScene {

	public static Class<? extends PixelScene> returnScene = CustomizerScene.class;

	private static final float SCROLL_GUTTER = 6f;

	private static final int COLOR_SCRIM = 0x660A0814;
	private static final int COLOR_CARD_BG = 0xCC1E1830;
	private static final int COLOR_CARD_BG_UNLOCKED = 0xCC1F2820;
	private static final int COLOR_CARD_BORDER = 0xFF3E3258;
	private static final int COLOR_CARD_BORDER_UNLOCKED = 0xFF557744;
	private static final int COLOR_GOLD = 0xFFFFD700;
	private static final int COLOR_AMBER = 0xFFFFCC44;
	private static final int COLOR_MUTED = 0xFF9994AA;

	private enum StatusFilter {
		ALL("All"),
		UNLOCKED("Unlocked"),
		LOCKED("Locked");

		final String label;

		StatusFilter(String label) {
			this.label = label;
		}

		StatusFilter next() {
			StatusFilter[] vals = values();
			return vals[(ordinal() + 1) % vals.length];
		}
	}

	private static class CardHit {
		final float x, y, w, h;
		final Achievement achievement;

		CardHit(float x, float y, float w, float h, Achievement achievement) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.achievement = achievement;
		}

		boolean contains(float px, float py) {
			return px >= x && px <= x + w && py >= y && py <= y + h;
		}
	}

	private boolean portrait;
	private boolean twoColumn;
	private float listWidth;

	private String selectedCategory = null; // null = All
	private StatusFilter statusFilter = StatusFilter.ALL;

	private final List<StyledButton> categoryButtons = new ArrayList<>();
	private final List<String> categoryButtonValues = new ArrayList<>();
	private StyledButton btnStatusFilter;

	private ScrollPane scrollPane;
	private Component content;
	private final List<CardHit> cardHits = new ArrayList<>();

	@Override
	public void create() {
		super.create();

		AchievementUnlock.load();

		Camera cam = Camera.main != null ? Camera.main : uiCamera;
		int w = cam.width;
		int h = cam.height;

		// === ANIMATED SPD DUNGEON PARALLAX BACKGROUND + WARM GOLD/INDIGO WASH ===
		add(new CustomTitleBackground(w, h, 0x48141022, 0xFFFFCC44, 0xFFE69922));
		add(new ColorBlock(w, h, COLOR_SCRIM));

		RectF insets = getCommonInsets();
		float safeX = insets.left;
		float safeY = insets.top;
		float safeW = w - insets.left - insets.right;
		float safeH = h - insets.top - insets.bottom;

		portrait = safeW < 220f;
		float margin = portrait ? 5f : 12f;
		float maxW = Math.min(safeW - margin * 2f, 400f);
		float startX = safeX + (safeW - maxW) / 2f;
		twoColumn = maxW >= 280f;
		listWidth = Math.max(96f, maxW - SCROLL_GUTTER);

		float pos = safeY + (portrait ? 4f : 7f);

		// === FIXED TOP HEADER ===
		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				onBackPressed();
			}
		};
		btnExit.setRect(safeX + safeW - 22f, safeY + 2f, 20f, 20f);
		add(btnExit);

		Image titleIcon = Icons.get(Icons.BADGES);
		float maxIconH = portrait ? 12f : 15f;
		if (titleIcon.height() > maxIconH) {
			titleIcon.scale.set(maxIconH / titleIcon.height());
		}
		titleIcon.hardlight(COLOR_GOLD);
		titleIcon.x = startX;
		titleIcon.y = pos + 1f;
		align(titleIcon);
		add(titleIcon);

		RenderedTextBlock title = renderTextBlock("ACHIEVEMENTS", portrait ? 9 : 12);
		title.hardlight(Window.TITLE_COLOR);
		float titleMaxW = Math.max(50f, btnExit.left() - (titleIcon.x + titleIcon.width() + 5f) - 2f);
		if (title.width() > titleMaxW) {
			title.maxWidth((int) titleMaxW);
		}
		title.setPos(titleIcon.x + titleIcon.width() + 4f, pos + (portrait ? 2f : 1f));
		align(title);
		add(title);

		pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 4f;

		// === PINNED SUMMARY CARD ===
		int unlockedCount = AchievementUnlock.getUnlockedCount();
		int totalCount = AchievementUnlock.getTotalCount();
		int pct = AchievementUnlock.getCompletionPercentage();
		int points = AchievementUnlock.getTotalAchievementPoints();
		String tier = AchievementUnlock.getRewardTier();
		int tierColor = AchievementUnlock.getRewardTierColor() | 0xFF000000;
		Achievement latest = AchievementUnlock.getMostRecentUnlock();

		boolean showLatest = latest != null;
		float sumCardH = showLatest ? (portrait ? 38f : 36f) : (portrait ? 29f : 27f);

		ColorBlock sumBg = new ColorBlock(maxW, sumCardH, COLOR_CARD_BG);
		sumBg.x = startX;
		sumBg.y = pos;
		add(sumBg);

		ColorBlock sumBorder = new ColorBlock(maxW, 1f, COLOR_CARD_BORDER);
		sumBorder.x = startX;
		sumBorder.y = pos + sumCardH - 1f;
		add(sumBorder);

		ColorBlock sumAccent = new ColorBlock(3f, sumCardH, COLOR_GOLD);
		sumAccent.x = startX;
		sumAccent.y = pos;
		add(sumAccent);

		float innerLeft = startX + 7f;
		float innerRight = startX + maxW - 5f;

		// Row 1: X / Y Unlocked (Z%)  |  Tier badge
		RenderedTextBlock tierTxt = renderTextBlock(tier, 6);
		tierTxt.hardlight(tierColor);
		tierTxt.setPos(innerRight - tierTxt.width(), pos + 3.5f);
		align(tierTxt);
		add(tierTxt);

		String unlockSummary = portrait
				? (unlockedCount + "/" + totalCount + " (" + pct + "%)")
				: (unlockedCount + " / " + totalCount + " Unlocked (" + pct + "%)");
		RenderedTextBlock unlockTxt = renderTextBlock(unlockSummary, portrait ? 6 : 7);
		unlockTxt.hardlight(0xFFFFFFFF);
		float maxUnlockW = Math.max(40f, tierTxt.left() - innerLeft - 4f);
		if (unlockTxt.width() > maxUnlockW) {
			unlockTxt.maxWidth((int) maxUnlockW);
		}
		unlockTxt.setPos(innerLeft, pos + 3.5f);
		align(unlockTxt);
		add(unlockTxt);

		// Row 2: Progress bar (0px fill when 0 unlocked — no 1px green sliver) + Points readout
		float barRowY = pos + 14f;
		RenderedTextBlock ptsTxt = renderTextBlock(points + " pts", 6);
		ptsTxt.hardlight(COLOR_AMBER);
		ptsTxt.setPos(innerRight - ptsTxt.width(), barRowY);
		align(ptsTxt);
		add(ptsTxt);

		float barW = Math.max(28f, (ptsTxt.left() - 5f) - innerLeft);
		float barH = 5f;
		ColorBlock barBg = new ColorBlock(barW, barH, 0xFF2D2542);
		barBg.x = innerLeft;
		barBg.y = barRowY + 1f;
		add(barBg);

		if (unlockedCount > 0 && totalCount > 0) {
			float fillW = Math.min(barW, barW * ((float) unlockedCount / (float) totalCount));
			ColorBlock barFill = new ColorBlock(fillW, barH, 0xFF55CC66);
			barFill.x = innerLeft;
			barFill.y = barRowY + 1f;
			add(barFill);
		}

		// Row 3: Most recent unlock highlight
		if (showLatest) {
			float latestY = barRowY + 10f;
			RenderedTextBlock latestTxt = renderTextBlock("Latest: " + latest.displayName, 6);
			latestTxt.hardlight(0xFFDDCC88);
			float maxLatestW = Math.max(40f, innerRight - innerLeft);
			if (latestTxt.width() > maxLatestW) {
				latestTxt.maxWidth((int) maxLatestW);
			}
			latestTxt.setPos(innerLeft, latestY);
			align(latestTxt);
			add(latestTxt);
		}

		pos += sumCardH + 4f;

		// === COMPACT FILTER BAR (Status toggle + wrap-safe category pills) ===
		btnStatusFilter = new StyledButton(Chrome.Type.GREY_BUTTON_TR, statusFilterLabel(), 6) {
			@Override
			protected void onClick() {
				statusFilter = statusFilter.next();
				updateFilterButtonStyles();
				rebuildAchievementsList(true);
			}
		};
		btnStatusFilter.icon(scaledIcon(Icons.CHECKED, 8));
		btnStatusFilter.setRect(startX, pos, portrait ? 64f : 80f, 14f);
		add(btnStatusFilter);

		RenderedTextBlock filterHint = renderTextBlock(
				portrait ? "Tap for details" : "Tap any achievement card for details", 6);
		filterHint.hardlight(COLOR_MUTED);
		float hintMaxW = Math.max(30f, startX + maxW - (btnStatusFilter.right() + 6f));
		if (filterHint.width() <= hintMaxW) {
			filterHint.setPos(startX + maxW - filterHint.width(), pos + (14f - filterHint.height()) / 2f);
			align(filterHint);
			add(filterHint);
		}

		pos += 16f;

		// Wrap-safe category filter pills (always visible on 135px portrait AND wide desktop)
		categoryButtons.clear();
		categoryButtonValues.clear();
		List<String> cats = new ArrayList<>();
		cats.add(null); // All
		for (String c : Achievement.getAllCategories()) {
			cats.add(c);
		}

		float pillGap = 2f;
		float pillH = portrait ? 13f : 14f;
		int maxPerRow = portrait ? 3 : (twoColumn ? 9 : 5);
		int totalCats = cats.size();
		int idx = 0;
		while (idx < totalCats) {
			int countInRow = Math.min(maxPerRow, totalCats - idx);
			float pw = (maxW - pillGap * (countInRow - 1)) / countInRow;
			float cx = startX;
			for (int j = 0; j < countInRow; j++) {
				final String catVal = cats.get(idx + j);
				String label = catVal == null ? "All" : categoryShortLabel(catVal, portrait);
				StyledButton pill = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, 6) {
					@Override
					protected void onClick() {
						selectedCategory = catVal;
						updateFilterButtonStyles();
						rebuildAchievementsList(true);
					}
				};
				float actualW = (j == countInRow - 1) ? (startX + maxW - cx) : pw;
				pill.setRect(cx, pos, actualW, pillH);
				add(pill);
				categoryButtons.add(pill);
				categoryButtonValues.add(catVal);
				cx += actualW + pillGap;
			}
			pos += pillH + pillGap;
			idx += countInRow;
		}
		pos += 3f;

		updateFilterButtonStyles();

		// === SCROLLABLE DYNAMIC CARD GRID ===
		float scrollTop = pos;
		float scrollHeight = Math.max(40f, safeY + safeH - scrollTop - margin);

		content = new Component();
		scrollPane = new ScrollPane(content) {
			@Override
			public void onClick(float x, float y) {
				for (int i = cardHits.size() - 1; i >= 0; i--) {
					CardHit hit = cardHits.get(i);
					if (hit.contains(x, y)) {
						Sample.INSTANCE.play(Assets.Sounds.CLICK);
						WndCustomizationBase.showModal(new WndAchievementDetail(hit.achievement));
						return;
					}
				}
			}
		};
		add(scrollPane);
		scrollPane.setRect(startX, scrollTop, maxW, scrollHeight);

		rebuildAchievementsList(true);
		fadeIn();
	}

	private String statusFilterLabel() {
		return "Show: " + statusFilter.label;
	}

	private void updateFilterButtonStyles() {
		if (btnStatusFilter != null) {
			btnStatusFilter.text(statusFilterLabel());
			switch (statusFilter) {
				case UNLOCKED:
					btnStatusFilter.textColor(0xFF66FF88);
					break;
				case LOCKED:
					btnStatusFilter.textColor(0xFFBBBBCC);
					break;
				default:
					btnStatusFilter.textColor(COLOR_AMBER);
					break;
			}
		}
		for (int i = 0; i < categoryButtons.size(); i++) {
			StyledButton b = categoryButtons.get(i);
			String c = categoryButtonValues.get(i);
			boolean active = (c == null && selectedCategory == null)
					|| (c != null && c.equals(selectedCategory));
			b.textColor(active ? COLOR_GOLD : 0xFFBBBBCC);
		}
	}

	private void rebuildAchievementsList(boolean scrollToTop) {
		content.destroyAll();
		cardHits.clear();

		float w = listWidth;
		float y = 0f;
		float itemGap = 4f;
		float colGap = 4f;
		float cardW = twoColumn ? (w - colGap) / 2f : w;

		String[] catsToShow = selectedCategory != null
				? new String[]{ selectedCategory }
				: Achievement.getAllCategories();

		int totalRendered = 0;

		for (String cat : catsToShow) {
			Achievement[] allInCat = Achievement.getByCategory(cat);
			List<Achievement> filtered = new ArrayList<>();
			int catUnlocked = 0;

			for (Achievement a : allInCat) {
				boolean unlocked = AchievementUnlock.isUnlocked(a);
				if (unlocked) catUnlocked++;
				if (statusFilter == StatusFilter.UNLOCKED && !unlocked) continue;
				if (statusFilter == StatusFilter.LOCKED && unlocked) continue;
				filtered.add(a);
			}

			if (filtered.isEmpty()) continue;

			// Category section header (bounded maxWidth so title never collides with counter)
			float headerH = 16f;
			ColorBlock headerBg = new ColorBlock(w, headerH, 0x38FFD700);
			headerBg.x = 0f;
			headerBg.y = y;
			content.add(headerBg);

			Image catIcon = scaledIcon(iconForCategory(cat), 10f);
			catIcon.hardlight(COLOR_GOLD);
			catIcon.x = 4f;
			catIcon.y = y + (headerH - catIcon.height()) / 2f;
			align(catIcon);
			content.add(catIcon);

			RenderedTextBlock catCount = renderTextBlock(catUnlocked + "/" + allInCat.length, 6);
			catCount.hardlight(catUnlocked == allInCat.length ? 0xFF66FF88 : 0xFFCCCCCC);
			catCount.setPos(w - catCount.width() - 4f, y + (headerH - catCount.height()) / 2f);
			align(catCount);
			content.add(catCount);

			RenderedTextBlock headerTxt = renderTextBlock(cat.toUpperCase(Locale.ROOT), portrait ? 7 : 8);
			headerTxt.hardlight(COLOR_GOLD);
			float maxHeaderW = Math.max(36f, catCount.left() - (catIcon.x + catIcon.width() + 4f) - 4f);
			if (headerTxt.width() > maxHeaderW) {
				headerTxt.maxWidth((int) maxHeaderW);
			}
			headerTxt.setPos(catIcon.x + catIcon.width() + 3f, y + (headerH - headerTxt.height()) / 2f);
			align(headerTxt);
			content.add(headerTxt);

			y += headerH + 3f;

			// Dynamic card grid (1-col portrait, 2-col desktop)
			int cols = twoColumn ? 2 : 1;
			for (int i = 0; i < filtered.size(); i += cols) {
				int rowCount = Math.min(cols, filtered.size() - i);
				float rowH = 0f;
				for (int c = 0; c < rowCount; c++) {
					rowH = Math.max(rowH, measureCardHeight(filtered.get(i + c), cardW));
				}
				for (int c = 0; c < rowCount; c++) {
					float cx = c * (cardW + colGap);
					buildCard(filtered.get(i + c), cx, y, cardW, rowH);
					totalRendered++;
				}
				y += rowH + itemGap;
			}

			y += 5f;
		}

		if (totalRendered == 0) {
			RenderedTextBlock emptyTxt = renderTextBlock("No achievements match this filter.", 7);
			emptyTxt.hardlight(COLOR_MUTED);
			emptyTxt.maxWidth((int) Math.max(60f, w - 12f));
			emptyTxt.align(RenderedTextBlock.CENTER_ALIGN);
			emptyTxt.setPos((w - emptyTxt.width()) / 2f, 20f);
			align(emptyTxt);
			content.add(emptyTxt);
			y = emptyTxt.bottom() + 20f;
		}

		content.setSize(w, Math.max(scrollPane.height(), y + 4f));
		if (scrollToTop) {
			scrollPane.scrollTo(0, 0);
		}
		scrollPane.giveScrollPriority();
	}

	private float measureCardHeight(Achievement ach, float cardW) {
		boolean unlocked = AchievementUnlock.isUnlocked(ach);
		boolean hideSecret = ach.isSecret() && !unlocked;
		Achievement.Progress prog = AchievementUnlock.getProgress(ach, Dungeon.customRunStats, Dungeon.customRunConfig);

		float iconSlot = 18f;
		float textLeft = 3f + 4f + iconSlot;
		float rightPad = 4f;

		RenderedTextBlock ptsMeasure = renderTextBlock("+" + ach.getPoints() + " pts", 6);
		float maxTitleW = Math.max(32f, cardW - textLeft - ptsMeasure.width() - rightPad - 4f);
		RenderedTextBlock titleMeasure = renderTextBlock(hideSecret ? "???" : ach.displayName, 7);
		if (titleMeasure.width() > maxTitleW) {
			titleMeasure.maxWidth((int) maxTitleW);
		}

		String descStr = hideSecret ? safeHint(ach) : ach.description;
		RenderedTextBlock descMeasure = renderTextBlock(descStr, 6);
		descMeasure.maxWidth((int) Math.max(40f, cardW - textLeft - rightPad));

		float h = 4f + titleMeasure.height() + 2f + descMeasure.height() + 4f;

		if (unlocked) {
			h += 9f; // Date / mode footer line
		} else if (prog != null && prog.target > 1) {
			h += 9f; // Inline progress bar + label
		}

		return Math.max(32f, h);
	}

	private void buildCard(Achievement ach, float x, float y, float w, float h) {
		boolean unlocked = AchievementUnlock.isUnlocked(ach);
		boolean hideSecret = ach.isSecret() && !unlocked;
		int diffColor = ach.getDifficultyColor() | 0xFF000000;
		Achievement.Progress prog = AchievementUnlock.getProgress(ach, Dungeon.customRunStats, Dungeon.customRunConfig);

		// Card container
		ColorBlock bg = new ColorBlock(w, h, unlocked ? COLOR_CARD_BG_UNLOCKED : COLOR_CARD_BG);
		bg.x = x;
		bg.y = y;
		content.add(bg);

		ColorBlock border = new ColorBlock(w, 1f, unlocked ? COLOR_CARD_BORDER_UNLOCKED : COLOR_CARD_BORDER);
		border.x = x;
		border.y = y + h - 1f;
		content.add(border);

		// 3px left difficulty accent stripe
		ColorBlock stripe = new ColorBlock(3f, h, diffColor);
		stripe.x = x;
		stripe.y = y;
		content.add(stripe);

		// Crisp category pixel icon (tinted gold when unlocked, dimmed gray when locked)
		Icons catIc = hideSecret ? Icons.INFO : iconForCategory(ach.category);
		Image ic = scaledIcon(catIc, 12f);
		if (unlocked) {
			ic.hardlight(COLOR_GOLD);
		} else {
			ic.brightness(0.45f);
		}
		ic.x = x + 6f;
		ic.y = y + 5f;
		align(ic);
		content.add(ic);

		// Small checked badge underneath icon when unlocked (no tofu glyphs)
		if (unlocked) {
			Image chk = scaledIcon(Icons.CHECKED, 8f);
			chk.hardlight(0xFF66FF88);
			chk.x = x + 8f;
			chk.y = ic.y + ic.height() + 2f;
			align(chk);
			content.add(chk);
		}

		float textLeft = x + 3f + 4f + 18f;
		float rightEdge = x + w - 4f;

		// Right-aligned +XX pts badge
		RenderedTextBlock ptsTxt = renderTextBlock("+" + ach.getPoints() + " pts", 6);
		ptsTxt.hardlight(unlocked ? COLOR_AMBER : diffColor);
		ptsTxt.setPos(rightEdge - ptsTxt.width(), y + 4f);
		align(ptsTxt);
		content.add(ptsTxt);

		// Title strictly bounded away from points badge
		RenderedTextBlock titleTxt = renderTextBlock(hideSecret ? "???" : ach.displayName, 7);
		float maxTitleW = Math.max(32f, ptsTxt.left() - textLeft - 4f);
		if (titleTxt.width() > maxTitleW) {
			titleTxt.maxWidth((int) maxTitleW);
		}
		titleTxt.hardlight(unlocked ? 0xFFFFFFFF : 0xFFBBB6CA);
		titleTxt.setPos(textLeft, y + 4f);
		align(titleTxt);
		content.add(titleTxt);

		// Wrapped description or secret hint
		String descStr = hideSecret ? safeHint(ach) : ach.description;
		RenderedTextBlock descTxt = renderTextBlock(descStr, 6);
		descTxt.maxWidth((int) Math.max(40f, rightEdge - textLeft));
		descTxt.hardlight(unlocked ? 0xFFCCCCCC : 0xFF888299);
		descTxt.setPos(textLeft, titleTxt.bottom() + 2f);
		align(descTxt);
		content.add(descTxt);

		// Footer: unlock date/mode OR cumulative progress bar
		float footerY = descTxt.bottom() + 3f;
		if (unlocked) {
			long ts = AchievementUnlock.getUnlockedTimestamp(ach);
			String mode = AchievementUnlock.getUnlockedMode(ach);
			StringBuilder meta = new StringBuilder();
			String dateStr = formatDate(ts);
			if (!dateStr.isEmpty()) {
				meta.append(dateStr);
			}
			String modeLabel = formatMode(mode);
			if (!modeLabel.isEmpty()) {
				if (meta.length() > 0) meta.append(" \u2022 ");
				meta.append(modeLabel);
			}
			if (meta.length() == 0) {
				meta.append("Unlocked");
			}
			RenderedTextBlock metaTxt = renderTextBlock(meta.toString(), 6);
			metaTxt.hardlight(0xFF88CC99);
			float maxMetaW = Math.max(30f, rightEdge - textLeft);
			if (metaTxt.width() > maxMetaW) {
				metaTxt.maxWidth((int) maxMetaW);
			}
			metaTxt.setPos(textLeft, Math.max(footerY, y + h - metaTxt.height() - 3f));
			align(metaTxt);
			content.add(metaTxt);
		} else if (prog != null && prog.target > 1) {
			String pLabel = prog.label();
			RenderedTextBlock pTxt = renderTextBlock(pLabel, 6);
			pTxt.hardlight(0xFFAAA4BC);
			float barY = Math.max(footerY, y + h - 8f);
			pTxt.setPos(rightEdge - pTxt.width(), barY - 1f);
			align(pTxt);
			content.add(pTxt);

			float pbW = Math.max(20f, pTxt.left() - textLeft - 4f);
			float pbH = 4f;
			ColorBlock pbBg = new ColorBlock(pbW, pbH, 0xFF2B243D);
			pbBg.x = textLeft;
			pbBg.y = barY + 1f;
			content.add(pbBg);

			float frac = prog.fraction();
			if (frac > 0f) {
				float fillW = Math.min(pbW, pbW * frac);
				ColorBlock pbFill = new ColorBlock(fillW, pbH, diffColor);
				pbFill.x = textLeft;
				pbFill.y = barY + 1f;
				content.add(pbFill);
			}
		}

		cardHits.add(new CardHit(x, y, w, h, ach));
	}

	@Override
	protected void onBackPressed() {
		Class<? extends PixelScene> target = returnScene != null ? returnScene : CustomizerScene.class;
		returnScene = CustomizerScene.class;
		ShatteredPixelDungeon.switchNoFade(target);
	}

	// === SHARED STATIC UI HELPERS (reused by WndAchievements, WndAchievementDetail, WndCustomRunResults) ===

	public static Image scaledIcon(Icons type, float maxSize) {
		Image img = Icons.get(type);
		if (img.height() > maxSize) {
			img.scale.set(maxSize / img.height());
		}
		if (img.width() > maxSize) {
			float s = maxSize / img.width();
			if (s < img.scale.x) img.scale.set(s);
		}
		return img;
	}

	public static Icons iconForCategory(String category) {
		if (category == null) return Icons.BADGES;
		switch (category.toLowerCase(Locale.ROOT)) {
			case "customization":
				return Icons.PREFS;
			case "randomization":
				return Icons.SHUFFLE;
			case "mods":
				return Icons.CHANGES;
			case "combat":
				return Icons.SKULL;
			case "exploration":
				return Icons.STAIRS;
			case "challenge":
				return Icons.CHALLENGE_COLOR;
			case "endurance":
				return Icons.WELL_HEALTH;
			case "special":
				return Icons.GOLD;
			default:
				return Icons.BADGES;
		}
	}

	public static String categoryShortLabel(String category, boolean compact) {
		if (category == null) return "All";
		switch (category.toLowerCase(Locale.ROOT)) {
			case "customization":
				return compact ? "Cust" : "Custom";
			case "randomization":
				return compact ? "Rand" : "Random";
			case "mods":
				return "Mods";
			case "combat":
				return compact ? "Cmbt" : "Combat";
			case "exploration":
				return compact ? "Expl" : "Explore";
			case "challenge":
				return compact ? "Chal" : "Challenge";
			case "endurance":
				return compact ? "Endr" : "Endurance";
			case "special":
				return compact ? "Spec" : "Special";
			default:
				return category;
		}
	}

	public static String difficultyLabel(Achievement.Difficulty diff) {
		if (diff == null) return "Normal";
		String raw = diff.name().toLowerCase(Locale.ROOT);
		return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
	}

	public static String safeHint(Achievement ach) {
		String hint = ach.getHint();
		return (hint != null && !hint.trim().isEmpty()) ? hint : "Secret achievement. Keep playing to discover it!";
	}

	public static String formatDate(long epochMs) {
		if (epochMs <= 0L) return "";
		try {
			return new SimpleDateFormat("MMM d", Locale.ROOT).format(new Date(epochMs));
		} catch (Exception e) {
			return "";
		}
	}

	public static String formatMode(String mode) {
		if (mode == null || mode.trim().isEmpty()) return "";
		String m = mode.trim().toLowerCase(Locale.ROOT);
		if (m.contains("random")) return "Randomizer";
		if (m.contains("mod")) return "Modded";
		if (m.contains("custom")) return "Custom";
		return Character.toUpperCase(m.charAt(0)) + m.substring(1);
	}
}
