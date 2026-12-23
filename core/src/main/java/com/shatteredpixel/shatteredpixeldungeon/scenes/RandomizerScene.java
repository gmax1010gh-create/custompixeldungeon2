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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndLeaderboard;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRandomizerPresets;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRewards;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Full-screen Randomizer Hub scene.
 *
 * Matches the modern CustomizationScene / ModificationsScene aesthetic:
 * - Dark scrim over optimized randomizer_bg.png
 * - Pinned Chaos Summary Card (accent bar, progress bar, tier label, multiplier pill, active count)
 * - Compact Action Bar (Presets, Seed, Reset) + secondary pills (Board, Rewards, Ranks)
 * - Responsive ScrollPane with SCROLL_GUTTER so scrollbars never overlap controls on 135px portrait
 * - 4 styled category cards (1-col portrait, 2-col desktop >= 280px)
 * - Instant draft persistence in SPDSettings.randomizerDraft()
 * - Sticky bottom launch CTA routing cleanly into Randomizer slots 201-205
 */
public class RandomizerScene extends PixelScene {

	private static final float SCROLL_GUTTER = 6f;

	private static final int COLOR_SCRIM = 0xAA100A1A;
	private static final int COLOR_CARD_BG = 0xCC1E1430;
	private static final int COLOR_CARD_BORDER = 0xFF3E2D5C;

	private static final int ACCENT_HERO = 0xFFFFCC44;
	private static final int ACCENT_DUNGEON = 0xFFBB77FF;
	private static final int ACCENT_ITEMS = 0xFF44DDDD;
	private static final int ACCENT_MECHANICS = 0xFFFF8855;

	private CustomRunConfig config;
	private int existingSavesCount;

	// Layout measurements cached for rebuilding options on preset/seed/reset changes
	private boolean portrait;
	private boolean twoColumn;
	private float scrollContentWidth;

	// Pinned Chaos Summary elements
	private float chaosCardRight;
	private ColorBlock chaosAccentStripe;
	private ColorBlock chaosBarBg;
	private ColorBlock chaosBarFill;
	private RenderedTextBlock chaosLabel;
	private RenderedTextBlock multiplierPill;
	private RenderedTextBlock activeCountBadge;
	private StyledButton btnSeed;

	// Dynamic dependent controls
	private CheckBox cbPreserveClassIdentity;
	private OptionSlider sliderHeroStatsIntensity;
	private RenderedTextBlock lblIntensityReadout;

	private ScrollPane scrollPane;
	private Component content;

