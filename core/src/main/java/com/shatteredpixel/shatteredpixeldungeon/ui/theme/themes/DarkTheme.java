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

            // Darker windows
            .windowBg(0xF0000000)
            .windowBorder(0xFF8888AA)
            .windowTitleBg(0xFF2A2D34)
            .windowTitleText(0xFFAAAAAA)

            // Darker buttons
            .buttonBg(0xFF2A2D34)
            .buttonBgPressed(0xFF3A3D44)
            .buttonText(0xFFAAAAAA)

            // Dimmed HUD
            .hudHealthBar(0xFF990000)
            .hudExpBar(0xFF009900)
            .toolbarBg(0xF0000000)
            .toolbarSlotBg(0xFF2A2D34)

            // Cooler text colors
            .textPrimary(0xFFDDDDDD)
            .textTitle(0xFFAAAAAA)

            // Darker tabs
            .tabBg(0xFF2A2D34)
            .tabBgSelected(0xFF3A3D44)

            // Reduce overall brightness
            .uiBrightness(0.85f)
        );
    }
}
