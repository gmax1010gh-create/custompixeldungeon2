/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.BitmapText;

public class CharHealthIndicator extends HealthBar {
	
	private static final int HEIGHT = 1;
	
	private Char target;
	private BitmapText numericLabel;
	private int lastHP = -1;
	private int lastHT = -1;
	
	public CharHealthIndicator( Char c ){
		target = c;
		GameScene.add(this);
	}
	
	@Override
	protected void createChildren() {
		super.createChildren();
		height = HEIGHT;

		numericLabel = new BitmapText(PixelScene.pixelFont);
		numericLabel.scale.set(0.45f);
		numericLabel.visible = false;
		add(numericLabel);
	}
	
	@Override
	public void update() {
		super.update();
		
		if (target != null && target.isAlive() && target.isActive() && target.sprite != null && target.sprite.visible) {
			CharSprite sprite = target.sprite;
			width = sprite.width()*(4/6f);
			x = sprite.x + sprite.width()/6f;
			y = sprite.y - 2;
			level( target );

			boolean damagedOrStatus = target.HP < target.HT || target.shielding() > 0 || target.incomingDOT() > 0;
			int mode = Customizations.isActiveCustomGameplay() ? CustomizerSettings.getEnemyHealthBarMode() : 0;
			boolean isObject = Char.hasProp(target, Char.Property.OBJECT);

			if (mode == 2 && !isObject) {
				// Always show bar for living non-object characters
				visible = true;
				if (numericLabel != null) numericLabel.visible = false;
			} else if (mode == 3 && !isObject) {
				// Always show bar + numeric HP/HT readout
				visible = true;
				if (numericLabel != null) {
					if (target.HP != lastHP || target.HT != lastHT) {
						lastHP = target.HP;
						lastHT = target.HT;
						numericLabel.text(target.HP + "/" + target.HT);
						numericLabel.measure();
					}
					numericLabel.x = x + (width - numericLabel.width()) / 2f;
					numericLabel.y = y - numericLabel.height() - 1;
					PixelScene.align(numericLabel);
					numericLabel.visible = true;
				}
			} else {
				// 0 = Vanilla, 1 = After Hit (show when damaged or affected by shield/DOT)
				visible = damagedOrStatus;
				if (numericLabel != null) numericLabel.visible = false;
			}
		} else {
			visible = false;
			if (numericLabel != null) numericLabel.visible = false;
		}
	}
	
	public void target( Char ch ) {
		if (ch != null && ch.isAlive() && ch.isActive()) {
			target = ch;
		} else {
			target = null;
		}
		lastHP = -1;
		lastHT = -1;
	}
	
	public Char target() {
		return target;
	}
}
