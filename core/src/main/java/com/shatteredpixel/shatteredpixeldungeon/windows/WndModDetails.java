package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.*;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.io.IOException;

/**
 * Detailed information window for a single mod.
 * Shows comprehensive mod details including dependencies, conflicts, and permissions.
 */
public class WndModDetails extends Window {
    private Mod mod;
    private ModRegistry modRegistry;
    private int windowWidth;
    private int windowHeight;

    public WndModDetails(Mod mod, ModRegistry modRegistry) {
        super();
        this.mod = mod;
        this.modRegistry = modRegistry;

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
     * Build all mod details content
     */
    private int buildContent(Component parent, int w) {
        int y = 12;
        int leftMargin = 12;
        int contentWidth = w - 24;

        // Title: Mod name and version
        RenderedTextBlock title = PixelScene.renderTextBlock(mod.name + " v" + mod.version, 10);
        title.hardlight(TITLE_COLOR);
        title.setPos(leftMargin, y);
        parent.add(title);
        y += title.height() + 6;

        // Author and installation date
        RenderedTextBlock author = PixelScene.renderTextBlock(
            "by " + (mod.author.isEmpty() ? "Unknown" : mod.author), 7);
        author.hardlight(0xCCCCCC);
        author.setPos(leftMargin, y);
        parent.add(author);
        y += author.height() + 2;

        // Description
        if (!mod.description.isEmpty()) {
            RenderedTextBlock desc = PixelScene.renderTextBlock(mod.description, 7);
            desc.hardlight(0xFFFFFF);
            desc.maxWidth(contentWidth);
            desc.setPos(leftMargin, y);
            parent.add(desc);
            y += desc.height() + 8;
        }

        // File path
        RenderedTextBlock path = PixelScene.renderTextBlock("Path: " + mod.installPath, 6);
        path.hardlight(0x999999);
        path.maxWidth(contentWidth);
        path.setPos(leftMargin, y);
        parent.add(path);
        y += path.height() + 12;

        // Dependencies section
        if (!mod.dependencies.isEmpty()) {
            y = buildDependenciesSection(parent, w, y, leftMargin, contentWidth);
        }

        // Conflicts section
        if (!mod.conflicts.isEmpty()) {
            y = buildConflictsSection(parent, w, y, leftMargin, contentWidth);
        }

        // Hooks section
        if (!mod.hooks.isEmpty()) {
            y = buildHooksSection(parent, w, y, leftMargin, contentWidth);
        }

        // Permissions section
        if (!mod.permissions.isEmpty()) {
            y = buildPermissionsSection(parent, w, y, leftMargin, contentWidth);
        }

        // Action buttons
        y += 12;
        int buttonWidth = 55;
        int buttonHeight = 18;
        int buttonSpacing = 4;
        int buttonsStartX = (w - (buttonWidth * 2 + buttonSpacing)) / 2;

        StyledButton btnToggle = new StyledButton(Chrome.Type.GREY_BUTTON, mod.enabled ? "Disable" : "Enable") {
            @Override
            protected void onClick() {
                try {
                    if (mod.enabled) {
                        modRegistry.disableMod(mod.id);
                    } else {
                        modRegistry.enableMod(mod.id);
                    }
                    modRegistry.saveRegistry();
                    hide();
                } catch (Mod.ModValidationException | IOException e) {
                    // Show error
                }
            }
        };
        btnToggle.setRect(buttonsStartX, y, buttonWidth, buttonHeight);
        parent.add(btnToggle);

        RedButton btnRemove = new RedButton("Remove") {
            @Override
            protected void onClick() {
                try {
                    modRegistry.uninstallMod(mod.id);
                    modRegistry.saveRegistry();
                    hide();
                } catch (Exception e) {
                    // Handle error
                }
            }
        };
        btnRemove.setRect(buttonsStartX + buttonWidth + buttonSpacing, y, buttonWidth, buttonHeight);
        parent.add(btnRemove);

        y += buttonHeight + 12;
        return y;
    }

    /**
     * Build dependencies section
     */
    private int buildDependenciesSection(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Dependencies", 9);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 4;

        for (Mod.ModDependency dep : mod.dependencies) {
            Mod required = modRegistry.getModById(dep.modId);
            boolean installed = required != null;

            RenderedTextBlock depText = PixelScene.renderTextBlock(
                "• " + dep.modId + (installed ? "" : " (MISSING)"), 7);
            depText.hardlight(installed ? 0xCCCCCC : 0xFF4444);
            depText.maxWidth(contentWidth);
            depText.setPos(leftMargin + 8, y);
            parent.add(depText);
            y += depText.height() + 2;
        }

        return y + 6 - startY;
    }

    /**
     * Build conflicts section
     */
    private int buildConflictsSection(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Known Conflicts", 9);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 4;

        for (String conflictId : mod.conflicts) {
            RenderedTextBlock conflictText = PixelScene.renderTextBlock("• " + conflictId, 7);
            conflictText.hardlight(0xFF4444);
            conflictText.maxWidth(contentWidth);
            conflictText.setPos(leftMargin + 8, y);
            parent.add(conflictText);
            y += conflictText.height() + 2;
        }

        return y + 6 - startY;
    }

    /**
     * Build hooks section
     */
    private int buildHooksSection(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Game Hooks", 9);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 4;

        for (Mod.ModHook hook : mod.hooks) {
            RenderedTextBlock hookText = PixelScene.renderTextBlock("• " + hook.hookId + " (priority: " + hook.priority + ")", 7);
            hookText.hardlight(0xCCCCCC);
            hookText.maxWidth(contentWidth);
            hookText.setPos(leftMargin + 8, y);
            parent.add(hookText);
            y += hookText.height() + 2;
        }

        return y + 6 - startY;
    }

    /**
     * Build permissions section
     */
    private int buildPermissionsSection(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Permissions", 9);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 4;

        for (Mod.ModPermission perm : mod.permissions) {
            RenderedTextBlock permText = PixelScene.renderTextBlock("• " + perm.name(), 7);
            permText.hardlight(0xCCCCCC);
            permText.maxWidth(contentWidth);
            permText.setPos(leftMargin + 8, y);
            parent.add(permText);
            y += permText.height() + 2;
        }

        return y + 6 - startY;
    }
}
