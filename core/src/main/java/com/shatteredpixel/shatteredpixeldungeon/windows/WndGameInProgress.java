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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CustomizerScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Game;

import java.util.Locale;

public class WndGameInProgress extends Window {
	
	private static final int WIDTH    = 120;
	
	private int GAP	  = 6;
	
	private float pos;
	
	public WndGameInProgress(final int slot){
		
		final GamesInProgress.Info info = GamesInProgress.check(slot);
		
		String className = null;
		if (info.subClass != HeroSubClass.NONE){
			className = info.subClass.title();
		} else {
			className = info.heroClass.title();
		}
		
		IconTitle title = new IconTitle();
		title.icon( HeroSprite.avatar(info.heroClass, info.armorTier) );
		title.label((Messages.get(this, "title", info.level, className)).toUpperCase(Locale.ENGLISH));
		title.color(Window.TITLE_COLOR);
		title.setSize(WIDTH, title.height());
		title.setPos(0, 0);
		add(title);
		
		if (info.challenges > 0) GAP -= 2;
		
		pos = title.bottom() + GAP;
		
		if (info.challenges > 0) {
			RedButton btnChallenges = new RedButton( Messages.get(this, "challenges") ) {
				@Override
				protected void onClick() {
					WndCustomizationBase.showModal( new WndChallenges( info.challenges, false ) );
				}
			};
			btnChallenges.icon(Icons.get(Icons.CHALLENGE_COLOR));
			float btnW = btnChallenges.reqWidth() + 2;
			int btnHeight = AccessibilityConstants.getButtonHeight();
			btnChallenges.setRect( (WIDTH - btnW)/2, pos, btnW , btnHeight );
			add( btnChallenges );
			
			pos = btnChallenges.bottom() + GAP;
		}
		
		pos += GAP;

		int strBonus = info.strBonus;
		if (strBonus > 0)           statSlot( Messages.get(this, "str"), info.str + " + " + strBonus );
		else if (strBonus < 0)      statSlot( Messages.get(this, "str"), info.str + " - " + -strBonus );
		else                        statSlot( Messages.get(this, "str"), info.str );
		if (info.shld > 0)  statSlot( Messages.get(this, "health"), info.hp + "+" + info.shld + "/" + info.ht );
		else                statSlot( Messages.get(this, "health"), (info.hp) + "/" + info.ht );
		statSlot( Messages.get(this, "exp"), info.exp + "/" + Hero.maxExp(info.level) );
		
		pos += GAP;
		statSlot( Messages.get(this, "gold"), info.goldCollected );
		statSlot( Messages.get(this, "depth"), info.maxDepth );
		if (info.daily) {
			if (info.dailyReplay) {
				statSlot(Messages.get(this, "replay_for"), "_" + info.customSeed + "_");
			} else {
				statSlot(Messages.get(this, "daily_for"), "_" + info.customSeed + "_");
			}
		} else if (!info.customSeed.isEmpty()){
			statSlot( Messages.get(this, "custom_seed"), "_" + info.customSeed + "_" );
		} else {
			long displaySeed = (GamesInProgress.isRandomizerSlot(slot) && info.randomizerSeed != 0)
					? info.randomizerSeed : info.seed;
			String seedStr;
			try {
				seedStr = (displaySeed >= 0 && displaySeed < DungeonSeed.TOTAL_SEEDS)
						? DungeonSeed.convertToCode(displaySeed) : Long.toString(displaySeed);
			} catch (Exception e) {
				seedStr = Long.toString(displaySeed);
			}
			statSlot( Messages.get(this, "dungeon_seed"), seedStr );
		}
		
		pos += GAP;

		if (GamesInProgress.isRandomizerSlot(slot) || info.randomizerRun) {
			String chaosStr = info.randomizerChaos + "%"
					+ (info.randomizerActiveCount > 0 ? (" (" + info.randomizerActiveCount + " active)") : "");
			statSlot("Chaos", chaosStr);
			if (info.randomizerSummary != null && !info.randomizerSummary.trim().isEmpty()) {
				RenderedTextBlock rndSummary = PixelScene.renderTextBlock(info.randomizerSummary, 6);
				rndSummary.maxWidth(WIDTH);
				rndSummary.hardlight(0xFFCC99FF);
				rndSummary.setPos(0, pos);
				PixelScene.align(rndSummary);
				add(rndSummary);
				pos = rndSummary.bottom() + GAP;
			}
		}

		final java.util.ArrayList<String> modWarnings = new java.util.ArrayList<>();
		if (GamesInProgress.isModdedSlot(slot)) {
			int modCount = info.activeMods != null ? info.activeMods.size() : 0;
			statSlot("Active Mods", modCount == 0 ? "None" : Integer.toString(modCount));
			if (modCount > 0) {
				StringBuilder modSummary = new StringBuilder();
				com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry reg =
						com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry.getInstance();
				for (String entry : info.activeMods) {
					int sep = entry.indexOf('@');
					String id = sep >= 0 ? entry.substring(0, sep) : entry;
					String savedVer = sep >= 0 ? entry.substring(sep + 1) : "";
					com.shatteredpixel.shatteredpixeldungeon.mods.Mod installed = reg.getModById(id);
					String status = "";
					if (installed == null) {
						status = " [MISSING]";
						modWarnings.add(entry + " is not installed");
					} else if (!installed.enabled) {
						status = " [DISABLED]";
						modWarnings.add(installed.name + " is disabled");
					} else if (!savedVer.isEmpty() && !savedVer.equals(installed.version)) {
						status = " [v" + savedVer + " -> v" + installed.version + "]";
						modWarnings.add(installed.name + " version changed (" + savedVer + " -> " + installed.version + ")");
					}
					if (modSummary.length() > 0) modSummary.append("\n");
					modSummary.append("- ").append(installed != null ? installed.name : id);
					if (!savedVer.isEmpty()) modSummary.append(" v").append(savedVer);
					modSummary.append(status);
				}
				RenderedTextBlock modList = PixelScene.renderTextBlock(modSummary.toString(), 6);
				modList.maxWidth(WIDTH);
				modList.hardlight(modWarnings.isEmpty() ? 0x99EEFF : 0xFFFF8844);
				modList.setPos(0, pos);
				PixelScene.align(modList);
				add(modList);
				pos = modList.bottom() + GAP;
			}
		}

		RedButton cont = new RedButton(Messages.get(this, "continue")){
			@Override
			protected void onClick() {
				super.onClick();

				if (GamesInProgress.isModdedSlot(slot) && !modWarnings.isEmpty()) {
					StringBuilder warnBody = new StringBuilder("Mod mismatch detected for this save:\n");
					for (String w : modWarnings) {
						warnBody.append("\n- ").append(w);
					}
					warnBody.append("\n\nResuming without matching mods may alter gameplay.");
					WndCustomizationBase.showModal(new WndOptions(
							Icons.get(Icons.WARNING),
							"Mod Mismatch Warning",
							warnBody.toString(),
							"Continue Anyway",
							"Open Modifications",
							"Cancel") {
						@Override
						protected void onSelect(int index) {
							if (index == 0) {
								launchSlot(slot);
							} else if (index == 1) {
								ShatteredPixelDungeon.switchNoFade(
										com.shatteredpixel.shatteredpixeldungeon.scenes.ModificationsScene.class);
							}
						}
					});
					return;
				}

				launchSlot(slot);
			}
		};
		
		RedButton erase = new RedButton( Messages.get(this, "erase")){
			@Override
			protected void onClick() {
				super.onClick();
				
				WndCustomizationBase.showModal(new WndOptions(Icons.get(Icons.WARNING),
						Messages.get(WndGameInProgress.class, "erase_warn_title"),
						Messages.get(WndGameInProgress.class, "erase_warn_body"),
						Messages.get(WndGameInProgress.class, "erase_warn_yes"),
						Messages.get(WndGameInProgress.class, "erase_warn_no") ) {
					@Override
					protected void onSelect( int index ) {
						if (index == 0) {
							Dungeon.deleteGame(slot, true);
							if (SPDSettings.moddedMode() || GamesInProgress.isModdedSlot(slot)) {
								ShatteredPixelDungeon.switchNoFade(
										com.shatteredpixel.shatteredpixeldungeon.scenes.ModificationsScene.class);
							} else if (SPDSettings.randomizerMode() || GamesInProgress.isRandomizerSlot(slot)) {
								java.util.ArrayList<GamesInProgress.Info> remaining = GamesInProgress.checkRange(
										GamesInProgress.RANDOMIZER_SLOT_START, GamesInProgress.RANDOMIZER_SLOT_END);
								if (remaining != null && !remaining.isEmpty()) {
									ShatteredPixelDungeon.switchNoFade(StartScene.class);
								} else {
									ShatteredPixelDungeon.switchNoFade(
											com.shatteredpixel.shatteredpixeldungeon.scenes.RandomizerScene.class);
								}
							} else if (SPDSettings.customMode() || GamesInProgress.isCustomSlot(slot)) {
								ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
							} else {
								ShatteredPixelDungeon.switchNoFade(StartScene.class);
							}
						}
					}
				} );
			}
		};

		int buttonHeight = AccessibilityConstants.getButtonHeight();
		cont.icon(Icons.get(Icons.ENTER));
		cont.setRect(0, pos, WIDTH/2 -1, buttonHeight);
		add(cont);

		erase.icon(Icons.get(Icons.CLOSE));
		erase.setRect(WIDTH/2 + 1, pos, WIDTH/2 - 1, buttonHeight);
		add(erase);
		
		resize(WIDTH, (int)cont.bottom()+1);
	}

