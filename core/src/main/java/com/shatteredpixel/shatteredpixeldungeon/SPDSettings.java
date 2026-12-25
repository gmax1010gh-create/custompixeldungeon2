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

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameSettings;
import com.watabou.utils.Point;

import java.util.Locale;

public class SPDSettings extends GameSettings {

	// Version info

	public static final String KEY_VERSION = "version";

	public static void version(int value) {
		put(KEY_VERSION, value);
	}

	public static int version() {
		return getInt(KEY_VERSION, 0);
	}

	// Centralized wrappers to allow per-run snapshot overrides for custom_* and a
	// few visual keys (excluding global audio/performance preferences)
	public static void put(String key, int value) {
		GameSettings.put(key, value);
		if (Customizations.hasActive() && !CustomizationKeys.isGlobalPreference(key)) {
			if (key.startsWith("custom_") || KEY_CUSTOM_TEXT_COLOR.equals(key)) {
				Customizations.setActiveInt(key, value);
			}
		}
	}

	public static void put(String key, float value) {
		GameSettings.put(key, value);
		if (Customizations.hasActive() && !CustomizationKeys.isGlobalPreference(key)) {
			if (key.startsWith("custom_")) {
				Customizations.setActiveFloat(key, value);
			}
			// also capture hero multipliers if changed mid-run
			if (KEY_HERO_ATTACK_STRENGTH.equals(key)) {
				Customizations.setActiveHeroAttack(value);
			} else if (KEY_HERO_HEALTH_MULTIPLIER.equals(key)) {
				Customizations.setActiveHeroHealth(value);
			} else if (KEY_HERO_SPEED_MULTIPLIER.equals(key)) {
				Customizations.setActiveHeroSpeed(value);
			}
		}
	}

	public static void put(String key, boolean value) {
		GameSettings.put(key, value);
		if (Customizations.hasActive() && !CustomizationKeys.isGlobalPreference(key)) {
			if (key.startsWith("custom_") || KEY_INVERT_COLORS.equals(key) || KEY_CUSTOM_MODE.equals(key)) {
				Customizations.setActiveBool(key, value);
			}
			if (KEY_HERO_INVULNERABLE.equals(key)) {
				Customizations.setActiveHeroInvulnerable(value);
			} else if (KEY_HERO_INFINITE_HUNGER.equals(key)) {
				Customizations.setActiveHeroInfiniteHunger(value);
			}
		}
	}

	public static void put(String key, String value) {
		GameSettings.put(key, value);
		if (Customizations.hasActive() && !CustomizationKeys.isGlobalPreference(key)) {
			if (KEY_THEME.equals(key)) {
				Customizations.setActiveString(key, value);
			}
		}
	}

	// CRITICAL: Check if a key is a customization setting
	// Returns true if the key should ONLY be read in custom mode
	private static boolean isCustomizationKey(String key) {
		// All custom_* settings
		if (key.startsWith("custom_"))
			return true;

		// Visual custom key
		if (KEY_INVERT_COLORS.equals(key))
			return true;

		// Core hero multipliers (affect gameplay difficulty)
		if (KEY_HERO_ATTACK_STRENGTH.equals(key))
			return true;
		if (KEY_HERO_HEALTH_MULTIPLIER.equals(key))
			return true;
		if (KEY_HERO_SPEED_MULTIPLIER.equals(key))
			return true;
		if (KEY_HERO_INVULNERABLE.equals(key))
			return true;
		if (KEY_HERO_INFINITE_HUNGER.equals(key))
			return true;

		return false;
	}

	public static int getInt(String key, int def) {
		Integer ov = Customizations.overrideInt(key);
		if (ov != null)
			return ov;

		// ISOLATION GUARD: Prevent custom settings from leaking into normal, randomizer, or modded mode
		if (isCustomizationKey(key) && (!customMode() || moddedMode() || randomizerMode())) {
			return def;
		}

		return GameSettings.getInt(key, def);
	}

	public static float getFloat(String key, float def) {
		Float ov = Customizations.overrideFloat(key);
		if (ov != null)
			return ov;

		// ISOLATION GUARD: Prevent custom settings from leaking into normal, randomizer, or modded mode
		if (isCustomizationKey(key) && (!customMode() || moddedMode() || randomizerMode())) {
			return def;
		}

		return GameSettings.getFloat(key, def);
	}

