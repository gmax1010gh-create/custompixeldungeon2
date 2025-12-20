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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.AvailableUpdateData;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Image;

public class WndUpdate extends Window {

    private static final int WIDTH = 120;
    private static final int MARGIN = 2;
    private static final int BTN_HEIGHT = 18;

    public WndUpdate(AvailableUpdateData update) {
        super();

        resize(WIDTH, 100);

        // Title with icon
        Image icon = Icons.get(Icons.NEWS);
        icon.hardlight(0x00FF00); // Green tint
        add(icon);
        icon.x = MARGIN;
        icon.y = MARGIN;

        RenderedTextBlock title = PixelScene.renderTextBlock(
                Messages.get(this, "title"), 9);
        title.hardlight(Window.TITLE_COLOR);
        title.maxWidth((int) (WIDTH - icon.width() - MARGIN * 3));
        add(title);
        title.setPos(icon.x + icon.width() + MARGIN, MARGIN);

        float pos = Math.max(icon.y + icon.height(), title.bottom()) + MARGIN * 2;

        // New version info
        String versionText = Messages.get(this, "new_version", update.versionName);
        RenderedTextBlock versionInfo = PixelScene.renderTextBlock(versionText, 6);
        versionInfo.maxWidth(WIDTH - MARGIN * 2);
        add(versionInfo);
        versionInfo.setPos(MARGIN, pos);
        pos = versionInfo.bottom() + MARGIN;

        // Current version
        String currentText = Messages.get(this, "current", com.watabou.noosa.Game.version);
        RenderedTextBlock currentInfo = PixelScene.renderTextBlock(currentText, 6);
        currentInfo.hardlight(0xAAAAAA);
        currentInfo.maxWidth(WIDTH - MARGIN * 2);
        add(currentInfo);
        currentInfo.setPos(MARGIN, pos);
        pos = currentInfo.bottom() + MARGIN;

        // Description (if available)
        if (update.description != null && !update.description.isEmpty()) {
            RenderedTextBlock desc = PixelScene.renderTextBlock(update.description, 6);
            desc.maxWidth(WIDTH - MARGIN * 2);
            add(desc);
            desc.setPos(MARGIN, pos);
            pos = desc.bottom() + MARGIN;
        }

        pos += MARGIN;

        // Download button
        RedButton btnDownload = new RedButton(Messages.get(this, "download")) {
            @Override
            protected void onClick() {
                Updates.launchUpdate(update);
                hide();
            }
        };
        btnDownload.setRect(MARGIN, pos, WIDTH - MARGIN * 2, BTN_HEIGHT);
        add(btnDownload);
        pos = btnDownload.bottom() + MARGIN;

        // Later button
        RedButton btnLater = new RedButton(Messages.get(this, "later")) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        btnLater.setRect(MARGIN, pos, WIDTH - MARGIN * 2, BTN_HEIGHT);
        add(btnLater);
        pos = btnLater.bottom() + MARGIN;

        resize(WIDTH, (int) pos);
    }
}
