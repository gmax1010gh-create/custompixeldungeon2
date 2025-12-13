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
 * Easter theme - pastel colors
 */
public class EasterTheme extends ThemeConfig {
    public EasterTheme() {
        super(new ThemeBuilder("easter", "Easter")
                .description("Bright and cheerful pastels! (Auto-applied on Easter)")
                .holidayTheme(true)

                // Bright pastel pink and light windows for spring Easter feel
                .windowBg(0xE6FFE5F0)           // Light pastel pink background
                .windowBorder(0xFFFF99CC)       // Bright pastel pink border
                .windowShadow(0x66FF99CC)       // Pink shadow
                .windowTitleBg(0xFF99CCFF)      // Bright pastel blue
                .windowTitleText(0xFFFFCC99)    // Pastel peach text

                // Bright pastel buttons for cheerful Easter feel
                .buttonBg(0xFF99CCFF)           // Bright pastel blue buttons
                .buttonBgPressed(0xFFAADDFF)
                .buttonBgDisabled(0xFF6699CC)
                .buttonText(0xFFFFFFFF)
                .buttonTextDisabled(0xFFCCCCCC)
                .buttonBorder(0xFFFF99CC)       // Pastel pink border
                .styledButtonBg(0xFF99CCFF)
                .styledButtonIcon(0xFFFF99CC)

                // Bright pastel HUD for joyful Easter
                .hudHealthBar(0xFFFF8899)       // Bright pastel pink for health
                .hudHealthBarBg(0xFFFFBBDD)
                .hudExpBar(0xFF99FF99)          // Bright pastel green for exp
                .hudExpBarBg(0xFFCCFFCC)
                .hudShieldBar(0xFFFFDD99)       // Bright pastel yellow for shield
                .hudLevelText(0xFFFFCC99)       // Pastel peach
                .hudDepthText(0xFFFFCC99)
                .toolbarBg(0xE6FFE5F0)
                .toolbarSlotBg(0xFF99CCFF)
                .toolbarSlotBorder(0xFFFF99CC)
                .toolbarDangerMode(0xFFFF8899)
                .inventoryBg(0xE6FFE5F0)
                .inventorySlotBg(0xFF99CCFF)
                .inventorySlotBorder(0xFFFF99CC)
                .inventoryGoldText(0xFFFFDD99)  // Bright pastel yellow

                // Light pastel fog for spring atmosphere
                .fogOfWarColor(0x88FF99CC)      // Pink fog
                .fogOfWarAlpha(0.3f)
                .shadowColor(0x66FF99CC)
                .levelBgTint(0xFFFFDDFF)        // Very light pink tint
                .levelBgBrightness(1.15f)       // Very bright and cheerful

                // Bright pastel text colors
                .textPrimary(0xFFFFFFFF)
                .textSecondary(0xFFEEBBDD)
                .textPositive(0xFF99FF99)       // Bright pastel green
                .textNegative(0xFFFF8899)       // Bright pastel pink
                .textWarning(0xFFFFDD99)        // Bright pastel yellow
                .textHighlight(0xFFFFCC99)      // Pastel peach
                .textTitle(0xFFFF99CC)          // Pastel pink

                // Pastel tabs
                .tabBg(0xFF99CCFF)
                .tabBgSelected(0xFFAADDFF)
                .tabBorder(0xFFFF99CC)
                .tabIcon(0xFFFFCC99)
                .tabIconSelected(0xFFFF99CC)

                // Pastel sliders
                .sliderBg(0xFFCCEEFF)
                .sliderFg(0xFFFF99CC)
                .sliderKnob(0xFFFF99CC)
                .checkboxBg(0xFF99CCFF)
                .checkboxChecked(0xFFFF99CC)

                // Pastel quick bag
                .quickBagBg(0xE6FFE5F0)
                .quickBagSlotBg(0xFF99CCFF)
                .quickBagSlotBorder(0xFFFF99CC)

                // Effects - Easter confetti for festive celebration!
                .enableConfetti(true)
                .particleMultiplier(2.5f)
        );
    }
}