	public static boolean getBoolean(String key, boolean def) {
		Boolean ov = Customizations.overrideBool(key);
		if (ov != null)
			return ov;

		// ISOLATION GUARD: Prevent custom settings from leaking into normal, randomizer, or modded mode
		// Skip guard for mode flags themselves to prevent infinite recursion
		if (isCustomizationKey(key)
				&& !KEY_CUSTOM_MODE.equals(key)
				&& !KEY_MODDED_MODE.equals(key)
				&& !KEY_RANDOMIZER_MODE.equals(key)
				&& (!customMode() || moddedMode() || randomizerMode())) {
			return def;
		}

		return GameSettings.getBoolean(key, def);
	}

	public static String getString(String key, String def) {
		String ov = Customizations.overrideString(key);
		if (ov != null)
			return ov;

		// ISOLATION GUARD: Prevent custom settings from leaking into normal, randomizer, or modded mode
		if (isCustomizationKey(key) && (!customMode() || moddedMode() || randomizerMode())) {
			return def;
		}

		return GameSettings.getString(key, def);
	}

	public static void put(String key, com.watabou.utils.Bundle value) {
		if (value != null) {
			put(key, value.toString());
		}
	}

	public static com.watabou.utils.Bundle getBundle(String key) {
		String json = getString(key, null);
		if (json != null && !json.isEmpty()) {
			try {
				return com.watabou.utils.Bundle.read(new java.io.ByteArrayInputStream(json.getBytes()));
			} catch (java.io.IOException e) {
				com.watabou.noosa.Game.reportException(e);
			}
		}
		return null;
	}

	// Display

	public static final String KEY_FULLSCREEN = "fullscreen"; // used to hide navbars on mobile
	public static final String KEY_LANDSCAPE = "force_landscape";
	public static final String KEY_ZOOM = "zoom";
	public static final String KEY_BRIGHTNESS = "brightness";
	public static final String KEY_GRID = "visual_grid";
	public static final String KEY_CAMERA_FOLLOW = "camera_follow";
	public static final String KEY_SCREEN_SHAKE = "screen_shake";
	public static final String KEY_INVERT_COLORS = "invert_colors";
	public static final String KEY_CUSTOM_TEXT_COLOR = "custom_text_color";
	// Theme selection (visual themes across scenes)
	public static final String KEY_THEME = "theme";

	public static void theme(String value) {
		put(KEY_THEME, value);
		// If a run is active, update the snapshot as well so in-run windows update
		// immediately
		if (Customizations.hasActive()) {
			Customizations.setActiveString(KEY_THEME, value);
		}
	}

	public static String theme() {
		// Prefer per-run snapshot value if present
		String t = Customizations.overrideString(KEY_THEME);
		return t != null ? t : getString(KEY_THEME, "default");
	}

	public static void fullscreen(boolean value) {
		put(KEY_FULLSCREEN, value);

		ShatteredPixelDungeon.updateSystemUI();
	}

	public static boolean fullscreen() {
		return getBoolean(KEY_FULLSCREEN, true);
	}

	public static void landscape(boolean value) {
		put(KEY_LANDSCAPE, value);
		((ShatteredPixelDungeon) ShatteredPixelDungeon.instance).updateDisplaySize();
	}

	public static boolean landscape() {
		return getBoolean(KEY_LANDSCAPE, false);
	}

	public static void zoom(int value) {
		put(KEY_ZOOM, value);
	}

	public static int zoom() {
		return getInt(KEY_ZOOM, 0);
	}

	public static void brightness(int value) {
		put(KEY_BRIGHTNESS, value);
		GameScene.updateFog();
	}

	public static int brightness() {
		return getInt( KEY_BRIGHTNESS, 0, -2, 2 );
	}

	public static void visualGrid(int value) {
		put(KEY_GRID, value);
		GameScene.updateMap();
	}

	public static int visualGrid() {
		return getInt(KEY_GRID, 0, -1, 2);
	}

	public static void cameraFollow(int value) {
		put(KEY_CAMERA_FOLLOW, value);
	}

	public static int cameraFollow() {
		return getInt(KEY_CAMERA_FOLLOW, 4, 1, 4);
	}

	public static void screenShake(int value) {
		put(KEY_SCREEN_SHAKE, value);
	}

	public static int screenShake() {
		return getInt(KEY_SCREEN_SHAKE, 2, 0, 4);
	}

	public static void invertColors(boolean value) {
		put(KEY_INVERT_COLORS, value);
		GameScene.updateColorInversion();
	}

	public static boolean invertColors() {
		return getBoolean(KEY_INVERT_COLORS, false);
	}

