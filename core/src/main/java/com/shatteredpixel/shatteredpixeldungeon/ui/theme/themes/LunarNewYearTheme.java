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

            // Lucky crimson & gold chrome tints (calibrated for hardlight)
            .windowBg(0xFFBB5852)
            .windowBorder(0xFFFFDD33)
            .windowShadow(0x88440808)
            .windowTitleBg(0xFFCC5544)
            .windowTitleText(0xFFFFEE55)

            .buttonBg(0xFFCC5A4E)
            .buttonBgPressed(0xFFE67060)
            .buttonBgDisabled(0xFF7A3530)
            .buttonText(0xFFFFEE55)
            .buttonTextDisabled(0xFFCCAA44)
            .buttonBorder(0xFFFFDD33)
            .styledButtonBg(0xFFCC5A4E)
            .styledButtonIcon(0xFFFFEE55)

            .hudHealthBar(0xFFFF3333)
            .hudHealthBarBg(0xFF661111)
            .hudExpBar(0xFFFFDD33)
            .hudExpBarBg(0xFF775511)
            .hudShieldBar(0xFFFFEEDD)
            .hudLevelText(0xFFFFEE55)
            .hudDepthText(0xFFFFEE55)
            .toolbarBg(0xFFBB5852)
            .toolbarSlotBg(0xFFCC5A4E)
            .toolbarSlotBorder(0xFFFFDD33)
            .toolbarDangerMode(0xFFFF2222)
            .inventoryBg(0xFFBB5852)
            .inventorySlotBg(0x99993B32)
            .inventorySlotBorder(0xFFFFDD33)
            .inventoryGoldText(0xFFFFEE44)

            .fogOfWarColor(0x99240C08)
            .fogOfWarAlpha(0.58f)
            .shadowColor(0x88440808)
            .levelBgTint(0xFFFFEEDD)
            .levelBgBrightness(1.05f)

            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFEEDD)
            .textPositive(0xFFFFEE44)
            .textNegative(0xFFFF5544)
            .textWarning(0xFFFFDD33)
            .textHighlight(0xFFFFEE55)
            .textTitle(0xFFFFDD33)

            .tabBg(0xFFB54E46)
            .tabBgSelected(0xFFD6685C)
            .tabBorder(0xFFFFDD33)
            .tabIcon(0xFFFFDD33)
            .tabIconSelected(0xFFFFFFAA)

            .sliderBg(0xFF551A16)
            .sliderFg(0xFFFFDD33)
            .sliderKnob(0xFFFFEE55)
            .checkboxBg(0xFFCC5A4E)
            .checkboxChecked(0xFFFFEE55)

            .quickBagBg(0xFFBB5852)
            .quickBagSlotBg(0x99993B32)
            .quickBagSlotBorder(0xFFFFDD33)

            .enableSnowfall(false)
            .particleMultiplier(1.5f)
        );
    }
}
