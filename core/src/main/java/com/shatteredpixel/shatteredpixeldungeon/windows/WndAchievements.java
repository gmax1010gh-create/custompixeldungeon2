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

import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.Game;

public class WndAchievements extends Window {

	public WndAchievements() {
		super();

		// CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
		Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

		// Calculate responsive window size with safe insets
		RectF all = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
		RectF blk = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		all.left = blk.left;
		all.right = blk.right;
		RectF scaled = all.scale(1f / PixelScene.defaultZoom);
		int availW = (int) (cam.width - scaled.left - scaled.right);
		int availH = (int) (cam.height - scaled.top - scaled.bottom);
		int w = (int) (availW * 0.95f);
		int h = (int) (availH * 0.88f);
		resize(w, h);

		// Create content container
		Component content = new Component();
		int contentHeight = buildAchievementContent(content, w);
		content.setSize(w, contentHeight);

		// Wrap in ScrollPane for overflow
		com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane sp =
			new com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane(content);
		add(sp);
		sp.setRect(0, 0, w, h - 20);

		// Exit button
		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnExit.setPos(w - btnExit.width() - 5, 5);
		add(btnExit);
	}

	private int buildAchievementContent(Component content, int w) {
		int spacing = 6;
		int leftCol = 12;
		int y = 12;

		// Title
		RenderedTextBlock title = PixelScene.renderTextBlock("Achievements", 9);
		title.hardlight(Window.TITLE_COLOR);
		title.setPos(leftCol, y);
		content.add(title);
		y += title.height() + 8;

		// Stats bar
		int unlockedCount = AchievementUnlock.getUnlockedCount();
		int totalCount = AchievementUnlock.getTotalCount();
		int percentage = AchievementUnlock.getUnlockPercentage();
		int points = AchievementUnlock.getTotalPoints();

		RenderedTextBlock statsText = PixelScene.renderTextBlock(
			"Unlocked: " + unlockedCount + "/" + totalCount + " (" + percentage + "%)", 7);
		statsText.setPos(leftCol, y);
		content.add(statsText);
		y += statsText.height() + 3;

		RenderedTextBlock pointsText = PixelScene.renderTextBlock(
			"Points: " + points, 7);
		pointsText.setPos(leftCol, y);
		content.add(pointsText);
		y += pointsText.height() + 8;

		// Display achievements by category
		String[] categories = Achievement.getAllCategories();
		for (String category : categories) {
			// Category header
			RenderedTextBlock categoryHeader = PixelScene.renderTextBlock(category, 8);
			categoryHeader.hardlight(0xFFCC44);
			categoryHeader.setPos(leftCol, y);
			content.add(categoryHeader);
			y += categoryHeader.height() + 4;

			// Achievements in this category
			Achievement[] achievements = Achievement.getByCategory(category);
			for (Achievement ach : achievements) {
				boolean unlocked = AchievementUnlock.isUnlocked(ach);

				// Achievement name (with lock icon indicator)
				String achName = (unlocked ? "✓ " : "✗ ") + ach.displayName;
				RenderedTextBlock achNameText = PixelScene.renderTextBlock(achName, 7);

				if (unlocked) {
					achNameText.hardlight(0x00FF00); // Green for unlocked
				} else {
					achNameText.hardlight(0x888888); // Gray for locked
				}

				achNameText.setPos(leftCol + 12, y);
				content.add(achNameText);
				y += achNameText.height() + 2;

				// Achievement description
				RenderedTextBlock descText = PixelScene.renderTextBlock(ach.description, 6);
				descText.maxWidth(w - leftCol - 24);

				if (unlocked) {
					descText.hardlight(0xCCCCCC);
				} else {
					descText.hardlight(0x666666);
				}

				descText.setPos(leftCol + 12, y);
				content.add(descText);
				y += descText.height() + spacing;
			}

			// Space between categories
			y += spacing;
		}

		return y;
	}
}
