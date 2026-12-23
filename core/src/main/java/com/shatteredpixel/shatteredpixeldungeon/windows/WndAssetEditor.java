package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Asset override manager built on WndCustomizationBase.
 * Allows selecting vanilla asset target paths (sprites, interfaces, music, sounds)
 * and attaching local replacement files (.png, .jpg, .ogg, .wav, .mp3, .json, .txt, .frag, .vert).
 */
public class WndAssetEditor extends WndCustomizationBase {

    private static final String[] PRESET_TARGETS = new String[] {
        "sprites/warrior.png",
        "sprites/mage.png",
        "sprites/rogue.png",
        "sprites/huntress.png",
        "sprites/duelist.png",
        "sprites/cleric.png",
        "sprites/rat.png",
        "sprites/gnoll.png",
        "sprites/goo.png",
        "interfaces/banners.png",
        "interfaces/toolbar.png",
        "music/sewers_1.ogg",
        "music/theme_1.ogg",
        "sounds/hit.mp3",
        "sounds/click.mp3",
        "Custom path..."
    };

    private static final String[] ASSET_EXTENSIONS = new String[] {
        ".png", ".jpg", ".ogg", ".wav", ".mp3", ".json", ".txt", ".frag", ".vert"
    };

    private final Mod viewOnlyMod;
    private final Map<String, File> attachedAssets;
    private final List<Mod.AssetReplacement> assetEntries;
    private final Runnable onChanged;
    private final boolean readOnly;

    /**
     * Read-only inspector mode for an already-installed mod.
     */
    public WndAssetEditor(Mod mod) {
        super("Assets: " + (mod != null ? mod.name : "Mod"), Icons.DISPLAY);
        this.viewOnlyMod = mod;
        this.attachedAssets = new LinkedHashMap<>();
        this.assetEntries = mod != null && mod.assets != null ? mod.assets : new ArrayList<>();
        this.onChanged = null;
        this.readOnly = true;
        initUI();
    }

    /**
     * Editable mode used by WndModCreator to attach, replace, or remove override files.
     */
    public WndAssetEditor(Map<String, File> attachedAssets,
                          List<Mod.AssetReplacement> assetEntries,
                          Runnable onChanged) {
        super("Asset Overrides", Icons.DISPLAY);
        this.viewOnlyMod = null;
        this.attachedAssets = attachedAssets != null ? attachedAssets : new LinkedHashMap<>();
        this.assetEntries = assetEntries != null ? assetEntries : new ArrayList<>();
        this.onChanged = onChanged;
        this.readOnly = false;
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
        return 320;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 260;
    }

    @Override
    public void updateModifiedBadge() {
        // Clean header
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;

        RenderedTextBlock info = PixelScene.renderTextBlock(
            readOnly
                ? "Declared asset replacements (" + assetEntries.size() + ")."
                : "Attach PNG/JPG/OGG/WAV/MP3 files to override vanilla game assets in Modded runs.",
            6);
        info.hardlight(COLOR_DEFAULT);
        info.maxWidth((int) cw);
        info.setPos(x, y);
        parent.add(info);
        y = info.bottom() + 6;

        if (!readOnly) {
            RedButton btnAdd = new RedButton("+ Add Asset Override", compact ? 6 : 7) {
                @Override
                protected void onClick() {
                    pickTargetAsset();
                }
            };
            btnAdd.setRect(x, y, cw, btnH);
            parent.add(btnAdd);
            y += btnH + 8;
        }

        if (assetEntries.isEmpty()) {
            RenderedTextBlock empty = PixelScene.renderTextBlock(
                "No asset overrides attached yet.", 7);
            empty.hardlight(COLOR_MUTED);
            empty.setPos(x + (cw - empty.width()) / 2f, y + 10);
            parent.add(empty);
            return empty.bottom() + 20;
        }

        for (int i = 0; i < assetEntries.size(); i++) {
            Mod.AssetReplacement entry = assetEntries.get(i);
            y = addAssetCard(parent, x, y, cw, entry, compact, btnH);
        }

        return y + 4;
    }

