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

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedEntry;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedTrackerStore;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.List;

/**
 * Responsive Seed Tracker window backed by {@link SeedTrackerStore}.
 * Supports filtering (All / Custom / Rand / Favs), text search, adding/editing seeds,
 * favoriting, clipboard copy, run-stat display, and launching directly into Customizer or Randomizer.
 */
public class WndSeedTracker extends WndCustomizationBase {

	private static final int COLOR_CARD_BG = 0xCC1E1A2B;
	private static final int COLOR_CARD_BORDER = 0xFF3E3556;
	private static final int COLOR_MODE_CUSTOM = 0xFFFFCC44;
	private static final int COLOR_MODE_RAND = 0xFFBB77FF;
	private static final int COLOR_MODE_BOTH = 0xFF66DDFF;
	private static final int COLOR_FAV = 0xFFFFCC44;

	private static final int TAB_ALL = 0;
	private static final int TAB_CUSTOM = 1;
	private static final int TAB_RAND = 2;
	private static final int TAB_FAVS = 3;

	private final String defaultMode;
	private final String currentSeedCode;
	private final WndSeedFinder.SeedSelectListener onUseSeed;
	private String searchQuery = "";
	private int lastTotalCount = 0;

	public WndSeedTracker(WndSeedFinder.SeedSelectListener onUseSeed) {
		this(SeedEntry.MODE_CUSTOM, "", onUseSeed);
	}

	public WndSeedTracker(String defaultMode, WndSeedFinder.SeedSelectListener onUseSeed) {
		this(defaultMode, "", onUseSeed);
	}

	public WndSeedTracker(String defaultMode, String currentSeedCode, WndSeedFinder.SeedSelectListener onUseSeed) {
		super("Seed Tracker", Icons.JOURNAL);
		String norm = SeedEntry.normalizeMode(defaultMode);
		this.defaultMode = SeedEntry.MODE_RANDOMIZER.equals(norm)
				? SeedEntry.MODE_RANDOMIZER
				: (SeedEntry.MODE_BOTH.equals(norm) ? SeedEntry.MODE_BOTH : SeedEntry.MODE_CUSTOM);
		this.currentSeedCode = currentSeedCode == null ? "" : currentSeedCode.trim();
		this.onUseSeed = onUseSeed;

		addTab("All", (c, w) -> buildTrackerTab(c, w, TAB_ALL));
		addTab("Custom", (c, w) -> buildTrackerTab(c, w, TAB_CUSTOM));
		addTab("Rand", (c, w) -> buildTrackerTab(c, w, TAB_RAND));
		addTab("Favs", (c, w) -> buildTrackerTab(c, w, TAB_FAVS));

		initUI();
	}

	@Override
	protected boolean requiresCustomMode() {
		return false;
	}

	@Override
	protected boolean showResetButton() {
		return false;
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 340;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 270;
	}

	@Override
	public void updateModifiedBadge() {
		super.updateModifiedBadge();
		try {
			java.lang.reflect.Field f = WndCustomizationBase.class.getDeclaredField("modifiedBadge");
			java.lang.reflect.Field exitF = WndCustomizationBase.class.getDeclaredField("btnExit");
			f.setAccessible(true);
			exitF.setAccessible(true);
			RenderedTextBlock badge = (RenderedTextBlock) f.get(this);
			Component exitBtn = (Component) exitF.get(this);
			if (badge != null && exitBtn != null) {
				badge.text(lastTotalCount + (isCompact() ? "" : " saved"));
				badge.hardlight(lastTotalCount > 0 ? COLOR_MODE_BOTH : COLOR_MUTED);
				badge.setPos(exitBtn.left() - badge.width() - 4, (HEADER_H - badge.height()) / 2f);
				PixelScene.align(badge);
			}
		} catch (Exception ignored) {
		}
	}

