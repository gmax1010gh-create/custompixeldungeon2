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

                // Cool Blue Windows
                .windowBg(0xE6001122) // Dark blue bg
                .windowBorder(0xFF88CCFF) // Light Blue
                .windowShadow(0x66000022)
                .windowTitleBg(0xFF003355)
                .windowTitleText(0xFFFFFFFF) // White

                // Blue Buttons
                .buttonBg(0xFF003355)
                .buttonBgPressed(0xFF004477)
                .buttonBgDisabled(0xFF001122)
                .buttonText(0xFF88CCFF)
                .buttonTextDisabled(0xFF446688)
                .buttonBorder(0xFF88CCFF)
                .styledButtonBg(0xFF003355)
                .styledButtonIcon(0xFF88CCFF)

                // Cool HUD
                .hudHealthBar(0xFFFF4444) // Red (contrast)
                .hudHealthBarBg(0xFF660000)
                .hudExpBar(0xFF44FFFF) // Cyan
                .hudExpBarBg(0xFF004444)
                .hudShieldBar(0xFFFFFFFF) // White
                .hudLevelText(0xFF88CCFF)
                .hudDepthText(0xFF88CCFF)
                .toolbarBg(0xE6001122)
                .toolbarSlotBg(0xFF003355)
                .toolbarSlotBorder(0xFF88CCFF)
                .toolbarDangerMode(0xFFFF4444)
                .inventoryBg(0xE6001122)
                .inventorySlotBg(0xFF003355)
                .inventorySlotBorder(0xFF88CCFF)
                .inventoryGoldText(0xFFFFFF88) // Pale Yellow

                // World rendering
                .fogOfWarColor(0x88001133) // Dark blue tint
                .fogOfWarAlpha(0.5f)
                .shadowColor(0x66000022)
                .levelBgTint(0xFFEEFFFF) // Cool blue tint
                .levelBgBrightness(1.1f) // Brighter (snow reflection)

                // Text colors
                .textPrimary(0xFFFFFFFF)
                .textSecondary(0xFFAACCEE)
                .textPositive(0xFF44FFFF)
                .textNegative(0xFFFF4444)
                .textWarning(0xFFFFCC00)
                .textHighlight(0xFF88CCFF)
                .textTitle(0xFFFFFFFF)

                // Tabs
                .tabBg(0xFF003355)
                .tabBgSelected(0xFF004477)
                .tabBorder(0xFF88CCFF)
                .tabIcon(0xFF88AADD)
                .tabIconSelected(0xFFFFFFFF)

                // Sliders
                .sliderBg(0xFF003355)
                .sliderFg(0xFF88CCFF)
                .sliderKnob(0xFFFFFFFF)
                .checkboxBg(0xFF003355)
                .checkboxChecked(0xFF88CCFF)

                // Quick bag
                .quickBagBg(0xE6001122)
                .quickBagSlotBg(0xFF003355)
                .quickBagSlotBorder(0xFF88CCFF)

                // Effects
                .enableSnowfall(true) // Let it snow!
        );
    }
}
