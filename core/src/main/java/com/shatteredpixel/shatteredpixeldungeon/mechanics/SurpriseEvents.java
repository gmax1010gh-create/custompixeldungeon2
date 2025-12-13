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

package com.shatteredpixel.shatteredpixeldungeon.mechanics;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * SurpriseEvents system for randomized gameplay events.
 * Triggered by customRunConfig.randomization.randomSurpriseEvents setting.
 *
 * Event frequency levels:
 * - 0 = None (disabled)
 * - 1 = Rare (10% chance per turn)
 * - 2 = Common (25% chance per turn)
 * - 3 = Constant (50% chance per turn)
 */
public class SurpriseEvents {

	// Event frequency chances per turn
	private static final float RARE_CHANCE = 0.10f; // 10%
	private static final float COMMON_CHANCE = 0.25f; // 25%
	private static final float CONSTANT_CHANCE = 0.50f; // 50%

	// Cooldown to prevent event spam (minimum turns between events)
	private static int eventCooldown = 0;
	private static final int MIN_COOLDOWN = 5; // At least 5 turns between events

	/**
	 * Check and potentially trigger a surprise event.
	 * Should be called each turn from Dungeon.observe() or similar.
	 */
	public static void checkForSurpriseEvent() {
		// Only run in custom runs with randomization enabled
		if (!Dungeon.isCustomRun() || Dungeon.customRunConfig == null
				|| Dungeon.customRunConfig.randomization == null) {
			return;
		}

		int eventLevel = Dungeon.customRunConfig.randomization.randomSurpriseEvents;

		// 0 = disabled
		if (eventLevel == 0) {
			return;
		}

		// Respect cooldown
		if (eventCooldown > 0) {
			eventCooldown--;
			return;
		}

		// Check for event based on frequency level
		float chance = 0f;
		switch (eventLevel) {
			case 1:
				chance = RARE_CHANCE;
				break;
			case 2:
				chance = COMMON_CHANCE;
				break;
			case 3:
				chance = CONSTANT_CHANCE;
				break;
			default:
				return; // Invalid level
		}

		if (Random.Float() < chance) {
			triggerRandomEvent();
			eventCooldown = MIN_COOLDOWN;
		}
	}

	/**
	 * Trigger a random surprise event from available event pool.
	 */
	private static void triggerRandomEvent() {
		if (Dungeon.hero == null || Dungeon.level == null) {
			return;
		}

		// Select random event type
		EventType eventType = Random.oneOf(EventType.values());

		// Execute the event
		executeEvent(eventType);
	}

	/**
	 * Execute a specific event type.
	 */
	private static void executeEvent(EventType event) {
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;

		switch (event) {
			case MINOR_TREMOR:
				// Small tremor causes brief vertigo
				GLog.w(Messages.get(SurpriseEvents.class, "tremor"));
				Buff.affect(hero, Vertigo.class, 3f);
				break;

			case TOXIC_FUMES:
				// Toxic gas appears around hero
				GLog.w(Messages.get(SurpriseEvents.class, "toxic_fumes"));
				GameScene.add(Blob.seed(hero.pos, 50, ToxicGas.class));
				break;

			case SPONTANEOUS_FIRE:
				// Fire breaks out nearby
				GLog.w(Messages.get(SurpriseEvents.class, "fire"));
				int firePos = hero.pos;
				for (int i : PathFinder.NEIGHBOURS8) {
					if (level.passable[hero.pos + i] && Random.Int(3) == 0) {
						GameScene.add(Blob.seed(hero.pos + i, 2, Fire.class));
					}
				}
				break;

			case RANDOM_TELEPORT:
				// Hero is teleported to a random location
				if (Dungeon.depth > 1) { // Don't teleport on floor 1
					int newPos = level.randomRespawnCell(hero);
					if (newPos != -1 && level.heroFOV[newPos]) {
						GLog.w(Messages.get(SurpriseEvents.class, "teleport"));
						hero.pos = newPos;
						Dungeon.observe();
					}
				}
				break;

			case ENEMY_AMBUSH:
				// Spawn a mob nearby if possible
				Mob mob = Dungeon.level.createMob();
				if (mob != null) {
					int mobPos = level.randomRespawnCell(mob);
					if (mobPos != -1) {
						GLog.w(Messages.get(SurpriseEvents.class, "ambush"));
						mob.pos = mobPos;
						GameScene.add(mob);
					}
				}
				break;

			case ITEM_RAIN:
				// Random item appears nearby
				Item item = Generator.random(Generator.Category.POTION);
				if (item != null) {
					GLog.p(Messages.get(SurpriseEvents.class, "item_rain"));
					int itemPos = hero.pos;
					// Try to find empty adjacent cell
					for (int i : PathFinder.NEIGHBOURS8) {
						if (level.passable[hero.pos + i] && level.heaps.get(hero.pos + i) == null) {
							itemPos = hero.pos + i;
							break;
						}
					}
					Dungeon.level.drop(item, itemPos).sprite.drop(hero.pos);
				}
				break;

			case FLOOR_COLLAPSE:
				// Nearby floor becomes chasm (non-lethal, just damages)
				GLog.w(Messages.get(SurpriseEvents.class, "collapse"));
				for (int i : PathFinder.NEIGHBOURS8) {
					int cell = hero.pos + i;
					if (level.map[cell] == Terrain.EMPTY || level.map[cell] == Terrain.GRASS) {
						if (Random.Int(3) == 0) {
							// Just damage hero a bit, don't actually create chasms
							// Use SurpriseEvents.class as the damage source (not null!)
							hero.damage(Random.NormalIntRange(1, 5), SurpriseEvents.class);
						}
					}
				}
				break;

			case LUCKY_FIND:
				// Hero finds gold nearby
				int gold = Random.NormalIntRange(10, 50 + Dungeon.depth * 5);
				GLog.p(Messages.get(SurpriseEvents.class, "lucky_find", gold));
				Dungeon.gold += gold;
				break;
		}
	}

	/**
	 * Event types that can be triggered.
	 */
	private enum EventType {
		MINOR_TREMOR, // Causes vertigo
		TOXIC_FUMES, // Toxic gas appears
		SPONTANEOUS_FIRE, // Fire breaks out
		RANDOM_TELEPORT, // Hero teleports
		ENEMY_AMBUSH, // Enemy spawns
		ITEM_RAIN, // Item appears
		FLOOR_COLLAPSE, // Minor floor damage
		LUCKY_FIND // Find gold
	}

	/**
	 * Reset event cooldown (called on level change).
	 */
	public static void resetCooldown() {
		eventCooldown = 0;
	}
}
