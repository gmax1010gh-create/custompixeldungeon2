package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.LuaSandbox;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModPackageValidator;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModStorageManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Full-featured Free Mod Creator window built on WndCustomizationBase.
 * 3 tabs:
 * - Info: Name, auto-slugged Mod ID, Author, Version, Category, Description, Permissions, Deps/Conflicts
 * - Code & Assets: Starter Lua templates, WndCodeEditor integration, syntax check, WndAssetEditor
 * - Package & Share: Validation checklist, Install Locally, Export .zip + SHA-256, Submit Free Mod
 */
public class WndModCreator extends WndCustomizationBase {

    private static final String[] CATEGORIES = new String[] {
        "Utility", "Combat", "Art", "Audio", "Content", "Overhaul"
    };

    private static final String[] TEMPLATE_NAMES = new String[] {
        "Blank Mod",
        "Double Hero Damage",
        "Bonus Loot & Gold",
        "Vampiric Lifesteal",
        "Custom Sprite Override"
    };

    private String modName = "";
    private String modId = "";
    private boolean modIdManuallyEdited = false;
    private String modAuthor = "";
    private String modVersion = "1.0.0";
    private String modCategory = "Utility";
    private String modDescription = "";
    private String depsCsv = "";
    private String conflictsCsv = "";
    private final Set<Mod.ModPermission> permissions = EnumSet.of(
        Mod.ModPermission.MODIFY_HERO,
        Mod.ModPermission.MODIFY_ITEMS
    );

    private String selectedTemplate = TEMPLATE_NAMES[0];
    private String luaCode = TEMPLATE_BLANK;
    private final List<Mod.ModHook> hooks = new ArrayList<>();
    private final Map<String, File> attachedAssets = new LinkedHashMap<>();
    private final List<Mod.AssetReplacement> assetEntries = new ArrayList<>();

    private File lastExportedZip = null;
    private String lastExportedSha256 = "";

    public WndModCreator() {
        super("Mod Creator", Icons.CHANGES);
        addTab("Info", this::buildInfoTab);
        addTab("Code & Assets", this::buildCodeAssetsTab);
        addTab("Package & Share", this::buildPackageTab);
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
        return 275;
    }

    @Override
    public void updateModifiedBadge() {
        // Keep header clean
    }

    // ==================== TAB 1: INFO ====================

    private float buildInfoTab(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;
        float gap = 3f;

        y = addFieldButton(parent, x, y, cw, btnH, "Mod Name:", modName.isEmpty() ? "(tap to enter)" : modName,
            "Mod Name", modName, 60, false, (val) -> {
                modName = val.trim();
                if (!modIdManuallyEdited) {
                    modId = slugifyModId(modName);
                }
            });

        y = addFieldButton(parent, x, y, cw, btnH, "Mod ID (unique):", modId.isEmpty() ? "(auto from name)" : modId,
            "Mod ID (e.g. com.you.mymod)", modId, 80, false, (val) -> {
                modId = val.trim();
                modIdManuallyEdited = !modId.isEmpty();
            });

        float halfW = (cw - gap) / 2f;
        y = addFieldButtonPair(parent, x, y, cw, halfW, btnH,
            "Author:", modAuthor.isEmpty() ? "(tap)" : modAuthor, "Author", modAuthor, 40, (val) -> modAuthor = val.trim(),
            "Version:", modVersion, "Version (x.y.z)", modVersion, 16, (val) -> modVersion = val.trim());

        // Category selector
        RenderedTextBlock catLbl = PixelScene.renderTextBlock("Category:", 6);
        catLbl.hardlight(COLOR_MUTED);
        catLbl.setPos(x, y);
        parent.add(catLbl);
        y = catLbl.bottom() + 2;

        StyledButton btnCat = new StyledButton(Chrome.Type.GREY_BUTTON, modCategory, compact ? 6 : 7) {
            @Override
            protected void onClick() {
                cycleCategory();
                rebuildContent();
            }
        };
        btnCat.setRect(x, y, cw, btnH);
        parent.add(btnCat);
        y += btnH + 5;

        String descPreview = modDescription.isEmpty()
            ? "(tap to enter description)"
            : (modDescription.length() > 38 ? modDescription.substring(0, 35) + "..." : modDescription);
        y = addFieldButton(parent, x, y, cw, btnH, "Description:", descPreview,
            "Description", modDescription, 240, true, (val) -> modDescription = val.trim());

        y = addFieldButton(parent, x, y, cw, btnH, "Dependencies (IDs, comma-sep):",
            depsCsv.isEmpty() ? "(none)" : depsCsv, "Dependencies (comma-separated mod IDs)", depsCsv, 200, false,
            (val) -> depsCsv = val.trim());

        y = addFieldButton(parent, x, y, cw, btnH, "Conflicts (IDs, comma-sep):",
            conflictsCsv.isEmpty() ? "(none)" : conflictsCsv, "Incompatible Mod IDs (comma-separated)", conflictsCsv, 200, false,
            (val) -> conflictsCsv = val.trim());

        // Permissions
        y = addSectionHeader(parent, y + 2, "Permissions");
        y += 2;
        for (Mod.ModPermission perm : Mod.ModPermission.values()) {
            CheckBox cb = new CheckBox(perm.name()) {
                @Override
                protected void onClick() {
                    super.onClick();
                    if (checked()) permissions.add(perm);
                    else permissions.remove(perm);
                }
            };
            cb.checked(permissions.contains(perm));
            cb.setRect(x, y, cw, compact ? 15 : 16);
            parent.add(cb);
            y += (compact ? 16 : 17);
        }

        return y + 4;
    }

