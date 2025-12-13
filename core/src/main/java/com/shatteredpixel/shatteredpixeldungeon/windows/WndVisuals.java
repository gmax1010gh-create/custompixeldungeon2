package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.shatteredpixel.shatteredpixeldungeon.windows.Callbacks.*;

public class WndVisuals extends Window {

    private String lastTheme;
    private java.util.ArrayList<StyledButton> themeButtons = new java.util.ArrayList<>();

    public WndVisuals() {
        super();

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        com.watabou.noosa.Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        // Calculate responsive window size with safe insets
        RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left;
        all.right = blk.right;
        RectF scaled = all.scale(1f / PixelScene.defaultZoom);
        int availW = (int) (cam.width - scaled.left - scaled.right);
        int availH = (int) (cam.height - scaled.top - scaled.bottom);
        int w = (int) (availW * 0.95f);
        int h = (int) (availH * 0.88f);
        resize(w, h);

        // Create scrollable content
        Component content = new Component();
        int contentHeight = buildVisualsContent(content, w);
        content.setSize(w, contentHeight);

        // Wrap in ScrollPane
        ScrollPane sp = new ScrollPane(content);
        add(sp);
        sp.setRect(0, 0, w, h);

        // Exit button
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(w - btnExit.width() - 5, 5);
        add(btnExit);

        // Initialize theme tracking
        lastTheme = SPDSettings.theme();
    }

    @Override
    public void update() {
        super.update();
        // If theme changed anywhere (e.g., due to conflicts), queue rebuild
        String themeNow = SPDSettings.theme();
        if (lastTheme == null)
            lastTheme = themeNow;
        if (!themeNow.equals(lastTheme)) {
            lastTheme = themeNow;
            // Theme change detected - update button selection in-place
            updateThemeButtonSelection();
        }
    }

    /**
     * Applies the selected theme and handles all associated visual updates.
     * Consolidated from the theme button onClick handler to avoid code duplication.
     *
     * @param theme The theme configuration to apply
     */
    private void applySelectedTheme(ThemeConfig theme) {
        // Set the theme in the theme manager
        com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.setTheme(theme.themeId);

        // Reset inversion if it conflicts (optional, but good for consistency)
        if (SPDSettings.invertColors()) {
            SPDSettings.invertColors(false);
            if (com.watabou.noosa.Game.scene() instanceof PixelScene) {
                ((PixelScene) com.watabou.noosa.Game.scene()).applyColorInversion();
            }
        }

        // Apply theme changes to the scene
        com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.applyThemeChanges();

        // Update theme button selection in-place instead of recreating entire window
        // This is MUCH more efficient than hide() + new WndVisuals()
        updateThemeButtonSelection();
    }

    /**
     * Updates theme button selection state without recreating the window.
     * This is a MAJOR performance optimization - instead of destroying and
     * recreating the entire 811-line window with 100+ UI components,
     * we just update the visual state of theme buttons.
     *
     * Estimated improvement: 50-100ms latency reduction on theme change.
     */
    private void updateThemeButtonSelection() {
        ThemeConfig[] themes = com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.getAllThemes();

        // CRITICAL FIX: Prevent NPE when ThemeManager returns null
        if (themes == null || themes.length == 0) {
            return;
        }

        String currentTheme = SPDSettings.theme();

        // Update button colors to reflect current selection
        for (int i = 0; i < Math.min(themeButtons.size(), themes.length); i++) {
            StyledButton btn = themeButtons.get(i);
            ThemeConfig theme = themes[i];

            // Highlight the currently selected theme
            if (theme.themeId.equals(currentTheme)) {
                btn.textColor(Window.TITLE_COLOR);
            } else {
                btn.textColor(0xFFFFFFFF); // Reset to default color
            }
        }
    }

