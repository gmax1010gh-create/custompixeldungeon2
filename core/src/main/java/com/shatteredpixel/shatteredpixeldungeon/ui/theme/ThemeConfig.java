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

package com.shatteredpixel.shatteredpixeldungeon.ui.theme;

import com.badlogic.gdx.graphics.Color;

/**
 * Abstract base class for all theme configurations.
 * Each theme defines color palettes and visual effects for the entire UI.
 *
 * Design Philosophy:
 * - Immutable after construction (all fields final)
 * - Grouped by component type for easy discovery
 * - Sensible defaults that can be overridden
 * - Support for both solid colors and color modifiers
 */
public abstract class ThemeConfig {

    // ===== THEME METADATA =====
    public final String themeId; // e.g., "halloween", "christmas"
    public final String displayName; // e.g., "Halloween", "Christmas"
    public final String description; // Brief description for settings menu
    public final boolean isHolidayTheme; // If true, can be auto-applied by date

    // ===== WINDOW COLORS =====
    public final int windowBg; // Window background (0xAARRGGBB)
    public final int windowBorder; // Window border/outline
    public final int windowShadow; // Window drop shadow
    public final int windowTitleBg; // Title bar background (tabbed windows)
    public final int windowTitleText; // Title bar text color

    // ===== BUTTON COLORS =====
    public final int buttonBg; // Default button background
    public final int buttonBgPressed; // Button background when pressed
    public final int buttonBgDisabled; // Button background when disabled
    public final int buttonText; // Button text color
    public final int buttonTextDisabled; // Button text when disabled
    public final int buttonBorder; // Button border/outline

    // StyledButton-specific (icon buttons with colored backgrounds)
    public final int styledButtonBg; // Background tint
    public final int styledButtonIcon; // Icon tint

    // ===== HUD COLORS =====
    // StatusPane (health/exp/buffs)
    public final int hudHealthBar; // Health bar fill color
    public final int hudHealthBarBg; // Health bar background
    public final int hudExpBar; // Experience bar fill
    public final int hudExpBarBg; // Experience bar background
    public final int hudShieldBar; // Shield/armor bar fill
    public final int hudLevelText; // Level number color
    public final int hudDepthText; // Depth indicator color

    // Toolbar (action buttons at bottom)
    public final int toolbarBg; // Toolbar background
    public final int toolbarSlotBg; // Individual slot backgrounds
    public final int toolbarSlotBorder; // Slot borders
    public final int toolbarDangerMode; // Danger mode indicator color

    // InventoryPane
    public final int inventoryBg; // Inventory background
    public final int inventorySlotBg; // Item slot background
    public final int inventorySlotBorder; // Item slot border
    public final int inventoryGoldText; // Gold counter text

    // ===== WORLD/LEVEL RENDERING =====
    public final int fogOfWarColor; // Fog overlay color (typically black with alpha)
    public final float fogOfWarAlpha; // Fog opacity (0.0-1.0)
    public final int shadowColor; // Entity shadow color

    // Level backgrounds (title screen, start scene)
    public final int levelBgTint; // Optional tint applied to level backgrounds
    public final float levelBgBrightness; // Brightness multiplier (1.0 = normal)

    // ===== TEXT COLORS =====
    public final int textPrimary; // Main text color
    public final int textSecondary; // Less important text (descriptions)
    public final int textPositive; // Positive messages (upgrades, buffs)
    public final int textNegative; // Negative messages (damage, debuffs)
    public final int textWarning; // Warning messages
    public final int textHighlight; // Highlighted/important text
    public final int textTitle; // Large titles

    // ===== TAB COLORS (WndTabbed) =====
    public final int tabBg; // Inactive tab background
    public final int tabBgSelected; // Active tab background
    public final int tabBorder; // Tab border
    public final int tabIcon; // Tab icon tint
    public final int tabIconSelected; // Active tab icon tint

    // ===== SLIDER/OPTION COLORS =====
    public final int sliderBg; // Slider track background
    public final int sliderFg; // Slider filled portion
    public final int sliderKnob; // Slider knob/handle
    public final int checkboxBg; // Checkbox background
    public final int checkboxChecked; // Checkbox when checked

    // ===== QUICK SLOT BAG COLORS =====
    public final int quickBagBg; // WndQuickBag background
    public final int quickBagSlotBg; // Individual item slot
    public final int quickBagSlotBorder; // Slot borders

