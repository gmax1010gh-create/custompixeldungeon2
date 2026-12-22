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
 * New Year's theme - gold, silver, black
 */
public class NewYearTheme extends ThemeConfig {
    public NewYearTheme() {
        super(new ThemeBuilder("newyear", "New Year")
            .description("Celebrate the new year! (Auto-applied Dec 31 - Jan 2)")
            .holidayTheme(true)

            // Midnight indigo & champagne gold chrome tints (calibrated for hardlight)
            .windowBg(0xFF6B6E84)
            .windowBorder(0xFFFFDD44)
            .windowShadow(0x88111122)
            .windowTitleBg(0xFF7D7860)
            .windowTitleText(0xFFFFEE55)

            .buttonBg(0xFF7E7A64)
            .buttonBgPressed(0xFF9C967A)
            .buttonBgDisabled(0xFF4C4A40)
            .buttonText(0xFFFFEE66)
            .buttonTextDisabled(0xFF999066)
            .buttonBorder(0xFFFFDD44)
            .styledButtonBg(0xFF7E7A64)
            .styledButtonIcon(0xFFFFEE55)

            .hudHealthBar(0xFFFF4444)
            .hudHealthBarBg(0xFF661111)
            .hudExpBar(0xFFFFDD44)
            .hudExpBarBg(0xFF665511)
            .hudShieldBar(0xFFDDE4EE)
            .hudLevelText(0xFFFFEE55)
            .hudDepthText(0xFFFFEE55)
            .toolbarBg(0xFF6B6E84)
            .toolbarSlotBg(0xFF7E7A64)
            .toolbarSlotBorder(0xFFFFDD44)
            .toolbarDangerMode(0xFFFF3333)
            .inventoryBg(0xFF6B6E84)
            .inventorySlotBg(0x996B6855)
            .inventorySlotBorder(0xFFFFDD44)
            .inventoryGoldText(0xFFFFEE44)

            .fogOfWarColor(0x990A0B18)
            .fogOfWarAlpha(0.60f)
            .levelBgTint(0xFFFFFFFF)
            .levelBgBrightness(1.08f)

            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFDDDDE6)
            .textPositive(0xFFFFEE55)
            .textNegative(0xFFFF4444)
            .textWarning(0xFFFFDD44)
            .textHighlight(0xFFFFEE55)
            .textTitle(0xFFFFDD44)

            .tabBg(0xFF6B6E84)
            .tabBgSelected(0xFF8C8870)
            .tabBorder(0xFFFFDD44)
            .tabIcon(0xFFDDCC44)
            .tabIconSelected(0xFFFFEE55)

            .sliderBg(0xFF282838)
            .sliderFg(0xFFFFDD44)
            .sliderKnob(0xFFFFEE55)
            .checkboxBg(0xFF7E7A64)
            .checkboxChecked(0xFFFFEE55)

            .quickBagBg(0xFF6B6E84)
            .quickBagSlotBg(0x996B6855)
            .quickBagSlotBorder(0xFFFFDD44)

            .enableConfetti(true)
            .particleMultiplier(1.6f)
        );
    }
}
