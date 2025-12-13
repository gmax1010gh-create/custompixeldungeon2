package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.Camera;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.noosa.ui.Component;
import com.watabou.noosa.Group;

public class WndAudio extends Window {
    public WndAudio() {
        super();

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        com.watabou.noosa.Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left; all.right = blk.right;
        RectF scaled = all.scale(1f/PixelScene.defaultZoom);
        int availW = (int)(cam.width - scaled.left - scaled.right);
        int availH = (int)(cam.height - scaled.top - scaled.bottom);
        int w = (int)(availW * 0.95f);
        int h = (int)(availH * 0.88f);
        resize(w, h);

        // Create content container
        Component content = new Component();
        int contentHeight = buildAudioContent(content, w);
        content.setSize(w, contentHeight);

        // Wrap in ScrollPane if needed
        com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane sp = new com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane(content);
        add(sp);
        sp.setRect(0, 0, w, h - 20);

        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(w - btnExit.width() - 5, 5);
        add(btnExit);
    }

    private int buildAudioContent(Component content, int w) {
        int spacing = 6;
        int leftCol = 16;
        int y = 12;

        // ===== CUSTOM MODE GATE =====
        // FIX: Enforce custom mode isolation at frontend to prevent user confusion
        if (!SPDSettings.customMode()) {
            RenderedTextBlock warning = PixelScene.renderTextBlock(
                "Enable Custom Mode to modify audio settings.", 8);
            warning.setPos(leftCol, y);
            content.add(warning);
            return y + 20;
        }

        // Title
        RenderedTextBlock title = PixelScene.renderTextBlock("Audio Settings", 9);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos(leftCol, y);
        content.add(title);
        y += title.height() + 8;

        // Master Volume Slider
        y = addAudioSlider(content, "Master Volume", "custom_audio_master_volume", 0, 100, 100, leftCol, y, w, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_audio_master_volume", value / 100f);
                // Apply to audio system when implemented
            }
        });

        // Music Volume Slider
        y = addAudioSlider(content, "Music Volume", "custom_audio_music_volume", 0, 100, 100, leftCol, y, w, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_audio_music_volume", value / 100f);
                // Apply to audio system when implemented
            }
        });

        // SFX Volume Slider
        y = addAudioSlider(content, "Sound Effects Volume", "custom_audio_sfx_volume", 0, 100, 100, leftCol, y, w, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_audio_sfx_volume", value / 100f);
                // Apply to audio system when implemented
            }
        });

        // UI Sound Effects Toggle
        y += spacing;
        CheckBox uiSoundsBox = new CheckBox("UI Sound Effects") {
            @Override
            protected void onClick() {
                super.onClick();
                SPDSettings.put("custom_audio_ui_sounds", checked());
            }
        };
        uiSoundsBox.checked(SPDSettings.getBoolean("custom_audio_ui_sounds", true));
        int checkboxHeight = AccessibilityConstants.getCheckBoxHeight();
        uiSoundsBox.setRect(leftCol, y, w - leftCol - 20, checkboxHeight);
        content.add(uiSoundsBox);
        y += checkboxHeight + spacing;

        // Mute All Toggle
        CheckBox muteAllBox = new CheckBox("Mute All") {
            @Override
            protected void onClick() {
                super.onClick();
                SPDSettings.put("custom_audio_mute_all", checked());
            }
        };
        muteAllBox.checked(SPDSettings.getBoolean("custom_audio_mute_all", false));
        muteAllBox.setRect(leftCol, y, w - leftCol - 20, checkboxHeight);
        content.add(muteAllBox);
        y += checkboxHeight + spacing;

        // Reset to Defaults Button (WCAG 2.1 AAA: platform-aware sizing)
        int buttonHeight = AccessibilityConstants.getButtonHeight();
        int buttonTextSize = AccessibilityConstants.getButtonTextSize();
        RedButton resetBtn = new RedButton("Reset to Defaults", buttonTextSize) {
            @Override
            protected void onClick() {
                SPDSettings.put("custom_audio_master_volume", 1.0f);
                SPDSettings.put("custom_audio_music_volume", 1.0f);
                SPDSettings.put("custom_audio_sfx_volume", 1.0f);
                SPDSettings.put("custom_audio_ui_sounds", true);
                SPDSettings.put("custom_audio_mute_all", false);

                // FIX WA-1: Settings are saved when window closes

                // Refresh window
                hide();
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(new WndAudio());
            }
        };
        resetBtn.setRect(leftCol, y, w - leftCol - 20, buttonHeight);
        content.add(resetBtn);
        y += buttonHeight + spacing;

        return y;
    }

    private int addAudioSlider(Component parent, String label, String settingKey, int min, int max, int defaultValue, int x, int y, int w, final IntCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        float savedValue = SPDSettings.getFloat(settingKey, defaultValue / 100f);
        int savedIntValue = Math.round(savedValue * 100f);

        // WCAG 2.1 AAA: Platform-aware slider height
        int sliderHeight = AccessibilityConstants.getSliderHeight();

        OptionSlider slider = new OptionSlider(
                label, Integer.toString(min) + "%", Integer.toString(max) + "%", min, max) {
            @Override
            protected void onChange() {
                int value = getSelectedValue();
                callback.call(value);
            }
        };
        slider.setSelectedValue(savedIntValue);
        slider.setRect(x + 70, y, w - x - 90, sliderHeight);
        parent.add(slider);

        return (int)(Math.max(labelText.bottom(), slider.bottom()) + 6);
    }

    private interface IntCallback {
        void call(int value);
    }
}
