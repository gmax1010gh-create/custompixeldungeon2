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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class GamesInProgress {

	public static final int MAX_SLOTS = HeroClass.values().length;

	public static final int NORMAL_SLOT_START     = 1;
	public static final int NORMAL_SLOT_END       = MAX_SLOTS;
	public static final int CUSTOM_SLOT_START     = 101;
	public static final int CUSTOM_SLOT_END       = 105;
	public static final int RANDOMIZER_SLOT_START = 201;
	public static final int RANDOMIZER_SLOT_END   = 205;
	public static final int MODDED_SLOT_START     = 301;
	public static final int MODDED_SLOT_END       = 305;

	// null means we have loaded info and it is empty, no entry means unknown.
	private static HashMap<Integer, Info> slotStates = new HashMap<>();
	public static int curSlot;

	public static HeroClass selectedClass;
	public static boolean randomizedClass = false;

	private static final String GAME_FOLDER = "game%d";
	private static final String CUSTOM_GAME_FOLDER = "custom_game%d";
	private static final String RANDOMIZER_GAME_FOLDER = "randomizer_game%d";
	public static final String MODDED_GAME_FILE = "modded_game%d";
	private static final String GAME_FILE = "game.dat";
	private static final String DEPTH_FILE = "depth%d.dat";
	private static final String DEPTH_BRANCH_FILE = "depth%d-branch%d.dat";

	public static boolean isCustomSlot(int slot) {
		return slot >= CUSTOM_SLOT_START && slot <= CUSTOM_SLOT_END;
	}

	public static boolean isRandomizerSlot(int slot) {
		return slot >= RANDOMIZER_SLOT_START && slot <= RANDOMIZER_SLOT_END;
	}

	public static boolean isModdedSlot(int slot) {
		return slot >= MODDED_SLOT_START && slot <= MODDED_SLOT_END;
	}

	public static boolean isNormalSlot(int slot) {
		return slot >= NORMAL_SLOT_START && slot <= NORMAL_SLOT_END;
	}

	public static void clearCache() {
		slotStates.clear();
	}

	public static boolean gameExists(int slot) {
		return FileUtils.dirExists(gameFolder(slot))
				&& FileUtils.fileLength(gameFile(slot)) > 1;
	}

	/**
	 * Routes purely by slot range so saves can NEVER cross-contaminate across modes
	 * regardless of mutable global SPDSettings flags.
	 */
	public static String gameFolder(int slot) {
		if (isModdedSlot(slot)) {
			return Messages.format(MODDED_GAME_FILE, slot);
		} else if (isRandomizerSlot(slot)) {
			return Messages.format(RANDOMIZER_GAME_FOLDER, slot);
		} else if (isCustomSlot(slot)) {
			return Messages.format(CUSTOM_GAME_FOLDER, slot);
		} else {
			return Messages.format(GAME_FOLDER, slot);
		}
	}

	public static String gameFile(int slot) {
		return gameFolder(slot) + "/" + GAME_FILE;
	}

	public static String depthFile(int slot, int depth, int branch) {
		if (branch == 0) {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_FILE, depth);
		} else {
			return gameFolder(slot) + "/" + Messages.format(DEPTH_BRANCH_FILE, depth, branch);
		}
	}

	public static int[] activeModeSlotRange() {
		if (SPDSettings.moddedMode()) {
			return new int[] { MODDED_SLOT_START, MODDED_SLOT_END };
		} else if (SPDSettings.randomizerMode()) {
			return new int[] { RANDOMIZER_SLOT_START, RANDOMIZER_SLOT_END };
		} else if (SPDSettings.customMode()) {
			return new int[] { CUSTOM_SLOT_START, CUSTOM_SLOT_END };
		} else {
			return new int[] { NORMAL_SLOT_START, NORMAL_SLOT_END };
		}
	}

	public static int firstEmpty() {
		for (int i = NORMAL_SLOT_START; i <= NORMAL_SLOT_END; i++) {
			if (check(i) == null)
				return i;
		}
		return -1;
	}

	public static int firstEmptyInRange(int start, int end) {
		for (int i = start; i <= end; i++) {
			if (check(i) == null)
				return i;
		}
		return -1;
	}

	public static int firstEmptyForMode() {
		int[] range = activeModeSlotRange();
		return firstEmptyInRange(range[0], range[1]);
	}

	public static ArrayList<Info> checkAll() {
		return checkRange(NORMAL_SLOT_START, NORMAL_SLOT_END);
	}

	public static ArrayList<Info> checkAllForMode() {
		int[] range = activeModeSlotRange();
		return checkRange(range[0], range[1]);
	}

	public static ArrayList<Info> checkRange(int start, int end) {
		ArrayList<Info> result = new ArrayList<>();
		for (int i = start; i <= end; i++) {
			Info curr = check(i);
			if (curr != null)
				result.add(curr);
		}
		switch (SPDSettings.gamesInProgressSort()) {
			case "level":
			default:
				Collections.sort(result, levelComparator);
				break;
			case "last_played":
				Collections.sort(result, lastPlayedComparator);
				break;
		}

		return result;
	}

	public static Info check(int slot) {

		if (slotStates.containsKey(slot)) {

			return slotStates.get(slot);

		} else if (!gameExists(slot)) {

			slotStates.put(slot, null);
			return null;

		} else {

			Info info;
			try {

				Bundle bundle = FileUtils.bundleFromFile(gameFile(slot));

				if (bundle.getInt( "version" ) < ShatteredPixelDungeon.v3_1_1) {
					info = null;
				} else {

					info = new Info();
					info.slot = slot;
					Dungeon.preview(info, bundle);
				}

			} catch (IOException e) {
				info = null;
			} catch (Exception e) {
				ShatteredPixelDungeon.reportException(e);
				info = null;
			}

			slotStates.put(slot, info);
			return info;

		}
	}

	public static void set(int slot) {
		Info info = new Info();
		info.slot = slot;

		info.lastPlayed = Dungeon.lastPlayed;

		info.depth = Dungeon.depth;
		info.challenges = Dungeon.challenges;

		info.seed = Dungeon.seed;
		info.customSeed = Dungeon.customSeedText;
		info.daily = Dungeon.daily;
		info.dailyReplay = Dungeon.dailyReplay;

		info.level = Dungeon.hero.lvl;
		info.str = Dungeon.hero.STR;
		info.strBonus = Dungeon.hero.STR() - Dungeon.hero.STR;
		info.exp = Dungeon.hero.exp;
		info.hp = Dungeon.hero.HP;
		info.ht = Dungeon.hero.HT;
		info.shld = Dungeon.hero.shielding();
		info.heroClass = Dungeon.hero.heroClass;
		info.subClass = Dungeon.hero.subClass;
		info.armorTier = Dungeon.hero.tier();

		info.goldCollected = Statistics.goldCollected;
		info.maxDepth = Statistics.deepestFloor;

		info.activeMods.clear();
		if (isModdedSlot(slot) && Dungeon.activeModManifest != null) {
			info.activeMods.addAll(Dungeon.activeModManifest);
		}

		if (isRandomizerSlot(slot) && Dungeon.isRandomizerRun() && Dungeon.customRunConfig != null) {
			info.randomizerRun = true;
			info.randomizerChaos = Dungeon.customRunConfig.randomization.getChaosPercentage();
			info.randomizerActiveCount = Dungeon.customRunConfig.randomization.getActiveCount();
			info.randomizerSeed = Dungeon.seed;
			info.randomizerSummary = Dungeon.customRunConfig.randomization.getShortSummary();
		} else {
			info.randomizerRun = false;
			info.randomizerChaos = 0;
			info.randomizerActiveCount = 0;
			info.randomizerSeed = 0L;
			info.randomizerSummary = "";
		}

		slotStates.put(slot, info);
	}

	public static void setUnknown(int slot) {
		slotStates.remove(slot);
	}

	public static void delete(int slot) {
		slotStates.put(slot, null);
	}

	public static class Info {
		public int slot;

		public int depth;
		public int version;
		public int challenges;

		public long seed;
		public String customSeed;
		public boolean daily;
		public boolean dailyReplay;
		public long lastPlayed;

		public int level;
		public int str;
		public int strBonus;
		public int exp;
		public int hp;
		public int ht;
		public int shld;
		public HeroClass heroClass;
		public HeroSubClass subClass;
		public int armorTier;

		public int goldCollected;
		public int maxDepth;

		public ArrayList<String> activeMods = new ArrayList<>();

		public boolean randomizerRun;
		public int randomizerChaos;
		public int randomizerActiveCount;
		public long randomizerSeed;
		public String randomizerSummary = "";
	}

	public static final Comparator<GamesInProgress.Info> levelComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs) {
			if (rhs.level != lhs.level) {
				return (int) Math.signum(rhs.level - lhs.level);
			} else {
				return lastPlayedComparator.compare(lhs, rhs);
			}
		}
	};

	public static final Comparator<GamesInProgress.Info> lastPlayedComparator = new Comparator<GamesInProgress.Info>() {
		@Override
		public int compare(GamesInProgress.Info lhs, GamesInProgress.Info rhs) {
			return (int) Math.signum(rhs.lastPlayed - lhs.lastPlayed);
		}
	};
}
