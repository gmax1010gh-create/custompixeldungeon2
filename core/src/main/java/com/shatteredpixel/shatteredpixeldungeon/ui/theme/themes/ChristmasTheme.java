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
 * Christmas theme - red, green, and gold
 */
public class ChristmasTheme extends ThemeConfig {
    public ChristmasTheme() {
        super(new ThemeBuilder("christmas", "Christmas")
            .description("Ho ho ho! (Auto-applied Dec 1-26)")
            .holidayTheme(true)

            // Bright red and green windows with gold trim for classic Christmas
            .windowBg(0xE6220000)              // Bright red background
            .windowBorder(0xFFFFFF00)          // Bright gold border
            .windowShadow(0x88001100)          // Deep red shadow
            .windowTitleBg(0xFF00AA00)         // Bright Christmas green
            .windowTitleText(0xFFFFFF00)       // Bright gold text

            // Red and green buttons for strong holiday feel
            .buttonBg(0xFF00AA00)              // Bright green buttons
            .buttonBgPressed(0xFF00CC00)
            .buttonBgDisabled(0xFF005500)
            .buttonText(0xFFFFFF00)
            .buttonTextDisabled(0xFFCCCC00)
            .buttonBorder(0xFFFFFF00)
            .styledButtonBg(0xFF00AA00)
            .styledButtonIcon(0xFFFFFF00)

            // Vivid red and green HUD for festive feel
            .hudHealthBar(0xFFFF0000)          // Bright Christmas red
            .hudHealthBarBg(0xFF660000)
            .hudExpBar(0xFF00FF00)             // Bright Christmas green
            .hudExpBarBg(0xFF006600)
            .hudShieldBar(0xFFFFFF00)          // Bright gold shield
            .hudLevelText(0xFFFFFF00)
            .hudDepthText(0xFFFFFF00)
            .toolbarBg(0xE6220000)
            .toolbarSlotBg(0xFF00AA00)
            .toolbarSlotBorder(0xFFFFFF00)
            .toolbarDangerMode(0xFFFF0000)
            .inventoryBg(0xE6220000)
            .inventorySlotBg(0xFF00AA00)
            .inventorySlotBorder(0xFFFFFF00)
            .inventoryGoldText(0xFFFFFF00)

            // Cool blue-white fog for snowy atmosphere
            .fogOfWarColor(0x880000FF)
            .fogOfWarAlpha(0.4f)
            .shadowColor(0x88001100)
            .levelBgTint(0xFFEEFFFF)           // Cool blue-white for snow effect
            .levelBgBrightness(1.1f)           // Bright and crisp

            // Festive red and gold text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFEEEEEE)
            .textPositive(0xFF00FF00)
            .textNegative(0xFFFF0000)
            .textWarning(0xFFFFFF00)
            .textHighlight(0xFFFFFF00)
            .textTitle(0xFFFFFF00)

            // Green and gold tabs
            .tabBg(0xFF00AA00)
            .tabBgSelected(0xFF00CC00)
            .tabBorder(0xFFFFFF00)
            .tabIcon(0xFFDDDD00)
            .tabIconSelected(0xFFFFFF00)

            // Gold sliders with green track
            .sliderBg(0xFF006600)
            .sliderFg(0xFFFFFF00)
            .sliderKnob(0xFFFFFF00)
            .checkboxBg(0xFF00AA00)
            .checkboxChecked(0xFFFFFF00)

            // Red and green quick bags
            .quickBagBg(0xE6220000)
            .quickBagSlotBg(0xFF00AA00)
            .quickBagSlotBorder(0xFFFFFF00)

            // Enable snowfall particles for full Christmas effect
            .enableSnowfall(true)
            .particleMultiplier(2.0f)
        );
    }
}
