package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.ConflictResolver;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModAssetManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.List;

/**
 * Interactive Conflict Tracker & Resolver window built on WndCustomizationBase.
 * Displays all errors and warnings between enabled mods and provides 1-click
 * resolution actions (disable conflicting mod, enable missing dependency, or
 * reprioritize load order winner).
 */
public class WndConflictResolver extends WndCustomizationBase {

    private final ModRegistry registry;
    private final ConflictResolver resolver;
    private final Runnable onContinueAnyway;
    private final boolean liveMode;
    private ConflictResolver.ConflictReport report;
    private boolean resolved = false;

    /**
     * Standalone Conflict Tracker mode (live-scans enabled mods).
     */
    public WndConflictResolver() {
        this(ModRegistry.getInstance(), null, null, true);
    }

    /**
     * Backwards-compatible report inspection mode.
     */
    public WndConflictResolver(ConflictResolver.ConflictReport report) {
        this(ModRegistry.getInstance(), report, null, false);
    }

    /**
     * Pre-launch gate mode: warns player before launching a modded run with conflicts.
     */
    public WndConflictResolver(ConflictResolver.ConflictReport report, Runnable onContinueAnyway) {
        this(ModRegistry.getInstance(), report, onContinueAnyway, true);
    }

    private WndConflictResolver(ModRegistry registry,
                                ConflictResolver.ConflictReport report,
                                Runnable onContinueAnyway,
                                boolean liveMode) {
        super("Conflict Tracker", Icons.WARNING);
        this.registry = registry != null ? registry : ModRegistry.getInstance();
        this.resolver = this.registry.getConflictResolver() != null
            ? this.registry.getConflictResolver()
            : new ConflictResolver();
        this.onContinueAnyway = onContinueAnyway;
        this.liveMode = liveMode;
        this.report = report != null ? report : scanNow();
        initUI();
    }

    private ConflictResolver.ConflictReport scanNow() {
        return resolver.detectConflicts(registry.getEnabledModsInLoadOrder(), registry, true);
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
        return 260;
    }

    @Override
    public void updateModifiedBadge() {
        // Keep header clean
    }

