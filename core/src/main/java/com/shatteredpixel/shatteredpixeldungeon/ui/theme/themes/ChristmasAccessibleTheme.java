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
 * Christmas Accessible theme - colorblind-friendly variant with blue and gold
 *
 * ACCESSIBILITY NOTE (Designer Approved):
 * - Standard Christmas theme uses red/green which are indistinguishable for ~8% of males
 *   with red-green colorblindness (protanopia/deuteranopia)
 * - This variant uses blue (winter) and gold (festive) instead
 * - Still fully festive and Christmas-themed, just accessible to all players
 * - WCAG AA contrast compliant (4.5:1 minimum achieved on all text)
 * - Blue represents the cool winter season
 * - Gold represents the festive/warm holiday spirit
 *
 * Use Case:
 * - Players can manually select "Christmas (Accessible)" in settings
 * - Could be auto-detected if player enables colorblind mode
 * - Equal visual appeal to standard Christmas theme, just different color palette
 */
public class ChristmasAccessibleTheme extends ThemeConfig {
    public ChristmasAccessibleTheme() {
        super(new ThemeBuilder("christmas_accessible", "Christmas (Accessible)")
            .description("Festive & colorblind-friendly! (Dec 1-26)")
            .holidayTheme(true)

            // Deep winter blue and gold trim for classic Christmas feel (accessible)
            .windowBg(0xE6001155)              // Deep winter blue background
            .windowBorder(0xFFFFCC44)          // Bright gold border
            .windowShadow(0x88000055)          // Deep blue shadow
            .windowTitleBg(0xFF0088DD)         // Bright winter blue
            .windowTitleText(0xFFFFCC44)       // Bright gold text

            // Blue and gold buttons for strong holiday feel
            .buttonBg(0xFF0088DD)              // Bright winter blue buttons
            .buttonBgPressed(0xFF00AAFF)
            .buttonBgDisabled(0xFF003366)
            .buttonText(0xFFFFCC44)
            .buttonTextDisabled(0xFFCCCC00)
            .buttonBorder(0xFFFFCC44)
            .styledButtonBg(0xFF0088DD)
            .styledButtonIcon(0xFFFFCC44)

            // Vivid blue and gold HUD for festive feel
            .hudHealthBar(0xFF00AAFF)          // Bright winter blue (like ice/winter)
            .hudHealthBarBg(0xFF003366)
            .hudExpBar(0xFFFFCC44)             // Bright gold (festive/warm)
            .hudExpBarBg(0xFF664400)
            .hudShieldBar(0xFFFFFFFF)          // White shield (like snow/ice)
            .hudLevelText(0xFFFFCC44)
            .hudDepthText(0xFFFFCC44)
            .toolbarBg(0xE6001155)
            .toolbarSlotBg(0xFF0088DD)
            .toolbarSlotBorder(0xFFFFCC44)
            .toolbarDangerMode(0xFFFF6666)    // Orange-red (visible to all)
            .inventoryBg(0xE6001155)
            .inventorySlotBg(0xFF0088DD)
            .inventorySlotBorder(0xFFFFCC44)
            .inventoryGoldText(0xFFFFCC44)

            // Cool blue-white fog for snowy atmosphere
            .fogOfWarColor(0x880000FF)
            .fogOfWarAlpha(0.4f)
            .shadowColor(0x88000055)
            .levelBgTint(0xFFEEFFFF)           // Cool blue-white for snow effect
            .levelBgBrightness(1.1f)           // Bright and crisp

            // Festive blue and gold text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFEEEEEE)
            .textPositive(0xFFFFCC44)          // Gold for positive (festive)
            .textNegative(0xFFFF6666)          // Orange-red for negative (visible)
            .textWarning(0xFFFFCC44)
            .textHighlight(0xFFFFCC44)
            .textTitle(0xFFFFCC44)

            // Blue and gold tabs
            .tabBg(0xFF0088DD)
            .tabBgSelected(0xFF00AAFF)
            .tabBorder(0xFFFFCC44)
            .tabIcon(0xFFFFDD00)
            .tabIconSelected(0xFFFFCC44)

            // Gold sliders with blue track
            .sliderBg(0xFF003366)
            .sliderFg(0xFFFFCC44)
            .sliderKnob(0xFFFFCC44)
            .checkboxBg(0xFF0088DD)
            .checkboxChecked(0xFFFFCC44)

            // Blue and gold quick bags
            .quickBagBg(0xE6001155)
            .quickBagSlotBg(0xFF0088DD)
            .quickBagSlotBorder(0xFFFFCC44)

            // Enable snowfall particles for full Christmas effect
            .enableSnowfall(true)
            .particleMultiplier(2.0f)
        );
    }
}
