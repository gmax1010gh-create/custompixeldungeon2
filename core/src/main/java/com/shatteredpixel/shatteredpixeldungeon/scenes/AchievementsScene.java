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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.Achievement;
import com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;

/**
 * Full-screen scene for viewing achievements in custom mode.
 * Displays all achievements organized by category with unlock status.
 */
public class AchievementsScene extends PixelScene {

    private Image background;
    private ScrollPane scrollPane;
    private Component content;

    @Override
    public void create() {
        super.create();

        // Use uiCamera if Camera.main is null
        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        // Try to load background image
        try {
            background = new Image("interfaces/achievements_bg.png");
            background.scale.set(
                    Math.max((float) w / background.width, (float) h / background.height));
            background.x = (w - background.width * background.scale.x) / 2;
            background.y = (h - background.height * background.scale.y) / 2;
            background.alpha(0.3f);
            add(background);
        } catch (Exception e) {
            // Background not found - use color fallback
            ColorBlock bg = new ColorBlock(w, h, 0xFF1a1a2e);
            add(bg);
        }

        boolean portraitMobile = (!DeviceCompat.isDesktop() && !PixelScene.landscape());
        int margin = portraitMobile ? 6 : 12;
        int contentWidth = w - margin * 2;

        float pos = margin;

        // === TITLE ===
        Image titleIcon = Icons.get(Icons.GOLD);
        titleIcon.x = margin;
        titleIcon.y = pos;
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("ACHIEVEMENTS", 12);
        title.hardlight(0xFFD700); // Gold color
        title.setPos(titleIcon.x + titleIcon.width() + 6, pos + 2);
        add(title);
        pos = title.bottom() + 8;

        // === STATS BAR ===
        int unlockedCount = AchievementUnlock.getUnlockedCount();
        int totalCount = AchievementUnlock.getTotalCount();
        int percentage = AchievementUnlock.getUnlockPercentage();
        int points = AchievementUnlock.getTotalPoints();

        // Progress bar background
        ColorBlock progressBg = new ColorBlock(contentWidth, 12, 0xFF333333);
        progressBg.x = margin;
        progressBg.y = pos;
        add(progressBg);

        // Progress bar fill
        int progressWidth = Math.max(1, (contentWidth * unlockedCount) / Math.max(1, totalCount));
        ColorBlock progressFill = new ColorBlock(progressWidth, 12, 0xFF44AA44);
        progressFill.x = margin;
        progressFill.y = pos;
        add(progressFill);

        RenderedTextBlock progressText = renderTextBlock(
                unlockedCount + "/" + totalCount + " (" + percentage + "%)", 7);
        progressText.hardlight(0xFFFFFF);
        progressText.setPos(margin + (contentWidth - progressText.width()) / 2, pos + 1);
        add(progressText);
        pos = progressBg.y + progressBg.height() + 4;

        // Points display
        RenderedTextBlock pointsText = renderTextBlock("Total Points: " + points, 8);
        pointsText.hardlight(0xFFD700);
        pointsText.setPos(margin, pos);
        add(pointsText);
        pos = pointsText.bottom() + 12;

        // === SCROLLABLE ACHIEVEMENTS LIST ===
        float scrollStartY = pos;
        // Use full height minus small margin at bottom (no bottom button needed)
        float scrollHeight = h - scrollStartY - margin;

        content = new Component();
        buildAchievementsList(contentWidth);

        scrollPane = new ScrollPane(content);
        add(scrollPane);
        scrollPane.setRect(margin, scrollStartY, contentWidth, scrollHeight);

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

    private void buildAchievementsList(int width) {
        content.clear();

        float pos = 0;
        int categoryGap = 12;
        int itemGap = 4;

        String[] categories = Achievement.getAllCategories();

        for (String category : categories) {
            // Category header
            ColorBlock headerBg = new ColorBlock(width, 20, 0x44FFD700);
            headerBg.x = 0;
            headerBg.y = pos;
            content.add(headerBg);

            RenderedTextBlock header = PixelScene.renderTextBlock(category.toUpperCase(), 9);
            header.hardlight(0xFFD700);
            header.setPos(8, pos + 4);
            content.add(header);

            // Category progress
            Achievement[] categoryAchievements = Achievement.getByCategory(category);
            int catUnlocked = 0;
            for (Achievement a : categoryAchievements) {
                if (AchievementUnlock.isUnlocked(a))
                    catUnlocked++;
            }
            RenderedTextBlock catProgress = PixelScene.renderTextBlock(
                    catUnlocked + "/" + categoryAchievements.length, 7);
            catProgress.hardlight(0xAAAAAA);
            catProgress.setPos(width - catProgress.width() - 8, pos + 5);
            content.add(catProgress);

            pos += 22;

            // Achievements in this category
            for (Achievement ach : categoryAchievements) {
                pos = addAchievementEntry(ach, pos, width);
                pos += itemGap;
            }

            pos += categoryGap;
        }

        content.setSize(width, pos);
    }

    private float addAchievementEntry(Achievement ach, float yPos, int width) {
        boolean unlocked = AchievementUnlock.isUnlocked(ach);
        int entryHeight = 36;

        // Entry background
        int bgColor = unlocked ? 0x33448844 : 0x22444444;
        ColorBlock entryBg = new ColorBlock(width - 4, entryHeight, bgColor);
        entryBg.x = 2;
        entryBg.y = yPos;
        content.add(entryBg);

        // Difficulty/points indicator
        ColorBlock diffIndicator = new ColorBlock(4, entryHeight, ach.getColor());
        diffIndicator.x = 2;
        diffIndicator.y = yPos;
        content.add(diffIndicator);

        // Achievement name with unlock icon
        String icon = unlocked ? "✓ " : "✗ ";
        RenderedTextBlock nameText = PixelScene.renderTextBlock(icon + ach.displayName, 8);
        nameText.hardlight(unlocked ? 0xFFFFFF : 0x888888);
        nameText.setPos(10, yPos + 4);
        content.add(nameText);

        // Points badge
        RenderedTextBlock pointsBadge = PixelScene.renderTextBlock(ach.getPoints() + " pts", 6);
        pointsBadge.hardlight(ach.getColor());
        pointsBadge.setPos(width - pointsBadge.width() - 8, yPos + 4);
        content.add(pointsBadge);

        // Description
        RenderedTextBlock descText = PixelScene.renderTextBlock(ach.description, 6);
        descText.hardlight(unlocked ? 0xCCCCCC : 0x666666);
        descText.maxWidth(width - 20);
        descText.setPos(10, yPos + 18);
        content.add(descText);

        return yPos + entryHeight;
    }
}
