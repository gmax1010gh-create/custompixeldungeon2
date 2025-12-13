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
 * Diwali theme - saffron, orange, and gold colors
 * Celebrates the Festival of Lights (Hindu festival, global awareness)
 * Colors represent the triumph of light over darkness
 */
public class DiwaliTheme extends ThemeConfig {
    public DiwaliTheme() {
        super(new ThemeBuilder("diwali", "Diwali")
            .description("Light Over Darkness (Auto-applied Oct 15 - Nov 15)")
            .holidayTheme(true)

            // Rich orange and gold windows for festival of lights atmosphere
            .windowBg(0xE6FF8800)              // Warm orange background
            .windowBorder(0xFFFFCC00)          // Bright gold border
            .windowShadow(0x88664400)          // Deep orange shadow
            .windowTitleBg(0xFFFF9900)         // Saffron orange title bar
            .windowTitleText(0xFFFFEEDD)       // Light gold text

            // Warm orange and gold buttons for festive feel
            .buttonBg(0xFFFF8800)              // Bright orange buttons
            .buttonBgPressed(0xFFFFAA00)
            .buttonBgDisabled(0xFF884400)
            .buttonText(0xFFFFEEDD)
            .buttonTextDisabled(0xFFFFDD99)
            .buttonBorder(0xFFFFCC00)
            .styledButtonBg(0xFFFF8800)
            .styledButtonIcon(0xFFFFEEDD)

            // Orange and gold HUD for radiant light effect
            .hudHealthBar(0xFFFFAA00)          // Orange for life/lamp light
            .hudHealthBarBg(0xFF663300)
            .hudExpBar(0xFFFFCC00)             // Gold for advancement
            .hudExpBarBg(0xFF885500)
            .hudShieldBar(0xFFFFEEDD)          // Light gold for divine protection
            .hudLevelText(0xFFFFCC00)
            .hudDepthText(0xFFFFCC00)
            .toolbarBg(0xE6FF8800)
            .toolbarSlotBg(0xFFFF8800)
            .toolbarSlotBorder(0xFFFFCC00)
            .toolbarDangerMode(0xFFFFAA00)
            .inventoryBg(0xE6FF8800)
            .inventorySlotBg(0xFFFF8800)
            .inventorySlotBorder(0xFFFFCC00)
            .inventoryGoldText(0xFFFFCC00)

            // Warm orange-gold fog for lamp light atmosphere
            .fogOfWarColor(0x88FF8800)
            .fogOfWarAlpha(0.3f)
            .shadowColor(0x88664400)
            .levelBgTint(0xFFFFEECC)           // Warm candlelight-tinted background
            .levelBgBrightness(1.15f)          // Bright, illuminated feel

            // Gold and orange text for festive atmosphere
            .textPrimary(0xFFFFFFFF)
            .textSecondary(0xFFFFEEDD)
            .textPositive(0xFFFFCC00)
            .textNegative(0xFFFF6600)
            .textWarning(0xFFFFCC00)
            .textHighlight(0xFFFFEEDD)
            .textTitle(0xFFFFCC00)

            // Orange and gold tabs
            .tabBg(0xFFFF8800)
            .tabBgSelected(0xFFFFAA00)
            .tabBorder(0xFFFFCC00)
            .tabIcon(0xFFFFEEDD)
            .tabIconSelected(0xFFFFCC00)

            // Gold sliders with orange track
            .sliderBg(0xFF884400)
            .sliderFg(0xFFFFCC00)
            .sliderKnob(0xFFFFEEDD)
            .checkboxBg(0xFFFF8800)
            .checkboxChecked(0xFFFFCC00)

            // Orange and gold quick bags
            .quickBagBg(0xE6FF8800)
            .quickBagSlotBg(0xFFFF8800)
            .quickBagSlotBorder(0xFFFFCC00)

            // Bright particle effects for festival lights
            .enableSnowfall(false)  // Diwali doesn't typically have snow
            .particleMultiplier(2.0f)  // Enhanced particles for diyas (lamps) effect
        );
    }
}
