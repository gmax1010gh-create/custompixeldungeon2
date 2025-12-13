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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.Game;

/**
 * Simplified marketplace browser for custom run assets and modifications.
 * Phase 3.4 implementation - placeholderbrowse for Phase 4 full marketplace with backend.
 */
public class WndMarketplaceBrowser extends Window {

	public WndMarketplaceBrowser() {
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
		int contentHeight = buildMarketplaceContent(content, w);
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

	private int buildMarketplaceContent(Component content, int w) {
		int spacing = 6;
		int leftCol = 12;
		int y = 12;

		// Title
		RenderedTextBlock title = PixelScene.renderTextBlock("Marketplace", 9);
		title.hardlight(Window.TITLE_COLOR);
		title.setPos(leftCol, y);
		content.add(title);
		y += title.height() + 8;

		// Status message
		RenderedTextBlock statusText = PixelScene.renderTextBlock(
			"Marketplace Coming Soon!\n\n" +
			"The community marketplace system is in active development. " +
			"In future releases, you'll be able to:\n\n" +
			"• Browse custom assets and modifications\n" +
			"• Download popular mods created by the community\n" +
			"• Rate and review community content\n" +
			"• Upload your own assets and modifications\n" +
			"• Manage active mods and load order\n\n" +
			"Thank you for your patience!",
			7);
		statusText.maxWidth(w - leftCol - 24);
		statusText.hardlight(0xAAAACC);
		statusText.setPos(leftCol, y);
		content.add(statusText);
		y += statusText.height() + 12;

		// Section: Planned Features
		RenderedTextBlock featuresLabel = PixelScene.renderTextBlock("Planned Features", 8);
		featuresLabel.hardlight(0xFFCC44);
		featuresLabel.setPos(leftCol, y);
		content.add(featuresLabel);
		y += featuresLabel.height() + 4;

		// Features list
		String[] features = {
			"• Asset Browser: Browse textures, sprites, animations",
			"• Code Mods: Community-created gameplay modifications",
			"• Ratings System: Upvote/downvote community content",
			"• Download Management: Easy one-click downloads",
			"• Mod Manager: Enable/disable active mods",
			"• Load Order Control: Specify mod loading priority",
			"• Creator Tools: Upload and share your own content",
			"• Moderation: Community reporting and review system"
		};

		for (String feature : features) {
			RenderedTextBlock featureText = PixelScene.renderTextBlock(feature, 6);
			featureText.maxWidth(w - leftCol - 24);
			featureText.hardlight(0x999999);
			featureText.setPos(leftCol + 12, y);
			content.add(featureText);
			y += featureText.height() + 2;
		}

		y += spacing;

		// Section: Implementation Timeline
		RenderedTextBlock timelineLabel = PixelScene.renderTextBlock("Implementation Timeline", 8);
		timelineLabel.hardlight(0xFFCC44);
		timelineLabel.setPos(leftCol, y);
		content.add(timelineLabel);
		y += timelineLabel.height() + 4;

		String[] timeline = {
			"Phase 4: Marketplace Backend Infrastructure",
			"  - Server/API setup",
			"  - Database design",
			"  - Authentication system",
			"  - Security and moderation tools",
			"",
			"Phase 5: Client-Side Features",
			"  - Full marketplace UI implementation",
			"  - Asset upload/download system",
			"  - Code override mechanism (script engine)",
			"  - Mod manager interface",
			"  - Testing and optimization"
		};

		for (String item : timeline) {
			int fontSize = item.startsWith("Phase") ? 7 : 6;
			int color = item.startsWith("Phase") ? 0xFFAA44 : (item.isEmpty() ? 0 : 0x888888);

			RenderedTextBlock timelineText = PixelScene.renderTextBlock(item, fontSize);
			timelineText.maxWidth(w - leftCol - 24);
			if (color != 0) {
				timelineText.hardlight(color);
			}
			timelineText.setPos(leftCol + (item.startsWith("  ") ? 12 : 0), y);
			content.add(timelineText);
			y += timelineText.height() + (item.isEmpty() ? 2 : 1);
		}

		y += spacing;

		// Section: Getting Started
		RenderedTextBlock gettingStartedLabel = PixelScene.renderTextBlock("Meanwhile...", 8);
		gettingStartedLabel.hardlight(0xFFCC44);
		gettingStartedLabel.setPos(leftCol, y);
		content.add(gettingStartedLabel);
		y += gettingStartedLabel.height() + 4;

		String[] tips = {
			"• Customize your custom runs with our extensive modifier system",
			"• Track your achievements across runs",
			"• Manage audio and visual quality settings",
			"• Compete on the local leaderboard",
			"• Unlock cosmetics through achievements"
		};

		for (String tip : tips) {
			RenderedTextBlock tipText = PixelScene.renderTextBlock(tip, 6);
			tipText.maxWidth(w - leftCol - 24);
			tipText.hardlight(0x999999);
			tipText.setPos(leftCol + 12, y);
			content.add(tipText);
			y += tipText.height() + 2;
		}

		return y + spacing;
	}
}
