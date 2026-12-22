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
 * Diwali theme - saffron, orange, and gold colors
 * Celebrates the Festival of Lights (Hindu festival, global awareness)
 * Colors represent the triumph of light over darkness
 */
public class DiwaliTheme extends ThemeConfig {
    public DiwaliTheme() {
        super(new ThemeBuilder("diwali", "Diwali")
            .description("Light Over Darkness (Auto-applied Oct 15 - Nov 15)")
            .holidayTheme(true)

            // Warm saffron amber & gold chrome tints (calibrated for hardlight)
            .windowBg(0xFFCC9250)
            .windowBorder(0xFFFFDD44)
            .windowShadow(0x88553300)
            .windowTitleBg(0xFFDD9A44)
            .windowTitleText(0xFFFFF0BB)

            .buttonBg(0xFFD89A4E)
            .buttonBgPressed(0xFFF0B262)
            .buttonBgDisabled(0xFF886030)
            .buttonText(0xFFFFF0CC)
            .buttonTextDisabled(0xFFCCAA77)
            .buttonBorder(0xFFFFDD44)
            .styledButtonBg(0xFFD89A4E)
            .styledButtonIcon(0xFFFFF0BB)

            .hudHealthBar(0xFFFF9933)
            .hudHealthBarBg(0xFF663300)
            .hudExpBar(0xFFFFDD44)
            .hudExpBarBg(0xFF885500)
            .hudShieldBar(0xFFFFF0CC)
            .hudLevelText(0xFFFFEE66)
            .hudDepthText(0xFFFFEE66)
            .toolbarBg(0xFFCC9250)
            .toolbarSlotBg(0xFFD89A4E)
            .toolbarSlotBorder(0xFFFFDD44)
            .toolbarDangerMode(0xFFFF6622)
            .inventoryBg(0xFFCC9250)
            .inventorySlotBg(0x99996830)
            .inventorySlotBorder(0xFFFFDD44)
            .inventoryGoldText(0xFFFFEE44)

            .fogOfWarColor(0x99241406)
            .fogOfWarAlpha(0.56f)
            .shadowColor(0x88553300)
            .levelBgTint(0xFFFFEECC)
            .levelBgBrightness(1.08f)

            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFEEDD)
            .textPositive(0xFFFFDD44)
            .textNegative(0xFFFF6633)
            .textWarning(0xFFFFDD44)
            .textHighlight(0xFFFFF0BB)
            .textTitle(0xFFFFDD44)

            .tabBg(0xFFC48844)
            .tabBgSelected(0xFFE4A85C)
            .tabBorder(0xFFFFDD44)
            .tabIcon(0xFFFFEEDD)
            .tabIconSelected(0xFFFFEE55)

            .sliderBg(0xFF5C3612)
            .sliderFg(0xFFFFDD44)
            .sliderKnob(0xFFFFF0BB)
            .checkboxBg(0xFFD89A4E)
            .checkboxChecked(0xFFFFEE55)

            .quickBagBg(0xFFCC9250)
            .quickBagSlotBg(0x99996830)
            .quickBagSlotBorder(0xFFFFDD44)

            .enableSnowfall(false)
            .particleMultiplier(1.6f)
        );
    }
}
