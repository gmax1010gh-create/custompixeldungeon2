package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.shatteredpixel.shatteredpixeldungeon.windows.Callbacks.*;

import java.util.Map;
import java.util.LinkedHashMap;

public class WndItems extends Window {

    private Map<OptionSlider, String> sliderKeys = new LinkedHashMap<>();
    private Map<CheckBox, String> checkboxKeys = new LinkedHashMap<>();

    public WndItems() {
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
        int contentHeight = buildItemsContent(content, w);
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
    }

    private int buildItemsContent(Component content, int w) {
        int spacing = 6;
        int leftCol = 16;
        int y = 12;

        // ===== CUSTOM MODE GATE =====
        if (!SPDSettings.customMode()) {
            RenderedTextBlock warning = PixelScene.renderTextBlock(
                    "Enable Custom Mode to modify items.", 8);
            warning.setPos(leftCol, y);
            content.add(warning);
            return y + 20;
        }

        // ===== GEAR SECTION =====
        RenderedTextBlock gearLabel = PixelScene.renderTextBlock("Gear", 9);
        gearLabel.hardlight(Window.TITLE_COLOR);
        gearLabel.setPos(leftCol, y);
        content.add(gearLabel);
        y += gearLabel.height() + 2;

        y = addItemSlider(content, "Upgrade Success Rate", "custom_upgrade_chance", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_upgrade_chance", value);
                    }
                });

        y = addItemSlider(content, "Enchant/Glyph Rate", "custom_enchant_chance", 0, 100, 10,
                0.0f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_enchant_chance", value);
                    }
                });

        y = addItemSlider(content, "Auto-Identify Rate", "custom_identify_chance", 0, 100, 0,
                0.0f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_identify_chance", value);
                    }
                });

        y = addItemSlider(content, "Armor Defense Multiplier", "custom_armor_defense", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_armor_defense", value);
                    }
                });

        y = addItemSlider(content, "Armor Evasion Multiplier", "custom_armor_evasion", 1, 50, 10,
                0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_armor_evasion", value);
                    }
                });

        y = addItemSlider(content, "Armor STR Requirement", "custom_armor_str_req", 1, 30, 10,
                0.1f, 3.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_armor_str_req", value);
                    }
                });

        y = addItemSlider(content, "Ring Effect Multiplier", "custom_ring_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_ring_effect", value);
                    }
                });

        y = addItemSlider(content, "Artifact Charge Rate", "custom_artifact_charge", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_artifact_charge", value);
                    }
                });

        y = addItemSlider(content, "Trinket Effect Multiplier", "custom_trinket_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_trinket_effect", value);
                    }
                });

        y += spacing;

        y = addItemCheckbox(content, "Auto-Identify All", "custom_auto_identify", false, leftCol, y, w,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_auto_identify", value);
                    }
                });

        y = addItemCheckbox(content, "Infinite Artifact Charges", "custom_artifact_infinite_charges", false, leftCol, y,
                w, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_artifact_infinite_charges", value);
                    }
                });

        y += spacing + 6;

        // ===== WEAPONS SECTION =====
        RenderedTextBlock weaponsLabel = PixelScene.renderTextBlock("Weapons", 9);
        weaponsLabel.hardlight(Window.TITLE_COLOR);
        weaponsLabel.setPos(leftCol, y);
        content.add(weaponsLabel);
        y += weaponsLabel.height() + 2;

        y = addItemSlider(content, "Weapon Damage Multiplier", "custom_weapon_damage", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_weapon_damage", value);
                    }
                });

        y = addItemSlider(content, "Weapon Accuracy Multiplier", "custom_weapon_accuracy", 1, 50, 10,
                0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_weapon_accuracy", value);
                    }
                });

        y = addItemSlider(content, "Thrown Weapon Durability", "custom_weapon_durability", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_weapon_durability", value);
                    }
                });

        y = addItemSlider(content, "Attack Speed", "custom_weapon_speed", 1, 50, 10,
                0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_weapon_speed", value);
                    }
                });

        y = addItemSlider(content, "Critical Hit Chance", "custom_crit_chance", 0, 100, 0,
                0.0f, 100.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_crit_chance", (int) value);
                    }
                });

        y = addItemSlider(content, "Wand Damage Multiplier", "custom_wand_damage", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_wand_damage", value);
                    }
                });

        y = addItemSlider(content, "Wand Charges Multiplier", "custom_wand_charges", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_wand_charges", value);
                    }
                });

        y = addItemSlider(content, "Wand Recharge Speed", "custom_wand_recharge", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_wand_recharge", value);
                    }
                });

        y += spacing;

        y = addItemCheckbox(content, "Infinite Wand Charges", "custom_wand_infinite_charges", false, leftCol, y, w,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_wand_infinite_charges", value);
                    }
                });

        y += spacing + 6;

        // ===== CONSUMABLES SECTION =====
        RenderedTextBlock consumablesLabel = PixelScene.renderTextBlock("Consumables", 9);
        consumablesLabel.hardlight(Window.TITLE_COLOR);
        consumablesLabel.setPos(leftCol, y);
        content.add(consumablesLabel);
        y += consumablesLabel.height() + 2;

        y = addItemSlider(content, "Potion Effect Multiplier", "custom_potion_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_potion_effect", value);
                    }
                });

        y = addItemSlider(content, "Scroll Effect Multiplier", "custom_scroll_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_scroll_effect", value);
                    }
                });

        y = addItemSlider(content, "Food Healing Multiplier", "custom_food_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_food_effect", value);
                    }
                });

        y = addItemSlider(content, "Seed Effect Multiplier", "custom_seed_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_seed_effect", value);
                    }
                });

        y = addItemSlider(content, "Gold Drop Multiplier", "custom_gold_drop", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_gold_drop", value);
                    }
                });

        y = addItemSlider(content, "Dewdrop Healing Multiplier", "custom_dewdrop_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_dewdrop_effect", value);
                    }
                });

        y = addItemSlider(content, "Torch Duration Multiplier", "custom_torch_duration", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_torch_duration", value);
                    }
                });

        y = addItemSlider(content, "Honeypot Effect Multiplier", "custom_honeypot_effect", 1, 100, 10,
                0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
                    @Override
                    public void call(float value) {
                        SPDSettings.put("custom_honeypot_effect", value);
                    }
                });

        y += spacing;

        y = addItemCheckbox(content, "Infinite Consumables", "custom_infinite_consumables", false, leftCol, y, w,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_infinite_consumables", value);
                    }
                });

        y = addItemCheckbox(content, "Auto-Identify Consumables", "custom_auto_identify_consumables", false, leftCol, y,
                w, new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_auto_identify_consumables", value);
                    }
                });

        y = addItemCheckbox(content, "Infinite Keys", "custom_infinite_keys", false, leftCol, y, w, new BoolCallback() {
            @Override
            public void call(boolean value) {
                SPDSettings.put("custom_infinite_keys", value);
            }
        });

        y = addItemCheckbox(content, "Infinite Ankh", "custom_infinite_ankh", false, leftCol, y, w, new BoolCallback() {
            @Override
            public void call(boolean value) {
                SPDSettings.put("custom_infinite_ankh", value);
            }
        });

        y = addItemCheckbox(content, "Infinite Stones", "custom_infinite_stones", false, leftCol, y, w,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_infinite_stones", value);
                    }
                });

        y = addItemCheckbox(content, "Infinite Stylus", "custom_infinite_stylus", false, leftCol, y, w,
                new BoolCallback() {
                    @Override
                    public void call(boolean value) {
                        SPDSettings.put("custom_infinite_stylus", value);
                    }
                });

        y += spacing + 6;

        // Reset to Defaults button (WCAG 2.1 AAA: platform-aware sizing)
        int resetButtonHeight = AccessibilityConstants.getButtonHeight();
        int resetButtonTextSize = AccessibilityConstants.getButtonTextSize();
        RedButton resetBtn = new RedButton("Reset to Defaults", resetButtonTextSize) {
            @Override
            protected void onClick() {
                super.onClick();
                // Gear defaults
                SPDSettings.put("custom_upgrade_chance", 1.0f);
                SPDSettings.put("custom_enchant_chance", 1.0f);
                SPDSettings.put("custom_identify_chance", 0.0f);
                SPDSettings.put("custom_armor_defense", 1.0f);
                SPDSettings.put("custom_armor_evasion", 1.0f);
                SPDSettings.put("custom_armor_str_req", 1.0f);
                SPDSettings.put("custom_ring_effect", 1.0f);
                SPDSettings.put("custom_artifact_charge", 1.0f);
                SPDSettings.put("custom_trinket_effect", 1.0f);
                SPDSettings.put("custom_auto_identify", false);
                SPDSettings.put("custom_artifact_infinite_charges", false);
                // Weapons defaults
                SPDSettings.put("custom_weapon_damage", 1.0f);
                SPDSettings.put("custom_weapon_accuracy", 1.0f);
                SPDSettings.put("custom_weapon_durability", 1.0f);
                SPDSettings.put("custom_weapon_speed", 1.0f);
                SPDSettings.put("custom_crit_chance", 0);
                SPDSettings.put("custom_wand_damage", 1.0f);
                SPDSettings.put("custom_wand_charges", 1.0f);
                SPDSettings.put("custom_wand_recharge", 1.0f);
                SPDSettings.put("custom_wand_infinite_charges", false);
                // Consumables defaults
                SPDSettings.put("custom_potion_effect", 1.0f);
                SPDSettings.put("custom_scroll_effect", 1.0f);
                SPDSettings.put("custom_food_effect", 1.0f);
                SPDSettings.put("custom_seed_effect", 1.0f);
                SPDSettings.put("custom_gold_drop", 1.0f);
                SPDSettings.put("custom_dewdrop_effect", 1.0f);
                SPDSettings.put("custom_torch_duration", 1.0f);
                SPDSettings.put("custom_honeypot_effect", 1.0f);
                SPDSettings.put("custom_infinite_consumables", false);
                SPDSettings.put("custom_auto_identify_consumables", false);
                SPDSettings.put("custom_infinite_keys", false);
                SPDSettings.put("custom_infinite_ankh", false);
                SPDSettings.put("custom_infinite_stones", false);
                SPDSettings.put("custom_infinite_stylus", false);

                refreshAllUIValues();
            }
        };
        resetBtn.setRect(leftCol, y, w - leftCol - 20, resetButtonHeight);
        content.add(resetBtn);

        return y + 24;
    }

    private void refreshAllUIValues() {
        for (Map.Entry<CheckBox, String> entry : checkboxKeys.entrySet()) {
            entry.getKey().checked(SPDSettings.getBoolean(entry.getValue(), false));
        }
        for (Map.Entry<OptionSlider, String> entry : sliderKeys.entrySet()) {
            OptionSlider slider = entry.getKey();
            String key = entry.getValue();
            float value = SPDSettings.getFloat(key, 0);
            if (key.equals("custom_crit_chance")) {
                slider.setSelectedValue((int) value);
            } else {
                slider.setSelectedValue(Math.round(value * 10f));
            }
        }
    }

    private int addItemSlider(Component parent, String label, String settingKey,
            int min, int max, int defaultValue, float minVal, float maxVal, int x, int y, int w,
            final FloatCallback callback) {

        RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
        labelText.setPos(x, y);
        parent.add(labelText);

        float savedValue = SPDSettings.getFloat(settingKey, defaultValue / 10f);
        int savedIntValue = Math.round(savedValue * 10f);
        if (savedIntValue < min)
            savedIntValue = min;
        if (savedIntValue > max)
            savedIntValue = max;

        OptionSlider slider = new OptionSlider(label, String.format("%.1f", minVal) + "x",
                String.format("%.1f", maxVal) + "x", min, max) {
            @Override
            protected void onChange() {
                float value = getSelectedValue() / 10f;
                callback.call(value);
            }
        };
        slider.setSelectedValue(savedIntValue);
        int itemsSliderHeight = AccessibilityConstants.getSliderHeight();
        slider.setRect(x + 100, y - 2, w - x - 120, itemsSliderHeight);
        parent.add(slider);
        sliderKeys.put(slider, settingKey);

        return (int) (Math.max(labelText.bottom(), slider.bottom()) + 6);
    }

    private int addItemCheckbox(Component parent, String label, String settingKey,
            boolean defaultValue, int x, int y, int w, final BoolCallback callback) {

        boolean checked = SPDSettings.getBoolean(settingKey, defaultValue);
        CheckBox checkbox = new CheckBox(label) {
            @Override
            protected void onClick() {
                super.onClick();
                callback.call(checked());
            }
        };
        checkbox.checked(checked);
        int itemsCheckboxHeight = AccessibilityConstants.getCheckBoxHeight();
        checkbox.setRect(x, y, w - x - 20, itemsCheckboxHeight);
        parent.add(checkbox);
        checkboxKeys.put(checkbox, settingKey);
        return (int) (checkbox.bottom() + 6);
    }
}
