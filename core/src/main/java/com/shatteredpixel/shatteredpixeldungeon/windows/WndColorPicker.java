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

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.Locale;

/**
 * Interactive RGB Color Picker modal for custom text color.
 * Features live swatch preview, hex readout, sample text with automatic outline contrast,
 * 0-255 R/G/B sliders, and Apply / Reset to White actions.
 */
public class WndColorPicker extends WndCustomizationBase {

    public interface ColorListener {
        void onColorApplied(int argb);
    }

    private int r;
    private int g;
    private int b;
    private final ColorListener listener;

    private ColorBlock swatch;
    private RenderedTextBlock hexText;
    private RenderedTextBlock sampleText;
    private OptionSlider sliderR;
    private OptionSlider sliderG;
    private OptionSlider sliderB;
    private RenderedTextBlock valR;
    private RenderedTextBlock valG;
    private RenderedTextBlock valB;

    public WndColorPicker() {
        this(SPDSettings.customTextColor(), null);
    }

    public WndColorPicker(int initialColor, ColorListener listener) {
        super("Custom Text Color", Icons.DISPLAY);
        this.listener = listener;
        int rgb = initialColor & 0x00FFFFFF;
        this.r = (rgb >> 16) & 0xFF;
        this.g = (rgb >> 8) & 0xFF;
        this.b = rgb & 0xFF;
        initUI();
    }

    @Override
    protected boolean requiresCustomMode() {
        return false;
    }

    @Override
    protected String getResetButtonLabel() {
        return "White";
    }

    @Override
    protected int getPreferredMaxWidth() {
        return 240;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 230;
    }

    @Override
    protected int getModifiedCount() {
        int argb = currentArgb();
        return (argb != 0xFFFFFFFF) ? 1 : 0;
    }

