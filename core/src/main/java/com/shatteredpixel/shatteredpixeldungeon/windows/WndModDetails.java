package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModAssetManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModStorageManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.io.File;
import java.util.List;

/**
 * Detailed information window for a single mod, built on WndCustomizationBase.
 * Shows metadata, compatibility, per-mod conflict diagnostics, dependencies,
 * declared conflicts, hooks, asset overrides, permissions, and management actions.
 */
public class WndModDetails extends WndCustomizationBase {

    private final Mod mod;
    private final ModRegistry modRegistry;
    private final Runnable onChanged;

    public WndModDetails(Mod mod, ModRegistry modRegistry) {
        this(mod, modRegistry, null);
    }

    public WndModDetails(Mod mod, ModRegistry modRegistry, Runnable onChanged) {
        super((mod != null && !mod.name.isEmpty()) ? mod.name : "Mod Details", Icons.INFO);
        this.mod = mod;
        this.modRegistry = modRegistry != null ? modRegistry : ModRegistry.getInstance();
        this.onChanged = onChanged;
        initUI();
    }

    @Override
    protected boolean requiresCustomMode() {
        return false;
    }

    @Override
    protected boolean showResetButton() {
        return false;
    }

    @Override
    protected int getPreferredMaxWidth() {
        return 340;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 270;
    }

    @Override
    public void updateModifiedBadge() {
        // Clean header
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        if (mod == null) {
            RenderedTextBlock err = PixelScene.renderTextBlock("Mod not found.", 8);
            err.hardlight(0xFF6666);
            err.setPos(padX(), 12);
            parent.add(err);
            return err.bottom() + 12;
        }

        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;
        float gap = 3f;

        // Status banner
        int statusBg = mod.enabled ? 0x55225522 : 0x55333344;
        int statusCol = mod.enabled ? 0x66FF88 : COLOR_MUTED;
        String statusLabel = (mod.enabled ? "ENABLED" : "DISABLED") + "  •  v" + mod.version;
        if (mod.metadata != null && mod.metadata.category != null && !mod.metadata.category.isEmpty()) {
            statusLabel += "  •  " + mod.metadata.category;
        }

        RenderedTextBlock statusTxt = PixelScene.renderTextBlock(statusLabel, 6);
        statusTxt.hardlight(statusCol);
        float sh = statusTxt.height() + 6;
        ColorBlock sBg = new ColorBlock(cw, sh, statusBg);
        sBg.x = x;
        sBg.y = y;
        parent.add(sBg);
        statusTxt.setPos(x + 4, y + 3);
        parent.add(statusTxt);
        y += sh + 6;

        // Header info
        RenderedTextBlock author = PixelScene.renderTextBlock(
            "by " + (mod.author == null || mod.author.isEmpty() ? "Unknown" : mod.author)
                + "   |   ID: " + mod.id,
            6);
        author.hardlight(COLOR_DEFAULT);
        author.maxWidth((int) cw);
        author.setPos(x, y);
        parent.add(author);
        y = author.bottom() + 4;

        if (mod.description != null && !mod.description.isEmpty()) {
            RenderedTextBlock desc = PixelScene.renderTextBlock(mod.description, 6);
            desc.hardlight(0xFFFFFF);
            desc.maxWidth((int) cw);
            desc.setPos(x, y);
            parent.add(desc);
            y = desc.bottom() + 6;
        }

        if (mod.installPath != null && !mod.installPath.isEmpty()) {
            RenderedTextBlock path = PixelScene.renderTextBlock("Path: " + mod.installPath, 6);
            path.hardlight(COLOR_MUTED);
            path.maxWidth((int) cw);
            path.setPos(x, y);
            parent.add(path);
            y = path.bottom() + 6;
        }

        // Action buttons (2x2 or 2x3 grid)
        float halfW = (cw - gap) / 2f;

        RedButton btnToggle = new RedButton(mod.enabled ? "Disable Mod" : "Enable Mod", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                try {
                    if (mod.enabled) {
                        modRegistry.disableMod(mod.id);
                    } else {
                        modRegistry.enableMod(mod.id);
                    }
                    modRegistry.reloadEnabledModRuntimes();
                    ModAssetManager.getInstance().reloadAssetOverrides();
                    if (onChanged != null) onChanged.run();
                    rebuildContent();
                } catch (Exception e) {
                    showModal(new WndMessage("Could not toggle mod:\n" + e.getMessage()));
                }
            }
        };
        btnToggle.setRect(x, y, halfW, btnH);
        parent.add(btnToggle);

