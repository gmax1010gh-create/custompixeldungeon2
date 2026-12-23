package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Responsive Mod Manager window built on WndCustomizationBase.
 * Supports enabling/disabling mods with live runtime/asset reload, reordering
 * load priority (higher priority = later in load order = overrides earlier mods),
 * viewing conflict badges, importing local .zip/.c2mod packages, exporting,
 * inspecting details, and confirmed removal.
 */
public class WndModManager extends WndCustomizationBase {

    private final ModRegistry modRegistry;

    public WndModManager() {
        this(ModRegistry.getInstance());
    }

    public WndModManager(ModRegistry modRegistry) {
        super("Mod Manager", Icons.CHECKED);
        this.modRegistry = modRegistry != null ? modRegistry : ModRegistry.getInstance();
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
        // Keep header clean
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;
        float gap = 3f;

        List<Mod> allMods = modRegistry.getAllMods();
        List<Mod> enabledMods = modRegistry.getEnabledModsInLoadOrder();
        List<Mod> disabledMods = new ArrayList<>();
        for (Mod m : allMods) {
            if (!m.enabled) disabledMods.add(m);
        }

        ConflictResolver resolver = modRegistry.getConflictResolver() != null
            ? modRegistry.getConflictResolver()
            : new ConflictResolver();
        ConflictResolver.ConflictReport report = resolver.detectConflicts(enabledMods, modRegistry, true);
        int errCount = report.getErrorCount();
        int warnCount = report.getWarningCount();

        // Top toolbar: Import .zip + Conflict Tracker
        float halfW = (cw - gap) / 2f;
        RedButton btnImport = new RedButton("+ Import .zip", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                importLocalZip();
            }
        };
        btnImport.setRect(x, y, halfW, btnH);
        parent.add(btnImport);

