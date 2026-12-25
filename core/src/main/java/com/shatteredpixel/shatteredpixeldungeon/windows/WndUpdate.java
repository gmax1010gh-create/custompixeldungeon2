/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.AvailableUpdateData;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

public class WndUpdate extends Window {

    private static final int MARGIN = 4;
    private static final int BTN_HEIGHT = 18;

    private static String safeMsg(WndUpdate self, String key, String fallback, Object... args) {
        String text = Messages.get(self, key, args);
        if (text == null || text.isEmpty() || text.contains("NO TEXT FOUND")) {
            return args.length > 0 ? String.format(fallback, args) : fallback;
        }
        return text;
    }

    public WndUpdate(AvailableUpdateData update) {
        super();

        float zoom = PixelScene.defaultZoom > 0 ? PixelScene.defaultZoom : 1f;
        int availW = PixelScene.uiCamera != null && PixelScene.uiCamera.width > 0
                ? PixelScene.uiCamera.width
                : (int) (com.watabou.noosa.Game.width / zoom);
        int availH = PixelScene.uiCamera != null && PixelScene.uiCamera.height > 0
                ? PixelScene.uiCamera.height
                : (int) (com.watabou.noosa.Game.height / zoom);
        int chromeHor = chrome != null ? chrome.marginHor() : 10;
        int chromeVer = chrome != null ? chrome.marginVer() : 10;
        int maxW = Math.min(200, Math.max(100, availW - chromeHor - 8));
        int maxH = Math.max(120, availH - chromeVer - 16);
        int w = maxW;

        // Title with icon
        Image icon = Icons.get(Icons.NEWS);
        icon.hardlight(0x44FF66);
        add(icon);
        icon.x = MARGIN;
        icon.y = MARGIN;

        RenderedTextBlock title = PixelScene.renderTextBlock(
                safeMsg(this, "title", "Update Available!"), 9);
        title.hardlight(Window.TITLE_COLOR);
        title.maxWidth((int) (w - icon.width() - MARGIN * 3));
        add(title);
        title.setPos(icon.x + icon.width() + MARGIN, MARGIN);
        PixelScene.align(title);

        float pos = Math.max(icon.y + icon.height(), title.bottom()) + MARGIN * 1.5f;

        String verName = update != null && update.versionName != null ? update.versionName : "";
        String versionText = safeMsg(this, "new_version", "Version %s is available!", verName);
        RenderedTextBlock versionInfo = PixelScene.renderTextBlock(versionText, 7);
        versionInfo.hardlight(0x66FF88);
        versionInfo.maxWidth(w - MARGIN * 2);
        add(versionInfo);
        versionInfo.setPos(MARGIN, pos);
        PixelScene.align(versionInfo);
        pos = versionInfo.bottom() + 2;

        String currentText = safeMsg(this, "current", "Current version: %s", com.watabou.noosa.Game.version);
        RenderedTextBlock currentInfo = PixelScene.renderTextBlock(currentText, 6);
        currentInfo.hardlight(0xAAAAAA);
        currentInfo.maxWidth(w - MARGIN * 2);
        add(currentInfo);
        currentInfo.setPos(MARGIN, pos);
        PixelScene.align(currentInfo);
        pos = currentInfo.bottom() + MARGIN;

        float footerH = BTN_HEIGHT * 2 + MARGIN * 3;
        if (update != null && update.description != null && !update.description.isEmpty()) {
            RenderedTextBlock desc = PixelScene.renderTextBlock(update.description, 6);
            desc.maxWidth(w - MARGIN * 2 - 6);
            float availDescH = Math.max(36f, maxH - pos - footerH);
            if (desc.height() + 4 <= availDescH) {
                desc.maxWidth(w - MARGIN * 2);
                add(desc);
                desc.setPos(MARGIN, pos);
                PixelScene.align(desc);
                pos = desc.bottom() + MARGIN;
            } else {
                Component content = new Component();
                desc.setPos(2, 2);
                PixelScene.align(desc);
                content.add(desc);
                content.setSize(w - MARGIN * 2 - 4, desc.bottom() + 4);
                ScrollPane sp = new ScrollPane(content);
                add(sp);
                sp.setRect(MARGIN, pos, w - MARGIN * 2, availDescH);
                pos = sp.bottom() + MARGIN;
            }
        }

        // Download button
        RedButton btnDownload = new RedButton(safeMsg(this, "download", "Download Update")) {
            @Override
            protected void onClick() {
                Updates.launchUpdate(update);
                hide();
            }
        };
        btnDownload.setRect(MARGIN, pos, w - MARGIN * 2, BTN_HEIGHT);
        add(btnDownload);
        pos = btnDownload.bottom() + MARGIN;

        // Later button
        RedButton btnLater = new RedButton(safeMsg(this, "later", "Later")) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnLater.setRect(MARGIN, pos, w - MARGIN * 2, BTN_HEIGHT);
        add(btnLater);
        pos = btnLater.bottom() + MARGIN;

        resize(w, (int) Math.min(maxH, Math.ceil(pos)));
    }
}
