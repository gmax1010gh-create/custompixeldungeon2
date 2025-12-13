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
        // CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
        Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

        RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
        RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
        all.left = blk.left; all.right = blk.right;
        RectF scaled = all.scale(1f/PixelScene.defaultZoom);
        int availW = (int)(cam.width - scaled.left - scaled.right);
        int availH = (int)(cam.height - scaled.top - scaled.bottom);
        int w = (int)(availW * 0.8f);
        int h = (int)(availH * 0.8f);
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