        String conflictLabel = errCount > 0
            ? ("Conflicts (" + errCount + "E/" + warnCount + "W)")
            : (warnCount > 0 ? ("Warnings (" + warnCount + ")") : "Conflicts (OK)");
        StyledButton btnConflicts = new StyledButton(Chrome.Type.GREY_BUTTON, conflictLabel, compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndConflictResolver().setOnDismiss(() -> rebuildContent()));
            }
        };
        btnConflicts.textColor(errCount > 0 ? 0xFF6666 : (warnCount > 0 ? COLOR_WARNING : 0x66FF88));
        btnConflicts.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnConflicts);
        y += btnH + 4;

        // Load order hint
        RenderedTextBlock hint = PixelScene.renderTextBlock(
            enabledMods.size() + " enabled / " + allMods.size() + " installed  •  Later load order overrides earlier assets.",
            6);
        hint.hardlight(COLOR_MUTED);
        hint.maxWidth((int) cw);
        hint.setPos(x, y);
        parent.add(hint);
        y = hint.bottom() + 6;

        // Enabled section
        if (!enabledMods.isEmpty()) {
            y = addSectionHeader(parent, y, Icons.CHECKED, "Enabled Mods (" + enabledMods.size() + ")");
            y += 2;
            for (int i = 0; i < enabledMods.size(); i++) {
                Mod mod = enabledMods.get(i);
                y = addModCard(parent, x, y, cw, mod, allMods.indexOf(mod), allMods.size(), report, compact);
            }
            y += 4;
        }

        // Disabled section
        if (!disabledMods.isEmpty()) {
            y = addSectionHeader(parent, y, Icons.UNCHECKED, "Disabled Mods (" + disabledMods.size() + ")");
            y += 2;
            for (Mod mod : disabledMods) {
                y = addModCard(parent, x, y, cw, mod, allMods.indexOf(mod), allMods.size(), report, compact);
            }
        }

        // Empty state
        if (allMods.isEmpty()) {
            RenderedTextBlock empty = PixelScene.renderTextBlock(
                "No mods installed yet.\n\nTap '+ Import .zip' above, browse Community Mods, or create one in Mod Creator.",
                7);
            empty.hardlight(COLOR_MUTED);
            empty.maxWidth((int) (cw - 8));
            empty.setPos(x + 4, y + 12);
            parent.add(empty);
            y = empty.bottom() + 20;
        }

        return y + 4;
    }

    private float addModCard(Component parent, float x, float y, float cw,
                             Mod mod, int globalIndex, int totalCount,
                             ConflictResolver.ConflictReport report, boolean compact) {
        int btnH = compact ? 15 : 16;
        float gap = 2f;

        List<ConflictResolver.Conflict> issues = mod.enabled ? report.getIssuesForMod(mod.id) : new ArrayList<>();
        int errForMod = 0;
        int warnForMod = 0;
        for (ConflictResolver.Conflict c : issues) {
            if (c.severity == ConflictResolver.ConflictSeverity.ERROR) errForMod++;
            else warnForMod++;
        }

        String titleStr = mod.name + " v" + mod.version;
        String metaStr = "by " + (mod.author == null || mod.author.isEmpty() ? "Unknown" : mod.author)
            + "  •  Load #" + (globalIndex + 1);
        if (errForMod > 0) metaStr += "  •  " + errForMod + " ERR";
        else if (warnForMod > 0) metaStr += "  •  " + warnForMod + " WARN";
        else if (mod.enabled) metaStr += "  •  OK";

        RenderedTextBlock nameTxt = PixelScene.renderTextBlock(titleStr, compact ? 7 : 8);
        nameTxt.hardlight(mod.enabled ? 0xFFFFFF : COLOR_MUTED);
        nameTxt.maxWidth((int) (cw - 12));

        RenderedTextBlock metaTxt = PixelScene.renderTextBlock(metaStr, 6);
        int metaColor = errForMod > 0 ? 0xFF6666 : (warnForMod > 0 ? COLOR_WARNING : (mod.enabled ? 0x88DDAA : COLOR_MUTED));
        metaTxt.hardlight(metaColor);
        metaTxt.maxWidth((int) (cw - 12));

        // 2 rows of compact buttons on narrow portrait; 1 row on wide desktop
        int actionRows = compact ? 2 : 1;
        float cardH = nameTxt.height() + metaTxt.height() + 10 + actionRows * (btnH + 2) + 2;

        int bgCol = mod.enabled ? 0x55222C33 : 0x55222228;
        int stripeCol = errForMod > 0 ? 0xFFFF5555 : (warnForMod > 0 ? 0xFFFFAA44 : (mod.enabled ? 0xFF44CC66 : 0xFF555566));

        ColorBlock bg = new ColorBlock(cw, cardH, bgCol);
        bg.x = x;
        bg.y = y;
        parent.add(bg);

        ColorBlock stripe = new ColorBlock(3, cardH, stripeCol);
        stripe.x = x;
        stripe.y = y;
        parent.add(stripe);

        nameTxt.setPos(x + 6, y + 4);
        parent.add(nameTxt);
        metaTxt.setPos(x + 6, nameTxt.bottom() + 1);
        parent.add(metaTxt);

        float by = metaTxt.bottom() + 4;
        float bx = x + 6;
        float bwTotal = cw - 10;

        if (compact) {
            float topW = (bwTotal - gap * 2) / 3f;
            addToggleBtn(parent, mod, bx, by, topW, btnH);
            addPriorityBtn(parent, mod, "▲", -1, globalIndex > 0, bx + topW + gap, by, topW, btnH);
            addPriorityBtn(parent, mod, "▼", +1, globalIndex >= 0 && globalIndex < totalCount - 1,
                bx + (topW + gap) * 2, by, bwTotal - (topW + gap) * 2, btnH);

            float by2 = by + btnH + 2;
            float botW = (bwTotal - gap * 2) / 3f;
            addDetailsBtn(parent, mod, bx, by2, botW, btnH);
            addExportBtn(parent, mod, bx + botW + gap, by2, botW, btnH);
            addRemoveBtn(parent, mod, bx + (botW + gap) * 2, by2, bwTotal - (botW + gap) * 2, btnH);
        } else {
            float priW = 18f;
            float rem = bwTotal - (priW * 2 + gap * 5);
            float wToggle = rem * 0.28f;
            float wDetails = rem * 0.24f;
            float wExport = rem * 0.24f;
            float wRemove = rem - wToggle - wDetails - wExport;

            float cx = bx;
            addToggleBtn(parent, mod, cx, by, wToggle, btnH);
            cx += wToggle + gap;
            addPriorityBtn(parent, mod, "▲", -1, globalIndex > 0, cx, by, priW, btnH);
            cx += priW + gap;
            addPriorityBtn(parent, mod, "▼", +1, globalIndex >= 0 && globalIndex < totalCount - 1, cx, by, priW, btnH);
            cx += priW + gap;
            addDetailsBtn(parent, mod, cx, by, wDetails, btnH);
            cx += wDetails + gap;
            addExportBtn(parent, mod, cx, by, wExport, btnH);
            cx += wExport + gap;
            addRemoveBtn(parent, mod, cx, by, wRemove, btnH);
        }

        return y + cardH + 4;
    }

    private void addToggleBtn(Component parent, Mod mod, float x, float y, float w, float h) {
        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, mod.enabled ? "Disable" : "Enable", 6) {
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
                    rebuildContent();
                } catch (Exception e) {
                    showModal(new WndMessage("Could not " + (mod.enabled ? "disable" : "enable")
                        + " " + mod.name + ":\n" + e.getMessage()));
                }
            }
        };
        btn.setRect(x, y, w, h);
        parent.add(btn);
    }

    private void addPriorityBtn(Component parent, Mod mod, String label, int delta, boolean enabled,
                                float x, float y, float w, float h) {
        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, label, 6) {
            @Override
            protected void onClick() {
                if (modRegistry.moveModPriority(mod.id, delta)) {
                    modRegistry.reloadEnabledModRuntimes();
                    ModAssetManager.getInstance().reloadAssetOverrides();
                    rebuildContent();
                }
            }
        };
        btn.enable(enabled);
        btn.setRect(x, y, w, h);
        parent.add(btn);
    }

    private void addDetailsBtn(Component parent, Mod mod, float x, float y, float w, float h) {
        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, "Details", 6) {
            @Override
            protected void onClick() {
                showModal(new WndModDetails(mod, modRegistry, () -> rebuildContent()));
            }
        };
        btn.setRect(x, y, w, h);
        parent.add(btn);
    }

    private void addExportBtn(Component parent, Mod mod, float x, float y, float w, float h) {
        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, "Export", 6) {
            @Override
            protected void onClick() {
                try {
                    File exported = modRegistry.exportModToZip(mod.id, null);
                    String sha = ModStorageManager.getInstance().computeSha256(exported);
                    showModal(new WndMessage(
                        "Exported " + mod.name + "!\n\n" +
                            exported.getAbsolutePath() + "\n\nSHA-256:\n" + sha
                    ));
                } catch (Exception e) {
                    showModal(new WndMessage("Export failed:\n" + e.getMessage()));
                }
            }
        };
        btn.setRect(x, y, w, h);
        parent.add(btn);
    }

    private void addRemoveBtn(Component parent, Mod mod, float x, float y, float w, float h) {
        RedButton btn = new RedButton("Remove", 6) {
            @Override
            protected void onClick() {
                showModal(new WndOptions(
                    Icons.get(Icons.WARNING),
                    "Remove " + mod.name + "?",
                    "Delete this mod package from disk?"
                        + (mod.enabled ? "\nIt will be disabled first." : ""),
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
                                rebuildContent();
                            } catch (Exception e) {
                                showModal(new WndMessage("Failed to remove mod:\n" + e.getMessage()));
                            }
                        }
                    }
                });
            }
        };
        btn.setRect(x, y, w, h);
        parent.add(btn);
    }

    private void importLocalZip() {
        showModal(new WndFilePicker(
            "Import Mod Package",
            new String[] { ".zip", ".c2mod" },
            (file) -> {
                if (file == null) return;
                try {
                    Mod installed = modRegistry.installModFromFile(file);
                    rebuildContent();
                    showModal(new WndMessage(
                        "Installed " + installed.name + " v" + installed.version + "!\n\n" +
                            "Tap 'Enable' in Mod Manager to activate it."
                    ));
                } catch (Exception e) {
                    showModal(new WndMessage("Failed to import mod:\n" + e.getMessage()));
                }
            }
        ));
    }
}