	@Override
	public void create() {
		super.create();

		// Ensure draft loads reliably and is isolated from other modes
		loadDraftConfig();

		ArrayList<GamesInProgress.Info> savedGames = GamesInProgress.checkRange(
				GamesInProgress.RANDOMIZER_SLOT_START, GamesInProgress.RANDOMIZER_SLOT_END);
		existingSavesCount = savedGames != null ? savedGames.size() : 0;

		Camera cam = Camera.main != null ? Camera.main : uiCamera;
		int w = cam.width;
		int h = cam.height;

		RectF insets = getCommonInsets();
		float safeX = insets.left;
		float safeY = insets.top;
		float safeW = w - insets.left - insets.right;
		float safeH = h - insets.top - insets.bottom;

		portrait = safeW < 220;

		// === BACKGROUND + DARK SCRIM ===
		try {
			Image bg = new Image("interfaces/randomizer_bg.png");
			bg.scale.set(Math.max((float) w / bg.width, (float) h / bg.height));
			bg.x = (w - bg.width * bg.scale.x) / 2f;
			bg.y = (h - bg.height * bg.scale.y) / 2f;
			add(bg);
		} catch (Exception e) {
			ColorBlock fallback = new ColorBlock(w, h, 0xFF1A102B);
			add(fallback);
		}

		ColorBlock scrim = new ColorBlock(w, h, COLOR_SCRIM);
		add(scrim);

		float margin = portrait ? 5f : 12f;
		float maxW = Math.min(safeW - margin * 2f, 400f);
		float startX = safeX + (safeW - maxW) / 2f;
		twoColumn = maxW >= 280f;
		float pos = safeY + (portrait ? 4f : 7f);

		// === FIXED TOP HEADER ===
		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				onBackPressed();
			}
		};
		btnExit.setRect(safeX + safeW - 22f, safeY + 2f, 20f, 20f);
		add(btnExit);

		Image titleIcon = Icons.get(Icons.SHUFFLE);
		float maxIconH = portrait ? 12f : 15f;
		if (titleIcon.height() > maxIconH) {
			titleIcon.scale.set(maxIconH / titleIcon.height());
		}
		titleIcon.hardlight(ACCENT_DUNGEON);
		titleIcon.x = startX;
		titleIcon.y = pos + 1f;
		align(titleIcon);
		add(titleIcon);

		RenderedTextBlock title = renderTextBlock("RANDOMIZER", portrait ? 9 : 12);
		title.hardlight(Window.TITLE_COLOR);
		float titleMaxW = Math.max(50f, btnExit.left() - (titleIcon.x + titleIcon.width() + 5f) - 2f);
		if (title.width() > titleMaxW) {
			title.maxWidth((int) titleMaxW);
		}
		title.setPos(titleIcon.x + titleIcon.width() + 4f, pos + (portrait ? 2f : 1f));
		align(title);
		add(title);

		pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 4f;

		// === PINNED CHAOS SUMMARY CARD ===
		float cardH = portrait ? 30f : 28f;
		ColorBlock chaosCardBg = new ColorBlock(maxW, cardH, COLOR_CARD_BG);
		chaosCardBg.x = startX;
		chaosCardBg.y = pos;
		add(chaosCardBg);

		ColorBlock chaosBorder = new ColorBlock(maxW, 1f, COLOR_CARD_BORDER);
		chaosBorder.x = startX;
		chaosBorder.y = pos + cardH - 1f;
		add(chaosBorder);

		chaosAccentStripe = new ColorBlock(3f, cardH, ACCENT_DUNGEON);
		chaosAccentStripe.x = startX;
		chaosAccentStripe.y = pos;
		add(chaosAccentStripe);

		chaosLabel = renderTextBlock("CHAOS 0% \u2022 VANILLA", portrait ? 6 : 7);
		chaosLabel.setPos(startX + 7f, pos + 4f);
		align(chaosLabel);
		add(chaosLabel);

		chaosCardRight = startX + maxW - 5f;

		activeCountBadge = renderTextBlock("0/21 active", 6);
		activeCountBadge.hardlight(0xFFB8B0CC);
		activeCountBadge.setPos(chaosCardRight - activeCountBadge.width(), pos + 4f);
		align(activeCountBadge);
		add(activeCountBadge);

		// Chaos bar + multiplier pill row
		float barRowY = pos + (portrait ? 15f : 14f);
		multiplierPill = renderTextBlock("1.00x SCORE", 6);
		multiplierPill.hardlight(ACCENT_HERO);
		multiplierPill.setPos(chaosCardRight - multiplierPill.width(), barRowY);
		align(multiplierPill);
		add(multiplierPill);

		float barW = Math.max(30f, (multiplierPill.left() - 5f) - (startX + 7f));
		float barH = 5f;
		chaosBarBg = new ColorBlock(barW, barH, 0xFF2D2242);
		chaosBarBg.x = startX + 7f;
		chaosBarBg.y = barRowY + 1f;
		add(chaosBarBg);

		chaosBarFill = new ColorBlock(1f, barH, ACCENT_DUNGEON);
		chaosBarFill.x = startX + 7f;
		chaosBarFill.y = barRowY + 1f;
		add(chaosBarFill);

		pos += cardH + 4f;

		// === COMPACT ACTION BAR (Presets / Seed / Reset) ===
		int actH = portrait ? 17 : 18;
		int actTxt = portrait ? 6 : 7;
		float actGap = 3f;
		float actW = (maxW - actGap * 2f) / 3f;

		StyledButton btnPresets = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Presets", actTxt) {
			@Override
			protected void onClick() {
				WndCustomizationBase.showModal(new WndRandomizerPresets(config, () -> {
					saveDraft();
					rebuildOptionsAndScrollTop();
					updateSummaryCard();
				}));
			}
		};
		btnPresets.icon(scaledIcon(Icons.TALENT, 10));
		btnPresets.textColor(ACCENT_HERO);
		btnPresets.setRect(startX, pos, actW, actH);
		add(btnPresets);

		btnSeed = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Seed", actTxt) {
			@Override
			protected void onClick() {
				openSeedDialog();
			}
		};
		btnSeed.icon(scaledIcon(Icons.SEED, 10));
		btnSeed.setRect(startX + actW + actGap, pos, actW, actH);
		add(btnSeed);

		StyledButton btnReset = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Reset", actTxt) {
			@Override
			protected void onClick() {
				confirmReset();
			}
		};
		btnReset.icon(scaledIcon(Icons.REPEAT, 10));
		btnReset.setRect(startX + (actW + actGap) * 2f, pos, maxW - (actW + actGap) * 2f, actH);
		add(btnReset);

		pos += actH + 3f;

		// === SECONDARY PILLS (Board / Rewards / Achieve / Ranks) ===
		int pillH = portrait ? 14 : 15;
		int pillTxt = 6;
		float pillGap = 2f;
		float pillW = (maxW - pillGap * 3f) / 4f;

		StyledButton btnBoard = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Board", pillTxt) {
			@Override
			protected void onClick() {
				WndCustomizationBase.showModal(new WndLeaderboard(null, config.generateConfigHash()));
			}
		};
		btnBoard.icon(scaledIcon(Icons.RANKINGS, portrait ? 8 : 9));
		btnBoard.setRect(startX, pos, pillW, pillH);
		add(btnBoard);

		StyledButton btnRewards = new StyledButton(Chrome.Type.GREY_BUTTON_TR, portrait ? "Rewd" : "Rewards", pillTxt) {
			@Override
			protected void onClick() {
				WndCustomizationBase.showModal(new WndRewards());
			}
		};
		btnRewards.icon(scaledIcon(Icons.GOLD, portrait ? 8 : 9));
		btnRewards.setRect(startX + pillW + pillGap, pos, pillW, pillH);
		add(btnRewards);

		StyledButton btnAchieve = new StyledButton(Chrome.Type.GREY_BUTTON_TR, portrait ? "Achv" : "Achieve", pillTxt) {
			@Override
			protected void onClick() {
				saveDraft();
				SPDSettings.randomizerMode(true);
				AchievementsScene.returnScene = RandomizerScene.class;
				ShatteredPixelDungeon.switchNoFade(AchievementsScene.class);
			}
		};
		btnAchieve.icon(scaledIcon(Icons.BADGES, portrait ? 8 : 9));
		btnAchieve.textColor(ACCENT_HERO);
		btnAchieve.setRect(startX + (pillW + pillGap) * 2f, pos, pillW, pillH);
		add(btnAchieve);

		StyledButton btnRanks = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Ranks", pillTxt) {
			@Override
			protected void onClick() {
				saveDraft();
				SPDSettings.randomizerMode(true);
				ShatteredPixelDungeon.switchNoFade(RankingsScene.class);
			}
		};
		btnRanks.icon(scaledIcon(Icons.STATS, portrait ? 8 : 9));
		btnRanks.setRect(startX + (pillW + pillGap) * 3f, pos, maxW - (pillW + pillGap) * 3f, pillH);
		add(btnRanks);

		pos += pillH + 5f;

		// === STICKY BOTTOM CTA ===
		int bottomH = portrait ? 20 : 22;
		float bottomY = safeY + safeH - bottomH - (portrait ? 4f : 7f);

		String ctaLabel;
		if (existingSavesCount > 0) {
			ctaLabel = portrait
					? ("PLAY (" + existingSavesCount + (existingSavesCount == 1 ? " SAVE)" : " SAVES)"))
					: ("PLAY RANDOMIZER (" + existingSavesCount + (existingSavesCount == 1 ? " SAVE)" : " SAVES)"));
		} else {
			ctaLabel = portrait ? "START RANDOMIZED RUN" : "START RANDOMIZED RUN";
		}

		RedButton btnStart = new RedButton(ctaLabel, portrait ? 7 : 9) {
			@Override
			protected void onClick() {
				startRandomizedGame();
			}
		};
		btnStart.icon(Icons.get(Icons.ENTER));
		btnStart.setRect(startX, bottomY, maxW, bottomH);
		add(btnStart);

		// === SCROLLABLE CATEGORY CARDS (with SCROLL_GUTTER so thumb never overlaps) ===
		float scrollTop = pos;
		float scrollHeight = Math.max(40f, bottomY - scrollTop - 5f);
		scrollContentWidth = Math.max(96f, maxW - SCROLL_GUTTER);

		content = new Component();
		buildOptions();

		scrollPane = new ScrollPane(content);
		add(scrollPane);
		scrollPane.setRect(startX, scrollTop, maxW, scrollHeight);

		updateSummaryCard();
		fadeIn();
	}

	private void loadDraftConfig() {
		CustomRunConfig loaded = null;
		try {
			String draftJson = SPDSettings.randomizerDraft();
			if (draftJson != null && !draftJson.trim().isEmpty()) {
				loaded = CustomRunConfig.fromJson(draftJson);
			}
		} catch (Exception ignored) {
		}

		if (loaded == null) {
			loaded = new CustomRunConfig();
		}
		if (loaded.randomization == null) {
			loaded.randomization = new CustomRunConfig.RandomizationModifiers();
		}
		loaded.isRandomizerRun = true;
		config = loaded;
	}

	private void saveDraft() {
		if (config == null) return;
		if (config.randomization == null) {
			config.randomization = new CustomRunConfig.RandomizationModifiers();
		}
		config.isRandomizerRun = true;
		try {
			SPDSettings.randomizerDraft(config.toJson());
		} catch (Exception ignored) {
		}
	}

	@Override
	protected void onBackPressed() {
		saveDraft();
		SPDSettings.randomizerMode(false);
		Dungeon.clearRandomizerState();
		ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
	}

	private void rebuildOptionsAndScrollTop() {
		buildOptions();
		if (scrollPane != null) {
			scrollPane.scrollTo(0, 0);
			scrollPane.giveScrollPriority();
		}
	}

	private void buildOptions() {
		content.clear();
		float y = 1f;

		if (twoColumn) {
			float colGap = 6f;
			float colW = (scrollContentWidth - colGap) / 2f;

			// Row 1: Hero | Dungeon & Enemies
			Component heroCard = buildHeroCard(colW);
			Component dungeonCard = buildDungeonCard(colW);
			heroCard.setPos(0, y);
			dungeonCard.setPos(colW + colGap, y);
			content.add(heroCard);
			content.add(dungeonCard);
			y += Math.max(heroCard.height(), dungeonCard.height()) + 6f;

			// Row 2: Items & Economy | Mechanics & Audio
			Component itemsCard = buildItemsCard(colW);
			Component mechCard = buildMechanicsCard(colW);
			itemsCard.setPos(0, y);
			mechCard.setPos(colW + colGap, y);
			content.add(itemsCard);
			content.add(mechCard);
			y += Math.max(itemsCard.height(), mechCard.height()) + 6f;
		} else {
			float colW = scrollContentWidth;

			Component heroCard = buildHeroCard(colW);
			heroCard.setPos(0, y);
			content.add(heroCard);
			y += heroCard.height() + 5f;

			Component dungeonCard = buildDungeonCard(colW);
			dungeonCard.setPos(0, y);
			content.add(dungeonCard);
			y += dungeonCard.height() + 5f;

			Component itemsCard = buildItemsCard(colW);
			itemsCard.setPos(0, y);
			content.add(itemsCard);
			y += itemsCard.height() + 5f;

			Component mechCard = buildMechanicsCard(colW);
			mechCard.setPos(0, y);
			content.add(mechCard);
			y += mechCard.height() + 5f;
		}

		// Sync dependent enabled/dimmed states
		syncDependentControls();

		content.setSize(scrollContentWidth + SCROLL_GUTTER, y + 2f);
	}

	private Component buildHeroCard(float cardW) {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		CardBuilder b = new CardBuilder(cardW, ACCENT_HERO, Icons.DEPTH, "HERO",
				"Class, starting loadout, talents & stats");

		b.addToggle("Random Hero Class", rand.randomHeroClass,
				"Assigns a random hero class when starting the run.",
				v -> { rand.randomHeroClass = v; onOptionChanged(); });

		b.addToggle("Random Starting Gear", rand.randomStartingGear,
				"Replaces starting weapon, armor, and items with randomized gear.",
				v -> {
					rand.randomStartingGear = v;
					syncDependentControls();
					onOptionChanged();
				});

		cbPreserveClassIdentity = b.addToggle("Preserve Class Identity", rand.preserveClassIdentity,
				"Keeps signature class items (Seal, Bow, Staff, Cloak, Rapier, Tome) when randomizing starting gear.",
				v -> { rand.preserveClassIdentity = v; onOptionChanged(); });

		b.addToggle("Random Talent Tree", rand.randomTalentTree,
				"Shuffles talents within each tier across hero classes.",
				v -> { rand.randomTalentTree = v; onOptionChanged(); });

		b.addToggle("Random Hero Stats", rand.randomHeroStats,
				"Randomizes hero stats each run/floor according to Stat Intensity.",
				v -> {
					rand.randomHeroStats = v;
					syncDependentControls();
					onOptionChanged();
				});

		int initIntensity = Math.max(1, Math.min(3, rand.randomHeroStatsIntensity));
		lblIntensityReadout = b.addSliderHeader("Stat Intensity", formatIntensity(initIntensity),
				"Controls how strongly Random Hero Stats can swing (Low / Med / High).");

		sliderHeroStatsIntensity = new OptionSlider("", "Low", "High", 1, 3, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				config.randomization.randomHeroStatsIntensity = getSelectedValue();
				lblIntensityReadout.text(formatIntensity(getSelectedValue()));
				b.alignReadout(lblIntensityReadout);
				onOptionChanged();
			}
		};
		sliderHeroStatsIntensity.setLiveValueListener(v -> {
			lblIntensityReadout.text(formatIntensity(v));
			b.alignReadout(lblIntensityReadout);
		});
		sliderHeroStatsIntensity.setSelectedValue(initIntensity);
		b.addSliderBody(sliderHeroStatsIntensity);

		return b.build();
	}

	private Component buildDungeonCard(float cardW) {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		CardBuilder b = new CardBuilder(cardW, ACCENT_DUNGEON, Icons.STAIRS, "DUNGEON & ENEMIES",
				"Biomes, spawns, champions, bosses & size");

		b.addToggle("Random Floor Themes", rand.randomFloorThemes,
				"Cohesively shuffles floor tiles, water textures, room painters, and music themes.",
				v -> { rand.randomFloorThemes = v; onOptionChanged(); });

		b.addToggle("Random Enemy Spawns", rand.randomEnemySpawns,
				"Replaces floor enemy pools with randomized concrete SPD v4.0.4 monsters.",
				v -> { rand.randomEnemySpawns = v; onOptionChanged(); });

		b.addToggle("Champion & Rare Mobs", rand.randomChampionEnemies,
				"Mixes in rare variant enemies and champion affixes across the dungeon.",
				v -> { rand.randomChampionEnemies = v; onOptionChanged(); });

		b.addToggle("Random Boss Encounters", rand.randomBossEncounters,
				"Shuffles boss encounter order with dynamic floor-appropriate stat scaling.",
				v -> { rand.randomBossEncounters = v; onOptionChanged(); });

		b.addToggle("Random Traps & Hazards", rand.randomTraps,
				"Shuffles trap types and hazards across depths.",
				v -> { rand.randomTraps = v; onOptionChanged(); });

		float clampedSize = Math.max(0.6f, Math.min(2.0f, rand.randomLevelSizes));
		int initSizeIdx = Math.max(6, Math.min(20, Math.round(clampedSize * 10f)));
		RenderedTextBlock sizeReadout = b.addSliderHeader("Level Size",
				formatMultiplier(initSizeIdx / 10f),
				"Scales dungeon floor size from compact (0.6x) to sprawling (2.0x). 1.0x is normal.");

		OptionSlider sliderSize = new OptionSlider("", "0.6x", "2.0x", 6, 20, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				float val = getSelectedValue() / 10f;
				config.randomization.randomLevelSizes = val;
				sizeReadout.text(formatMultiplier(val));
				sizeReadout.hardlight(Math.abs(val - 1.0f) > 0.05f ? 0xFFFFCC44 : 0xFFCCCCCC);
				b.alignReadout(sizeReadout);
				onOptionChanged();
			}
		};
		sliderSize.setLiveValueListener(v -> {
			float val = v / 10f;
			sizeReadout.text(formatMultiplier(val));
			sizeReadout.hardlight(Math.abs(val - 1.0f) > 0.05f ? 0xFFFFCC44 : 0xFFCCCCCC);
			b.alignReadout(sizeReadout);
		});
		sliderSize.setSelectedValue(initSizeIdx);
		b.addSliderBody(sliderSize);

		return b.build();
	}

	private Component buildItemsCard(float cardW) {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		CardBuilder b = new CardBuilder(cardW, ACCENT_ITEMS, Icons.BACKPACK_LRG, "ITEMS & ECONOMY",
				"Drops, enchants, pools & shopkeepers");

		b.addToggle("Random Drop Tables", rand.randomDropTables,
				"Loot drops draw from randomized item pools and tiers.",
				v -> { rand.randomDropTables = v; onOptionChanged(); });

		b.addToggle("Random Enchants/Glyphs", rand.randomEnchantsGlyphs,
				"Applies randomized enchantments, glyphs, or occasional curses to gear.",
				v -> { rand.randomEnchantsGlyphs = v; onOptionChanged(); });

		b.addToggle("Shuffle Consumables", rand.shuffleConsumableEffects,
				"Shuffles potion and scroll effects across the run.",
				v -> { rand.shuffleConsumableEffects = v; onOptionChanged(); });

		b.addToggle("Shuffle Artifacts", rand.shuffleArtifacts,
				"Randomizes artifact spawn order and discovery pool.",
				v -> { rand.shuffleArtifacts = v; onOptionChanged(); });

		b.addToggle("Shuffle Rings", rand.shuffleRings,
				"Randomizes ring generation pool throughout the dungeon.",
				v -> { rand.shuffleRings = v; onOptionChanged(); });

		b.addToggle("Shuffle Weapon Types", rand.shuffleWeaponTypes,
				"Randomizes melee weapon types across tiers.",
				v -> { rand.shuffleWeaponTypes = v; onOptionChanged(); });

		b.addToggle("Random Shop Inventory", rand.randomShopInventory,
				"Shopkeepers stock randomized exotic wares and rare items.",
				v -> { rand.randomShopInventory = v; onOptionChanged(); });

		return b.build();
	}

	private Component buildMechanicsCard(float cardW) {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		CardBuilder b = new CardBuilder(cardW, ACCENT_MECHANICS, Icons.AUDIO, "MECHANICS & AUDIO",
				"Music, hunger rate & surprise events");

		b.addToggle("Random Music Tracks", rand.randomMusicTracks,
				"Shuffles looping background music tracks across dungeon biomes.",
				v -> { rand.randomMusicTracks = v; onOptionChanged(); });

		float clampedHunger = Math.max(0.0f, Math.min(3.0f, rand.randomHungerRate));
		int initHungerIdx = Math.max(0, Math.min(30, Math.round(clampedHunger * 10f)));
		RenderedTextBlock hungerReadout = b.addSliderHeader("Hunger Rate",
				formatHunger(initHungerIdx / 10f),
				"Scales hunger drain from 0.0x (Off) to 3.0x (Starving). 1.0x is normal.");

		OptionSlider sliderHunger = new OptionSlider("", "Off", "3.0x", 0, 30, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				float val = getSelectedValue() / 10f;
				config.randomization.randomHungerRate = val;
				hungerReadout.text(formatHunger(val));
				hungerReadout.hardlight(Math.abs(val - 1.0f) > 0.05f ? 0xFFFFCC44 : 0xFFCCCCCC);
				b.alignReadout(hungerReadout);
				onOptionChanged();
			}
		};
		sliderHunger.setLiveValueListener(v -> {
			float val = v / 10f;
			hungerReadout.text(formatHunger(val));
			hungerReadout.hardlight(Math.abs(val - 1.0f) > 0.05f ? 0xFFFFCC44 : 0xFFCCCCCC);
			b.alignReadout(hungerReadout);
		});
		sliderHunger.setSelectedValue(initHungerIdx);
		b.addSliderBody(sliderHunger);

		int initSurprise = Math.max(0, Math.min(4, rand.randomSurpriseEvents));
		RenderedTextBlock surpriseReadout = b.addSliderHeader("Surprise Events",
				formatSurprise(initSurprise),
				"Random turn-based dungeon events: Off, Rare, Moderate, Frequent, or Constant.");

		OptionSlider sliderSurprise = new OptionSlider("", "Off", "Const", 0, 4, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				config.randomization.randomSurpriseEvents = getSelectedValue();
				surpriseReadout.text(formatSurprise(getSelectedValue()));
				surpriseReadout.hardlight(getSelectedValue() > 0 ? 0xFFFFCC44 : 0xFFCCCCCC);
				b.alignReadout(surpriseReadout);
				onOptionChanged();
			}
		};
		sliderSurprise.setLiveValueListener(v -> {
			surpriseReadout.text(formatSurprise(v));
			surpriseReadout.hardlight(v > 0 ? 0xFFFFCC44 : 0xFFCCCCCC);
			b.alignReadout(surpriseReadout);
		});
		sliderSurprise.setSelectedValue(initSurprise);
		b.addSliderBody(sliderSurprise);

		return b.build();
	}

	private void syncDependentControls() {
		CustomRunConfig.RandomizationModifiers rand = config.randomization;

		if (cbPreserveClassIdentity != null) {
			boolean gearOn = rand.randomStartingGear;
			cbPreserveClassIdentity.enable(gearOn);
			cbPreserveClassIdentity.alpha(gearOn ? 1.0f : 0.45f);
		}
		if (sliderHeroStatsIntensity != null) {
			boolean statsOn = rand.randomHeroStats;
			sliderHeroStatsIntensity.enable(statsOn);
			if (lblIntensityReadout != null) {
				lblIntensityReadout.hardlight(statsOn ? 0xFFFFCC44 : 0xFF777788);
			}
		}
	}

	private void onOptionChanged() {
		saveDraft();
		updateSummaryCard();
	}

	private void updateSummaryCard() {
		if (config == null || config.randomization == null) return;
		CustomRunConfig.RandomizationModifiers rand = config.randomization;

		int chaosPct = Math.max(0, Math.min(100, rand.getChaosPercentage()));
		String tierName = rand.getChaosTierName();
		int tierColor = rand.getChaosTierColor();
		float mult = CustomRunScoring.getRandomizationMultiplier(config);
		int activeCount = rand.getActiveCount();
		int totalCount = rand.getTotalOptionCount();

		chaosAccentStripe.color(tierColor);
		chaosBarFill.color(tierColor);
		chaosBarFill.size(Math.max(1f, chaosBarBg.width() * (chaosPct / 100f)), chaosBarFill.height());

		chaosLabel.text("CHAOS " + chaosPct + "% \u2022 " + tierName);
		chaosLabel.hardlight(tierColor);
		align(chaosLabel);

		activeCountBadge.text(activeCount + "/" + totalCount + (portrait ? "" : " active"));
		activeCountBadge.setPos(chaosCardRight - activeCountBadge.width(), chaosLabel.top());
		align(activeCountBadge);

		multiplierPill.text(String.format(Locale.ROOT, "%.2fx SCORE", mult));
		multiplierPill.hardlight(mult > 1.01f ? ACCENT_HERO : 0xFFCCCCCC);
		multiplierPill.setPos(chaosCardRight - multiplierPill.width(), chaosBarBg.y - 1f);
		align(multiplierPill);

		float maxBarW = Math.max(24f, (multiplierPill.left() - 5f) - chaosBarBg.x);
		chaosBarBg.size(maxBarW, chaosBarBg.height());
		chaosBarFill.size(Math.max(1f, maxBarW * (chaosPct / 100f)), chaosBarFill.height());

		// Keep Seed button reflecting lock/custom seed state
		if (btnSeed != null) {
			boolean hasSeed = rand.customSeedText != null && !rand.customSeedText.trim().isEmpty();
			if (rand.lockSeed && hasSeed) {
				String s = rand.customSeedText.trim();
				btnSeed.text(portrait ? "Locked" : ("Seed: " + (s.length() > 7 ? s.substring(0, 7) : s)));
				btnSeed.textColor(0xFF99EEFF);
			} else if (hasSeed) {
				btnSeed.text(portrait ? "Seed*" : "Custom Seed");
				btnSeed.textColor(0xFF88FFAA);
			} else {
				btnSeed.text("Seed");
				btnSeed.textColor(Window.WHITE);
			}
		}
	}

	private void openSeedDialog() {
		final CustomRunConfig.RandomizationModifiers rand = config.randomization;
		String curSeed = rand.customSeedText != null ? rand.customSeedText.trim() : "";
		String seedDesc = curSeed.isEmpty() ? "(random each run)" : curSeed;
		String body = "Current seed: " + seedDesc
				+ "\nLock Seed: " + (rand.lockSeed ? "ON" : "OFF");

		WndCustomizationBase.showModal(new WndOptions(
				Icons.get(Icons.SEED),
				"Randomizer Seed",
				body,
				"Enter Custom Seed",
				"Generate Random Seed",
				rand.lockSeed ? "Unlock Seed" : "Lock Seed",
				"Clear Seed") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					WndCustomizationBase.showModal(new WndTextInput(
							"Custom Seed",
							"Enter a seed phrase or code (e.g. ABC-DEF-GHJ).",
							curSeed,
							20,
							false,
							"Set",
							"Cancel") {
						@Override
						public void onSelect(boolean positive, String text) {
							if (!positive) return;
							String formatted = DungeonSeed.formatText(text);
							long parsed = DungeonSeed.convertFromText(formatted);
							if (parsed != -1) {
								rand.customSeedText = formatted;
								rand.lockSeed = true;
								config.configSeed = parsed;
								onOptionChanged();
							} else {
								WndCustomizationBase.showModal(new WndMessage("Invalid seed text."));
							}
						}
					});
				} else if (index == 1) {
					long newSeed = DungeonSeed.randomSeed();
					rand.customSeedText = DungeonSeed.convertToCode(newSeed);
					rand.lockSeed = true;
					config.configSeed = newSeed;
					onOptionChanged();
					WndCustomizationBase.showModal(new WndMessage("Locked random seed:\n" + rand.customSeedText));
				} else if (index == 2) {
					rand.lockSeed = !rand.lockSeed;
					if (rand.lockSeed && (rand.customSeedText == null || rand.customSeedText.trim().isEmpty())) {
						long newSeed = DungeonSeed.randomSeed();
						rand.customSeedText = DungeonSeed.convertToCode(newSeed);
						config.configSeed = newSeed;
					}
					onOptionChanged();
				} else if (index == 3) {
					rand.customSeedText = "";
					rand.lockSeed = false;
					config.configSeed = 0;
					onOptionChanged();
				}
			}
		});
	}

	private void confirmReset() {
		if (config.randomization.getActiveCount() == 0
				&& (config.randomization.customSeedText == null || config.randomization.customSeedText.isEmpty())) {
			return;
		}
		WndCustomizationBase.showModal(new WndOptions(
				Icons.get(Icons.WARNING),
				"Reset Randomizer?",
				"Reset all randomization options, sliders, and seed back to defaults?",
				"Reset Defaults",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					config.randomization.resetToDefaults();
					config.configSeed = 0;
					saveDraft();
					rebuildOptionsAndScrollTop();
					updateSummaryCard();
				}
			}
		});
	}

	private void startRandomizedGame() {
		config.isRandomizerRun = true;
		saveDraft();

		SPDSettings.randomizerMode(true);
		GamesInProgress.clearCache();

		// Honor configured custom/locked seed before HeroSelectScene initializes the run
		String seedText = config.randomization.customSeedText;
		if (seedText != null && !seedText.trim().isEmpty()) {
			long parsed = DungeonSeed.convertFromText(DungeonSeed.formatText(seedText));
			if (parsed != -1) {
				config.configSeed = parsed;
				SPDSettings.customSeed(DungeonSeed.formatText(seedText));
			}
		} else {
			SPDSettings.customSeed("");
		}

		Dungeon.customRunConfig = config;

		ArrayList<GamesInProgress.Info> randomizerGames = GamesInProgress.checkRange(
				GamesInProgress.RANDOMIZER_SLOT_START, GamesInProgress.RANDOMIZER_SLOT_END);

		if (randomizerGames != null && !randomizerGames.isEmpty()) {
			ShatteredPixelDungeon.switchNoFade(StartScene.class);
		} else {
			GamesInProgress.curSlot = GamesInProgress.RANDOMIZER_SLOT_START;
			GamesInProgress.selectedClass = null;
			ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
		}
	}

	private static String formatIntensity(int v) {
		switch (v) {
			case 1: return "Low";
			case 2: return "Med";
			case 3: return "High";
			default: return "Med";
		}
	}

	private static String formatMultiplier(float v) {
		return String.format(Locale.ROOT, "%.1fx", v);
	}

	private static String formatHunger(float v) {
		if (v <= 0.01f) return "Off";
		if (Math.abs(v - 1.0f) < 0.05f) return "1.0x";
		return String.format(Locale.ROOT, "%.1fx", v);
	}

	private static String formatSurprise(int v) {
		switch (v) {
			case 0: return "Off";
			case 1: return "Rare";
			case 2: return "Moderate";
			case 3: return "Frequent";
			case 4: return "Constant";
			default: return "Off";
		}
	}

	private static Image scaledIcon(Icons iconType, float maxSize) {
		Image img = Icons.get(iconType);
		float maxDim = Math.max(img.width(), img.height());
		if (maxDim > maxSize) {
			img.scale.set(maxSize / maxDim);
		}
		return img;
	}

	private interface BoolListener {
		void onChange(boolean value);
	}

	/**
	 * Lightweight styled category card builder matching CustomizationScene aesthetics.
	 */
	private class CardBuilder {
		private final Component card;
		private final ColorBlock bg;
		private final ColorBlock accent;
		private final ColorBlock bottomBorder;
		private final float cardW;
		private final float innerX = 6f;
		private final float innerW;
		private float y;

		CardBuilder(float cardW, int accentColor, Icons iconType, String title, String subtitle) {
			this.cardW = cardW;
			this.innerW = Math.max(60f, cardW - 10f);
			this.card = new Component();

			this.bg = new ColorBlock(cardW, 20f, COLOR_CARD_BG);
			card.add(bg);

			this.bottomBorder = new ColorBlock(cardW, 1f, COLOR_CARD_BORDER);
			card.add(bottomBorder);

			this.accent = new ColorBlock(3f, 20f, accentColor);
			card.add(accent);

			float tx = innerX;
			y = 5f;
			if (iconType != null) {
				Image ic = scaledIcon(iconType, 10f);
				ic.hardlight(accentColor);
				ic.x = tx;
				ic.y = y;
				align(ic);
				card.add(ic);
				tx += ic.width() + 3f;
			}

			RenderedTextBlock titleTxt = renderTextBlock(title, portrait ? 7 : 8);
			titleTxt.hardlight(accentColor);
			float maxTitleW = Math.max(30f, cardW - tx - 4f);
			if (titleTxt.width() > maxTitleW) titleTxt.maxWidth((int) maxTitleW);
			titleTxt.setPos(tx, y + 1f);
			align(titleTxt);
			card.add(titleTxt);
			y = titleTxt.bottom() + 1f;

			if (subtitle != null && !subtitle.isEmpty()) {
				RenderedTextBlock subTxt = renderTextBlock(subtitle, 5);
				subTxt.hardlight(0xFF9B92B0);
				subTxt.maxWidth((int) innerW);
				subTxt.setPos(innerX, y);
				align(subTxt);
				card.add(subTxt);
				y = subTxt.bottom() + 4f;
			} else {
				y += 3f;
			}

			ColorBlock divider = new ColorBlock(innerW, 1f, 0x44FFFFFF);
			divider.x = innerX;
			divider.y = y;
			card.add(divider);
			y += 4f;
		}

		CheckBox addToggle(String label, boolean initial, String tooltip, BoolListener listener) {
			float infoSz = 13f;
			float cbW = Math.max(46f, innerW - infoSz - 2f);
			float cbH = portrait ? 15f : 16f;

			CheckBox cb = new CheckBox(label) {
				@Override
				protected void onClick() {
					super.onClick();
					textColor(checked() ? ACCENT_HERO : Window.WHITE);
					if (listener != null) listener.onChange(checked());
				}
			};
			cb.checked(initial);
			cb.textColor(initial ? ACCENT_HERO : Window.WHITE);
			cb.setRect(innerX, y, cbW, cbH);
			card.add(cb);

			IconButton infoBtn = makeInfoButton(label, tooltip);
			infoBtn.setRect(innerX + innerW - infoSz, y + (cbH - infoSz) / 2f, infoSz, infoSz);
			card.add(infoBtn);

			y += cbH + 3f;
			return cb;
		}

		RenderedTextBlock addSliderHeader(String label, String initialReadout, String tooltip) {
			RenderedTextBlock readout = renderTextBlock(initialReadout, 6);
			readout.hardlight(ACCENT_HERO);
			card.add(readout);

			IconButton infoBtn = makeInfoButton(label, tooltip);
			float infoW = 12f;

			RenderedTextBlock lbl = renderTextBlock(label, 6);
			lbl.hardlight(0xFFE0DAEE);
			float maxLblW = Math.max(30f, innerW - infoW - 32f);
			if (lbl.width() > maxLblW) lbl.maxWidth((int) maxLblW);
			lbl.setPos(innerX, y + 1f);
			align(lbl);
			card.add(lbl);

			infoBtn.setRect(lbl.right() + 2f, y + (lbl.height() - 11f) / 2f, infoW, 12f);
			card.add(infoBtn);

			readout.setPos(innerX + innerW - readout.width(), y + 1f);
			align(readout);

			y = Math.max(lbl.bottom(), infoBtn.bottom()) + 2f;
			return readout;
		}

		void alignReadout(RenderedTextBlock readout) {
			readout.setPos(innerX + innerW - readout.width(), readout.top());
			align(readout);
		}

		void addSliderBody(OptionSlider slider) {
			float sliderH = portrait ? 17f : 17f;
			slider.setRect(innerX, y, innerW, sliderH);
			card.add(slider);
			y += sliderH + 4f;
		}

		Component build() {
			float totalH = y + 3f;
			bg.size(cardW, totalH);
			accent.size(3f, totalH);
			bottomBorder.x = 0;
			bottomBorder.y = totalH - 1f;
			bottomBorder.size(cardW, 1f);
			card.setSize(cardW, totalH);
			return card;
		}

		private IconButton makeInfoButton(String title, String tooltip) {
			Image ic = scaledIcon(Icons.INFO, 9f);
			ic.hardlight(0xFF9999CC);
			return new IconButton(ic) {
				@Override
				protected void onClick() {
					super.onClick();
					WndCustomizationBase.showModal(new WndTitledMessage(
							Icons.get(Icons.INFO), title, tooltip));
				}

				@Override
				protected String hoverText() {
					return tooltip;
				}
			};
		}
	}
}
