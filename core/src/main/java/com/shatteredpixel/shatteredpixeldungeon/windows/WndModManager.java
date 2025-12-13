package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.*;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.List;

/**
 * Main mod management window.
 * Displays all installed mods (enabled and disabled) with quick actions.
 */
public class WndModManager extends Window {
    private ModRegistry modRegistry;
    private int windowWidth;
    private int windowHeight;

    /**
     * No-arg constructor using ModRegistry singleton
     */
    public WndModManager() {
        this(ModRegistry.getInstance());
    }

    public WndModManager(ModRegistry modRegistry) {
        super();
        this.modRegistry = modRegistry;

        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        // Calculate responsive window size with safe insets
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
     * Build all content sections
     */
    private int buildContent(Component parent, int w) {
        int y = 12;

        // Title
        RenderedTextBlock title = PixelScene.renderTextBlock("Mod Manager", 12);
        title.hardlight(TITLE_COLOR);
        title.setPos((w - title.width()) / 2, y);
        parent.add(title);
        y += title.height() + 12;

        // Enabled mods section
        if (!modRegistry.getEnabledMods().isEmpty()) {
            y += buildSection(parent, w, y, "Enabled Mods", modRegistry.getEnabledMods(), true);
        }

        // Disabled mods section
        List<Mod> disabledMods = modRegistry.getAllMods();
        disabledMods.removeAll(modRegistry.getEnabledMods());
        if (!disabledMods.isEmpty()) {
            y += buildSection(parent, w, y, "Disabled Mods", disabledMods, false);
        }

        // Empty state
        if (modRegistry.getTotalModCount() == 0) {
            RenderedTextBlock empty = PixelScene.renderTextBlock("No mods installed", 8);
            empty.hardlight(0x999999);
            empty.setPos((w - empty.width()) / 2, y + 20);
            parent.add(empty);
            y += 50;
        }

        y += 12;
        return y;
    }

    /**
     * Build a section of mods (enabled or disabled)
     */
    private int buildSection(Component parent, int w, int startY, String title, List<Mod> mods, boolean enabled) {
        int y = startY;

        // Section header
        RenderedTextBlock header = PixelScene.renderTextBlock(title, 9);
        header.hardlight(TITLE_COLOR);
        header.setPos(12, y);
        parent.add(header);
        y += header.height() + 6;

        // Mod items
        int itemHeight = 20;
        for (Mod mod : mods) {
            y = buildModItem(parent, w, y, mod, enabled);
        }

        return y + 6 - startY; // Return height of this section
    }

    /**
     * Build a single mod list item
     */
    private int buildModItem(Component parent, int w, int y, Mod mod, boolean enabled) {
        // Mod name
        RenderedTextBlock nameText = PixelScene.renderTextBlock(mod.name, 8);
        nameText.hardlight(enabled ? 0xFFFFFF : 0x999999);
        nameText.setPos(16, y);
        parent.add(nameText);

        // Version (right aligned)
        RenderedTextBlock versionText = PixelScene.renderTextBlock("v" + mod.version, 6);
        versionText.hardlight(0xCCCCCC);
        versionText.setPos(w - versionText.width() - 50, y + 2);
        parent.add(versionText);

        // Author on next line
        RenderedTextBlock authorText = PixelScene
                .renderTextBlock("by " + (mod.author.isEmpty() ? "Unknown" : mod.author), 6);
        authorText.hardlight(0x999999);
        authorText.setPos(16, y + 10);
        parent.add(authorText);

        // Buttons
        int buttonWidth = 45;
        int buttonHeight = 16;
        int buttonY = y + 2;
        int buttonSpacing = 3;

        StyledButton btnToggle = new StyledButton(Chrome.Type.GREY_BUTTON, enabled ? "Disable" : "Enable") {
            @Override
            protected void onClick() {
                try {
                    if (enabled) {
                        modRegistry.disableMod(mod.id);
                    } else {
                        modRegistry.enableMod(mod.id);
                    }
                    modRegistry.saveRegistry();
                    // Refresh would happen here (remake window)
                } catch (Exception e) {
                    // Handle error
                }
            }
        };
        btnToggle.setRect(w - (buttonWidth * 3 + buttonSpacing * 2) - 10, buttonY, buttonWidth, buttonHeight);
        parent.add(btnToggle);

        StyledButton btnDetails = new StyledButton(Chrome.Type.GREY_BUTTON, "Details") {
            @Override
            protected void onClick() {
                GameScene.show(new WndModDetails(mod, modRegistry));
            }
        };
        btnDetails.setRect(w - (buttonWidth * 2 + buttonSpacing) - 10, buttonY, buttonWidth, buttonHeight);
        parent.add(btnDetails);

        RedButton btnRemove = new RedButton("Remove") {
            @Override
            protected void onClick() {
                try {
                    modRegistry.uninstallMod(mod.id);
                    modRegistry.saveRegistry();
                    // Refresh would happen here
                } catch (Exception e) {
                    // Handle error
                }
            }
        };
        btnRemove.setRect(w - buttonWidth - 10, buttonY, buttonWidth, buttonHeight);
        parent.add(btnRemove);

        return 24; // Return height used by this item
    }
}
