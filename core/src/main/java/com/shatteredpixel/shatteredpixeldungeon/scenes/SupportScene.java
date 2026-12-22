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
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

/**
 * Support scene for bug reports, suggestions, and help requests.
 * Connects users to support email: custompixeldungeon2@gmail.com
 */
public class SupportScene extends PixelScene {

    private static final String SUPPORT_EMAIL = "custompixeldungeon2@gmail.com";

    @Override
    public void create() {
        super.create();

        // Use uiCamera if Camera.main is null
        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        // Try to load background image
        try {
            Image background = new Image("interfaces/support_bg.png");
            background.scale.set(
                    Math.max((float) w / background.width, (float) h / background.height));
            background.x = (w - background.width * background.scale.x) / 2;
            background.y = (h - background.height * background.scale.y) / 2;
            background.alpha(0.3f);
            add(background);
        } catch (Exception e) {
            // Background not found - use color fallback
            ColorBlock bg = new ColorBlock(w, h, 0xFF1a2a3e);
            add(bg);
        }

        com.watabou.utils.RectF insets = getCommonInsets();
        float safeX = insets.left;
        float safeY = insets.top;
        float safeW = w - insets.left - insets.right;

        boolean portrait = safeW < 220;
        int margin = portrait ? 8 : 16;
        int contentWidth = (int) Math.min(safeW - margin * 2, 300);
        int buttonHeight = portrait ? 24 : 28;
        int buttonSpacing = 10;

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

        // === TITLE ===
        Image titleIcon = Icons.get(Icons.INFO);
        if (portrait && titleIcon.height() > 12) {
            titleIcon.scale.set(12f / titleIcon.height());
        }
        titleIcon.x = startX;
        titleIcon.y = pos;
        align(titleIcon);
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("SUPPORT", portrait ? 9 : 12);
        title.hardlight(0x44AAFF);
        title.setPos(titleIcon.x + titleIcon.width() + 6, pos + (portrait ? 2 : 1));
        align(title);
        add(title);
        pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 10;

        // === SUBTITLE ===
        RenderedTextBlock subtitle = renderTextBlock(
                "Need help? Found a bug? Have a suggestion?\nWe'd love to hear from you!", 7);
        subtitle.hardlight(0xCCCCCC);
        subtitle.maxWidth(contentWidth);
        subtitle.setPos(startX, pos);
        add(subtitle);
        pos = subtitle.bottom() + 16;

        // === REPORT BUG BUTTON ===
        StyledButton btnBug = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Report a Bug") {
            @Override
            protected void onClick() {
                openEmail("Bug Report",
                        "Please describe the bug you encountered:\n\n" +
                                "What happened:\n\n" +
                                "What you expected:\n\n" +
                                "Steps to reproduce:\n\n" +
                                "Device/OS: ");
            }
        };
        btnBug.icon(Icons.get(Icons.WARNING));
        btnBug.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnBug);
        pos += buttonHeight + 4;

        RenderedTextBlock bugDesc = renderTextBlock("Report crashes, glitches, or unexpected behavior", 6);
        bugDesc.hardlight(0x888888);
        bugDesc.setPos(startX + 4, pos);
        add(bugDesc);
        pos = bugDesc.bottom() + buttonSpacing;

        // === SUGGESTION BUTTON ===
        StyledButton btnSuggestion = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Make a Suggestion") {
            @Override
            protected void onClick() {
                openEmail("Feature Suggestion",
                        "I have a suggestion for Custom Pixel Dungeon:\n\n" +
                                "Idea:\n\n" +
                                "Why it would be great:\n\n");
            }
        };
        btnSuggestion.icon(Icons.get(Icons.CHANGES));
        btnSuggestion.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnSuggestion);
        pos += buttonHeight + 4;

        RenderedTextBlock suggestionDesc = renderTextBlock("Share ideas for new features or improvements", 6);
        suggestionDesc.hardlight(0x888888);
        suggestionDesc.setPos(startX + 4, pos);
        add(suggestionDesc);
        pos = suggestionDesc.bottom() + buttonSpacing;

        // === HELP BUTTON ===
        StyledButton btnHelp = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Ask for Help") {
            @Override
            protected void onClick() {
                openEmail("Help Request",
                        "I need help with Custom Pixel Dungeon:\n\n" +
                                "What I'm trying to do:\n\n" +
                                "What I've tried:\n\n" +
                                "My device/OS: ");
            }
        };
        btnHelp.icon(Icons.get(Icons.INFO));
        btnHelp.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnHelp);
        pos += buttonHeight + 4;

        RenderedTextBlock helpDesc = renderTextBlock("Get assistance with game issues or questions", 6);
        helpDesc.hardlight(0x888888);
        helpDesc.setPos(startX + 4, pos);
        add(helpDesc);
        pos = helpDesc.bottom() + buttonSpacing + 16;

        // === DONATION SECTION ===
        RenderedTextBlock donateLabel = renderTextBlock("Support Development", 8);
        donateLabel.hardlight(0xFFD700); // Gold color
        donateLabel.setPos(startX, pos);
        add(donateLabel);
        pos = donateLabel.bottom() + 4;

        RenderedTextBlock donateDesc = renderTextBlock(
                "If you enjoy Custom Pixel Dungeon, consider\nsupporting its development with a donation!", 6);
        donateDesc.hardlight(0xCCCCCC);
        donateDesc.maxWidth(contentWidth);
        donateDesc.setPos(startX, pos);
        add(donateDesc);
        pos = donateDesc.bottom() + 8;

        StyledButton btnDonate = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Donate via PayPal") {
            @Override
            protected void onClick() {
                openDonationPage();
            }
        };
        btnDonate.icon(Icons.get(Icons.GOLD));
        btnDonate.setRect(startX, pos, contentWidth, buttonHeight);
        add(btnDonate);
        pos += buttonHeight + buttonSpacing + 16;

        // === EMAIL INFO ===
        RenderedTextBlock emailLabel = renderTextBlock("Support Email:", 7);
        emailLabel.hardlight(0xAAAAAA);
        emailLabel.setPos(startX, pos);
        add(emailLabel);
        pos = emailLabel.bottom() + 2;

        RenderedTextBlock emailText = renderTextBlock(SUPPORT_EMAIL, 8);
        emailText.hardlight(0x44AAFF);
        emailText.setPos(startX, pos);
        add(emailText);

        fadeIn();
    }

    @Override
    protected void onBackPressed() {
        ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
    }

    private void openDonationPage() {
        // PayPal.me donation link
        String donationUrl = "https://paypal.me/custompd2";

        try {
            com.watabou.noosa.Game.platform.openURI(donationUrl);
        } catch (Exception e) {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                    "Please visit: " + donationUrl);
        }
    }

    private void openEmail(String subject, String body) {
        try {
            String mailtoUri = "mailto:" + SUPPORT_EMAIL +
                    "?subject=" + java.net.URLEncoder.encode("[Custom PD] " + subject, "UTF-8") +
                    "&body=" + java.net.URLEncoder.encode(body, "UTF-8");

            com.watabou.noosa.Game.platform.openURI(mailtoUri);
        } catch (Exception e) {
            // If mailto fails, show message
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
                    "Please email: " + SUPPORT_EMAIL);
        }
    }
}
