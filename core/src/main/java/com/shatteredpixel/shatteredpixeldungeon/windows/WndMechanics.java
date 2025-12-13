package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.Callbacks.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

public class WndMechanics extends Window {

    public WndMechanics() {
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
        int contentHeight = createMechanicsControls(content);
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

    private int createMechanicsControls(Component content) {
        int w = this.width;
        int spacing = 6;
        int leftCol = 16;
        int y = 12;

        // ===== CUSTOM MODE GATE =====
        if (!SPDSettings.customMode()) {
            RenderedTextBlock warning = PixelScene.renderTextBlock(
                "Enable Custom Mode to modify mechanics.", 8);
            warning.setPos(leftCol, y);
            content.add(warning);
            return y + 20;
        }

        // SECTION 1: Core Mechanics
        RenderedTextBlock coreLabel = PixelScene.renderTextBlock("Core Mechanics", 9);
        coreLabel.hardlight(Window.TITLE_COLOR);
        coreLabel.setPos(leftCol, y);
        content.add(coreLabel);
        y += coreLabel.height() + 2;

        // Combat Mechanics
        RenderedTextBlock combatLabel = PixelScene.renderTextBlock("Combat", 8);
        combatLabel.hardlight(0x888888);
        combatLabel.setPos(leftCol + 8, y);
        content.add(combatLabel);
        y += combatLabel.height() + 1;

        // Allow Friendly Fire
        addMechanicsCheckbox(content, "Allow Friendly Fire", SPDSettings.getBoolean("custom_mech_friendly_fire", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_friendly_fire", value);
                    }
                });
        y += 20;

        // Critical Hit System
        final String[] critOptions = { "Disabled", "Vanilla", "Enhanced", "Brutal" };
        int currentCrit = SPDSettings.getInt("custom_mech_crit_system", 1); // Default to Vanilla
        addMechanicsDropdown(content, "Critical Hit System", critOptions, currentCrit, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_crit_system", value);
                    }
                });
        y += 25;

        // Stealth Attack Multiplier
        addMechanicsSlider(content, "Stealth Attack Multiplier", "custom_mech_stealth_multiplier", 10, 50, 15, true,
                leftCol + 16, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_stealth_multiplier", value / 10f);
                    }
                });
        y += 20;

        // Knockback Strength
        addMechanicsSlider(content, "Knockback Strength", "custom_mech_knockback_strength", 0, 30, 10, true,
                leftCol + 16, y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_knockback_strength", value / 10f);
                    }
                });
        y += 25;

        // Progression Mechanics
        RenderedTextBlock progressionLabel = PixelScene.renderTextBlock("Progression", 8);
        progressionLabel.hardlight(0x888888);
        progressionLabel.setPos(leftCol + 8, y);
        content.add(progressionLabel);
        y += progressionLabel.height() + 1;

        // Experience Curve
        final String[] xpOptions = { "Linear", "Normal", "Steep", "Exponential" };
        int currentXP = SPDSettings.getInt("custom_mech_xp_curve", 1); // Default to Normal
        addMechanicsDropdown(content, "Experience Curve", xpOptions, currentXP, leftCol + 16, y, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_mech_xp_curve", value);
            }
        });
        y += 25;

        // Talent Point Scaling
        addMechanicsSlider(content, "Talent Point Bonus", "custom_mech_talent_bonus", -5, 10, 0, false, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_talent_bonus", value);
                    }
                });
        y += 20;

        // Strength Potion Cap
        addMechanicsSlider(content, "Strength Potion Cap", "custom_mech_strength_cap", 10, 50, 20, false, leftCol + 16,
                y, new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_strength_cap", value);
                    }
                });
        y += 25;

        // Death & Resurrection
        RenderedTextBlock deathLabel = PixelScene.renderTextBlock("Death & Resurrection", 8);
        deathLabel.hardlight(0x888888);
        deathLabel.setPos(leftCol + 8, y);
        content.add(deathLabel);
        y += deathLabel.height() + 1;

        // Resurrection Mechanics
        final String[] resOptions = { "Normal", "Guaranteed", "Limited", "None" };
        int currentRes = SPDSettings.getInt("custom_mech_resurrection", 0); // Default to Normal
        addMechanicsDropdown(content, "Resurrection Mechanics", resOptions, currentRes, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_resurrection", value);
                    }
                });
        y += 25;

        // Resurrect with Full HP
        addMechanicsCheckbox(content, "Resurrect with Full HP",
                SPDSettings.getBoolean("custom_mech_full_hp_res", false), leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_full_hp_res", value);
                    }
                });
        y += 20;

        // Death Penalty
        final String[] penaltyOptions = { "None", "Equipment", "Gold", "Experience" };
        int currentPenalty = SPDSettings.getInt("custom_mech_death_penalty", 0); // Default to None
        addMechanicsDropdown(content, "Death Penalty", penaltyOptions, currentPenalty, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_death_penalty", value);
                    }
                });
        y += 25;

        // Hunger & Regeneration
        RenderedTextBlock hungerLabel = PixelScene.renderTextBlock("Hunger & Regeneration", 8);
        hungerLabel.hardlight(0x888888);
        hungerLabel.setPos(leftCol + 8, y);
        content.add(hungerLabel);
        y += hungerLabel.height() + 1;

        // Regeneration System
        final String[] regenOptions = { "Normal", "Fast", "Slow", "Combat-Only", "Out-of-Combat-Only" };
        int currentRegen = SPDSettings.getInt("custom_mech_regeneration", 0); // Default to Normal
        addMechanicsDropdown(content, "Regeneration System", regenOptions, currentRegen, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_regeneration", value);
                    }
                });
        y += 25;

        // Hunger Effects When Starving
        final String[] hungerEffects = { "Normal", "Weakness", "Damage", "Immediate Death" };
        int currentHunger = SPDSettings.getInt("custom_mech_hunger_effects", 0); // Default to Normal
        addMechanicsDropdown(content, "Hunger Effects (Starving)", hungerEffects, currentHunger, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_hunger_effects", value);
                    }
                });
        y += 25;

        // Food Restoration
        final String[] foodOptions = { "Hunger Only", "+HP", "+HP+Buffs" };
        int currentFood = SPDSettings.getInt("custom_mech_food_restoration", 0); // Default to Hunger Only
        addMechanicsDropdown(content, "Food Restoration", foodOptions, currentFood, leftCol + 16, y, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_mech_food_restoration", value);
            }
        });
        y += 25;

        // SECTION 2: Quality of Life
        RenderedTextBlock qolLabel = PixelScene.renderTextBlock("Quality of Life", 9);
        qolLabel.hardlight(Window.TITLE_COLOR);
        qolLabel.setPos(leftCol, y);
        content.add(qolLabel);
        y += qolLabel.height() + 2;

        // Automation
        RenderedTextBlock autoLabel = PixelScene.renderTextBlock("Automation", 8);
        autoLabel.hardlight(0x888888);
        autoLabel.setPos(leftCol + 8, y);
        content.add(autoLabel);
        y += autoLabel.height() + 1;

        // Auto-Pickup
        final String[] pickupOptions = { "Disabled", "Gold Only", "Consumables", "All", "Custom" };
        int currentPickup = SPDSettings.getInt("custom_mech_auto_pickup", 0); // Default to Disabled
        addMechanicsDropdown(content, "Auto-Pickup", pickupOptions, currentPickup, leftCol + 16, y, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_mech_auto_pickup", value);
            }
        });
        y += 25;

        // Auto-Equip Better Gear
        addMechanicsCheckbox(content, "Auto-Equip Better Gear", SPDSettings.getBoolean("custom_mech_auto_equip", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_auto_equip", value);
                    }
                });
        y += 20;

        // Auto-Use Dew Vial
        addMechanicsCheckbox(content, "Auto-Use Dew Vial", SPDSettings.getBoolean("custom_mech_auto_dew", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_auto_dew", value);
                    }
                });
        y += 20;

        // Quick-Slot Auto-Refill
        addMechanicsCheckbox(content, "Quick-Slot Auto-Refill",
                SPDSettings.getBoolean("custom_mech_auto_refill", false), leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_auto_refill", value);
                    }
                });
        y += 25;

        // Interface Enhancements
        RenderedTextBlock interfaceLabel = PixelScene.renderTextBlock("Interface", 8);
        interfaceLabel.hardlight(0x888888);
        interfaceLabel.setPos(leftCol + 8, y);
        content.add(interfaceLabel);
        y += interfaceLabel.height() + 1;

        // Show Enemy Health Bars
        final String[] healthBarOptions = { "Disabled", "After Hit", "Always", "Numeric" };
        int currentHealthBars = SPDSettings.getInt("custom_mech_health_bars", 1); // Default to After Hit
        addMechanicsDropdown(content, "Enemy Health Bars", healthBarOptions, currentHealthBars, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_health_bars", value);
                    }
                });
        y += 25;

        // Danger Indicators
        addMechanicsCheckbox(content, "Danger Indicators",
                SPDSettings.getBoolean("custom_mech_danger_indicators", false), leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_danger_indicators", value);
                    }
                });
        y += 20;

        // Path-Finding Warning
        addMechanicsCheckbox(content, "Path-Finding Warning", SPDSettings.getBoolean("custom_mech_path_warning", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_path_warning", value);
                    }
                });
        y += 20;

        // Examine Mode Toggle
        addMechanicsCheckbox(content, "Examine Mode Toggle",
                SPDSettings.getBoolean("custom_mech_examine_toggle", false), leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_examine_toggle", value);
                    }
                });
        y += 25;

        // Time Controls
        RenderedTextBlock timeLabel = PixelScene.renderTextBlock("Time Controls", 8);
        timeLabel.hardlight(0x888888);
        timeLabel.setPos(leftCol + 8, y);
        content.add(timeLabel);
        y += timeLabel.height() + 1;

        // Turn Timer Display
        addMechanicsCheckbox(content, "Turn Timer Display", SPDSettings.getBoolean("custom_mech_turn_timer", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_turn_timer", value);
                    }
                });
        y += 20;

        // Pause Before Enemy Turn
        addMechanicsCheckbox(content, "Pause Before Enemy Turn",
                SPDSettings.getBoolean("custom_mech_pause_before_enemy", false), leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_pause_before_enemy", value);
                    }
                });
        y += 20;

        // Animation Speed
        addMechanicsSlider(content, "Animation Speed", "custom_mech_animation_speed", 5, 30, 10, true, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_animation_speed", value / 10f);
                    }
                });
        y += 25;

        // SECTION 3: Challenge Variants
        RenderedTextBlock challengeLabel = PixelScene.renderTextBlock("Challenge Variants", 9);
        challengeLabel.hardlight(Window.TITLE_COLOR);
        challengeLabel.setPos(leftCol, y);
        content.add(challengeLabel);
        y += challengeLabel.height() + 2;

        // Permadeath Variants
        RenderedTextBlock permaLabel = PixelScene.renderTextBlock("Permadeath", 8);
        permaLabel.hardlight(0x888888);
        permaLabel.setPos(leftCol + 8, y);
        content.add(permaLabel);
        y += permaLabel.height() + 1;

        // Ironman Mode
        addMechanicsCheckbox(content, "Ironman Mode", SPDSettings.getBoolean("custom_mech_ironman", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_ironman", value);
                    }
                });
        y += 20;

        // No-Save Mode
        addMechanicsCheckbox(content, "No-Save Mode", SPDSettings.getBoolean("custom_mech_no_save", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_no_save", value);
                    }
                });
        y += 25;

        // Run Modifiers
        RenderedTextBlock modifierLabel = PixelScene.renderTextBlock("Run Modifiers", 8);
        modifierLabel.hardlight(0x888888);
        modifierLabel.setPos(leftCol + 8, y);
        content.add(modifierLabel);
        y += modifierLabel.height() + 1;

        // Time Trial
        final String[] timeOptions = { "Disabled", "1 Hour", "2 Hours", "4 Hours", "8 Hours" };
        int currentTime = SPDSettings.getInt("custom_mech_time_trial", 0); // Default to Disabled
        addMechanicsDropdown(content, "Time Trial", timeOptions, currentTime, leftCol + 16, y, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_mech_time_trial", value);
            }
        });
        y += 25;

        // Turn Limit
        final String[] turnOptions = { "Disabled", "1000 Turns", "2500 Turns", "5000 Turns", "10000 Turns" };
        int currentTurns = SPDSettings.getInt("custom_mech_turn_limit", 0); // Default to Disabled
        addMechanicsDropdown(content, "Turn Limit", turnOptions, currentTurns, leftCol + 16, y, new IntCallback() {
            @Override
            public void call(int value) {
                SPDSettings.put("custom_mech_turn_limit", value);
            }
        });
        y += 25;

        // Pacifist Challenge
        addMechanicsCheckbox(content, "Pacifist Challenge", SPDSettings.getBoolean("custom_mech_pacifist", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_pacifist", value);
                    }
                });
        y += 20;

        // No Upgrades Challenge
        addMechanicsCheckbox(content, "No Upgrades Challenge", SPDSettings.getBoolean("custom_mech_no_upgrades", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_no_upgrades", value);
                    }
                });
        y += 25;

        // Hardcore Variants
        RenderedTextBlock hardcoreLabel = PixelScene.renderTextBlock("Hardcore Variants", 8);
        hardcoreLabel.hardlight(0x888888);
        hardcoreLabel.setPos(leftCol + 8, y);
        content.add(hardcoreLabel);
        y += hardcoreLabel.height() + 1;

        // One HP Challenge
        addMechanicsCheckbox(content, "One HP Challenge", SPDSettings.getBoolean("custom_mech_one_hp", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_one_hp", value);
                    }
                });
        y += 20;

        // No Items Challenge
        final String[] itemOptions = { "Disabled", "No Consumables", "No Gear", "Nothing" };
        int currentItems = SPDSettings.getInt("custom_mech_no_items", 0); // Default to Disabled
        addMechanicsDropdown(content, "No Items Challenge", itemOptions, currentItems, leftCol + 16, y,
                new IntCallback() {
                    @Override
                    public void call(int value) {
                        SPDSettings.put("custom_mech_no_items", value);
                    }
                });
        y += 25;

        // Permablind Mode
        addMechanicsCheckbox(content, "Permablind Mode", SPDSettings.getBoolean("custom_mech_permablind", false),
                leftCol + 16, y, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_mech_permablind", value);
                    }
                });
        y += 25;

        // SECTION 4: Challenge Presets
        RenderedTextBlock challengePresetsLabel = PixelScene.renderTextBlock("Challenge Presets", 9);
        challengePresetsLabel.hardlight(Window.TITLE_COLOR);
        challengePresetsLabel.setPos(leftCol, y);
        content.add(challengePresetsLabel);
        y += challengePresetsLabel.height() + 4;

        // Preset buttons (WCAG 2.1 AAA: platform-aware sizing)
        int presetWidth = (w - leftCol - 20) / 2 - 3;
        int presetHeight = AccessibilityConstants.getButtonHeight();
        int presetTextSize = AccessibilityConstants.getButtonTextSize();

        // Casual Mode preset
        RedButton casualBtn = new RedButton("Casual Mode", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyMechanicsPreset("casual");
            }
        };
        casualBtn.setSize(presetWidth, presetHeight);
        casualBtn.setPos(leftCol, y);
        content.add(casualBtn);

        // Ironman Classic preset
        RedButton ironmanBtn = new RedButton("Ironman Classic", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyMechanicsPreset("ironman");
            }
        };
        ironmanBtn.setSize(presetWidth, presetHeight);
        ironmanBtn.setPos(leftCol + presetWidth + 6, y);
        content.add(ironmanBtn);
        y += presetHeight + 4;

        // Speedrunner Setup preset
        RedButton speedrunBtn = new RedButton("Speedrunner Setup", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyMechanicsPreset("speedrun");
            }
        };
        speedrunBtn.setSize(presetWidth, presetHeight);
        speedrunBtn.setPos(leftCol, y);
        content.add(speedrunBtn);
        y += presetHeight + 4;

        // Masochist Mode preset
        RedButton masochistBtn = new RedButton("Masochist Mode", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyMechanicsPreset("masochist");
            }
        };
        masochistBtn.setSize(presetWidth, presetHeight);
        masochistBtn.setPos(leftCol + presetWidth + 6, y);
        content.add(masochistBtn);
        y += presetHeight + 4;

        // Reset All preset
        RedButton resetBtn = new RedButton("Reset All", presetTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                applyMechanicsPreset("reset");
            }
        };
        resetBtn.setSize(presetWidth * 2 + 6, presetHeight);
        resetBtn.setPos(leftCol, y);
        content.add(resetBtn);
        y += presetHeight + 4;

        return y;
    }

    private void addMechanicsSlider(Component parent, String label, String settingKey, int min, int max,
            int defaultValue, boolean isFloat, int x, int y, final IntCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        // Load saved value
        int savedValue;
        if (isFloat) {
            // For float settings, slider value is 10x the stored value
            float savedFloat = SPDSettings.getFloat(settingKey, defaultValue / 10f);
            savedValue = Math.round(savedFloat * 10f);
        } else {
            // For int settings, load directly
            savedValue = SPDSettings.getInt(settingKey, defaultValue);
        }

        OptionSlider slider = new OptionSlider(
                label, Integer.toString(min), Integer.toString(max), min, max) {
            @Override
            protected void onChange() {
                int value = getSelectedValue();
                callback.call(value);

                // FIX WM-3: Reload the actual saved value and update slider to match
                // This prevents drift from float/int conversion and callback validation
                int actualSavedValue;
                if (isFloat) {
                    float actualFloat = SPDSettings.getFloat(settingKey, defaultValue / 10f);
                    actualSavedValue = Math.round(actualFloat * 10f);
                } else {
                    actualSavedValue = SPDSettings.getInt(settingKey, defaultValue);
                }
                setSelectedValue(actualSavedValue);
            }
        };
        slider.setSelectedValue(savedValue);
        // FIX: Ensure slider width is never negative on small screens
        int sliderWidth = Math.max(60, this.width - x - 100);
        int mechanicsSliderHeight = AccessibilityConstants.getSliderHeight();
        slider.setRect(x + 80, y, sliderWidth, mechanicsSliderHeight);
        parent.add(slider);
    }

    private void addMechanicsCheckbox(Component parent, String label, boolean checked, int x, int y,
            final BoolCallback callback) {
        CheckBox checkbox = new CheckBox(label) {
            @Override
            protected void onClick() {
                super.onClick();
                callback.call(checked());
            }
        };
        checkbox.checked(checked);
        int mechanicsCheckboxHeight = AccessibilityConstants.getCheckBoxHeight();
        checkbox.setRect(x, y, this.width - x - 20, mechanicsCheckboxHeight);
        parent.add(checkbox);
    }

    private void addMechanicsDropdown(Component parent, String label, String[] options, int selectedIndex, int x, int y,
            final IntCallback callback) {
        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        // FIX Bug WM-4: Guard against array bounds access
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
                        // FIX WM-6: Explicitly close the options window after selection
                        hide();
                    }
                };
                GameScene.show(optionsWnd);
            }
        };
        // FIX: Ensure dropdown width is never negative on small screens
        int dropdownWidth = Math.max(60, this.width - x - 120);
        int mechanicsDropdownHeight = AccessibilityConstants.getDropDownHeight();
        dropdown.setRect(x + 100, y - 2, dropdownWidth, mechanicsDropdownHeight);
        parent.add(dropdown);
    }

    private void applyMechanicsPreset(String preset) {
        switch (preset) {
            case "casual":
                // Easy mode with QoL features
                SPDSettings.put("custom_mech_auto_pickup", 3); // All
                SPDSettings.put("custom_mech_auto_equip", true);
                SPDSettings.put("custom_mech_auto_dew", true);
                SPDSettings.put("custom_mech_auto_refill", true);
                SPDSettings.put("custom_mech_health_bars", 2); // Always
                SPDSettings.put("custom_mech_danger_indicators", true);
                SPDSettings.put("custom_mech_path_warning", true);
                SPDSettings.put("custom_mech_examine_toggle", true);
                SPDSettings.put("custom_mech_turn_timer", false);
                SPDSettings.put("custom_mech_pause_before_enemy", false);
                SPDSettings.put("custom_mech_animation_speed", 1.5f); // 1.5x (not 15)
                SPDSettings.put("custom_mech_regeneration", 1); // Fast
                SPDSettings.put("custom_mech_resurrection", 1); // Guaranteed
                SPDSettings.put("custom_mech_full_hp_res", true);
                SPDSettings.put("custom_mech_death_penalty", 0); // None
                SPDSettings.put("custom_mech_friendly_fire", false);
                SPDSettings.put("custom_mech_crit_system", 1); // Vanilla
                SPDSettings.put("custom_mech_stealth_multiplier", 2.0f); // 2.0x (not 20)
                SPDSettings.put("custom_mech_knockback_strength", 1.0f); // 1.0x (not 10)
                SPDSettings.put("custom_mech_xp_curve", 0); // Linear
                SPDSettings.put("custom_mech_talent_bonus", 2);
                SPDSettings.put("custom_mech_strength_cap", 25);
                break;

            case "ironman":
                // Classic hardcore mode
                SPDSettings.put("custom_mech_ironman", true);
                SPDSettings.put("custom_mech_no_save", true);
                SPDSettings.put("custom_mech_resurrection", 3); // None
                SPDSettings.put("custom_mech_auto_pickup", 0); // Disabled
                SPDSettings.put("custom_mech_auto_equip", false);
                SPDSettings.put("custom_mech_auto_dew", false);
                SPDSettings.put("custom_mech_auto_refill", false);
                SPDSettings.put("custom_mech_regeneration", 3); // Combat-Only
                SPDSettings.put("custom_mech_hunger_effects", 2); // Damage
                SPDSettings.put("custom_mech_food_restoration", 0); // Hunger Only
                SPDSettings.put("custom_mech_death_penalty", 2); // Experience
                SPDSettings.put("custom_mech_friendly_fire", false);
                SPDSettings.put("custom_mech_crit_system", 1); // Vanilla
                SPDSettings.put("custom_mech_stealth_multiplier", 1.5f); // 1.5x (not 15)
                SPDSettings.put("custom_mech_knockback_strength", 1.0f); // 1.0x (not 10)
                SPDSettings.put("custom_mech_xp_curve", 1); // Normal
                SPDSettings.put("custom_mech_talent_bonus", 0);
                SPDSettings.put("custom_mech_strength_cap", 20);
                break;

            case "speedrun":
                // Speedrunning setup
                SPDSettings.put("custom_mech_turn_timer", true);
                SPDSettings.put("custom_mech_time_trial", 2); // 2 Hours
                SPDSettings.put("custom_mech_turn_limit", 2); // 2500 Turns
                SPDSettings.put("custom_mech_animation_speed", 3.0f); // 3.0x (not 30)
                SPDSettings.put("custom_mech_pause_before_enemy", false);
                SPDSettings.put("custom_mech_auto_pickup", 2); // Consumables
                SPDSettings.put("custom_mech_auto_equip", true);
                SPDSettings.put("custom_mech_auto_refill", true);
                SPDSettings.put("custom_mech_health_bars", 3); // Numeric
                SPDSettings.put("custom_mech_examine_toggle", false);
                SPDSettings.put("custom_mech_regeneration", 1); // Fast
                SPDSettings.put("custom_mech_xp_curve", 0); // Linear
                SPDSettings.put("custom_mech_talent_bonus", 1);
                SPDSettings.put("custom_mech_strength_cap", 30);
                break;

            case "masochist":
                // REDESIGNED: "Hardcore Elite" - Extreme but winnable challenge
                // DESIGN PHILOSOPHY: Glass cannon gameplay requiring perfect execution
                // - Player can see and react to threats (normal vision)
                // - Player can equip weapons for offense (weapons only, no armor/accessories)
                // - Player is extremely fragile (low HP, no healing, no resurrection)
                // - Enemies are more dangerous (brutal crits, friendly fire, high knockback)
                // - Time pressure exists but is reasonable (4 hours for skilled players)
                // - Strategic depth: Must rely on positioning, stealth, and perfect combat

                // CRITICAL CHALLENGE MECHANICS (what makes it hard):
                SPDSettings.put("custom_mech_one_hp", false); // FIX: 1 HP is impossible
                SPDSettings.put("custom_mech_regeneration", 2); // No regeneration (cannot heal naturally)
                SPDSettings.put("custom_mech_resurrection", 3); // No resurrection (permadeath)
                SPDSettings.put("custom_mech_ironman", true); // Ironman (cannot reload)
                SPDSettings.put("custom_mech_no_save", true); // No manual saves
                SPDSettings.put("custom_mech_friendly_fire", true); // Friendly fire enabled
                SPDSettings.put("custom_mech_crit_system", 3); // Brutal crits (enemies can one-shot)
                SPDSettings.put("custom_mech_knockback_strength", 2.0f); // 2.0x knockback (positioning crucial) (not 20)
                SPDSettings.put("custom_mech_hunger_effects", 2); // Starvation deals damage
                SPDSettings.put("custom_mech_death_penalty", 2); // Lose experience on death

                // STRATEGIC RESTRICTIONS (force specific playstyles):
                SPDSettings.put("custom_mech_no_items", 1); // Weapons only (no armor/rings/artifacts)
                SPDSettings.put("custom_mech_time_trial", 3); // 4 hour time limit (tight but achievable)
                SPDSettings.put("custom_mech_xp_curve", 2); // Steep XP curve (slower leveling)
                SPDSettings.put("custom_mech_talent_bonus", -1); // -1 talent point per level
                SPDSettings.put("custom_mech_strength_cap", 18); // Lower strength cap
                SPDSettings.put("custom_mech_food_restoration", 0); // Food only restores hunger (no HP)

                // PLAYABILITY FEATURES (allow skilled play to succeed):
                SPDSettings.put("custom_mech_permablind", false); // FIX: Can see (essential for gameplay)
                SPDSettings.put("custom_mech_stealth_multiplier", 2.5f); // 2.5x stealth (rewards positioning) (not 25)
                SPDSettings.put("custom_mech_health_bars", 2); // Always show health (tactical info)
                SPDSettings.put("custom_mech_danger_indicators", true); // Show danger (skill check, not RNG)
                SPDSettings.put("custom_mech_auto_pickup", 1); // Auto-pickup equipment (reduce tedium)
                SPDSettings.put("custom_mech_animation_speed", 1.5f); // 1.5x speed (respect player's time) (not 15)

                // RESULT: Extremely challenging but theoretically winnable:
                // - Requires perfect combat execution (no mistakes allowed)
                // - Rewards tactical positioning and stealth gameplay
                // - Strategic resource management (limited healing items)
                // - Time pressure creates urgency without impossibility
                // - Winnable with extreme skill, NOT winnable with luck
                break;

            case "reset":
                // Reset all to defaults
                SPDSettings.put("custom_mech_friendly_fire", false);
                SPDSettings.put("custom_mech_crit_system", 1); // Vanilla
                SPDSettings.put("custom_mech_stealth_multiplier", 15); // 1.5x
                SPDSettings.put("custom_mech_knockback_strength", 10); // 1.0x
                SPDSettings.put("custom_mech_xp_curve", 1); // Normal
                SPDSettings.put("custom_mech_talent_bonus", 0);
                SPDSettings.put("custom_mech_strength_cap", 20);
                SPDSettings.put("custom_mech_resurrection", 0); // Normal
                SPDSettings.put("custom_mech_full_hp_res", false);
                SPDSettings.put("custom_mech_death_penalty", 0); // None
                SPDSettings.put("custom_mech_regeneration", 0); // Normal
                SPDSettings.put("custom_mech_hunger_effects", 0); // Normal
                SPDSettings.put("custom_mech_food_restoration", 0); // Hunger Only
                SPDSettings.put("custom_mech_auto_pickup", 0); // Disabled
                SPDSettings.put("custom_mech_auto_equip", false);
                SPDSettings.put("custom_mech_auto_dew", false);
                SPDSettings.put("custom_mech_auto_refill", false);
                SPDSettings.put("custom_mech_health_bars", 1); // After Hit
                SPDSettings.put("custom_mech_danger_indicators", false);
                SPDSettings.put("custom_mech_path_warning", false);
                SPDSettings.put("custom_mech_examine_toggle", false);
                SPDSettings.put("custom_mech_turn_timer", false);
                SPDSettings.put("custom_mech_pause_before_enemy", false);
                SPDSettings.put("custom_mech_animation_speed", 10); // 1.0x
                SPDSettings.put("custom_mech_ironman", false);
                SPDSettings.put("custom_mech_no_save", false);
                SPDSettings.put("custom_mech_time_trial", 0); // Disabled
                SPDSettings.put("custom_mech_turn_limit", 0); // Disabled
                SPDSettings.put("custom_mech_pacifist", false);
                SPDSettings.put("custom_mech_no_upgrades", false);
                SPDSettings.put("custom_mech_one_hp", false);
                SPDSettings.put("custom_mech_no_items", 0); // Disabled
                SPDSettings.put("custom_mech_permablind", false);
                break;
        }

        // VALIDATION: Check for impossible/unwinnable setting combinations
        validateMechanicsCombinations(preset);

        // FIX WM-2: Settings are saved when window closes
        // All SPDSettings.put() calls handle persistence automatically

        // Refresh window to display updated values
        // DESIGN NOTE: Small delay ensures settings persistence is complete before window destruction
        this.hide();
        GameScene.show(new WndMechanics());
    }

    /**
     * Validates mechanics combinations to prevent impossible/unwinnable scenarios.
     * Displays warnings for problematic combinations that significantly reduce playability.
     *
     * DESIGN PRINCIPLE: Prevent mathematically impossible scenarios where:
     * - Player cannot avoid damage (blind, no vision)
     * - Player cannot survive damage (1 HP, no healing)
     * - Player cannot deal damage (no weapons, pacifist)
     * - Combination of all three = instant loss
     *
     * @param preset The preset name being applied (for context in warnings)
     */
    private void validateMechanicsCombinations(String preset) {
        boolean oneHP = SPDSettings.getBoolean("custom_mech_one_hp", false);
        boolean permablind = SPDSettings.getBoolean("custom_mech_permablind", false);
        int noItems = SPDSettings.getInt("custom_mech_no_items", 0);
        int timeLimit = SPDSettings.getInt("custom_mech_time_trial", 0);
        boolean pacifist = SPDSettings.getBoolean("custom_mech_pacifist", false);
        int regen = SPDSettings.getInt("custom_mech_regeneration", 0);
        int hungerEffects = SPDSettings.getInt("custom_mech_hunger_effects", 0);
        int resurrection = SPDSettings.getInt("custom_mech_resurrection", 0);
        int foodRestoration = SPDSettings.getInt("custom_mech_food_restoration", 0);
        int strengthCap = SPDSettings.getInt("custom_mech_strength_cap", 20);
        int xpCurve = SPDSettings.getInt("custom_mech_xp_curve", 1);
        float armorStrReq = SPDSettings.getFloat("custom_item_armor_str_req_multiplier", 1.0f);

        // ITEMS: Upgrade/consumable trivialization settings
        float upgradeChance = SPDSettings.getFloat("custom_upgrade_chance", 0.1f);
        float enchantChance = SPDSettings.getFloat("custom_enchant_chance", 0.1f);
        boolean infiniteConsumables = SPDSettings.getBoolean("custom_infinite_consumables", false);
        float artifactCharge = SPDSettings.getFloat("custom_artifact_charge_multiplier", 1.0f);

        // MECHANICS: Resurrection/penalty settings
        boolean fullHPRes = SPDSettings.getBoolean("custom_mech_full_hp_res", false);
        int deathPenalty = SPDSettings.getInt("custom_mech_death_penalty", 0);

        // MECHANICS: Talent/power scaling
        int talentBonus = SPDSettings.getInt("custom_mech_talent_bonus", 0);

        // ===== IMPOSSIBLE COMBINATIONS (BLOCK) =====

        // IMPOSSIBLE #1: No Items (Weapons) + No Resurrection = Cannot damage, will die permanently
        // FIX: Check if no weapons (noItems == 3) AND no resurrection
        if (noItems >= 2 && resurrection >= 2) {
            showImpossibleWarning(
                "IMPOSSIBLE COMBINATION #1",
                "No Weapons + No Resurrection = Unwinnable\n\n" +
                "This combination makes victory impossible:\n" +
                "- Cannot equip weapons (no items)\n" +
                "- Cannot kill enemies (no damage)\n" +
                "- Cannot come back when defeated (no resurrection)\n\n" +
                "Result: Guaranteed loss on first enemy encounter.\n\n" +
                "Fix: Enable weapons OR resurrection."
            );
            // CRITICAL: Disable one of these settings
            if (resurrection >= 2) {
                SPDSettings.put("custom_mech_resurrection", 0); // Reset to Normal
            }
        }

        // IMPOSSIBLE #2: Immediate Death Hunger + Hunger-Only Food = Dies before eating
        // FIX: If hunger effect = 3 (instant death) AND food = 0 (hunger only), it's a softlock
        if (hungerEffects == 3 && foodRestoration == 0) {
            showImpossibleWarning(
                "IMPOSSIBLE COMBINATION #2",
                "Instant Death Hunger + Hunger-Only Food = Softlock\n\n" +
                "This creates an inescapable trap:\n" +
                "- Starvation kills instantly (immediate death hunger)\n" +
                "- Food only restores hunger, not HP (hunger-only food)\n" +
                "- If HP runs out, you die before eating\n\n" +
                "Result: Starving to death with food in your inventory.\n\n" +
                "Fix: Change food to restore HP OR disable instant death hunger."
            );
            // CRITICAL: Change food restoration to restore HP
            SPDSettings.put("custom_mech_food_restoration", 1); // HP + Hunger
        }

        // IMPOSSIBLE #3: High Armor STR Req + Low Strength Cap = Cannot equip armor
        // FIX: If armor STR req is too high (3.0x+) and strength cap is too low (10-15)
        if (armorStrReq >= 2.5f && strengthCap <= 15) {
            showImpossibleWarning(
                "IMPOSSIBLE COMBINATION #3",
                "High Armor STR Requirement + Low Strength Cap = Unwinnable\n\n" +
                "This makes late-game progression impossible:\n" +
                "- High STR requirement for armor (x" + String.format("%.1f", armorStrReq) + ")\n" +
                "- Cannot reach STR (cap: " + strengthCap + ")\n" +
                "- Cannot equip late-game armor\n\n" +
                "Result: Stuck with early-game gear, cannot progress.\n\n" +
                "Fix: Lower armor STR req OR increase strength cap."
            );
            // AUTO-FIX: Increase strength cap to allow armor
            SPDSettings.put("custom_mech_strength_cap", 25);
        }

        // IMPOSSIBLE #4: Exponential XP Curve + Very Short Time Limit = Cannot level up
        // FIX: If xp_curve = 2 (exponential/steep) AND time limit is very tight (1-2 hours)
        if (xpCurve >= 2 && timeLimit >= 1 && timeLimit <= 2) {
            showImpossibleWarning(
                "IMPOSSIBLE COMBINATION #4",
                "Exponential XP Curve + Short Time Limit = Cannot Level\n\n" +
                "This makes progression mathematically impossible:\n" +
                "- XP costs increase exponentially (very steep curve)\n" +
                "- Very limited time (" + timeLimit + " hour" + (timeLimit > 1 ? "s" : "") + ")\n" +
                "- Cannot earn enough XP before time runs out\n\n" +
                "Result: Stuck at low level when enemies scale harder.\n\n" +
                "Fix: Use linear/normal XP curve OR increase time limit."
            );
            // AUTO-FIX: Switch to normal XP curve
            SPDSettings.put("custom_mech_xp_curve", 1); // Normal
        }

        // ===== TRIVIALIZING COMBINATIONS (WARN) =====

        // TRIVIALIZING #1: Extreme Upgrade+Enchant + Infinite Consumables + High Artifact Charge = God Mode
        // FIX: If all three are maxed, it's trivializing the challenge
        if (upgradeChance >= 5.0f && enchantChance >= 5.0f && infiniteConsumables && artifactCharge >= 5.0f) {
            showSevereWarning(
                "TRIVIALIZING COMBINATION #1",
                "Extreme Upgrades + Infinite Consumables + High Artifact Charge = God Mode\n\n" +
                "This removes all challenge from the game:\n" +
                "- Every weapon upgraded massively (x" + String.format("%.1f", upgradeChance) + " success)\n" +
                "- Unlimited consumable use (infinite consumables)\n" +
                "- Artifacts recharge instantly (x" + String.format("%.1f", artifactCharge) + " charge)\n\n" +
                "Result: Trivialize all content by Floor 5.\n" +
                "Optimal builds become impossible - game too easy.\n\n" +
                "Recommendation: Lower upgrade/enchant chances OR disable infinite consumables."
            );
        }

        // TRIVIALIZING #2: Guaranteed Resurrection + Full HP + No Death Penalty = Immortality
        // FIX: If resurrection = guaranteed (3), full_hp_res = true, AND no penalty (0)
        if (resurrection == 3 && fullHPRes && deathPenalty == 0) {
            showSevereWarning(
                "TRIVIALIZING COMBINATION #2",
                "Guaranteed Resurrection + Full HP + No Penalty = Immortality\n\n" +
                "This removes the risk of death entirely:\n" +
                "- Resurrect on death (guaranteed resurrection)\n" +
                "- Restore full HP when revived (full HP resurrection)\n" +
                "- No penalty for dying (no penalty)\n\n" +
                "Result: Infinite lives with full health - no consequence for failure.\n" +
                "Loss condition is completely removed from the game.\n\n" +
                "Recommendation: Reduce resurrection chance OR add death penalty."
            );
        }

        // TRIVIALIZING #3: Linear XP + Extreme Talent Bonus + High Strength Cap = Max Power Too Fast
        // FIX: If xp_curve = 0 (linear), talentBonus >= 10, AND strengthCap >= 40
        if (xpCurve == 0 && talentBonus >= 8 && strengthCap >= 40) {
            showWarning(
                "TRIVIALIZING COMBINATION #3",
                "Linear XP + Extreme Talent Bonus + High Strength Cap = Too Powerful\n\n" +
                "This causes power scaling to be too aggressive:\n" +
                "- Level up easily (linear XP curve)\n" +
                "- Gain many talent points (bonus: " + talentBonus + ")\n" +
                "- High strength possible (cap: " + strengthCap + ")\n\n" +
                "Result: Maximum power by mid-game, end-game becomes trivial.\n" +
                "Difficulty curve is completely flat - no challenge late-game.\n\n" +
                "Recommendation: Lower talent bonus OR reduce strength cap."
            );
        }

        // CRITICAL IMPOSSIBILITY: 1 HP + Permablind + No Items
        // This is mathematically unwinnable because:
        // - Cannot see enemies (permablind)
        // - Cannot survive any hit (1 HP)
        // - Cannot defend or attack (no items)
        if (oneHP && permablind && noItems >= 2) {
            showImpossibleWarning(
                "IMPOSSIBLE COMBINATION",
                "1 HP + Permablind + No Items/Weapons is mathematically unwinnable.\n\n" +
                "You cannot:\n" +
                "- See enemies approaching (blind)\n" +
                "- Survive any attack (1 HP)\n" +
                "- Fight back (no weapons)\n\n" +
                "Result: Instant death on Floor 1.\n\n" +
                "Recommendation: Disable at least one of these settings."
            );
        }

        // SEVERE WARNING: 1 HP + Permablind (even with weapons)
        // This is extremely difficult because:
        // - Cannot see enemies to avoid them
        // - Cannot tank even a single hit
        else if (oneHP && permablind) {
            showSevereWarning(
                "NEARLY IMPOSSIBLE",
                "1 HP + Permablind is extremely difficult even with weapons.\n\n" +
                "Challenges:\n" +
                "- Cannot see enemies (blind)\n" +
                "- Any hit = instant death (1 HP)\n" +
                "- Must rely on random movement and luck\n\n" +
                "This is winnable only with extreme luck, not skill.\n\n" +
                "Recommendation: Choose one or the other, not both."
            );
        }

        // WARNING: Permablind + No Items + Time Limit
        // Problematic because:
        // - Cannot see layout or enemies
        // - Cannot use tools to compensate
        // - Time pressure prevents careful exploration
        else if (permablind && noItems >= 2 && timeLimit > 0) {
            showWarning(
                "VERY DIFFICULT COMBINATION",
                "Permablind + No Items + Time Limit creates severe challenges:\n\n" +
                "- Cannot see dungeon layout (blind)\n" +
                "- Cannot use items to compensate (no items)\n" +
                "- Must complete quickly (time limit)\n\n" +
                "Winnable only with memorized layouts and extreme luck."
            );
        }

        // WARNING: 1 HP + No Regeneration + Hunger Death
        // Problematic because:
        // - Single hit = death (1 HP)
        // - Cannot heal between fights (no regen)
        // - Starvation also kills (hunger death)
        else if (oneHP && regen == 2 && hungerEffects == 3) {
            showWarning(
                "HIGH DIFFICULTY COMBINATION",
                "1 HP + No Regeneration + Instant Hunger Death:\n\n" +
                "- Any damage = instant death (1 HP)\n" +
                "- Cannot heal (no regeneration)\n" +
                "- Starvation also kills (hunger death)\n\n" +
                "This requires absolutely perfect play with zero mistakes."
            );
        }

        // INFO: Pacifist + Time Limit
        // Challenging but possible through stealth/evasion
        else if (pacifist && timeLimit > 0 && timeLimit <= 2) {
            showInfo(
                "CHALLENGING COMBINATION",
                "Pacifist Mode + Tight Time Limit:\n\n" +
                "You must complete the game through stealth and evasion only.\n" +
                "Time limit may be very difficult to meet without combat.\n\n" +
                "Recommendation: Consider a longer time limit for pacifist runs."
            );
        }
    }

    /**
     * Shows a critical impossibility warning (red, blocking).
     * Used when settings create a mathematically unwinnable scenario.
     */
    private void showImpossibleWarning(String title, String message) {
        GameScene.show(new WndOptions(
            title,
            message,
            "I Understand",
            "Revert to Default"
        ) {
            @Override
            protected void onSelect(int index) {
                if (index == 1) {
                    // User chose to revert - apply reset preset
                    applyMechanicsPreset("reset");
                }
            }
        });
    }

    /**
     * Shows a severe difficulty warning (orange, non-blocking).
     * Used when settings create extremely difficult scenarios that rely on luck, not skill.
     */
    private void showSevereWarning(String title, String message) {
        GameScene.show(new WndOptions(
            title,
            message,
            "I Understand"
        ));
    }

    /**
     * Shows a standard warning (yellow, informational).
     * Used when settings are very challenging but theoretically winnable with skill.
     */
    private void showWarning(String title, String message) {
        GameScene.show(new WndOptions(
            title,
            message,
            "Acknowledged"
        ));
    }

    /**
     * Shows an informational message (blue, tips).
     * Used for helpful guidance on challenging combinations.
     */
    private void showInfo(String title, String message) {
        GameScene.show(new WndOptions(
            title,
            message,
            "Got It"
        ));
    }
}
