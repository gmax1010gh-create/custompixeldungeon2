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
 * Dark theme - reduced brightness, cooler colors
 */
public class DarkTheme extends ThemeConfig {
    public DarkTheme() {
        super(new ThemeBuilder("dark", "Dark Mode")
            .description("Easier on the eyes in low light")
            .holidayTheme(false)

            // Deep cool slate chrome tints (calibrated for multiplicative NinePatch hardlight)
            .windowBg(0xFF687082)
            .windowBorder(0xFF99AACC)
            .windowTitleBg(0xFF555D6E)
            .windowTitleText(0xFFCCD4E6)

            // Cool dark slate buttons
            .buttonBg(0xFF70788A)
            .buttonBgPressed(0xFF8890A4)
            .buttonBgDisabled(0xFF4A505C)
            .buttonText(0xFFDDE4F0)

            // Dimmed cool HUD
            .hudHealthBar(0xFFCC3344)
            .hudExpBar(0xFF55BBCC)
            .hudLevelText(0xFFCCD4E6)
            .toolbarBg(0xFF687082)
            .toolbarSlotBg(0xFF70788A)
            .inventoryBg(0xFF687082)
            .inventorySlotBg(0x99586278)
            .inventoryGoldText(0xFFEEDD77)

            // Cool twilight fog
            .fogOfWarColor(0x99060810)
            .fogOfWarAlpha(0.62f)

            // Cooler text colors
            .textPrimary(0xFFDDDDDD)
            .textPositive(0xFF66DD88)
            .textTitle(0xFFB8C4DC)

            // Darker tabs & quick bag
            .tabBg(0xFF60687A)
            .tabBgSelected(0xFF7E889E)
            .sliderBg(0xFF282D38)
            .sliderKnob(0xFFB8C4DC)
            .quickBagBg(0xFF60687A)

            // Reduce overall brightness
            .uiBrightness(0.85f)
        );
    }
}
