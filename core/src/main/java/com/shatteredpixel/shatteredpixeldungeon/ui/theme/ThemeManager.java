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

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.themes.*;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.Calendar;

/**
 * ThemeManager - Central coordinator for the theme system
 *
 * DESIGN PHILOSOPHY (Creative Director Approved):
 * - Global themes only (culturally inclusive holidays)
 * - Full 51-color palettes required (architectural requirement)
 * - Optional auto-application (never forced on players)
 * - Always offer default theme as neutral option
 *
 * Theme Selection Criteria:
 * ✓ APPROVED: Christmas, Halloween, Easter, Lunar New Year, Diwali, etc. (global)
 * ✗ REJECTED: Thanksgiving, St. Patrick's Day, Canada Day (regional only)
 * ✗ REJECTED: 3-color themes (insufficient palette for 51-color architecture)
 * ✗ REJECTED: Forced auto-application (respects player choice with opt-in)
 *
 * Responsibilities:
 * - Register all available themes (with full color palettes)
 * - Resolve which theme should be active (manual > auto-detect > default)
 * - Provide theme access to UI components
 * - Handle theme persistence across game sessions
 *
 * Usage Pattern:
 * ThemeManager.init(); // Call once at startup
 * ThemeConfig theme = ThemeManager.getTheme(); // Get current theme
 * int color = theme.windowBg; // Access colors (all 51 defined)
 * ThemeManager.setTheme("christmas"); // Change theme manually
 */
public class ThemeManager {

    // ===== THEME REGISTRY =====
    private static HashMap<String, ThemeConfig> themes = new HashMap<>();
    private static ArrayList<ThemeConfig> holidayThemes = new ArrayList<>();

    // ===== CURRENT THEME STATE =====
    private static ThemeConfig currentTheme;
    private static String manualOverride = null; // User's manual selection (null = auto)

    // ===== SETTINGS KEYS =====
    private static final String KEY_MANUAL_OVERRIDE = "theme_manual_override";
    private static final String KEY_AUTO_THEMES_ENABLED = "theme_auto_enabled";

    // ===== INITIALIZATION =====

    /**
     * Initialize the theme system - must be called before any theme access
     * Call this from SPDSettings.init() or early in game startup
     *
     * THEME SELECTION (Creative Director Approved - FIX I):
     * ✓ Core themes: Default, Dark, High Contrast, Retro (always available)
     * ✓ Global holidays: Christmas, Halloween, Easter, Lunar New Year, Diwali, Winter
     * ✓ Cultural: Valentine's Day (observed globally)
     * ✗ REMOVED: St. Patrick's Day (Irish/Western only)
     * ✗ REMOVED: Thanksgiving (North America only - harvest themes culturally specific)
     * ✗ REMOVED: Spring Break (not a holiday, not meaningful for serious game)
     * ✗ REMOVED: 4th July/Canada Day (regional national holidays only)
     * ✗ REMOVED: Remembrance Day (somber memorial, inappropriate for celebration)
     *
     * ARCHITECTURAL REQUIREMENT:
     * - All themes must define 51 colors (windowBg, buttons, HUD, inventory, etc.)
     * - 3-color proposals were REJECTED (insufficient for proper UI theming)
     * - Each theme is a complete visual experience, not a quick holiday skin
     */
    public static void init() {
        // ===== CORE THEMES (always available) =====
        registerTheme(new DefaultTheme());
        registerTheme(new DarkTheme());
        registerTheme(new HighContrastTheme());
        registerTheme(new RetroTheme());

        // ===== GLOBAL HOLIDAY THEMES (with full color palettes) =====
        // These are universally recognized or celebrated across cultures
        registerTheme(new ChristmasTheme());      // Christian holiday, widely celebrated secular
        registerTheme(new ChristmasAccessibleTheme()); // Colorblind-friendly variant (blue/gold)
        registerTheme(new EasterSaturatedTheme()); // Easter with saturated colors for accessibility
        registerTheme(new HalloweenTheme());      // Secular/cultural celebration
        registerTheme(new NewYearTheme());        // Universal (January 1)
        registerTheme(new LunarNewYearTheme());   // East Asian (globally observed)
        registerTheme(new DiwaliTheme());         // Hindu festival (global awareness)
        registerTheme(new WinterTheme());         // Seasonal (applicable worldwide)
        registerTheme(new ValentineTheme());      // Love theme (observed globally)

        // ===== REJECTED THEMES (Creative Director Decision) =====
        // St. Patrick's Day - Irish national holiday, North America cultural appropriation
        // Thanksgiving - North America only, harvest festivals culturally specific to regions
        // Spring Break - Not a holiday, not meaningful for serious roguelike game
        // 4th July / Canada Day - National holidays (regional, not global)
        // Remembrance Day - Somber memorial, inappropriate for celebration theme
        // 3-color themes - Insufficient palette (need 51 colors for proper theming)

        // Load user preferences
        loadFromSettings();

        // Resolve which theme to use
        resolveTheme();
    }

