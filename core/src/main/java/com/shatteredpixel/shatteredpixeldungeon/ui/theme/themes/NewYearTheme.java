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

            // Black windows with gold and silver
            .windowBg(0xF0000000)
            .windowBorder(0xFFFFDD00)          // Gold border
            .windowShadow(0x88111111)
            .windowTitleBg(0xFF222222)
            .windowTitleText(0xFFFFDD00)

            // Gold buttons
            .buttonBg(0xFF222222)
            .buttonBgPressed(0xFF333333)
            .buttonBgDisabled(0xFF111111)
            .buttonText(0xFFFFDD00)
            .buttonTextDisabled(0xFF888800)
            .buttonBorder(0xFFFFDD00)
            .styledButtonBg(0xFF222222)
            .styledButtonIcon(0xFFFFDD00)

            // Gold and silver HUD
            .hudHealthBar(0xFFFF0000)
            .hudHealthBarBg(0xFF660000)
            .hudExpBar(0xFFFFDD00)             // Gold exp
            .hudExpBarBg(0xFF665500)
            .hudShieldBar(0xFFCCCCCC)          // Silver shield
            .hudLevelText(0xFFFFDD00)
            .hudDepthText(0xFFFFDD00)
            .toolbarBg(0xF0000000)
            .toolbarSlotBg(0xFF222222)
            .toolbarSlotBorder(0xFFFFDD00)
            .toolbarDangerMode(0xFFFF0000)
            .inventoryBg(0xF0000000)
            .inventorySlotBg(0xFF222222)
            .inventorySlotBorder(0xFFFFDD00)
            .inventoryGoldText(0xFFFFDD00)

            // Festive fog
            .fogOfWarColor(0x88000000)
            .fogOfWarAlpha(0.5f)
            .levelBgTint(0xFFFFFFFF)
            .levelBgBrightness(1.1f)           // Bright and festive

            // Gold text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFCCCCCC)
            .textPositive(0xFFFFDD00)
            .textNegative(0xFFFF0000)
            .textWarning(0xFFFFDD00)
            .textHighlight(0xFFFFDD00)
            .textTitle(0xFFFFDD00)

            // Gold tabs
            .tabBg(0xFF222222)
            .tabBgSelected(0xFF333333)
            .tabBorder(0xFFFFDD00)
            .tabIcon(0xFFCCBB00)
            .tabIconSelected(0xFFFFDD00)

            // Gold sliders
            .sliderBg(0xFF222222)
            .sliderFg(0xFFFFDD00)
            .sliderKnob(0xFFFFDD00)
            .checkboxBg(0xFF222222)
            .checkboxChecked(0xFFFFDD00)

            // Gold quick bags
            .quickBagBg(0xF0000000)
            .quickBagSlotBg(0xFF222222)
            .quickBagSlotBorder(0xFFFFDD00)

            // Enable confetti particles
            .enableConfetti(true)
            .particleMultiplier(2.0f)
        );
    }
}
