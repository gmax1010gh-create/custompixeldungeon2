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

            // Pink windows
            .windowBg(0xE6220011)
            .windowBorder(0xFFFF66AA)          // Bright pink
            .windowShadow(0x88330022)
            .windowTitleBg(0xFF661144)         // Deep pink
            .windowTitleText(0xFFFFCCDD)

            // Pink buttons
            .buttonBg(0xFF661144)
            .buttonBgPressed(0xFF882266)
            .buttonBgDisabled(0xFF330022)
            .buttonText(0xFFFFCCDD)
            .buttonTextDisabled(0xFF996677)
            .buttonBorder(0xFFFF66AA)
            .styledButtonBg(0xFF661144)
            .styledButtonIcon(0xFFFFCCDD)

            // Red and pink HUD
            .hudHealthBar(0xFFFF0066)          // Hot pink health
            .hudHealthBarBg(0xFF660033)
            .hudExpBar(0xFFFF66AA)             // Pink exp
            .hudExpBarBg(0xFF663344)
            .hudShieldBar(0xFFFFCCDD)          // Light pink shield
            .hudLevelText(0xFFFFCCDD)
            .hudDepthText(0xFFFFCCDD)
            .toolbarBg(0xE6220011)
            .toolbarSlotBg(0xFF661144)
            .toolbarSlotBorder(0xFFFF66AA)
            .toolbarDangerMode(0xFFFF0066)
            .inventoryBg(0xE6220011)
            .inventorySlotBg(0xFF661144)
            .inventorySlotBorder(0xFFFF66AA)
            .inventoryGoldText(0xFFFFDD88)

            // Rosy fog
            .fogOfWarColor(0x88220011)
            .fogOfWarAlpha(0.5f)
            .shadowColor(0x88330022)
            .levelBgTint(0xFFFFDDEE)           // Warm pink tint
            .levelBgBrightness(1.05f)

            // Pink text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFCCDD)
            .textPositive(0xFFFF66AA)
            .textNegative(0xFFFF0066)
            .textWarning(0xFFFF88AA)
            .textHighlight(0xFFFF66AA)
            .textTitle(0xFFFF66AA)

            // Pink tabs
            .tabBg(0xFF661144)
            .tabBgSelected(0xFF882266)
            .tabBorder(0xFFFF66AA)
            .tabIcon(0xFFDD5599)
            .tabIconSelected(0xFFFF66AA)

            // Pink sliders
            .sliderBg(0xFF661144)
            .sliderFg(0xFFFF66AA)
            .sliderKnob(0xFFFF66AA)
            .checkboxBg(0xFF661144)
            .checkboxChecked(0xFFFF66AA)

            // Pink quick bags
            .quickBagBg(0xE6220011)
            .quickBagSlotBg(0xFF661144)
            .quickBagSlotBorder(0xFFFF66AA)

            // Enable heart particles
            .enableHearts(true)
            .particleMultiplier(1.5f)
        );
    }
}