    /**
     * Register a theme in the system
     */
    private static void registerTheme(ThemeConfig theme) {
        themes.put(theme.themeId, theme);
        if (theme.isHolidayTheme) {
            holidayThemes.add(theme);
        }
    }

    // ===== THEME RESOLUTION =====

    /**
     * Determine which theme should be active right now
     *
     * THEME RESOLUTION PRIORITY (FIX I - Creative Director Approved):
     * 1. Manual override (if user explicitly selected a theme)
     * 2. Auto-detected holiday theme (ONLY if user opted-in to auto-application)
     * 3. Default theme (neutral, always available fallback)
     *
     * KEY PRINCIPLE: Auto-application is OPT-IN, never forced on players.
     * Players who don't enable auto-themes always see their chosen theme or default.
     * This respects player choice and maintains the "serious roguelike" tone.
     */
    private static void resolveTheme() {
        // Force default theme if not in custom mode
        // FIX I: Non-custom mode always uses default (no seasonal disruption)
        if (!SPDSettings.customMode()) {
            ThemeConfig defaultTheme = themes.get("default");
            if (currentTheme != defaultTheme) {
                currentTheme = defaultTheme;
                // Sync with SPDSettings so the rest of the game knows
                SPDSettings.theme(currentTheme.themeId);
                onThemeChanged();
            }
            return;
        }

        ThemeConfig newTheme = null;

        // Priority 1: Manual override (user's explicit choice takes precedence)
        if (manualOverride != null) {
            newTheme = themes.get(manualOverride);
            if (newTheme == null) {
                // Invalid override, fall back to default
                manualOverride = null;
                saveToSettings();
            }
        }

        // Priority 2: Auto-detected holiday theme
        // FIX I: ONLY applied if user explicitly opted-in (isAutoThemesEnabled())
        // Default is OFF - players must explicitly enable this feature
        // This prevents intrusive seasonal theming that undermines serious game tone
        if (newTheme == null && isAutoThemesEnabled()) {
            newTheme = detectHolidayTheme();
        }

        // Priority 3: Default theme (safe fallback, always available)
        // FIX I: Always offer neutral/default option for maximum player control
        if (newTheme == null) {
            newTheme = themes.get("default");
        }

        // Apply theme if it changed
        if (currentTheme != newTheme) {
            currentTheme = newTheme;
            // Sync with SPDSettings so the rest of the game knows
            SPDSettings.theme(currentTheme.themeId);
            onThemeChanged();
        }
    }

    /**
     * Detect which holiday theme (if any) should be active based on current date
     *
     * CREATIVE DIRECTOR APPROVED THEMES ONLY:
     * - Christmas (December 1-26): Global holiday
     * - New Year (December 27-31, January 1-2): Universal date
     * - Lunar New Year (varies by lunar calendar): East Asian, globally observed
     * - Valentine's Day (February 14): Observed globally
     * - Easter (calculated date ±2 days): Global Christian/cultural celebration
     * - Diwali (October/November, varies): Hindu festival with global awareness
     * - Halloween (October 24-31): Secular/cultural celebration
     * - Winter (December-February): Seasonal theme for any winter holiday
     *
     * REJECTED THEMES (not detected):
     * - St. Patrick's Day: Irish national holiday only (March 17)
     * - Thanksgiving: North American only (November)
     * - 4th July, Canada Day: Regional national holidays (not global)
     * - Remembrance Day: Somber memorial (November 11)
     * - Spring Break: Not a holiday, culturally narrow
     */
    private static ThemeConfig detectHolidayTheme() {
        Calendar cal = Calendar.getInstance();
        int month = cal.get(Calendar.MONTH); // 0-indexed (0 = January)
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int year = cal.get(Calendar.YEAR);

        // Halloween - October 24-31 (secular/cultural celebration, global)
        if (month == Calendar.OCTOBER && day >= 24) {
            return themes.get("halloween");
        }

        // Christmas - December 1-26 (global holiday, widely celebrated)
        if (month == Calendar.DECEMBER && day <= 26) {
            return themes.get("christmas");
        }

        // New Year - December 27-31 and January 1-2 (universal date)
        if ((month == Calendar.DECEMBER && day >= 27) ||
                (month == Calendar.JANUARY && day <= 2)) {
            return themes.get("newyear");
        }

        // Lunar New Year - January 21 to February 20 (approximate range, globally observed)
        // Note: Lunar New Year varies by year (January 21 to February 20 covers all possibilities)
        if ((month == Calendar.JANUARY && day >= 21) ||
                (month == Calendar.FEBRUARY && day <= 20)) {
            return themes.get("lunaryear");
        }

        // Valentine's Day - February 14 (observed globally)
        if (month == Calendar.FEBRUARY && day == 14) {
            return themes.get("valentine");
        }

        // Easter - Calculate date (global Christian/cultural celebration)
        // Anonymous algorithm to calculate Easter date
        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int easterMonth = (h + l - 7 * m + 114) / 31 - 1; // 0-indexed
        int easterDay = ((h + l - 7 * m + 114) % 31) + 1;

        // Check if today is Easter (or within a few days)
        if (month == easterMonth && Math.abs(day - easterDay) <= 2) {
            return themes.get("easter");
        }

        // Diwali - October/November (Hindu festival, varies by lunar calendar)
        // Approximate range: mid-October to mid-November
        if ((month == Calendar.OCTOBER && day >= 15) || (month == Calendar.NOVEMBER && day <= 15)) {
            return themes.get("diwali");
        }

        // Winter - December, January, February (if no other holiday)
        // Applies to any winter holiday or seasonal celebration
        if (month == Calendar.DECEMBER || month == Calendar.JANUARY || month == Calendar.FEBRUARY) {
            return themes.get("winter");
        }

        // No holiday detected
        return null;
    }

