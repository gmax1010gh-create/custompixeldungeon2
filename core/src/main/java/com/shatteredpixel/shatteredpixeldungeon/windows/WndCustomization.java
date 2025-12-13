package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.RectF;

/**
 * Main customization window with category buttons.
 * 
 * Layout: Scrollable 1 column x 6 rows with icons
 */
public class WndCustomization extends Window {

    private static final int WIDTH_P = 120;
    private static final int WIDTH_L = 160;
    private static final int HEIGHT_P = 200;
    private static final int HEIGHT_L = 160;

    public WndCustomization() {
        super();
        try {
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("WndCustomization opened");
        } catch (Throwable ignored) {
        }

        boolean landscape = PixelScene.landscape();
        int w = landscape ? WIDTH_L : WIDTH_P;
        int h = landscape ? HEIGHT_L : HEIGHT_P;
        resize(w, h);

        // Title
        RenderedTextBlock titleText = PixelScene.renderTextBlock("Customizations", 12);
        titleText.hardlight(TITLE_COLOR);
        titleText.setPos((w - titleText.width()) / 2, 4);
        add(titleText);

        // Exit button
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(w - btnExit.width() - 2, 2);
        add(btnExit);

        // Scrollable content area
        float titleBarHeight = titleText.bottom() + 6;
        float scrollHeight = h - titleBarHeight - 4;

        Component content = new Component();

        // Categories with better-matched icons
        String[] categories = { "Characters", "Items", "Visuals", "Audio", "Mechanics", "Performance" };
        Icons[] icons = {
                Icons.DEPTH, // Characters - hero/depth icon
                Icons.BACKPACK, // Items - backpack icon
                Icons.DISPLAY, // Visuals - display icon
                Icons.AUDIO, // Audio - audio icon
                Icons.CHALLENGE_COLOR, // Mechanics - challenge icon
                Icons.PREFS // Performance - preferences icon
        };

        int buttonHeight = 26;
        int verticalSpacing = 4;
        int buttonMargin = 4;
        int buttonWidth = w - (buttonMargin * 2) - 12; // Account for scrollbar
        float pos = 0;

        for (int i = 0; i < categories.length; i++) {
            CategoryButton btn = new CategoryButton(categories[i], icons[i]);
            btn.setRect(buttonMargin, pos, buttonWidth, buttonHeight);
            content.add(btn);
            pos += buttonHeight + verticalSpacing;
        }

        content.setSize(buttonWidth + buttonMargin * 2, pos);

        ScrollPane scrollPane = new ScrollPane(content);
        add(scrollPane);
        scrollPane.setRect(0, titleBarHeight, w, scrollHeight);
    }

    private class CategoryButton extends com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton {
        private String categoryName;

        public CategoryButton(String label, Icons iconType) {
            super(Chrome.Type.GREY_BUTTON_TR, label);
            this.categoryName = label;

            // Add icon to button
            Image icon = Icons.get(iconType);
            icon.scale.set(0.9f);
            icon(icon);
        }

        @Override
        protected void onClick() {
            // Create the sub-window
            Window wnd = null;
            switch (categoryName) {
                case "Characters":
                    wnd = new WndCharacters();
                    break;
                case "Items":
                    wnd = new WndItems();
                    break;
                case "Visuals":
                    wnd = new WndVisuals();
                    break;
                case "Audio":
                    wnd = new WndAudio();
                    break;
                case "Mechanics":
                    wnd = new WndMechanics();
                    break;
                case "Performance":
                    wnd = new WndPerformance();
                    break;
            }

            if (wnd != null) {
                Game.scene().addToFront(wnd);
            }
        }
    }
}
