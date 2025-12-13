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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunRewards;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

/**
 * Shop window for purchasing unlockable rewards with earned points.
 * Features tabs for Available, Locked, and Unlocked items.
 */
public class WndRewards extends WndTabbed {

	private static final int WIDTH = 130;
	private static final int HEIGHT = 160;
	private static final int ITEM_HEIGHT = 44;

	private ArrayList<CustomRunRewards.Unlockable> currentUnlockables;
	private ScrollPane scrollPane;
	private Component listContent;
	private RenderedTextBlock pointsDisplay;

	private FilterMode currentFilter = FilterMode.AVAILABLE;

	private enum FilterMode {
		AVAILABLE, LOCKED, UNLOCKED
	}

	public WndRewards() {
		super();

		resize(WIDTH, HEIGHT);

		float pos = 0;

		// === TITLE ===
		RenderedTextBlock title = PixelScene.renderTextBlock("REWARDS SHOP", 10);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + 2;

		// === POINTS DISPLAY ===
		int earned = CustomRunRewards.getTotalPointsEarned();
		int available = CustomRunRewards.getAvailablePoints();

		pointsDisplay = PixelScene.renderTextBlock(
			String.format("Points: %d available / %d total", available, earned), 7
		);
		pointsDisplay.hardlight(0xFFD700);
		pointsDisplay.setPos((WIDTH - pointsDisplay.width()) / 2, pos);
		add(pointsDisplay);
		pos = pointsDisplay.bottom() + 4;

		// === TABS ===
		add(new FilterTab(Icons.get(Icons.GOLD), FilterMode.AVAILABLE));
		add(new FilterTab(Icons.get(Icons.CLOSE), FilterMode.LOCKED));
		add(new FilterTab(Icons.get(Icons.CHECKED), FilterMode.UNLOCKED));

		layoutTabs();

		// === SCROLLABLE LIST ===
		listContent = new Component();
		refreshList();

		int btnHeight = AccessibilityConstants.getButtonHeight();
		scrollPane = new ScrollPane(listContent);
		add(scrollPane);
		scrollPane.setRect(0, pos, WIDTH, HEIGHT - pos - btnHeight - 2);
		pos = scrollPane.bottom() + 2;

		// === CLOSE BUTTON ===
		RedButton btnClose = new RedButton("Close") {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnClose.setRect(0, pos, WIDTH, btnHeight);
		add(btnClose);

		select(0);
	}

	private class FilterTab extends IconTab {
		private FilterMode mode;

		public FilterTab(Image icon, FilterMode mode) {
			super(icon);
			this.mode = mode;
		}

		@Override
		protected void select(boolean value) {
			super.select(value);
			if (value) {
				currentFilter = mode;
				refreshList();
			}
		}
	}

	private void refreshList() {
		// Filter unlockables
		ArrayList<CustomRunRewards.Unlockable> allUnlockables = CustomRunRewards.getAllUnlockables();
		currentUnlockables = new ArrayList<>();

		for (CustomRunRewards.Unlockable unlock : allUnlockables) {
			boolean isUnlocked = CustomRunRewards.isUnlocked(unlock.id);
			boolean canAfford = CustomRunRewards.getAvailablePoints() >= unlock.cost;
			boolean hasPrereq = unlock.prerequisite == null ||
				CustomRunRewards.isUnlocked(unlock.prerequisite);

			switch (currentFilter) {
				case AVAILABLE:
					if (!isUnlocked && canAfford && hasPrereq) {
						currentUnlockables.add(unlock);
					}
					break;
				case LOCKED:
					if (!isUnlocked && (!canAfford || !hasPrereq)) {
						currentUnlockables.add(unlock);
					}
					break;
				case UNLOCKED:
					if (isUnlocked) {
						currentUnlockables.add(unlock);
					}
					break;
			}
		}

		// Clear existing content
		listContent.clear();

		float h = 0;

		if (currentUnlockables.isEmpty()) {
			String emptyText = "";
			switch (currentFilter) {
				case AVAILABLE:
					emptyText = "No unlocks available\nEarn more points!";
					break;
				case LOCKED:
					emptyText = "No locked items";
					break;
				case UNLOCKED:
					emptyText = "No unlocks yet\nComplete runs to earn points!";
					break;
			}

			RenderedTextBlock empty = PixelScene.renderTextBlock(emptyText, 8);
			empty.hardlight(0x888888);
			empty.setPos((WIDTH - empty.width()) / 2, 20);
			listContent.add(empty);
			h = empty.bottom() + 20;
		} else {
			// Add entries
			for (CustomRunRewards.Unlockable unlock : currentUnlockables) {
				h = addUnlockableEntry(unlock, h);
			}
		}

		listContent.setSize(WIDTH, h);

		// Update points display
		int earned = CustomRunRewards.getTotalPointsEarned();
		int available = CustomRunRewards.getAvailablePoints();
		pointsDisplay.text(String.format("Points: %d available / %d total", available, earned));
	}

	private float addUnlockableEntry(CustomRunRewards.Unlockable unlock, float pos) {
		boolean isUnlocked = CustomRunRewards.isUnlocked(unlock.id);
		boolean canAfford = CustomRunRewards.getAvailablePoints() >= unlock.cost;
		boolean hasPrereq = unlock.prerequisite == null ||
			CustomRunRewards.isUnlocked(unlock.prerequisite);

		// Background
		ColorBlock bg = new ColorBlock(WIDTH - 4, ITEM_HEIGHT, isUnlocked ? 0xFF1A3A1A : 0xFF1A1A1A);
		bg.x = 2;
		bg.y = pos;
		listContent.add(bg);

		// Icon based on type
		Image icon = null;
		switch (unlock.type) {
			case COSMETIC:
				icon = Icons.get(Icons.PREFS);
				icon.hardlight(0xFF00FF);
				break;
			case MODIFIER:
				icon = Icons.get(Icons.CHALLENGE_COLOR);
				icon.hardlight(0xFF0000);
				break;
			case PRESET:
				icon = Icons.get(Icons.RANKINGS);
				icon.hardlight(0x00FFFF);
				break;
			case TITLE:
				icon = Icons.get(Icons.TALENT);
				icon.hardlight(0xFFD700);
				break;
			case ACHIEVEMENT:
				icon = Icons.get(Icons.CHECKED);
				icon.hardlight(0x00FF00);
				break;
		}
		if (icon != null) {
			icon.x = 6;
			icon.y = pos + 4;
			listContent.add(icon);
		}

		// Name
		RenderedTextBlock nameText = PixelScene.renderTextBlock(unlock.displayName, 8);
		if (isUnlocked) {
			nameText.hardlight(0x00FF00);
		} else if (!canAfford || !hasPrereq) {
			nameText.hardlight(0x888888);
		} else {
			nameText.hardlight(0xFFFFFF);
		}
		nameText.setPos(icon != null ? icon.x + icon.width() + 4 : 6, pos + 2);
		nameText.maxWidth(WIDTH - 30);
		listContent.add(nameText);

		// Cost
		String costStr = unlock.cost == 0 ? "FREE" : unlock.cost + "pts";
		RenderedTextBlock costText = PixelScene.renderTextBlock(costStr, 7);
		if (isUnlocked) {
			costText.hardlight(0x00FF00);
		} else if (canAfford) {
			costText.hardlight(0xFFD700);
		} else {
			costText.hardlight(0xFF4444);
		}
		costText.setPos(WIDTH - costText.width() - 6, pos + 2);
		listContent.add(costText);

		// Description
		RenderedTextBlock descText = PixelScene.renderTextBlock(unlock.description, 6);
		descText.hardlight(0xCCCCCC);
		descText.maxWidth(WIDTH - 12);
		descText.setPos(6, nameText.bottom() + 1);
		listContent.add(descText);

		// Prerequisite warning
		if (!hasPrereq && unlock.prerequisite != null) {
			CustomRunRewards.Unlockable prereq = CustomRunRewards.getUnlockable(unlock.prerequisite);
			if (prereq != null) {
				RenderedTextBlock prereqText = PixelScene.renderTextBlock(
					"Requires: " + prereq.displayName, 5
				);
				prereqText.hardlight(0xFF8800);
				prereqText.setPos(6, descText.bottom() + 1);
				listContent.add(prereqText);
			}
		}

		// Purchase button (only if not unlocked and in available tab)
		if (!isUnlocked && currentFilter == FilterMode.AVAILABLE) {
			int purchaseBtnHeight = Math.min(AccessibilityConstants.getButtonHeight(), 18); // Cap at 18px to fit in item row
			RedButton btnPurchase = new RedButton("Unlock", 7) {
				@Override
				protected void onClick() {
					if (CustomRunRewards.purchaseUnlock(unlock.id)) {
						ShatteredPixelDungeon.scene().add(new WndMessage(
							"Unlocked: " + unlock.displayName + "!"
						));
						refreshList();
					} else {
						ShatteredPixelDungeon.scene().add(new WndMessage(
							"Cannot unlock: insufficient points or missing prerequisite."
						));
					}
				}
			};
			btnPurchase.setRect(WIDTH - 46, pos + ITEM_HEIGHT - purchaseBtnHeight - 2, 40, purchaseBtnHeight);
			btnPurchase.enable(canAfford && hasPrereq);
			listContent.add(btnPurchase);
		}

		// Status badge
		if (isUnlocked) {
			RenderedTextBlock statusText = PixelScene.renderTextBlock("OWNED", 6);
			statusText.hardlight(0x00FF00);
			statusText.setPos(WIDTH - 46, pos + ITEM_HEIGHT - 12);
			listContent.add(statusText);
		}

		return pos + ITEM_HEIGHT + 2;
	}
}
