package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.LuaSandbox;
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
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Editable Lua script editor for mods, built on WndCustomizationBase.
 * Supports full code editing, template snippet insertion, Lua syntax validation
 * via LuaSandbox.validateSyntax(), and saving back to either a mod draft or an
 * installed mod package.
 */
public class WndCodeEditor extends WndCustomizationBase {

    public interface CodeSaveCallback {
        void onSave(String newCode);
    }

    private final Mod targetMod;
    private final CodeSaveCallback saveCallback;
    private String code;
    private String lastValidationMsg = null;
    private boolean lastValidationOk = true;

    public WndCodeEditor(Mod mod) {
        this("Lua Editor: " + (mod != null ? mod.name : "Mod"),
            mod != null && mod.codeTemplate != null ? mod.codeTemplate : "",
            mod,
            null);
    }

    public WndCodeEditor(String title, String initialCode, CodeSaveCallback saveCallback) {
        this(title, initialCode, null, saveCallback);
    }

    private WndCodeEditor(String title, String initialCode, Mod targetMod, CodeSaveCallback saveCallback) {
        super(title != null ? title : "Lua Code Editor", Icons.CHANGES);
        this.targetMod = targetMod;
        this.saveCallback = saveCallback;
        this.code = initialCode != null ? initialCode : "";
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
        int gap = 4;
        int textSize = isCompact() ? 6 : 7;
        int halfW = (width - 8 - gap) / 2;

        RedButton btnSave = new RedButton("Save Code", textSize) {
            @Override
            protected void onClick() {
                saveCode();
            }
        };
        btnSave.setRect(4, btnY, halfW, btnH);
        add(btnSave);

        StyledButton btnCancel = new StyledButton(Chrome.Type.GREY_BUTTON, "Cancel", textSize) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnCancel.setRect(4 + halfW + gap, btnY, width - 8 - halfW - gap, btnH);
        add(btnCancel);
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;
        float gap = 3f;

        // Top action buttons: Edit Code + Check Syntax
        float halfW = (cw - gap) / 2f;
        RedButton btnEdit = new RedButton("Edit Full Code", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                openTextEditor();
            }
        };
        btnEdit.setRect(x, y, halfW, btnH);
        parent.add(btnEdit);

