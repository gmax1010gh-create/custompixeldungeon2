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
 * Valentine's Day theme - pink, red, white
 */
public class ValentineTheme extends ThemeConfig {
    public ValentineTheme() {
        super(new ThemeBuilder("valentine", "Valentine's Day")
            .description("Love is in the air! (Auto-applied February 14)")
            .holidayTheme(true)

            // Rose-plum chrome tints (calibrated for hardlight)
            .windowBg(0xFF9E5A78)
            .windowBorder(0xFFFF77BB)
            .windowShadow(0x88330822)
            .windowTitleBg(0xFFAA5580)
            .windowTitleText(0xFFFFDDEE)

            .buttonBg(0xFFB46088)
            .buttonBgPressed(0xFFD478A4)
            .buttonBgDisabled(0xFF6B3850)
            .buttonText(0xFFFFDDEE)
            .buttonTextDisabled(0xFFAA7788)
            .buttonBorder(0xFFFF77BB)
            .styledButtonBg(0xFFB46088)
            .styledButtonIcon(0xFFFFDDEE)

            .hudHealthBar(0xFFFF3377)
            .hudHealthBarBg(0xFF661133)
            .hudExpBar(0xFFFF88CC)
            .hudExpBarBg(0xFF663350)
            .hudShieldBar(0xFFFFDDEE)
            .hudLevelText(0xFFFFDDEE)
            .hudDepthText(0xFFFFDDEE)
            .toolbarBg(0xFF9E5A78)
            .toolbarSlotBg(0xFFB46088)
            .toolbarSlotBorder(0xFFFF77BB)
            .toolbarDangerMode(0xFFFF2266)
            .inventoryBg(0xFF9E5A78)
            .inventorySlotBg(0x99803B5E)
            .inventorySlotBorder(0xFFFF77BB)
            .inventoryGoldText(0xFFFFEE99)

            .fogOfWarColor(0x99200816)
            .fogOfWarAlpha(0.58f)
            .shadowColor(0x88330822)
            .levelBgTint(0xFFFFDDEE)
            .levelBgBrightness(1.05f)

            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFCCDD)
            .textPositive(0xFFFF88CC)
            .textNegative(0xFFFF3366)
            .textWarning(0xFFFFAA66)
            .textHighlight(0xFFFF99CC)
            .textTitle(0xFFFF88BB)

            .tabBg(0xFF944E70)
            .tabBgSelected(0xFFBB6B92)
            .tabBorder(0xFFFF77BB)
            .tabIcon(0xFFEE77AA)
            .tabIconSelected(0xFFFFBBDD)

            .sliderBg(0xFF4A1834)
            .sliderFg(0xFFFF77BB)
            .sliderKnob(0xFFFF99CC)
            .checkboxBg(0xFFB46088)
            .checkboxChecked(0xFFFF99CC)

            .quickBagBg(0xFF9E5A78)
            .quickBagSlotBg(0x99803B5E)
            .quickBagSlotBorder(0xFFFF77BB)

            .enableHearts(true)
            .particleMultiplier(1.5f)
        );
    }
}