    private int currentArgb() {
        return 0xFF000000 | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private boolean isDarkColor() {
        // Perceived luminance (BT.601)
        float lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
        return lum < 0.25f;
    }

    @Override
    protected float buildSingleContent(Component content, float cw) {
        float y = 4f;

        // ===== LIVE PREVIEW CARD =====
        float cardH = 38f;
        ColorBlock cardBg = new ColorBlock(cw, cardH, 0xCC181822);
        cardBg.x = padX();
        cardBg.y = y;
        content.add(cardBg);

        ColorBlock cardBorder = new ColorBlock(cw, 1, COLOR_DIVIDER);
        cardBorder.x = padX();
        cardBorder.y = y + cardH - 1;
        content.add(cardBorder);

        swatch = new ColorBlock(24, 24, currentArgb());
        swatch.x = padX() + 6;
        swatch.y = y + (cardH - 24) / 2f;
        content.add(swatch);

        ColorBlock swatchOutline = new ColorBlock(26, 1, 0xFFAAAAAA);
        swatchOutline.x = swatch.x - 1;
        swatchOutline.y = swatch.y - 1;
        content.add(swatchOutline);

        float textX = swatch.x + 32;
        hexText = PixelScene.renderTextBlock("", 8);
        hexText.obeyGlobalCustomColor(false);
        hexText.setPos(textX, y + 6);
        content.add(hexText);

        sampleText = PixelScene.renderTextBlock("Sample Text 123", isCompact() ? 7 : 8);
        sampleText.obeyGlobalCustomColor(false);
        sampleText.setPos(textX, y + 20);
        content.add(sampleText);

        y += cardH + 8;

        // ===== R / G / B SLIDERS =====
        y = addChannelSlider(content, y, cw, "Red", 0xFFFF6666, r, val -> {
            r = val;
            updatePreview();
        }, true, false, false);

        y = addChannelSlider(content, y, cw, "Green", 0xFF66FF66, g, val -> {
            g = val;
            updatePreview();
        }, false, true, false);

        y = addChannelSlider(content, y, cw, "Blue", 0xFF66AAFF, b, val -> {
            b = val;
            updatePreview();
        }, false, false, true);

        // Quick preset swatches row
        y = addSectionHeader(content, y + 2, "Quick Picks");
        String[] names = { "Gold", "Cyan", "Rose", "Mint", "Slate", "White" };
        final int[] vals = { 0xFFFFDD44, 0xFF44EEFF, 0xFFFF66AA, 0xFF66FFAA, 0xFF99AACC, 0xFFFFFFFF };
        y = addButtonGrid(content, y, names, -1, 3, 3, idx -> {
            int c = vals[idx];
            r = (c >> 16) & 0xFF;
            g = (c >> 8) & 0xFF;
            b = c & 0xFF;
            syncSliders();
            updatePreview();
        });

        // Apply button
        int btnH = AccessibilityConstants.getButtonHeight();
        RedButton applyBtn = new RedButton("Apply Color", AccessibilityConstants.getButtonTextSize()) {
            @Override
            protected void onClick() {
                super.onClick();
                int argb = currentArgb();
                SPDSettings.customTextColor(argb);
                if (listener != null) {
                    listener.onColorApplied(argb);
                }
                hide();
            }
        };
        applyBtn.textColor(0x44FF44);
        applyBtn.setRect(padX(), y + 2, cw, btnH);
        content.add(applyBtn);

        updatePreview();
        return applyBtn.bottom() + 6;
    }

    private float addChannelSlider(Component parent, float y, float cw, String label, int labelColor,
            int initialVal, IntConsumer onChange, boolean isR, boolean isG, boolean isB) {
        RenderedTextBlock nameLbl = PixelScene.renderTextBlock(label, 7);
        nameLbl.obeyGlobalCustomColor(false);
        nameLbl.hardlight(labelColor);
        nameLbl.setPos(padX(), y);
        PixelScene.align(nameLbl);
        parent.add(nameLbl);

        RenderedTextBlock valLbl = PixelScene.renderTextBlock(String.valueOf(initialVal), 7);
        valLbl.obeyGlobalCustomColor(false);
        valLbl.setPos(padX() + cw - valLbl.width(), y);
        PixelScene.align(valLbl);
        parent.add(valLbl);

        y = nameLbl.bottom() + 1;

        OptionSlider slider = new OptionSlider("", "0", "255", 0, 255, OptionSlider.SliderType.NONE) {
            @Override
            protected void onChange() {
                onChange.accept(getSelectedValue());
            }
        };
        slider.setLiveValueListener(v -> {
            valLbl.text(String.valueOf(v));
            valLbl.setPos(padX() + cw - valLbl.width(), nameLbl.top());
            PixelScene.align(valLbl);
            onChange.accept(v);
        });
        slider.setRect(padX(), y, cw, isCompact() ? 18f : 17f);
        slider.setSelectedValue(initialVal);
        parent.add(slider);

        if (isR) {
            sliderR = slider;
            valR = valLbl;
        } else if (isG) {
            sliderG = slider;
            valG = valLbl;
        } else if (isB) {
            sliderB = slider;
            valB = valLbl;
        }

        return slider.bottom() + 5;
    }

    private void syncSliders() {
        if (sliderR != null) sliderR.setSelectedValue(r);
        if (sliderG != null) sliderG.setSelectedValue(g);
        if (sliderB != null) sliderB.setSelectedValue(b);
    }

    private void updatePreview() {
        int argb = currentArgb();
        if (swatch != null) {
            swatch.color(argb);
        }
        if (hexText != null) {
            hexText.text(String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b));
            hexText.hardlight(0xFFFFFF);
        }
        if (sampleText != null) {
            sampleText.textFillColor(argb);
            sampleText.textBorderColor(isDarkColor() ? 0xFFFFFFFF : 0xFF000000);
            sampleText.hardlight(0xFFFFFFFF);
        }
        updateModifiedBadge();
    }

    @Override
    protected void onResetDefaults() {
        r = 255;
        g = 255;
        b = 255;
        syncSliders();
        updatePreview();
        SPDSettings.customTextColor(0xFFFFFFFF);
        if (listener != null) {
            listener.onColorApplied(0xFFFFFFFF);
        }
    }
}