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

package com.shatteredpixel.shatteredpixeldungeon.customruns;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.RandomizationCoordinator;

/**
 * Deprecated thin delegating facade kept for backwards compatibility.
 * Use {@link RandomizationCoordinator} directly for all new code.
 */
@Deprecated
public class RandomizationApplier {

	public static void applyHeroRandomization(Hero hero, CustomRunConfig.RandomizationModifiers rand) {
		if (hero == null || rand == null) {
			return;
		}
		RandomizationCoordinator.get().onHeroCreated(hero);
	}

	public static void applyFloorRandomization(int depth, CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null) {
			return;
		}
		RandomizationCoordinator.get().onNewFloor(Dungeon.level, depth);
	}

	public static boolean isRandomizationActive() {
		return RandomizationCoordinator.get().isActive() || Dungeon.isRandomizerRun();
	}

	public static void lockRandomizationSettings() {
		// No-op: run config is snapshotted at run initialization.
	}

	public static void applyLevelRandomization(CustomRunConfig.RandomizationModifiers rand) {
		if (rand == null) {
			return;
		}
		RandomizationCoordinator.get().onNewFloor(Dungeon.level, Dungeon.depth);
	}

	public static boolean shouldRandomizeDropTable(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomDropTables;
	}

	public static boolean shouldRandomizeEnchants(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomEnchantsGlyphs;
	}

	public static boolean shouldShuffleConsumables(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.shuffleConsumableEffects;
	}

	public static boolean shouldCheckSurpriseEvents(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null && rand.randomSurpriseEvents > 0;
	}

	public static int getSurpriseEventFrequency(CustomRunConfig.RandomizationModifiers rand) {
		return rand != null ? rand.randomSurpriseEvents : 0;
	}

	public static float getHungerRateMultiplier(CustomRunConfig.RandomizationModifiers rand) {
		return MechanicalRandomizer.getHungerMultiplier(rand);
	}
}
