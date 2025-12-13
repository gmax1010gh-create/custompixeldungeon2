package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

/**
 * Warning dialog for mod conflicts.
 * Shows conflict details and allows user to proceed or cancel.
 */
public class WndConflictResolver extends Window {
    private ConflictResolver.ConflictReport report;
    private boolean resolved;
    private int windowWidth;
    private int windowHeight;

    public WndConflictResolver(ConflictResolver.ConflictReport report) {
        super();
        this.report = report;
        this.resolved = false;

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        // Calculate smaller window size (80% x 60%)
        RectF all = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left;
        all.right = blk.right;
        RectF scaled = all.scale(1f / PixelScene.defaultZoom);
        int availW = (int) (cam.width - scaled.left - scaled.right);
        int availH = (int) (cam.height - scaled.top - scaled.bottom);
        windowWidth = (int) (availW * 0.80f);
        windowHeight = (int) (availH * 0.60f);
        resize(windowWidth, windowHeight);

        // Build content
        Component content = new Component();
        int contentHeight = buildContent(content, windowWidth);
        content.setSize(windowWidth, contentHeight);

        // Calculate proper scroll pane height (leaving room for buttons)
        int buttonHeight = com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants.getButtonHeight();
        // Add scrollable content
        ScrollPane sp = new ScrollPane(content);
        add(sp);
        sp.setRect(0, 0, windowWidth, windowHeight - buttonHeight - 10);

        // Action buttons at bottom
        int buttonWidth = 60;
        int buttonSpacing = 4;
        int y = windowHeight - buttonHeight - 5;

        RedButton btnCancel = new RedButton("Cancel") {
            @Override
            protected void onClick() {
                resolved = false;
                hide();
            }
        };
        btnCancel.setRect((windowWidth / 2) - buttonWidth - buttonSpacing / 2, y, buttonWidth, buttonHeight);
        add(btnCancel);

        StyledButton btnTryAnyway = new StyledButton(Chrome.Type.GREY_BUTTON, "Try Anyway") {
            @Override
            protected void onClick() {
                resolved = true;
                hide();
            }
        };
        btnTryAnyway.setRect((windowWidth / 2) + buttonSpacing / 2, y, buttonWidth, buttonHeight);
        add(btnTryAnyway);
    }

    /**
     * Build conflict warning content
     */
    private int buildContent(Component parent, int w) {
        int y = 12;
        int leftMargin = 12;
        int contentWidth = w - 24;

        // Warning header
        RenderedTextBlock warning = PixelScene.renderTextBlock("⚠ MOD CONFLICTS DETECTED", 9);
        warning.hardlight(0xFF4444);  // Red
        warning.setPos((w - warning.width()) / 2, y);
        parent.add(warning);
        y += warning.height() + 8;

        // Summary
        RenderedTextBlock summary = PixelScene.renderTextBlock(
            report.getConflicts().size() + " conflict(s) found. Enabling this mod may cause problems.", 7);
        summary.hardlight(0xFFFFFF);
        summary.maxWidth(contentWidth);
        summary.setPos(leftMargin, y);
        parent.add(summary);
        y += summary.height() + 8;

        // Conflicts list
        if (!report.getConflicts().isEmpty()) {
            y = buildConflictsList(parent, w, y, leftMargin, contentWidth);
        }

        // Warnings list
        if (!report.getWarnings().isEmpty()) {
            y = buildWarningsList(parent, w, y, leftMargin, contentWidth);
        }

        // Recommendation
        RenderedTextBlock recommendation = PixelScene.renderTextBlock(
            "Consider disabling conflicting mods before proceeding.", 7);
        recommendation.hardlight(0xFFAA00);  // Orange
        recommendation.maxWidth(contentWidth);
        recommendation.setPos(leftMargin, y);
        parent.add(recommendation);
        y += recommendation.height() + 8;

        return y;
    }

    /**
     * Build list of conflicts
     */
    private int buildConflictsList(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Conflicts:", 8);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 3;

        for (ConflictResolver.Conflict conflict : report.getConflicts()) {
            RenderedTextBlock conflictText = PixelScene.renderTextBlock("• " + conflict.message, 6);
            conflictText.hardlight(0xFF4444);
            conflictText.maxWidth(contentWidth - 8);
            conflictText.setPos(leftMargin + 8, y);
            parent.add(conflictText);
            y += conflictText.height() + 2;
        }

        return y + 4 - startY;
    }

    /**
     * Build list of warnings
     */
    private int buildWarningsList(Component parent, int w, int startY, int leftMargin, int contentWidth) {
        int y = startY;

        RenderedTextBlock header = PixelScene.renderTextBlock("Warnings:", 8);
        header.hardlight(TITLE_COLOR);
        header.setPos(leftMargin, y);
        parent.add(header);
        y += header.height() + 3;

        for (ConflictResolver.Conflict warning : report.getWarnings()) {
            RenderedTextBlock warningText = PixelScene.renderTextBlock("• " + warning.message, 6);
            warningText.hardlight(0xFFAA00);
            warningText.maxWidth(contentWidth - 8);
            warningText.setPos(leftMargin + 8, y);
            parent.add(warningText);
            y += warningText.height() + 2;
        }

        return y + 4 - startY;
    }

    /**
     * Check if user resolved the conflict (clicked "Try Anyway")
     */
    public boolean isResolved() {
        return resolved;
    }
}
