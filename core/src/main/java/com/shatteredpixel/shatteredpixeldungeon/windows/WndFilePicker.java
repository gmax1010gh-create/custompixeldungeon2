package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModStorageManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.io.File;
import java.util.Arrays;
import java.util.Locale;

/**
 * Responsive file picker window for selecting local mod packages or asset files.
 * Built on WndCustomizationBase with portrait/desktop safe layout, case-insensitive
 * extension filters, quick-jump directories, and a manual path input fallback for
 * Android scoped storage.
 */
public class WndFilePicker extends WndCustomizationBase {

    public interface FileCallback {
        void onSelect(File file);
    }

    private final FileCallback onFileSelected;
    private final String[] extensionFilters;
    private File currentDir;

    public WndFilePicker(String title, String extensionFilter, FileCallback onFileSelected) {
        this(title,
            (extensionFilter == null || extensionFilter.trim().isEmpty())
                ? new String[0]
                : new String[] { extensionFilter.trim() },
            onFileSelected);
    }

    public WndFilePicker(String title, String[] extensionFilters, FileCallback onFileSelected) {
        super(title != null ? title : "Select File", Icons.BACKPACK);
        this.onFileSelected = onFileSelected;
        this.extensionFilters = normalizeFilters(extensionFilters);
        this.currentDir = chooseInitialDirectory();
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
        return 300;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 250;
    }

    @Override
    public void updateModifiedBadge() {
        // Keep header clean without "Default" badge
    }

    private static String[] normalizeFilters(String[] filters) {
        if (filters == null || filters.length == 0) return new String[0];
        int count = 0;
        for (String f : filters) {
            if (f != null && !f.trim().isEmpty()) count++;
        }
        String[] result = new String[count];
        int idx = 0;
        for (String f : filters) {
            if (f != null && !f.trim().isEmpty()) {
                result[idx++] = f.trim().toLowerCase(Locale.ROOT);
            }
        }
        return result;
    }

    private File chooseInitialDirectory() {
        try {
            File exports = ModStorageManager.getInstance().getExportsDir();
            if (exports != null && exports.exists() && exports.canRead()) {
                return exports;
            }
        } catch (Exception ignored) {}

        String userHome = System.getProperty("user.home");
        if (userHome != null && !userHome.isEmpty()) {
            File downloads = new File(userHome, "Downloads");
            if (downloads.exists() && downloads.canRead()) {
                return downloads;
            }
            File home = new File(userHome);
            if (home.exists() && home.canRead()) {
                return home;
            }
        }

        try {
            File modsDir = ModStorageManager.getInstance().getModsDir();
            if (modsDir != null && modsDir.exists()) {
                return modsDir;
            }
        } catch (Exception ignored) {}

        return new File(".").getAbsoluteFile();
    }

    @Override
    protected float buildSingleContent(Component parent, float cw) {
        float x = padX();
        float y = 6;
        boolean compact = isCompact();
        int btnH = compact ? 16 : 18;

        // Current path card
        String pathLabel = currentDir != null ? currentDir.getAbsolutePath() : "(none)";
        RenderedTextBlock pathTxt = PixelScene.renderTextBlock(pathLabel, compact ? 6 : 6);
        pathTxt.hardlight(COLOR_DEFAULT);
        pathTxt.maxWidth((int) Math.max(60, cw - 8));
        float pathCardH = pathTxt.height() + 8;

        ColorBlock pathBg = new ColorBlock(cw, pathCardH, 0x66000000);
        pathBg.x = x;
        pathBg.y = y;
        parent.add(pathBg);

        pathTxt.setPos(x + 4, y + 4);
        PixelScene.align(pathTxt);
        parent.add(pathTxt);
        y += pathCardH + 4;

        // Filter label
        if (extensionFilters.length > 0) {
            RenderedTextBlock filterTxt = PixelScene.renderTextBlock(
                "Filter: " + String.join(", ", extensionFilters), 6);
            filterTxt.hardlight(COLOR_MUTED);
            filterTxt.maxWidth((int) cw);
            filterTxt.setPos(x, y);
            parent.add(filterTxt);
            y = filterTxt.bottom() + 4;
        }

        // Quick-jump toolbar
        float gap = 3f;
        float btnW = (cw - gap * 2) / 3f;

        RedButton btnUp = new RedButton("Up", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                if (currentDir != null && currentDir.getParentFile() != null) {
                    currentDir = currentDir.getParentFile();
                    rebuildContent();
                }
            }
        };
        btnUp.enable(currentDir != null && currentDir.getParentFile() != null);
        btnUp.setRect(x, y, btnW, btnH);
        parent.add(btnUp);

