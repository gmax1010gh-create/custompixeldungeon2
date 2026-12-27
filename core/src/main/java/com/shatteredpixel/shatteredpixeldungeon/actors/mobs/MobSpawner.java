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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

public class MobSpawner extends Actor {
	{
		actPriority = BUFF_PRIO; //as if it were a buff.
	}

	@Override
	protected boolean act() {

		if (SPDSettings.getBoolean(
				com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.DISABLE_ENEMIES, false)) {
			spend(Dungeon.level.respawnCooldown());
			return true;
		}

		if (Dungeon.level.mobCount() < Dungeon.level.mobLimit()) {

			//must spawn a mob in at least a 12 tile path away, no spawn during duelist challenge either
			if (Dungeon.hero.buff(Challenge.DuelParticipant.class) == null && Dungeon.level.spawnMob(12)){
				spend(Dungeon.level.respawnCooldown());
			} else {
				//try again in 1 turn
				spend(TICK);
			}

		} else {
			spend(Dungeon.level.respawnCooldown());
		}

		return true;
	}

	public void resetCooldown(){
		spend(-cooldown());
		spend(Dungeon.level.respawnCooldown());
	}

	public static ArrayList<Class<? extends Mob>> getMobRotation(int depth ){
		// Check if randomization is enabled for enemy types (fix split-brain: check both randomEnemySpawns and legacy randomEnemyTypes)
		boolean isRandRun = Dungeon.isRandomizerRun() && Dungeon.customRunConfig != null
				&& Dungeon.customRunConfig.randomization != null;
		boolean useRandomEnemies = isRandRun
				&& (Dungeon.customRunConfig.randomization.randomEnemySpawns
						|| Dungeon.customRunConfig.randomization.randomEnemyTypes);
		boolean useRandomChampions = isRandRun
				&& Dungeon.customRunConfig.randomization.randomChampionEnemies;

		ArrayList<Class<? extends Mob>> mobs;

		if (com.shatteredpixel.shatteredpixeldungeon.mods.EndlessModeHelper.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.mods.EndlessModeHelper.isNoFloorTheme()) {
			mobs = endlessMobRotation(depth);
			swapMobAlts(mobs, Math.min(0.25f, (1f / 50f + depth * 0.004f) * RatSkull.exoticChanceMultiplier()));
			Random.shuffle(mobs);
			return mobs;
		}

		if (useRandomEnemies) {
			com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.DungeonRandomizer dungeonRand =
					com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.RandomizationCoordinator.get().getDungeonRandomizer();
			mobs = new ArrayList<>();
			if (dungeonRand != null) {
				int poolSize = 8;
				for (int i = 0; i < poolSize; i++) {
					Class<? extends Mob> mobCls = dungeonRand.getRandomMobClass(depth, false);
					if (mobCls != null) {
						mobs.add(mobCls);
					}
				}
			}
			if (mobs.isEmpty()) {
				mobs = standardMobRotation(depth);
			}
		} else {
			// Use standard mob rotation
			mobs = standardMobRotation( depth );
		}

		// Apply rare mobs for standard pools; always allow boosted alt swaps when randomChampionEnemies is active
		if (!useRandomEnemies) {
			addRareMobs(depth, mobs);
		}
		if (useRandomChampions) {
			swapMobAlts(mobs, 0.30f);
		} else if (!useRandomEnemies) {
			swapMobAlts(mobs);
		}

		Random.shuffle(mobs);
		return mobs;
	}

