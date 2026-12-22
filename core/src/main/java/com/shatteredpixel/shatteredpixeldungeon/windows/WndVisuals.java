/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.Visual;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Overhauled Visuals customization window built on WndCustomizationBase.
 *
 * Tabs:
 * - Themes: Live preview banner, ordered Core vs Seasonal theme cards with 3-dot palette
 *   swatches & descriptions, Auto (Seasonal) mode, and opt-in auto-apply toggle.
 * - Colors: Live text preview, 12 curated color presets with active highlights, and
 *   "Custom RGB..." button launching the upgraded WndColorPicker.
 * - Effects: Real working controls for Invert All Colors, Reduce Motion, Damage Flash
 *   Intensity, Fog of War Opacity, HUD Opacity, and Floating Damage Numbers.
 */
public class WndVisuals extends WndCustomizationBase {

    private static final String[] COLOR_NAMES = {
            "Red", "Orange", "Yellow", "Green",
            "Dark Grn", "Blue", "Purple", "Cyan",
            "Pink", "Gray", "Black", "Default"
    };

    private static final int[] COLOR_VALUES = {
            0xFFFF4444, 0xFFFF9933, 0xFFFFFF44, 0xFF44FF44,
            0xFF228822, 0xFF4499FF, 0xFFBB55FF, 0xFF44FFFF,
            0xFFFF77CC, 0xFFAAAAAA, 0xFF000000, 0xFFFFFFFF
    };

    private String lastThemeId;

    // Live preview banner references (updated immediately when theme or text color changes)
    private NinePatch previewChrome;
    private NinePatch previewBtn;
    private ColorBlock previewHpFill;
    private RenderedTextBlock previewTitle;
    private RenderedTextBlock previewSample;

    public WndVisuals() {
        super("Visuals", Icons.DISPLAY);
        addTab("Themes", this::buildThemesTab);
        addTab("Colors", this::buildColorsTab);
        addTab("Effects", this::buildEffectsTab);
        lastThemeId = ThemeManager.getTheme().themeId;
        initUI();
    }

    @Override
    protected String getCategoryId() {
        return CustomizationKeys.CAT_VISUALS;
    }

    @Override
    protected boolean requiresCustomMode() {
        // Allow previewing Themes/Colors gate cleanly via WndCustomizationBase prompt
        return true;
    }

    @Override
    protected int getPreferredMaxWidth() {
        return 340;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 268;
    }

    @Override
    public void update() {
        super.update();
        String now = ThemeManager.getTheme().themeId;
        if (lastThemeId != null && !now.equals(lastThemeId)) {
            lastThemeId = now;
            updatePreviewBanner();
        }
    }

    // =========================================================================
    // LIVE PREVIEW BANNER
    // =========================================================================

    private float addPreviewBanner(Component parent, float y, float cw) {
        float boxH = 38f;

        previewChrome = Chrome.get(Chrome.Type.WINDOW);
        previewChrome.x = padX();
        previewChrome.y = y;
        previewChrome.size(cw, boxH);
        parent.add(previewChrome);

        previewTitle = PixelScene.renderTextBlock("", 7);
        previewTitle.obeyGlobalCustomColor(false);
        previewTitle.setPos(padX() + 7, y + 6);
        parent.add(previewTitle);

        previewSample = PixelScene.renderTextBlock("Sample UI Text • 123", 6);
        previewSample.obeyGlobalCustomColor(false);
        previewSample.setPos(padX() + 7, y + 18);
        parent.add(previewSample);

        // Mini HP bar
        ColorBlock hpBg = new ColorBlock(Math.min(54, cw * 0.35f), 4, 0xFF441111);
        hpBg.x = padX() + 7;
        hpBg.y = y + boxH - 9;
        parent.add(hpBg);

        previewHpFill = new ColorBlock(hpBg.width() * 0.72f, 4, 0xFFCC2222);
        previewHpFill.x = hpBg.x;
        previewHpFill.y = hpBg.y;
        parent.add(previewHpFill);

        // Mini themed button preview on right side
        float btnW = isCompact() ? 38f : 50f;
        float btnH = 16f;
        previewBtn = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
        previewBtn.x = padX() + cw - btnW - 6;
        previewBtn.y = y + (boxH - btnH) / 2f;
        previewBtn.size(btnW, btnH);
        parent.add(previewBtn);

        RenderedTextBlock btnTxt = PixelScene.renderTextBlock("OK", 6);
        btnTxt.obeyGlobalCustomColor(false);
        btnTxt.setPos(
                previewBtn.x + (btnW - btnTxt.width()) / 2f,
                previewBtn.y + (btnH - btnTxt.height()) / 2f);
        PixelScene.align(btnTxt);
        parent.add(btnTxt);

        updatePreviewBanner();
        return y + boxH + 6;
    }

