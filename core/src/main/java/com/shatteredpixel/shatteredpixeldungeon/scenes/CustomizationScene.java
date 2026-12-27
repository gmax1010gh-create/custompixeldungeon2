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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.seeds.SeedEntry;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndAudio;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCharacters;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCustomizationBase;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndItems;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMechanics;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPerformance;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPresets;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSeedFinder;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSeedTracker;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVisuals;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-screen Customization Hub scene.
 * Features:
 * - Inset-safe responsive layout (1x6 cards on portrait mobile, 2x3 grid on landscape/desktop)
 * - Top quick bar with Presets (wiring WndPresets!), Reset All (with confirmation), and live active count pill
 * - Rich category cards with icons, accent bars, subtitles, and live modified-count badges
 * - Bottom "Enter Custom Dungeon" quick-launch CTA
 * - Clean onBackPressed() returning to CustomizerScene
 */
public class CustomizationScene extends PixelScene {

	private ScrollPane scrollPane;
	private Component content;
	private RenderedTextBlock summaryPill;
	private final List<CategoryCard> categoryCards = new ArrayList<>();
	private boolean hadOpenWindow = false;

	@Override
	public void create() {
		super.create();

		final boolean modsActive = Customizations.hasActiveEnabledMods();
		if (modsActive) {
			SPDSettings.moddedMode(true);
		} else if (!SPDSettings.customMode()) {
			SPDSettings.customMode(true);
		}

		Camera cam = Camera.main != null ? Camera.main : uiCamera;
		int w = cam.width;
		int h = cam.height;

		RectF insets = getCommonInsets();
		float safeX = insets.left;
		float safeY = insets.top;
		float safeW = w - insets.left - insets.right;
		float safeH = h - insets.top - insets.bottom;
		boolean portrait = safeW < 220;

		// Background
		try {
			Image background = new Image("interfaces/customization_bg.png");
			background.scale.set(Math.max((float) w / background.width, (float) h / background.height));
			background.x = (w - background.width * background.scale.x) / 2f;
			background.y = (h - background.height * background.scale.y) / 2f;
			background.alpha(0.25f);
			add(background);
		} catch (Exception e) {
			ColorBlock bg = new ColorBlock(w, h, 0xFF161626);
			add(bg);
		}

		float margin = portrait ? 6f : 12f;
		float contentW = Math.min(safeW - margin * 2f, 340f);
		float startX = safeX + (safeW - contentW) / 2f;
		float pos = safeY + (portrait ? 4f : 8f);

		// === EXIT BUTTON (compact 20x20, inset-safe) ===
		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
			}
		};
		btnExit.setRect(safeX + safeW - 22f, safeY + 2f, 20f, 20f);
		add(btnExit);

		// === TITLE BAR ===
		Image titleIcon = Icons.get(modsActive ? Icons.WARNING : Icons.PREFS);
		if (portrait && titleIcon.height() > 12) {
			titleIcon.scale.set(12f / titleIcon.height());
		}
		titleIcon.x = startX;
		titleIcon.y = pos + 1;
		align(titleIcon);
		add(titleIcon);

		RenderedTextBlock title = renderTextBlock(modsActive ? "CUSTOMIZATIONS (LOCKED)" : "CUSTOMIZATIONS", portrait ? 9 : 12);
		title.hardlight(modsActive ? 0xFFFF8844 : 0xFFCC00);
		float titleMaxW = Math.max(60f, btnExit.left() - (titleIcon.x + titleIcon.width() + 5f) - 2f);
		if (title.width() > titleMaxW) {
			title.maxWidth((int) titleMaxW);
		}
		title.setPos(titleIcon.x + titleIcon.width() + 4f, pos + (portrait ? 2f : 1f));
		align(title);
		add(title);
		pos = Math.max(title.bottom(), titleIcon.y + titleIcon.height()) + 3f;

		if (modsActive) {
			RenderedTextBlock lockBanner = renderTextBlock(
					"Disabled while mods are active — disable all mods in Modifications to edit or play Customizations.",
					portrait ? 6 : 7);
			lockBanner.hardlight(0xFFFF8844);
			lockBanner.maxWidth((int) (contentW - 8f));
			float bannerH = lockBanner.height() + 8f;
			ColorBlock bannerBg = new ColorBlock(contentW, bannerH, 0xAA331808);
			bannerBg.x = startX;
			bannerBg.y = pos;
			add(bannerBg);
			lockBanner.setPos(startX + 4f, pos + 4f);
			align(lockBanner);
			add(lockBanner);
			pos += bannerH + 6f;
		} else {
			// === LIVE SUMMARY PILL ===
			summaryPill = renderTextBlock("", 6);
			summaryPill.maxWidth((int) contentW);
			summaryPill.setPos(startX, pos);
			add(summaryPill);
			pos += portrait ? 13f : 9f;
		}

		// === TOP QUICK BAR: Presets + Reset All ===
		int quickH = portrait ? 18 : 20;
		int quickTextSize = portrait ? 7 : 8;
		float quickGap = 4f;
		float halfQuickW = (contentW - quickGap) / 2f;

		StyledButton btnPresets = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Presets", quickTextSize) {
			@Override
			protected void onClick() {
				openSubWindow(new WndPresets(CustomizationScene.this::refreshStatusAndBadges));
			}
		};
		btnPresets.icon(Icons.get(Icons.TALENT));
		btnPresets.textColor(modsActive ? 0x888888 : Window.TITLE_COLOR);
		btnPresets.setRect(startX, pos, halfQuickW, quickH);
		if (modsActive) {
			btnPresets.enable(false);
			btnPresets.alpha(0.5f);
		}
		add(btnPresets);

		StyledButton btnResetAll = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Reset All", quickTextSize) {
			@Override
			protected void onClick() {
				confirmResetAll();
			}
		};
		btnResetAll.icon(Icons.get(Icons.REPEAT));
		btnResetAll.setRect(startX + halfQuickW + quickGap, pos, contentW - halfQuickW - quickGap, quickH);
		if (modsActive) {
			btnResetAll.enable(false);
			btnResetAll.alpha(0.5f);
		}
		add(btnResetAll);
		pos += quickH + 4f;

		// === SEED TOOLS ROW: Seed Finder + Seed Tracker ===
		int seedH = portrait ? 16 : 18;
		int seedTextSize = portrait ? 6 : 8;
		StyledButton btnSeedFinder = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Seed Finder", seedTextSize) {
			@Override
			protected void onClick() {
				openSubWindow(new WndSeedFinder(
						SeedEntry.MODE_CUSTOM,
						CustomizationScene.this::applyCustomSeed));
			}
		};
		Image finderIcon = Icons.get(Icons.MAGNIFY);
		if (portrait && finderIcon.height() > 10f) {
			finderIcon.scale.set(10f / finderIcon.height());
		}
		btnSeedFinder.icon(finderIcon);
		btnSeedFinder.textColor(modsActive ? 0x888888 : 0xFF66DDFF);
		btnSeedFinder.setRect(startX, pos, halfQuickW, seedH);
		if (modsActive) {
			btnSeedFinder.enable(false);
			btnSeedFinder.alpha(0.5f);
		}
		add(btnSeedFinder);

		StyledButton btnSeedTracker = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Seed Tracker", seedTextSize) {
			@Override
			protected void onClick() {
				openSubWindow(new WndSeedTracker(
						SeedEntry.MODE_CUSTOM,
						SPDSettings.customSeed(),
						CustomizationScene.this::applyCustomSeed));
			}
		};
		Image trackerIcon = Icons.get(Icons.JOURNAL);
		if (portrait && trackerIcon.height() > 10f) {
			trackerIcon.scale.set(10f / trackerIcon.height());
		}
		btnSeedTracker.icon(trackerIcon);
		btnSeedTracker.textColor(modsActive ? 0x888888 : Window.TITLE_COLOR);
		btnSeedTracker.setRect(startX + halfQuickW + quickGap, pos, contentW - halfQuickW - quickGap, seedH);
		if (modsActive) {
			btnSeedTracker.enable(false);
			btnSeedTracker.alpha(0.5f);
		}
		add(btnSeedTracker);
		pos += seedH + 6f;

		// === BOTTOM CTA ===
		int bottomH = portrait ? 20 : 22;
		float bottomY = safeY + safeH - bottomH - (portrait ? 4f : 8f);

		RedButton btnEnter = new RedButton(modsActive ? "Open Modifications" : "Enter Custom Dungeon", portrait ? 7 : 9) {
			@Override
			protected void onClick() {
				super.onClick();
				if (modsActive) {
					ShatteredPixelDungeon.switchNoFade(ModificationsScene.class);
				} else {
					enterCustomDungeon();
				}
			}
		};
		btnEnter.icon(Icons.get(modsActive ? Icons.CHANGES : Icons.ENTER));
		btnEnter.setRect(startX, bottomY, contentW, bottomH);
		add(btnEnter);

		// === SCROLLABLE CATEGORY CARDS (1x6 portrait, 2x3 landscape/desktop) ===
		float scrollStartY = pos;
		float scrollHeight = Math.max(40f, bottomY - scrollStartY - 6f);

		content = new Component();
		categoryCards.clear();

		int cols = portrait ? 1 : 2;
		float cardGap = portrait ? 4f : 6f;
		float cardW = (contentW - (cols - 1) * cardGap - 4f) / cols;
		float cardH = portrait ? 28f : 34f;

		CategoryDef[] defs = new CategoryDef[] {
				new CategoryDef("Characters", "Hero, Allies, Enemies & Bosses",
						Icons.DEPTH, CustomizationKeys.CAT_CHARACTERS, 0xFFFFCC44,
						() -> openSubWindow(new WndCharacters())),
				new CategoryDef("Items", "Gear, Weapons, Consumables & Loot",
						Icons.BACKPACK, CustomizationKeys.CAT_ITEMS, 0xFF44DD88,
						() -> openSubWindow(new WndItems())),
				new CategoryDef("Mechanics", "Combat, Survival, QoL & Challenges",
						Icons.CHALLENGE_COLOR, CustomizationKeys.CAT_MECHANICS, 0xFFFF7744,
						() -> openSubWindow(new WndMechanics())),
				new CategoryDef("Visuals", "Themes, Colors, Effects & HUD",
						Icons.DISPLAY, CustomizationKeys.CAT_VISUALS, 0xFF55BBFF,
						() -> openSubWindow(new WndVisuals())),
				new CategoryDef("Audio", "Volume, Pitch, Jukebox & Sounds",
						Icons.AUDIO, CustomizationKeys.CAT_AUDIO, 0xFFCC77FF,
						() -> openSubWindow(new WndAudio())),
				new CategoryDef("Performance", "FPS Cap, VSync, Particles & HUD",
						Icons.PREFS, CustomizationKeys.CAT_PERFORMANCE, 0xFF44DDCC,
						() -> openSubWindow(new WndPerformance()))
		};

		float maxBottom = 0f;
		for (int i = 0; i < defs.length; i++) {
			int col = i % cols;
			int row = i / cols;
			float cx = col * (cardW + cardGap);
			float cy = row * (cardH + cardGap);

			CategoryCard card = new CategoryCard(defs[i], portrait);
			card.setRect(cx, cy, cardW, cardH);
			if (modsActive) {
				card.active = false;
				card.alpha(0.45f);
			}
			content.add(card);
			categoryCards.add(card);
			maxBottom = Math.max(maxBottom, card.bottom());
		}

		content.setSize(contentW, maxBottom + 4f);

		scrollPane = new ScrollPane(content);
		add(scrollPane);
		scrollPane.setRect(startX, scrollStartY, contentW, scrollHeight);

		if (!modsActive) {
			refreshStatusAndBadges();
		}
		fadeIn();
	}

	private void openSubWindow(Window wnd) {
		if (wnd == null) return;
		if (wnd instanceof WndCustomizationBase) {
			((WndCustomizationBase) wnd).setOnDismiss(this::refreshStatusAndBadges);
		}
		ShatteredPixelDungeon.scene().addToFront(wnd);
	}

	private void confirmResetAll() {
		int active = Customizations.countAllModified();
		String msg = active > 0
				? ("Reset all " + active + " active customizations across every category back to vanilla defaults?")
				: "All customizations are already at defaults. Reset anyway?";
		ShatteredPixelDungeon.scene().addToFront(new WndOptions(
				Icons.get(Icons.WARNING),
				"Reset All Customizations?",
				msg,
				"Reset Everything",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					Customizations.resetAllToDefaults();
					WndPerformance.applyRuntimePerformanceSettings();
					refreshStatusAndBadges();
				}
			}
		});
	}

	private void enterCustomDungeon() {
		if (Customizations.hasActiveEnabledMods()) {
			ShatteredPixelDungeon.switchNoFade(ModificationsScene.class);
			return;
		}
		SPDSettings.customMode(true);
		GamesInProgress.clearCache();

		ArrayList<GamesInProgress.Info> customGames = GamesInProgress.checkRange(
				GamesInProgress.CUSTOM_SLOT_START, GamesInProgress.CUSTOM_SLOT_END);
		if (customGames.isEmpty()) {
			GamesInProgress.selectedClass = null;
			GamesInProgress.curSlot = GamesInProgress.CUSTOM_SLOT_START;
			ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
		} else {
			ShatteredPixelDungeon.switchNoFade(StartScene.class);
		}
	}

	private void applyCustomSeed(long seed, String seedCode) {
		SPDSettings.customSeed(seedCode);
		refreshStatusAndBadges();
		WndCustomizationBase.showModal(new WndMessage("Custom seed set:\n" + seedCode));
	}

	public void refreshStatusAndBadges() {
		int total = Customizations.countAllModified();
		DifficultyPreset preset = DifficultyPreset.detectCurrentPreset();
		String curSeed = SPDSettings.customSeed();
		String seedSuffix = (curSeed != null && !curSeed.trim().isEmpty())
				? ("  |  Seed: " + curSeed.trim())
				: "";
		if (summaryPill != null) {
			if (total > 0) {
				summaryPill.text(total + (total == 1 ? " active tweak" : " active tweaks")
						+ "  |  Preset: " + preset.label + seedSuffix);
				summaryPill.hardlight(Window.TITLE_COLOR);
			} else if (!seedSuffix.isEmpty()) {
				summaryPill.text("Vanilla defaults" + seedSuffix);
				summaryPill.hardlight(0xFF66DDFF);
			} else {
				summaryPill.text("All settings at Vanilla defaults  |  Tap a category or Preset");
				summaryPill.hardlight(0xAAAAAA);
			}
		}
		for (CategoryCard card : categoryCards) {
			card.refreshBadge();
		}
	}

	@Override
	public void update() {
		super.update();
		// Auto-refresh badges whenever any modal window closes
		boolean hasOpenWindow = false;
		if (members != null) {
			for (int i = 0; i < members.size(); i++) {
				Gizmo g = members.get(i);
				if (g instanceof Window && g.exists) {
					hasOpenWindow = true;
					break;
				}
			}
		}
		if (hadOpenWindow && !hasOpenWindow) {
			refreshStatusAndBadges();
		}
		hadOpenWindow = hasOpenWindow;
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(CustomizerScene.class);
	}

	private static class CategoryDef {
		final String title;
		final String subtitle;
		final Icons icon;
		final String categoryId;
		final int accentColor;
		final Runnable action;

		CategoryDef(String title, String subtitle, Icons icon, String categoryId, int accentColor, Runnable action) {
			this.title = title;
			this.subtitle = subtitle;
			this.icon = icon;
			this.categoryId = categoryId;
			this.accentColor = accentColor;
			this.action = action;
		}
	}

	private static class CategoryCard extends Button {

		private final CategoryDef def;
		private final boolean compact;

		private NinePatch bg;
		private ColorBlock accentBar;
		private Image icon;
		private RenderedTextBlock titleTxt;
		private RenderedTextBlock subTxt;
		private RenderedTextBlock badgeTxt;
		private String lastThemeId;

		CategoryCard(CategoryDef def, boolean compact) {
			super();
			this.def = def;
			this.compact = compact;

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			applyThemeTint();
			addToBack(bg);

			accentBar = new ColorBlock(2, 10, def.accentColor);
			add(accentBar);

			icon = Icons.get(def.icon);
			if (compact && icon.height() > 14) {
				icon.scale.set(14f / icon.height());
			}
			add(icon);

			titleTxt = PixelScene.renderTextBlock(def.title, compact ? 8 : 9);
			add(titleTxt);

			subTxt = PixelScene.renderTextBlock(def.subtitle, 6);
			subTxt.hardlight(0xBBBBBB);
			add(subTxt);

			badgeTxt = PixelScene.renderTextBlock("Default", 6);
			add(badgeTxt);

			lastThemeId = ThemeManager.getTheme().themeId;
			refreshBadge();
		}

		private void applyThemeTint() {
			if (bg == null) return;
			bg.resetColor();
			ThemeConfig theme = ThemeManager.getTheme();
			if (theme != null && !"default".equals(theme.themeId)) {
				bg.hardlight(theme.buttonBg);
			}
		}

		void alpha(float a) {
			if (bg != null) bg.alpha(a);
			if (accentBar != null) accentBar.alpha(a);
			if (icon != null) icon.alpha(a);
			if (titleTxt != null) titleTxt.alpha(a);
			if (subTxt != null) subTxt.alpha(a);
			if (badgeTxt != null) badgeTxt.alpha(a);
		}

		void refreshBadge() {
			int count = Customizations.countModifiedInCategory(def.categoryId);
			if (count > 0) {
				badgeTxt.text(count + " active");
				badgeTxt.hardlight(Window.TITLE_COLOR);
				titleTxt.hardlight(Window.TITLE_COLOR);
			} else {
				badgeTxt.text("Default");
				badgeTxt.hardlight(0x888888);
				titleTxt.resetColor();
			}
			if (width > 0) {
				layout();
			}
		}

		@Override
		public void update() {
			super.update();
			String themeId = ThemeManager.getTheme().themeId;
			if (!themeId.equals(lastThemeId)) {
				lastThemeId = themeId;
				applyThemeTint();
			}
		}

		@Override
		protected void layout() {
			super.layout();
			if (bg == null || width <= 0 || height <= 0) return;

			bg.x = x;
			bg.y = y;
			bg.size(width, height);

			accentBar.x = x + 2;
			accentBar.y = y + 3;
			accentBar.size(2, Math.max(4, height - 6));

			icon.x = x + 7;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align(icon);

			float textLeft = icon.x + icon.width() + 5;
			float rightPad = x + width - 5;

			badgeTxt.setPos(rightPad - badgeTxt.width(), y + (compact ? 4 : 5));
			PixelScene.align(badgeTxt);

			titleTxt.setPos(textLeft, y + (compact ? 3 : 5));
			PixelScene.align(titleTxt);

			float subMaxW = Math.max(40f, rightPad - textLeft);
			subTxt.maxWidth((int) subMaxW);
			subTxt.setPos(textLeft, titleTxt.bottom() + 2);
			PixelScene.align(subTxt);
		}

		@Override
		protected void onPointerDown() {
			bg.brightness(1.2f);
			Sample.INSTANCE.play(Assets.Sounds.CLICK);
		}

		@Override
		protected void onPointerUp() {
			applyThemeTint();
		}

		@Override
		protected void onClick() {
			if (def.action != null) {
				def.action.run();
			}
		}
	}
}
