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
 * High contrast theme - for accessibility
 */
public class HighContrastTheme extends ThemeConfig {
    public HighContrastTheme() {
        super(new ThemeBuilder("high_contrast", "High Contrast")
            .description("Maximum visibility for accessibility")
            .holidayTheme(false)

            // Crisp dark charcoal chrome with vivid high-contrast accents (legible NinePatch borders)
            .windowBg(0xFF585858)
            .windowBorder(0xFFFFFFFF)
            .windowShadow(0x88000000)
            .windowTitleBg(0xFF484848)
            .windowTitleText(0xFFFFFF00)

            // High contrast buttons
            .buttonBg(0xFF666666)
            .buttonBgPressed(0xFF999999)
            .buttonText(0xFFFFFFFF)
            .buttonBorder(0xFFFFFFFF)

            // Bright, saturated HUD
            .hudHealthBar(0xFFFF2222)
            .hudHealthBarBg(0xFF440000)
            .hudExpBar(0xFF00FFFF)
            .hudExpBarBg(0xFF004444)
            .hudLevelText(0xFFFFFF00)
            .toolbarBg(0xFF585858)
            .toolbarSlotBg(0xFF6E6E6E)
            .toolbarSlotBorder(0xFFFFFFFF)
            .inventoryBg(0xFF585858)
            .inventorySlotBg(0x99707070)
            .inventoryGoldText(0xFFFFFF00)

            // High-contrast dark fog
            .fogOfWarColor(0xAA000000)
            .fogOfWarAlpha(0.67f)

            // Pure white & vivid accent text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFEEEEEE)
            .textPositive(0xFF00FF00)
            .textNegative(0xFFFF3333)
            .textWarning(0xFFFFFF00)
            .textHighlight(0xFFFFFF00)
            .textTitle(0xFFFFFF00)

            // High contrast tabs, sliders & quick bag
            .tabBg(0xFF585858)
            .tabBgSelected(0xFF888888)
            .tabBorder(0xFFFFFFFF)
            .sliderBg(0xFF181818)
            .sliderKnob(0xFFFFFF00)
            .quickBagBg(0xFF585858)

            // Increase saturation
            .uiSaturation(1.3f)
        );
    }
}
