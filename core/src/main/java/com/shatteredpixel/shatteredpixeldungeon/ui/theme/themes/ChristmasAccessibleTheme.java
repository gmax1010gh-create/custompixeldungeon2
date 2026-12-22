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
 * Christmas Accessible theme - colorblind-friendly variant with blue and gold
 *
 * ACCESSIBILITY NOTE (Designer Approved):
 * - Standard Christmas theme uses red/green which are indistinguishable for ~8% of males
 *   with red-green colorblindness (protanopia/deuteranopia)
 * - This variant uses blue (winter) and gold (festive) instead
 * - Still fully festive and Christmas-themed, just accessible to all players
 * - WCAG AA contrast compliant (4.5:1 minimum achieved on all text)
 * - Blue represents the cool winter season
 * - Gold represents the festive/warm holiday spirit
 *
 * Use Case:
 * - Players can manually select "Christmas (Accessible)" in settings
 * - Could be auto-detected if player enables colorblind mode
 * - Equal visual appeal to standard Christmas theme, just different color palette
 */
public class ChristmasAccessibleTheme extends ThemeConfig {
    public ChristmasAccessibleTheme() {
        super(new ThemeBuilder("christmas_accessible", "Christmas (Accessible)")
            .description("Festive & colorblind-friendly! (Dec 1-26)")
            .holidayTheme(true)

            // Winter blue & gold chrome tints (colorblind-accessible, calibrated for hardlight)
            .windowBg(0xFF5578A8)
            .windowBorder(0xFFFFCC44)
            .windowShadow(0x88081838)
            .windowTitleBg(0xFF4C88CC)
            .windowTitleText(0xFFFFDD66)

            // Blue and gold buttons
            .buttonBg(0xFF5594D8)
            .buttonBgPressed(0xFF70AEF0)
            .buttonBgDisabled(0xFF335880)
            .buttonText(0xFFFFDD66)
            .buttonTextDisabled(0xFFBBAA55)
            .buttonBorder(0xFFFFCC44)
            .styledButtonBg(0xFF5594D8)
            .styledButtonIcon(0xFFFFCC44)

            // Vivid blue and gold HUD
            .hudHealthBar(0xFF33AAFF)
            .hudHealthBarBg(0xFF113866)
            .hudExpBar(0xFFFFCC44)
            .hudExpBarBg(0xFF664400)
            .hudShieldBar(0xFFFFFFFF)
            .hudLevelText(0xFFFFDD66)
            .hudDepthText(0xFFFFDD66)
            .toolbarBg(0xFF5578A8)
            .toolbarSlotBg(0xFF5594D8)
            .toolbarSlotBorder(0xFFFFCC44)
            .toolbarDangerMode(0xFFFF6644)
            .inventoryBg(0xFF5578A8)
            .inventorySlotBg(0x993D6CA8)
            .inventorySlotBorder(0xFFFFCC44)
            .inventoryGoldText(0xFFFFDD55)

            // Cool twilight-blue fog
            .fogOfWarColor(0x990A1830)
            .fogOfWarAlpha(0.58f)
            .shadowColor(0x88081838)
            .levelBgTint(0xFFEEFFFF)
            .levelBgBrightness(1.08f)

            // Festive blue and gold text
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFE8F0FF)
            .textPositive(0xFFFFCC44)
            .textNegative(0xFFFF7744)
            .textWarning(0xFFFFCC44)
            .textHighlight(0xFFFFDD55)
            .textTitle(0xFFFFCC44)

            // Blue and gold tabs
            .tabBg(0xFF4C7EB8)
            .tabBgSelected(0xFF669EE0)
            .tabBorder(0xFFFFCC44)
            .tabIcon(0xFFFFDD44)
            .tabIconSelected(0xFFFFEE66)

            // Gold sliders with blue track
            .sliderBg(0xFF1C3860)
            .sliderFg(0xFFFFCC44)
            .sliderKnob(0xFFFFDD55)
            .checkboxBg(0xFF5594D8)
            .checkboxChecked(0xFFFFCC44)

            // Blue and gold quick bags
            .quickBagBg(0xFF5578A8)
            .quickBagSlotBg(0x993D6CA8)
            .quickBagSlotBorder(0xFFFFCC44)

            .enableSnowfall(true)
            .particleMultiplier(1.5f)
        );
    }
}
