package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

public class WndColorPicker extends Window {
    
    private static final int WIDTH = 120;
    private static final int HEIGHT = 100;
    
    public WndColorPicker() {
        super();

        int y = 10;
        int buttonHeight = AccessibilityConstants.getButtonHeight();

        RedButton redBtn = new RedButton("Red") {
            @Override
            protected void onClick() {
                SPDSettings.customTextColor(0xFFFF0000);
                hide();
            }
        };
        redBtn.setRect(10, y, WIDTH - 20, buttonHeight);
        add(redBtn);
        y += buttonHeight + 4;

        RedButton greenBtn = new RedButton("Green") {
            @Override
            protected void onClick() {
                SPDSettings.customTextColor(0xFF00FF00);
                hide();
            }
        };
        greenBtn.setRect(10, y, WIDTH - 20, buttonHeight);
        add(greenBtn);
        y += buttonHeight + 4;

        RedButton resetBtn = new RedButton("Reset to White") {
            @Override
            protected void onClick() {
                SPDSettings.customTextColor(0xFFFFFFFF);
                hide();
            }
        };
        resetBtn.setRect(10, y, WIDTH - 20, buttonHeight);
        add(resetBtn);

        resize(WIDTH, HEIGHT);
    }
}