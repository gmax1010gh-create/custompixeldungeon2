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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.RegularPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.mods.EndlessModeHelper;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * Neutral, themeless dungeon floor used exclusively by Endless Mode.
 * Uses only existing core SPD stone/water/music assets so depths 1..infinity
 * render cleanly with zero missing textures, zero boss arenas, and zero regional quests.
 */
public class EndlessLevel extends RegularLevel {

	{
		// Neutral slate-stone palette
		color1 = 0x555b62;
		color2 = 0x7a828a;
	}

	private static final String[] ENDLESS_TRACK_LIST = new String[] {
			Assets.Music.THEME_1,
			Assets.Music.THEME_2
	};
	private static final float[] ENDLESS_TRACK_CHANCES = new float[] { 1f, 0.75f };

	@Override
	public void playLevelMusic() {
		Music.INSTANCE.playTracks(ENDLESS_TRACK_LIST, ENDLESS_TRACK_CHANCES, true);
	}

	@Override
	protected int standardRooms(boolean forceMax) {
		int base = EndlessModeHelper.getEndlessStandardRooms(Dungeon.depth);
		if (forceMax) {
			return Math.min(EndlessModeHelper.MAX_STANDARD_ROOMS, base + 2);
		}
		return base;
	}

	@Override
	protected int specialRooms(boolean forceMax) {
		int base = EndlessModeHelper.getEndlessSpecialRooms(Dungeon.depth);
		if (forceMax) {
			return Math.min(EndlessModeHelper.MAX_SPECIAL_ROOMS, base + 1);
		}
		return base;
	}

	@Override
	protected Painter painter() {
		return new NeutralStonePainter()
				.setWater(0.22f, 3)
				.setGrass(0.14f, 2)
				.setTraps(nTraps(), trapClasses(), trapChances());
	}

	@Override
	protected int nTraps() {
		return Random.NormalIntRange(2, EndlessModeHelper.getEndlessMaxTraps(Dungeon.depth));
	}

	@Override
	public int mobLimit() {
		if (SPDSettings.getBoolean(
				com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.DISABLE_ENEMIES, false)) {
			return 0;
		}
		int mobs = EndlessModeHelper.getEndlessMobLimit(Dungeon.depth);
		float spawnRate = SPDSettings.getFloat(
				com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.ENEMY_SPAWN_RATE, 1.0f);
		if (spawnRate <= 0f) return 0;
		if (Math.abs(spawnRate - 1.0f) > 0.01f) {
			mobs = Math.max(1, Math.round(mobs * spawnRate));
		}
		return Math.min(EndlessModeHelper.MAX_MOB_LIMIT, mobs);
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_PRISON;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_PRISON;
	}

	@Override
	protected Class<?>[] trapClasses() {
		if (Dungeon.depth >= 20) {
			return new Class<?>[] {
					WornDartTrap.class, PoisonDartTrap.class, BurningTrap.class, ChillingTrap.class,
					ShockingTrap.class, ToxicTrap.class, AlarmTrap.class, GrippingTrap.class,
					ConfusionTrap.class, FlockTrap.class, SummoningTrap.class, TeleportationTrap.class,
					GatewayTrap.class, ExplosiveTrap.class, DisintegrationTrap.class, PitfallTrap.class,
					GrimTrap.class
			};
		}
		return new Class<?>[] {
				WornDartTrap.class, PoisonDartTrap.class, BurningTrap.class, ChillingTrap.class,
				ShockingTrap.class, ToxicTrap.class, AlarmTrap.class, GrippingTrap.class,
				ConfusionTrap.class, FlockTrap.class, SummoningTrap.class, TeleportationTrap.class,
				GatewayTrap.class, ExplosiveTrap.class
		};
	}

	@Override
	protected float[] trapChances() {
		if (Dungeon.depth >= 20) {
			return new float[] {
					1, 3, 3, 3,
					3, 2, 2, 2,
					2, 1, 2, 2,
					1, 2, 2, 1,
					1
			};
		}
		return new float[] {
				3, 3, 3, 3,
				3, 2, 2, 2,
				2, 1, 2, 2,
				1, 2
		};
	}

	@Override
	public String tileName(int tile) {
		// Neutral base tile names (no Sewer/Prison/Caves/City/Halls regional flavor)
		return super.tileName(tile);
	}

	@Override
	public String tileDesc(int tile) {
		// Neutral base tile descriptions
		return super.tileDesc(tile);
	}

	/** Minimalist neutral stone painter without regional quest clutter or themed props. */
	private static class NeutralStonePainter extends RegularPainter {
		@Override
		protected void decorate(Level level, ArrayList<Room> rooms) {
			int w = level.width();
			int l = level.length();
			int[] map = level.map;

			for (int i = w + 1; i < l - w - 1; i++) {
				if (map[i] == Terrain.EMPTY && Random.Float() < 0.08f) {
					map[i] = Terrain.EMPTY_DECO;
				}
			}
		}
	}
}
