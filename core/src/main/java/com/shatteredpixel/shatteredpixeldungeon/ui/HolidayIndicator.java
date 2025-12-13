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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.watabou.noosa.ui.Component;

/**
 * HolidayIndicator - Persistent visual indicator when holiday theme is active
 *
 * DESIGN PHILOSOPHY (Designer Approved):
 * - Show subtle visual cue when holiday theme is active
 * - Helps players understand why colors have changed
 * - Positioned unobtrusively (e.g., corner of HUD)
 * - Optional text showing current theme name
 * - Clickable to access theme settings (optional)
 *
 * Implementation Notes:
 * - This component should be added to StatusPane (HUD area)
 * - Shows only when holiday theme is active
 * - Can display theme emoji, icon, or short text label
 * - Takes up minimal space (~24-32 pixels width)
 *
 * Integration Points:
 * 1. StatusPane.java - Add HolidayIndicator to HUD layout
 * 2. Call isHolidayThemeActive() to check visibility
 * 3. Optional: Add click handler to open theme settings
 *
 * Example Usage in StatusPane:
 * ```
 * if (HolidayIndicator.isHolidayThemeActive()) {
 *     HolidayIndicator indicator = new HolidayIndicator();
 *     indicator.setPos(hudWidth - 32, 2);
 *     add(indicator);
 * }
 * ```
 */
public class HolidayIndicator extends Component {

    private RenderedTextBlock holidayLabel;
    private int indicatorColor;

    /**
     * Create holiday indicator showing current theme name
     */
    public HolidayIndicator() {
        if (!isHolidayThemeActive()) {
            return; // Don't create if no holiday theme
        }

        String themeName = ThemeManager.getCurrentThemeName();
        String displayLabel = "🎄 " + themeName; // Add emoji for visual appeal

        // Create label - use theme's title color for consistency
        holidayLabel = PixelScene.renderTextBlock(displayLabel, 6);
        indicatorColor = ThemeManager.getTheme().textTitle;
        holidayLabel.hardlight(indicatorColor);

        add(holidayLabel);
        width = holidayLabel.width() + 4;
        height = holidayLabel.height() + 2;
    }

    /**
     * Check if a holiday theme is currently active
     * @return true if current theme is a holiday theme
     */
    public static boolean isHolidayThemeActive() {
        return ThemeManager.isHolidayTheme();
    }

    /**
     * Get emoji for current holiday theme (for visual indicator)
     * @return emoji string or empty string if no holiday theme
     */
    public static String getHolidayEmoji() {
        if (!isHolidayThemeActive()) {
            return "";
        }

        String currentTheme = ThemeManager.getTheme().themeId;
        switch (currentTheme) {
            case "christmas":
            case "christmas_accessible":
                return "🎄"; // Christmas tree
            case "easter":
                return "🐰"; // Easter bunny
            case "halloween":
                return "🎃"; // Jack-o-lantern
            case "newyear":
                return "🎆"; // Fireworks
            case "lunaryear":
                return "🧧"; // Red envelope (lunar new year)
            case "valentine":
                return "❤️"; // Heart
            case "diwali":
                return "💡"; // Oil lamp
            case "winter":
                return "❄️"; // Snowflake
            default:
                return "✨"; // Sparkles (generic holiday)
        }
    }

    /**
     * Get color recommendation for this holiday theme
     * @return ARGB color value for indicator display
     */
    public static int getHolidayColor() {
        if (!isHolidayThemeActive()) {
            return 0xFFFFFFFF; // White (default)
        }

        // Use the theme's text highlight color for visibility
        return ThemeManager.getTheme().textHighlight;
    }

    @Override
    public synchronized void update() {
        super.update();
        // Could add animation/blinking effect here if desired
    }
}
