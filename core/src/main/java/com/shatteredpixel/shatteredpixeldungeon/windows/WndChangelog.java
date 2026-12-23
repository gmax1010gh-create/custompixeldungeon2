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
		super("CHANGELOG v" + (Game.version != null ? Game.version : "2.3.0"), Icons.NEWS);

		addTab("v2.3.0", this::buildHighlightsTab);
		addTab("Custom/Rand", this::buildCustomAndRandTab);
		addTab("Mods/Achv", this::buildModsAndAchvTab);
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

	private float buildHighlightsTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_GOLD,
				"Custom Pixel Dungeon 2 v2.3.0",
				"Major update bringing Shattered Pixel Dungeon v4.0.4, complete overhauls of Customization, Randomization, Free Mods, and Achievements, plus an authentic animated SPD Customizer hub.");

		y = addCard(content, y, ACCENT_BLUE,
				"Shattered PD v4.0.4 Base Upgrade",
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

	private float buildCustomAndRandTab(Component content, float width) {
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
				+ "• New modifiers: Random Traps & Hazards, Random Shop Inventory & Pricing (0.6x-1.6x), and Champion & Rare Variant Chaos.\n"
				+ "• Added 8 curated presets + RND1: share codes, live HUD score pill, and in-run Active Randomizations viewer.");

		return y + 4f;
	}

	private float buildModsAndAchvTab(Component content, float width) {
		float y = 4f;

		y = addCard(content, y, ACCENT_BLUE,
				"100% Free Community Mod System",
				"• Real Lua runtime (spd.* API, hero/mob/item hooks, persisted mod data) + external PNG/OGG/MP3/WAV asset overrides on Desktop and Android.\n"
				+ "• Built-in Mod Creator, Lua Code Editor, Asset Editor, local .zip importer/exporter, and free GitHub registry + direct HTTPS .zip downloads.\n"
				+ "• 6-category Conflict Tracker with 1-click Disable/Enable/Prefer resolution.\n"
				+ "• Removed all paid-mod, billing, licensing, and DRM code; mods are 100% free.\n"
				+ "• Customization Menu automatically deactivates whenever mods are active.");

		y = addCard(content, y, ACCENT_GOLD,
				"56 Achievements & Live Toast Banners",
				"• Unified achievements.dat with automatic migration from legacy files and full tracking across Custom, Randomizer, and Modded runs.\n"
				+ "• Fixed every dead/broken/false-positive achievement and added 7 new v4.0.4/mode achievements (Cleric, Vault Raider, Daily Chaos, Challenge Conqueror, Trap Dodger, Black Market, Champion Slayer).\n"
				+ "• Overhauled Achievements screen with category/status filters, progress bars, secret hints, detail modal, reward point integration, and live slide-down unlock banners.");

		return y + 4f;
	}

	private float buildFixesTab(Component content, float width) {
		float y = 4f;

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