    // ===== EFFECTS & MODIFIERS =====
    public final float uiBrightness; // Global UI brightness (1.0 = normal)
    public final float uiSaturation; // Global UI saturation (1.0 = normal)
    public final float particleMultiplier; // Particle effect intensity (1.0 = normal)
    public final float animationSpeed; // Animation speed modifier (1.0 = normal)

    // Theme-specific effects (optional)
    public final boolean enableSnowfall; // Falling snow particles (Christmas)
    public final boolean enableFireflies; // Floating lights (Halloween)
    public final boolean enableConfetti; // Confetti particles (New Year)
    public final boolean enableHearts; // Heart particles (Valentine's)

    /**
     * Constructor - subclasses call this with all color definitions
     */
    protected ThemeConfig(ThemeBuilder builder) {
        this.themeId = builder.themeId;
        this.displayName = builder.displayName;
        this.description = builder.description;
        this.isHolidayTheme = builder.isHolidayTheme;

        // Window colors
        this.windowBg = builder.windowBg;
        this.windowBorder = builder.windowBorder;
        this.windowShadow = builder.windowShadow;
        this.windowTitleBg = builder.windowTitleBg;
        this.windowTitleText = builder.windowTitleText;

        // Button colors
        this.buttonBg = builder.buttonBg;
        this.buttonBgPressed = builder.buttonBgPressed;
        this.buttonBgDisabled = builder.buttonBgDisabled;
        this.buttonText = builder.buttonText;
        this.buttonTextDisabled = builder.buttonTextDisabled;
        this.buttonBorder = builder.buttonBorder;
        this.styledButtonBg = builder.styledButtonBg;
        this.styledButtonIcon = builder.styledButtonIcon;

        // HUD colors
        this.hudHealthBar = builder.hudHealthBar;
        this.hudHealthBarBg = builder.hudHealthBarBg;
        this.hudExpBar = builder.hudExpBar;
        this.hudExpBarBg = builder.hudExpBarBg;
        this.hudShieldBar = builder.hudShieldBar;
        this.hudLevelText = builder.hudLevelText;
        this.hudDepthText = builder.hudDepthText;
        this.toolbarBg = builder.toolbarBg;
        this.toolbarSlotBg = builder.toolbarSlotBg;
        this.toolbarSlotBorder = builder.toolbarSlotBorder;
        this.toolbarDangerMode = builder.toolbarDangerMode;
        this.inventoryBg = builder.inventoryBg;
        this.inventorySlotBg = builder.inventorySlotBg;
        this.inventorySlotBorder = builder.inventorySlotBorder;
        this.inventoryGoldText = builder.inventoryGoldText;

        // World rendering
        this.fogOfWarColor = builder.fogOfWarColor;
        this.fogOfWarAlpha = builder.fogOfWarAlpha;
        this.shadowColor = builder.shadowColor;
        this.levelBgTint = builder.levelBgTint;
        this.levelBgBrightness = builder.levelBgBrightness;

        // Text colors
        this.textPrimary = builder.textPrimary;
        this.textSecondary = builder.textSecondary;
        this.textPositive = builder.textPositive;
        this.textNegative = builder.textNegative;
        this.textWarning = builder.textWarning;
        this.textHighlight = builder.textHighlight;
        this.textTitle = builder.textTitle;

        // Tab colors
        this.tabBg = builder.tabBg;
        this.tabBgSelected = builder.tabBgSelected;
        this.tabBorder = builder.tabBorder;
        this.tabIcon = builder.tabIcon;
        this.tabIconSelected = builder.tabIconSelected;

        // Slider colors
        this.sliderBg = builder.sliderBg;
        this.sliderFg = builder.sliderFg;
        this.sliderKnob = builder.sliderKnob;
        this.checkboxBg = builder.checkboxBg;
        this.checkboxChecked = builder.checkboxChecked;

        // Quick bag colors
        this.quickBagBg = builder.quickBagBg;
        this.quickBagSlotBg = builder.quickBagSlotBg;
        this.quickBagSlotBorder = builder.quickBagSlotBorder;

        // Effects
        this.uiBrightness = builder.uiBrightness;
        this.uiSaturation = builder.uiSaturation;
        this.particleMultiplier = builder.particleMultiplier;
        this.animationSpeed = builder.animationSpeed;
        this.enableSnowfall = builder.enableSnowfall;
        this.enableFireflies = builder.enableFireflies;
        this.enableConfetti = builder.enableConfetti;
        this.enableHearts = builder.enableHearts;
    }

