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

package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;

public class Journal {
	
	public static final String JOURNAL_FILE            = "journal.dat";
	public static final String CUSTOM_JOURNAL_FILE     = "custom_journal.dat";
	public static final String RANDOMIZER_JOURNAL_FILE = "randomizer_journal.dat";
	public static final String MODDED_JOURNAL_FILE     = "modded_journal.dat";
	
	private static boolean loaded = false;
	private static String loadedFile = null;

	private static String getJournalFile() {
		if (Dungeon.isModdedRun() || SPDSettings.moddedMode()) {
			return MODDED_JOURNAL_FILE;
		} else if (Dungeon.isRandomizerRun() || SPDSettings.randomizerMode()) {
			return RANDOMIZER_JOURNAL_FILE;
		} else if (Dungeon.isCustomRun() || SPDSettings.customMode() || Customizations.isActiveCustomGameplay()) {
			return CUSTOM_JOURNAL_FILE;
		}
		return JOURNAL_FILE;
	}
	
	public static void loadGlobal(){
		String targetFile = getJournalFile();
		if (loaded && targetFile.equals(loadedFile)){
			return;
		}

		if (loaded) {
			Catalog.unload();
			Bestiary.unload();
			Document.unload();
		}
		
		Bundle bundle;
		try {
			bundle = FileUtils.bundleFromFile( targetFile );
			
		} catch (IOException e){
			bundle = new Bundle();
		}
		
		Catalog.restore( bundle );
		Bestiary.restore( bundle );
		Document.restore( bundle );
		
		loadedFile = targetFile;
		loaded = true;
		saveNeeded = false;
	}

	//clears all loaded data
	public static void unload(){
		Catalog.unload();
		Bestiary.unload();
		Document.unload();
		loaded = false;
		loadedFile = null;
		saveNeeded = false;
	}
	
	//package-private
	static boolean saveNeeded = false;

	public static void saveGlobal(){
		saveGlobal(false);
	}

	public static void saveGlobal(boolean force){
		if (!force && !saveNeeded){
			return;
		}
		
		Bundle bundle = new Bundle();
		
		Catalog.store(bundle);
		Bestiary.store(bundle);
		Document.store(bundle);
		
		try {
			String targetFile = loadedFile != null ? loadedFile : getJournalFile();
			FileUtils.bundleToFile( targetFile, bundle );
			saveNeeded = false;
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
		}
		
	}

}
