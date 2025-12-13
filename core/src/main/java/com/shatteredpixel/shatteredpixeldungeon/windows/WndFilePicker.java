package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;

/**
 * A simple file picker window for selecting files from the filesystem.
 */
public class WndFilePicker extends Window {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 250;

    private File currentDir;
    private FileCallback onFileSelected;
    private String extensionFilter;

    private Component listContent;
    private ScrollPane scrollPane;
    private RenderedTextBlock pathText;

    public interface FileCallback {
        void onSelect(File file);
    }

    public WndFilePicker(String title, String extensionFilter, FileCallback onFileSelected) {
        super();

        this.extensionFilter = extensionFilter;
        this.onFileSelected = onFileSelected;

        // Start at game root or user home
        currentDir = new File(".").getAbsoluteFile().getParentFile();

        resize(WIDTH, HEIGHT);

        // Title
        RenderedTextBlock titleText = PixelScene.renderTextBlock(title, 10);
        titleText.hardlight(TITLE_COLOR);
        titleText.setPos((WIDTH - titleText.width()) / 2, 4);
        add(titleText);

        // Current Path
        pathText = PixelScene.renderTextBlock(currentDir.getName(), 6);
        pathText.hardlight(0xCCCCCC);
        pathText.maxWidth(WIDTH - 8);
        pathText.setPos(4, titleText.bottom() + 4);
        add(pathText);

        // List Area
        listContent = new Component();
        scrollPane = new ScrollPane(listContent);
        add(scrollPane);
        scrollPane.setRect(0, pathText.bottom() + 4, WIDTH, HEIGHT - 40 - pathText.bottom());

        // Cancel Button
        int buttonHeight = AccessibilityConstants.getButtonHeight();
        RedButton cancelBtn = new RedButton("CANCEL") {
            @Override
            protected void onClick() {
                hide();
            }
        };
        cancelBtn.setRect(WIDTH - 64, HEIGHT - buttonHeight - 2, 60, buttonHeight);
        add(cancelBtn);

        // Up Button
        RedButton upBtn = new RedButton("UP") {
            @Override
            protected void onClick() {
                if (currentDir.getParentFile() != null) {
                    currentDir = currentDir.getParentFile();
                    refreshList();
                }
            }
        };
        upBtn.setRect(4, HEIGHT - buttonHeight - 2, 40, buttonHeight);
        add(upBtn);

        refreshList();
    }

    private void refreshList() {
        listContent.clear();
        pathText.text(currentDir.getAbsolutePath());
        if (pathText.width() > WIDTH - 8) {
            pathText.text("..." + currentDir.getName());
        }

        File[] files = currentDir.listFiles();
        if (files == null)
            return;

        Arrays.sort(files, (f1, f2) -> {
            if (f1.isDirectory() && !f2.isDirectory())
                return -1;
            if (!f1.isDirectory() && f2.isDirectory())
                return 1;
            return f1.getName().compareToIgnoreCase(f2.getName());
        });

        float pos = 0;
        for (File file : files) {
            if (file.isHidden())
                continue;
            if (!file.isDirectory() && extensionFilter != null && !file.getName().endsWith(extensionFilter))
                continue;

            pos = addFileEntry(file, pos);
        }

        listContent.setSize(WIDTH, pos);
    }

    private float addFileEntry(File file, float yPos) {
        float height = 18;
        float width = WIDTH - 4;

        ColorBlock bg = new ColorBlock(width, height, file.isDirectory() ? 0x222222 : 0x111111);
        bg.x = 2;
        bg.y = yPos;
        listContent.add(bg);

        String name = file.getName();
        if (file.isDirectory())
            name = "[" + name + "]";

        RenderedTextBlock nameText = PixelScene.renderTextBlock(name, 8);
        nameText.hardlight(file.isDirectory() ? 0xFFCC00 : 0xFFFFFF);
        nameText.maxWidth((int) width - 4);
        nameText.setPos(4, yPos + 2);
        listContent.add(nameText);

        // Click handler (invisible button over the entry)
        Button clickArea = new Button() {
            @Override
            protected void onClick() {
                if (file.isDirectory()) {
                    currentDir = file;
                    refreshList();
                } else {
                    if (onFileSelected != null) {
                        onFileSelected.onSelect(file);
                    }
                    hide();
                }
            }
        };
        clickArea.setRect(0, yPos, WIDTH, height);
        listContent.add(clickArea);

        return yPos + height + 1;
    }
}