    private void updatePreviewBanner() {
        ThemeConfig theme = ThemeManager.getTheme();
        int customColor = SPDSettings.customMode() ? SPDSettings.customTextColor() : 0xFFFFFFFF;
        boolean defaultWhite = (customColor == 0xFFFFFFFF) || (customColor == 0x00FFFFFF);
        boolean wantsBlack = !defaultWhite && ((customColor & 0x00FFFFFF) == 0);

        if (previewChrome != null) {
            previewChrome.resetColor();
            if (!theme.isDefault()) {
                previewChrome.hardlight(theme.windowBg);
            }
        }
        if (previewBtn != null) {
            previewBtn.resetColor();
            if (!theme.isDefault()) {
                previewBtn.hardlight(theme.buttonBg);
            }
        }
        if (previewHpFill != null) {
            previewHpFill.color(theme.isDefault() ? 0xFFCC2222 : (0xFF000000 | (theme.hudHealthBar & 0x00FFFFFF)));
        }
        if (previewTitle != null) {
            String modeTag = ThemeManager.isAutoMode() ? " [Auto]" : "";
            previewTitle.text("Preview: " + theme.displayName + modeTag);
            previewTitle.hardlight(theme.isDefault() ? TITLE_COLOR : (theme.textTitle & 0x00FFFFFF));
        }
        if (previewSample != null) {
            if (wantsBlack) {
                previewSample.textFillColor(0xFF000000);
                previewSample.textBorderColor(0xFFFFFFFF);
                previewSample.hardlight(0xFFFFFFFF);
            } else if (!defaultWhite) {
                previewSample.textFillColor(0xFF000000 | (customColor & 0x00FFFFFF));
                previewSample.textBorderColor(0xFF000000);
                previewSample.hardlight(0xFFFFFFFF);
            } else {
                previewSample.textFillColor(null);
                previewSample.textBorderColor(0xFF000000);
                previewSample.hardlight(theme.isDefault() ? 0xFFFFFF : (theme.textPrimary & 0x00FFFFFF));
            }
        }
    }

    // =========================================================================
    // TAB 1: THEMES
    // =========================================================================

