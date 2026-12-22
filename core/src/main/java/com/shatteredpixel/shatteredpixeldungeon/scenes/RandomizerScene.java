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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.RandomizationCoordinator;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * Full-screen scene for configuring randomization options.
 * 
 * Features:
 * - Scrollable list of all randomization options (no tabs)
 * - Chaos meter showing randomization level
 * - Working preset buttons (Mild/Moderate/Wild/Maximum)
 * - "Start Randomized Game" button
 */
public class RandomizerScene extends PixelScene {

    // The config being edited
    private CustomRunConfig config;

    // UI Elements
    private RenderedTextBlock chaosLabel;
    private float contentRight;
    private ColorBlock chaosMeterBg;
    private ColorBlock chaosMeterFill;

    // Checkboxes for all options
    private CheckBox cbRandomHeroClass;
    private CheckBox cbRandomStartingGear;
    private CheckBox cbRandomTalentTree;
    private CheckBox cbRandomHeroStats;
    private OptionSlider sliderHeroStatsIntensity;

    private CheckBox cbRandomFloorThemes;
    private CheckBox cbRandomEnemySpawns;
    private CheckBox cbRandomBossEncounters;
    private OptionSlider sliderLevelSizes;

    private CheckBox cbRandomDropTables;
    private CheckBox cbRandomEnchantsGlyphs;
    private CheckBox cbShuffleConsumableEffects;
    private CheckBox cbShuffleArtifacts;
    private CheckBox cbShuffleRings;
    private CheckBox cbShuffleWeaponTypes;

    private CheckBox cbRandomMusicTracks;
    private OptionSlider sliderHungerRate;
    private OptionSlider sliderSurpriseEvents;

    private ScrollPane scrollPane;
    private Component content;