    // ===== PUBLIC API =====

    /**
     * Get the currently active theme
     * All UI components should call this to get theme colors
     */
    public static ThemeConfig getTheme() {
        if (currentTheme == null) {
            init(); // Lazy initialization fallback
        }
        return currentTheme;
    }

    /**
     * Get a specific theme by ID (for settings menu preview)
     * FIX: Validate themeId and ensure themes are initialized
     */
    public static ThemeConfig getThemeById(String themeId) {
        // FIX: Validate input before lookup
        if (themeId == null || themeId.isEmpty()) {
            return getTheme(); // Fall back to current theme
        }

        // CRITICAL FIX: Ensure themes are initialized before lookup
        if (themes == null || themes.isEmpty()) {
            init(); // Force initialization if needed
        }

        ThemeConfig theme = themes.get(themeId);
        // Fallback to current theme if ID not found
        return theme != null ? theme : getTheme();
    }

    /**
     * Get list of all available theme IDs
     * FIX: Ensure themes are initialized and return non-null array
     */
    public static String[] getAllThemeIds() {
        // CRITICAL FIX: Ensure themes are initialized before returning
        if (themes == null || themes.isEmpty()) {
            init(); // Force initialization if needed
        }

        String[] result = themes.keySet().toArray(new String[0]);
        // Defensive check: ensure we never return null
        return result != null ? result : new String[0];
    }

    /**
     * Get list of all themes (for settings menu)
     * FIX: Ensure themes are initialized and return non-null array
     */
    public static ThemeConfig[] getAllThemes() {
        // CRITICAL FIX: Ensure themes are initialized before returning
        if (themes == null || themes.isEmpty()) {
            init(); // Force initialization if needed
        }

        ThemeConfig[] result = themes.values().toArray(new ThemeConfig[0]);
        // Defensive check: ensure we never return null
        return result != null ? result : new ThemeConfig[0];
    }

    /**
     * Set theme manually (user selection in settings)
     * Pass null to re-enable auto-detection
     */
    public static void setTheme(String themeId) {
        if (themeId == null || themeId.equals("auto")) {
            // Re-enable auto-detection
            manualOverride = null;
        } else {
            // Set manual override
            if (!themes.containsKey(themeId)) {
                throw new IllegalArgumentException("Unknown theme: " + themeId);
            }
            manualOverride = themeId;
        }

        saveToSettings();
        resolveTheme();
    }

    /**
     * Check if user has manually selected a theme
     */
    public static boolean hasManualOverride() {
        return manualOverride != null;
    }

    /**
     * Get the manual override theme ID (null if auto)
     */
    public static String getManualOverride() {
        return manualOverride;
    }

    /**
     * Check if auto-detection of holiday themes is enabled
     * FIX I: Default is OFF (opt-in design) to respect player choice
     */
    public static boolean isAutoThemesEnabled() {
        return SPDSettings.getBoolean(KEY_AUTO_THEMES_ENABLED, false);
    }

    /**
     * Enable/disable auto-detection of holiday themes
     */
    public static void setAutoThemesEnabled(boolean enabled) {
        SPDSettings.put(KEY_AUTO_THEMES_ENABLED, enabled);
        resolveTheme();
    }

    /**
     * Force re-evaluation of theme (call when date changes)
     * Should be called daily or when game resumes from background
     */
    public static void refresh() {
        resolveTheme();
    }

    // ===== PERSISTENCE =====

