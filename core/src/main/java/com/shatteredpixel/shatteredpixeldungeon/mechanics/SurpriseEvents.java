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
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/**
 * Single consolidated turn-based SurpriseEvents system for Randomizer runs.
 *
 * Frequency levels:
 * - 0 = Off
 * - 1 = Rare     (3% chance/turn, 20-turn cooldown)
 * - 2 = Moderate (6% chance/turn, 14-turn cooldown)
 * - 3 = Frequent (10% chance/turn, 10-turn cooldown)
 * - 4 = Constant (16% chance/turn, 6-turn cooldown)
 */
public class SurpriseEvents {

	private static final String BUNDLE_COOLDOWN = "surprise_event_cooldown";

	private static final float[] CHANCES = { 0f, 0.03f, 0.06f, 0.10f, 0.16f };
	private static final int[] COOLDOWNS = { 0, 20, 14, 10, 6 };

	private static int eventCooldown = 0;

	/** Turn-based surprise event check, safe to call from Hero.spend(). */
	public static void checkOnTurn(Hero hero, int frequency) {
		if (hero == null || Dungeon.level == null || Dungeon.depth <= 0) {
			return;
		}
		if (!Dungeon.isRandomizerRun()) {
			return;
		}
		if (frequency <= 0) {
			return;
		}
		int idx = Math.min(frequency, CHANCES.length - 1);

		if (eventCooldown > 0) {
			eventCooldown--;
			return;
		}

		if (Random.Float() < CHANCES[idx]) {
			triggerRandomEvent(hero);
			eventCooldown = COOLDOWNS[idx];
			if (Dungeon.customRunStats != null) {
				Dungeon.customRunStats.surpriseEventsSurvived++;
				try {
					com.shatteredpixel.shatteredpixeldungeon.customruns.AchievementUnlock
							.checkAndUnlockLive(Dungeon.customRunStats, Dungeon.customRunConfig);
				} catch (Throwable ignored) {}
			}
		}
	}

	/** Legacy wrapper delegating to {@link #checkOnTurn(Hero, int)}. */
	public static void checkForSurpriseEvent() {
		if (!Dungeon.isRandomizerRun() || Dungeon.customRunConfig == null
				|| Dungeon.customRunConfig.randomization == null) {
			return;
		}
		checkOnTurn(Dungeon.hero, Dungeon.customRunConfig.randomization.randomSurpriseEvents);
	}

	private static void triggerRandomEvent(Hero hero) {
		if (hero == null || Dungeon.level == null) {
			return;
		}
		EventType eventType = Random.oneOf(EventType.values());
		executeEvent(hero, eventType);
	}

	private static void executeEvent(Hero hero, EventType event) {
		Level level = Dungeon.level;

		switch (event) {
			case MINOR_TREMOR:
				GLog.w(Messages.get(SurpriseEvents.class, "tremor"));
				Buff.affect(hero, Vertigo.class, 3f);
				break;

			case TOXIC_FUMES:
				GLog.w(Messages.get(SurpriseEvents.class, "toxic_fumes"));
				GameScene.add(Blob.seed(hero.pos, 40, ToxicGas.class));
				break;

			case SPONTANEOUS_FIRE:
				GLog.w(Messages.get(SurpriseEvents.class, "fire"));
				for (int i : PathFinder.NEIGHBOURS8) {
					int cell = hero.pos + i;
					if (cell >= 0 && cell < level.length() && level.passable[cell] && Random.Int(3) == 0) {
						GameScene.add(Blob.seed(cell, 2, Fire.class));
					}
				}
				break;

			case RANDOM_TELEPORT:
				if (Dungeon.depth > 1) {
					int newPos = level.randomRespawnCell(hero);
					if (newPos != -1 && newPos != hero.pos && level.passable[newPos]) {
						GLog.w(Messages.get(SurpriseEvents.class, "teleport"));
						ScrollOfTeleportation.appear(hero, newPos);
						level.occupyCell(hero);
						Dungeon.observe();
						GameScene.updateFog();
					}
				}
				break;

			case ENEMY_AMBUSH: {
				Mob mob = level.createMob();
				if (mob != null) {
					int mobPos = level.randomRespawnCell(mob);
					if (mobPos != -1) {
						GLog.w(Messages.get(SurpriseEvents.class, "ambush"));
						mob.pos = mobPos;
						GameScene.add(mob);
						mob.state = mob.HUNTING;
					}
				}
				break;
			}

			case ITEM_RAIN: {
				Item item = Generator.random(Generator.Category.POTION);
				if (item != null) {
					GLog.p(Messages.get(SurpriseEvents.class, "item_rain"));
					int itemPos = hero.pos;
					for (int i : PathFinder.NEIGHBOURS8) {
						int cell = hero.pos + i;
						if (cell >= 0 && cell < level.length()
								&& level.passable[cell] && level.heaps.get(cell) == null) {
							itemPos = cell;
							break;
						}
					}
					level.drop(item, itemPos).sprite.drop(hero.pos);
				}
				break;
			}

			case FLOOR_COLLAPSE: {
				// Fair single rockfall damage scaled to depth (never 40 damage burst!)
				GLog.w(Messages.get(SurpriseEvents.class, "collapse"));
				int minDmg = 1 + (Dungeon.depth / 4);
				int maxDmg = 3 + (Dungeon.depth / 2);
				int dmg = Math.min(Math.max(1, hero.HT / 4), Random.NormalIntRange(minDmg, maxDmg));
				hero.damage(dmg, SurpriseEvents.class);
				break;
			}

			case LUCKY_FIND: {
				int gold = Random.NormalIntRange(15, 45 + Dungeon.depth * 5);
				GLog.p(Messages.get(SurpriseEvents.class, "lucky_find", gold));
				Dungeon.gold += gold;
				Statistics.goldCollected += gold;
				if (Dungeon.customRunStats != null) {
					Dungeon.customRunStats.onGoldCollected(gold);
				}
				break;
			}
		}
	}

	private enum EventType {
		MINOR_TREMOR,
		TOXIC_FUMES,
		SPONTANEOUS_FIRE,
		RANDOM_TELEPORT,
		ENEMY_AMBUSH,
		ITEM_RAIN,
		FLOOR_COLLAPSE,
		LUCKY_FIND
	}

	public static void reset() {
		eventCooldown = 0;
	}

	public static void resetCooldown() {
		reset();
	}

	public static int getCooldown() {
		return eventCooldown;
	}

	public static void storeInBundle(Bundle bundle) {
		if (bundle != null) {
			bundle.put(BUNDLE_COOLDOWN, eventCooldown);
		}
	}

	public static void restoreFromBundle(Bundle bundle) {
		if (bundle != null && bundle.contains(BUNDLE_COOLDOWN)) {
			eventCooldown = Math.max(0, bundle.getInt(BUNDLE_COOLDOWN));
		} else {
			eventCooldown = 0;
		}
	}
}