    private float buildThemesTab(Component content, float cw) {
        float y = 4f;
        y = addPreviewBanner(content, y, cw);

        // Seasonal Auto-Apply controls
        y = addSectionHeader(content, y, Icons.CALENDAR, "Seasonal Auto-Theme");
        y = addToggleRow(content, y, "Auto-Apply Seasonal Themes", "theme_auto_enabled", false,
                "When enabled, automatically switches to a matching global holiday theme by date (clears manual theme selection).",
                enabled -> {
                    ThemeManager.setAutoThemesEnabled(enabled);
                    if (enabled && SPDSettings.invertColors()) {
                        SPDSettings.invertColors(false);
                    }
                    lastThemeId = ThemeManager.getTheme().themeId;
                    rebuildContent();
                });

        if (ThemeManager.isAutoMode()) {
            y = addInfoBanner(content, y,
                    "Auto mode active -> Currently using: " + ThemeManager.getCurrentThemeName()
                            + (ThemeManager.isHolidayTheme()
                            ? " (" + ThemeManager.getHolidayDateRange(ThemeManager.getTheme().themeId) + ")"
                            : " (no holiday today)"),
                    0x88FF88);
        }

        String activeId = ThemeManager.getTheme().themeId;
        boolean autoActive = ThemeManager.isAutoMode();

        // Core Themes
        y = addSectionHeader(content, y, Icons.DISPLAY, "Core Themes");
        ThemeConfig[] coreThemes = ThemeManager.getCoreThemes();
        for (ThemeConfig theme : coreThemes) {
            boolean selected = !autoActive && theme.themeId.equals(activeId);
            y = addThemeCard(content, y, cw, theme, selected);
        }

        // Seasonal / Holiday Themes
        y = addSectionHeader(content, y, Icons.CALENDAR, "Seasonal Themes");
        ThemeConfig[] holidayThemes = ThemeManager.getHolidayThemes();
        for (ThemeConfig theme : holidayThemes) {
            boolean selected = !autoActive && theme.themeId.equals(activeId);
            y = addThemeCard(content, y, cw, theme, selected);
        }

        // Quick Auto button
        y = addButtonRow(content, y + 2,
                autoActive ? "Auto (Seasonal) [Active]" : "Use Auto (Seasonal) Theme",
                autoActive ? 0x44FF44 : 0xFFFFCC,
                () -> {
                    ThemeManager.setTheme("auto");
                    lastThemeId = ThemeManager.getTheme().themeId;
                    rebuildContent();
                });

        return y + 4;
    }

    private float addThemeCard(Component parent, float y, float cw, ThemeConfig theme, boolean selected) {
        float cardH = isCompact() ? 30f : 26f;

        StyledButton card = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "", 7) {
            @Override
            protected void onClick() {
                super.onClick();
                applySelectedTheme(theme);
            }
        };
        card.setRect(padX(), y, cw, cardH);
        if (selected) {
            card.alpha(1.0f);
        } else {
            card.alpha(0.85f);
        }
        parent.add(card);

        // Selected left highlight bar
        if (selected) {
            ColorBlock selBar = new ColorBlock(3, cardH - 4, 0xFF44FF44);
            selBar.x = padX() + 2;
            selBar.y = y + 2;
            parent.add(selBar);
        }

        // 3-dot palette swatch (window chrome, button, accent/title)
        int[] swatches = theme.getSwatchColors();
        float dotSize = 7f;
        float dotGap = 2f;
        float sx = padX() + 8f;
        float sy = y + (cardH - dotSize) / 2f;
        for (int i = 0; i < swatches.length; i++) {
            ColorBlock border = new ColorBlock(dotSize + 2, dotSize + 2, 0xFF111111);
            border.x = sx - 1;
            border.y = sy - 1;
            parent.add(border);

            ColorBlock dot = new ColorBlock(dotSize, dotSize, swatches[i]);
            dot.x = sx;
            dot.y = sy;
            parent.add(dot);
            sx += dotSize + dotGap;
        }

        float textX = sx + 4f;
        float textMaxW = Math.max(40f, cw - (textX - padX()) - (selected ? 26f : 6f));

        RenderedTextBlock nameTxt = PixelScene.renderTextBlock(theme.displayName, isCompact() ? 7 : 8);
        nameTxt.obeyGlobalCustomColor(false);
        nameTxt.hardlight(selected ? 0x44FF44 : 0xFFFFFF);
        if (nameTxt.width() > textMaxW) {
            nameTxt.maxWidth((int) textMaxW);
        }
        nameTxt.setPos(textX, y + 3);
        PixelScene.align(nameTxt);
        parent.add(nameTxt);

        String descStr = theme.description != null ? theme.description : "";
        if (theme.isHolidayTheme && descStr.isEmpty()) {
            descStr = ThemeManager.getHolidayDateRange(theme.themeId);
        }
        if (!descStr.isEmpty()) {
            RenderedTextBlock descTxt = PixelScene.renderTextBlock(descStr, 5);
            descTxt.obeyGlobalCustomColor(false);
            descTxt.hardlight(0xBBBBBB);
            descTxt.maxWidth((int) textMaxW);
            descTxt.setPos(textX, nameTxt.bottom() + 1);
            PixelScene.align(descTxt);
            parent.add(descTxt);
        }