        RedButton btnRemove = new RedButton("Remove Mod", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                confirmRemove();
            }
        };
        btnRemove.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnRemove);
        y += btnH + 3;

        StyledButton btnCode = new StyledButton(Chrome.Type.GREY_BUTTON, "Edit Code", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndCodeEditor(mod).setOnDismiss(() -> rebuildContent()));
            }
        };
        btnCode.setRect(x, y, halfW, btnH);
        parent.add(btnCode);

        StyledButton btnAssets = new StyledButton(Chrome.Type.GREY_BUTTON, "View Assets", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndAssetEditor(mod));
            }
        };
        btnAssets.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnAssets);
        y += btnH + 3;

        StyledButton btnExport = new StyledButton(Chrome.Type.GREY_BUTTON, "Export .zip", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                exportZip();
            }
        };
        btnExport.setRect(x, y, halfW, btnH);
        parent.add(btnExport);

        StyledButton btnSubmit = new StyledButton(Chrome.Type.GREY_BUTTON, "Submit Free", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                submitFreeMod();
            }
        };
        btnSubmit.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnSubmit);
        y += btnH + 8;

        // Per-mod conflict diagnostics
        ConflictResolver resolver = modRegistry.getConflictResolver();
        if (resolver != null && mod.enabled) {
            ConflictResolver.ConflictReport report =
                resolver.detectConflicts(modRegistry.getEnabledModsInLoadOrder(), modRegistry, true);
            List<ConflictResolver.Conflict> issues = report.getIssuesForMod(mod.id);
            if (!issues.isEmpty()) {
                y = addSectionHeader(parent, y, Icons.WARNING, "Active Issues (" + issues.size() + ")");
                y += 2;
                for (ConflictResolver.Conflict issue : issues) {
                    boolean isErr = issue.severity == ConflictResolver.ConflictSeverity.ERROR;
                    RenderedTextBlock it = PixelScene.renderTextBlock("• " + issue.message, 6);
                    it.hardlight(isErr ? 0xFF6666 : COLOR_WARNING);
                    it.maxWidth((int) (cw - 8));
                    it.setPos(x + 4, y);
                    parent.add(it);
                    y = it.bottom() + 2;
                }
                y += 6;
            }
        }

        // Dependencies
        if (mod.dependencies != null && !mod.dependencies.isEmpty()) {
            y = addSectionHeader(parent, y, "Dependencies (" + mod.dependencies.size() + ")");
            y += 2;
            for (Mod.ModDependency dep : mod.dependencies) {
                Mod req = modRegistry.getModById(dep.modId);
                String status;
                int col;
                if (req == null) {
                    status = " (MISSING)";
                    col = 0xFF6666;
                } else if (!req.enabled) {
                    status = " (installed, disabled)";
                    col = COLOR_WARNING;
                } else if (!ConflictResolver.matchesVersionConstraint(req.version, dep.versionConstraint)) {
                    status = " (version mismatch: " + req.version + ")";
                    col = 0xFF6666;
                } else {
                    status = " (OK v" + req.version + ")";
                    col = 0x66FF88;
                }
                String vc = (dep.versionConstraint != null && !dep.versionConstraint.isEmpty())
                    ? " [" + dep.versionConstraint + "]" : "";
                RenderedTextBlock dt = PixelScene.renderTextBlock("• " + dep.modId + vc + status, 6);
                dt.hardlight(col);
                dt.maxWidth((int) (cw - 8));
                dt.setPos(x + 4, y);
                parent.add(dt);
                y = dt.bottom() + 2;
            }
            y += 6;
        }

        // Declared conflicts
        if (mod.conflicts != null && !mod.conflicts.isEmpty()) {
            y = addSectionHeader(parent, y, "Declared Conflicts (" + mod.conflicts.size() + ")");
            y += 2;
            for (String cid : mod.conflicts) {
                RenderedTextBlock ct = PixelScene.renderTextBlock("• " + cid, 6);
                ct.hardlight(0xFF6666);
                ct.maxWidth((int) (cw - 8));
                ct.setPos(x + 4, y);
                parent.add(ct);
                y = ct.bottom() + 2;
            }
            y += 6;
        }

        // Hooks
        if (mod.hooks != null && !mod.hooks.isEmpty()) {
            y = addSectionHeader(parent, y, "Registered Hooks (" + mod.hooks.size() + ")");
            y += 2;
            for (Mod.ModHook hook : mod.hooks) {
                RenderedTextBlock ht = PixelScene.renderTextBlock(
                    "• " + hook.hookId + " -> " + hook.luaFunction + " (priority: " + hook.priority + ")", 6);
                ht.hardlight(COLOR_DEFAULT);
                ht.maxWidth((int) (cw - 8));
                ht.setPos(x + 4, y);
                parent.add(ht);
                y = ht.bottom() + 2;
            }
            y += 6;
        }

        // Asset Overrides
        if (mod.assets != null && !mod.assets.isEmpty()) {
            y = addSectionHeader(parent, y, "Asset Overrides (" + mod.assets.size() + ")");
            y += 2;
            for (Mod.AssetReplacement asset : mod.assets) {
                RenderedTextBlock at = PixelScene.renderTextBlock(
                    "• " + asset.originalAsset + "  <-  " + asset.replacementPath, 6);
                at.hardlight(0x88CCFF);
                at.maxWidth((int) (cw - 8));
                at.setPos(x + 4, y);
                parent.add(at);
                y = at.bottom() + 2;
            }
            y += 6;
        }

        // Permissions
        if (mod.permissions != null && !mod.permissions.isEmpty()) {
            y = addSectionHeader(parent, y, "Permissions (" + mod.permissions.size() + ")");
            y += 2;
            for (Mod.ModPermission perm : mod.permissions) {
                RenderedTextBlock pt = PixelScene.renderTextBlock("• " + perm.name(), 6);
                pt.hardlight(COLOR_DEFAULT);
                pt.maxWidth((int) (cw - 8));
                pt.setPos(x + 4, y);
                parent.add(pt);
                y = pt.bottom() + 2;
            }
            y += 6;
        }

        return y + 4;
    }

    private void confirmRemove() {
        showModal(new WndOptions(
            Icons.get(Icons.WARNING),
            "Remove " + mod.name + "?",
            "This deletes the mod package from disk."
                + (mod.enabled ? "\nThe mod will be disabled automatically first." : ""),
            "Remove",
            "Cancel"
        ) {
            @Override
            protected void onSelect(int index) {
                if (index == 0) {
                    try {
                        if (mod.enabled) {
                            modRegistry.disableMod(mod.id);
                        }
                        modRegistry.uninstallMod(mod.id);
                        modRegistry.reloadEnabledModRuntimes();
                        ModAssetManager.getInstance().reloadAssetOverrides();
                        if (onChanged != null) onChanged.run();
                        hide();
                    } catch (Exception e) {
                        showModal(new WndMessage("Failed to remove mod:\n" + e.getMessage()));
                    }
                }
            }
        });
    }

    private void exportZip() {
        try {
            File exported = modRegistry.exportModToZip(mod.id, null);
            String sha = ModStorageManager.getInstance().computeSha256(exported);
            showModal(new WndMessage(
                "Exported " + mod.name + "!\n\n" +
                    "File:\n" + exported.getAbsolutePath() + "\n\n" +
                    "SHA-256:\n" + sha
            ));
        } catch (Exception e) {
            showModal(new WndMessage("Export failed:\n" + e.getMessage()));
        }
    }

    private void submitFreeMod() {
        String sha = "";
        try {
            if (mod.installPath != null && !mod.installPath.isEmpty()) {
                File f = new File(mod.installPath);
                if (f.exists()) {
                    sha = ModStorageManager.getInstance().computeSha256(f);
                }
            }
        } catch (Exception ignored) {}
        MarketplaceClient.getInstance().openCommunitySubmission(mod.metadata, sha, "");
    }
}
