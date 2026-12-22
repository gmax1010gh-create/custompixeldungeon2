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

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;

/**
 * WndHolidayNotification - Notification shown first time a holiday theme is auto-applied
 *
 * DESIGN PHILOSOPHY (Designer Approved):
 * - Notify player when holiday theme is automatically applied
 * - Show only ONCE per holiday per session (tracked with setting)
 * - Give players control: keep theme, revert, or disable auto-apply
 * - Clear messaging that themes are cosmetic only
 *
 * When triggered:
 * - Player starts game during holiday with auto-apply enabled
 * - Holiday theme has been automatically applied
 * - Player hasn't seen notification for THIS holiday yet
 *
 * Actions available:
 * 1. Keep Theme - Close notification, keep current holiday theme
 * 2. Revert - Switch back to previously selected theme
 * 3. Disable Auto-Apply - Turn off auto-theme feature entirely
 */
public class WndHolidayNotification extends Window {

    private static final int WIDTH_P = 120;
    private static final int WIDTH_L = 144;
    private static final int MARGIN = 2;

    /**
     * Create holiday notification window
     * @param currentTheme The theme that was just auto-applied
     * @param previousTheme The theme the player was using before (null = default)
     */
    public WndHolidayNotification(ThemeConfig currentTheme, String previousTheme) {
        super();

        int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
        float pos = MARGIN;

        // Title with theme emoji/icon indicator
        RenderedTextBlock tfTitle = PixelScene.renderTextBlock("Holiday Theme Active!", 9);
        tfTitle.hardlight(TITLE_COLOR);
        tfTitle.setPos(MARGIN, pos);
        tfTitle.maxWidth(width - MARGIN * 2);
        add(tfTitle);
        pos = tfTitle.bottom() + MARGIN;

        // Main message with dynamic theme date range
        String message = String.format(
            "The %s theme is now active!\n\n" +
            "This is a seasonal theme (available %s). " +
            "You can keep it, switch back to your previous theme, " +
            "or disable auto-apply.\n\n" +
            "Themes are cosmetic only and don't affect gameplay.",
            currentTheme.displayName,
            ThemeManager.getHolidayDateRange(currentTheme.themeId)
        );

        RenderedTextBlock tfMessage = PixelScene.renderTextBlock(6);
        tfMessage.text(message, width - MARGIN * 2);
        tfMessage.setPos(MARGIN, pos);
        add(tfMessage);
        pos = tfMessage.bottom() + MARGIN * 2;

        int btnHeight = AccessibilityConstants.getButtonHeight();
        // Button 1: Keep Theme
        RedButton btnKeep = new RedButton("Keep Theme") {
            @Override
            protected void onClick() {
                // Mark that player has seen notification for this theme
                markHolidayNotificationSeen(currentTheme.themeId);
                hide();
            }
        };
        btnKeep.setRect(MARGIN, pos, width - MARGIN * 2, btnHeight);
        add(btnKeep);
        pos += btnHeight + MARGIN;

        // Button 2: Revert to Previous Theme
        if (previousTheme != null && !previousTheme.isEmpty()) {
            RedButton btnRevert = new RedButton("Revert") {
                @Override
                protected void onClick() {
                    markHolidayNotificationSeen(currentTheme.themeId);
                    // Switch back to previous theme
                    ThemeManager.setTheme(previousTheme);
                    hide();
                }
            };
            btnRevert.setRect(MARGIN, pos, width - MARGIN * 2, btnHeight);
            add(btnRevert);
            pos += btnHeight + MARGIN;
        }

        // Button 3: Disable Auto-Apply
        RedButton btnDisable = new RedButton("Disable Auto-Apply") {
            @Override
            protected void onClick() {
                markHolidayNotificationSeen(currentTheme.themeId);
                // Disable auto-theme feature
                ThemeManager.setAutoThemesEnabled(false);
                hide();
            }
        };
        btnDisable.setRect(MARGIN, pos, width - MARGIN * 2, btnHeight);
        add(btnDisable);
        pos += btnHeight + MARGIN;

        // Resize window to fit content
        resize(width, (int) pos);
    }

    /**
     * Mark that player has seen holiday notification for given theme
     * Used to ensure notification only shows once per holiday per game session
     */
    private static void markHolidayNotificationSeen(String themeId) {
        // Store in settings: "holiday_notif_seen_[themeid]"
        // This prevents re-showing the same notification within same session
        SPDSettings.put("holiday_notif_seen_" + themeId, true);
    }

    /**
     * Check if player has already seen notification for this holiday this session
     * @param themeId The holiday theme ID
     * @return true if notification was already shown this session
     */
    public static boolean hasSeenNotification(String themeId) {
        return SPDSettings.getBoolean("holiday_notif_seen_" + themeId, false);
    }

    /**
     * Reset holiday notification tracking (useful for testing or new day)
     */
    public static void resetNotificationTracking() {
        // Clear all holiday notification flags
        // This allows themes to show notification again on next game start
        // (useful for testing or when a new day begins)
        String[] themeIds = ThemeManager.getAllThemeIds();
        for (String themeId : themeIds) {
            SPDSettings.put("holiday_notif_seen_" + themeId, false);
        }
    }
}