    private float addAssetCard(Component parent, float x, float y, float cw,
                               Mod.AssetReplacement entry, boolean compact, int btnH) {
        File localFile = attachedAssets.get(entry.replacementPath);
        if (localFile == null && viewOnlyMod != null) {
            File cacheDir = ModStorageManager.getInstance().getExtractedCacheDir(viewOnlyMod.id);
            File candidate = new File(cacheDir, entry.replacementPath);
            if (candidate.exists()) localFile = candidate;
        }

        RenderedTextBlock origLbl = PixelScene.renderTextBlock("Target: " + entry.originalAsset, 6);
        origLbl.hardlight(COLOR_ACCENT);
        origLbl.maxWidth((int) (cw - 8));

        String replDetail = entry.replacementPath;
        if (localFile != null && localFile.exists()) {
            replDetail += "  (" + ModMetadata.formatFileSize(localFile.length()) + ")";
        }
        RenderedTextBlock replLbl = PixelScene.renderTextBlock("File: " + replDetail, 6);
        replLbl.hardlight(localFile != null && localFile.exists() ? 0x66FF88 : COLOR_WARNING);
        replLbl.maxWidth((int) (cw - 8));

        float cardH = origLbl.height() + replLbl.height() + 10 + (readOnly ? 0 : btnH + 4);
        ColorBlock bg = new ColorBlock(cw, cardH, 0x55222233);
        bg.x = x;
        bg.y = y;
        parent.add(bg);

        origLbl.setPos(x + 4, y + 4);
        parent.add(origLbl);
        replLbl.setPos(x + 4, origLbl.bottom() + 2);
        parent.add(replLbl);

        if (!readOnly) {
            float by = replLbl.bottom() + 4;
            float gap = 4f;
            float halfW = (cw - 8 - gap) / 2f;

            StyledButton btnReplace = new StyledButton(Chrome.Type.GREY_BUTTON, "Replace", 6) {
                @Override
                protected void onClick() {
                    pickFileForTarget(entry.originalAsset);
                }
            };
            btnReplace.setRect(x + 4, by, halfW, btnH);
            parent.add(btnReplace);

            RedButton btnRemove = new RedButton("Remove", 6) {
                @Override
                protected void onClick() {
                    attachedAssets.remove(entry.replacementPath);
                    assetEntries.remove(entry);
                    if (onChanged != null) onChanged.run();
                    rebuildContent();
                }
            };
            btnRemove.setRect(x + 4 + halfW + gap, by, cw - 8 - halfW - gap, btnH);
            parent.add(btnRemove);
        }

        return y + cardH + 4;
    }

    private void pickTargetAsset() {
        showModal(new WndOptions(
            Icons.get(Icons.DISPLAY),
            "Select Vanilla Asset Target",
            "Choose which game asset to replace:",
            PRESET_TARGETS
        ) {
            @Override
            protected void onSelect(int index) {
                if (index < 0 || index >= PRESET_TARGETS.length) return;
                String chosen = PRESET_TARGETS[index];
                if ("Custom path...".equals(chosen)) {
                    showModal(new WndTextInput(
                        "Custom Target Path",
                        "Example: sprites/warrior.png or music/sewers_1.ogg",
                        "sprites/",
                        120,
                        false,
                        "Next",
                        "Cancel"
                    ) {
                        @Override
                        public void onSelect(boolean positive, String text) {
                            if (positive && text != null && !text.trim().isEmpty()) {
                                pickFileForTarget(text.trim().replace('\\', '/'));
                            }
                        }
                    });
                } else {
                    pickFileForTarget(chosen);
                }
            }
        });
    }

    private void pickFileForTarget(String targetPath) {
        showModal(new WndFilePicker(
            "Pick Replacement for " + new File(targetPath).getName(),
            ASSET_EXTENSIONS,
            (file) -> {
                if (file == null || !file.exists()) return;
                final String normalizedTarget = targetPath.replace('\\', '/').replaceFirst("^/+", "");
                String zipEntryPath = "assets/" + normalizedTarget;

                // Remove existing entry for same target
                assetEntries.removeIf(a -> a.originalAsset.equalsIgnoreCase(normalizedTarget));
                attachedAssets.put(zipEntryPath, file);
                assetEntries.add(new Mod.AssetReplacement(normalizedTarget, zipEntryPath));

                if (onChanged != null) onChanged.run();
                rebuildContent();
            }
        ));
    }
}
