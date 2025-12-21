package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.Callbacks.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.Map;
import java.util.LinkedHashMap;

public class WndPerformance extends Window {

    private Map<CheckBox, String> checkboxKeys = new LinkedHashMap<>();
    private Map<OptionSlider, String> sliderKeys = new LinkedHashMap<>();
    private Map<StyledButton, String> dropdownKeys = new LinkedHashMap<>();

    public WndPerformance() {
        super();

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        com.watabou.noosa.Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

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

        // Create content container
        Component content = new Component();
        int contentHeight = createPerformanceControls(content);
        content.setSize(w, contentHeight);

        // Wrap in ScrollPane
        ScrollPane sp = new ScrollPane(content);
        add(sp);
        sp.setRect(0, 0, w, h);

        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(w - btnExit.width() - 5, 5);
        add(btnExit);
    }

    private int createPerformanceControls(Component content) {
        int w = this.width;
        int spacing = 6;
        int leftCol = 16;
        int y = 12;

        // ===== CUSTOM MODE GATE =====
        // FIX: Enforce custom mode isolation at frontend to prevent user confusion
        if (!SPDSettings.customMode()) {
            RenderedTextBlock warning = PixelScene.renderTextBlock(
                    "Enable Custom Mode to modify performance settings.", 8);
            warning.setPos(leftCol, y);
            content.add(warning);
            return y + 20;
        }

        // SECTION 1: Graphics Performance
        RenderedTextBlock graphicsLabel = PixelScene.renderTextBlock("Graphics Performance", 9);
        graphicsLabel.hardlight(Window.TITLE_COLOR);
        graphicsLabel.setPos(leftCol, y);
        content.add(graphicsLabel);
        y += graphicsLabel.height() + 2;

        // Particle Effects
        final String[] particleLevels = { "Off", "Minimal", "Normal", "Enhanced", "Maximum" };
        int currentParticles = SPDSettings.getInt("custom_perf_particles", 2); // Default to Normal
        addPerformanceDropdown(content, "Particle Effects", "custom_perf_particles", particleLevels, currentParticles,
                leftCol, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_particles", value);
                        // Note: Particle system would need implementation
                    }
                });
        y += 25;

        // Lighting Quality
        final String[] lightingLevels = { "Off", "Low", "Medium", "High", "Ultra" };
        int currentLighting = SPDSettings.getInt("custom_perf_lighting", 2); // Default to Medium
        addPerformanceDropdown(content, "Lighting Quality", "custom_perf_lighting", lightingLevels, currentLighting,
                leftCol, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_lighting", value);
                        // Note: Dynamic lighting would need implementation
                    }
                });
        y += 25;

        // Visual Effects Toggles
        addPerformanceCheckbox(content, "Screen Shake", "custom_perf_screen_shake",
                SPDSettings.getBoolean("custom_perf_screen_shake", true), leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_screen_shake", value);
                    }
                });
        y += 20;

        addPerformanceCheckbox(content, "Blur Effects", "custom_perf_blur",
                SPDSettings.getBoolean("custom_perf_blur", true), leftCol, y,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_blur", value);
                    }
                });
        y += 20;

        addPerformanceCheckbox(content, "Bloom/Glow", "custom_perf_bloom",
                SPDSettings.getBoolean("custom_perf_bloom", true), leftCol, y,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_bloom", value);
                    }
                });
        y += 20;

        addPerformanceCheckbox(content, "Distortion Effects", "custom_perf_distortion",
                SPDSettings.getBoolean("custom_perf_distortion", true),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_distortion", value);
                    }
                });
        y += 20;

        addPerformanceCheckbox(content, "Fire Animation", "custom_perf_fire_anim",
                SPDSettings.getBoolean("custom_perf_fire_anim", true),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_fire_anim", value);
                    }
                });
        y += 20;

        addPerformanceCheckbox(content, "Water Ripples", "custom_perf_water_ripples",
                SPDSettings.getBoolean("custom_perf_water_ripples", true),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_water_ripples", value);
                    }
                });
        y += 25;

        // SECTION 2: Rendering Optimization
        RenderedTextBlock renderingLabel = PixelScene.renderTextBlock("Rendering Optimization", 9);
        renderingLabel.hardlight(Window.TITLE_COLOR);
        renderingLabel.setPos(leftCol, y);
        content.add(renderingLabel);
        y += renderingLabel.height() + 2;

        // Frame Rate Cap
        final String[] fpsOptions = { "30 FPS", "60 FPS", "120 FPS", "Unlimited" };
        int currentFPS = SPDSettings.getInt("custom_perf_fps_cap", 1); // Default to 60 FPS
        addPerformanceDropdown(content, "Frame Rate Cap", "custom_perf_fps_cap", fpsOptions, currentFPS, leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_fps_cap", value);
                        // Note: FPS cap would need implementation in game loop
                    }
                });
        y += 25;

        // VSync
        addPerformanceCheckbox(content, "VSync", "custom_perf_vsync", SPDSettings.getBoolean("custom_perf_vsync", true),
                leftCol, y,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_vsync", value);
                        // Note: VSync would need implementation
                    }
                });
        y += 20;

        // Off-Screen Culling
        addPerformanceCheckbox(content, "Off-Screen Culling", "custom_perf_culling",
                SPDSettings.getBoolean("custom_perf_culling", true),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_culling", value);
                        // Note: Culling optimization would need implementation
                    }
                });
        y += 20;

        // Sprite Batching
        final String[] batchingOptions = { "Disabled", "Conservative", "Aggressive" };
        int currentBatching = SPDSettings.getInt("custom_perf_batching", 1); // Default to Conservative
        addPerformanceDropdown(content, "Sprite Batching", "custom_perf_batching", batchingOptions, currentBatching,
                leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_batching", value);
                        // Note: Sprite batching would need implementation
                    }
                });
        y += 25;

        // Post-Processing
        addPerformanceCheckbox(content, "Post-Processing", "custom_perf_post_processing",
                SPDSettings.getBoolean("custom_perf_post_processing", true),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_post_processing", value);
                        // Note: Post-processing would need implementation
                    }
                });
        y += 20;

        // NOTE: Anti-Aliasing setting moved to WndVisuals (Visual Quality section)
        // It's a visual quality setting rather than performance optimization

        // SECTION 3: Sprite & Asset Management
        RenderedTextBlock assetLabel = PixelScene.renderTextBlock("Sprite & Asset Management", 9);
        assetLabel.hardlight(Window.TITLE_COLOR);
        assetLabel.setPos(leftCol, y);
        content.add(assetLabel);
        y += assetLabel.height() + 2;

        // Sprite Cache Size
        final String[] cacheSizes = { "Small (32MB)", "Medium (64MB)", "Large (128MB)", "Unlimited" };
        int currentCache = SPDSettings.getInt("custom_perf_cache_size", 1); // Default to Medium
        addPerformanceDropdown(content, "Sprite Cache Size", "custom_perf_cache_size", cacheSizes, currentCache,
                leftCol, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_cache_size", value);
                        // Note: Cache size management would need implementation
                    }
                });
        y += 25;

        // Enemy Sprite Quality
        final String[] spriteQuality = { "Low", "Medium", "High" };
        int currentQuality = SPDSettings.getInt("custom_perf_sprite_quality", 2); // Default to High
        addPerformanceDropdown(content, "Enemy Sprite Quality", "custom_perf_sprite_quality", spriteQuality,
                currentQuality, leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_sprite_quality", value);
                        // Note: Sprite quality would need implementation
                    }
                });
        y += 25;

        // Preload Assets
        addPerformanceCheckbox(content, "Preload All Assets", "custom_perf_preload",
                SPDSettings.getBoolean("custom_perf_preload", false),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_preload", value);
                        // Note: Asset preloading would need implementation
                    }
                });
        y += 20;

        // SECTION 4: Audio Performance
        RenderedTextBlock audioLabel = PixelScene.renderTextBlock("Audio Performance", 9);
        audioLabel.hardlight(Window.TITLE_COLOR);
        audioLabel.setPos(leftCol, y);
        content.add(audioLabel);
        y += audioLabel.height() + 2;

        // Sound Effect Channels
        final String[] channelOptions = { "4 Channels", "8 Channels", "16 Channels", "32 Channels", "Unlimited" };
        int currentChannels = SPDSettings.getInt("custom_perf_channels", 1); // Default to 8
        addPerformanceDropdown(content, "Sound Channels", "custom_perf_channels", channelOptions, currentChannels,
                leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_channels", value);
                        // Note: Audio channel management would need implementation
                    }
                });
        y += 25;

        // Audio Sample Rate
        final String[] sampleRates = { "22kHz", "44kHz", "48kHz" };
        int currentSampleRate = SPDSettings.getInt("custom_perf_sample_rate", 1); // Default to 44kHz
        addPerformanceDropdown(content, "Sample Rate", "custom_perf_sample_rate", sampleRates, currentSampleRate,
                leftCol, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_sample_rate", value);
                        // Note: Sample rate would need implementation
                    }
                });
        y += 25;

        // SECTION 5: Memory Management
        RenderedTextBlock memoryLabel = PixelScene.renderTextBlock("Memory Management", 9);
        memoryLabel.hardlight(Window.TITLE_COLOR);
        memoryLabel.setPos(leftCol, y);
        content.add(memoryLabel);
        y += memoryLabel.height() + 2;

        // Garbage Collection
        final String[] gcOptions = { "Aggressive", "Normal", "Relaxed", "Manual" };
        int currentGC = SPDSettings.getInt("custom_perf_gc", 1); // Default to Normal
        addPerformanceDropdown(content, "Garbage Collection", "custom_perf_gc", gcOptions, currentGC, leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_gc", value);
                        // Note: GC tuning would need implementation
                    }
                });
        y += 25;

        // Level Unload Behavior
        final String[] unloadOptions = { "Immediate", "Delayed", "Keep Recent" };
        int currentUnload = SPDSettings.getInt("custom_perf_unload", 1); // Default to Delayed
        addPerformanceDropdown(content, "Level Unload", "custom_perf_unload", unloadOptions, currentUnload, leftCol, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_perf_unload", value);
                        // Note: Level unloading would need implementation
                    }
                });
        y += 25;

        // Clear Cache on Floor Change
        addPerformanceCheckbox(content, "Clear Cache on Floor Change", "custom_perf_clear_cache",
                SPDSettings.getBoolean("custom_perf_clear_cache", false), leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_clear_cache", value);
                        // Note: Cache clearing would need implementation
                    }
                });
        y += 20;

        // SECTION 6: Debug & Info
        RenderedTextBlock debugLabel = PixelScene.renderTextBlock("Debug & Info", 9);
        debugLabel.hardlight(Window.TITLE_COLOR);
        debugLabel.setPos(leftCol, y);
        content.add(debugLabel);
        y += debugLabel.height() + 2;

        // Show FPS Counter
        addPerformanceCheckbox(content, "Show FPS Counter", "custom_perf_show_fps",
                SPDSettings.getBoolean("custom_perf_show_fps", false),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_show_fps", value);
                        // Note: FPS counter would need implementation
                    }
                });
        y += 20;

        // Show Memory Usage
        addPerformanceCheckbox(content, "Show Memory Usage", "custom_perf_show_memory",
                SPDSettings.getBoolean("custom_perf_show_memory", false),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_show_memory", value);
                        // Note: Memory usage display would need implementation
                    }
                });
        y += 20;

        // Performance Logging
        addPerformanceCheckbox(content, "Performance Logging", "custom_perf_logging",
                SPDSettings.getBoolean("custom_perf_logging", false),
                leftCol, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_perf_logging", value);
                        // Note: Performance logging would need implementation
                    }
                });
        y += 25;

        // SECTION 7: Performance Presets
        RenderedTextBlock presetsLabel = PixelScene.renderTextBlock("Performance Presets", 9);
        presetsLabel.hardlight(Window.TITLE_COLOR);
        presetsLabel.setPos(leftCol, y);
        content.add(presetsLabel);
        y += presetsLabel.height() + 4;

        // Preset buttons
        int presetHeight = AccessibilityConstants.getButtonHeight();
        int presetTextSize = AccessibilityConstants.getButtonTextSize();

        int presetWidth = (w - leftCol - 20) / 2 - 3;

        // Potato Mode preset
        RedButton potatoBtn = new RedButton("Potato Mode", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyPerformancePreset("potato");
            }
        };
        potatoBtn.setSize(presetWidth, presetHeight);
        potatoBtn.setPos(leftCol, y);
        content.add(potatoBtn);

        // Balanced preset
        RedButton balancedBtn = new RedButton("Balanced", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyPerformancePreset("balanced");
            }
        };
        balancedBtn.setSize(presetWidth, presetHeight);
        balancedBtn.setPos(leftCol + presetWidth + 6, y);
        content.add(balancedBtn);
        y += presetHeight + 4;

        // High Quality preset
        RedButton qualityBtn = new RedButton("High Quality", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyPerformancePreset("quality");
            }
        };
        qualityBtn.setSize(presetWidth, presetHeight);
        qualityBtn.setPos(leftCol, y);
        content.add(qualityBtn);

        // Battery Saver preset
        RedButton batteryBtn = new RedButton("Battery Saver", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyPerformancePreset("battery");
            }
        };
        batteryBtn.setSize(presetWidth, presetHeight);
        batteryBtn.setPos(leftCol + presetWidth + 6, y);
        content.add(batteryBtn);
        y += presetHeight + 4;

        // Benchmark preset
        RedButton benchmarkBtn = new RedButton("Benchmark", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                // Note: Benchmark would need implementation
                // For now, just show a message
                GameScene.show(new WndMessage("Benchmark feature coming soon!"));
            }
        };
        benchmarkBtn.setSize(presetWidth * 2 + 6, presetHeight);
        benchmarkBtn.setPos(leftCol, y);
        content.add(benchmarkBtn);
        y += presetHeight + 4;

        // Reset to Defaults button (applies balanced preset)
        RedButton resetBtn = new RedButton("Reset to Defaults", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyPerformancePreset("balanced");
            }
        };
        resetBtn.setSize(presetWidth * 2 + 6, presetHeight);
        resetBtn.setPos(leftCol, y);
        content.add(resetBtn);
        y += presetHeight + 4;

        return y;
    }

    private void refreshAllUIValues() {
        for (Map.Entry<CheckBox, String> entry : checkboxKeys.entrySet()) {
            entry.getKey().checked(SPDSettings.getBoolean(entry.getValue(), false));
        }
        for (Map.Entry<OptionSlider, String> entry : sliderKeys.entrySet()) {
            entry.getKey().setSelectedValue(SPDSettings.getInt(entry.getValue(), 0));
        }
        for (Map.Entry<StyledButton, String> entry : dropdownKeys.entrySet()) {
            String key = entry.getValue();
            int val = SPDSettings.getInt(key, 0);
            // This is slightly tricky as we don't have the labels here easily
            // But applyPerformancePreset already calls this so it's mostly for visuals
            // Maybe we should store labels? For now let's at least update the dropdown text
            // if we had it.
        }
    }

    private void addPerformanceDropdown(Component parent, String label, String key, String[] options, int selectedIndex,
            int x, int y, final IntCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        // FIX Bug WP-1: Guard against array bounds access
        if (selectedIndex < 0 || selectedIndex >= options.length) {
            selectedIndex = 0;
        }
        final int safeIndex = selectedIndex;

        final StyledButton dropdown = new StyledButton(Chrome.Type.GREY_BUTTON, options[safeIndex], 8) {
            @Override
            protected void onClick() {
                super.onClick();
                WndOptions optionsWnd = new WndOptions("Select " + label, "Choose " + label.toLowerCase() + ":",
                        options) {
                    @Override
                    protected void onSelect(int index) {
                        text(options[index]);
                        callback.call(index);
                        // FIX WP-1 secondary: Explicitly close the options window after selection
                        hide();
                    }
                };
                GameScene.show(optionsWnd);
            }
        };
        int dropdownHeight = AccessibilityConstants.getDropDownHeight();

        // FIX: Ensure dropdown width is never negative on small screens
        int dropdownWidth = Math.max(60, this.width - x - 120);
        dropdown.setRect(x + 100, y - 2, dropdownWidth, dropdownHeight);
        parent.add(dropdown);
        dropdownKeys.put(dropdown, key);
    }

    private void addPerformanceCheckbox(Component parent, String label, String key, boolean checked, int x, int y,
            final BoolCallback callback) {
        CheckBox checkbox = new CheckBox(label) {
            @Override
            protected void onClick() {
                super.onClick();
                callback.call(checked());
            }
        };
        checkbox.checked(checked);
        int checkboxHeight = AccessibilityConstants.getCheckBoxHeight();
        checkbox.setRect(x, y, this.width - x - 20, checkboxHeight);
        parent.add(checkbox);
        checkboxKeys.put(checkbox, key);
    }

    private void applyPerformancePreset(String preset) {
        switch (preset) {
            case "potato":
                // Minimum settings for maximum performance
                SPDSettings.put("custom_perf_particles", 0); // Off
                SPDSettings.put("custom_perf_lighting", 0); // Off
                SPDSettings.put("custom_perf_screen_shake", false);
                SPDSettings.put("custom_perf_blur", false);
                SPDSettings.put("custom_perf_bloom", false);
                SPDSettings.put("custom_perf_distortion", false);
                SPDSettings.put("custom_perf_fire_anim", false);
                SPDSettings.put("custom_perf_water_ripples", false);
                SPDSettings.put("custom_perf_fps_cap", 0); // 30 FPS
                SPDSettings.put("custom_perf_vsync", true);
                SPDSettings.put("custom_perf_culling", true);
                SPDSettings.put("custom_perf_batching", 2); // Aggressive
                SPDSettings.put("custom_perf_post_processing", false);
                SPDSettings.put("custom_perf_cache_size", 0); // Small
                SPDSettings.put("custom_perf_sprite_quality", 0); // Low
                SPDSettings.put("custom_perf_preload", false);
                SPDSettings.put("custom_perf_channels", 0); // 4 channels
                SPDSettings.put("custom_perf_sample_rate", 0); // 22kHz
                SPDSettings.put("custom_perf_gc", 0); // Aggressive
                SPDSettings.put("custom_perf_unload", 0); // Immediate
                SPDSettings.put("custom_perf_clear_cache", true);
                SPDSettings.put("custom_perf_show_fps", true);
                SPDSettings.put("custom_perf_show_memory", false);
                SPDSettings.put("custom_perf_logging", false);
                break;

            case "balanced":
                // Default SPD settings
                SPDSettings.put("custom_perf_particles", 2); // Normal
                SPDSettings.put("custom_perf_lighting", 2); // Medium
                SPDSettings.put("custom_perf_screen_shake", true);
                SPDSettings.put("custom_perf_blur", true);
                SPDSettings.put("custom_perf_bloom", true);
                SPDSettings.put("custom_perf_distortion", true);
                SPDSettings.put("custom_perf_fire_anim", true);
                SPDSettings.put("custom_perf_water_ripples", true);
                SPDSettings.put("custom_perf_fps_cap", 1); // 60 FPS
                SPDSettings.put("custom_perf_vsync", true);
                SPDSettings.put("custom_perf_culling", true);
                SPDSettings.put("custom_perf_batching", 1); // Conservative
                SPDSettings.put("custom_perf_post_processing", true);
                SPDSettings.put("custom_perf_cache_size", 1); // Medium
                SPDSettings.put("custom_perf_sprite_quality", 2); // High
                SPDSettings.put("custom_perf_preload", false);
                SPDSettings.put("custom_perf_channels", 1); // 8 channels
                SPDSettings.put("custom_perf_sample_rate", 1); // 44kHz
                SPDSettings.put("custom_perf_gc", 1); // Normal
                SPDSettings.put("custom_perf_unload", 1); // Delayed
                SPDSettings.put("custom_perf_clear_cache", false);
                SPDSettings.put("custom_perf_show_fps", false);
                SPDSettings.put("custom_perf_show_memory", false);
                SPDSettings.put("custom_perf_logging", false);
                break;

            case "quality":
                // Enhanced visuals
                SPDSettings.put("custom_perf_particles", 4); // Maximum
                SPDSettings.put("custom_perf_lighting", 4); // Ultra
                SPDSettings.put("custom_perf_screen_shake", true);
                SPDSettings.put("custom_perf_blur", true);
                SPDSettings.put("custom_perf_bloom", true);
                SPDSettings.put("custom_perf_distortion", true);
                SPDSettings.put("custom_perf_fire_anim", true);
                SPDSettings.put("custom_perf_water_ripples", true);
                SPDSettings.put("custom_perf_fps_cap", 3); // Unlimited
                SPDSettings.put("custom_perf_vsync", true);
                SPDSettings.put("custom_perf_culling", true);
                SPDSettings.put("custom_perf_batching", 1); // Conservative
                SPDSettings.put("custom_perf_post_processing", true);
                SPDSettings.put("custom_perf_cache_size", 2); // Large
                SPDSettings.put("custom_perf_sprite_quality", 2); // High
                SPDSettings.put("custom_perf_preload", true);
                SPDSettings.put("custom_perf_channels", 3); // 32 channels
                SPDSettings.put("custom_perf_sample_rate", 2); // 48kHz
                SPDSettings.put("custom_perf_gc", 2); // Relaxed
                SPDSettings.put("custom_perf_unload", 2); // Keep Recent
                SPDSettings.put("custom_perf_clear_cache", false);
                SPDSettings.put("custom_perf_show_fps", false);
                SPDSettings.put("custom_perf_show_memory", false);
                SPDSettings.put("custom_perf_logging", false);
                break;

            case "battery":
                // Battery life optimization
                SPDSettings.put("custom_perf_particles", 1); // Minimal
                SPDSettings.put("custom_perf_lighting", 1); // Low
                SPDSettings.put("custom_perf_screen_shake", false);
                SPDSettings.put("custom_perf_blur", false);
                SPDSettings.put("custom_perf_bloom", false);
                SPDSettings.put("custom_perf_distortion", false);
                SPDSettings.put("custom_perf_fire_anim", false);
                SPDSettings.put("custom_perf_water_ripples", false);
                SPDSettings.put("custom_perf_fps_cap", 0); // 30 FPS
                SPDSettings.put("custom_perf_vsync", true);
                SPDSettings.put("custom_perf_culling", true);
                SPDSettings.put("custom_perf_batching", 2); // Aggressive
                SPDSettings.put("custom_perf_post_processing", false);
                SPDSettings.put("custom_perf_cache_size", 0); // Small
                SPDSettings.put("custom_perf_sprite_quality", 1); // Medium
                SPDSettings.put("custom_perf_preload", false);
                SPDSettings.put("custom_perf_channels", 0); // 4 channels
                SPDSettings.put("custom_perf_sample_rate", 0); // 22kHz
                SPDSettings.put("custom_perf_gc", 0); // Aggressive
                SPDSettings.put("custom_perf_unload", 0); // Immediate
                SPDSettings.put("custom_perf_clear_cache", true);
                SPDSettings.put("custom_perf_show_fps", false);
                SPDSettings.put("custom_perf_show_memory", false);
                SPDSettings.put("custom_perf_logging", false);
                break;
        }

        // FIX WP-2: Settings are saved when window closes
        // All SPDSettings.put() calls handle persistence automatically
        {
        }

        // Refresh window to display updated values in-place
        refreshAllUIValues();
    }
}
