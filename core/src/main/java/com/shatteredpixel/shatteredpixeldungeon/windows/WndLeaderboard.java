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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunLeaderboard;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/**
 * Displays custom run leaderboard with filtering options.
 * Shows top 50 scores with detailed information.
 */
public class WndLeaderboard extends Window {

	private static final int WIDTH = 130;
	private static final int HEIGHT = 160;
	private static final int ITEM_HEIGHT = 20;

	private ArrayList<CustomRunLeaderboard.LeaderboardEntry> currentEntries;
	private String filterConfigHash = null;
	private ScrollPane scrollPane;
	private Component listContent;

	public WndLeaderboard() {
		this(null);
	}

	public WndLeaderboard(String filterByConfigHash) {
		super();

		this.filterConfigHash = filterByConfigHash;

		resize(WIDTH, HEIGHT);

		float pos = 0;

		// === TITLE ===
		RenderedTextBlock title = PixelScene.renderTextBlock("LEADERBOARD", 10);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + 2;

		// === FILTER INFO ===
		if (filterConfigHash != null) {
			RenderedTextBlock filterInfo = PixelScene.renderTextBlock("Similar Configs Only", 7);
			filterInfo.hardlight(0xFFAA00);
			filterInfo.setPos((WIDTH - filterInfo.width()) / 2, pos);
			add(filterInfo);
			pos = filterInfo.bottom() + 2;
		} else {
			RenderedTextBlock filterInfo = PixelScene.renderTextBlock("All Custom Runs", 7);
			filterInfo.hardlight(0xCCCCCC);
			filterInfo.setPos((WIDTH - filterInfo.width()) / 2, pos);
			add(filterInfo);
			pos = filterInfo.bottom() + 2;
		}

		// === STATS ===
		CustomRunLeaderboard.LeaderboardStats stats = CustomRunLeaderboard.getStats();
		RenderedTextBlock statsText = PixelScene.renderTextBlock(
			String.format("Entries: %d | Wins: %d | Ascensions: %d",
				stats.totalEntries, stats.totalWins, stats.totalAscensions),
			6
		);
		statsText.hardlight(0xCCCCCC);
		statsText.setPos((WIDTH - statsText.width()) / 2, pos);
		add(statsText);
		pos = statsText.bottom() + 4;

		// === SCROLLABLE LIST ===
		listContent = new Component();
		refreshList();

		scrollPane = new ScrollPane(listContent);
		add(scrollPane);
		scrollPane.setRect(0, pos, WIDTH, HEIGHT - pos - 36);
		pos = scrollPane.bottom() + 2;

		// === BUTTONS ===
		int buttonHeight = AccessibilityConstants.getButtonHeight();
		RedButton btnToggleFilter = new RedButton(filterConfigHash == null ? "Filter by Config" : "Show All") {
			@Override
			protected void onClick() {
				if (filterConfigHash == null) {
					// Would need current config hash here - for now just toggle
					hide();
					ShatteredPixelDungeon.scene().add(new WndLeaderboard());
				} else {
					hide();
					ShatteredPixelDungeon.scene().add(new WndLeaderboard(null));
				}
			}
		};
		btnToggleFilter.setRect(0, pos, WIDTH / 2 - 1, buttonHeight);
		add(btnToggleFilter);

		RedButton btnClear = new RedButton("Clear All") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndOptions(
					"Clear Leaderboard?",
					"This will permanently delete all leaderboard entries. This cannot be undone!",
					"Cancel",
					"Clear All"
				) {
					@Override
					protected void onSelect(int index) {
						if (index == 1) {
							CustomRunLeaderboard.clear();
							refreshList();
						}
					}
				});
			}
		};
		btnClear.setRect(WIDTH / 2 + 1, pos, WIDTH / 2 - 1, buttonHeight);
		add(btnClear);
		pos += buttonHeight + 1;

		RedButton btnClose = new RedButton("Close") {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnClose.setRect(0, pos, WIDTH, buttonHeight);
		add(btnClose);
	}

	private void refreshList() {
		// Load entries
		if (filterConfigHash != null) {
			currentEntries = CustomRunLeaderboard.getEntriesByConfig(filterConfigHash);
		} else {
			currentEntries = CustomRunLeaderboard.getAllEntries();
		}

		// Clear existing content
		listContent.clear();

		float h = 0;

		if (currentEntries.isEmpty()) {
			RenderedTextBlock empty = PixelScene.renderTextBlock("No entries yet!", 8);
			empty.hardlight(0x888888);
			empty.setPos((WIDTH - empty.width()) / 2, 10);
			listContent.add(empty);
			h = empty.bottom() + 10;
		} else {
			// Add header
			h = addListHeader(h);

			// Add entries
			for (int i = 0; i < currentEntries.size(); i++) {
				h = addLeaderboardEntry(currentEntries.get(i), i + 1, h);
			}
		}

		listContent.setSize(WIDTH, h);
	}

	private float addListHeader(float pos) {
		ColorBlock headerBg = new ColorBlock(WIDTH - 4, 12, 0xFF2A2A2A);
		headerBg.x = 2;
		headerBg.y = pos;
		listContent.add(headerBg);

		RenderedTextBlock rank = PixelScene.renderTextBlock("#", 6);
		rank.hardlight(0xFFD700);
		rank.setPos(4, pos + 2);
		listContent.add(rank);

		RenderedTextBlock score = PixelScene.renderTextBlock("Score", 6);
		score.hardlight(0xFFD700);
		score.setPos(18, pos + 2);
		listContent.add(score);

		RenderedTextBlock hero = PixelScene.renderTextBlock("Hero", 6);
		hero.hardlight(0xFFD700);
		hero.setPos(50, pos + 2);
		listContent.add(hero);

		RenderedTextBlock status = PixelScene.renderTextBlock("Status", 6);
		status.hardlight(0xFFD700);
		status.setPos(80, pos + 2);
		listContent.add(status);

		return headerBg.y + headerBg.height() + 1;
	}

	private float addLeaderboardEntry(CustomRunLeaderboard.LeaderboardEntry entry, int rank, float pos) {
		// Alternating background
		if (rank % 2 == 0) {
			ColorBlock bg = new ColorBlock(WIDTH - 4, ITEM_HEIGHT, 0xFF1A1A1A);
			bg.x = 2;
			bg.y = pos;
			listContent.add(bg);
		}

		// Rank
		RenderedTextBlock rankText = PixelScene.renderTextBlock(String.valueOf(rank), 7);
		if (rank == 1) {
			rankText.hardlight(0xFFD700); // Gold
		} else if (rank == 2) {
			rankText.hardlight(0xC0C0C0); // Silver
		} else if (rank == 3) {
			rankText.hardlight(0xCD7F32); // Bronze
		} else {
			rankText.hardlight(0xCCCCCC);
		}
		rankText.setPos(4, pos + 1);
		listContent.add(rankText);

		// Score
		RenderedTextBlock scoreText = PixelScene.renderTextBlock(String.valueOf(entry.score), 7);
		scoreText.hardlight(0xFFFFFF);
		scoreText.setPos(18, pos + 1);
		listContent.add(scoreText);

		// Hero Class
		RenderedTextBlock heroText = PixelScene.renderTextBlock(entry.heroClass, 6);
		heroText.hardlight(0xCCCCCC);
		heroText.setPos(50, pos + 1);
		listContent.add(heroText);

		// Status
		String statusStr = entry.getVictoryStatus();
		RenderedTextBlock statusText = PixelScene.renderTextBlock(statusStr, 6);
		if (entry.ascended) {
			statusText.hardlight(0xFFD700);
		} else if (entry.won) {
			statusText.hardlight(0x00FF00);
		} else {
			statusText.hardlight(0xFF8800);
		}
		statusText.setPos(80, pos + 1);
		listContent.add(statusText);

		// Details line 2
		String detailsStr = String.format("Kills: %d | Turns: %d | %s",
			entry.enemiesSlain, entry.turnsPlayed, entry.getFormattedDuration());
		RenderedTextBlock detailsText = PixelScene.renderTextBlock(detailsStr, 5);
		detailsText.hardlight(0x888888);
		detailsText.setPos(4, pos + 10);
		listContent.add(detailsText);

		return pos + ITEM_HEIGHT;
	}
}
