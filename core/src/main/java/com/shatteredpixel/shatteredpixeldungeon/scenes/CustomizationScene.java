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
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndAudio;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCharacters;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndItems;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMechanics;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPerformance;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVisuals;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;

/**
 * Full-screen scene for game customizations.
 * Provides access to:
 * - Characters: Hero stats and abilities
 * - Items: Item-related customizations
 * - Visuals: Visual settings and themes
 * - Audio: Sound and music settings
 * - Mechanics: Gameplay mechanics
 * - Performance: Performance settings
 */
public class CustomizationScene extends PixelScene {

    private ScrollPane scrollPane;
    private Component content;

    @Override
    public void create() {
        super.create();

        // CRITICAL: Use uiCamera if Camera.main is null
        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        // Try to load background image
        try {
            Image background = new Image("interfaces/customization_bg.png");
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

        boolean portraitMobile = (!DeviceCompat.isDesktop() && !PixelScene.landscape());
        int margin = portraitMobile ? 8 : 16;
        int contentWidth = Math.min(w - margin * 2, 280);
        int buttonHeight = portraitMobile ? 18 : 24;
        int buttonSpacing = 8;

        // Center content horizontally
        int startX = (w - contentWidth) / 2;
        float pos = margin;

        // === TITLE WITH ICON ===
        Image titleIcon = Icons.get(Icons.PREFS);
        titleIcon.x = startX;
        titleIcon.y = pos;
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("CUSTOMIZATIONS", 12);
        title.hardlight(0xFFCC00);
        title.setPos(titleIcon.x + titleIcon.width() + 6, pos + 2);
        add(title);
        pos = title.bottom() + 16;

        // === SUBTITLE ===
        RenderedTextBlock subtitle = renderTextBlock("Customize your gameplay experience",
                7);
        subtitle.hardlight(0xAAAAAA);
        subtitle.maxWidth(contentWidth);
        subtitle.setPos(startX, pos);
        add(subtitle);
        pos = subtitle.bottom() + 12;

        // === SCROLLABLE CONTENT ===
        float scrollStartY = pos;
        float scrollHeight = h - scrollStartY - margin;

        content = new Component();

        float contentPos = 0;

        // Characters
        StyledButton btnCharacters = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Characters") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndCharacters());
            }
        };
        btnCharacters.icon(Icons.get(Icons.DEPTH));
        btnCharacters.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnCharacters);
        contentPos += buttonHeight + buttonSpacing;

        // Items
        StyledButton btnItems = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Items") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndItems());
            }
        };
        btnItems.icon(Icons.get(Icons.BACKPACK));
        btnItems.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnItems);
        contentPos += buttonHeight + buttonSpacing;

        // Visuals
        StyledButton btnVisuals = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Visuals") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndVisuals());
            }
        };
        btnVisuals.icon(Icons.get(Icons.DISPLAY));
        btnVisuals.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnVisuals);
        contentPos += buttonHeight + buttonSpacing;

        // Audio
        StyledButton btnAudio = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Audio") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndAudio());
            }
        };
        btnAudio.icon(Icons.get(Icons.AUDIO));
        btnAudio.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnAudio);
        contentPos += buttonHeight + buttonSpacing;

        // Mechanics
        StyledButton btnMechanics = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Mechanics") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndMechanics());
            }
        };
        btnMechanics.icon(Icons.get(Icons.CHALLENGE_COLOR));
        btnMechanics.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnMechanics);
        contentPos += buttonHeight + buttonSpacing;

        // Performance
        StyledButton btnPerformance = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Performance") {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.scene().add(new WndPerformance());
            }
        };
        btnPerformance.icon(Icons.get(Icons.PREFS));
        btnPerformance.setRect(0, contentPos, contentWidth, buttonHeight);
        content.add(btnPerformance);
        contentPos += buttonHeight + buttonSpacing;

        content.setSize(contentWidth, contentPos);

        scrollPane = new ScrollPane(content);
        add(scrollPane);
        scrollPane.setRect(startX, scrollStartY, contentWidth, scrollHeight);

        // === EXIT BUTTON (top right corner for back navigation) ===
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
            }
        };
        btnExit.setPos(w - btnExit.width(), 0);
        add(btnExit);

        fadeIn();
    }
}
