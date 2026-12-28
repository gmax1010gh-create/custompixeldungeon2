/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModAssetManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndConflictResolver;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndFilePicker;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModCreator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModManager;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndModMarketplace;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.List;

/**
 * Full-screen hub for free community modding, conflict checking, mod creation,
 * local .zip importing, and launching dedicated Modded Runs (slots 301-305).
 */
public class ModificationsScene extends PixelScene {

    private Component bodyContent;
    private ScrollPane scrollPane;
    private int contentWidth;
    private float startX;
    private boolean portrait;

    @Override
    public void create() {
        super.create();

        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        try {
            Image background = new Image("interfaces/modifications_bg.png");
            background.scale.set(
                Math.max((float) w / background.width, (float) h / background.height));
            background.x = (w - background.width * background.scale.x) / 2;
            background.y = (h - background.height * background.scale.y) / 2;
            background.alpha(0.3f);
            add(background);
        } catch (Exception e) {
            ColorBlock bg = new ColorBlock(w, h, 0xFF1a1a2e);
            add(bg);
        }

        RectF insets = getCommonInsets();
        float safeX = insets.left;
        float safeY = insets.top;
        float safeW = w - insets.left - insets.right;
        float safeH = h - insets.top - insets.bottom;

        portrait = safeW < 220;
        int margin = portrait ? 8 : 16;
        contentWidth = (int) Math.min(safeW - margin * 2, 280);
        startX = safeX + (safeW - contentWidth) / 2f;
        float headerY = safeY + (portrait ? 6 : 10);

        // Exit button (top right, inset-safe, aligned with title row)
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                onBackPressed();
            }
        };
        float exitY = Math.max(safeY + 2f, headerY - (portrait ? 3f : 2f));
        btnExit.setRect(safeX + safeW - 22f, exitY, 20f, 20f);
        add(btnExit);

        // Title
        Image titleIcon = Icons.get(Icons.PREFS);
        if (portrait && titleIcon.height() > 12) {
            titleIcon.scale.set(12f / titleIcon.height());
        }
        titleIcon.x = startX;
        titleIcon.y = headerY;
        align(titleIcon);
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("MODIFICATIONS", portrait ? 9 : 12);
        title.hardlight(0xFFCC00);
        float titleMaxW = Math.max(60f, btnExit.left() - (titleIcon.x + titleIcon.width() + 6f) - 2f);
        if (title.width() > titleMaxW) {
            title.maxWidth((int) titleMaxW);
        }
        title.setPos(titleIcon.x + titleIcon.width() + 6, headerY + (portrait ? 2 : 1));
        align(title);
        add(title);

        // Fixed footer back button (always visible, outside scroll pane)
        int footerH = portrait ? 20 : 22;
        float footerY = safeY + safeH - footerH - 4f;
        StyledButton btnBack = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Back to Custom Mode", portrait ? 7 : 8) {
            @Override
            protected void onClick() {
                onBackPressed();
            }
        };
        btnBack.icon(Icons.get(Icons.EXIT));
        btnBack.setRect(startX, footerY, contentWidth, footerH);
        add(btnBack);

        float bodyTop = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 8;
        float bodyHeight = Math.max(60f, footerY - bodyTop - 4f);

        bodyContent = new Component();
        scrollPane = new ScrollPane(bodyContent);
        add(scrollPane);
        scrollPane.setRect(0, bodyTop, w, bodyHeight);

        rebuildBody();
        fadeIn();
    }

    private void rebuildBody() {
        bodyContent.destroyAll();

        ModRegistry registry = ModRegistry.getInstance();
        List<Mod> enabledMods = registry.getEnabledModsInLoadOrder();
        int enabledCount = enabledMods.size();
        int totalCount = registry.getTotalModCount();

        ConflictResolver resolver = registry.getConflictResolver() != null
            ? registry.getConflictResolver()
            : new ConflictResolver();
        ConflictResolver.ConflictReport report = resolver.detectConflicts(enabledMods, registry, true);
        int errCount = report.getErrorCount();
        int warnCount = report.getWarningCount();

        float pos = 2;
        int buttonHeight = portrait ? 20 : 22;
        int gap = portrait ? 6 : 8;

        // === STATUS SUMMARY CARD ===
        int cardBgCol = errCount > 0 ? 0x88551E1E : (warnCount > 0 ? 0x88554014 : 0x881E3B26);
        int statusTextCol = errCount > 0 ? 0xFF6666 : (warnCount > 0 ? 0xFFAA44 : 0x66FF88);

        String conflictWord = errCount > 0
            ? (errCount + " error(s), " + warnCount + " warning(s)")
            : (warnCount > 0 ? (warnCount + " warning(s)") : "0 conflicts");
        RenderedTextBlock statusHeadline = renderTextBlock(
            enabledCount + " Enabled / " + totalCount + " Installed  •  " + conflictWord,
            portrait ? 6 : 7);
        statusHeadline.hardlight(statusTextCol);
        statusHeadline.maxWidth(contentWidth - 12);

        RenderedTextBlock statusNote = renderTextBlock(
            "Customization Menu is automatically deactivated while mods are active; "
                + "modded runs use dedicated Modded Save slots (301–305).",
            6);
        statusNote.hardlight(0xCCCCCC);
        statusNote.maxWidth(contentWidth - 12);

        float cardH = statusHeadline.height() + statusNote.height() + 14;
        ColorBlock cardBg = new ColorBlock(contentWidth, cardH, cardBgCol);
        cardBg.x = startX;
        cardBg.y = pos;
        bodyContent.add(cardBg);

        ColorBlock stripe = new ColorBlock(3, cardH, statusTextCol | 0xFF000000);
        stripe.x = startX;
        stripe.y = pos;
        bodyContent.add(stripe);

        statusHeadline.setPos(startX + 7, pos + 5);
        bodyContent.add(statusHeadline);
        statusNote.setPos(startX + 7, statusHeadline.bottom() + 3);
        bodyContent.add(statusNote);
        pos += cardH + gap + 2;

        // === PLAY MODDED GAME (PRIMARY CTA) ===
        if (enabledCount > 0) {
            RedButton btnPlayModded = new RedButton("Play Modded Game", portrait ? 8 : 9) {
                @Override
                protected void onClick() {
                    tryLaunchModdedGame();
                }
            };
            btnPlayModded.icon(Icons.get(Icons.ENTER));
            btnPlayModded.setRect(startX, pos, contentWidth, buttonHeight + 2);
            bodyContent.add(btnPlayModded);
            pos += buttonHeight + 4;

            RenderedTextBlock playDesc = renderTextBlock(
                "Launch an isolated Modded Run (save slots 301–305)", 6);
            playDesc.hardlight(0xAACCAA);
            playDesc.maxWidth(contentWidth - 8);
            playDesc.setPos(startX + 4, pos);
            bodyContent.add(playDesc);
            pos = playDesc.bottom() + gap;
        }

        // === MANAGE INSTALLED MODS ===
        String manageLabel = "Manage Installed Mods (" + enabledCount + "/" + totalCount + ")";
        pos = addMenuAction(pos, buttonHeight, Icons.CHECKED, manageLabel,
            "Enable, disable, reorder priority, inspect, export, or remove mods",
            0x888888, () -> WndCustomizationBase.showModal(
                new WndModManager().setOnDismiss(this::rebuildBody)));

        // === CONFLICT TRACKER ===
        String conflictBadge = errCount > 0
            ? (errCount + " err / " + warnCount + " warn")
            : (warnCount > 0 ? (warnCount + " warning(s)") : "0 issues");
        int conflictLabelCol = errCount > 0 ? 0xFF6666 : (warnCount > 0 ? 0xFFAA44 : 0x66FF88);
        pos = addMenuAction(pos, buttonHeight, Icons.WARNING,
            "Conflict Tracker  [" + conflictBadge + "]",
            "Inspect hook, asset, version, and dependency conflicts and resolve them",
            conflictLabelCol, () -> WndCustomizationBase.showModal(
                new WndConflictResolver().setOnDismiss(this::rebuildBody)));

        // === CREATE A MOD ===
        pos = addMenuAction(pos, buttonHeight, Icons.CHANGES, "Create a Mod",
            "Create and share free community mods",
            0x888888, () -> WndCustomizationBase.showModal(
                new WndModCreator().setOnDismiss(this::rebuildBody)));

        // === COMMUNITY MODS (FREE) ===
        pos = addMenuAction(pos, buttonHeight, Icons.NEWS, "Community Mods (Free)",
            "Browse, download, install from URL, or upload free mods",
            0x888888, () -> WndCustomizationBase.showModal(
                new WndModMarketplace().setOnDismiss(this::rebuildBody)));

        // === IMPORT LOCAL .ZIP MOD ===
        pos = addMenuAction(pos, buttonHeight, Icons.BACKPACK, "Import Local .zip Mod",
            "Install a .zip or .c2mod package from device storage",
            0x888888, this::importLocalZip);

        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        bodyContent.setSize(cam.width, pos + 12);
        scrollPane.scrollTo(0, 0);
    }

    private float addMenuAction(float pos, int buttonHeight, Icons icon, String label,
                                String description, int descColor, Runnable action) {
        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, portrait ? 7 : 8) {
            @Override
            protected void onClick() {
                action.run();
            }
        };
        btn.icon(Icons.get(icon));
        btn.setRect(startX, pos, contentWidth, buttonHeight);
        bodyContent.add(btn);
        pos += buttonHeight + 3;

        RenderedTextBlock desc = renderTextBlock(description, 6);
        desc.hardlight(descColor);
        desc.maxWidth(contentWidth - 8);
        desc.setPos(startX + 4, pos);
        bodyContent.add(desc);
        return desc.bottom() + (portrait ? 7 : 9);
    }

    private void tryLaunchModdedGame() {
        ModRegistry registry = ModRegistry.getInstance();
        List<Mod> enabledMods = registry.getEnabledModsInLoadOrder();
        if (enabledMods.isEmpty()) {
            WndCustomizationBase.showModal(new WndMessage("Enable at least one mod first."));
            return;
        }

        ConflictResolver resolver = registry.getConflictResolver() != null
            ? registry.getConflictResolver()
            : new ConflictResolver();
        ConflictResolver.ConflictReport report = resolver.detectConflicts(enabledMods, registry, true);

        if (report.hasConflicts()) {
            WndCustomizationBase.showModal(new WndConflictResolver(report, this::launchModdedGame));
            return;
        }
        launchModdedGame();
    }

    private void launchModdedGame() {
        SPDSettings.moddedMode(true);
        ModRegistry.getInstance().reloadEnabledModRuntimes();
        ModAssetManager.getInstance().reloadAssetOverrides();

        if (GamesInProgress.checkRange(GamesInProgress.MODDED_SLOT_START, GamesInProgress.MODDED_SLOT_END).isEmpty()) {
            GamesInProgress.curSlot = GamesInProgress.MODDED_SLOT_START;
            ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
        } else {
            ShatteredPixelDungeon.switchNoFade(StartScene.class);
        }
    }

    private void importLocalZip() {
        WndCustomizationBase.showModal(new WndFilePicker(
            "Import Local Mod Package",
            new String[] { ".zip", ".c2mod" },
            (file) -> {
                if (file == null) return;
                try {
                    Mod installed = ModRegistry.getInstance().installModFromFile(file);
                    rebuildBody();
                    WndCustomizationBase.showModal(new WndMessage(
                        "Installed " + installed.name + " v" + installed.version + "!\n\n" +
                            "Open 'Manage Installed Mods' to enable it."
                    ));
                } catch (Exception e) {
                    WndCustomizationBase.showModal(new WndMessage("Failed to import mod:\n" + e.getMessage()));
                }
            }
        ));
    }

    @Override
    protected void onBackPressed() {
        ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
    }
}