	private float buildTrackerTab(Component content, float width, int tabIndex) {
		float x = padX();
		float cw = width;
		float y = 4f;
		boolean compact = isCompact();
		int btnH = compact ? 16 : 18;
		float gap = 2f;

		List<SeedEntry> allEntries = SeedTrackerStore.loadAll();
		lastTotalCount = allEntries.size();

		// === ACTIVE SEED QUICK-TRACK BANNER ===
		if (!currentSeedCode.isEmpty()) {
			long activeSeedVal = -1L;
			try {
				activeSeedVal = DungeonSeed.convertFromText(DungeonSeed.formatText(currentSeedCode));
			} catch (Exception ignored) {
			}
			if (activeSeedVal != -1L) {
				final long fSeed = activeSeedVal;
				final String fCode = SeedEntry.safeSeedCode(fSeed);
				boolean tracked = SeedTrackerStore.findBySeed(fSeed, defaultMode) != null;
				float trackBtnW = compact ? 38f : 54f;
				float bannerH = compact ? 15f : 16f;
				int modeCol = SeedEntry.MODE_RANDOMIZER.equals(defaultMode) ? COLOR_MODE_RAND : COLOR_MODE_CUSTOM;

				ColorBlock bBg = new ColorBlock(cw, bannerH, 0x881A1426);
				bBg.x = x;
				bBg.y = y;
				content.add(bBg);
				ColorBlock bStripe = new ColorBlock(2f, bannerH, modeCol);
				bStripe.x = x;
				bStripe.y = y;
				content.add(bStripe);

				RenderedTextBlock bTxt = PixelScene.renderTextBlock(
						(compact ? "Act: " : "Active: ") + fCode, 6);
				bTxt.hardlight(modeCol);
				bTxt.maxWidth((int) Math.max(30f, cw - trackBtnW - 10f));
				bTxt.setPos(x + 5f, y + (bannerH - bTxt.height()) / 2f);
				PixelScene.align(bTxt);
				content.add(bTxt);

				StyledButton btnTrackCur = new StyledButton(
						Chrome.Type.GREY_BUTTON_TR, tracked ? "Saved" : "Track", 6) {
					@Override
					protected void onClick() {
						super.onClick();
						SeedTrackerStore.addOrUpdate(
								fSeed,
								"",
								"",
								defaultMode,
								"",
								null);
						rebuildContent();
					}
				};
				btnTrackCur.textColor(tracked ? 0xFF88FFAA : Window.TITLE_COLOR);
				btnTrackCur.setRect(x + cw - trackBtnW, y, trackBtnW, bannerH);
				content.add(btnTrackCur);

				y += bannerH + 3f;
			}
		}

		// === SEARCH & ADD BAR ===
		boolean hasQuery = searchQuery != null && !searchQuery.trim().isEmpty();
		if (hasQuery) {
			float clearW = 16f;
			float addW = compact ? 34f : 56f;
			float searchW = Math.max(36f, cw - clearW - addW - gap * 2f);

			StyledButton btnSearch = new StyledButton(
					Chrome.Type.GREY_BUTTON_TR,
					compact ? searchQuery.trim() : ("Search: " + searchQuery.trim()),
					6) {
				@Override
				protected void onClick() {
					super.onClick();
					openSearchInput();
				}
			};
			btnSearch.textColor(0xFF88FFAA);
			btnSearch.setRect(x, y, searchW, btnH);
			content.add(btnSearch);

			StyledButton btnClear = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "X", 6) {
				@Override
				protected void onClick() {
					super.onClick();
					searchQuery = "";
					rebuildContent();
				}
			};
			btnClear.textColor(0xFFFF8866);
			btnClear.setRect(x + searchW + gap, y, clearW, btnH);
			content.add(btnClear);

			RedButton btnAdd = new RedButton(compact ? "+Add" : "+ Add Seed", compact ? 6 : 7) {
				@Override
				protected void onClick() {
					super.onClick();
					openAddSeedDialog();
				}
			};
			btnAdd.setRect(x + searchW + clearW + gap * 2f, y, cw - searchW - clearW - gap * 2f, btnH);
			content.add(btnAdd);
		} else {
			float halfW = (cw - gap) / 2f;
			StyledButton btnSearch = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Search", compact ? 6 : 7) {
				@Override
				protected void onClick() {
					super.onClick();
					openSearchInput();
				}
			};
			btnSearch.icon(Icons.get(Icons.MAGNIFY));
			btnSearch.setRect(x, y, halfW, btnH);
			content.add(btnSearch);