        if (selected) {
            RenderedTextBlock badge = PixelScene.renderTextBlock("ON", 6);
            badge.obeyGlobalCustomColor(false);
            badge.hardlight(0x44FF44);
            badge.setPos(padX() + cw - badge.width() - 6, y + (cardH - badge.height()) / 2f);
            PixelScene.align(badge);
            parent.add(badge);
        }

        return y + cardH + 3;
    }

    private void applySelectedTheme(ThemeConfig theme) {
        if (theme == null) return;
        ThemeManager.setTheme(theme.themeId);
        if (SPDSettings.invertColors()) {
            SPDSettings.invertColors(false);
            Visual.setGlobalInvert(false);
        }
        lastThemeId = theme.themeId;
        PixelScene.applyThemeChanges();
        GameScene.updateFog();
        updateModifiedBadge();
        rebuildContent();
    }

    // =========================================================================
    // TAB 2: TEXT & COLORS
    // =========================================================================

    private float buildColorsTab(Component content, float cw) {
        float y = 4f;
        y = addPreviewBanner(content, y, cw);

        y = addSectionHeader(content, y, Icons.PREFS, "Global Text Color");

        int currentColor = SPDSettings.customTextColor();
        boolean isDefaultWhite = (currentColor == 0xFFFFFFFF) || (currentColor == 0x00FFFFFF);
        int activeIdx = -1;
        for (int i = 0; i < COLOR_VALUES.length; i++) {
            if (isDefaultWhite && COLOR_VALUES[i] == 0xFFFFFFFF) {
                activeIdx = i;
                break;
            }
            if (!isDefaultWhite && ((COLOR_VALUES[i] & 0x00FFFFFF) == (currentColor & 0x00FFFFFF))) {
                activeIdx = i;
                break;
            }
        }

        String hexNow = String.format(Locale.ROOT, "#%06X", currentColor & 0x00FFFFFF);
        y = addInfoBanner(content, y,
                "Current fill: " + (isDefaultWhite ? "Default White" : hexNow)
                        + "\nApplies live to all UI text blocks (keeps highlights intact).",
                0xCCCCCC);

        int cols = isCompact() ? 2 : 4;
        float gap = 3f;
        float cellW = (cw - gap * (cols - 1)) / (float) cols;
        int btnH = AccessibilityConstants.getButtonHeight();

        for (int i = 0; i < COLOR_NAMES.length; i++) {
            final int idx = i;
            final int color = COLOR_VALUES[i];
            int col = i % cols;
            int row = i / cols;
            float bx = padX() + col * (cellW + gap);
            float by = y + row * (btnH + gap);

            RedButton btn = new RedButton(COLOR_NAMES[i], isCompact() ? 6 : 7) {
                @Override
                protected void onClick() {
                    super.onClick();
                    SPDSettings.customTextColor(color);
                    updateModifiedBadge();
                    rebuildContent();
                }
            };
            btn.textObeyGlobalCustomColor(false);
            if (color == 0xFF000000) {
                btn.textFillColor(0xFF000000);
                btn.textBorderColor(0xFFFFFFFF);
                btn.textColor(0xFFFFFFFF);
            } else {
                btn.textColor(color);
            }
            btn.alpha(i == activeIdx ? 1.0f : 0.72f);
            btn.setRect(bx, by, cellW, btnH);
            content.add(btn);

            if (i == activeIdx) {
                ColorBlock underline = new ColorBlock(cellW - 4, 2, 0xFF44FF44);
                underline.x = bx + 2;
                underline.y = by + btnH - 2;
                content.add(underline);
            }
        }

        int rows = (COLOR_NAMES.length + cols - 1) / cols;
        y += rows * (btnH + gap) + 4;

        y = addButtonRow(content, y, "Custom RGB Color...", 0xFFFFCC, () -> {
            showModal(new WndColorPicker(SPDSettings.customTextColor(), argb -> {
                updateModifiedBadge();
                rebuildContent();
            }));
        });

        return y + 4;
    }

    // =========================================================================
    // TAB 3: EFFECTS & HUD
    // =========================================================================

    private float buildEffectsTab(Component content, float cw) {
        float y = 4f;
        y = addPreviewBanner(content, y, cw);

        y = addSectionHeader(content, y, Icons.TARGET, "Screen & Motion Effects");

        y = addToggleRow(content, y, "Invert All Colors", CustomizationKeys.INVERT_COLORS, false,
                "Inverts screen RGB colors for a dramatic alternate look. Fog of War remains dark to prevent blinding white areas.",
                value -> {
                    SPDSettings.invertColors(value);
                    Visual.setGlobalInvert(value);
                    GameScene.updateColorInversion();
                    GameScene.updateFog();
                });

        y = addToggleRow(content, y, "Reduce Motion", CustomizationKeys.REDUCE_MOTION, false,
                "Disables screen shake, camera shake, animated water drift, and title background scrolling for visual comfort.",
                value -> {
                    SPDSettings.put(CustomizationKeys.REDUCE_MOTION, value);
                    Camera.reduceMotion = value;
                    PixelScene.applyThemeChanges();
                });

        y = addFloatSliderRow(content, y, "Damage Flash Intensity", CustomizationKeys.FLASH_INTENSITY,
                0.0f, 1.0f, 0.05f, 1.0f, "0%", "100%",
                v -> Math.round(v * 100f) + "%",
                "Controls opacity of full-screen damage, healing, and lightning flashes (0% disables flashes).",
                v -> SPDSettings.put(CustomizationKeys.FLASH_INTENSITY, v));

        y = addSectionHeader(content, y, Icons.DISPLAY, "Dungeon & HUD Display");

        y = addFloatSliderRow(content, y, "Fog of War Opacity", CustomizationKeys.FOG_OPACITY,
                0.5f, 1.2f, 0.05f, 1.0f, "50%", "120%",
                v -> Math.round(v * 100f) + "%",
                "Adjusts darkness of visited and mapped dungeon tiles outside your hero's current field of view.",
                v -> {
                    SPDSettings.put(CustomizationKeys.FOG_OPACITY, v);
                    GameScene.updateFog();
                });

        y = addFloatSliderRow(content, y, "HUD Panel Opacity", CustomizationKeys.HUD_OPACITY,
                0.5f, 1.0f, 0.05f, 1.0f, "50%", "100%",
                v -> Math.round(v * 100f) + "%",
                "Adjusts translucency of Status Pane, Toolbar, and Inventory Pane backgrounds during gameplay.",
                v -> SPDSettings.put(CustomizationKeys.HUD_OPACITY, v));

        y = addToggleRow(content, y, "Floating Damage Numbers", CustomizationKeys.FLOATING_DAMAGE_TEXT, true,
                "Shows floating combat numbers and status popups above characters in the dungeon.",
                value -> SPDSettings.put(CustomizationKeys.FLOATING_DAMAGE_TEXT, value));

        return y + 4;
    }

    @Override
    protected void onResetDefaults() {
        Customizations.resetCategory(CustomizationKeys.CAT_VISUALS);
        SPDSettings.put("theme_auto_enabled", false);
        SPDSettings.put("theme_manual_override", "null");
        SPDSettings.invertColors(false);
        SPDSettings.customTextColor(0xFFFFFFFF);
        Visual.setGlobalInvert(false);
        Camera.reduceMotion = false;
        ThemeManager.setTheme("default");
        lastThemeId = ThemeManager.getTheme().themeId;
        PixelScene.applyThemeChanges();
        GameScene.updateColorInversion();
        GameScene.updateFog();
        rebuildContent();
    }
}
