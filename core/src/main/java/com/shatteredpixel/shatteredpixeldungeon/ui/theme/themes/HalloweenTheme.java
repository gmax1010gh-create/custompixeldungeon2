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
 * Enhanced Halloween theme - spooky orange and purple
 * Features firefly particles and eerie purple fog
 */
public class HalloweenTheme extends ThemeConfig {
    public HalloweenTheme() {
        super(new ThemeBuilder("halloween", "Halloween")
            .description("Spooky season! (Auto-applied Oct 24-31)")
            .holidayTheme(true)

            // Rich twilight purple & pumpkin orange tints (calibrated for NinePatch hardlight)
            .windowBg(0xFF7D5588)              // Twilight purple chrome
            .windowBorder(0xFFFF7722)          // Bright pumpkin orange
            .windowShadow(0x88330022)
            .windowTitleBg(0xFF6A4078)
            .windowTitleText(0xFFFF8833)

            // Spooky plum & orange buttons
            .buttonBg(0xFF8C5A96)
            .buttonBgPressed(0xFFA870B5)
            .buttonBgDisabled(0xFF55385C)
            .buttonText(0xFFFFAA55)
            .buttonTextDisabled(0xFFAA6633)
            .buttonBorder(0xFFFF7722)
            .styledButtonBg(0xFF8C5A96)
            .styledButtonIcon(0xFFFF8833)

            // Vivid orange and purple HUD
            .hudHealthBar(0xFFFF4422)
            .hudHealthBarBg(0xFF661100)
            .hudExpBar(0xFFCC66FF)
            .hudExpBarBg(0xFF441166)
            .hudShieldBar(0xFFFF8833)
            .hudLevelText(0xFFFF9944)
            .hudDepthText(0xFFFF9944)
            .toolbarBg(0xFF7D5588)
            .toolbarSlotBg(0xFF8C5A96)
            .toolbarSlotBorder(0xFFFF7722)
            .toolbarDangerMode(0xFFFF3300)
            .inventoryBg(0xFF7D5588)
            .inventorySlotBg(0x996B3D78)
            .inventorySlotBorder(0xFFFF7722)
            .inventoryGoldText(0xFFFFAA33)

            // Eerie dark purple fog
            .fogOfWarColor(0xAA160A24)
            .fogOfWarAlpha(0.68f)
            .shadowColor(0x88220033)
            .levelBgTint(0xFFFFCCAA)
            .levelBgBrightness(0.90f)

            // Orange and warm cream text
            .textPrimary(0xFFFFEEDD)
            .textSecondary(0xFFDDAA88)
            .textPositive(0xFFFF9933)
            .textNegative(0xFFFF4422)
            .textWarning(0xFFFF7722)
            .textHighlight(0xFFFFAA44)
            .textTitle(0xFFFF8822)

            // Purple and orange tabs
            .tabBg(0xFF70487A)
            .tabBgSelected(0xFF9464A0)
            .tabBorder(0xFFFF7722)
            .tabIcon(0xFFDD7722)
            .tabIconSelected(0xFFFF9933)

            // Orange sliders with purple track
            .sliderBg(0xFF331844)
            .sliderFg(0xFFFF7722)
            .sliderKnob(0xFFFF8833)
            .checkboxBg(0xFF8C5A96)
            .checkboxChecked(0xFFFF8833)

            // Purple and orange quick bags
            .quickBagBg(0xFF7D5588)
            .quickBagSlotBg(0x996B3D78)
            .quickBagSlotBorder(0xFFFF7722)

            .enableFireflies(true)
            .particleMultiplier(1.5f)
        );
    }
}