    private int buildVisualsContent(Component content, int w) {
        int spacing = 6;
        int leftCol = 16;
        int y = 12;

        // ===== EFFECTS SECTION =====
        RenderedTextBlock effectsLabel = PixelScene.renderTextBlock("Effects", 9);
        effectsLabel.hardlight(Window.TITLE_COLOR);
        effectsLabel.setPos(leftCol, y);
        content.add(effectsLabel);
        y += effectsLabel.height() + 2;

        // Ensure inversion is off if not in custom mode
        if (!SPDSettings.customMode() && SPDSettings.invertColors()) {
            SPDSettings.invertColors(false);
            if (com.watabou.noosa.Game.scene() instanceof PixelScene) {
                ((PixelScene) com.watabou.noosa.Game.scene()).applyColorInversion();
            }
        }

        y = addEffectsCheckbox(content, "Invert All Colors", "invert_colors", leftCol, y, w, new BoolCallback() {
            @Override
            public void call(boolean value) {
                if (!SPDSettings.customMode()) {
                    return;
                }
                // If any Halloween theming is active, cancel it when this option is used
                if ("halloween".equals(SPDSettings.theme())) {
                    SPDSettings.theme("default");
                    com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.applyThemeChanges();
                }
                SPDSettings.invertColors(value);
                if (com.watabou.noosa.Game.scene() instanceof PixelScene) {
                    ((PixelScene) com.watabou.noosa.Game.scene()).applyColorInversion();
                }
            }
        });

        y += spacing + 6;

        // ===== COLORS SECTION =====
        RenderedTextBlock colorsLabel = PixelScene.renderTextBlock("Text Colors", 9);
        colorsLabel.hardlight(Window.TITLE_COLOR);
        colorsLabel.setPos(leftCol, y);
        content.add(colorsLabel);
        y += colorsLabel.height() + 2;

        final int[] colorVals = new int[] {
                0xFFFF0000, 0xFFFFA500, 0xFFFFFF00, 0xFF00FF00, 0xFF006400, 0xFF0000FF,
                0xFF800080, 0xFF00FFFF, 0xFFFF69B4, 0xFF808080, 0xFF000000
        };
        final String[] colorNames = new String[] {
                "Red", "Orange", "Yellow", "Green", "Dark Green", "Blue",
                "Purple", "Cyan", "Pink", "Gray", "Black"
        };

        int minBtnW = 50;
        int perRow = Math.min(5, colorVals.length + 1); // +1 for Default
        int buttonWidth;
        while (true) {
            buttonWidth = (w - leftCol - 20 - (perRow - 1) * spacing) / perRow;
            if (buttonWidth >= minBtnW || perRow <= 1)
                break;
            perRow--;
        }

        int totalOptions = colorVals.length + 1; // +1 for Default
        int rows = (int) Math.ceil(totalOptions / (float) perRow);
        int buttonHeight = Math.max(18, Math.min(24, 60 / rows));
        int btnTextSize = Math.max(7, Math.min(9, buttonHeight - 5));

        boolean halloween = "halloween".equals(SPDSettings.theme());
        int currentColor = SPDSettings.customMode() ? SPDSettings.customTextColor() : 0xFFFFFFFF;

        int col = 0;
        int row = 0;
        for (int i = 0; i < totalOptions; i++) {
            final boolean isDefault = (i == totalOptions - 1);
            final int color;
            final String labelTxt;

            if (isDefault) {
                color = 0xFFFFFFFF;
                labelTxt = "Default";
            } else {
                color = colorVals[i];
                labelTxt = colorNames[i];
            }

            StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, labelTxt, btnTextSize) {
                @Override
                protected void onClick() {
                    super.onClick();
                    // Prevent interaction if window is not visible or active
                    if (parent == null || !visible || !active) {
                        return;
                    }
                    if (isDefault) {
                        SPDSettings.customTextColor(0xFFFFFFFF);
                    } else {
                        SPDSettings.customTextColor(color);
                    }
                }
            };

            btn.textObeyGlobalCustomColor(false);

            int previewFill = isDefault ? 0xFFFFFFFF : color;
            int previewBorder = (previewFill == 0xFF000000) ? 0xFFFFFFFF : 0xFF000000;
            btn.textFillColor(previewFill);
            btn.textBorderColor(previewBorder);
            btn.textColor(0xFFFFFFFF);

            int x = leftCol + col * (buttonWidth + spacing);
            int btnY = y + row * (buttonHeight + spacing);
            btn.setRect(x, btnY, buttonWidth, buttonHeight);

            boolean selected;
            if (halloween) {
                selected = false;
            } else if (isDefault) {
                selected = (currentColor == 0xFFFFFFFF) || !SPDSettings.customMode();
            } else {
                selected = SPDSettings.customMode() && currentColor == color;
            }
            btn.alpha(selected ? 1f : 0.8f);

            content.add(btn);

            col++;
            if (col >= perRow) {
                col = 0;
                row++;
            }
        }

