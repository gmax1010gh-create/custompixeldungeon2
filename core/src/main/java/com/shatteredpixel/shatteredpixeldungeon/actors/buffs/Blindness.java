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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class Blindness extends FlavourBuff {

	public static final float DURATION = 10f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	@Override
	public void detach() {
		// In Permablind challenge, Blindness cannot be cured while hero is alive
		if (target == Dungeon.hero && target != null && target.isAlive()
				&& com.shatteredpixel.shatteredpixeldungeon.SPDSettings.getBoolean(
						com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.MECH_PERMABLIND, false)) {
			postpone(Float.POSITIVE_INFINITY);
			return;
		}
		super.detach();
		Dungeon.observe();
	}
	
	@Override
	public int icon() {
		return BuffIndicator.BLINDNESS;
	}

	@Override
	public float iconFadePercent() {
		float cd = visualcooldown();
		if (Float.isInfinite(cd) || cd > DURATION * 100f) {
			return 0f;
		}
		return Math.max(0, (DURATION - cd) / DURATION);
	}

}