	/**
	 * Progressive, themeless enemy rotation for Endless Mode.
	 * Smoothly introduces higher-tier enemies as depth climbs and mixes the full non-boss roster deep down.
	 */
	public static ArrayList<Class<? extends Mob>> endlessMobRotation(int depth) {
		int d = Math.max(1, depth);
		ArrayList<Class<? extends Mob>> pool = new ArrayList<>();
		if (d <= 3) {
			pool.addAll(Arrays.asList(
					Rat.class, Snake.class, Gnoll.class, Crab.class, Slime.class, Swarm.class));
		} else if (d <= 7) {
			pool.addAll(Arrays.asList(
					Gnoll.class, Crab.class, Slime.class, Swarm.class,
					Skeleton.class, Thief.class, DM100.class, Guard.class));
		} else if (d <= 12) {
			pool.addAll(Arrays.asList(
					Skeleton.class, Thief.class, DM100.class, Guard.class, Necromancer.class,
					Bat.class, Brute.class, Shaman.random(), Spinner.class));
		} else if (d <= 18) {
			pool.addAll(Arrays.asList(
					Guard.class, Necromancer.class, Bat.class, Brute.class, Shaman.random(),
					Spinner.class, DM200.class, Ghoul.class, Elemental.random(), Warlock.class, Monk.class));
		} else {
			pool.addAll(Arrays.asList(
					Bat.class, Brute.class, Shaman.random(), Spinner.class, DM200.class,
					Ghoul.class, Elemental.random(), Warlock.class, Monk.class, Golem.class,
					Succubus.class, Eye.class, Scorpio.class));
			// Keep early/mid variety mixed in at extreme depths (scaled by EndlessModeHelper!)
			if (d >= 25) {
				pool.add(Skeleton.class);
				pool.add(Guard.class);
				pool.add(Necromancer.class);
				pool.add(Acidic.class);
				pool.add(Senior.class);
			}
		}
		return pool;
	}

