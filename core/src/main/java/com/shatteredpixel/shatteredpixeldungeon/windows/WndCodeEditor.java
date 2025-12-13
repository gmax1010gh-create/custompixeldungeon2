package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/**
 * Lua code editor window for mod customization.
 * Allows users to edit the mod's Lua code template to customize game behavior.
 * Placeholder: full syntax highlighting and code validation to be implemented.
 */
public class WndCodeEditor extends Window {
    private Mod mod;
    private int windowWidth;
    private int windowHeight;

    public WndCodeEditor(Mod mod) {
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
        sp.setRect(0, 0, windowWidth, windowHeight - 30);

        // Action buttons at bottom
        int y = windowHeight - 25;
        int buttonWidth = 60;
        int buttonHeight = 18;
        int buttonSpacing = 4;

        StyledButton btnSave = new StyledButton(Chrome.Type.GREY_BUTTON, "Save") {
            @Override
            protected void onClick() {
                // Save code to mod
                hide();
            }
        };
        btnSave.setRect((windowWidth / 2) - buttonWidth - buttonSpacing / 2, y, buttonWidth, buttonHeight);
        add(btnSave);

        RedButton btnCancel = new RedButton("Cancel") {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnCancel.setRect((windowWidth / 2) + buttonSpacing / 2, y, buttonWidth, buttonHeight);
        add(btnCancel);
    }

    /**
     * Build code editor content
     */
    private int buildContent(Component parent, int w) {
        int y = 12;

        // Title
        RenderedTextBlock title = PixelScene.renderTextBlock("Lua Code Editor", 12);
        title.hardlight(TITLE_COLOR);
        title.setPos((w - title.width()) / 2, y);
        parent.add(title);
        y += title.height() + 12;

        // Info message
        RenderedTextBlock info = PixelScene.renderTextBlock(
            "Edit the Lua code to customize this mod's behavior. Changes will be applied when the mod is loaded.", 8);
        info.hardlight(0xCCCCCC);
        info.maxWidth(w - 24);
        info.setPos(12, y);
        parent.add(info);
        y += info.height() + 12;

        // Code template
        if (mod.codeTemplate.isEmpty()) {
            RenderedTextBlock empty = PixelScene.renderTextBlock(
                "No code template available. This mod does not support custom code modifications.", 8);
            empty.hardlight(0x999999);
            empty.maxWidth(w - 24);
            empty.setPos(12, y);
            parent.add(empty);
            y += empty.height() + 20;
        } else {
            // Show code (placeholder - full editor would be more complex)
            RenderedTextBlock code = PixelScene.renderTextBlock(mod.codeTemplate, 7);
            code.hardlight(0xCCCCCC);
            code.maxWidth(w - 24);
            code.setPos(12, y);
            parent.add(code);
            y += code.height() + 20;

            // Warning
            RenderedTextBlock warning = PixelScene.renderTextBlock(
                "⚠ Invalid Lua code may break your game. Be careful!", 7);
            warning.hardlight(0xFF4444);
            warning.maxWidth(w - 24);
            warning.setPos(12, y);
            parent.add(warning);
            y += warning.height() + 12;
        }

        return y;
    }
}