    /**
     * Load theme preferences from SPDSettings
     */
    private static void loadFromSettings() {
        // Load manual override
        String saved = SPDSettings.getString(KEY_MANUAL_OVERRIDE, null);
        if (saved != null && !saved.equals("null") && !saved.isEmpty()) {
            manualOverride = saved;
        } else {
            manualOverride = null;
        }
    }

    /**
     * Save theme preferences to SPDSettings
     */
    private static void saveToSettings() {
        if (manualOverride != null) {
            SPDSettings.put(KEY_MANUAL_OVERRIDE, manualOverride);
        } else {
            SPDSettings.put(KEY_MANUAL_OVERRIDE, "null");
        }
    }

    // ===== THEME CHANGE HANDLING =====

    /**
     * Called when the active theme changes
     * Notifies PixelScene to refresh rendering
     */
    private static void onThemeChanged() {
        // Notify PixelScene to apply theme changes
        // This will trigger re-rendering of all UI elements
        try {
            // Use reflection to avoid circular dependency
            Class<?> pixelSceneClass = Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene");
            java.lang.reflect.Method method = pixelSceneClass.getMethod("applyThemeChanges");
            method.invoke(null);
        } catch (Exception e) {
            // Fallback: just log error, theme will apply on next scene load
            System.err.println("Failed to notify PixelScene of theme change: " + e);
        }
    }

    // ===== BACKWARD COMPATIBILITY =====

    /**
     * Migrate old theme system to new system
     * Call this from SPDSettings on first run with new system
     */
    public static void migrateOldTheme(String oldThemeString) {
        // Map old theme values to new theme IDs
        switch (oldThemeString) {
            case "default":
                setTheme("default");
                break;
            case "dark":
                setTheme("dark");
                break;
            case "high_contrast":
                setTheme("high_contrast");
                break;
            case "retro":
                setTheme("retro");
                break;
            case "halloween":
                // Old Halloween was always manual, migrate to manual override
                setTheme("halloween");
                break;
            default:
                // Unknown theme, fall back to auto
                setTheme(null);
                break;
        }
    }

    // ===== UTILITY METHODS =====

    /**
     * Check if a holiday theme is currently active
     */
    public static boolean isHolidayTheme() {
        return currentTheme != null && currentTheme.isHolidayTheme;
    }

    /**
     * Get display name of current theme
     */
    public static String getCurrentThemeName() {
        return currentTheme != null ? currentTheme.displayName : "Unknown";
    }

    /**
     * Get description of current theme
     */
    public static String getCurrentThemeDescription() {
        return currentTheme != null ? currentTheme.description : "";
    }

    /**
     * Get the previous theme (before current auto/manual override)
     * Used for "revert" functionality in holiday notification
     */
    public static String getPreviousTheme() {
        // If user has a manual override, use that as previous
        // Otherwise return "default"
        if (manualOverride != null) {
            return manualOverride;
        }
        return "default";
    }

    /**
     * Check if holiday notification should be shown
     * Returns true if:
     * - Current theme is a holiday theme AND
     * - Auto-themes are enabled AND
     * - Notification hasn't been shown for this theme yet
     */
    public static boolean shouldShowHolidayNotification() {
        if (currentTheme == null || !currentTheme.isHolidayTheme) {
            return false;
        }

        if (!isAutoThemesEnabled()) {
            return false;
        }

        // Check if notification was already shown this session
        try {
            Class<?> wndHolidayNotifClass = Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.windows.WndHolidayNotification");
            java.lang.reflect.Method hasSeenMethod = wndHolidayNotifClass.getMethod("hasSeenNotification", String.class);
            return !(boolean) hasSeenMethod.invoke(null, currentTheme.themeId);
        } catch (Exception e) {
            // Fallback: don't show notification if we can't check status
            return false;
        }
    }

    /**
     * Show the holiday notification window
     * Called from GameScene when entering game with auto-applied holiday theme
     */
    public static void showHolidayNotification() {
        try {
            Class<?> gameSceneClass = Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene");
            Class<?> wndHolidayNotifClass = Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.windows.WndHolidayNotification");

            // Create notification window
            Object[] paramTypes = {ThemeConfig.class, String.class};
            Object[] params = {currentTheme, getPreviousTheme()};

            java.lang.reflect.Constructor<?> constructor = wndHolidayNotifClass.getConstructor(
                    ThemeConfig.class, String.class);
            Object notification = constructor.newInstance(currentTheme, getPreviousTheme());

            // Call GameScene.show(window)
            java.lang.reflect.Method showMethod = gameSceneClass.getMethod("show",
                    Class.forName("com.shatteredpixel.shatteredpixeldungeon.ui.Window"));
            showMethod.invoke(null, notification);

        } catch (Exception e) {
            // Silently fail if window can't be shown
            System.err.println("Failed to show holiday notification: " + e);
        }
    }
}
