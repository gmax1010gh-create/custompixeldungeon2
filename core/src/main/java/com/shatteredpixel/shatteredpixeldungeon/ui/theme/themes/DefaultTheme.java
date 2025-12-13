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
 * Default Shattered Pixel Dungeon theme - no tinting, just asset colors
 * All colors set to white (0xFFFFFFFF) so hardlight() calls don't tint assets
 * This shows the game with assets in their original unmodified colors
 */
public class DefaultTheme extends ThemeConfig {
    public DefaultTheme() {
        super(new ThemeBuilder("default", "Default")
                .description("Original game appearance - assets shown without tinting")
                .holidayTheme(false)
                // All colors set to WHITE (0xFFFFFFFF) = no tinting
                // When hardlight(0xFFFFFFFF) is applied, assets show in original color
                .windowBg(0xFFFFFFFF)
                .windowBorder(0xFFFFFFFF)
                .windowShadow(0xFFFFFFFF)
                .windowTitleBg(0xFFFFFFFF)
                .windowTitleText(0xFFFFFFFF)
                .buttonBg(0xFFFFFFFF)
                .buttonBgPressed(0xFFFFFFFF)
                .buttonBgDisabled(0xFFFFFFFF)
                .buttonText(0xFFFFFFFF)
                .buttonTextDisabled(0xFFFFFFFF)
                .buttonBorder(0xFFFFFFFF)
                .styledButtonBg(0xFFFFFFFF)
                .styledButtonIcon(0xFFFFFFFF)
                .hudHealthBar(0xFFFFFFFF)
                .hudHealthBarBg(0xFFFFFFFF)
                .hudExpBar(0xFFFFFFFF)
                .hudExpBarBg(0xFFFFFFFF)
                .hudShieldBar(0xFFFFFFFF)
                .hudLevelText(0xFFFFFFFF)
                .hudDepthText(0xFFFFFFFF)
                .toolbarBg(0xFFFFFFFF)
                .toolbarSlotBg(0xFFFFFFFF)
                .toolbarSlotBorder(0xFFFFFFFF)
                .toolbarDangerMode(0xFFFFFFFF)
                .inventoryBg(0xFFFFFFFF)
                .inventorySlotBg(0xFFFFFFFF)
                .inventorySlotBorder(0xFFFFFFFF)
                .inventoryGoldText(0xFFFFFFFF)
                .fogOfWarColor(0xFFFFFFFF)
                .shadowColor(0xFFFFFFFF)
                .levelBgTint(0xFFFFFFFF)
                .textPrimary(0xFFFFFFFF)
                .textSecondary(0xFFFFFFFF)
                .textPositive(0xFFFFFFFF)
                .textNegative(0xFFFFFFFF)
                .textWarning(0xFFFFFFFF)
                .textHighlight(0xFFFFFFFF)
                .textTitle(0xFFFFFFFF)
                .tabBg(0xFFFFFFFF)
                .tabBgSelected(0xFFFFFFFF)
                .tabBorder(0xFFFFFFFF)
                .tabIcon(0xFFFFFFFF)
                .tabIconSelected(0xFFFFFFFF)
                .sliderBg(0xFFFFFFFF)
                .sliderFg(0xFFFFFFFF)
                .sliderKnob(0xFFFFFFFF)
                .checkboxBg(0xFFFFFFFF)
                .checkboxChecked(0xFFFFFFFF)
                .quickBagBg(0xFFFFFFFF)
                .quickBagSlotBg(0xFFFFFFFF)
                .quickBagSlotBorder(0xFFFFFFFF)
        );
    }
}