    @Override
    public void create() {
        super.create();

        // Initialize or get config
        config = Dungeon.customRunConfig;
        if (config == null) {
            config = new CustomRunConfig();
        }
        if (config.randomization == null) {
            config.randomization = new CustomRunConfig.RandomizationModifiers();
        }

        // Use uiCamera if Camera.main is null
        Camera cam = Camera.main != null ? Camera.main : uiCamera;
        int w = cam.width;
        int h = cam.height;

        com.watabou.utils.RectF insets = getCommonInsets();
        float safeX = insets.left;
        float safeY = insets.top;
        float safeW = w - insets.left - insets.right;
        float safeH = h - insets.top - insets.bottom;

        // Try to load background image
        try {
            Image background = new Image("interfaces/randomizer_bg.png");
            background.scale.set(
                    Math.max((float) w / background.width, (float) h / background.height));
            background.x = (w - background.width * background.scale.x) / 2f;
            background.y = (h - background.height * background.scale.y) / 2f;
            background.alpha(0.25f);
            add(background);
        } catch (Exception e) {
            // Background not found - use color fallback
            ColorBlock bg = new ColorBlock(w, h, 0xFF2a1a3e);
            add(bg);
        }

        boolean portrait = safeW < 220;
        int margin = portrait ? 6 : 12;
        int contentWidth = (int) Math.min(safeW - margin * 2, 340);
        float startX = safeX + (safeW - contentWidth) / 2f;
        contentRight = startX + contentWidth;

        // === EXIT BUTTON (compact 20x20, inset-safe) ===
        ExitButton btnExit = new ExitButton() {
            @Override
            protected void onClick() {
                onBackPressed();
            }
        };
        btnExit.setRect(safeX + safeW - 22f, safeY + 2f, 20f, 20f);
        add(btnExit);

        // === TITLE ===
        float pos = safeY + (portrait ? 4 : 8);

        Image titleIcon = Icons.get(Icons.CHALLENGE_COLOR);
        if (portrait && titleIcon.height() > 12) {
            titleIcon.scale.set(12f / titleIcon.height());
        }
        titleIcon.x = startX;
        titleIcon.y = pos + 1;
        align(titleIcon);
        add(titleIcon);

        RenderedTextBlock title = renderTextBlock("RANDOMIZER", portrait ? 9 : 12);
        title.hardlight(0xFFCC00);
        float titleMaxW = Math.max(60f, btnExit.left() - (titleIcon.x + titleIcon.width() + 5f) - 2f);
        if (title.width() > titleMaxW) {
            title.maxWidth((int) titleMaxW);
        }
        title.setPos(titleIcon.x + titleIcon.width() + 4, pos + (portrait ? 2 : 1));
        align(title);
        add(title);
        pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 6;

        // === CHAOS METER ===
        RenderedTextBlock chaosTitle = renderTextBlock("Chaos Level:", portrait ? 7 : 8);
        chaosTitle.hardlight(0xCCCCCC);
        chaosTitle.setPos(startX, pos);
        add(chaosTitle);

        chaosLabel = renderTextBlock("0%", portrait ? 7 : 8);
        chaosLabel.hardlight(0x44FF44);
        chaosLabel.setPos(contentRight - chaosLabel.width(), pos);
        add(chaosLabel);
        pos = Math.max(chaosTitle.bottom(), chaosLabel.bottom()) + 2;

        int meterWidth = contentWidth;
        int meterHeight = 7;
        chaosMeterBg = new ColorBlock(meterWidth, meterHeight, 0xFF333333);
        chaosMeterBg.x = startX;
        chaosMeterBg.y = pos;
        add(chaosMeterBg);

        chaosMeterFill = new ColorBlock(1, meterHeight, 0xFF44FF44);
        chaosMeterFill.x = startX;
        chaosMeterFill.y = pos;
        add(chaosMeterFill);
        pos += meterHeight + 6;

        // === PRESET BUTTONS (2x2 on portrait, 4x1 on landscape/desktop) ===
        String[] presetLabels = { "Mild", "Moderate", "Wild", "Maximum" };
        int presetCols = portrait ? 2 : 4;
        float presetGap = 3f;
        float presetBtnWidth = (contentWidth - presetGap * (presetCols - 1)) / presetCols;
        int presetBtnHeight = portrait ? 16 : 18;
        int presetTextSize = portrait ? 7 : 8;

        for (int i = 0; i < presetLabels.length; i++) {
            final int level = i;
            int col = i % presetCols;
            int row = i / presetCols;
            StyledButton btnPreset = new StyledButton(Chrome.Type.GREY_BUTTON_TR, presetLabels[i], presetTextSize) {
                @Override
                protected void onClick() {
                    applyPreset(level);
                }
            };
            btnPreset.setRect(
                    startX + col * (presetBtnWidth + presetGap),
                    pos + row * (presetBtnHeight + presetGap),
                    presetBtnWidth,
                    presetBtnHeight);
            add(btnPreset);
        }
        int presetRows = (presetLabels.length + presetCols - 1) / presetCols;
        pos += presetRows * presetBtnHeight + (presetRows - 1) * presetGap + 6;

        // === SCROLLABLE OPTIONS AREA ===
        float scrollStartY = pos;
        int bottomHeight = portrait ? 20 : 22;
        int bottomSpacing = portrait ? 4 : 8;
        float bottomY = safeY + safeH - bottomHeight - bottomSpacing;
        float scrollHeight = Math.max(40f, bottomY - scrollStartY - 4);

        content = new Component();
        buildOptions(contentWidth);

        scrollPane = new ScrollPane(content);
        add(scrollPane);
        scrollPane.setRect(startX, scrollStartY, contentWidth, scrollHeight);

        // === BOTTOM BUTTON ===
        RedButton btnStart = new RedButton(portrait ? "START RANDOM RUN" : "START RANDOMIZED GAME", portrait ? 7 : 9) {
            @Override
            protected void onClick() {
                startRandomizedGame();
            }
        };
        btnStart.icon(Icons.get(Icons.ENTER));
        btnStart.setRect(startX, bottomY, contentWidth, bottomHeight);
        add(btnStart);

        // Initial chaos meter update
        updateChaosMeter();

        fadeIn();
    }

    @Override
    protected void onBackPressed() {
        SPDSettings.randomizerMode(false);
        ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
    }