	public static void customTextColor(int color) {
		int prev = getInt(KEY_CUSTOM_TEXT_COLOR, 0xFFFFFFFF);
		put(KEY_CUSTOM_TEXT_COLOR, color);
		if (prev != color) {
			CUSTOM_TEXT_COLOR_VERSION++;
		}
	}

	public static int customTextColor() {
		// Outside of custom mode (or while modded mode is active), always return default to prevent leakage
		if (!customMode() || moddedMode())
			return 0xFFFFFFFF;
		return getInt(KEY_CUSTOM_TEXT_COLOR, 0xFFFFFFFF);
	}

	private static int CUSTOM_TEXT_COLOR_VERSION = 0;

	public static int customTextColorVersion() {
		return CUSTOM_TEXT_COLOR_VERSION;
	}

	// Interface

	public static final String KEY_UI_SIZE = "full_ui";
	public static final String KEY_SCALE = "scale";
	public static final String KEY_QUICK_SWAP = "quickslot_swapper";
	public static final String KEY_FLIPTOOLBAR = "flipped_ui";
	public static final String KEY_FLIPTAGS = "flip_tags";
	public static final String KEY_BARMODE = "toolbar_mode";
	public static final String KEY_SLOTWATERSKIN = "quickslot_waterskin";
	public static final String KEY_SYSTEMFONT = "system_font";
	public static final String KEY_VIBRATION = "vibration";

	public static final String KEY_GAMES_SORT = "games_sort";

	// 0 = mobile, 1 = mixed (large without inventory in main UI), 2 = large
	public static void interfaceSize(int value) {
		put(KEY_UI_SIZE, value);
	}

	public static int interfaceSize() {
		int size = getInt(KEY_UI_SIZE, DeviceCompat.isDesktop() ? 2 : 0);
		if (size > 0) {
			// force mobile UI if there is not enough space for full UI
			float wMin = Game.width / PixelScene.MIN_WIDTH_FULL;
			float hMin = Game.height / PixelScene.MIN_HEIGHT_FULL;
			if (Math.min(wMin, hMin) < 2 * Game.density) {
				size = 0;
			}
		}
		return size;
	}

	public static void scale(int value) {
		put(KEY_SCALE, value);
	}

	public static int scale() {
		return getInt(KEY_SCALE, 0);
	}

	public static void quickSwapper(boolean value) {
		put(KEY_QUICK_SWAP, value);
	}

	public static boolean quickSwapper() {
		return getBoolean(KEY_QUICK_SWAP, true);
	}

	public static void flipToolbar(boolean value) {
		put(KEY_FLIPTOOLBAR, value);
	}

	public static boolean flipToolbar() {
		return getBoolean(KEY_FLIPTOOLBAR, false);
	}

	public static void flipTags(boolean value) {
		put(KEY_FLIPTAGS, value);
	}

	public static boolean flipTags() {
		return getBoolean(KEY_FLIPTAGS, false);
	}

	public static void toolbarMode(String value) {
		put(KEY_BARMODE, value);
	}

	public static String toolbarMode() {
		return getString(KEY_BARMODE, PixelScene.landscape() ? "GROUP" : "SPLIT");
	}

	public static void quickslotWaterskin(boolean value) {
		put(KEY_SLOTWATERSKIN, value);
	}

	public static boolean quickslotWaterskin() {
		return getBoolean(KEY_SLOTWATERSKIN, true);
	}

	public static void systemFont(boolean value) {
		put(KEY_SYSTEMFONT, value);
	}

	public static boolean systemFont(){
		return getBoolean(KEY_SYSTEMFONT, Languages.requiresSmoothFont(language()));
	}

	public static void vibration(boolean value) {
		put(KEY_VIBRATION, value);
	}

	public static boolean vibration() {
		return getBoolean(KEY_VIBRATION, true);
	}

	public static String gamesInProgressSort() {
		return getString(KEY_GAMES_SORT, "level");
	}

	public static void gamesInProgressSort(String value) {
		put(KEY_GAMES_SORT, value);
	}

	// Game State

	public static final String KEY_LAST_CLASS = "last_class";
	public static final String KEY_CHALLENGES = "challenges";
	public static final String KEY_CUSTOM_SEED = "custom_seed";
	public static final String KEY_LAST_DAILY = "last_daily";
	public static final String KEY_INTRO = "intro";

	public static final String KEY_SUPPORT_NAGGED = "support_nagged";
	public static final String KEY_VICTORY_NAGGED = "victory_nagged";
	public static final String KEY_VAULT_INJURE_WARNS = "vault_injure_warns";

