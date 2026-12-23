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

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Calendar;

/**
 * ThemeManager - Central coordinator for the theme system
 *
 * DESIGN PHILOSOPHY (Creative Director Approved):
 * - Global themes only (culturally inclusive holidays)
 * - Full color palettes with balanced tints for multiplicative NinePatch chrome
 * - Optional auto-application (never forced on players)
 * - Always offer default theme as neutral option
 *
 * Responsibilities:
 * - Register all available themes in deterministic Core-then-Seasonal order
 * - Resolve which theme should be active (manual > auto-detect > default)
 * - Provide theme access to UI components
 * - Handle theme persistence across game sessions
 */
public class ThemeManager {

    // ===== THEME REGISTRY (LinkedHashMap preserves Core -> Seasonal order) =====
    private static LinkedHashMap<String, ThemeConfig> themes = new LinkedHashMap<>();
    private static ArrayList<ThemeConfig> coreThemes = new ArrayList<>();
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
     */
    public static void init() {
        themes.clear();
        coreThemes.clear();
        holidayThemes.clear();

        // ===== CORE THEMES (always available, ordered first) =====
        registerTheme(new DefaultTheme());
        registerTheme(new DarkTheme());
        registerTheme(new HighContrastTheme());
        registerTheme(new RetroTheme());

        // ===== GLOBAL HOLIDAY / SEASONAL THEMES =====
        registerTheme(new ChristmasTheme());
        registerTheme(new ChristmasAccessibleTheme());
        registerTheme(new EasterSaturatedTheme());
        registerTheme(new HalloweenTheme());
        registerTheme(new NewYearTheme());
        registerTheme(new LunarNewYearTheme());
        registerTheme(new DiwaliTheme());
        registerTheme(new WinterTheme());
        registerTheme(new ValentineTheme());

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
        } else {
            coreThemes.add(theme);
        }
    }

    // ===== THEME RESOLUTION =====

    /**
     * Determine which theme should be active right now:
     * 1. Non-custom mode -> always Default (without erasing saved manualOverride)
     * 2. Manual override (if user explicitly selected a theme)
     * 3. Auto-detected holiday theme (if user opted-in to auto-application)
     * 4. Default theme fallback
     */
    private static void resolveTheme() {
        if (themes.isEmpty()) {
            return;
        }

        // Force default theme if not in custom mode or while modded/randomizer mode is active
        if (!SPDSettings.customMode() || SPDSettings.moddedMode() || SPDSettings.randomizerMode()) {
            ThemeConfig defaultTheme = themes.get("default");
            if (currentTheme != defaultTheme) {
                currentTheme = defaultTheme;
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
                manualOverride = null;
                saveToSettings();
            }
        }

        // Priority 2: Auto-detected holiday theme (opt-in)
        if (newTheme == null && isAutoThemesEnabled()) {
            newTheme = detectHolidayTheme();
        }

        // Priority 3: Default theme fallback
        if (newTheme == null) {
            newTheme = themes.get("default");
        }

        // Apply theme if it changed
        if (currentTheme != newTheme) {
            currentTheme = newTheme;
            SPDSettings.theme(currentTheme.themeId);
            onThemeChanged();
        } else if (currentTheme != null && !currentTheme.themeId.equals(SPDSettings.theme())) {
            SPDSettings.theme(currentTheme.themeId);
        }
    }

    /**
     * Detect which holiday theme (if any) should be active based on current date.
     * Shorter / specific holidays are checked BEFORE broader overlapping seasonal windows.
     */
    private static ThemeConfig detectHolidayTheme() {
        Calendar cal = Calendar.getInstance();
        int month = cal.get(Calendar.MONTH); // 0-indexed (0 = January)
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int year = cal.get(Calendar.YEAR);

        // Valentine's Day - February 14 (checked BEFORE Lunar New Year window Jan 21 - Feb 20!)
        if (month == Calendar.FEBRUARY && day == 14) {
            return themes.get("valentine");
        }

        // Halloween - October 24-31 (checked BEFORE Diwali window Oct 15 - Nov 15)
        if (month == Calendar.OCTOBER && day >= 24) {
            return themes.get("halloween");
        }

        // Christmas - December 1-26
        if (month == Calendar.DECEMBER && day <= 26) {
            return themes.get("christmas");
        }

        // New Year - December 27-31 and January 1-2
        if ((month == Calendar.DECEMBER && day >= 27) ||
                (month == Calendar.JANUARY && day <= 2)) {
            return themes.get("newyear");
        }

        // Lunar New Year - January 21 to February 20
        if ((month == Calendar.JANUARY && day >= 21) ||
                (month == Calendar.FEBRUARY && day <= 20)) {
            return themes.get("lunaryear");
        }

        // Easter - Anonymous Gregorian algorithm (±2 days)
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

        if (month == easterMonth && Math.abs(day - easterDay) <= 2) {
            return themes.get("easter");
        }

        // Diwali - October 15 to November 15
        if ((month == Calendar.OCTOBER && day >= 15) || (month == Calendar.NOVEMBER && day <= 15)) {
            return themes.get("diwali");
        }

        // Winter - December, January, February (fallback outside specific winter holidays)
        if (month == Calendar.DECEMBER || month == Calendar.JANUARY || month == Calendar.FEBRUARY) {
            return themes.get("winter");
        }

        return null;
    }

    /**
     * Returns a human-readable date range for a holiday theme (used by WndHolidayNotification & UI).
     */
    public static String getHolidayDateRange(String themeId) {
        if (themeId == null) return "Seasonal";
        switch (themeId) {
            case "christmas":
            case "christmas_accessible":
                return "Dec 1 - Dec 26";
            case "newyear":
                return "Dec 27 - Jan 2";
            case "lunaryear":
                return "Jan 21 - Feb 20";
            case "valentine":
                return "Feb 14";
            case "easter":
                return "Easter Week";
            case "halloween":
                return "Oct 24 - Oct 31";
            case "diwali":
                return "Oct 15 - Nov 15";
            case "winter":
                return "Dec - Feb";
            default:
                return "Seasonal";
        }
    }

    // ===== PUBLIC API =====

    /**
     * Get the currently active theme
     */
    public static ThemeConfig getTheme() {
        if (currentTheme == null) {
            init();
        }
        return currentTheme;
    }

    /**
     * Get a specific theme by ID (for settings menu preview)
     */
    public static ThemeConfig getThemeById(String themeId) {
        if (themeId == null || themeId.isEmpty()) {
            return getTheme();
        }
        if (themes == null || themes.isEmpty()) {
            init();
        }
        ThemeConfig theme = themes.get(themeId);
        return theme != null ? theme : getTheme();
    }

    /**
     * Get list of all available theme IDs (Core first, then Seasonal)
     */
    public static String[] getAllThemeIds() {
        if (themes == null || themes.isEmpty()) {
            init();
        }
        String[] result = themes.keySet().toArray(new String[0]);
        return result != null ? result : new String[0];
    }

    /**
     * Get list of all themes in deterministic order (Core first, then Seasonal)
     */
    public static ThemeConfig[] getAllThemes() {
        if (themes == null || themes.isEmpty()) {
            init();
        }
        ThemeConfig[] result = themes.values().toArray(new ThemeConfig[0]);
        return result != null ? result : new ThemeConfig[0];
    }

    /**
     * Get only permanent Core themes in deterministic order
     */
    public static ThemeConfig[] getCoreThemes() {
        if (themes == null || themes.isEmpty()) {
            init();
        }
        return coreThemes.toArray(new ThemeConfig[0]);
    }

    /**
     * Get only Seasonal / Holiday themes in deterministic order
     */
    public static ThemeConfig[] getHolidayThemes() {
        if (themes == null || themes.isEmpty()) {
            init();
        }
        return holidayThemes.toArray(new ThemeConfig[0]);
    }

    /**
     * Set theme manually (user selection in settings).
     * Pass null or "auto" to clear manual override and re-enable seasonal auto-detection.
     */
    public static void setTheme(String themeId) {
        if (themes == null || themes.isEmpty()) {
            init();
        }
        if (themeId == null || themeId.equals("auto")) {
            manualOverride = null;
            SPDSettings.put(KEY_AUTO_THEMES_ENABLED, true);
        } else {
            if (!themes.containsKey(themeId)) {
                throw new IllegalArgumentException("Unknown theme: " + themeId);
            }
            manualOverride = themeId;
        }

        saveToSettings();
        resolveTheme();
    }

    /**
     * True when seasonal auto-selection is active (no manual theme pinned).
     */
    public static boolean isAutoMode() {
        return manualOverride == null && isAutoThemesEnabled();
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
     * Check if auto-detection of holiday themes is enabled (opt-in, default false)
     */
    public static boolean isAutoThemesEnabled() {
        return SPDSettings.getBoolean(KEY_AUTO_THEMES_ENABLED, false);
    }

    /**
     * Enable/disable auto-detection of holiday themes.
     * When turning auto-themes ON, clears manualOverride so seasonal detection can actually take effect.
     */
    public static void setAutoThemesEnabled(boolean enabled) {
        SPDSettings.put(KEY_AUTO_THEMES_ENABLED, enabled);
        if (enabled) {
            manualOverride = null;
            saveToSettings();
        }
        resolveTheme();
    }

    /**
     * Force re-evaluation of theme (call on customMode toggle, scene entry, or date change)
     */
    public static void refresh() {
        if (themes == null || themes.isEmpty()) {
            init();
            return;
        }
        resolveTheme();
    }

    // ===== PERSISTENCE =====

    private static void loadFromSettings() {
        String saved = SPDSettings.getString(KEY_MANUAL_OVERRIDE, null);
        if (saved != null && !saved.equals("null") && !saved.isEmpty()) {
            manualOverride = saved;
        } else {
            manualOverride = null;
        }
    }

    private static void saveToSettings() {
        if (manualOverride != null) {
            SPDSettings.put(KEY_MANUAL_OVERRIDE, manualOverride);
        } else {
            SPDSettings.put(KEY_MANUAL_OVERRIDE, "null");
        }
    }

    // ===== THEME CHANGE HANDLING =====

    private static void onThemeChanged() {
        try {
            Class<?> pixelSceneClass = Class.forName(
                    "com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene");
            java.lang.reflect.Method method = pixelSceneClass.getMethod("applyThemeChanges");
            method.invoke(null);
        } catch (Exception e) {
            // Theme will still apply on next update/scene load
        }
    }

    // ===== BACKWARD COMPATIBILITY =====

    public static void migrateOldTheme(String oldThemeString) {
        if (oldThemeString == null) {
            setTheme("default");
            return;
        }
        if (themes.containsKey(oldThemeString)) {
            setTheme(oldThemeString);
        } else {
            setTheme("default");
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
