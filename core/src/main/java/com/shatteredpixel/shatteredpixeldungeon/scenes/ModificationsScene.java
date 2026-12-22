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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModCreator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModManager;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModMarketplace;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;

/**
 * Full-screen scene for mod management.
 * Provides access to:
 * - Manage Mods: Enable/disable installed mods
 * - Browse Marketplace: Download mods from online marketplace
 * - Mod Creator: Create and upload new mods
 */
public class ModificationsScene extends PixelScene {

    @Override
    public void create() {
        super.create();

        // CRITICAL: Use uiCamera if Camera.main is null
        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        // Try to load background image
        try {
            Image background = new Image("interfaces/modifications_bg.png");
            background.scale.set(
                    Math.max((float) w / background.width, (float) h / background.height));
            background.x = (w - background.width * background.scale.x) / 2;
            background.y = (h - background.height * background.scale.y) / 2;
            background.alpha(0.3f);
            add(background);
        } catch (Exception e) {
            // Background not found - use color fallback
            com.watabou.noosa.ColorBlock bg = new com.watabou.noosa.ColorBlock(w, h, 0xFF1a1a2e);
            add(bg);
        }

        com.watabou.utils.RectF insets = getCommonInsets();
        float safeX = insets.left;
        float safeY = insets.top;
        float safeW = w - insets.left - insets.right;

        boolean portrait = safeW < 220;
        int margin = portrait ? 8 : 16;
        int contentWidth = (int) Math.min(safeW - margin * 2, 280);
        int buttonHeight = portrait ? 20 : 24;
        int buttonSpacing = 8;

        // Center content horizontally
        float startX = safeX + (safeW - contentWidth) / 2f;
        float pos = safeY + margin;

        // === EXIT BUTTON (top right corner, inset-safe) ===
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                onBackPressed();
            }
        };
        btnExit.setRect(safeX + safeW - 22f, safeY + 2f, 20f, 20f);
        add(btnExit);

        // === TITLE WITH ICON ===
        Image titleIcon = Icons.get(Icons.PREFS);
        if (portrait && titleIcon.height() > 12) {
            titleIcon.scale.set(12f / titleIcon.height());
        }
        titleIcon.x = startX;
        titleIcon.y = pos;
        align(titleIcon);
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("MODIFICATIONS", portrait ? 9 : 12);
        title.hardlight(0xFFCC00);
        float titleMaxW = Math.max(60f, btnExit.left() - (titleIcon.x + titleIcon.width() + 6f) - 2f);
        if (title.width() > titleMaxW) {
            title.maxWidth((int) titleMaxW);
        }
        title.setPos(titleIcon.x + titleIcon.width() + 6, pos + (portrait ? 2 : 1));
        align(title);
        add(title);
        pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 12;

        // === SUBTITLE ===
        RenderedTextBlock subtitle = renderTextBlock("Mods can add new content, change sprites, and modify gameplay",
                7);
        subtitle.hardlight(0xAAAAAA);
        subtitle.maxWidth(contentWidth);
        subtitle.setPos(startX, pos);
        add(subtitle);
        pos = subtitle.bottom() + 16;

        // === MANAGE MODS BUTTON ===
        StyledButton btnManageMods = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Manage Mods") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndModManager());
            }
        };
        btnManageMods.icon(Icons.get(Icons.CHECKED));
        btnManageMods.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnManageMods);
        pos += buttonHeight + buttonSpacing;

        // Manage mods description
        RenderedTextBlock manageDesc = renderTextBlock("Enable or disable installed mods", 6);
        manageDesc.hardlight(0x888888);
        manageDesc.maxWidth(contentWidth - 8);
        manageDesc.setPos(startX + 4, pos);
        add(manageDesc);
        pos = manageDesc.bottom() + 12;

        // === BROWSE MARKETPLACE BUTTON ===
        StyledButton btnMarketplace = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Browse Marketplace") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndModMarketplace());
            }
        };
        btnMarketplace.icon(Icons.get(Icons.NEWS));
        btnMarketplace.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnMarketplace);
        pos += buttonHeight + buttonSpacing;

        // Marketplace description
        RenderedTextBlock marketDesc = renderTextBlock("Download mods from the online marketplace", 6);
        marketDesc.hardlight(0x888888);
        marketDesc.maxWidth(contentWidth - 8);
        marketDesc.setPos(startX + 4, pos);
        add(marketDesc);
        pos = marketDesc.bottom() + 12;

        // === MOD CREATOR BUTTON ===
        StyledButton btnModCreator = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Mod Creator") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().addToFront(new WndModCreator());
            }
        };
        btnModCreator.icon(Icons.get(Icons.CHANGES));
        btnModCreator.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnModCreator);
        pos += buttonHeight + buttonSpacing;

        // Creator description
        RenderedTextBlock creatorDesc = renderTextBlock("Create your own mods to share or sell", 6);
        creatorDesc.hardlight(0x888888);
        creatorDesc.maxWidth(contentWidth - 8);
        creatorDesc.setPos(startX + 4, pos);
        add(creatorDesc);

        fadeIn();
    }

    @Override
    protected void onBackPressed() {
        ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
    }
}