	public static void intro(boolean value) {
		put(KEY_INTRO, value);
	}

	public static boolean intro() {
		return getBoolean(KEY_INTRO, true);
	}

	public static void lastClass(int value) {
		put(KEY_LAST_CLASS, value);
	}

	public static int lastClass() {
		return getInt(KEY_LAST_CLASS, 0, 0, 3);
	}

	public static void challenges(int value) {
		put(KEY_CHALLENGES, value);
	}

	public static int challenges() {
		return getInt(KEY_CHALLENGES, 0, 0, Challenges.MAX_VALUE);
	}

	public static void customSeed(String value) {
		put(KEY_CUSTOM_SEED, value);
	}

	public static String customSeed() {
		return getString(KEY_CUSTOM_SEED, "", 20);
	}

	public static void lastDaily(long value) {
		put(KEY_LAST_DAILY, value);
	}

	public static long lastDaily() {
		return getLong(KEY_LAST_DAILY, 0);
	}

	public static void supportNagged(boolean value) {
		put(KEY_SUPPORT_NAGGED, value);
	}

	public static boolean supportNagged() {
		return getBoolean(KEY_SUPPORT_NAGGED, false);
	}

	public static void victoryNagged(boolean value) {
		put(KEY_VICTORY_NAGGED, value);
	}

	public static boolean victoryNagged() {
		return getBoolean(KEY_VICTORY_NAGGED, false);
	}

	public static void vaultInjureWarns( int value ) {
		put( KEY_VAULT_INJURE_WARNS, value );
	}

	public static int vaultInjureWarns() {
		return getInt(KEY_VAULT_INJURE_WARNS, 0);
	}

	//Input

	public static final String KEY_CONTROLLER_SENS = "controller_sens";
	public static final String KEY_MOVE_SENS = "move_sens";

	public static void controllerPointerSensitivity(int value) {
		put(KEY_CONTROLLER_SENS, value);
	}

	public static int controllerPointerSensitivity() {
		return getInt(KEY_CONTROLLER_SENS, 5, 1, 10);
	}

	public static void movementHoldSensitivity(int value) {
		put(KEY_MOVE_SENS, value);
	}

	public static int movementHoldSensitivity() {
		return getInt(KEY_MOVE_SENS, 3, 0, 4);
	}

	// Connectivity

	public static final String KEY_NEWS = "news";
	public static final String KEY_UPDATES = "updates";
	public static final String KEY_BETAS = "betas";
	public static final String KEY_WIFI = "wifi";

	public static final String KEY_NEWS_LAST_READ = "news_last_read";

	public static void news(boolean value) {
		put(KEY_NEWS, value);
	}

	public static boolean newsDefault = true;

	public static boolean news(){
		return getBoolean(KEY_NEWS, newsDefault);
	}

	public static void updates(boolean value) {
		put(KEY_UPDATES, value);
	}

	public static boolean updates() {
		return getBoolean(KEY_UPDATES, true);
	}

	public static void betas(boolean value) {
		put(KEY_BETAS, value);
	}

	public static boolean betas() {
		return getBoolean(KEY_BETAS, Game.version.contains("BETA") || Game.version.contains("RC"));
	}

	public static void WiFi(boolean value) {
		put(KEY_WIFI, value);
	}

	public static boolean WiFi() {
		return getBoolean(KEY_WIFI, true);
	}

	public static void newsLastRead(long lastRead) {
		put(KEY_NEWS_LAST_READ, lastRead);
	}

	public static long newsLastRead() {
		return getLong(KEY_NEWS_LAST_READ, 0);
	}

	// Audio

	public static final String KEY_MUSIC = "music";
	public static final String KEY_MUSIC_VOL = "music_vol";
	public static final String KEY_SOUND_FX = "soundfx";
	public static final String KEY_SFX_VOL = "sfx_vol";
	public static final String KEY_IGNORE_SILENT = "ignore_silent";
	public static final String KEY_MUSIC_BG = "music_bg";

	public static void music(boolean value) {
		Music.INSTANCE.enable(value);
		put(KEY_MUSIC, value);
	}

	public static boolean music() {
		return getBoolean(KEY_MUSIC, true);
	}

	public static void musicVol(int value) {
		Music.INSTANCE.volume(value * value / 100f);
		put(KEY_MUSIC_VOL, value);
	}

	public static int musicVol() {
		return getInt(KEY_MUSIC_VOL, 10, 0, 10);
	}