    /**
     * Converts hex color integer to libGDX Color object
     */
    public static Color toColor(int hex) {
        float a = ((hex >> 24) & 0xFF) / 255f;
        float r = ((hex >> 16) & 0xFF) / 255f;
        float g = ((hex >> 8) & 0xFF) / 255f;
        float b = (hex & 0xFF) / 255f;
        return new Color(r, g, b, a);
    }

    /**
     * Converts hex color to RGB integer (strips alpha)
     */
    public static int toRGB(int hex) {
        return hex & 0x00FFFFFF;
    }

    /**
     * Extracts alpha channel (0-255)
     */
    public static int getAlpha(int hex) {
        return (hex >> 24) & 0xFF;
    }

    /**
     * True if this is the unmodified Default theme.
     */
    public boolean isDefault() {
        return "default".equals(themeId);
    }

    /**
     * Returns 3 representative ARGB swatch colors (window chrome, button, accent/title) for UI previews.
     */
    public int[] getSwatchColors() {
        if (isDefault()) {
            return new int[] { 0xFF6B5B4A, 0xFF8C7A66, 0xFFFFFF44 };
        }
        return new int[] {
            0xFF000000 | (windowBg & 0x00FFFFFF),
            0xFF000000 | (buttonBg & 0x00FFFFFF),
            0xFF000000 | (textTitle & 0x00FFFFFF)
        };
    }

    /**
     * Builder pattern for constructing themes with sensible defaults
     */
    public static class ThemeBuilder {
        // Required fields
        String themeId;
        String displayName;
        String description = "";
        boolean isHolidayTheme = false;

        // Window colors - defaults from original SPD
        int windowBg = 0xE6000000; // Semi-transparent black
        int windowBorder = 0xFFFFCC99; // Light tan
        int windowShadow = 0x66000000; // Semi-transparent black
        int windowTitleBg = 0xFF444444; // Dark gray (Neutral)
        int windowTitleText = 0xFFFFCC99; // Light tan

        // Button colors
        int buttonBg = 0xFF444444; // Dark gray (Neutral)
        int buttonBgPressed = 0xFF555555; // Lighter gray
        int buttonBgDisabled = 0xFF222222; // Darker gray
        int buttonText = 0xFFFFCC99;
        int buttonTextDisabled = 0xFF888888;
        int buttonBorder = 0xFFFFCC99;
        int styledButtonBg = 0xFF444444; // Dark gray (Neutral)
        int styledButtonIcon = 0xFFFFFFFF;

        // HUD colors
        int hudHealthBar = 0xFFBB0000;
        int hudHealthBarBg = 0xFF660000;
        int hudExpBar = 0xFF00BB00;
        int hudExpBarBg = 0xFF006600;
        int hudShieldBar = 0xFFBBBBBB;
        int hudLevelText = 0xFFFFCC99;
        int hudDepthText = 0xFFFFCC99;
        int toolbarBg = 0xE6000000;
        int toolbarSlotBg = 0xFF444444; // Dark gray (Neutral)
        int toolbarSlotBorder = 0xFFFFCC99;
        int toolbarDangerMode = 0xFFFF0000;
        int inventoryBg = 0xE6000000;
        int inventorySlotBg = 0xFF444444; // Dark gray (Neutral)
        int inventorySlotBorder = 0xFFFFCC99;
        int inventoryGoldText = 0xFFFFDD00;

        // World rendering
        int fogOfWarColor = 0x88000000;
        float fogOfWarAlpha = 0.53f;
        int shadowColor = 0x66000000;
        int levelBgTint = 0xFFFFFFFF;
        float levelBgBrightness = 1.0f;

        // Text colors
        int textPrimary = 0xFFFFFFFF;
        int textSecondary = 0xFFCCCCCC;
        int textPositive = 0xFF44FF44;
        int textNegative = 0xFFFF4444;
        int textWarning = 0xFFFFAA00;
        int textHighlight = 0xFFFFFF44;
        int textTitle = 0xFFFFCC99;