    @Override
    protected void buildFooter(int footerY, int footerH) {
        ColorBlock footerBg = new ColorBlock(width, footerH, COLOR_HEADER_BG);
        footerBg.x = 0;
        footerBg.y = footerY;
        add(footerBg);

        ColorBlock footerRule = new ColorBlock(width, 1, COLOR_DIVIDER);
        footerRule.x = 0;
        footerRule.y = footerY;
        add(footerRule);

        int btnH = footerH - 4;
        int btnY = footerY + 2;
        int textSize = isCompact() ? 6 : 7;

        if (onContinueAnyway != null) {
            int gap = 4;
            int halfW = (width - 8 - gap) / 2;

            StyledButton btnCancel = new StyledButton(Chrome.Type.GREY_BUTTON, "Cancel", textSize) {
                @Override
                protected void onClick() {
                    resolved = false;
                    hide();
                }
            };
            btnCancel.setRect(4, btnY, halfW, btnH);
            add(btnCancel);

            RedButton btnContinue = new RedButton("Continue Anyway", textSize) {
                @Override
                protected void onClick() {
                    resolved = true;
                    Runnable cb = onContinueAnyway;
                    hide();
                    cb.run();
                }
            };
            btnContinue.setRect(4 + halfW + gap, btnY, width - 8 - halfW - gap, btnH);
            add(btnContinue);
        } else {
            RedButton btnDone = new RedButton("Done", textSize) {
                @Override
                protected void onClick() {
                    hide();
                }
            };
            btnDone.setRect(4, btnY, width - 8, btnH);
            add(btnDone);
        }
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 15 : 17;

        int errCount = report.getErrorCount();
        int warnCount = report.getWarningCount();

        // Summary card
        int summaryBgColor;
        int summaryTextColor;
        String summaryStr;
        if (errCount == 0 && warnCount == 0) {
            summaryBgColor = 0x55225522;
            summaryTextColor = 0x66FF88;
            summaryStr = "All Clear! No conflicts detected between active mods.";
        } else if (errCount > 0) {
            summaryBgColor = 0x55552222;
            summaryTextColor = 0xFF6666;
            summaryStr = errCount + " Error(s), " + warnCount + " Warning(s) found.\nResolve errors before starting a Modded run.";
        } else {
            summaryBgColor = 0x55554411;
            summaryTextColor = COLOR_WARNING;
            summaryStr = "0 Errors, " + warnCount + " Warning(s) found.\nMods can run, but check priority order below.";
        }

        RenderedTextBlock summaryTxt = PixelScene.renderTextBlock(summaryStr, compact ? 6 : 7);
        summaryTxt.hardlight(summaryTextColor);
        summaryTxt.maxWidth((int) (cw - 8));
        float sumH = summaryTxt.height() + 8;

        ColorBlock sumBg = new ColorBlock(cw, sumH, summaryBgColor);
        sumBg.x = x;
        sumBg.y = y;
        parent.add(sumBg);
        summaryTxt.setPos(x + 4, y + 4);
        parent.add(summaryTxt);
        y += sumH + 4;

        // Re-scan button
        if (liveMode) {
            StyledButton btnRescan = new StyledButton(Chrome.Type.GREY_BUTTON, "Re-scan Active Mods", 6) {
                @Override
                protected void onClick() {
                    report = scanNow();
                    rebuildContent();
                }
            };
            btnRescan.setRect(x, y, cw, btnH);
            parent.add(btnRescan);
            y += btnH + 6;
        }

        // Hard Errors
        List<ConflictResolver.Conflict> errors = report.getConflicts();
        if (!errors.isEmpty()) {
            y = addSectionHeader(parent, y, Icons.WARNING, "Errors (" + errors.size() + ")");
            y += 2;
            for (ConflictResolver.Conflict c : errors) {
                y = addConflictCard(parent, x, y, cw, c, true, btnH);
            }
            y += 4;
        }

        // Warnings
        List<ConflictResolver.Conflict> warnings = report.getWarnings();
        if (!warnings.isEmpty()) {
            y = addSectionHeader(parent, y, "Warnings (" + warnings.size() + ")");
            y += 2;
            for (ConflictResolver.Conflict w : warnings) {
                y = addConflictCard(parent, x, y, cw, w, false, btnH);
            }
        }

        return y + 4;
    }

    private float addConflictCard(Component parent, float x, float y, float cw,
                                  ConflictResolver.Conflict issue, boolean isError, int btnH) {
        int accent = isError ? 0xFFFF5555 : 0xFFFFAA44;
        int bgCol = isError ? 0x55331818 : 0x55332A14;

        String badge = "[" + issue.type.name().replace('_', ' ') + "] ";
        RenderedTextBlock msgTxt = PixelScene.renderTextBlock(badge + issue.message, 6);
        msgTxt.hardlight(isError ? 0xFFBBBB : 0xFFE6BB);
        msgTxt.maxWidth((int) (cw - 14));

        RenderedTextBlock detailTxt = null;
        if (issue.detail != null && !issue.detail.isEmpty() && !issue.message.contains(issue.detail)) {
            detailTxt = PixelScene.renderTextBlock(issue.detail, 6);
            detailTxt.hardlight(COLOR_MUTED);
            detailTxt.maxWidth((int) (cw - 14));
        }

        float textH = msgTxt.height() + (detailTxt != null ? detailTxt.height() + 2 : 0);
        boolean hasActions = canShowActions(issue);
        float cardH = textH + 10 + (hasActions ? btnH + 4 : 0);

        ColorBlock bg = new ColorBlock(cw, cardH, bgCol);
        bg.x = x;
        bg.y = y;
        parent.add(bg);

        ColorBlock stripe = new ColorBlock(3, cardH, accent);
        stripe.x = x;
        stripe.y = y;
        parent.add(stripe);

        msgTxt.setPos(x + 7, y + 4);
        parent.add(msgTxt);
        float curY = msgTxt.bottom() + 2;
        if (detailTxt != null) {
            detailTxt.setPos(x + 7, curY);
            parent.add(detailTxt);
            curY = detailTxt.bottom() + 2;
        }

        if (hasActions) {
            addResolutionButtons(parent, x + 7, curY + 2, cw - 11, btnH, issue);
        }

        return y + cardH + 4;
    }

