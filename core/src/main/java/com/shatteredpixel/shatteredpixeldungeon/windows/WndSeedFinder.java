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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedEntry;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedFinder;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedTrackerStore;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Responsive Seed Finder window usable from both Customizer and Randomizer modes.
 * Scans seeds asynchronously via {@link SeedFinder#startAsync} with safe GL-thread updates
 * and guaranteed cancellation when closed or destroyed.
 */
public class WndSeedFinder extends WndCustomizationBase {

	public interface SeedSelectListener {
		void onUseSeed(long seed, String seedCode);
	}

	private static final int COLOR_CARD_BG = 0xCC1E1A2B;
	private static final int COLOR_CARD_BORDER = 0xFF3E3556;
	private static final int COLOR_PROGRESS_BG = 0xFF282238;
	private static final int COLOR_PROGRESS_FILL = 0xFF66DDFF;
	private static final int COLOR_PROGRESS_DONE = 0xFF55DD77;
	private static final int COLOR_MODE_CUSTOM = 0xFFFFCC44;
	private static final int COLOR_MODE_RAND = 0xFFBB77FF;

	private static final String[] CAT_VALUES = {
			"", "Weapon", "Armor", "Wand", "Ring", "Artifact", "Potion", "Scroll"
	};
	private static final String[] CAT_LABELS_FULL = {
			"Any", "Weapon", "Armor", "Wand", "Ring", "Artifact", "Potion", "Scroll"
	};
	private static final String[] CAT_LABELS_COMPACT = {
			"Any", "Wpn", "Arm", "Wand", "Ring", "Art", "Pot", "Scr"
	};

	private static final String[] FEELING_VALUES = {
			"", "GRASS", "WATER", "DARK", "LARGE", "TRAPS", "SECRETS", "CHASM"
	};
	private static final String[] FEELING_LABELS = {
			"Any Feeling", "Grass", "Water", "Dark", "Large", "Traps", "Secrets", "Chasm"
	};

	private static final int[] BUDGET_OPTIONS = { 250, 1000, 2500 };

	private static final String[] HUNGER_LABELS = {
			"Any", "Low (0.5-1.1x)", "Mid (1.1-1.7x)", "High (1.7-2.5x)"
	};
	private static final float[] HUNGER_MIN = { 0f, 0.5f, 1.1f, 1.7f };
	private static final float[] HUNGER_MAX = { 0f, 1.1f, 1.7f, 2.5f };

	private static final String[] SIZE_LABELS = {
			"Any", "Small (0.6-1.0x)", "Mid (1.0-1.4x)", "Large (1.4-1.8x)"
	};
	private static final float[] SIZE_MIN = { 0f, 0.6f, 1.0f, 1.4f };
	private static final float[] SIZE_MAX = { 0f, 1.0f, 1.4f, 1.8f };

	private final String mode;
	private final CustomRunConfig configSnapshot;
	private final SeedSelectListener onUseSeed;

	// Filter state
	private int selectedCategoryIdx = 0;
	private String customKeyword = "";
	private int selectedFeelingIdx = 0;
	private int maxDepth = 5;
	private int budgetIdx = 1; // 1000 default
	private int hungerPresetIdx = 0;
	private int sizePresetIdx = 0;

	// Search state
	private volatile SeedFinder.SearchHandle activeSearch;
	private volatile int searchGeneration = 0;
	private volatile boolean windowDestroyed = false;
	private List<SeedFinder.SeedMatch> lastMatches = new ArrayList<>();
	private int lastTested = 0;
	private int lastTotal = 0;
	private boolean lastCancelled = false;
	private boolean hasSearched = false;

	// Persistent in-scroll UI handles updated during background search
	private RedButton btnSearch;
	private RenderedTextBlock statusLabel;
	private ColorBlock progressBg;
	private ColorBlock progressFill;
	private Component resultsContainer;
	private float resultsStartY;

	public WndSeedFinder(String mode, SeedSelectListener onUseSeed) {
		this(mode, null, onUseSeed);
	}

	public WndSeedFinder(String mode, CustomRunConfig config, SeedSelectListener onUseSeed) {
		super(
				SeedEntry.MODE_RANDOMIZER.equals(SeedEntry.normalizeMode(mode))
						? "Seed Finder (Rand)"
						: "Seed Finder",
				Icons.MAGNIFY);
		String norm = SeedEntry.normalizeMode(mode);
		this.mode = SeedEntry.MODE_RANDOMIZER.equals(norm) ? SeedEntry.MODE_RANDOMIZER : SeedEntry.MODE_CUSTOM;
		this.configSnapshot = snapshotConfig(config);
		this.onUseSeed = onUseSeed;
		initUI();
	}

	private static CustomRunConfig snapshotConfig(CustomRunConfig config) {
		if (config == null) return null;
		try {
			return config.snapshot();
		} catch (Throwable ignored) {
			return config;
		}
	}

	private boolean isRandomizerMode() {
		return SeedEntry.MODE_RANDOMIZER.equals(mode);
	}

	private boolean hasHungerToggle() {
		return isRandomizerMode()
				&& configSnapshot != null
				&& configSnapshot.randomization != null
				&& configSnapshot.randomization.randomHunger;
	}

	private boolean hasLevelSizeToggle() {
		return isRandomizerMode()
				&& configSnapshot != null
				&& configSnapshot.randomization != null
				&& configSnapshot.randomization.randomLevelSize;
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
				boolean isRand = isRandomizerMode();
				badge.text(isRand ? (isCompact() ? "RAND" : "RANDOMIZER") : (isCompact() ? "CUST" : "CUSTOM"));
				badge.hardlight(isRand ? COLOR_MODE_RAND : COLOR_MODE_CUSTOM);
				badge.setPos(exitBtn.left() - badge.width() - 4, (HEADER_H - badge.height()) / 2f);
				PixelScene.align(badge);
			}
		} catch (Exception ignored) {
		}
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		float x = padX();
		float cw = width;
		float y = 4f;
		boolean compact = isCompact();
		int chipText = 6;
		int btnH = compact ? 16 : 18;
		float gap = 2f;

		// === ACTIVE MODE SETTINGS BANNER ===
		String activeSummary;
		int bannerColor;
		if (isRandomizerMode() && configSnapshot != null && configSnapshot.randomization != null) {
			CustomRunConfig.RandomizationModifiers r = configSnapshot.randomization;
			activeSummary = "Active: " + r.getShortSummary();
			if (r.randomHunger || r.randomLevelSize) {
				StringBuilder extra = new StringBuilder();
				if (r.randomHunger) extra.append("Rand Hunger");
				if (r.randomLevelSize) {
					if (extra.length() > 0) extra.append(", ");
					extra.append("Rand Size");
				}
				activeSummary += " (" + extra + ")";
			}
			bannerColor = COLOR_MODE_RAND;
		} else if (!isRandomizerMode()) {
			int modCount = com.shatteredpixel.shatteredpixeldungeon.Customizations.countAllModified();
			String presetLbl = com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset.detectCurrentPreset().label;
			activeSummary = modCount > 0
					? ("Active: Custom (" + modCount + (modCount == 1 ? " tweak, " : " tweaks, ") + presetLbl + ")")
					: "Active: Custom (Default settings)";
			bannerColor = COLOR_MODE_CUSTOM;
		} else {
			activeSummary = "Active: Randomizer";
			bannerColor = COLOR_MODE_RAND;
		}
		RenderedTextBlock activeTxt = PixelScene.renderTextBlock(activeSummary, 6);
		activeTxt.hardlight(bannerColor);
		activeTxt.maxWidth((int) Math.max(40f, cw - 8f));
		float activeH = activeTxt.height() + 5f;
		ColorBlock activeBg = new ColorBlock(cw, activeH, 0x881A1426);
		activeBg.x = x;
		activeBg.y = y;
		content.add(activeBg);
		ColorBlock activeStripe = new ColorBlock(2f, activeH, bannerColor);
		activeStripe.x = x;
		activeStripe.y = y;
		content.add(activeStripe);
		activeTxt.setPos(x + 5f, y + 2.5f);
		PixelScene.align(activeTxt);
		content.add(activeTxt);
		y += activeH + 3f;

		// === TARGET CATEGORY ===
		y = addSectionHeader(content, y, Icons.TARGET, "Target Item / Category");

		String[] catLabels = compact ? CAT_LABELS_COMPACT : CAT_LABELS_FULL;
		int cols = 4;
		float catW = (cw - gap * (cols - 1)) / cols;
		for (int i = 0; i < catLabels.length; i++) {
			final int idx = i;
			int col = i % cols;
			int row = i / cols;
			float bx = x + col * (catW + gap);
			float by = y + row * (btnH + gap);
			StyledButton chip = new StyledButton(Chrome.Type.GREY_BUTTON_TR, catLabels[i], chipText) {
				@Override
				protected void onClick() {
					super.onClick();
					selectedCategoryIdx = idx;
					rebuildContent();
				}
			};
			boolean active = (selectedCategoryIdx == i);
			chip.textColor(active ? Window.TITLE_COLOR : COLOR_MUTED);
			chip.setRect(bx, by, catW, btnH);
			content.add(chip);
		}
		int catRows = (catLabels.length + cols - 1) / cols;
		y += catRows * (btnH + gap) + 2f;

		// === OPTIONAL KEYWORD INPUT ===
		boolean hasKeyword = customKeyword != null && !customKeyword.trim().isEmpty();
		float clearW = hasKeyword ? 18f : 0f;
		float kwW = hasKeyword ? (cw - clearW - 2f) : cw;
		String kwLabel = hasKeyword
				? ("Key: " + customKeyword.trim())
				: (compact ? "Keyword (opt)..." : "Optional keyword (e.g. Haste, Plate)...");
		StyledButton btnKeyword = new StyledButton(Chrome.Type.GREY_BUTTON_TR, kwLabel, compact ? 6 : 7) {
			@Override
			protected void onClick() {
				super.onClick();
				openKeywordInput();
			}
		};
		btnKeyword.textColor(hasKeyword ? 0xFF88FFAA : COLOR_DEFAULT);
		btnKeyword.setRect(x, y, kwW, btnH);
		content.add(btnKeyword);

		if (hasKeyword) {
			StyledButton btnClearKw = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "X", chipText) {
				@Override
				protected void onClick() {
					super.onClick();
					customKeyword = "";
					rebuildContent();
				}
			};
			btnClearKw.textColor(0xFFFF8866);
			btnClearKw.setRect(x + kwW + 2f, y, clearW, btnH);
			content.add(btnClearKw);
		}
		y += btnH + 3f;

		// === FLOOR FEELING FILTER ===
		String feelLabel = (compact ? "Feel: " : "Floor Feeling: ") + FEELING_LABELS[selectedFeelingIdx];
		StyledButton btnFeeling = new StyledButton(Chrome.Type.GREY_BUTTON_TR, feelLabel, compact ? 6 : 7) {
			@Override
			protected void onClick() {
				super.onClick();
				showModal(new WndOptions(
						Icons.get(Icons.STAIRS),
						"Floor Feeling Filter",
						"Require a specific floor feeling in floors 1-" + maxDepth + ":",
						FEELING_LABELS) {
					@Override
					protected void onSelect(int index) {
						if (index >= 0 && index < FEELING_LABELS.length) {
							selectedFeelingIdx = index;
							rebuildContent();
						}
					}
				});
			}
		};
		btnFeeling.textColor(selectedFeelingIdx > 0 ? Window.TITLE_COLOR : Window.WHITE);
		btnFeeling.setRect(x, y, cw, btnH);
		content.add(btnFeeling);
		y += btnH + 4f;

		// === DEPTH RANGE (1..5) & SEARCH BUDGET ===
		RenderedTextBlock depthLbl = PixelScene.renderTextBlock(
				"Max Floor: 1-" + maxDepth, 6);
		depthLbl.hardlight(COLOR_DEFAULT);
		depthLbl.setPos(x, y);
		PixelScene.align(depthLbl);
		content.add(depthLbl);
		y = depthLbl.bottom() + 2f;

		float dBtnW = (cw - gap * 4f) / 5f;
		for (int d = 1; d <= 5; d++) {
			final int depthVal = d;
			StyledButton b = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "F" + d, 6) {
				@Override
				protected void onClick() {
					super.onClick();
					maxDepth = depthVal;
					rebuildContent();
				}
			};
			b.textColor(maxDepth == d ? Window.TITLE_COLOR : COLOR_MUTED);
			b.setRect(x + (d - 1) * (dBtnW + gap), y, dBtnW, btnH - 1);
			content.add(b);
		}
		y += btnH + 2f;

		RenderedTextBlock budgetLbl = PixelScene.renderTextBlock(
				"Search Budget: " + BUDGET_OPTIONS[budgetIdx] + " seeds", 6);
		budgetLbl.hardlight(COLOR_DEFAULT);
		budgetLbl.setPos(x, y);
		PixelScene.align(budgetLbl);
		content.add(budgetLbl);
		y = budgetLbl.bottom() + 2f;

		float bBtnW = (cw - gap * 2f) / 3f;
		for (int i = 0; i < BUDGET_OPTIONS.length; i++) {
			final int idx = i;
			StyledButton b = new StyledButton(Chrome.Type.GREY_BUTTON_TR,
					compact ? String.valueOf(BUDGET_OPTIONS[i]) : (BUDGET_OPTIONS[i] + " seeds"), 6) {
				@Override
				protected void onClick() {
					super.onClick();
					budgetIdx = idx;
					rebuildContent();
				}
			};
			b.textColor(budgetIdx == i ? Window.TITLE_COLOR : COLOR_MUTED);
			b.setRect(x + i * (bBtnW + gap), y, bBtnW, btnH - 1);
			content.add(b);
		}
		y += btnH + 3f;

		// === RANDOMIZER-ONLY FILTERS (gated on active config toggles) ===
		boolean showHunger = hasHungerToggle();
		boolean showSize = hasLevelSizeToggle();
		if (showHunger || showSize) {
			y = addSectionHeader(content, y, Icons.SHUFFLE, "Randomizer Filters");
			if (showHunger) {
				String hText = (compact ? "Hunger: " : "Avg Hunger Rate: ") + HUNGER_LABELS[hungerPresetIdx];
				StyledButton btnHunger = new StyledButton(Chrome.Type.GREY_BUTTON_TR, hText, compact ? 6 : 7) {
					@Override
					protected void onClick() {
						super.onClick();
						showModal(new WndOptions(
								Icons.get(Icons.SHUFFLE),
								"Hunger Rate Filter",
								"Filter by average hunger rate across floors 1-" + maxDepth + ":",
								HUNGER_LABELS) {
							@Override
							protected void onSelect(int index) {
								if (index >= 0 && index < HUNGER_LABELS.length) {
									hungerPresetIdx = index;
									rebuildContent();
								}
							}
						});
					}
				};
				btnHunger.textColor(hungerPresetIdx > 0 ? COLOR_MODE_RAND : Window.WHITE);
				btnHunger.setRect(x, y, cw, btnH);
				content.add(btnHunger);
				y += btnH + 3f;
			}
			if (showSize) {
				String sText = (compact ? "Size: " : "Avg Level Size: ") + SIZE_LABELS[sizePresetIdx];
				StyledButton btnSize = new StyledButton(Chrome.Type.GREY_BUTTON_TR, sText, compact ? 6 : 7) {
					@Override
					protected void onClick() {
						super.onClick();
						showModal(new WndOptions(
								Icons.get(Icons.STAIRS_LARGE),
								"Level Size Filter",
								"Filter by average level size across floors 1-" + maxDepth + ":",
								SIZE_LABELS) {
							@Override
							protected void onSelect(int index) {
								if (index >= 0 && index < SIZE_LABELS.length) {
									sizePresetIdx = index;
									rebuildContent();
								}
							}
						});
					}
				};
				btnSize.textColor(sizePresetIdx > 0 ? COLOR_MODE_RAND : Window.WHITE);
				btnSize.setRect(x, y, cw, btnH);
				content.add(btnSize);
				y += btnH + 3f;
			}
		}

		// === SEARCH / CANCEL BUTTON ===
		boolean running = isSearching();
		btnSearch = new RedButton(running ? "Cancel Search" : "Search Seeds", compact ? 7 : 8) {
			@Override
			protected void onClick() {
				super.onClick();
				if (isSearching()) {
					cancelActiveSearch();
					lastCancelled = true;
					updateSearchControls(false, lastTested, Math.max(1, lastTotal), lastMatches.size(), true);
					refreshResultsOnly();
				} else {
					startSearch();
				}
			}
		};
		btnSearch.icon(Icons.get(running ? Icons.CLOSE : Icons.MAGNIFY));
		btnSearch.textColor(running ? 0xFFFF8866 : Window.TITLE_COLOR);
		btnSearch.setRect(x, y, cw, compact ? 19 : 20);
		content.add(btnSearch);
		y = btnSearch.bottom() + 4f;

		// === PROGRESS BAR & STATUS READOUT ===
		progressBg = new ColorBlock(cw, 5f, COLOR_PROGRESS_BG);
		progressBg.x = x;
		progressBg.y = y;
		content.add(progressBg);

		progressFill = new ColorBlock(1f, 5f, running ? COLOR_PROGRESS_FILL : COLOR_PROGRESS_DONE);
		progressFill.x = x;
		progressFill.y = y;
		content.add(progressFill);
		y += 7f;

		statusLabel = PixelScene.renderTextBlock("", 6);
		statusLabel.maxWidth((int) cw);
		statusLabel.setPos(x, y);
		PixelScene.align(statusLabel);
		content.add(statusLabel);
		updateProgressVisuals(running, lastTested, Math.max(1, lastTotal), lastMatches.size(), lastCancelled);
		y = Math.max(y + 10f, statusLabel.bottom() + 4f);

		// === RESULTS CONTAINER ===
		resultsStartY = y;
		resultsContainer = new Component();
		content.add(resultsContainer);

		float resultsH = populateResults(cw);
		return resultsStartY + resultsH;
	}

	private void openKeywordInput() {
		showModal(new WndTextInput(
				"Item / Label Keyword",
				"Enter an item name, stat, potion color, scroll rune, or ring gem (e.g. Haste, Plate, Healing, Crimson):",
				customKeyword == null ? "" : customKeyword,
				32,
				false,
				"Apply",
				"Cancel") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive) {
					customKeyword = text == null ? "" : text.trim();
					rebuildContent();
				}
			}
		});
	}

	private boolean isSearching() {
		SeedFinder.SearchHandle h = activeSearch;
		return h != null && h.isRunning() && !h.isCancelled();
	}

	private String buildEffectiveKeyword() {
		if (customKeyword != null && !customKeyword.trim().isEmpty()) {
			return customKeyword.trim();
		}
		return CAT_VALUES[Math.max(0, Math.min(CAT_VALUES.length - 1, selectedCategoryIdx))];
	}

	private void startSearch() {
		cancelActiveSearch();

		SeedFinder.Criteria criteria = new SeedFinder.Criteria();
		criteria.mode = mode;
		criteria.maxDepth = maxDepth;
		criteria.maxAttempts = BUDGET_OPTIONS[budgetIdx];
		criteria.maxResults = 15;
		criteria.itemKeyword = buildEffectiveKeyword();
		criteria.feelingFilter = FEELING_VALUES[selectedFeelingIdx];
		criteria.config = configSnapshot;

		if (hasHungerToggle() && hungerPresetIdx > 0) {
			criteria.minHungerRate = HUNGER_MIN[hungerPresetIdx];
			criteria.maxHungerRate = HUNGER_MAX[hungerPresetIdx];
		}
		if (hasLevelSizeToggle() && sizePresetIdx > 0) {
			criteria.minLevelSize = SIZE_MIN[sizePresetIdx];
			criteria.maxLevelSize = SIZE_MAX[sizePresetIdx];
		}

		lastMatches = new ArrayList<>();
		lastTested = 0;
		lastTotal = criteria.maxAttempts;
		lastCancelled = false;
		hasSearched = true;

		updateSearchControls(true, 0, criteria.maxAttempts, 0, false);
		refreshResultsOnly();

		final int gen = ++searchGeneration;
		SeedFinder.SearchHandle handle = SeedFinder.startAsync(
				criteria,
				(tested, total, found) -> {
					if (windowDestroyed || gen != searchGeneration) return;
					Game.runOnRenderThread(() -> {
						if (windowDestroyed || gen != searchGeneration) return;
						lastTested = tested;
						lastTotal = total;
						updateProgressVisuals(true, tested, total, found, false);
					});
				},
				(matches, tested, cancelled) -> {
					if (windowDestroyed || gen != searchGeneration) return;
					Game.runOnRenderThread(() -> {
						if (windowDestroyed || gen != searchGeneration) return;
						activeSearch = null;
						lastMatches = matches != null ? new ArrayList<>(matches) : new ArrayList<>();
						lastTested = tested;
						lastCancelled = cancelled;
						updateSearchControls(false, tested, Math.max(1, lastTotal), lastMatches.size(), cancelled);
						refreshResultsOnly();
					});
				});
		if (gen == searchGeneration && handle.isRunning() && !handle.isCancelled()) {
			activeSearch = handle;
		}
	}

	private void cancelActiveSearch() {
		searchGeneration++;
		SeedFinder.SearchHandle h = activeSearch;
		activeSearch = null;
		if (h != null) {
			h.cancel();
		}
	}

	private void updateSearchControls(boolean running, int tested, int total, int found, boolean cancelled) {
		if (btnSearch != null) {
			btnSearch.text(running ? "Cancel Search" : "Search Seeds");
			btnSearch.icon(Icons.get(running ? Icons.CLOSE : Icons.MAGNIFY));
			btnSearch.textColor(running ? 0xFFFF8866 : Window.TITLE_COLOR);
		}
		updateProgressVisuals(running, tested, total, found, cancelled);
	}

	private void updateProgressVisuals(boolean running, int tested, int total, int found, boolean cancelled) {
		if (progressBg != null && progressFill != null) {
			float ratio = 0f;
			if (total > 0 && tested > 0) {
				ratio = Math.max(0f, Math.min(1f, tested / (float) total));
			} else if (!running && hasSearched && !cancelled) {
				ratio = 1f;
			}
			float fillW = Math.max(ratio > 0f ? 2f : 0f, progressBg.width() * ratio);
			progressFill.size(fillW, progressFill.height());
			progressFill.visible = fillW > 0f;
			if (running) {
				progressFill.color(COLOR_PROGRESS_FILL);
			} else if (cancelled) {
				progressFill.color(COLOR_WARNING);
			} else {
				progressFill.color(found > 0 ? COLOR_PROGRESS_DONE : COLOR_MUTED);
			}
		}

		if (statusLabel != null) {
			if (running) {
				statusLabel.text("Scanning " + tested + "/" + total + "  |  " + found + " found");
				statusLabel.hardlight(COLOR_PROGRESS_FILL);
			} else if (cancelled) {
				statusLabel.text("Cancelled at " + tested + "/" + total + "  |  " + found + " found");
				statusLabel.hardlight(COLOR_WARNING);
			} else if (hasSearched) {
				statusLabel.text("Done: " + tested + " tested  |  " + found + (found == 1 ? " match" : " matches"));
				statusLabel.hardlight(found > 0 ? COLOR_PROGRESS_DONE : COLOR_MUTED);
			} else {
				String kw = buildEffectiveKeyword();
				String hint = kw.isEmpty() ? "Any notable drops" : ("Filter: " + kw);
				statusLabel.text("Ready - " + hint);
				statusLabel.hardlight(COLOR_MUTED);
			}
			PixelScene.align(statusLabel);
		}
	}

	private void refreshResultsOnly() {
		if (windowDestroyed || resultsContainer == null || scrollContent == null || scrollPane == null) return;
		resultsContainer.destroyAll();
		float cw = contentWidth();
		float resultsH = populateResults(cw);
		float totalH = Math.max(scrollPane.height(), resultsStartY + resultsH + 8f);
		scrollContent.setSize(width, totalH);
		scrollPane.setRect(scrollPane.left(), scrollPane.top(), scrollPane.width(), scrollPane.height());
	}

	private float populateResults(float cw) {
		float x = padX();
		float y = resultsStartY;
		boolean compact = isCompact();

		String headerTitle = "Results (" + lastMatches.size() + ")";
		y = addSectionHeader(resultsContainer, y, Icons.SEED, headerTitle);

		if (isSearching()) {
			RenderedTextBlock scanning = PixelScene.renderTextBlock("Searching seeds in background...", 6);
			scanning.hardlight(COLOR_PROGRESS_FILL);
			scanning.maxWidth((int) cw);
			scanning.setPos(x, y);
			PixelScene.align(scanning);
			resultsContainer.add(scanning);
			return scanning.bottom() + 6f - resultsStartY;
		}

		if (lastMatches.isEmpty()) {
			String msg = hasSearched
					? "No seeds matched your filters. Try a larger budget or broader filter."
					: "Pick filters above and tap Search Seeds.";
			RenderedTextBlock empty = PixelScene.renderTextBlock(msg, 6);
			empty.hardlight(COLOR_MUTED);
			empty.maxWidth((int) cw);
			empty.setPos(x, y);
			PixelScene.align(empty);
			resultsContainer.add(empty);
			return empty.bottom() + 6f - resultsStartY;
		}

		for (SeedFinder.SeedMatch match : lastMatches) {
			y = addMatchCard(resultsContainer, x, y, cw, match, compact);
			y += 4f;
		}
		return y - resultsStartY;
	}

	private float addMatchCard(Component parent, float cardX, float cardY, float cardW,
							   SeedFinder.SeedMatch match, boolean compact) {
		float padL = 5f;
		float padR = 4f;
		float innerX = cardX + padL;
		float innerW = Math.max(60f, cardW - padL - padR);
		float curY = cardY + 3f;

		ColorBlock bg = new ColorBlock(cardW, 20f, COLOR_CARD_BG);
		bg.x = cardX;
		bg.y = cardY;
		parent.add(bg);

		ColorBlock stripe = new ColorBlock(2f, 20f, isRandomizerMode() ? COLOR_MODE_RAND : COLOR_MODE_CUSTOM);
		stripe.x = cardX;
		stripe.y = cardY;
		parent.add(stripe);

		ColorBlock bottomRule = new ColorBlock(cardW, 1f, COLOR_CARD_BORDER);
		bottomRule.x = cardX;
		bottomRule.y = cardY + 19f;
		parent.add(bottomRule);

		// Top row: seed code + score badge
		RenderedTextBlock scoreTxt = PixelScene.renderTextBlock("S:" + match.score, 6);
		scoreTxt.hardlight(0xFF88FFAA);
		scoreTxt.setPos(innerX + innerW - scoreTxt.width(), curY);
		PixelScene.align(scoreTxt);
		parent.add(scoreTxt);

		RenderedTextBlock codeTxt = PixelScene.renderTextBlock(match.seedCode, compact ? 7 : 8);
		codeTxt.hardlight(Window.TITLE_COLOR);
		float maxCodeW = Math.max(40f, scoreTxt.left() - innerX - 3f);
		if (codeTxt.width() > maxCodeW) {
			codeTxt.maxWidth((int) maxCodeW);
		}
		codeTxt.setPos(innerX, curY);
		PixelScene.align(codeTxt);
		parent.add(codeTxt);
		curY = Math.max(codeTxt.bottom(), scoreTxt.bottom()) + 2f;

		// Concise highlights
		String hlText = buildHighlightLine(match);
		RenderedTextBlock hlTxt = PixelScene.renderTextBlock(hlText, 6);
		hlTxt.hardlight(COLOR_DEFAULT);
		hlTxt.maxWidth((int) innerW);
		hlTxt.setPos(innerX, curY);
		PixelScene.align(hlTxt);
		parent.add(hlTxt);
		curY = hlTxt.bottom() + 3f;

		// Optional Randomizer metrics line
		if (isRandomizerMode() && (hasHungerToggle() || hasLevelSizeToggle())) {
			StringBuilder stats = new StringBuilder();
			if (hasHungerToggle()) {
				stats.append(String.format(Locale.ROOT, "Hunger %.2fx", match.avgHungerRate));
			}
			if (hasLevelSizeToggle()) {
				if (stats.length() > 0) stats.append("  |  ");
				stats.append(String.format(Locale.ROOT, "Size %.2fx", match.avgLevelSize));
			}
			RenderedTextBlock randStats = PixelScene.renderTextBlock(stats.toString(), 6);
			randStats.hardlight(COLOR_MODE_RAND);
			randStats.maxWidth((int) innerW);
			randStats.setPos(innerX, curY);
			PixelScene.align(randStats);
			parent.add(randStats);
			curY = randStats.bottom() + 3f;
		}

		// Action row: Copy | Track | Use
		float gap = 2f;
		float btnW = (innerW - gap * 2f) / 3f;
		int btnH = compact ? 15 : 16;

		StyledButton btnCopy = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Copy", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				copyToClipboard(match.seedCode);
			}
		};
		btnCopy.setRect(innerX, curY, btnW, btnH);
		parent.add(btnCopy);

		final boolean alreadyTracked = SeedTrackerStore.findBySeed(match.seed, mode) != null;
		final StyledButton btnTrack = new StyledButton(
				Chrome.Type.GREY_BUTTON_TR, alreadyTracked ? "Saved" : "Track", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				SeedEntry entry = new SeedEntry(match.seed, "", buildHighlightLine(match), mode);
				if (SeedTrackerStore.addOrUpdate(entry) != null) {
					text("Saved");
					textColor(0xFF88FFAA);
				} else {
					showModal(new WndMessage("Could not save seed to tracker."));
				}
			}
		};
		btnTrack.textColor(alreadyTracked ? 0xFF88FFAA : Window.WHITE);
		btnTrack.setRect(innerX + btnW + gap, curY, btnW, btnH);
		parent.add(btnTrack);

		StyledButton btnUse = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Use", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				cancelActiveSearch();
				if (onUseSeed != null) {
					onUseSeed.onUseSeed(match.seed, match.seedCode);
				}
				hide();
			}
		};
		btnUse.textColor(Window.TITLE_COLOR);
		btnUse.setRect(innerX + (btnW + gap) * 2f, curY, innerW - (btnW + gap) * 2f, btnH);
		parent.add(btnUse);

		curY += btnH + 3f;
		float totalH = curY - cardY;
		bg.size(cardW, totalH);
		stripe.size(2f, totalH);
		bottomRule.y = cardY + totalH - 1f;
		return cardY + totalH;
	}

	private static String buildHighlightLine(SeedFinder.SeedMatch match) {
		if (match.highlights != null && !match.highlights.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			int count = Math.min(3, match.highlights.size());
			for (int i = 0; i < count; i++) {
				if (sb.length() > 0) sb.append(" | ");
				sb.append(match.highlights.get(i));
			}
			return sb.toString();
		}
		if (match.summary != null && !match.summary.trim().isEmpty()) {
			return match.summary.trim();
		}
		return "Balanced seed roll";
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

	@Override
	public void hide() {
		cancelActiveSearch();
		super.hide();
	}

	@Override
	public void destroy() {
		windowDestroyed = true;
		cancelActiveSearch();
		btnSearch = null;
		statusLabel = null;
		progressBg = null;
		progressFill = null;
		resultsContainer = null;
		super.destroy();
	}
}