        // Tab colors
        int tabBg = 0xFF444444; // Dark gray (Neutral)
        int tabBgSelected = 0xFF555555; // Lighter gray
        int tabBorder = 0xFFFFCC99;
        int tabIcon = 0xFFCCCCCC;
        int tabIconSelected = 0xFFFFCC99;

        // Slider colors
        int sliderBg = 0xFF444444; // Dark gray (Neutral)
        int sliderFg = 0xFFFFCC99;
        int sliderKnob = 0xFFFFCC99;
        int checkboxBg = 0xFF444444; // Dark gray (Neutral)
        int checkboxChecked = 0xFFFFCC99;

        // Quick bag colors
        int quickBagBg = 0xE6000000;
        int quickBagSlotBg = 0xFF444444; // Dark gray (Neutral)
        int quickBagSlotBorder = 0xFFFFCC99;

        // Effects
        float uiBrightness = 1.0f;
        float uiSaturation = 1.0f;
        float particleMultiplier = 1.0f;
        float animationSpeed = 1.0f;
        boolean enableSnowfall = false;
        boolean enableFireflies = false;
        boolean enableConfetti = false;
        boolean enableHearts = false;

        public ThemeBuilder(String themeId, String displayName) {
            this.themeId = themeId;
            this.displayName = displayName;
        }

        public ThemeBuilder description(String desc) {
            this.description = desc;
            return this;
        }

        public ThemeBuilder holidayTheme(boolean holiday) {
            this.isHolidayTheme = holiday;
            return this;
        }

        // Window setters
        public ThemeBuilder windowBg(int color) {
            this.windowBg = color;
            return this;
        }

        public ThemeBuilder windowBorder(int color) {
            this.windowBorder = color;
            return this;
        }

        public ThemeBuilder windowShadow(int color) {
            this.windowShadow = color;
            return this;
        }

        public ThemeBuilder windowTitleBg(int color) {
            this.windowTitleBg = color;
            return this;
        }

        public ThemeBuilder windowTitleText(int color) {
            this.windowTitleText = color;
            return this;
        }

        // Button setters
        public ThemeBuilder buttonBg(int color) {
            this.buttonBg = color;
            return this;
        }

        public ThemeBuilder buttonBgPressed(int color) {
            this.buttonBgPressed = color;
            return this;
        }

        public ThemeBuilder buttonBgDisabled(int color) {
            this.buttonBgDisabled = color;
            return this;
        }

        public ThemeBuilder buttonText(int color) {
            this.buttonText = color;
            return this;
        }

        public ThemeBuilder buttonTextDisabled(int color) {
            this.buttonTextDisabled = color;
            return this;
        }

        public ThemeBuilder buttonBorder(int color) {
            this.buttonBorder = color;
            return this;
        }

        public ThemeBuilder styledButtonBg(int color) {
            this.styledButtonBg = color;
            return this;
        }

        public ThemeBuilder styledButtonIcon(int color) {
            this.styledButtonIcon = color;
            return this;
        }

        // HUD setters
        public ThemeBuilder hudHealthBar(int color) {
            this.hudHealthBar = color;
            return this;
        }

        public ThemeBuilder hudHealthBarBg(int color) {
            this.hudHealthBarBg = color;
            return this;
        }

        public ThemeBuilder hudExpBar(int color) {
            this.hudExpBar = color;
            return this;
        }

        public ThemeBuilder hudExpBarBg(int color) {
            this.hudExpBarBg = color;
            return this;
        }

        public ThemeBuilder hudShieldBar(int color) {
            this.hudShieldBar = color;
            return this;
        }

        public ThemeBuilder hudLevelText(int color) {
            this.hudLevelText = color;
            return this;
        }

        public ThemeBuilder hudDepthText(int color) {
            this.hudDepthText = color;
            return this;
        }

        public ThemeBuilder toolbarBg(int color) {
            this.toolbarBg = color;
            return this;
        }

        public ThemeBuilder toolbarSlotBg(int color) {
            this.toolbarSlotBg = color;
            return this;
        }

        public ThemeBuilder toolbarSlotBorder(int color) {
            this.toolbarSlotBorder = color;
            return this;
        }

        public ThemeBuilder toolbarDangerMode(int color) {
            this.toolbarDangerMode = color;
            return this;
        }