    private boolean canShowActions(ConflictResolver.Conflict issue) {
        if (issue.modId1 != null && registry.getModById(issue.modId1) != null) return true;
        if (issue.modId2 != null && registry.getModById(issue.modId2) != null) return true;
        return false;
    }

    private void addResolutionButtons(Component parent, float x, float y, float availW, int btnH,
                                      ConflictResolver.Conflict issue) {
        float gap = 3f;
        Mod m1 = issue.modId1 != null ? registry.getModById(issue.modId1) : null;
        Mod m2 = issue.modId2 != null ? registry.getModById(issue.modId2) : null;
        String n1 = shortName(m1, issue.modId1);
        String n2 = shortName(m2, issue.modId2);

        if (issue.type == ConflictResolver.Conflict.Type.DEPENDENCY) {
            if (m2 != null && !m2.enabled && m1 != null) {
                float hw = (availW - gap) / 2f;
                StyledButton btnEnableDep = new StyledButton(Chrome.Type.GREY_BUTTON, "Enable " + n2, 6) {
                    @Override
                    protected void onClick() {
                        try {
                            registry.enableMod(m2.id);
                            registry.reloadEnabledModRuntimes();
                            ModAssetManager.getInstance().reloadAssetOverrides();
                            report = scanNow();
                            rebuildContent();
                        } catch (Exception e) {
                            showModal(new WndMessage("Could not enable " + n2 + ":\n" + e.getMessage()));
                        }
                    }
                };
                btnEnableDep.setRect(x, y, hw, btnH);
                parent.add(btnEnableDep);

                RedButton btnDis1 = makeDisableButton(m1, "Disable " + n1, x + hw + gap, y, availW - hw - gap, btnH);
                parent.add(btnDis1);
            } else if (m1 != null) {
                parent.add(makeDisableButton(m1, "Disable " + n1, x, y, availW, btnH));
            }
            return;
        }

        if ((issue.type == ConflictResolver.Conflict.Type.ASSET
                || issue.type == ConflictResolver.Conflict.Type.HOOK)
                && m1 != null && m2 != null) {
            float hw = (availW - gap) / 2f;
            StyledButton btnPri1 = new StyledButton(Chrome.Type.GREY_BUTTON, "Prefer " + n1, 6) {
                @Override
                protected void onClick() {
                    resolver.resolveByPrioritizing(registry, m1.id, m2.id);
                    report = scanNow();
                    rebuildContent();
                }
            };
            btnPri1.setRect(x, y, hw, btnH);
            parent.add(btnPri1);

            StyledButton btnPri2 = new StyledButton(Chrome.Type.GREY_BUTTON, "Prefer " + n2, 6) {
                @Override
                protected void onClick() {
                    resolver.resolveByPrioritizing(registry, m2.id, m1.id);
                    report = scanNow();
                    rebuildContent();
                }
            };
            btnPri2.setRect(x + hw + gap, y, availW - hw - gap, btnH);
            parent.add(btnPri2);
            return;
        }

        // DIRECT, CIRCULAR_DEPENDENCY, VERSION
        if (m1 != null && m2 != null && !m1.id.equals(m2.id)) {
            float hw = (availW - gap) / 2f;
            parent.add(makeDisableButton(m1, "Disable " + n1, x, y, hw, btnH));
            parent.add(makeDisableButton(m2, "Disable " + n2, x + hw + gap, y, availW - hw - gap, btnH));
        } else if (m1 != null) {
            parent.add(makeDisableButton(m1, "Disable " + n1, x, y, availW, btnH));
        } else if (m2 != null) {
            parent.add(makeDisableButton(m2, "Disable " + n2, x, y, availW, btnH));
        }
    }

    private RedButton makeDisableButton(Mod mod, String label, float x, float y, float w, float h) {
        RedButton btn = new RedButton(label, 6) {
            @Override
            protected void onClick() {
                resolver.resolveByDisabling(registry, mod.id);
                report = scanNow();
                rebuildContent();
            }
        };
        btn.setRect(x, y, w, h);
        return btn;
    }

    private static String shortName(Mod m, String fallback) {
        String s = (m != null && m.name != null && !m.name.isEmpty()) ? m.name : (fallback != null ? fallback : "Mod");
        return s.length() > 12 ? s.substring(0, 11) + "…" : s;
    }

    public boolean isResolved() {
        return resolved;
    }
}
