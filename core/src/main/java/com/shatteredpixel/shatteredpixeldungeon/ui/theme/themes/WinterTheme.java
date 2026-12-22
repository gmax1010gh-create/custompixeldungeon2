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
 * Winter theme - cool blues and whites
 * Features snowfall effect
 */
public class WinterTheme extends ThemeConfig {
    public WinterTheme() {
        super(new ThemeBuilder("winter", "Winter")
                .description("Chilly atmosphere with falling snow. (Auto-applied Dec-Feb)")
                .holidayTheme(true)

                // Frosty glacier-blue chrome tints (calibrated for hardlight)
                .windowBg(0xFF6282A4)
                .windowBorder(0xFF99DDFF)
                .windowShadow(0x66081830)
                .windowTitleBg(0xFF567EA8)
                .windowTitleText(0xFFEEF8FF)

                .buttonBg(0xFF6B94BA)
                .buttonBgPressed(0xFF88B4DC)
                .buttonBgDisabled(0xFF3E5874)
                .buttonText(0xFFCCF0FF)
                .buttonTextDisabled(0xFF6688AA)
                .buttonBorder(0xFF99DDFF)
                .styledButtonBg(0xFF6B94BA)
                .styledButtonIcon(0xFFCCF0FF)

                .hudHealthBar(0xFFFF5555)
                .hudHealthBarBg(0xFF661818)
                .hudExpBar(0xFF66FFFF)
                .hudExpBarBg(0xFF184C5C)
                .hudShieldBar(0xFFFFFFFF)
                .hudLevelText(0xFFAADDFF)
                .hudDepthText(0xFFAADDFF)
                .toolbarBg(0xFF6282A4)
                .toolbarSlotBg(0xFF6B94BA)
                .toolbarSlotBorder(0xFF99DDFF)
                .toolbarDangerMode(0xFFFF4444)
                .inventoryBg(0xFF6282A4)
                .inventorySlotBg(0x99486E92)
                .inventorySlotBorder(0xFF99DDFF)
                .inventoryGoldText(0xFFFFFF99)

                .fogOfWarColor(0x990A182B)
                .fogOfWarAlpha(0.58f)
                .shadowColor(0x66081830)
                .levelBgTint(0xFFEEFFFF)
                .levelBgBrightness(1.08f)

                .textPrimary(0xFFFFFFFF)
                .textSecondary(0xFFBBDDFF)
                .textPositive(0xFF66FFFF)
                .textNegative(0xFFFF5555)
                .textWarning(0xFFFFDD66)
                .textHighlight(0xFF99DDFF)
                .textTitle(0xFFCCEEFF)

                .tabBg(0xFF587A9C)
                .tabBgSelected(0xFF76A0C8)
                .tabBorder(0xFF99DDFF)
                .tabIcon(0xFF99BBEE)
                .tabIconSelected(0xFFFFFFFF)

                .sliderBg(0xFF1E3650)
                .sliderFg(0xFF99DDFF)
                .sliderKnob(0xFFEEF8FF)
                .checkboxBg(0xFF6B94BA)
                .checkboxChecked(0xFF99DDFF)

                .quickBagBg(0xFF6282A4)
                .quickBagSlotBg(0x99486E92)
                .quickBagSlotBorder(0xFF99DDFF)

                .enableSnowfall(true)
        );
    }
}
