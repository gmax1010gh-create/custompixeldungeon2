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

            // Warm crimson windows & pine green buttons (calibrated for NinePatch hardlight)
            .windowBg(0xFFAA5C5C)
            .windowBorder(0xFFFFDD44)
            .windowShadow(0x88330000)
            .windowTitleBg(0xFF4E8C58)
            .windowTitleText(0xFFFFEE55)

            .buttonBg(0xFF559960)
            .buttonBgPressed(0xFF6BB876)
            .buttonBgDisabled(0xFF3A6642)
            .buttonText(0xFFFFEE66)
            .buttonTextDisabled(0xFFBBAA55)
            .buttonBorder(0xFFFFDD44)
            .styledButtonBg(0xFF559960)
            .styledButtonIcon(0xFFFFEE55)

            // Festive HUD
            .hudHealthBar(0xFFFF3333)
            .hudHealthBarBg(0xFF661111)
            .hudExpBar(0xFF55EE77)
            .hudExpBarBg(0xFF115522)
            .hudShieldBar(0xFFFFEE55)
            .hudLevelText(0xFFFFEE55)
            .hudDepthText(0xFFFFEE55)
            .toolbarBg(0xFFAA5C5C)
            .toolbarSlotBg(0xFF559960)
            .toolbarSlotBorder(0xFFFFDD44)
            .toolbarDangerMode(0xFFFF3333)
            .inventoryBg(0xFFAA5C5C)
            .inventorySlotBg(0x993D7A48)
            .inventorySlotBorder(0xFFFFDD44)
            .inventoryGoldText(0xFFFFEE44)

            // Cool snowy midnight fog
            .fogOfWarColor(0x990B1628)
            .fogOfWarAlpha(0.58f)
            .shadowColor(0x88220808)
            .levelBgTint(0xFFEEFFFF)
            .levelBgBrightness(1.08f)

            // Festive gold & crisp white text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFEEEEEE)
            .textPositive(0xFF66FF88)
            .textNegative(0xFFFF5555)
            .textWarning(0xFFFFEE44)
            .textHighlight(0xFFFFEE44)
            .textTitle(0xFFFFEE44)

            // Green and gold tabs
            .tabBg(0xFF4E8C58)
            .tabBgSelected(0xFF68B074)
            .tabBorder(0xFFFFDD44)
            .tabIcon(0xFFDDDD44)
            .tabIconSelected(0xFFFFEE55)

            // Gold sliders with pine track
            .sliderBg(0xFF1D4424)
            .sliderFg(0xFFFFDD44)
            .sliderKnob(0xFFFFEE55)
            .checkboxBg(0xFF559960)
            .checkboxChecked(0xFFFFEE55)

            // Festive quick bags
            .quickBagBg(0xFFAA5C5C)
            .quickBagSlotBg(0x993D7A48)
            .quickBagSlotBorder(0xFFFFDD44)

            .enableSnowfall(true)
            .particleMultiplier(1.5f)
        );
    }
}