	//returns a rotation of standard mobs, unshuffled.
	private static ArrayList<Class<? extends Mob>> standardMobRotation( int depth ){
		if (depth > 26) {
			return new ArrayList<>(Arrays.asList(
					Succubus.class,
					Eye.class, Eye.class,
					Scorpio.class, Scorpio.class, Scorpio.class));
		}
		switch(depth){

			// Sewers
			case 1: default:
				//3x rat, 1x snake
				return new ArrayList<>(Arrays.asList(
						Rat.class, Rat.class, Rat.class,
						Snake.class));
			case 2:
				//2x rat, 1x snake, 2x gnoll
				return new ArrayList<>(Arrays.asList(Rat.class, Rat.class,
						Snake.class,
						Gnoll.class, Gnoll.class));
			case 3:
				//1x rat, 1x snake, 3x gnoll, 1x swarm, 1x crab
				return new ArrayList<>(Arrays.asList(Rat.class,
						Snake.class,
						Gnoll.class, Gnoll.class, Gnoll.class,
						Swarm.class,
						Crab.class));
			case 4: case 5:
				//1x gnoll, 1x swarm, 2x crab, 2x slime
				return new ArrayList<>(Arrays.asList(Gnoll.class,
						Swarm.class,
						Crab.class, Crab.class,
						Slime.class, Slime.class));

			// Prison
			case 6:
				//3x skeleton, 1x thief, 1x swarm
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class, Skeleton.class,
						Thief.class,
						Swarm.class));
			case 7:
				//3x skeleton, 1x thief, 1x DM-100, 1x guard
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class, Skeleton.class,
						Thief.class,
						DM100.class,
						Guard.class));
			case 8:
				//2x skeleton, 1x thief, 2x DM-100, 2x guard, 1x necromancer
				return new ArrayList<>(Arrays.asList(Skeleton.class, Skeleton.class,
						Thief.class,
						DM100.class, DM100.class,
						Guard.class, Guard.class,
						Necromancer.class));
			case 9: case 10:
				//1x skeleton, 1x thief, 2x DM-100, 2x guard, 2x necromancer
				return new ArrayList<>(Arrays.asList(Skeleton.class,
						Thief.class,
						DM100.class, DM100.class,
						Guard.class, Guard.class,
						Necromancer.class, Necromancer.class));

			// Caves
			case 11:
				//3x bat, 1x brute, 1x shaman
				return new ArrayList<>(Arrays.asList(
						Bat.class, Bat.class, Bat.class,
						Brute.class,
						Shaman.random()));
			case 12:
				//2x bat, 2x brute, 1x shaman, 1x spinner
				return new ArrayList<>(Arrays.asList(
						Bat.class, Bat.class,
						Brute.class, Brute.class,
						Shaman.random(),
						Spinner.class));
			case 13:
				//1x bat, 2x brute, 2x shaman, 2x spinner, 1x DM-200
				return new ArrayList<>(Arrays.asList(
						Bat.class,
						Brute.class, Brute.class,
						Shaman.random(), Shaman.random(),
						Spinner.class, Spinner.class,
						DM200.class));
			case 14: case 15:
				//1x bat, 1x brute, 2x shaman, 2x spinner, 2x DM-300
				return new ArrayList<>(Arrays.asList(
						Bat.class,
						Brute.class,
						Shaman.random(), Shaman.random(),
						Spinner.class, Spinner.class,
						DM200.class, DM200.class));

			// City
			case 16:
				//3x ghoul, 1x elemental, 1x warlock
				return new ArrayList<>(Arrays.asList(
						Ghoul.class, Ghoul.class, Ghoul.class,
						Elemental.random(),
						Warlock.class));
			case 17:
				//1x ghoul, 2x elemental, 1x warlock, 1x monk
				return new ArrayList<>(Arrays.asList(
						Ghoul.class,
						Elemental.random(), Elemental.random(),
						Warlock.class,
						Monk.class));
			case 18:
				//1x ghoul, 1x elemental, 2x warlock, 2x monk, 1x golem
				return new ArrayList<>(Arrays.asList(
						Ghoul.class,
						Elemental.random(),
						Warlock.class, Warlock.class,
						Monk.class, Monk.class,
						Golem.class));
			case 19: case 20:
				//1x elemental, 2x warlock, 2x monk, 3x golem
				return new ArrayList<>(Arrays.asList(
						Elemental.random(),
						Warlock.class, Warlock.class,
						Monk.class, Monk.class,
						Golem.class, Golem.class, Golem.class));

			// Halls
			case 21:
				//2x succubus, 1x evil eye
				return new ArrayList<>(Arrays.asList(
						Succubus.class, Succubus.class,
						Eye.class));
			case 22:
				//1x succubus, 1x evil eye
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class));
			case 23:
				//1x succubus, 2x evil eye, 1x scorpio
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class, Eye.class,
						Scorpio.class));
			case 24: case 25: case 26:
				//1x succubus, 2x evil eye, 3x scorpio
				return new ArrayList<>(Arrays.asList(
						Succubus.class,
						Eye.class, Eye.class,
						Scorpio.class, Scorpio.class, Scorpio.class));
		}

	}

	//has a chance to add a rarely spawned mobs to the rotation
	public static void addRareMobs( int depth, ArrayList<Class<?extends Mob>> rotation ){

		switch (depth){

			// Sewers
			default:
				return;
			case 4:
				if (Random.Float() < 0.025f) rotation.add(Thief.class);
				return;

			// Prison
			case 9:
				if (Random.Float() < 0.025f) rotation.add(Bat.class);
				return;

			// Caves
			case 14:
				if (Random.Float() < 0.025f) rotation.add(Ghoul.class);
				return;

			// City
			case 19:
				if (Random.Float() < 0.025f) rotation.add(Succubus.class);
				return;
		}
	}

	//switches out regular mobs for their alt versions when appropriate
	private static void swapMobAlts(ArrayList<Class<?extends Mob>> rotation) {
		float altChance = 1 / 50f * RatSkull.exoticChanceMultiplier();
		swapMobAlts(rotation, altChance);
	}

	private static void swapMobAlts(ArrayList<Class<?extends Mob>> rotation, float altChance) {
		for (int i = 0; i < rotation.size(); i++) {
			if (Random.Float() < altChance) {
				Class<? extends Mob> cl = rotation.get(i);
				Class<? extends Mob> alt = RARE_ALTS.get(cl);
				if (alt != null) {
					rotation.set(i, alt);
				}
			}
		}
	}

	public static final HashMap<Class<?extends Mob>, Class<?extends Mob>> RARE_ALTS = new HashMap<>();
	static {
		RARE_ALTS.put(Rat.class,            Albino.class);
		RARE_ALTS.put(Gnoll.class,          GnollExile.class);
		RARE_ALTS.put(Crab.class,           HermitCrab.class);
		RARE_ALTS.put(Slime.class,          CausticSlime.class);

		RARE_ALTS.put(Thief.class,          Bandit.class);
		RARE_ALTS.put(Necromancer.class,    SpectralNecromancer.class);

		RARE_ALTS.put(Brute.class,          ArmoredBrute.class);
		RARE_ALTS.put(DM200.class,          DM201.class);

		RARE_ALTS.put(Monk.class,           Senior.class);
		//swapping to chaos elemental actually happens in Elemental.random
		RARE_ALTS.put(Elemental.class,      Elemental.ChaosElemental.class);

		RARE_ALTS.put(Scorpio.class,        Acidic.class);
	}
}