    private void buildOptions(int width) {
        content.clear();
        float pos = 0;
        int checkHeight = 16;
        int sliderHeight = 24;
        int sectionGap = 12;
        int itemGap = 4;

        CustomRunConfig.RandomizationModifiers rand = config.randomization;

        // === HERO SECTION ===
        pos = addSectionHeader("HERO", pos, width);

        cbRandomHeroClass = new CheckBox("Random Starting Class") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomHeroClass = checked();
                updateChaosMeter();
            }
        };
        cbRandomHeroClass.checked(rand.randomHeroClass);
        cbRandomHeroClass.setRect(0, pos, width, checkHeight);
        content.add(cbRandomHeroClass);
        pos += checkHeight + itemGap;

        cbRandomStartingGear = new CheckBox("Random Starting Gear") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomStartingGear = checked();
                updateChaosMeter();
            }
        };
        cbRandomStartingGear.checked(rand.randomStartingGear);
        cbRandomStartingGear.setRect(0, pos, width, checkHeight);
        content.add(cbRandomStartingGear);
        pos += checkHeight + itemGap;

        cbRandomTalentTree = new CheckBox("Random Talent Tree") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomTalentTree = checked();
                updateChaosMeter();
            }
        };
        cbRandomTalentTree.checked(rand.randomTalentTree);
        cbRandomTalentTree.setRect(0, pos, width, checkHeight);
        content.add(cbRandomTalentTree);
        pos += checkHeight + itemGap;

        cbRandomHeroStats = new CheckBox("Per-Floor Stat Variance") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomHeroStats = checked();
                updateChaosMeter();
            }
        };
        cbRandomHeroStats.checked(rand.randomHeroStats);
        cbRandomHeroStats.setRect(0, pos, width, checkHeight);
        content.add(cbRandomHeroStats);
        pos += checkHeight + itemGap;

        sliderHeroStatsIntensity = new OptionSlider("Stat Intensity", "Low", "High", 0, 2,
                v -> v == 0 ? "Low" : (v == 1 ? "Medium" : "High")) {
            @Override
            protected void onChange() {
                config.randomization.randomHeroStatsIntensity = getSelectedValue();
                updateChaosMeter();
            }
        };
        sliderHeroStatsIntensity.setSelectedValue(rand.randomHeroStatsIntensity);
        sliderHeroStatsIntensity.setRect(0, pos, width, sliderHeight);
        content.add(sliderHeroStatsIntensity);
        pos += sliderHeight + sectionGap;

        // === DUNGEON SECTION ===
        pos = addSectionHeader("DUNGEON", pos, width);

        cbRandomFloorThemes = new CheckBox("Random Floor Themes") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomFloorThemes = checked();
                updateChaosMeter();
            }
        };
        cbRandomFloorThemes.checked(rand.randomFloorThemes);
        cbRandomFloorThemes.setRect(0, pos, width, checkHeight);
        content.add(cbRandomFloorThemes);
        pos += checkHeight + itemGap;

        cbRandomEnemySpawns = new CheckBox("Random Enemy Spawns") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomEnemySpawns = checked();
                updateChaosMeter();
            }
        };
        cbRandomEnemySpawns.checked(rand.randomEnemySpawns);
        cbRandomEnemySpawns.setRect(0, pos, width, checkHeight);
        content.add(cbRandomEnemySpawns);
        pos += checkHeight + itemGap;

        cbRandomBossEncounters = new CheckBox("Random Boss Encounters") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomBossEncounters = checked();
                updateChaosMeter();
            }
        };
        cbRandomBossEncounters.checked(rand.randomBossEncounters);
        cbRandomBossEncounters.setRect(0, pos, width, checkHeight);
        content.add(cbRandomBossEncounters);
        pos += checkHeight + itemGap;

        sliderLevelSizes = new OptionSlider("Level Size Range", "0.5x", "3.0x", 5, 30, OptionSlider.SliderType.MULTIPLIER) {
            @Override
            protected void onChange() {
                config.randomization.randomLevelSizes = getSelectedValue() / 10f;
                updateChaosMeter();
            }
        };
        sliderLevelSizes.setSelectedValue((int) (rand.randomLevelSizes * 10));
        sliderLevelSizes.setRect(0, pos, width, sliderHeight);
        content.add(sliderLevelSizes);
        pos += sliderHeight + sectionGap;

        // === ITEMS SECTION ===
        pos = addSectionHeader("ITEMS", pos, width);

        cbRandomDropTables = new CheckBox("Random Drop Tables") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomDropTables = checked();
                updateChaosMeter();
            }
        };
        cbRandomDropTables.checked(rand.randomDropTables);
        cbRandomDropTables.setRect(0, pos, width, checkHeight);
        content.add(cbRandomDropTables);
        pos += checkHeight + itemGap;

        cbRandomEnchantsGlyphs = new CheckBox("Random Enchants/Glyphs") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomEnchantsGlyphs = checked();
                updateChaosMeter();
            }
        };
        cbRandomEnchantsGlyphs.checked(rand.randomEnchantsGlyphs);
        cbRandomEnchantsGlyphs.setRect(0, pos, width, checkHeight);
        content.add(cbRandomEnchantsGlyphs);
        pos += checkHeight + itemGap;

        cbShuffleConsumableEffects = new CheckBox("Shuffle Consumable Effects") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.shuffleConsumableEffects = checked();
                updateChaosMeter();
            }
        };
        cbShuffleConsumableEffects.checked(rand.shuffleConsumableEffects);
        cbShuffleConsumableEffects.setRect(0, pos, width, checkHeight);
        content.add(cbShuffleConsumableEffects);
        pos += checkHeight + itemGap;

        cbShuffleArtifacts = new CheckBox("Shuffle Artifact Pool") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.shuffleArtifacts = checked();
                updateChaosMeter();
            }
        };
        cbShuffleArtifacts.checked(rand.shuffleArtifacts);
        cbShuffleArtifacts.setRect(0, pos, width, checkHeight);
        content.add(cbShuffleArtifacts);
        pos += checkHeight + itemGap;

        cbShuffleRings = new CheckBox("Shuffle Ring Pool") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.shuffleRings = checked();
                updateChaosMeter();
            }
        };
        cbShuffleRings.checked(rand.shuffleRings);
        cbShuffleRings.setRect(0, pos, width, checkHeight);
        content.add(cbShuffleRings);
        pos += checkHeight + itemGap;

        cbShuffleWeaponTypes = new CheckBox("Shuffle Weapon Types") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.shuffleWeaponTypes = checked();
                updateChaosMeter();
            }
        };
        cbShuffleWeaponTypes.checked(rand.shuffleWeaponTypes);
        cbShuffleWeaponTypes.setRect(0, pos, width, checkHeight);
        content.add(cbShuffleWeaponTypes);
        pos += checkHeight + sectionGap;

        // === MECHANICAL SECTION ===
        pos = addSectionHeader("MECHANICAL", pos, width);

        cbRandomMusicTracks = new CheckBox("Random Music Tracks") {
            @Override
            protected void onClick() {
                super.onClick();
                config.randomization.randomMusicTracks = checked();
                updateChaosMeter();
            }
        };
        cbRandomMusicTracks.checked(rand.randomMusicTracks);
        cbRandomMusicTracks.setRect(0, pos, width, checkHeight);
        content.add(cbRandomMusicTracks);
        pos += checkHeight + itemGap;

        sliderHungerRate = new OptionSlider("Hunger Rate", "0.5x", "3.0x", 5, 30, OptionSlider.SliderType.MULTIPLIER) {
            @Override
            protected void onChange() {
                config.randomization.randomHungerRate = getSelectedValue() / 10f;
                updateChaosMeter();
            }
        };
        sliderHungerRate.setSelectedValue((int) (rand.randomHungerRate * 10));
        sliderHungerRate.setRect(0, pos, width, sliderHeight);
        content.add(sliderHungerRate);
        pos += sliderHeight + itemGap;

        sliderSurpriseEvents = new OptionSlider("Surprise Events", "None", "Constant", 0, 3,
                v -> v == 0 ? "None" : (v == 1 ? "Rare" : (v == 2 ? "Often" : "Constant"))) {
            @Override
            protected void onChange() {
                config.randomization.randomSurpriseEvents = getSelectedValue();
                updateChaosMeter();
            }
        };
        sliderSurpriseEvents.setSelectedValue(rand.randomSurpriseEvents);
        sliderSurpriseEvents.setRect(0, pos, width, sliderHeight);
        content.add(sliderSurpriseEvents);
        pos += sliderHeight + sectionGap;

        content.setSize(width, pos);
    }

    private float addSectionHeader(String title, float pos, int width) {
        ColorBlock separator = new ColorBlock(width, 1, 0xFF666666);
        separator.x = 0;
        separator.y = pos;
        content.add(separator);
        pos += 4;

        RenderedTextBlock header = renderTextBlock(title, 9);
        header.hardlight(0xFFCC00);
        header.setPos(0, pos);
        content.add(header);

        return header.bottom() + 6;
    }

    private void applyPreset(int level) {
        CustomRunConfig.RandomizationModifiers rand = config.randomization;

        // Reset all to false first
        rand.randomHeroClass = false;
        rand.randomStartingGear = false;
        rand.randomTalentTree = false;
        rand.randomHeroStats = false;
        rand.randomHeroStatsIntensity = 0;
        rand.randomFloorThemes = false;
        rand.randomEnemySpawns = false;
        rand.randomBossEncounters = false;
        rand.randomLevelSizes = 1.0f;
        rand.randomDropTables = false;
        rand.randomEnchantsGlyphs = false;
        rand.shuffleConsumableEffects = false;
        rand.shuffleArtifacts = false;
        rand.shuffleRings = false;
        rand.shuffleWeaponTypes = false;
        rand.randomMusicTracks = false;
        rand.randomHungerRate = 1.0f;
        rand.randomSurpriseEvents = 0;

        switch (level) {
            case 0: // Mild - low impact options only
                rand.randomStartingGear = true;
                rand.randomMusicTracks = true;
                break;

            case 1: // Moderate - ~50% of options
                rand.randomHeroClass = true;
                rand.randomStartingGear = true;
                rand.randomHeroStats = true;
                rand.randomHeroStatsIntensity = 1;
                rand.randomFloorThemes = true;
                rand.randomEnemySpawns = true;
                rand.randomEnchantsGlyphs = true;
                rand.shuffleRings = true;
                rand.randomMusicTracks = true;
                rand.randomSurpriseEvents = 1;
                break;

            case 2: // Wild - ~75% of options
                rand.randomHeroClass = true;
                rand.randomStartingGear = true;
                rand.randomTalentTree = true;
                rand.randomHeroStats = true;
                rand.randomHeroStatsIntensity = 2;
                rand.randomFloorThemes = true;
                rand.randomEnemySpawns = true;
                rand.randomBossEncounters = true;
                rand.randomLevelSizes = 1.5f;
                rand.randomDropTables = true;
                rand.randomEnchantsGlyphs = true;
                rand.shuffleArtifacts = true;
                rand.shuffleRings = true;
                rand.shuffleWeaponTypes = true;
                rand.randomMusicTracks = true;
                rand.randomHungerRate = 1.5f;
                rand.randomSurpriseEvents = 2;
                break;

            case 3: // Maximum - ALL options enabled
                rand.randomHeroClass = true;
                rand.randomStartingGear = true;
                rand.randomTalentTree = true;
                rand.randomHeroStats = true;
                rand.randomHeroStatsIntensity = 2;
                rand.randomFloorThemes = true;
                rand.randomEnemySpawns = true;
                rand.randomBossEncounters = true;
                rand.randomLevelSizes = 2.0f;
                rand.randomDropTables = true;
                rand.randomEnchantsGlyphs = true;
                rand.shuffleConsumableEffects = true;
                rand.shuffleArtifacts = true;
                rand.shuffleRings = true;
                rand.shuffleWeaponTypes = true;
                rand.randomMusicTracks = true;
                rand.randomHungerRate = 2.0f;
                rand.randomSurpriseEvents = 3;
                break;
        }

        // Rebuild UI to reflect changes
        buildOptions(scrollPane != null ? (int) scrollPane.width() : Camera.main.width - 20);
        if (scrollPane != null) {
            scrollPane.scrollTo(0, 0);
            scrollPane.giveScrollPriority();
        }
        updateChaosMeter();
    }

    private void updateChaosMeter() {
        int totalOptions = 18;
        int enabledOptions = 0;

        CustomRunConfig.RandomizationModifiers rand = config.randomization;

        if (rand.randomHeroClass)
            enabledOptions++;
        if (rand.randomStartingGear)
            enabledOptions++;
        if (rand.randomTalentTree)
            enabledOptions++;
        if (rand.randomHeroStats)
            enabledOptions++;
        if (rand.randomFloorThemes)
            enabledOptions++;
        if (rand.randomEnemySpawns)
            enabledOptions++;
        if (rand.randomBossEncounters)
            enabledOptions++;
        if (Math.abs(rand.randomLevelSizes - 1.0f) > 0.05f)
            enabledOptions++;
        if (rand.randomDropTables)
            enabledOptions++;
        if (rand.randomEnchantsGlyphs)
            enabledOptions++;
        if (rand.shuffleConsumableEffects)
            enabledOptions++;
        if (rand.shuffleArtifacts)
            enabledOptions++;
        if (rand.shuffleRings)
            enabledOptions++;
        if (rand.shuffleWeaponTypes)
            enabledOptions++;
        if (rand.randomMusicTracks)
            enabledOptions++;
        if (rand.randomHeroStatsIntensity > 0)
            enabledOptions++;
        if (Math.abs(rand.randomHungerRate - 1.0f) > 0.05f)
            enabledOptions++;
        if (rand.randomSurpriseEvents > 0)
            enabledOptions++;

        float percent = (enabledOptions * 100f) / totalOptions;
        int meterWidth = (int) (chaosMeterBg.width() * (percent / 100f));

        // Update meter fill
        chaosMeterFill.size(Math.max(1, meterWidth), chaosMeterFill.height());

        // Color based on level
        int color;
        String label;
        if (percent < 25) {
            color = 0xFF44FF44; // Green
            label = (int) percent + "% (Mild)";
        } else if (percent < 50) {
            color = 0xFFFFFF44; // Yellow
            label = (int) percent + "% (Moderate)";
        } else if (percent < 75) {
            color = 0xFFFF8844; // Orange
            label = (int) percent + "% (Wild)";
        } else {
            color = 0xFFFF4444; // Red
            label = (int) percent + "% (Maximum)";
        }

        chaosMeterFill.color(color);
        chaosLabel.text(label);
        chaosLabel.hardlight(color);
        chaosLabel.setPos(contentRight - chaosLabel.width(), chaosLabel.top());
        align(chaosLabel);
    }

    private void startRandomizedGame() {
        // Mark as randomizer mode for separate save files
        SPDSettings.randomizerMode(true);
        // Also enable custom mode as randomizer is a type of custom run
        SPDSettings.customMode(true);

        // Mark as a custom run so Dungeon.isCustomRun() returns true
        config.isCustomRun = true;

        // Store config in Dungeon
        Dungeon.customRunConfig = config;

        // Initialize randomization coordinator
        RandomizationCoordinator.get().initialize(config);

        // Check for existing randomizer saves (slots 201-205)
        java.util.ArrayList<GamesInProgress.Info> randomizerGames = new java.util.ArrayList<>();
        for (int i = 201; i <= 205; i++) {
            GamesInProgress.Info info = GamesInProgress.check(i);
            if (info != null)
                randomizerGames.add(info);
        }

        if (randomizerGames.size() > 0) {
            // Existing saves found - go to game selection
            ShatteredPixelDungeon.switchNoFade(StartScene.class);
        } else {
            // No saves - start new game
            GamesInProgress.curSlot = 201; // First randomizer slot

            // If random hero class is enabled, pre-select a random hero
            if (config.randomization.randomHeroClass) {
                // Pick a random hero class
                HeroClass[] allClasses = HeroClass.values();
                HeroClass randomClass = allClasses[com.watabou.utils.Random.Int(allClasses.length)];
                GamesInProgress.selectedClass = randomClass;
            } else {
                GamesInProgress.selectedClass = null;
            }

            // Go to hero selection
            ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
        }
    }
}