	private void launchSlot(int slot) {
		if (GamesInProgress.isModdedSlot(slot)) {
			SPDSettings.moddedMode(true);
		} else if (GamesInProgress.isRandomizerSlot(slot)) {
			SPDSettings.randomizerMode(true);
		} else if (GamesInProgress.isCustomSlot(slot)) {
			SPDSettings.customMode(true);
		} else {
			SPDSettings.clearAllModes();
		}

		GamesInProgress.curSlot = slot;
		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		ActionIndicator.clearAction();
		InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
		ShatteredPixelDungeon.switchScene(InterlevelScene.class);
	}
	
	private void statSlot( String label, String value ) {

		int size = 8;
		RenderedTextBlock txt;
		do {
			txt = PixelScene.renderTextBlock( label, size );
			size--;
		} while (txt.width() >= WIDTH * 0.55f);
		txt.setPos(0, pos + (6 - txt.height())/2);
		PixelScene.align(txt);
		add( txt );

		size = 8;
		do {
			txt = PixelScene.renderTextBlock( value, size );
			size--;
		} while (txt.width() >= WIDTH * 0.45f);
		txt.setPos(WIDTH * 0.55f, pos + (6 - txt.height())/2);
		PixelScene.align(txt);
		add( txt );
		
		pos += GAP + txt.height();
	}
	
	private void statSlot( String label, int value ) {
		statSlot( label, Integer.toString( value ) );
	}
}
