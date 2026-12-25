package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Camera;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

public class WndSupport extends Window {
    public WndSupport() {
        super();
        Camera cam = PixelScene.uiCamera != null ? PixelScene.uiCamera : Camera.main;

        RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left; all.right = blk.right;
        float zoom = PixelScene.defaultZoom > 0 ? PixelScene.defaultZoom : 1f;
        RectF scaled = all.scale(1f / zoom);
        int rawW = cam != null && cam.width > 0 ? cam.width : (int) (com.watabou.noosa.Game.width / zoom);
        int rawH = cam != null && cam.height > 0 ? cam.height : (int) (com.watabou.noosa.Game.height / zoom);
        int availW = Math.max(100, (int) (rawW - scaled.left - scaled.right));
        int availH = Math.max(120, (int) (rawH - scaled.top - scaled.bottom));
        int chromeHor = chrome != null ? chrome.marginHor() : 10;
        int chromeVer = chrome != null ? chrome.marginVer() : 10;
        int w = Math.min(Math.max(100, availW - chromeHor - 4), (int) (availW * 0.8f));
        int h = Math.min(Math.max(120, availH - chromeVer - 8), (int) (availH * 0.8f));
        resize(w, h);
        // Add content for support here
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnExit.setPos(w - btnExit.width() - 5, 5);
        add(btnExit);
    }
}