        StyledButton btnCheck = new StyledButton(Chrome.Type.GREY_BUTTON, "Check Syntax", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                validateLua();
            }
        };
        btnCheck.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnCheck);
        y += btnH + 5;

        // Validation status banner
        if (lastValidationMsg != null) {
            RenderedTextBlock status = PixelScene.renderTextBlock(lastValidationMsg, 6);
            status.hardlight(lastValidationOk ? 0x66FF88 : 0xFF6666);
            status.maxWidth((int) (cw - 8));
            float bannerH = status.height() + 6;
            ColorBlock bg = new ColorBlock(cw, bannerH, lastValidationOk ? 0x44225522 : 0x44552222);
            bg.x = x;
            bg.y = y;
            parent.add(bg);
            status.setPos(x + 4, y + 3);
            parent.add(status);
            y += bannerH + 5;
        }

        // Snippet insertion bar
        y = addSectionHeader(parent, y, "Insert Snippet");
        y += 2;
        String[][] snippets = new String[][] {
            { "Damage Hook", SNIPPET_DAMAGE_HOOK },
            { "Kill Hook", SNIPPET_KILL_HOOK },
            { "Level Enter", SNIPPET_LEVEL_ENTER },
            { "Give Item", SNIPPET_GIVE_ITEM },
            { "Heal Hero", SNIPPET_HEAL_HERO },
            { "Log Banner", SNIPPET_LOG_BANNER }
        };

        int cols = compact ? 2 : 3;
        float sw = (cw - gap * (cols - 1)) / cols;
        for (int i = 0; i < snippets.length; i++) {
            final String snippet = snippets[i][1];
            int col = i % cols;
            int row = i / cols;
            float sx = x + col * (sw + gap);
            float sy = y + row * (btnH + 2);
            StyledButton sb = new StyledButton(Chrome.Type.GREY_BUTTON, "+ " + snippets[i][0], 6) {
                @Override
                protected void onClick() {
                    appendSnippet(snippet);
                }
            };
            sb.setRect(sx, sy, sw, btnH);
            parent.add(sb);
        }
        int rows = (snippets.length + cols - 1) / cols;
        y += rows * (btnH + 2) + 6;

        // Live numbered code preview
        int lineCount = code.isEmpty() ? 0 : code.split("\n", -1).length;
        y = addSectionHeader(parent, y, "code.lua (" + lineCount + " lines)");
        y += 2;

        String displayCode = code.trim().isEmpty()
            ? "-- Empty script. Tap 'Edit Full Code' or insert a snippet above."
            : formatWithLineNumbers(code);
        RenderedTextBlock preview = PixelScene.renderTextBlock(displayCode, 6);
        preview.hardlight(code.trim().isEmpty() ? COLOR_MUTED : 0xDDEEFF);
        preview.maxWidth((int) Math.max(80, cw - 8));

        float cardH = Math.max(36, preview.height() + 10);
        ColorBlock codeBg = new ColorBlock(cw, cardH, 0x88111522);
        codeBg.x = x;
        codeBg.y = y;
        parent.add(codeBg);

        preview.setPos(x + 4, y + 5);
        parent.add(preview);
        y += cardH + 6;

        // Hint / Clear button
        StyledButton btnClear = new StyledButton(Chrome.Type.GREY_BUTTON, "Clear Script", 6) {
            @Override
            protected void onClick() {
                showModal(new WndOptions(
                    "Clear Script?",
                    "Remove all Lua code currently in the editor?",
                    "Clear",
                    "Cancel"
                ) {
                    @Override
                    protected void onSelect(int index) {
                        if (index == 0) {
                            code = "";
                            lastValidationMsg = null;
                            rebuildContent();
                        }
                    }
                });
            }
        };
        btnClear.setRect(x, y, cw, btnH);
        parent.add(btnClear);
        y += btnH + 6;

        return y;
    }

    private void openTextEditor() {
        showModal(new WndTextInput(
            "Edit code.lua",
            "Write Lua script code (spd.* API available).",
            code,
            4000,
            true,
            "Apply",
            "Cancel"
        ) {
            @Override
            public void onSelect(boolean positive, String text) {
                if (positive) {
                    code = text != null ? text : "";
                    lastValidationMsg = null;
                    rebuildContent();
                }
            }
        });
    }

    private void appendSnippet(String snippet) {
        if (code == null || code.trim().isEmpty()) {
            code = snippet;
        } else {
            code = code + (code.endsWith("\n") ? "\n" : "\n\n") + snippet;
        }
        lastValidationMsg = null;
        rebuildContent();
    }

    private void validateLua() {
        if (code == null || code.trim().isEmpty()) {
            lastValidationOk = true;
            lastValidationMsg = "Syntax OK (empty script).";
            rebuildContent();
            return;
        }
        String err = LuaSandbox.validateSyntax(code);
        if (err == null || err.trim().isEmpty()) {
            lastValidationOk = true;
            lastValidationMsg = "Lua syntax OK! No syntax errors found.";
        } else {
            lastValidationOk = false;
            lastValidationMsg = "Syntax error: " + err;
        }
        rebuildContent();
    }

    private void saveCode() {
        String err = code.trim().isEmpty() ? null : LuaSandbox.validateSyntax(code);
        if (err != null && !err.trim().isEmpty()) {
            showModal(new WndOptions(
                Icons.get(Icons.WARNING),
                "Lua Syntax Error",
                err + "\n\nSave anyway?",
                "Save Anyway",
                "Keep Editing"
            ) {
                @Override
                protected void onSelect(int index) {
                    if (index == 0) {
                        performSave();
                    }
                }
            });
            return;
        }
        performSave();
    }

    private void performSave() {
        if (saveCallback != null) {
            saveCallback.onSave(code);
            hide();
            return;
        }

        if (targetMod != null) {
            try {
                repackageModWithNewCode(targetMod, code);
                targetMod.codeTemplate = code;
                if (targetMod.enabled) {
                    ModRegistry.getInstance().reloadEnabledModRuntimes();
                    ModAssetManager.getInstance().reloadAssetOverrides();
                }
                showModal(new WndMessage("Saved code.lua to " + targetMod.name + "."));
                hide();
            } catch (Exception e) {
                showModal(new WndMessage("Failed to save code.lua:\n" + e.getMessage()));
            }
        } else {
            hide();
        }
    }

    private void repackageModWithNewCode(Mod mod, String newCode) throws IOException {
        if (mod.installPath == null || mod.installPath.isEmpty()) {
            throw new IOException("Mod has no installPath on disk.");
        }
        File zipFile = new File(mod.installPath);
        if (!zipFile.exists()) {
            throw new IOException("Mod archive not found: " + mod.installPath);
        }

        File tempExtract = new File(ModStorageManager.getInstance().getCacheDirectory(), "_edit_" + System.currentTimeMillis());
        if (!tempExtract.mkdirs()) {
            throw new IOException("Could not create temporary staging directory.");
        }

        try {
            // Extract existing entries safely
            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
                ZipEntry entry;
                byte[] buf = new byte[4096];
                while ((entry = zis.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (name.contains("..") || name.startsWith("/")) continue;
                    File outFile = new File(tempExtract, name);
                    if (entry.isDirectory()) {
                        outFile.mkdirs();
                    } else {
                        File parent = outFile.getParentFile();
                        if (parent != null) parent.mkdirs();
                        try (FileOutputStream fos = new FileOutputStream(outFile)) {
                            int len;
                            while ((len = zis.read(buf)) > 0) {
                                fos.write(buf, 0, len);
                            }
                        }
                    }
                    zis.closeEntry();
                }
            }

            // Overwrite code.lua
            File codeFile = new File(tempExtract, "code.lua");
            try (FileOutputStream fos = new FileOutputStream(codeFile)) {
                fos.write(newCode.getBytes(StandardCharsets.UTF_8));
            }

            // Repackage to temp ZIP and replace original
            File tempZip = new File(zipFile.getParentFile(), zipFile.getName() + ".tmp");
            ModStorageManager.getInstance().packageModToZip(tempExtract, tempZip);
            ModStorageManager.copyFile(tempZip, zipFile);
            tempZip.delete();

            // Re-extract active cache so runtime reads updated code
            ModStorageManager.getInstance().extractModPackage(zipFile, mod.id);
        } finally {
            deleteRecursive(tempExtract);
        }
    }

    private static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }

    private static String formatWithLineNumbers(String text) {
        String[] lines = text.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        int max = Math.min(lines.length, 80);
        for (int i = 0; i < max; i++) {
            if (i > 0) sb.append('\n');
            sb.append(String.format("%2d: %s", i + 1, lines[i]));
        }
        if (lines.length > max) {
            sb.append("\n... (").append(lines.length - max).append(" more lines)");
        }
        return sb.toString();
    }

    private static final String SNIPPET_DAMAGE_HOOK =
        "function onDamageCalc(ctx)\n" +
        "    if ctx.isHero then\n" +
        "        return math.floor((ctx.damage or 1) * 1.5)\n" +
        "    end\n" +
        "    return ctx.damage\n" +
        "end\n" +
        "spd.registerHookWithPriority('DAMAGE_CALCULATE', 'onDamageCalc', 50)";

    private static final String SNIPPET_KILL_HOOK =
        "function onMobDeath(ctx)\n" +
        "    spd.giveGold(10)\n" +
        "    spd.glogPositive('Bonus +10 gold!')\n" +
        "end\n" +
        "spd.registerHook('MOB_DEATH', 'onMobDeath')";

    private static final String SNIPPET_LEVEL_ENTER =
        "function onLevelEnter(ctx)\n" +
        "    local d = spd.getCurrentDepth()\n" +
        "    spd.glog('Entered depth ' .. tostring(d))\n" +
        "end\n" +
        "spd.registerHook('LEVEL_ENTER', 'onLevelEnter')";

    private static final String SNIPPET_GIVE_ITEM =
        "function grantStarterLoot()\n" +
        "    spd.giveItem('PotionOfHealing', 0)\n" +
        "    spd.glogPositive('Received a Potion of Healing!')\n" +
        "end";

    private static final String SNIPPET_HEAL_HERO =
        "function healOnLevelUp(ctx)\n" +
        "    spd.healHero(10)\n" +
        "    spd.grantBuff('Bless', 10)\n" +
        "end\n" +
        "spd.registerHook('HERO_LEVEL_UP_POST', 'healOnLevelUp')";

    private static final String SNIPPET_LOG_BANNER =
        "function onLoad()\n" +
        "    spd.log('Mod loaded!')\n" +
        "    spd.glogPositive('My mod is active!')\n" +
        "end";
}
