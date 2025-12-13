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

            // Vibrant orange and deep purple windows for spooky feel
            .windowBg(0xE6110000)              // Deep red-black
            .windowBorder(0xFFFF6600)          // Bright pumpkin orange
            .windowShadow(0x88440000)          // Dark red shadow
            .windowTitleBg(0xFF440011)         // Deep purple-black
            .windowTitleText(0xFFFF6600)       // Bright orange

            // Orange buttons with purple accents
            .buttonBg(0xFF550022)              // Dark purple buttons
            .buttonBgPressed(0xFF770033)
            .buttonBgDisabled(0xFF330011)
            .buttonText(0xFFFF6600)
            .buttonTextDisabled(0xFFBB4400)
            .buttonBorder(0xFFFF6600)
            .styledButtonBg(0xFF550022)
            .styledButtonIcon(0xFFFF6600)

            // Vivid orange and purple HUD for spooky vibe
            .hudHealthBar(0xFFFF3300)          // Bright blood red
            .hudHealthBarBg(0xFF660000)
            .hudExpBar(0xFFCC44FF)             // Bright purple
            .hudExpBarBg(0xFF440088)
            .hudShieldBar(0xFFFF6600)          // Bright orange shield
            .hudLevelText(0xFFFF6600)
            .hudDepthText(0xFFFF6600)
            .toolbarBg(0xE6110000)
            .toolbarSlotBg(0xFF550022)
            .toolbarSlotBorder(0xFFFF6600)
            .toolbarDangerMode(0xFFFF3300)
            .inventoryBg(0xE6110000)
            .inventorySlotBg(0xFF550022)
            .inventorySlotBorder(0xFFFF6600)
            .inventoryGoldText(0xFFFFAA00)

            // Purple-tinted fog for eerie spooky atmosphere
            .fogOfWarColor(0x88220055)
            .fogOfWarAlpha(0.7f)
            .shadowColor(0x88440000)
            .levelBgTint(0xFFFFAA77)           // Warm spooky orange
            .levelBgBrightness(0.85f)          // Darker for spooky feel

            // Orange and purple text
            .textPrimary(0xFFFFDDCC)
            .textSecondary(0xFFDD9966)
            .textPositive(0xFFFF6600)
            .textNegative(0xFFFF3300)
            .textWarning(0xFFFF6600)
            .textHighlight(0xFFFF9933)
            .textTitle(0xFFFF6600)

            // Purple and orange tabs
            .tabBg(0xFF550022)
            .tabBgSelected(0xFF770033)
            .tabBorder(0xFFFF6600)
            .tabIcon(0xFFDD6600)
            .tabIconSelected(0xFFFF6600)

            // Orange sliders with purple track
            .sliderBg(0xFF440011)
            .sliderFg(0xFFFF6600)
            .sliderKnob(0xFFFF6600)
            .checkboxBg(0xFF550022)
            .checkboxChecked(0xFFFF6600)

            // Purple and orange quick bags
            .quickBagBg(0xE6110000)
            .quickBagSlotBg(0xFF550022)
            .quickBagSlotBorder(0xFFFF6600)

            // Enable firefly particles for full spooky Halloween effect
            .enableFireflies(true)
            .particleMultiplier(1.8f)
        );
    }
}