			RedButton btnAdd = new RedButton(compact ? "+ Add" : "+ Add Seed", compact ? 6 : 7) {
				@Override
				protected void onClick() {
					super.onClick();
					openAddSeedDialog();
				}
			};
			btnAdd.setRect(x + halfW + gap, y, cw - halfW - gap, btnH);
			content.add(btnAdd);
		}
		y += btnH + 4f;

		// Filter entries based on active tab + search query
		String modeFilter = null;
		boolean favOnly = false;
		if (tabIndex == TAB_CUSTOM) {
			modeFilter = SeedEntry.MODE_CUSTOM;
		} else if (tabIndex == TAB_RAND) {
			modeFilter = SeedEntry.MODE_RANDOMIZER;
		} else if (tabIndex == TAB_FAVS) {
			favOnly = true;
		}
		List<SeedEntry> filtered = SeedTrackerStore.filter(modeFilter, favOnly, searchQuery);

		String countTitle = filtered.size() + (filtered.size() == 1 ? " Seed" : " Seeds");
		y = addSectionHeader(content, y, Icons.SEED, countTitle);

		if (filtered.isEmpty()) {
			String emptyMsg;
			if (hasQuery) {
				emptyMsg = "No tracked seeds match \"" + searchQuery.trim() + "\".";
			} else if (tabIndex == TAB_FAVS) {
				emptyMsg = "No favorite seeds yet. Tap FAV on any tracked seed.";
			} else {
				emptyMsg = "No tracked seeds yet. Tap + Add or track results from Seed Finder.";
			}
			RenderedTextBlock empty = PixelScene.renderTextBlock(emptyMsg, 6);
			empty.hardlight(COLOR_MUTED);
			empty.maxWidth((int) cw);
			empty.setPos(x, y);
			PixelScene.align(empty);
			content.add(empty);
			return empty.bottom() + 8f;
		}

		for (SeedEntry entry : filtered) {
			y = addSeedCard(content, x, y, cw, entry, compact);
			y += 4f;
		}
		return y;
	}

	private float addSeedCard(Component parent, float cardX, float cardY, float cardW,
							  final SeedEntry entry, boolean compact) {
		float padL = 5f;
		float padR = 4f;
		float innerX = cardX + padL;
		float innerW = Math.max(60f, cardW - padL - padR);
		float curY = cardY + 3f;

		int modeColor = getModeColor(entry.mode);

		ColorBlock bg = new ColorBlock(cardW, 20f, COLOR_CARD_BG);
		bg.x = cardX;
		bg.y = cardY;
		parent.add(bg);

		ColorBlock stripe = new ColorBlock(2f, 20f, modeColor);
		stripe.x = cardX;
		stripe.y = cardY;
		parent.add(stripe);

		ColorBlock bottomRule = new ColorBlock(cardW, 1f, COLOR_CARD_BORDER);
		bottomRule.x = cardX;
		bottomRule.y = cardY + 19f;
		parent.add(bottomRule);

		// Row 1: Display name + mode pill
		String modeTag = getModePill(entry.mode);
		RenderedTextBlock modePill = PixelScene.renderTextBlock(modeTag, 6);
		modePill.hardlight(modeColor);
		modePill.setPos(innerX + innerW - modePill.width(), curY);
		PixelScene.align(modePill);
		parent.add(modePill);

		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(entry.getDisplayName(), compact ? 7 : 8);
		nameTxt.hardlight(entry.favorite ? COLOR_FAV : Window.WHITE);
		float maxNameW = Math.max(36f, modePill.left() - innerX - 3f);
		if (nameTxt.width() > maxNameW) {
			nameTxt.maxWidth((int) maxNameW);
		}
		nameTxt.setPos(innerX, curY);
		PixelScene.align(nameTxt);
		parent.add(nameTxt);
		curY = Math.max(nameTxt.bottom(), modePill.bottom()) + 2f;

		// Row 2: Seed code + ASCII-safe FAV toggle button
		float favW = 24f;
		float favH = 12f;
		StyledButton btnFav = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR, entry.favorite ? "FAV" : "Fav", 5) {
			@Override
			protected void onClick() {
				super.onClick();
				SeedTrackerStore.toggleFavorite(entry.id);
				rebuildContent();
			}
		};
		btnFav.textColor(entry.favorite ? COLOR_FAV : COLOR_MUTED);
		btnFav.setRect(innerX + innerW - favW, curY, favW, favH);
		parent.add(btnFav);

		String codeLine = entry.seedCode;
		RenderedTextBlock codeTxt = PixelScene.renderTextBlock(codeLine, 6);
		codeTxt.hardlight(COLOR_MODE_BOTH);
		float maxCodeW = Math.max(36f, btnFav.left() - innerX - 3f);
		if (codeTxt.width() > maxCodeW) {
			codeTxt.maxWidth((int) maxCodeW);
		}
		codeTxt.setPos(innerX, curY + (favH - codeTxt.height()) / 2f);
		PixelScene.align(codeTxt);
		parent.add(codeTxt);
		curY = Math.max(codeTxt.bottom(), btnFav.bottom()) + 2f;

		// Row 3: Run stats (ASCII-safe)
		String statsText = compact
				? ("Att:" + entry.attempts + " Fl:" + entry.bestDepth + " Sc:" + entry.bestScore + " W:" + entry.wins)
				: ("Attempts: " + entry.attempts + "  |  Best Fl: " + entry.bestDepth
						+ "  |  Best Score: " + entry.bestScore + "  |  Wins: " + entry.wins);
		RenderedTextBlock statsTxt = PixelScene.renderTextBlock(statsText, 6);
		statsTxt.hardlight(COLOR_DEFAULT);
		statsTxt.maxWidth((int) innerW);
		statsTxt.setPos(innerX, curY);
		PixelScene.align(statsTxt);
		parent.add(statsTxt);
		curY = statsTxt.bottom() + 2f;

		// Row 4: Optional notes snippet
		if (entry.notes != null && !entry.notes.trim().isEmpty()) {
			String snippet = entry.notes.trim();
			if (snippet.length() > 88) {
				snippet = snippet.substring(0, 85) + "...";
			}
			RenderedTextBlock notesTxt = PixelScene.renderTextBlock(snippet, 6);
			notesTxt.hardlight(COLOR_MUTED);
			notesTxt.maxWidth((int) innerW);
			notesTxt.setPos(innerX, curY);
			PixelScene.align(notesTxt);
			parent.add(notesTxt);
			curY = notesTxt.bottom() + 3f;
		} else {
			curY += 1f;
		}

		// Row 5: Action buttons (Use | Copy | Edit | Del)
		float gap = 2f;
		float btnW = (innerW - gap * 3f) / 4f;
		int btnH = compact ? 15 : 16;

		StyledButton btnUse = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Use", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				if (onUseSeed != null) {
					onUseSeed.onUseSeed(entry.seed, entry.seedCode);
				}
				hide();
			}
		};
		btnUse.textColor(Window.TITLE_COLOR);
		btnUse.setRect(innerX, curY, btnW, btnH);
		parent.add(btnUse);

		StyledButton btnCopy = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Copy", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				copyToClipboard(entry.seedCode);
			}
		};
		btnCopy.setRect(innerX + btnW + gap, curY, btnW, btnH);
		parent.add(btnCopy);

		StyledButton btnEdit = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Edit", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				openEditEditor(entry.id, entry.copy(), false);
			}
		};
		btnEdit.setRect(innerX + (btnW + gap) * 2f, curY, btnW, btnH);
		parent.add(btnEdit);

		StyledButton btnDel = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Del", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				confirmDelete(entry);
			}
		};
		btnDel.textColor(0xFFFF7766);
		btnDel.setRect(innerX + (btnW + gap) * 3f, curY, innerW - (btnW + gap) * 3f, btnH);
		parent.add(btnDel);

		curY += btnH + 3f;
		float totalH = curY - cardY;
		bg.size(cardW, totalH);
		stripe.size(2f, totalH);
		bottomRule.y = cardY + totalH - 1f;
		return cardY + totalH;
	}

	private void openSearchInput() {
		showModal(new WndTextInput(
				"Search Tracked Seeds",
				"Filter by name, seed code, notes, tags, or mode:",
				searchQuery == null ? "" : searchQuery,
				32,
				false,
				"Filter",
				"Cancel") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive) {
					searchQuery = text == null ? "" : text.trim();
					rebuildContent();
				}
			}
		});
	}

	private void openAddSeedDialog() {
		showModal(new WndTextInput(
				"Add Seed",
				"Enter a seed code (XXX-XXX-XXX), number, or text seed:",
				"",
				24,
				false,
				"Next",
				"Cancel") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (!positive) return;
				String formatted = text == null ? "" : DungeonSeed.formatText(text.trim());
				long parsed = formatted.isEmpty() ? -1L : DungeonSeed.convertFromText(formatted);
				if (parsed < 0L) {
					showModal(new WndMessage("Invalid seed. Enter a valid code, number, or text seed."));
					return;
				}
				SeedEntry draft = new SeedEntry(parsed, "", "", defaultMode);
				openEditEditor(null, draft, true);
			}
		});
	}

	private void openEditEditor(final String originalId, final SeedEntry draft, final boolean isNew) {
		String title = isNew ? "New Tracked Seed" : "Edit Tracked Seed";
		String displayName = (draft.name == null || draft.name.trim().isEmpty()) ? "(none)" : draft.name.trim();
		String displayNotes = (draft.notes == null || draft.notes.trim().isEmpty()) ? "(none)" : draft.notes.trim();
		if (displayNotes.length() > 36) {
			displayNotes = displayNotes.substring(0, 33) + "...";
		}

		String body = "Seed: " + draft.seedCode
				+ "\nName: " + displayName
				+ "\nNotes: " + displayNotes
				+ "\nMode: " + getModeLabel(draft.mode)
				+ "\nFavorite: " + (draft.favorite ? "YES" : "NO");

		showModal(new WndOptions(
				Icons.get(Icons.SEED),
				title,
				body,
				"Set Name",
				"Set Notes",
				"Mode: " + getModeLabel(draft.mode),
				draft.favorite ? "Unfavorite" : "Mark Favorite",
				isNew ? "Save Seed" : "Save Changes") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					showModal(new WndTextInput(
							"Seed Name",
							"Optional short name for " + draft.seedCode + ":",
							draft.name == null ? "" : draft.name,
							28,
							false,
							"Set",
							"Cancel") {
						@Override
						public void onSelect(boolean positive, String text) {
							if (positive) {
								draft.name = text == null ? "" : text.trim();
							}
							openEditEditor(originalId, draft, isNew);
						}
					});
				} else if (index == 1) {
					showModal(new WndTextInput(
							"Seed Notes",
							"Optional notes (items, feelings, strategy):",
							draft.notes == null ? "" : draft.notes,
							120,
							true,
							"Set",
							"Cancel") {
						@Override
						public void onSelect(boolean positive, String text) {
							if (positive) {
								draft.notes = text == null ? "" : text.trim();
							}
							openEditEditor(originalId, draft, isNew);
						}
					});
				} else if (index == 2) {
					draft.mode = nextMode(draft.mode);
					openEditEditor(originalId, draft, isNew);
				} else if (index == 3) {
					draft.favorite = !draft.favorite;
					openEditEditor(originalId, draft, isNew);
				} else if (index == 4) {
					draft.normalize();
					SeedEntry saved = isNew
							? SeedTrackerStore.addOrUpdate(draft)
							: SeedTrackerStore.updateById(originalId, draft);
					if (saved == null) {
						showModal(new WndMessage("Could not save seed to tracker."));
					}
					rebuildContent();
				}
			}
		});
	}

	private void confirmDelete(final SeedEntry entry) {
		showModal(new WndOptions(
				Icons.get(Icons.WARNING),
				"Delete Seed?",
				"Remove " + entry.getDisplayName() + " (" + entry.seedCode + ") from your Seed Tracker?",
				"Delete",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					SeedTrackerStore.remove(entry.id);
					rebuildContent();
				}
			}
		});
	}

	private void copyToClipboard(String text) {
		try {
			if (Gdx.app != null && Gdx.app.getClipboard() != null) {
				Gdx.app.getClipboard().setContents(text);
				showModal(new WndMessage("Copied seed:\n" + text));
				return;
			}
		} catch (Exception ignored) {
		}
		showModal(new WndMessage("Seed code:\n" + text));
	}

	private static String nextMode(String mode) {
		String norm = SeedEntry.normalizeMode(mode);
		if (SeedEntry.MODE_CUSTOM.equals(norm)) return SeedEntry.MODE_RANDOMIZER;
		if (SeedEntry.MODE_RANDOMIZER.equals(norm)) return SeedEntry.MODE_BOTH;
		return SeedEntry.MODE_CUSTOM;
	}

	private static String getModePill(String mode) {
		String norm = SeedEntry.normalizeMode(mode);
		if (SeedEntry.MODE_RANDOMIZER.equals(norm)) return "RAND";
		if (SeedEntry.MODE_BOTH.equals(norm)) return "BOTH";
		return "CUST";
	}

	private static String getModeLabel(String mode) {
		String norm = SeedEntry.normalizeMode(mode);
		if (SeedEntry.MODE_RANDOMIZER.equals(norm)) return "Randomizer";
		if (SeedEntry.MODE_BOTH.equals(norm)) return "Both";
		return "Custom";
	}

	private static int getModeColor(String mode) {
		String norm = SeedEntry.normalizeMode(mode);
		if (SeedEntry.MODE_RANDOMIZER.equals(norm)) return COLOR_MODE_RAND;
		if (SeedEntry.MODE_BOTH.equals(norm)) return COLOR_MODE_BOTH;
		return COLOR_MODE_CUSTOM;
	}
}