	public static void soundFx(boolean value) {
		Sample.INSTANCE.enable(value);
		put(KEY_SOUND_FX, value);
	}

	public static boolean soundFx() {
		return getBoolean(KEY_SOUND_FX, true);
	}

	public static void SFXVol(int value) {
		Sample.INSTANCE.volume(value * value / 100f);
		put(KEY_SFX_VOL, value);
	}

	public static int SFXVol() {
		return getInt(KEY_SFX_VOL, 10, 0, 10);
	}

	public static void ignoreSilentMode(boolean value) {
		put(KEY_IGNORE_SILENT, value);
		Game.platform.setHonorSilentSwitch(!value);
	}

	public static boolean ignoreSilentMode() {
		return getBoolean(KEY_IGNORE_SILENT, false);
	}

	public static void playMusicInBackground(boolean value) {
		put(KEY_MUSIC_BG, value);
	}

	public static boolean playMusicInBackground() {
		return getBoolean(KEY_MUSIC_BG, true);
	}

	// Languages

	public static final String KEY_LANG = "language";

	public static void language(Languages lang) {
		put(KEY_LANG, lang.code());
	}

	public static Languages language() {
		String code = getString(KEY_LANG, null);
		if (code == null) {
			return Languages.matchLocale(Locale.getDefault());
		} else {
			return Languages.matchCode(code);
		}
	}

	// Window management (desktop only atm)

	public static final String KEY_WINDOW_WIDTH = "window_width";
	public static final String KEY_WINDOW_HEIGHT = "window_height";
	public static final String KEY_WINDOW_MAXIMIZED = "window_maximized";
	public static final String KEY_FULLSCREEN_MONITOR = "fullscreen_monitor";

	// Customization

	public static final String KEY_CUSTOM_MODE = "custom_mode";
	public static final String KEY_HERO_ATTACK_STRENGTH = "hero_attack_strength";
	public static final String KEY_HERO_HEALTH_MULTIPLIER = "hero_health_multiplier";
	public static final String KEY_HERO_SPEED_MULTIPLIER = "hero_speed_multiplier";
	public static final String KEY_HERO_INVULNERABLE = "hero_invulnerable";
	public static final String KEY_HERO_INFINITE_HUNGER = "hero_infinite_hunger";

	public static final String KEY_RANDOMIZER_DRAFT = "randomizer_draft_config";

	public static void randomizerDraft(String json) {
		put(KEY_RANDOMIZER_DRAFT, json != null ? json : "");
	}

	public static String randomizerDraft() {
		return getString(KEY_RANDOMIZER_DRAFT, "");
	}

	private static void onModeChanged(boolean refreshTheme) {
		if (refreshTheme) {
			CUSTOM_TEXT_COLOR_VERSION++;
			try {
				com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager.refresh();
			} catch (Throwable ignored) {
			}
		}
		try {
			Badges.unload();
		} catch (Throwable ignored) {
		}
		try {
			Rankings.INSTANCE.unload();
		} catch (Throwable ignored) {
		}
		try {
			com.shatteredpixel.shatteredpixeldungeon.journal.Journal.unload();
		} catch (Throwable ignored) {
		}
	}

	public static void customMode(boolean value) {
		boolean prevCustom = GameSettings.getBoolean(KEY_CUSTOM_MODE, false);
		boolean prevRand = GameSettings.getBoolean(KEY_RANDOMIZER_MODE, false);
		boolean prevMod = GameSettings.getBoolean(KEY_MODDED_MODE, false);
		boolean changed = (prevCustom != value) || (value && (prevRand || prevMod));
		if (changed) {
			try { Badges.saveGlobal(); } catch (Throwable ignored) {}
			try { com.shatteredpixel.shatteredpixeldungeon.journal.Journal.saveGlobal(); } catch (Throwable ignored) {}
		}
		put(KEY_CUSTOM_MODE, value);
		if (value) {
			put(KEY_MODDED_MODE, false);
			put(KEY_RANDOMIZER_MODE, false);
		}
		if (changed) {
			onModeChanged(prevCustom != value);
		}
	}

	public static boolean customMode() {
		return GameSettings.getBoolean(KEY_CUSTOM_MODE, false);
	}

	public static final String KEY_RANDOMIZER_MODE = "randomizer_mode";