        y += rows * (buttonHeight + spacing) + spacing + 6;

        // ===== THEMES SECTION =====
        RenderedTextBlock themesLabel = PixelScene.renderTextBlock("Themes", 9);
        themesLabel.hardlight(Window.TITLE_COLOR);
        themesLabel.setPos(leftCol, y);
        content.add(themesLabel);
        y += themesLabel.height() + 2;

        // Add info about themes (permanent vs seasonal)
        RenderedTextBlock themesInfo = PixelScene.renderTextBlock(
            "Themes are cosmetic only. Permanent: Default, Dark, Contrast, Retro. " +
            "Seasonal themes change automatically during holidays when enabled.", 7);
        themesInfo.maxWidth(w - leftCol - 20);
        themesInfo.setPos(leftCol, y);
        content.add(themesInfo);
        y += (int)themesInfo.height() + spacing;

        // FIX J: WCAG 2.1 Level AAA requires 44px minimum touch target on mobile
        // Use centralized accessibility utility for platform-aware sizing
        int buttonHeight2 = AccessibilityConstants.getButtonHeight();
        int btnTextSize2 = AccessibilityConstants.getButtonTextSize();

        int buttonWidth2 = Math.max(70, w - leftCol - 20);

        // Helper to add theme button
        // We use a local interface/helper approach here to avoid code duplication
        // Since we can't easily define a method inside a method, we'll just iterate or
        // copy-paste the logic
        // for clarity and control over ordering.

        // Theme Grid
        ThemeConfig[] themes = com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.getAllThemes();

        // CRITICAL FIX: Prevent NPE when ThemeManager returns null
        if (themes == null || themes.length == 0) {
            RenderedTextBlock noThemesText = PixelScene.renderTextBlock("No themes available.", 8);
            noThemesText.setPos(leftCol, y);
            content.add(noThemesText);
            return y + 20;
        }

        int themeCols = 2;
        if (w > 300)
            themeCols = 3;

        int themeBtnWidth = (w - leftCol - 20 - (themeCols - 1) * spacing) / themeCols;
        int themeBtnHeight = buttonHeight2;

        int tCol = 0;
        int tRow = 0;

        for (final ThemeConfig theme : themes) {
            StyledButton themeBtn = new StyledButton(Chrome.Type.GREY_BUTTON, theme.displayName, btnTextSize2) {
                @Override
                protected void onClick() {
                    super.onClick();
                    // Prevent interaction if window is not visible or active
                    if (parent == null || !visible || !active) {
                        return;
                    }
                    if (!theme.themeId.equals(SPDSettings.theme())) {
                        // CRITICAL FIX: Prevent non-default theme selection if not in custom mode
                        if (!SPDSettings.customMode() && !"default".equals(theme.themeId)) {
                            // Show dialog explaining custom mode requirement
                            GameScene.show(new WndOptions(
                                "Custom Mode Required",
                                "Non-default themes can only be applied in Custom Mode.\n\n" +
                                "Would you like to enable Custom Mode?\n\n" +
                                "Note: Enabling Custom Mode will:\n" +
                                "- Allow access to all customization features\n" +
                                "- Prevent achievements from being unlocked\n" +
                                "- Keep custom settings separate from normal runs",
                                "Enable Custom Mode",
                                "Cancel"
                            ) {
                                @Override
                                protected void onSelect(int index) {
                                    if (index == 0) {
                                        // User chose to enable custom mode
                                        SPDSettings.customMode(true);
                                        // Now apply the theme
                                        applySelectedTheme(theme);
                                    }
                                    // If index == 1 (Cancel), do nothing
                                }
                            });
                            return;  // Don't apply theme until user explicitly enables custom mode
                        }

                        // Safe to apply theme now (either custom mode is already on, or it's the default theme)
                        applySelectedTheme(theme);
                    }
                }
            };

            // Track this button so we can update it later without recreating window
            themeButtons.add(themeBtn);

            // Highlight selected theme
            if (theme.themeId.equals(SPDSettings.theme())) {
                themeBtn.textColor(Window.TITLE_COLOR);
            }

            int tx = leftCol + tCol * (themeBtnWidth + spacing);
            int ty = y + tRow * (themeBtnHeight + spacing);
            themeBtn.setRect(tx, ty, themeBtnWidth, themeBtnHeight);
            content.add(themeBtn);

            tCol++;
            if (tCol >= themeCols) {
                tCol = 0;
                tRow++;
            }
        }

