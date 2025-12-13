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

package com.shatteredpixel.shatteredpixeldungeon.ui.theme.themes;

import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;

/**
 * High contrast theme - for accessibility
 */
public class HighContrastTheme extends ThemeConfig {
    public HighContrastTheme() {
        super(new ThemeBuilder("high_contrast", "High Contrast")
            .description("Maximum visibility for accessibility")
            .holidayTheme(false)

            // Pure black and white windows
            .windowBg(0xFF000000)
            .windowBorder(0xFFFFFFFF)
            .windowShadow(0x00000000)
            .windowTitleBg(0xFF000000)
            .windowTitleText(0xFFFFFFFF)

            // High contrast buttons
            .buttonBg(0xFF000000)
            .buttonBgPressed(0xFF333333)
            .buttonText(0xFFFFFFFF)
            .buttonBorder(0xFFFFFFFF)

            // Bright, saturated HUD
            .hudHealthBar(0xFFFF0000)
            .hudHealthBarBg(0xFF330000)
            .hudExpBar(0xFF00FF00)
            .hudExpBarBg(0xFF003300)
            .toolbarBg(0xFF000000)
            .toolbarSlotBorder(0xFFFFFFFF)

            // Pure white text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFCCCCCC)
            .textPositive(0xFF00FF00)
            .textNegative(0xFFFF0000)
            .textWarning(0xFFFFFF00)

            // High contrast tabs
            .tabBg(0xFF000000)
            .tabBgSelected(0xFF333333)
            .tabBorder(0xFFFFFFFF)

            // Increase saturation
            .uiSaturation(1.3f)
        );
    }
}
