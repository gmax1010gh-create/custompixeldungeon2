package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/**
 * Asset replacement editor window.
 * Allows users to view and modify which game assets are replaced by a mod.
 * Two-column layout: original asset | custom replacement
 */
public class WndAssetEditor extends Window {
    private Mod mod;
    private int windowWidth;
    private int windowHeight;

    public WndAssetEditor(Mod mod) {
        super();
        this.mod = mod;

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        // Calculate responsive window size
        RectF all = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left;
        all.right = blk.right;
        RectF scaled = all.scale(1f / PixelScene.defaultZoom);
        int availW = (int) (cam.width - scaled.left - scaled.right);
        int availH = (int) (cam.height - scaled.top - scaled.bottom);
        windowWidth = (int) (availW * 0.95f);
        windowHeight = (int) (availH * 0.88f);
        resize(windowWidth, windowHeight);

        // Build content
        Component content = new Component();
        int contentHeight = buildContent(content, windowWidth);
        content.setSize(windowWidth, contentHeight);

        // Add scrollable content
        ScrollPane sp = new ScrollPane(content);
        add(sp);
        sp.setRect(0, 0, windowWidth, windowHeight);

        // Exit button
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(windowWidth - btnExit.width() - 5, 5);
        add(btnExit);
    }

    /**
     * Build asset editor content
     */
    private int buildContent(Component parent, int w) {
        int y = 12;

        // Title
        RenderedTextBlock title = PixelScene.renderTextBlock("Asset Replacements", 12);
        title.hardlight(TITLE_COLOR);
        title.setPos((w - title.width()) / 2, y);
        parent.add(title);
        y += title.height() + 12;

        // Instructions
        RenderedTextBlock instructions = PixelScene.renderTextBlock(
            "This mod replaces " + mod.assets.size() + " game asset(s)", 8);
        instructions.hardlight(0xCCCCCC);
        instructions.setPos(12, y);
        parent.add(instructions);
        y += instructions.height() + 12;

        // Asset list
        if (mod.assets.isEmpty()) {
            RenderedTextBlock empty = PixelScene.renderTextBlock("No asset replacements", 8);
            empty.hardlight(0x999999);
            empty.setPos(12, y);
            parent.add(empty);
            y += 30;
        } else {
            for (Mod.AssetReplacement asset : mod.assets) {
                y = buildAssetItem(parent, w, y, asset);
            }
        }

        y += 12;
        return y;
    }

    /**
     * Build a single asset item
     */
    private int buildAssetItem(Component parent, int w, int y, Mod.AssetReplacement asset) {
        // Original asset path
        RenderedTextBlock originalLabel = PixelScene.renderTextBlock("Original:", 7);
        originalLabel.hardlight(TITLE_COLOR);
        originalLabel.setPos(12, y);
        parent.add(originalLabel);

        RenderedTextBlock originalPath = PixelScene.renderTextBlock(asset.originalAsset, 6);
        originalPath.hardlight(0xCCCCCC);
        originalPath.maxWidth(w - 24);
        originalPath.setPos(12, y + 8);
        parent.add(originalPath);

        y += originalPath.height() + 4;

        // Replacement asset path
        RenderedTextBlock replacementLabel = PixelScene.renderTextBlock("Replacement:", 7);
        replacementLabel.hardlight(TITLE_COLOR);
        replacementLabel.setPos(12, y);
        parent.add(replacementLabel);

        RenderedTextBlock replacementPath = PixelScene.renderTextBlock(asset.replacementPath, 6);
        replacementPath.hardlight(0x44FF44);
        replacementPath.maxWidth(w - 24);
        replacementPath.setPos(12, y + 8);
        parent.add(replacementPath);

        y += replacementPath.height() + 12;

        return y;
    }
}
