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
 * Retro theme - CRT monitor aesthetic
 */
public class RetroTheme extends ThemeConfig {
    public RetroTheme() {
        super(new ThemeBuilder("retro", "Retro")
            .description("Old-school CRT monitor look")
            .holidayTheme(false)

            // Green monochrome CRT phosphor tint (calibrated for NinePatch hardlight)
            .windowBg(0xFF559966)
            .windowBorder(0xFF44FF66)
            .windowTitleBg(0xFF448855)
            .windowTitleText(0xFF66FF77)

            .buttonBg(0xFF5AA86B)
            .buttonBgPressed(0xFF77CC88)
            .buttonText(0xFF66FF77)
            .buttonBorder(0xFF44FF66)

            .hudHealthBar(0xFF44FF66)
            .hudHealthBarBg(0xFF114422)
            .hudExpBar(0xFF66FF99)
            .hudExpBarBg(0xFF114422)
            .hudLevelText(0xFF88FF99)
            .toolbarBg(0xFF559966)
            .toolbarSlotBg(0xFF5AA86B)
            .toolbarSlotBorder(0xFF44FF66)
            .inventoryBg(0xFF559966)
            .inventorySlotBg(0x99337744)
            .inventoryGoldText(0xFFAAFF77)

            .fogOfWarColor(0x99041808)
            .fogOfWarAlpha(0.62f)

            .textPrimary(0xFF88FF99)
            .textSecondary(0xFF55BB66)
            .textPositive(0xFF44FF66)
            .textNegative(0xFF88CC66)
            .textWarning(0xFFBBFF66)
            .textHighlight(0xFFAAFF88)
            .textTitle(0xFF66FF77)

            .tabBg(0xFF4A8C5B)
            .tabBgSelected(0xFF66B87A)
            .tabBorder(0xFF44FF66)
            .sliderBg(0xFF14331C)
            .sliderKnob(0xFF66FF77)
            .quickBagBg(0xFF4A8C5B)

            // Green level backgrounds
            .levelBgTint(0xFF88CC99)

            // Slight brightness reduction for CRT effect
            .uiBrightness(0.95f)
        );
    }
}
