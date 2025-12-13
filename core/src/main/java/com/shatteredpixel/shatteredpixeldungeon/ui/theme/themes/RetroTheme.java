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

            // Green monochrome tint
            .windowBg(0xE6001100)
            .windowBorder(0xFF00FF00)
            .windowTitleBg(0xFF003300)
            .windowTitleText(0xFF00FF00)

            .buttonBg(0xFF003300)
            .buttonBgPressed(0xFF005500)
            .buttonText(0xFF00FF00)
            .buttonBorder(0xFF00FF00)

            .hudHealthBar(0xFF00FF00)
            .hudHealthBarBg(0xFF003300)
            .hudExpBar(0xFF00FF00)
            .hudExpBarBg(0xFF003300)
            .toolbarBg(0xE6001100)
            .toolbarSlotBg(0xFF003300)
            .toolbarSlotBorder(0xFF00FF00)

            .textPrimary(0xFF00FF00)
            .textSecondary(0xFF00AA00)
            .textPositive(0xFF00FF00)
            .textNegative(0xFF00AA00)
            .textWarning(0xFF00FF00)

            .tabBg(0xFF003300)
            .tabBgSelected(0xFF005500)
            .tabBorder(0xFF00FF00)

            // Green level backgrounds
            .levelBgTint(0xFF004400)

            // Slight brightness reduction for CRT effect
            .uiBrightness(0.95f)
        );
    }
}