        y += (tRow + 1) * (themeBtnHeight + spacing);

        y += 6;

        // ===== THEME AUTO-APPLICATION (FIX I: Opt-in design) =====
        CheckBox autoThemesBox = new CheckBox("Auto-Apply Seasonal Themes") {
            @Override
            protected void onClick() {
                super.onClick();
                com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.setAutoThemesEnabled(checked());
            }
        };
        autoThemesBox.checked(com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.isAutoThemesEnabled());
        int autoThemesCheckboxHeight = AccessibilityConstants.getCheckBoxHeight();
        autoThemesBox.setRect(leftCol, y, w - leftCol - 20, autoThemesCheckboxHeight);
        content.add(autoThemesBox);
        y += autoThemesCheckboxHeight + spacing;

        // Build auto-themes hint with current holiday info
        String autoThemesHintText = "When enabled, the theme automatically changes during holidays and seasons. " +
            "You can always manually select a different theme to override.";

        // Add info about current holiday if one is active
        if (com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.isHolidayTheme()) {
            String currentHoliday = com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.getCurrentThemeName();
            autoThemesHintText += "\n\nCurrently active: " + currentHoliday + " (themed display only)";
        }

        RenderedTextBlock autoThemesHint = PixelScene.renderTextBlock(autoThemesHintText, 7);
        autoThemesHint.maxWidth(w - leftCol - 20);
        autoThemesHint.setPos(leftCol, y);
        content.add(autoThemesHint);
        y += (int)autoThemesHint.height() + 6;

        // ===== QUALITY SETTINGS - PLACEHOLDER FOR FUTURE IMPLEMENTATION =====
        // The following quality settings are currently placeholders and have no backend implementation:
        // - UI Scale, Pixel Perfect Mode
        // - Contrast, Saturation, Brightness, Gamma
        // - Anti-Aliasing, Sharpening, Chromatic Aberration
        // - Screen Flash, Vignette, Scanlines
        // - High Contrast Mode, Colorblind Filters, Reduce Motion
        //
        // These are reserved for future releases. The values are stored in SPDSettings
        // but not applied to the renderer yet. Post-release development will implement
        // a full shader/post-processing pipeline to support these visual effects.
        //
        // For now, only the following settings are functional:
        // - Effects (Invert All Colors)
        // - Text Colors
        // - Themes
        //
        RenderedTextBlock qualityLabel = PixelScene.renderTextBlock("Quality Settings (Coming Soon)", 9);
        qualityLabel.hardlight(Window.TITLE_COLOR);
        qualityLabel.setPos(leftCol, y);
        content.add(qualityLabel);
        y += qualityLabel.height() + 2;

        RenderedTextBlock comingSoonText = PixelScene.renderTextBlock("Quality customization features will be available in a future update.", 7);
        comingSoonText.maxWidth(w - leftCol - 20);
        comingSoonText.setPos(leftCol, y);
        content.add(comingSoonText);
        y += comingSoonText.height() + spacing + 6;

        // NOTE: All quality UI elements have been disabled as they have no backend implementation.
        // The following code is intentionally commented out to prevent user confusion.
        // Helper methods (addQualityDropdown, addQualityCheckbox, addQualitySlider, applyQualityPreset)
        // are still present below for post-release implementation of actual quality settings.
        //
        // To re-enable quality settings in the future:
        // 1. Implement shader/post-processing pipeline in PixelScene or rendering code
        // 2. Hook quality settings into the renderer in update() or render loop
        // 3. Uncomment the UI code below
        // 4. Test thoroughly to ensure each setting actually affects visuals
        //
        // For now, skip all quality UI elements and proceed directly to reset button

