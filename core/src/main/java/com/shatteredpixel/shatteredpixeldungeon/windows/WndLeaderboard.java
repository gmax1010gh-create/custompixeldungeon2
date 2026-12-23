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
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunLeaderboard;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Responsive custom/randomizer run leaderboard built on WndCustomizationBase.
 * Properly toggles config-hash filtering and renders crisp, non-overlapping rows
 * on both narrow portrait mobile (~135px) and wide desktop screens.
 */
public class WndLeaderboard extends WndCustomizationBase {

	private String activeFilterHash;
	private final String referenceConfigHash;

	public WndLeaderboard() {
		this(null, resolveCurrentConfigHash());
	}

	public WndLeaderboard(String filterByConfigHash) {
		this(filterByConfigHash,
				filterByConfigHash != null ? filterByConfigHash : resolveCurrentConfigHash());
	}

	public WndLeaderboard(String filterByConfigHash, String referenceConfigHash) {
		super(SPDSettings.randomizerMode() ? "RANDOMIZER BOARD" : "LEADERBOARD", Icons.RANKINGS);
		this.activeFilterHash = filterByConfigHash;
		this.referenceConfigHash = referenceConfigHash;
		initUI();
	}

	private static String resolveCurrentConfigHash() {
		try {
			if (Dungeon.customRunConfig != null) {
				return Dungeon.customRunConfig.generateConfigHash();
			}
			String draft = SPDSettings.randomizerDraft();
			if (draft != null && !draft.isEmpty()) {
				CustomRunConfig c = CustomRunConfig.fromJson(draft);
				if (c != null) return c.generateConfigHash();
			}
		} catch (Exception ignored) {
		}
		return null;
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
		return 340;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected int getModifiedCount() {
		return CustomRunLeaderboard.getAllEntries().size();
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		// === SUMMARY STATS ===
		CustomRunLeaderboard.LeaderboardStats stats = CustomRunLeaderboard.getStats();
		String statsLine = String.format(Locale.ROOT,
				"Entries: %d  \u2022  Wins: %d  \u2022  Ascensions: %d",
				stats.totalEntries, stats.totalWins, stats.totalAscensions);
		y = addInfoBanner(content, y, statsLine,
				activeFilterHash != null ? 0xFFFFAA44 : 0xFFCCCCCC);

		// === ACTION ROW (working Filter toggle + Clear All) ===
		final boolean isFiltering = (activeFilterHash != null);
		String filterBtnLabel = isFiltering ? "Show All" : "Filter by Config";
		y = addTwoButtonRow(content, y,
				filterBtnLabel, () -> toggleConfigFilter(),
				"Clear All", () -> confirmClearAll());

		// === FILTER INDICATOR ===
		String filterSub = isFiltering
				? ("Showing matching config (" + shortHash(activeFilterHash) + ")")
				: "Showing all recorded runs";
		RenderedTextBlock subTxt = PixelScene.renderTextBlock(filterSub, 6);
		subTxt.hardlight(isFiltering ? 0xFFFFCC44 : COLOR_MUTED);
		subTxt.setPos(px + 2f, y);
		PixelScene.align(subTxt);
		content.add(subTxt);
		y = subTxt.bottom() + 4f;

		// === ENTRIES ===
		ArrayList<CustomRunLeaderboard.LeaderboardEntry> entries = isFiltering
				? CustomRunLeaderboard.getEntriesByConfig(activeFilterHash)
				: CustomRunLeaderboard.getAllEntries();

		if (entries == null || entries.isEmpty()) {
			y = addInfoBanner(content, y + 6f,
					isFiltering
							? "No entries match this configuration yet."
							: "No leaderboard entries yet.\nComplete a run to record your score!",
					COLOR_MUTED);
			return y + 6f;
		}

		// Header bar on desktop/landscape
		if (!isCompact()) {
			ColorBlock hdrBg = new ColorBlock(cw, 13f, 0xCC1E1430);
			hdrBg.x = px;
			hdrBg.y = y;
			content.add(hdrBg);

			addCell(content, "#", px + 4f, y, 13f, 0xFFFFD700);
			addCell(content, "Score", px + cw * 0.10f, y, 13f, 0xFFFFD700);
			addCell(content, "Hero", px + cw * 0.34f, y, 13f, 0xFFFFD700);
			addCell(content, "Status", px + cw * 0.56f, y, 13f, 0xFFFFD700);
			addCell(content, "Details", px + cw * 0.76f, y, 13f, 0xFFFFD700);
			y += 15f;
		}

		for (int i = 0; i < entries.size(); i++) {
			y = addEntryRow(content, y, px, cw, entries.get(i), i + 1);
		}

		return y + 4f;
	}

	private void toggleConfigFilter() {
		if (activeFilterHash != null) {
			activeFilterHash = null;
			rebuildContent();
			return;
		}
		if (referenceConfigHash != null && !referenceConfigHash.isEmpty()) {
			activeFilterHash = referenceConfigHash;
			rebuildContent();
		} else {
			showModal(new WndMessage("No active configuration found to filter by."));
		}
	}

	private void confirmClearAll() {
		showModal(new WndOptions(
				Icons.get(Icons.WARNING),
				"Clear Leaderboard?",
				"Permanently delete all recorded leaderboard entries? This cannot be undone.",
				"Clear All",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					CustomRunLeaderboard.clear();
					rebuildContent();
				}
			}
		});
	}

	private float addEntryRow(Component content, float y, float px, float cw,
			CustomRunLeaderboard.LeaderboardEntry entry, int rank) {

		int rankColor = rank == 1 ? 0xFFFFD700 : (rank == 2 ? 0xFFD0D0D0 : (rank == 3 ? 0xFFCD7F32 : 0xFFAAAAAA));
		int statusColor = entry.ascended ? 0xFFFFD700 : (entry.won ? 0xFF55FF88 : 0xFFFF9944);
		String heroStr = entry.heroClass != null ? entry.heroClass : "?";
		String statusStr = entry.getVictoryStatus();
		String detailsStr = String.format(Locale.ROOT, "%d kills \u2022 %d turns \u2022 %s",
				entry.enemiesSlain, entry.turnsPlayed, entry.getFormattedDuration());

		if (isCompact()) {
			// Two-line stacked card: guaranteed zero collision at 135px width
			float rowH = 26f;
			ColorBlock bg = new ColorBlock(cw, rowH, (rank % 2 == 0) ? 0x66201830 : 0x44161024);
			bg.x = px;
			bg.y = y;
			content.add(bg);

			ColorBlock accent = new ColorBlock(2f, rowH, rankColor);
			accent.x = px;
			accent.y = y;
			content.add(accent);

			// Line 1: "#1  12340" left, status right
			RenderedTextBlock topLeft = PixelScene.renderTextBlock("#" + rank + "  " + entry.score, 7);
			topLeft.hardlight(rank <= 3 ? rankColor : 0xFFFFFFFF);
			topLeft.setPos(px + 5f, y + 3f);
			PixelScene.align(topLeft);
			content.add(topLeft);

			RenderedTextBlock topRight = PixelScene.renderTextBlock(statusStr, 6);
			topRight.hardlight(statusColor);
			topRight.setPos(px + cw - topRight.width() - 4f, y + 4f);
			PixelScene.align(topRight);
			content.add(topRight);

			// Line 2: hero + compact details
			RenderedTextBlock botTxt = PixelScene.renderTextBlock(heroStr + " \u2022 " + detailsStr, 5);
			botTxt.hardlight(0xFF9999AA);
			botTxt.maxWidth((int) Math.max(40f, cw - 9f));
			botTxt.setPos(px + 5f, y + 14f);
			PixelScene.align(botTxt);
			content.add(botTxt);

			return y + rowH + 2f;
		} else {
			float rowH = 18f;
			ColorBlock bg = new ColorBlock(cw, rowH, (rank % 2 == 0) ? 0x66201830 : 0x44161024);
			bg.x = px;
			bg.y = y;
			content.add(bg);

			ColorBlock accent = new ColorBlock(2f, rowH, rankColor);
			accent.x = px;
			accent.y = y;
			content.add(accent);

			addCell(content, "#" + rank, px + 5f, y, rowH, rankColor);
			addCell(content, String.valueOf(entry.score), px + cw * 0.10f, y, rowH, 0xFFFFFFFF);
			addCell(content, heroStr, px + cw * 0.34f, y, rowH, 0xFFCCCCCC);
			addCell(content, statusStr, px + cw * 0.56f, y, rowH, statusColor);

			RenderedTextBlock det = PixelScene.renderTextBlock(
					entry.enemiesSlain + "k / " + entry.turnsPlayed + "t", 5);
			det.hardlight(0xFF9999AA);
			det.setPos(px + cw * 0.76f, y + (rowH - det.height()) / 2f);
			PixelScene.align(det);
			content.add(det);

			return y + rowH + 2f;
		}
	}

	private void addCell(Component content, String text, float x, float y, float rowH, int color) {
		RenderedTextBlock txt = PixelScene.renderTextBlock(text, 6);
		txt.hardlight(color);
		txt.setPos(x, y + (rowH - txt.height()) / 2f);
		PixelScene.align(txt);
		content.add(txt);
	}

	private static String shortHash(String hash) {
		if (hash == null) return "";
		return hash.length() > 8 ? hash.substring(0, 8) : hash;
	}
}