	public static void randomizerMode(boolean value) {
		boolean prevCustom = GameSettings.getBoolean(KEY_CUSTOM_MODE, false);
		boolean prevRand = GameSettings.getBoolean(KEY_RANDOMIZER_MODE, false);
		boolean prevMod = GameSettings.getBoolean(KEY_MODDED_MODE, false);
		boolean changed = (prevRand != value) || (value && (prevCustom || prevMod));
		if (changed) {
			try { Badges.saveGlobal(); } catch (Throwable ignored) {}
			try { com.shatteredpixel.shatteredpixeldungeon.journal.Journal.saveGlobal(); } catch (Throwable ignored) {}
		}
		put(KEY_RANDOMIZER_MODE, value);
		if (value) {
			put(KEY_MODDED_MODE, false);
			put(KEY_CUSTOM_MODE, false);
		}
		if (changed) {
			onModeChanged(value && prevCustom);
		}
	}

	public static boolean randomizerMode() {
		return GameSettings.getBoolean(KEY_RANDOMIZER_MODE, false);
	}

	public static final String KEY_MODDED_MODE = "modded_mode";

	public static void moddedMode(boolean value) {
		boolean prevCustom = GameSettings.getBoolean(KEY_CUSTOM_MODE, false);
		boolean prevRand = GameSettings.getBoolean(KEY_RANDOMIZER_MODE, false);
		boolean prevMod = GameSettings.getBoolean(KEY_MODDED_MODE, false);
		boolean changed = (prevMod != value) || (value && (prevCustom || prevRand));
		if (changed) {
			try { Badges.saveGlobal(); } catch (Throwable ignored) {}
			try { com.shatteredpixel.shatteredpixeldungeon.journal.Journal.saveGlobal(); } catch (Throwable ignored) {}
		}
		put(KEY_MODDED_MODE, value);
		if (value) {
			put(KEY_CUSTOM_MODE, false);
			put(KEY_RANDOMIZER_MODE, false);
		}
		if (changed) {
			onModeChanged(value && prevCustom);
		}
	}

	public static boolean moddedMode() {
		return GameSettings.getBoolean(KEY_MODDED_MODE, false);
	}

	public static void clearAllModes() {
		boolean prevCustom = GameSettings.getBoolean(KEY_CUSTOM_MODE, false);
		boolean prevRand = GameSettings.getBoolean(KEY_RANDOMIZER_MODE, false);
		boolean prevMod = GameSettings.getBoolean(KEY_MODDED_MODE, false);
		boolean changed = prevCustom || prevRand || prevMod;
		if (changed) {
			try { Badges.saveGlobal(); } catch (Throwable ignored) {}
			try { com.shatteredpixel.shatteredpixeldungeon.journal.Journal.saveGlobal(); } catch (Throwable ignored) {}
		}
		put(KEY_CUSTOM_MODE, false);
		put(KEY_RANDOMIZER_MODE, false);
		put(KEY_MODDED_MODE, false);
		if (changed) {
			onModeChanged(prevCustom);
		}
	}

	public static void windowResolution(Point p) {
		put(KEY_WINDOW_WIDTH, p.x);
		put(KEY_WINDOW_HEIGHT, p.y);
	}

	public static Point windowResolution() {
		return new Point(
				getInt(KEY_WINDOW_WIDTH, 800, 720, Integer.MAX_VALUE),
				getInt(KEY_WINDOW_HEIGHT, 600, 400, Integer.MAX_VALUE));
	}

	public static void windowMaximized(boolean value) {
		put(KEY_WINDOW_MAXIMIZED, value);
	}

	public static boolean windowMaximized() {
		return getBoolean(KEY_WINDOW_MAXIMIZED, false);
	}

	public static void fulLScreenMonitor(int value) {
		put(KEY_FULLSCREEN_MONITOR, value);
	}

	public static int fulLScreenMonitor() {
		return getInt(KEY_FULLSCREEN_MONITOR, 0);
	}

	public static final String KEY_LAST_SEEN_CHANGELOG = "last_seen_changelog";
	public static final String KEY_LAST_NOTIFIED_UPDATE = "last_notified_update";

	public static void lastSeenChangelog(int versionCode) {
		put(KEY_LAST_SEEN_CHANGELOG, versionCode);
	}

	public static int lastSeenChangelog() {
		return getInt(KEY_LAST_SEEN_CHANGELOG, 0);
	}

	public static void lastNotifiedUpdate(int versionCode) {
		put(KEY_LAST_NOTIFIED_UPDATE, versionCode);
	}

	public static int lastNotifiedUpdate() {
		return getInt(KEY_LAST_NOTIFIED_UPDATE, 0);
	}
}
