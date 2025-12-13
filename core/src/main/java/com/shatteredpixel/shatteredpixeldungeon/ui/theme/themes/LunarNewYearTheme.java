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
 * Lunar New Year theme - red, gold, and traditional festive colors
 * Celebrates the lunar calendar new year (East Asian, globally observed)
 * Colors represent luck (red), prosperity (gold), and tradition
 */
public class LunarNewYearTheme extends ThemeConfig {
    public LunarNewYearTheme() {
        super(new ThemeBuilder("lunaryear", "Lunar New Year")
            .description("恭喜發財 (Auto-applied Jan 21 - Feb 20)")
            .holidayTheme(true)

            // Deep red and gold windows for traditional prosperity symbolism
            .windowBg(0xE6AA0000)              // Deep lucky red background
            .windowBorder(0xFFFFDD00)          // Bright gold border for prosperity
            .windowShadow(0x88550000)          // Deep red shadow
            .windowTitleBg(0xFFCC0000)         // Bright crimson title bar
            .windowTitleText(0xFFFFDD00)       // Gold text on red

            // Red and gold buttons for festive feel
            .buttonBg(0xFFDD0000)              // Bright red buttons
            .buttonBgPressed(0xFFFF0000)
            .buttonBgDisabled(0xFF880000)
            .buttonText(0xFFFFDD00)
            .buttonTextDisabled(0xFFEEDD00)
            .buttonBorder(0xFFFFDD00)
            .styledButtonBg(0xFFDD0000)
            .styledButtonIcon(0xFFFFDD00)

            // Red and gold HUD for traditional celebration atmosphere
            .hudHealthBar(0xFFFF0000)          // Bright red for life energy
            .hudHealthBarBg(0xFF660000)
            .hudExpBar(0xFFFFDD00)             // Gold for prosperity/advancement
            .hudExpBarBg(0xFF885500)
            .hudShieldBar(0xFFFFEEDD)          // Light gold for protection
            .hudLevelText(0xFFFFDD00)
            .hudDepthText(0xFFFFDD00)
            .toolbarBg(0xE6AA0000)
            .toolbarSlotBg(0xFFDD0000)
            .toolbarSlotBorder(0xFFFFDD00)
            .toolbarDangerMode(0xFFFF0000)
            .inventoryBg(0xE6AA0000)
            .inventorySlotBg(0xFFDD0000)
            .inventorySlotBorder(0xFFFFDD00)
            .inventoryGoldText(0xFFFFDD00)

            // Warm reddish-gold fog for festive, warm atmosphere
            .fogOfWarColor(0x88DD8800)
            .fogOfWarAlpha(0.35f)
            .shadowColor(0x88550000)
            .levelBgTint(0xFFFFEEDD)           // Warm gold-tinted background
            .levelBgBrightness(1.05f)

            // Gold and red text for celebration atmosphere
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFEEDD)
            .textPositive(0xFFFFDD00)
            .textNegative(0xFFFF0000)
            .textWarning(0xFFFFDD00)
            .textHighlight(0xFFFFDD00)
            .textTitle(0xFFFFDD00)

            // Red and gold tabs
            .tabBg(0xFFDD0000)
            .tabBgSelected(0xFFFF0000)
            .tabBorder(0xFFFFDD00)
            .tabIcon(0xFFFFDD00)
            .tabIconSelected(0xFFFFFFDD)

            // Gold sliders with red track
            .sliderBg(0xFF880000)
            .sliderFg(0xFFFFDD00)
            .sliderKnob(0xFFFFDD00)
            .checkboxBg(0xFFDD0000)
            .checkboxChecked(0xFFFFDD00)

            // Red and gold quick bags
            .quickBagBg(0xE6AA0000)
            .quickBagSlotBg(0xFFDD0000)
            .quickBagSlotBorder(0xFFFFDD00)

            // Festive particle effects
            .enableSnowfall(false)  // Lunar New Year typically not snowy
            .particleMultiplier(1.5f)  // Slightly enhanced particles for fireworks effect
        );
    }
}
