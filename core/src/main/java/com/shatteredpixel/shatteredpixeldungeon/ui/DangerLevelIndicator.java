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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * Phase 3 Tier 4 - System 3.9D: Danger Level Indicator
 * Visual warning indicator that changes color based on danger level (0-5)
 */
public class DangerLevelIndicator extends Component {

    private static final float WIDTH = 20;
    private static final float HEIGHT = 20;

    private ColorBlock bg;
    private int lastDangerLevel = -1;

    public DangerLevelIndicator() {
        super();

        bg = new ColorBlock(WIDTH, HEIGHT, 0xFF000000);
        add(bg);

        setSize(WIDTH, HEIGHT);
    }

    @Override
    protected void layout() {
        bg.x = x;
        bg.y = y;
    }

    @Override
    public void update() {
        super.update();

        // Only show if feature is enabled
        if (!CustomizerSettings.isDangerIndicatorsEnabled()) {
            visible = false;
            return;
        }

        visible = true;

        // Get danger level from hero
        if (Dungeon.hero == null || !Dungeon.hero.isAlive()) {
            visible = false;
            return;
        }

        int dangerLevel = Dungeon.hero.getDangerLevel();

        // Only update color if danger level changed
        if (dangerLevel != lastDangerLevel) {
            lastDangerLevel = dangerLevel;

            int color;

            switch(dangerLevel) {
                case 0:
                    color = 0xFF000000; // Black - safe
                    break;
                case 1:
                    color = 0xFF00FF00; // Green - caution
                    break;
                case 2:
                    color = 0xFFFFFF00; // Yellow - warning
                    break;
                case 3:
                    color = 0xFFFF8800; // Orange - danger
                    break;
                case 4:
                    color = 0xFFFF4400; // Red-orange - high danger
                    break;
                case 5:
                default:
                    color = 0xFFFF0000; // Red - critical
                    break;
            }

            bg.color(color);
        }
    }
}