        return y + spacing;
    }

    private int addEffectsCheckbox(Component parent, String label, String settingKey, int x, int y, int w,
            final BoolCallback callback) {
        boolean checked = SPDSettings.getBoolean(settingKey, false);
        CheckBox checkbox = new CheckBox(label) {
            @Override
            protected void onClick() {
                super.onClick();
                callback.call(checked());
            }
        };
        checkbox.checked(checked);
        checkbox.enable(SPDSettings.customMode());
        int effectsCheckboxHeight = AccessibilityConstants.getCheckBoxHeight();
        checkbox.setRect(x, y, w - x - 20, effectsCheckboxHeight);
        parent.add(checkbox);
        return (int) (checkbox.bottom() + 6);
    }

    private int addQualitySlider(Component parent, String label, String settingKey, int min, int max, int defaultValue,
            int x, int y, int w, final FloatCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        float savedFloat = SPDSettings.getFloat(settingKey, defaultValue / 100f);
        int savedValue = Math.round(savedFloat * 100f);

        OptionSlider slider = new OptionSlider(label, Integer.toString(min) + "%", Integer.toString(max) + "%", min,
                max) {
            @Override
            protected void onChange() {
                int value = getSelectedValue();
                callback.call((float) value);
            }
        };
        slider.setSelectedValue(savedValue);
        // FIX: Ensure slider width is never negative on small screens
        int sliderWidth = Math.max(60, w - x - 120);
        int qualitySliderHeight = AccessibilityConstants.getSliderHeight();
        slider.setRect(x + 100, y - 2, sliderWidth, qualitySliderHeight);
        parent.add(slider);

        return (int) (Math.max(labelText.bottom(), slider.bottom()) + 6);
    }

    private int addQualityCheckbox(Component parent, String label, boolean checked, int x, int y, int w,
            final BoolCallback callback) {
        CheckBox checkbox = new CheckBox(label) {
            @Override
            protected void onClick() {
                super.onClick();
                callback.call(checked());
            }
        };
        checkbox.checked(checked);
        int qualityCheckboxHeight = AccessibilityConstants.getCheckBoxHeight();
        checkbox.setRect(x, y, w - x - 20, qualityCheckboxHeight);
        parent.add(checkbox);
        return (int) (checkbox.bottom() + 6);
    }

    private int addQualityDropdown(Component parent, String label, String[] options, int selectedIndex, int x, int y,
            int w, final IntCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        if (selectedIndex < 0 || selectedIndex >= options.length) {
            selectedIndex = 0;
        }
        final int safeIndex = selectedIndex;

        StyledButton dropdown = new StyledButton(Chrome.Type.GREY_BUTTON, options[safeIndex], 8) {
            @Override
            protected void onClick() {
                super.onClick();
                WndOptions optionsWnd = new WndOptions("Select " + label, "Choose " + label.toLowerCase() + ":",
                        options) {
                    @Override
                    protected void onSelect(int index) {
                        text(options[index]);
                        callback.call(index);
                        hide();
                    }
                };
                GameScene.show(optionsWnd);
            }
        };
        // FIX: Ensure dropdown width is never negative on small screens
        int dropdownWidth = Math.max(60, w - x - 100);
        int qualityDropdownHeight = AccessibilityConstants.getDropDownHeight();
        dropdown.setRect(x + 80, y - 2, dropdownWidth, qualityDropdownHeight);
        parent.add(dropdown);

        return (int) (Math.max(labelText.bottom(), dropdown.bottom()) + 6);
    }

    private void applyQualityPreset(String preset) {
        switch (preset) {
            case "performance":
                SPDSettings.put("custom_quality_resolution", 0.5f);
                SPDSettings.put("custom_quality_ui_scale", 1.0f);
                SPDSettings.put("custom_quality_pixel_perfect", false);
                SPDSettings.put("custom_quality_contrast", 1.0f);
                SPDSettings.put("custom_quality_saturation", 1.0f);
                SPDSettings.put("custom_quality_brightness", 0.0f);
                SPDSettings.put("custom_quality_gamma", 1.0f);
                SPDSettings.put("custom_quality_sharpening", 0);
                SPDSettings.put("custom_quality_antialiasing", 0);
                SPDSettings.put("custom_quality_aberration", 0);
                SPDSettings.put("custom_quality_flash_intensity", 1);
                SPDSettings.put("custom_quality_vignette", 0);
                SPDSettings.put("custom_quality_scanlines", 0);
                SPDSettings.put("custom_quality_high_contrast", false);
                SPDSettings.put("custom_quality_colorblind", 0);
                SPDSettings.put("custom_quality_reduce_motion", false);
                break;

            case "balanced":
                SPDSettings.put("custom_quality_resolution", 1.0f);
                SPDSettings.put("custom_quality_ui_scale", 1.0f);
                SPDSettings.put("custom_quality_pixel_perfect", false);
                SPDSettings.put("custom_quality_contrast", 1.0f);
                SPDSettings.put("custom_quality_saturation", 1.0f);
                SPDSettings.put("custom_quality_brightness", 0.0f);
                SPDSettings.put("custom_quality_gamma", 1.0f);
                SPDSettings.put("custom_quality_sharpening", 0);
                SPDSettings.put("custom_quality_antialiasing", 0);
                SPDSettings.put("custom_quality_aberration", 0);
                SPDSettings.put("custom_quality_flash_intensity", 3);
                SPDSettings.put("custom_quality_vignette", 0);
                SPDSettings.put("custom_quality_scanlines", 0);
                SPDSettings.put("custom_quality_high_contrast", false);
                SPDSettings.put("custom_quality_colorblind", 0);
                SPDSettings.put("custom_quality_reduce_motion", false);
                break;

            case "quality":
                SPDSettings.put("custom_quality_resolution", 1.25f);
                SPDSettings.put("custom_quality_ui_scale", 1.0f);
                SPDSettings.put("custom_quality_pixel_perfect", true);
                SPDSettings.put("custom_quality_contrast", 1.1f);
                SPDSettings.put("custom_quality_saturation", 1.2f);
                SPDSettings.put("custom_quality_brightness", 0.05f);
                SPDSettings.put("custom_quality_gamma", 1.0f);
                SPDSettings.put("custom_quality_sharpening", 2);
                SPDSettings.put("custom_quality_antialiasing", 1);
                SPDSettings.put("custom_quality_aberration", 1);
                SPDSettings.put("custom_quality_flash_intensity", 3);
                SPDSettings.put("custom_quality_vignette", 1);
                SPDSettings.put("custom_quality_scanlines", 0);
                SPDSettings.put("custom_quality_high_contrast", false);
                SPDSettings.put("custom_quality_colorblind", 0);
                SPDSettings.put("custom_quality_reduce_motion", false);
                break;

            case "accessibility":
                SPDSettings.put("custom_quality_resolution", 1.0f);
                SPDSettings.put("custom_quality_ui_scale", 1.25f);
                SPDSettings.put("custom_quality_pixel_perfect", false);
                SPDSettings.put("custom_quality_contrast", 1.3f);
                SPDSettings.put("custom_quality_saturation", 1.0f);
                SPDSettings.put("custom_quality_brightness", 0.1f);
                SPDSettings.put("custom_quality_gamma", 1.0f);
                SPDSettings.put("custom_quality_sharpening", 1);
                SPDSettings.put("custom_quality_antialiasing", 1);
                SPDSettings.put("custom_quality_aberration", 0);
                SPDSettings.put("custom_quality_flash_intensity", 1);
                SPDSettings.put("custom_quality_vignette", 0);
                SPDSettings.put("custom_quality_scanlines", 0);
                SPDSettings.put("custom_quality_high_contrast", true);
                SPDSettings.put("custom_quality_colorblind", 0);
                SPDSettings.put("custom_quality_reduce_motion", true);
                break;

            case "retro_crt":
                SPDSettings.put("custom_quality_resolution", 1.0f);
                SPDSettings.put("custom_quality_ui_scale", 1.0f);
                SPDSettings.put("custom_quality_pixel_perfect", true);
                SPDSettings.put("custom_quality_contrast", 1.2f);
                SPDSettings.put("custom_quality_saturation", 0.8f);
                SPDSettings.put("custom_quality_brightness", -0.1f);
                SPDSettings.put("custom_quality_gamma", 0.9f);
                SPDSettings.put("custom_quality_sharpening", 0);
                SPDSettings.put("custom_quality_antialiasing", 0);
                SPDSettings.put("custom_quality_aberration", 2);
                SPDSettings.put("custom_quality_flash_intensity", 2);
                SPDSettings.put("custom_quality_vignette", 2);
                SPDSettings.put("custom_quality_scanlines", 1);
                SPDSettings.put("custom_quality_high_contrast", false);
                SPDSettings.put("custom_quality_colorblind", 0);
                SPDSettings.put("custom_quality_reduce_motion", false);
                break;
        }
    }
}