        RedButton btnExports = new RedButton("Exports", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                try {
                    File exports = ModStorageManager.getInstance().getExportsDir();
                    if (exports != null) {
                        currentDir = exports;
                        rebuildContent();
                    }
                } catch (Exception ignored) {}
            }
        };
        btnExports.setRect(x + btnW + gap, y, btnW, btnH);
        parent.add(btnExports);

        RedButton btnPath = new RedButton("Path...", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                promptManualPath();
            }
        };
        btnPath.setRect(x + (btnW + gap) * 2, y, cw - (btnW + gap) * 2, btnH);
        parent.add(btnPath);
        y += btnH + 4;

        // Secondary quick jumps (Mods / Downloads)
        float halfW = (cw - gap) / 2f;
        StyledButton btnMods = new StyledButton(Chrome.Type.GREY_BUTTON, "Mods Dir", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                try {
                    currentDir = ModStorageManager.getInstance().getInstalledModsDir();
                    rebuildContent();
                } catch (Exception ignored) {}
            }
        };
        btnMods.setRect(x, y, halfW, btnH);
        parent.add(btnMods);

        StyledButton btnDownloads = new StyledButton(Chrome.Type.GREY_BUTTON, "Downloads", compact ? 6 : 7) {
            @Override
            protected void onClick() {
                String home = System.getProperty("user.home");
                if (home != null) {
                    File dl = new File(home, "Downloads");
                    if (dl.exists()) {
                        currentDir = dl;
                        rebuildContent();
                        return;
                    }
                }
                currentDir = ModStorageManager.getInstance().getDownloadsDir();
                rebuildContent();
            }
        };
        btnDownloads.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
        parent.add(btnDownloads);
        y += btnH + 6;

        // Directory listing
        File[] files = (currentDir != null) ? currentDir.listFiles() : null;
        if (files == null) {
            RenderedTextBlock denied = PixelScene.renderTextBlock(
                "Cannot read this folder on this device.\n" +
                    "On Android, use 'Path...' to enter a direct file path or copy files into the Mods/Exports folder.",
                6);
            denied.hardlight(COLOR_WARNING);
            denied.maxWidth((int) (cw - 8));
            denied.setPos(x + 4, y + 6);
            parent.add(denied);
            return denied.bottom() + 12;
        }

        Arrays.sort(files, (f1, f2) -> {
            if (f1.isDirectory() && !f2.isDirectory()) return -1;
            if (!f1.isDirectory() && f2.isDirectory()) return 1;
            return f1.getName().compareToIgnoreCase(f2.getName());
        });

        int shown = 0;
        for (File file : files) {
            if (file.isHidden()) continue;
            if (!file.isDirectory() && !matchesFilter(file.getName())) continue;

            y = addFileRow(parent, x, y, cw, file, compact);
            shown++;
        }

        if (shown == 0) {
            RenderedTextBlock empty = PixelScene.renderTextBlock(
                "No matching files in this folder." +
                    (extensionFilters.length > 0 ? "\nExpected: " + String.join(", ", extensionFilters) : ""),
                6);
            empty.hardlight(COLOR_MUTED);
            empty.maxWidth((int) (cw - 8));
            empty.setPos(x + 4, y + 8);
            parent.add(empty);
            y = empty.bottom() + 12;
        }

        return y + 4;
    }

    private boolean matchesFilter(String fileName) {
        if (extensionFilters.length == 0) return true;
        String lower = fileName.toLowerCase(Locale.ROOT);
        for (String ext : extensionFilters) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private float addFileRow(Component parent, float x, float y, float cw, File file, boolean compact) {
        boolean isDir = file.isDirectory();
        String label = isDir ? ("[DIR] " + file.getName()) : file.getName();

        StyledButton row = new StyledButton(Chrome.Type.GREY_BUTTON_TR, label, compact ? 6 : 7) {
            @Override
            protected void onClick() {
                if (isDir) {
                    currentDir = file;
                    rebuildContent();
                } else {
                    if (onFileSelected != null) {
                        onFileSelected.onSelect(file);
                    }
                    hide();
                }
            }
        };
        row.textColor(isDir ? COLOR_ACCENT : 0xFFFFFF);
        float rowH = compact ? 16 : 18;
        row.setRect(x, y, cw, rowH);
        parent.add(row);
        return y + rowH + 2;
    }

    private void promptManualPath() {
        String initial = currentDir != null ? currentDir.getAbsolutePath() : "";
        showModal(new WndTextInput(
            "Enter File or Folder Path",
            "Paste a full path to a file or directory.",
            initial,
            400,
            false,
            "Open",
            "Cancel"
        ) {
            @Override
            public void onSelect(boolean positive, String text) {
                if (!positive || text == null || text.trim().isEmpty()) return;
                File target = new File(text.trim());
                if (!target.exists()) {
                    showModal(new WndMessage("Path not found:\n" + target.getAbsolutePath()));
                    return;
                }
                if (target.isDirectory()) {
                    currentDir = target;
                    rebuildContent();
                } else {
                    if (onFileSelected != null) {
                        onFileSelected.onSelect(target);
                    }
                    WndFilePicker.this.hide();
                }
            }
        });
    }
}
