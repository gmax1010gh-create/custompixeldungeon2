package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;

/**
 * Window showing custom run modifier settings.
 * Displays currently active modifiers and allows applying configuration.
 */
public class WndCustomRunConfig extends Window {

    private static final int WIDTH = 220;
    private static final int HEIGHT = 300;

    private CustomRunConfig config;
    private Callback onApply;

    private Component content;
    private ScrollPane sp;

    public WndCustomRunConfig(CustomRunConfig config, Callback onApply) {
        super();

        this.config = config;
        this.onApply = onApply;

        resize(WIDTH, HEIGHT);

        content = new Component();
        float pos = 2;

        // === TITLE ===
        RenderedTextBlock title = PixelScene.renderTextBlock("MODIFICATIONS", 10);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2, pos);
        PixelScene.align(title);
        content.add(title);
        pos = title.bottom() + 6;

        // === CONFIG SUMMARY ===
        pos = addSectionTitle(content, "Current Settings", pos);

        StringBuilder summary = new StringBuilder();
        summary.append("Combat: ").append(String.format("%.1f", config.combat.enemyHealthMultiplier))
                .append("x HP, ").append(String.format("%.1f", config.combat.enemyDamageMultiplier)).append("x Dmg\n");
        summary.append("Resources: ").append(String.format("%.1f", config.resources.itemDropRateMultiplier))
                .append("x Drops\n");
        summary.append("Hero: ").append(String.format("%.1f", config.hero.healthMultiplier))
                .append("x HP\n");

        if (config.meta.chaosMode) {
            summary.append("CHAOS MODE ACTIVE\n");
        }

        RenderedTextBlock configInfo = PixelScene.renderTextBlock(summary.toString(), 6);
        configInfo.hardlight(0xCCCCCC);
        configInfo.maxWidth(WIDTH - 16);
        configInfo.setPos(8, pos);
        content.add(configInfo);
        pos = configInfo.bottom() + 8;

        // === ACTIONS ===
        pos = addSectionTitle(content, "Actions", pos);

        int componentHeight = AccessibilityConstants.getButtonHeight();

        // Randomize Button
        RedButton randomBtn = new RedButton("Randomize Modifiers") {
            @Override
            protected void onClick() {
                randomizeConfig();
                hide();
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene
                        .show(new WndCustomRunConfig(WndCustomRunConfig.this.config, WndCustomRunConfig.this.onApply));
            }
        };
        randomBtn.setSize(WIDTH - 16, componentHeight);
        randomBtn.setPos(8, pos);
        content.add(randomBtn);
        pos = randomBtn.bottom() + 4;

        // Reset Button
        RedButton resetBtn = new RedButton("Reset to Defaults") {
            @Override
            protected void onClick() {
                resetConfig();
                hide();
                com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene
                        .show(new WndCustomRunConfig(WndCustomRunConfig.this.config, WndCustomRunConfig.this.onApply));
            }
        };
        resetBtn.setSize(WIDTH - 16, componentHeight);
        resetBtn.setPos(8, pos);
        content.add(resetBtn);
        pos = resetBtn.bottom() + 12;

        // === STATUS ===
        String statusInfo = config.isCustomRun ? "Ready to start!" : "Config loaded";
        RenderedTextBlock statusText = PixelScene.renderTextBlock(statusInfo, 7);
        statusText.hardlight(0x88FF88);
        statusText.setPos((WIDTH - statusText.width()) / 2, pos);
        content.add(statusText);
        pos = statusText.bottom() + 4;

        // Set content size
        content.setSize(WIDTH, pos);

        // ScrollPane
        sp = new ScrollPane(content);
        sp.setRect(0, 0, WIDTH, HEIGHT - 22); // Leave room for bottom buttons
        add(sp);

        // === BOTTOM BUTTONS ===
        RedButton applyBtn = new RedButton("APPLY & START") {
            @Override
            protected void onClick() {
                hide();
                if (onApply != null) {
                    onApply.call();
                }
            }
        };
        applyBtn.setSize(92, componentHeight);
        applyBtn.setPos(4, HEIGHT - 22);
        add(applyBtn);

        RedButton cancelBtn = new RedButton("CANCEL") {
            @Override
            protected void onClick() {
                hide();
            }
        };
        cancelBtn.setSize(92, componentHeight);
        cancelBtn.setPos(WIDTH - 96, HEIGHT - 22);
        add(cancelBtn);
    }

    private float addSectionTitle(Component parent, String text, float pos) {
        com.watabou.noosa.ColorBlock separator = new com.watabou.noosa.ColorBlock(WIDTH - 16, 1, 0xFFFFFFFF);
        separator.x = 8;
        separator.y = pos;
        parent.add(separator);
        pos += 3;

        RenderedTextBlock title = PixelScene.renderTextBlock(text, 8);
        title.hardlight(Window.TITLE_COLOR);
        title.setPos((WIDTH - title.width()) / 2, pos);
        parent.add(title);
        pos = title.bottom() + 2;

        return pos;
    }

    private void randomizeConfig() {
        config.isCustomRun = true;

        // Combat
        config.combat.enemyHealthMultiplier = randomFloat(0.5f, 2.0f);
        config.combat.enemyDamageMultiplier = randomFloat(0.5f, 2.0f);
        config.combat.spawnRateMultiplier = randomFloat(0.5f, 2.0f);

        // Resources
        config.resources.itemDropRateMultiplier = randomFloat(0.5f, 2.0f);
        config.resources.goldDropMultiplier = randomFloat(0.5f, 2.0f);

        // Hero
        config.hero.healthMultiplier = randomFloat(0.5f, 1.5f);
        config.hero.damageMultiplier = randomFloat(0.5f, 1.5f);

        // Meta
        config.meta.chaosMode = com.watabou.utils.Random.Int(2) == 0;
    }

    private void resetConfig() {
        // Create a fresh config and copy values over
        CustomRunConfig fresh = new CustomRunConfig();

        // We can't just replace the reference, we have to copy values or use a copy
        // method if available.
        // Since we don't have a full copyFrom method, we'll just reset key fields for
        // now.
        config.isCustomRun = false;

        config.combat.enemyHealthMultiplier = 1.0f;
        config.combat.enemyDamageMultiplier = 1.0f;
        config.combat.spawnRateMultiplier = 1.0f;

        config.resources.itemDropRateMultiplier = 1.0f;
        config.resources.goldDropMultiplier = 1.0f;

        config.hero.healthMultiplier = 1.0f;
        config.hero.damageMultiplier = 1.0f;

        config.meta.chaosMode = false;
    }

    private float randomFloat(float min, float max) {
        return min + com.watabou.utils.Random.Float(max - min);
    }
}
