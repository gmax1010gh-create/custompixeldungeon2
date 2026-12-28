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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

/**
 * In-game Changelog & What's New viewer for Custom Pixel Dungeon 2.
 * Displays categorized release notes, major feature overhauls, and bug fixes
 * so players immediately see what changed in the latest update.
 */
public class WndChangelog extends WndCustomizationBase {

	private static final int ACCENT_GOLD = 0xFFFFCC44;
	private static final int ACCENT_BLUE = 0xFF66CCFF;
	private static final int ACCENT_PURPLE = 0xFFBB77FF;
	private static final int ACCENT_GREEN = 0xFF55DD88;
	private static final int ACCENT_CORAL = 0xFFFF8855;
	private static final int CARD_BG = 0xAA181424;

	public WndChangelog() {
		super("CHANGELOG v" + (Game.version != null ? Game.version : "3.0.1"), Icons.NEWS);

		addTab("v3.0.1", this::buildV3HighlightsTab);
		addTab("v2.3.0", this::buildV23HighlightsTab);
		addTab("Systems", this::buildSystemsTab);
		addTab("Fixes", this::buildFixesTab);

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
		return 300;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 250;
	}

	@Override
	protected int getModifiedCount() {
		return 0;
	}

	private float buildV3HighlightsTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_GREEN,
				"Hotfix v3.0.1",
				"• Fixed invisible Mod menu header icons & top-right back button after toggling Lua-only mods (like Endless Mode).\n"
				+ "• Added a pinned Back to Custom Mode button at the bottom of the Modifications screen.\n"
				+ "• Fixed the glitched scrolling TitleScene background after enabling/disabling mods via CRC32 selective asset invalidation and stale-layer checks.");

		y = addCard(content, y, ACCENT_GOLD,
				"Custom Pixel Dungeon 2 v3.0.0",
				"Major update introducing Seed Finder & Seed Tracker in both Customizer and Randomizer, the downloadable Endless Mode mod in the free Mod Market, plus mobile, UI, crash, and Guidebook fixes.");

		y = addCard(content, y, ACCENT_BLUE,
				"Seed Finder & Seed Tracker",
				"• Accessible right inside the Customizations menu and Randomizer Seed menu (cleaner main Custom Mode hub with Enter Custom Dungeon moved into Customizations).\n"
				+ "• Shows active Custom tweaks or Randomizer settings and lets you 1-tap track your active seed.\n"
				+ "• Scans seeds deterministically in the background without mutating live game state.\n"
				+ "• Saves favorites/notes/run stats locally, and Custom Mode seeds no longer require the Victory badge.");

		y = addCard(content, y, ACCENT_PURPLE,
				"Endless Mode Mod (Free Mod Market)",
				"• Available as a free downloadable mod right inside the Mod Market — works both online and offline via bundled fallback.\n"
				+ "• Strips dungeon floor themes and removes boss floors for pure endless descent past depth 26.\n"
				+ "• Removes the hero level cap past 30 with endless scaling floor layouts and continuously scaling enemies.");

		y = addCard(content, y, ACCENT_GREEN,
				"Key Fixes & Polish in v3.0.0",
				"• Fixed Randomizer portrait card overlap, modal sizing on mobile (uiCamera), and leaked slider NPEs on UI rebuild.\n"
				+ "• Fixed Custom run StackOverflowError crash on launch/load and tagged Custom achievements accurately.\n"
				+ "• Gated the Adventurer's Guidebook, intro hunger freeze, and menu locks strictly to Original game runs.\n"
				+ "• Downscaled 5 oversized custom splash PNGs from ~32 MB to ~2.8 MB to cut APK size and VRAM usage.");

		return y + 4f;
	}

	private float buildV23HighlightsTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_GOLD,
				"Shattered PD v4.0.4 Base (v2.3.0)",
				"• Upgraded engine from v3.2.4 to v4.0.4 (libGDX 1.14.2).\n"
				+ "• Includes Cleric hero class, Vault quest branch, Skeleton Key artifact, Worn Key rename, new enchantments, and updated translations.\n"
				+ "• Updated Android & Desktop crash handlers and Android SDK compatibility.");

		y = addCard(content, y, ACCENT_GREEN,
				"Authentic SPD Customizer Hub Vibe",
				"• Replaced static splash backgrounds with a 7-layer animated SPD scrolling dungeon tunnel, warm/arcane atmosphere wash, vignettes, and rising pixel embers.\n"
				+ "• Added carved-stone Custom Pixel Dungeon 2 emblem with pulsing runes and twin animated Fireball torches (respects Reduce Motion).\n"
				+ "• Cut over 12 MB of unused static splash bloat.");

		y = addCard(content, y, ACCENT_PURPLE,
				"4-Mode Save & Profile Isolation",
				"• Normal (slots 1-6), Customization (101-105), Randomizer (201-205), and Modded (301-305) each have dedicated save folders, Badges, Rankings, and Journals.\n"
				+ "• Switching modes cleanly reloads profiles so runs never bleed across modes.");

		return y + 4f;
	}

	private float buildSystemsTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_GOLD,
				"Customization Menu (134 Options Wired)",
				"• Rebuilt Characters, Items, Mechanics, Visuals, Audio, Performance, and Presets windows on a unified mobile-portrait and desktop responsive base.\n"
				+ "• Wired all 42 Item & Economy options, Character/Ally/Boss/Mechanics sliders, live RGB/Hex Color Picker, Audio pitch/jukebox, and 9 real Performance tools.\n"
				+ "• Added 8 curated difficulty presets, custom saved presets, and CPD2: share codes.");

		y = addCard(content, y, ACCENT_PURPLE,
				"Randomization Menu Overhaul",
				"• Unified seed-deterministic Randomization engine with full save/reload persistence (configs, shuffled bosses, themes, item mappings, and cooldowns).\n"
				+ "• Real tier-preserving Talent Tree shuffling, Starting Gear with Preserve Class Identity, cohesive Floor Themes + looping all-biome music (incl. Vault & Mining).\n"
				+ "• Modifiers include Random Traps, Random Shop Inventory & Pricing (0.6x-1.6x), Champion Chaos, and seeded per-floor Hunger Rate & Level Size toggles.\n"
				+ "• Added 8 curated presets + RND1: share codes, live HUD score pill, and in-run Active Randomizations viewer.");

		y = addCard(content, y, ACCENT_BLUE,
				"100% Free Community Mod System",
				"• Real Lua runtime (spd.* API, hero/mob/item hooks, persisted mod data) + external PNG/OGG/MP3/WAV asset overrides on Desktop and Android.\n"
				+ "• Built-in Mod Creator, Lua Code Editor, Asset Editor, local .zip importer/exporter, free GitHub registry + offline bundled Endless Mode mod.\n"
				+ "• 6-category Conflict Tracker with 1-click Disable/Enable/Prefer resolution. Mods are 100% free with zero billing or DRM.\n"
				+ "• Customization Menu automatically deactivates whenever mods are active.");

		y = addCard(content, y, ACCENT_GOLD,
				"56 Achievements & Live Toast Banners",
				"• Unified achievements.dat with automatic migration from legacy files and full tracking across Custom, Randomizer, and Modded runs.\n"
				+ "• Includes 7 v4.0.4/mode achievements (Cleric, Vault Raider, Daily Chaos, Challenge Conqueror, Trap Dodger, Black Market, Champion Slayer).\n"
				+ "• Category/status filters, progress bars, secret hints, detail modal, reward point integration, and live slide-down unlock banners.");

		return y + 4f;
	}

	private float buildFixesTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_PURPLE,
				"Mod Menu & Background Fixes (v3.0.1)",
				"• Replaced global TextureCache/BitmapCache clears in ModAssetManager with diff-aware CRC32 per-path invalidation so Lua-only mods never wipe live UI textures.\n"
				+ "• Reset Texture.id to -1 on delete and added TitleBackground.hasAnyStaleLayers() so deleted GL texture IDs can never render wrong atlases.\n"
				+ "• Aligned ExitButton with the Modifications title row, added a fixed Back to Custom Mode footer button, and set moddedMode before reloading overrides on launch.");

		y = addCard(content, y, ACCENT_BLUE,
				"Stability & UI Fixes (v3.0.0)",
				"• Fixed fatal StackOverflowError on Custom run launch/load caused by recursive mode-flag lookups in Customizations/SPDSettings.\n"
				+ "• Fixed RandomizerScene portrait overlapping category cards, gutter width, header collisions, and compact WndActiveRandomizations/WndRandomizerPresets layouts.\n"
				+ "• Converted Randomizer hunger rate and level size sliders into seeded per-floor toggles.\n"
				+ "• Fixed in-game modal sizing using uiCamera instead of Camera.main across WndCustomizationBase, WndSupport, and WndUpdate.\n"
				+ "• Fixed leaked slider NPEs by destroying UI container children on rebuild (Group.destroyAll).\n"
				+ "• Gated Adventurer's Guidebook spawns, pickups, flashes, journal tabs, intro hunger freeze, and menu locks strictly to Original game runs (lore pages remain unlocked).\n"
				+ "• Added splash load fallback + downscaled 5 custom region splashes (~32 MB to ~2.8 MB) and added Windows MSI GitHub Actions workflow.");

		y = addCard(content, y, ACCENT_GREEN,
				"Gameplay & Stability Fixes (v2.3.0)",
				"• Fixed abstract Shaman/Elemental mob crashes and PrisonBossLevel save/load ClassCastException in Randomizer runs.\n"
				+ "• Fixed unseeded shuffles, protected Potion of Strength & Scroll of Upgrade, and excluded MagesStaff/Pickaxe from weapon shuffles.\n"
				+ "• Fixed Hunger Rate default (1.0x), VaultLevel hunger pause, SurpriseEvents firing on turns instead of observe(), and true room-count level size scaling.\n"
				+ "• Fixed Badges/Rankings/Journal static cache leaks across modes, BadgeBanner custom atlas lookup, and TitleBackground orientation-flip cleanup.\n"
				+ "• Fixed TitleScreen update button click handler and restored update dialog text.");

		y = addCard(content, y, ACCENT_CORAL,
				"Earlier Fixes & History (v2.2.3)",
				"• Fixed snakes/high-evasion mobs not being attackable and low-HP multiplier rounding.\n"
				+ "• Restored full FOV radius 8 and fixed mobile settings menu sizing.\n"
				+ "• Added separate Randomizer saves and in-app update checking via version.json.");

		return y + 4f;
	}

	private float addCard(Component content, float y, int accentColor, String heading, String body) {
		float px = padX();
		float cw = contentWidth();
		float innerPad = 5f;
		float textX = px + 3f + innerPad;
		float textW = Math.max(40f, cw - 3f - innerPad * 2f);

		RenderedTextBlock titleTxt = PixelScene.renderTextBlock(heading, 7);
		titleTxt.maxWidth((int) textW);
		titleTxt.hardlight(accentColor);

		RenderedTextBlock bodyTxt = PixelScene.renderTextBlock(body, 6);
		bodyTxt.maxWidth((int) textW);
		bodyTxt.hardlight(0xE0E0E8);

		float cardH = innerPad + titleTxt.height() + 3f + bodyTxt.height() + innerPad;

		ColorBlock bg = new ColorBlock(cw, cardH, CARD_BG);
		bg.x = px;
		bg.y = y;
		content.add(bg);

		ColorBlock stripe = new ColorBlock(3f, cardH, accentColor);
		stripe.x = px;
		stripe.y = y;
		content.add(stripe);

		titleTxt.setPos(textX, y + innerPad);
		PixelScene.align(titleTxt);
		content.add(titleTxt);

		bodyTxt.setPos(textX, titleTxt.bottom() + 3f);
		PixelScene.align(bodyTxt);
		content.add(bodyTxt);

		return y + cardH + 5f;
	}
}