        public ThemeBuilder inventoryBg(int color) {
            this.inventoryBg = color;
            return this;
        }

        public ThemeBuilder inventorySlotBg(int color) {
            this.inventorySlotBg = color;
            return this;
        }

        public ThemeBuilder inventorySlotBorder(int color) {
            this.inventorySlotBorder = color;
            return this;
        }

        public ThemeBuilder inventoryGoldText(int color) {
            this.inventoryGoldText = color;
            return this;
        }

        // World rendering setters
        public ThemeBuilder fogOfWarColor(int color) {
            this.fogOfWarColor = color;
            return this;
        }

        public ThemeBuilder fogOfWarAlpha(float alpha) {
            this.fogOfWarAlpha = alpha;
            return this;
        }

        public ThemeBuilder shadowColor(int color) {
            this.shadowColor = color;
            return this;
        }

        public ThemeBuilder levelBgTint(int color) {
            this.levelBgTint = color;
            return this;
        }

        public ThemeBuilder levelBgBrightness(float brightness) {
            this.levelBgBrightness = brightness;
            return this;
        }

        // Text setters
        public ThemeBuilder textPrimary(int color) {
            this.textPrimary = color;
            return this;
        }

        public ThemeBuilder textSecondary(int color) {
            this.textSecondary = color;
            return this;
        }

        public ThemeBuilder textPositive(int color) {
            this.textPositive = color;
            return this;
        }

        public ThemeBuilder textNegative(int color) {
            this.textNegative = color;
            return this;
        }

        public ThemeBuilder textWarning(int color) {
            this.textWarning = color;
            return this;
        }

        public ThemeBuilder textHighlight(int color) {
            this.textHighlight = color;
            return this;
        }

        public ThemeBuilder textTitle(int color) {
            this.textTitle = color;
            return this;
        }

        // Tab setters
        public ThemeBuilder tabBg(int color) {
            this.tabBg = color;
            return this;
        }

        public ThemeBuilder tabBgSelected(int color) {
            this.tabBgSelected = color;
            return this;
        }

        public ThemeBuilder tabBorder(int color) {
            this.tabBorder = color;
            return this;
        }

        public ThemeBuilder tabIcon(int color) {
            this.tabIcon = color;
            return this;
        }

        public ThemeBuilder tabIconSelected(int color) {
            this.tabIconSelected = color;
            return this;
        }

        // Slider setters
        public ThemeBuilder sliderBg(int color) {
            this.sliderBg = color;
            return this;
        }

        public ThemeBuilder sliderFg(int color) {
            this.sliderFg = color;
            return this;
        }

        public ThemeBuilder sliderKnob(int color) {
            this.sliderKnob = color;
            return this;
        }

        public ThemeBuilder checkboxBg(int color) {
            this.checkboxBg = color;
            return this;
        }

        public ThemeBuilder checkboxChecked(int color) {
            this.checkboxChecked = color;
            return this;
        }

        // Quick bag setters
        public ThemeBuilder quickBagBg(int color) {
            this.quickBagBg = color;
            return this;
        }

        public ThemeBuilder quickBagSlotBg(int color) {
            this.quickBagSlotBg = color;
            return this;
        }

        public ThemeBuilder quickBagSlotBorder(int color) {
            this.quickBagSlotBorder = color;
            return this;
        }

        // Effects setters
        public ThemeBuilder uiBrightness(float brightness) {
            this.uiBrightness = brightness;
            return this;
        }

        public ThemeBuilder uiSaturation(float saturation) {
            this.uiSaturation = saturation;
            return this;
        }

        public ThemeBuilder particleMultiplier(float mult) {
            this.particleMultiplier = mult;
            return this;
        }

        public ThemeBuilder animationSpeed(float speed) {
            this.animationSpeed = speed;
            return this;
        }

        public ThemeBuilder enableSnowfall(boolean enable) {
            this.enableSnowfall = enable;
            return this;
        }

        public ThemeBuilder enableFireflies(boolean enable) {
            this.enableFireflies = enable;
            return this;
        }

        public ThemeBuilder enableConfetti(boolean enable) {
            this.enableConfetti = enable;
            return this;
        }

        public ThemeBuilder enableHearts(boolean enable) {
            this.enableHearts = enable;
            return this;
        }
    }
}