    // ==================== TAB 2: CODE & ASSETS ====================

    private float buildCodeAssetsTab(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;
        float gap = 3f;

        // Starter template selector
        y = addSectionHeader(parent, y, "Starter Lua Template");
        y += 2;

        StyledButton btnTemplate = new StyledButton(Chrome.Type.GREY_BUTTON, "Template: " + selectedTemplate, compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndOptions(
                    Icons.get(Icons.CHANGES),
                    "Choose Starter Template",
                    "This replaces the current draft code & starter hooks:",
                    TEMPLATE_NAMES
                ) {
                    @Override
                    protected void onSelect(int index) {
                        if (index >= 0 && index < TEMPLATE_NAMES.length) {
                            applyTemplate(TEMPLATE_NAMES[index]);
                            rebuildContent();
                        }
                    }
                });
            }
        };
        btnTemplate.setRect(x, y, cw, btnH);
        parent.add(btnTemplate);
        y += btnH + 6;

        // Code Editor card
        y = addSectionHeader(parent, y, "Lua Script (code.lua)");
        y += 2;

        int lineCount = luaCode.trim().isEmpty() ? 0 : luaCode.split("\n", -1).length;
        String syntaxErr = luaCode.trim().isEmpty() ? null : LuaSandbox.validateSyntax(luaCode);
        RenderedTextBlock codeStat = PixelScene.renderTextBlock(
            lineCount + " lines  •  " + hooks.size() + " hook(s)  •  "
                + (syntaxErr == null ? "Syntax OK" : "Syntax Error!"),
            6);
        codeStat.hardlight(syntaxErr == null ? 0x66FF88 : 0xFF6666);
        codeStat.setPos(x, y);
        parent.add(codeStat);
        y = codeStat.bottom() + 4;

        float halfW = (cw - gap) / 2f;
        RedButton btnEditCode = new RedButton("Edit code.lua", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndCodeEditor("Edit code.lua", luaCode, (updated) -> {
                    luaCode = updated;
                    rebuildContent();
                }));
            }
        };
        btnEditCode.setRect(x, y, halfW, btnH);
        parent.add(btnEditCode);

        StyledButton btnCheckSyntax = new StyledButton(Chrome.Type.GREY_BUTTON, "Check Syntax", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                String err = luaCode.trim().isEmpty() ? null : LuaSandbox.validateSyntax(luaCode);
                if (err == null) {
                    showModal(new WndMessage("Lua syntax OK! No errors found."));
                } else {
                    showModal(new WndMessage("Lua syntax error:\n\n" + err));
                }
            }
        };
        btnCheckSyntax.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnCheckSyntax);
        y += btnH + 8;

        // Asset Overrides card
        y = addSectionHeader(parent, y, "Asset Overrides (assets/)");
        y += 2;

        RenderedTextBlock assetStat = PixelScene.renderTextBlock(
            assetEntries.size() + " custom asset(s) attached (PNG/JPG/OGG/WAV/MP3).", 6);
        assetStat.hardlight(COLOR_DEFAULT);
        assetStat.maxWidth((int) cw);
        assetStat.setPos(x, y);
        parent.add(assetStat);
        y = assetStat.bottom() + 4;

        RedButton btnAssets = new RedButton("Manage Attached Assets", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                showModal(new WndAssetEditor(attachedAssets, assetEntries, () -> rebuildContent()));
            }
        };
        btnAssets.setRect(x, y, cw, btnH);
        parent.add(btnAssets);
        y += btnH + 8;

        // Registered Hooks preview
        y = addSectionHeader(parent, y, "Manifest Hooks (" + hooks.size() + ")");
        y += 2;
        if (hooks.isEmpty()) {
            RenderedTextBlock noHooks = PixelScene.renderTextBlock(
                "No manifest hooks declared (script can still call spd.registerHook at load time).", 6);
            noHooks.hardlight(COLOR_MUTED);
            noHooks.maxWidth((int) cw);
            noHooks.setPos(x, y);
            parent.add(noHooks);
            y = noHooks.bottom() + 4;
        } else {
            for (Mod.ModHook h : hooks) {
                RenderedTextBlock ht = PixelScene.renderTextBlock(
                    "• " + h.hookId + " -> " + h.luaFunction + " (p=" + h.priority + ")", 6);
                ht.hardlight(0x88CCFF);
                ht.maxWidth((int) cw);
                ht.setPos(x + 4, y);
                parent.add(ht);
                y = ht.bottom() + 2;
            }
        }

        return y + 6;
    }

    // ==================== TAB 3: PACKAGE & SHARE ====================

    private float buildPackageTab(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 18 : 20;

        // Validation checklist
        y = addSectionHeader(parent, y, "Package Validation");
        y += 2;

        boolean okId = !modId.trim().isEmpty() && modId.matches("[a-zA-Z0-9._-]+");
        boolean okName = !modName.trim().isEmpty();
        boolean okVer = !modVersion.trim().isEmpty() && modVersion.matches("\\d+\\.\\d+(\\.\\d+)?");
        String luaErr = luaCode.trim().isEmpty() ? null : LuaSandbox.validateSyntax(luaCode);
        boolean okLua = luaErr == null;

        y = addCheckLine(parent, x, y, cw, okName, "Name: " + (okName ? modName : "required"));
        y = addCheckLine(parent, x, y, cw, okId, "ID: " + (okId ? modId : "required (letters/digits/._-)"));
        y = addCheckLine(parent, x, y, cw, okVer, "Version: " + (okVer ? modVersion : "use x.y.z"));
        y = addCheckLine(parent, x, y, cw, okLua, "Lua syntax: " + (okLua ? "OK" : "ERROR"));
        y += 4;

        // Archive layout preview
        y = addSectionHeader(parent, y, "Archive Structure (.zip)");
        y += 2;
        RenderedTextBlock files = PixelScene.renderTextBlock(
            "• metadata.json\n"
                + "• code.lua (" + (luaCode.trim().isEmpty() ? "empty" : luaCode.split("\n", -1).length + " lines") + ")\n"
                + "• assets/ (" + assetEntries.size() + " file(s))",
            6);
        files.hardlight(COLOR_DEFAULT);
        files.setPos(x + 4, y);
        parent.add(files);
        y = files.bottom() + 8;

        // Primary actions
        RedButton btnInstall = new RedButton("Validate & Install Locally", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                validateAndInstall();
            }
        };
        btnInstall.setRect(x, y, cw, btnH);
        parent.add(btnInstall);
        y += btnH + 4;

        StyledButton btnExport = new StyledButton(Chrome.Type.GREY_BUTTON, "Export Shareable .zip", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                exportZip();
            }
        };
        btnExport.setRect(x, y, cw, btnH);
        parent.add(btnExport);
        y += btnH + 4;

        StyledButton btnSubmit = new StyledButton(Chrome.Type.GREY_BUTTON, "Submit Free Mod to Community", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                submitFreeMod();
            }
        };
        btnSubmit.textColor(0x66FF88);
        btnSubmit.setRect(x, y, cw, btnH);
        parent.add(btnSubmit);
        y += btnH + 6;

        RenderedTextBlock freeNote = PixelScene.renderTextBlock(
            "All community mods are 100% free and open to share.", 6);
        freeNote.hardlight(0x88DDAA);
        freeNote.maxWidth((int) cw);
        freeNote.setPos(x, y);
        parent.add(freeNote);
        y = freeNote.bottom() + 6;

        if (lastExportedZip != null && lastExportedZip.exists()) {
            RenderedTextBlock expTxt = PixelScene.renderTextBlock(
                "Last export:\n" + lastExportedZip.getAbsolutePath() + "\nSHA-256: " + lastExportedSha256, 6);
            expTxt.hardlight(COLOR_MUTED);
            expTxt.maxWidth((int) cw);
            expTxt.setPos(x, y);
            parent.add(expTxt);
            y = expTxt.bottom() + 4;
        }

        return y + 4;
    }

    // ==================== ACTIONS ====================

    private ModMetadata buildMetadata() throws Mod.ModValidationException {
        ModMetadata meta = new ModMetadata();
        meta.id = modId.trim();
        meta.name = modName.trim();
        meta.author = modAuthor.trim().isEmpty() ? "Community" : modAuthor.trim();
        meta.version = modVersion.trim();
        meta.category = modCategory;
        meta.description = modDescription.trim();
        meta.minGameVersion = ModMetadata.DEFAULT_MIN_GAME_VERSION;
        meta.maxGameVersion = ModMetadata.DEFAULT_MAX_GAME_VERSION;
        meta.permissions.addAll(permissions);
        meta.hooks.addAll(hooks);
        meta.assets.addAll(assetEntries);

        if (!depsCsv.isEmpty()) {
            for (String token : depsCsv.split(",")) {
                String d = token.trim();
                if (!d.isEmpty()) {
                    meta.dependencies.add(new Mod.ModDependency(d, "*"));
                }
            }
        }
        if (!conflictsCsv.isEmpty()) {
            for (String token : conflictsCsv.split(",")) {
                String c = token.trim();
                if (!c.isEmpty()) {
                    meta.conflicts.add(c);
                }
            }
        }

        meta.validate();
        return meta;
    }

    private void validateAndInstall() {
        try {
            ModMetadata meta = buildMetadata();
            if (!luaCode.trim().isEmpty()) {
                String err = LuaSandbox.validateSyntax(luaCode);
                if (err != null) {
                    showModal(new WndMessage("Fix Lua syntax error first:\n\n" + err));
                    return;
                }
            }

            ModRegistry registry = ModRegistry.getInstance();
            if (registry.isInstalled(meta.id)) {
                showModal(new WndOptions(
                    Icons.get(Icons.WARNING),
                    "Overwrite Existing Mod?",
                    meta.id + " is already installed.\nReplace it with this new build?",
                    "Replace",
                    "Cancel"
                ) {
                    @Override
                    protected void onSelect(int index) {
                        if (index == 0) {
                            try {
                                Mod existing = registry.getModById(meta.id);
                                if (existing != null && existing.enabled) {
                                    registry.disableMod(meta.id);
                                }
                                registry.uninstallMod(meta.id);
                                installModNow(meta);
                            } catch (Exception e) {
                                showModal(new WndMessage("Install failed:\n" + e.getMessage()));
                            }
                        }
                    }
                });
                return;
            }
            installModNow(meta);
        } catch (Exception e) {
            showModal(new WndMessage("Validation failed:\n" + e.getMessage()));
        }
    }

    private void installModNow(ModMetadata meta) {
        try {
            Mod installed = ModRegistry.getInstance().createAndInstallMod(meta, luaCode, attachedAssets);
            showModal(new WndMessage(
                "Installed " + installed.name + " v" + installed.version + "!\n\n" +
                    "Open 'Manage Installed Mods' to enable it and launch a Modded Game."
            ));
        } catch (Exception e) {
            showModal(new WndMessage("Install failed:\n" + e.getMessage()));
        }
    }

    private void exportZip() {
        try {
            ModMetadata meta = buildMetadata();
            if (!luaCode.trim().isEmpty()) {
                String err = LuaSandbox.validateSyntax(luaCode);
                if (err != null) {
                    showModal(new WndMessage("Fix Lua syntax error before exporting:\n\n" + err));
                    return;
                }
            }

            String safeName = meta.id.replaceAll("[^a-zA-Z0-9._-]", "_") + "-" + meta.version + ".zip";
            File target = new File(ModStorageManager.getInstance().getExportsDir(), safeName);
            ModStorageManager.getInstance().packageModToZip(meta, luaCode, attachedAssets, target);

            // Validate generated archive with ModPackageValidator
            new ModPackageValidator().validateAndLoadMetadata(target.getAbsolutePath());

            lastExportedZip = target;
            lastExportedSha256 = ModStorageManager.getInstance().computeSha256(target);
            rebuildContent();

            showModal(new WndMessage(
                "Exported & validated!\n\n" +
                    target.getAbsolutePath() + "\n\nSHA-256:\n" + lastExportedSha256
            ));
        } catch (Exception e) {
            showModal(new WndMessage("Export failed:\n" + e.getMessage()));
        }
    }

    private void submitFreeMod() {
        try {
            ModMetadata meta = buildMetadata();
            MarketplaceClient.getInstance().openCommunitySubmission(meta, lastExportedSha256, "");
        } catch (Exception e) {
            showModal(new WndMessage("Fill in valid Mod Name, ID, and Version first:\n" + e.getMessage()));
        }
    }

    // ==================== HELPERS & TEMPLATES ====================

    private void applyTemplate(String name) {
        selectedTemplate = name;
        hooks.clear();
        if ("Double Hero Damage".equals(name)) {
            luaCode = TEMPLATE_DOUBLE_DAMAGE;
            hooks.add(new Mod.ModHook("DAMAGE_CALCULATE", "onDamageCalc", 50));
            permissions.add(Mod.ModPermission.MODIFY_HERO);
        } else if ("Bonus Loot & Gold".equals(name)) {
            luaCode = TEMPLATE_BONUS_LOOT;
            hooks.add(new Mod.ModHook("MOB_DEATH", "onMobDeath", 50));
            permissions.add(Mod.ModPermission.MODIFY_ITEMS);
        } else if ("Vampiric Lifesteal".equals(name)) {
            luaCode = TEMPLATE_LIFESTEAL;
            hooks.add(new Mod.ModHook("HERO_ATTACK_POST", "onHeroAttackPost", 50));
            permissions.add(Mod.ModPermission.MODIFY_HERO);
        } else if ("Custom Sprite Override".equals(name)) {
            luaCode = TEMPLATE_SPRITE_OVERRIDE;
            permissions.add(Mod.ModPermission.MODIFY_UI);
            modCategory = "Art";
        } else {
            luaCode = TEMPLATE_BLANK;
        }
    }

    private void cycleCategory() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(modCategory)) {
                modCategory = CATEGORIES[(i + 1) % CATEGORIES.length];
                return;
            }
        }
        modCategory = CATEGORIES[0];
    }

    private static String slugifyModId(String name) {
        if (name == null || name.trim().isEmpty()) return "";
        String slug = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        slug = slug.replaceAll("^_+|_+$", "");
        if (slug.isEmpty()) return "";
        return "community." + slug;
    }

    private interface StringSetter {
        void set(String value);
    }

    private float addFieldButton(Component parent, float x, float y, float w, int btnH,
                                 String label, String valueText, String promptTitle, String initial,
                                 int maxLen, boolean multiline, StringSetter setter) {
        RenderedTextBlock lbl = PixelScene.renderTextBlock(label, 6);
        lbl.hardlight(COLOR_MUTED);
        lbl.setPos(x, y);
        parent.add(lbl);
        y = lbl.bottom() + 2;

        StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON, valueText, 6) {
            @Override
            protected void onClick() {
                showModal(new WndTextInput(promptTitle, null, initial, maxLen, multiline, "OK", "Cancel") {
                    @Override
                    public void onSelect(boolean positive, String text) {
                        if (positive && text != null) {
                            setter.set(text);
                            rebuildContent();
                        }
                    }
                });
            }
        };
        btn.setRect(x, y, w, btnH);
        parent.add(btn);
        return y + btnH + 5;
    }

    private float addFieldButtonPair(Component parent, float x, float y, float totalW, float halfW, int btnH,
                                     String lbl1, String val1, String title1, String init1, int max1, StringSetter set1,
                                     String lbl2, String val2, String title2, String init2, int max2, StringSetter set2) {
        float gap = totalW - halfW * 2f;
        float y1 = addFieldButton(parent, x, y, halfW, btnH, lbl1, val1, title1, init1, max1, false, set1);
        float y2 = addFieldButton(parent, x + halfW + gap, y, halfW, btnH, lbl2, val2, title2, init2, max2, false, set2);
        return Math.max(y1, y2);
    }

    private float addCheckLine(Component parent, float x, float y, float cw, boolean ok, String text) {
        RenderedTextBlock rt = PixelScene.renderTextBlock((ok ? "[OK] " : "[!] ") + text, 6);
        rt.hardlight(ok ? 0x66FF88 : 0xFF6666);
        rt.maxWidth((int) cw);
        rt.setPos(x + 2, y);
        parent.add(rt);
        return rt.bottom() + 2;
    }

    private static final String TEMPLATE_BLANK =
        "function onLoad()\n" +
        "    spd.log('Mod loaded!')\n" +
        "end\n";

    private static final String TEMPLATE_DOUBLE_DAMAGE =
        "function onLoad()\n" +
        "    spd.modifyPlayerDamage(2.0)\n" +
        "    spd.glogPositive('Double Hero Damage active!')\n" +
        "end\n\n" +
        "function onDamageCalc(ctx)\n" +
        "    if ctx.isHero then\n" +
        "        return math.floor((ctx.damage or 1) * 2.0)\n" +
        "    end\n" +
        "    return ctx.damage\n" +
        "end\n";

    private static final String TEMPLATE_BONUS_LOOT =
        "function onLoad()\n" +
        "    spd.modifyDropRate(1.5)\n" +
        "    spd.glogPositive('Bonus Loot & Gold active!')\n" +
        "end\n\n" +
        "function onMobDeath(ctx)\n" +
        "    spd.giveGold(15)\n" +
        "end\n";

    private static final String TEMPLATE_LIFESTEAL =
        "function onLoad()\n" +
        "    spd.glogPositive('Vampiric Lifesteal active!')\n" +
        "end\n\n" +
        "function onHeroAttackPost(ctx)\n" +
        "    local dmg = ctx.damage or 0\n" +
        "    if dmg >= 2 then\n" +
        "        spd.healHero(math.max(1, math.floor(dmg * 0.25)))\n" +
        "    end\n" +
        "end\n";

    private static final String TEMPLATE_SPRITE_OVERRIDE =
        "-- Attach PNG/OGG replacements in 'Manage Attached Assets'.\n" +
        "function onLoad()\n" +
        "    spd.log('Custom asset override mod loaded!')\n" +
        "end\n";
}
