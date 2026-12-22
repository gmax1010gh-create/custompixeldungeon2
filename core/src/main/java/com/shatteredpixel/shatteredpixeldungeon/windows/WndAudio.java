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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

import java.util.Locale;

/**
 * Overhauled Audio customization window built on WndCustomizationBase.
 *
 * Features:
 * - Full-width responsive sliders with live % / x readouts (no duplicate labels)
 * - Immediate zero-reflection live updates to Music.INSTANCE & Sample.INSTANCE
 * - Working UI Clicks toggle, Mute All, SFX Pitch Shift, Music Jukebox & Custom Pack toggle
 * - Live "Test SFX" and "Preview Music" buttons
 */
public class WndAudio extends WndCustomizationBase {

    private static final String[] JUKEBOX_OPTIONS = {
            "Default (Region)",
            "Shuffle All Regions",
            "Sewers",
            "Prison",
            "Caves",
            "City",
            "Demon Halls",
            "Boss Themes"
    };

    public WndAudio() {
        super("Audio", Icons.AUDIO);
        initUI();
    }

    @Override
    protected String getCategoryId() {
        return CustomizationKeys.CAT_AUDIO;
    }

    @Override
    protected int getPreferredMaxWidth() {
        return 300;
    }

    @Override
    protected int getPreferredMaxHeight() {
        return 264;
    }

    private void syncAudioEngines() {
        boolean muteAll = SPDSettings.getBoolean(CustomizationKeys.AUDIO_MUTE_ALL, false);
        float master = SPDSettings.getFloat(CustomizationKeys.AUDIO_MASTER_VOLUME, 1.0f);
        float music = SPDSettings.getFloat(CustomizationKeys.AUDIO_MUSIC_VOLUME, 1.0f);
        float sfx = SPDSettings.getFloat(CustomizationKeys.AUDIO_SFX_VOLUME, 1.0f);
        boolean uiSounds = SPDSettings.getBoolean(CustomizationKeys.AUDIO_UI_SOUNDS, true);
        float pitch = SPDSettings.getFloat(CustomizationKeys.AUDIO_SFX_PITCH, 1.0f);
        int jukebox = SPDSettings.getInt(CustomizationKeys.AUDIO_MUSIC_JUKEBOX, 0);
        boolean customPack = SPDSettings.getBoolean(CustomizationKeys.AUDIO_CUSTOM_MUSIC_PACK, true);

        Music.INSTANCE.applyCustomAudio(muteAll, master, music, jukebox, customPack);
        Sample.INSTANCE.applyCustomSettings(muteAll, master, sfx, uiSounds, pitch);
    }

    private void playTestSfx() {
        syncAudioEngines();
        String sfx = Random.oneOf(
                Assets.Sounds.GOLD,
                Assets.Sounds.ITEM,
                Assets.Sounds.HIT,
                Assets.Sounds.EVOKE,
                Assets.Sounds.SECRET,
                Assets.Sounds.DEWDROP
        );
        Sample.INSTANCE.play(sfx);
    }

    @Override
    protected float buildSingleContent(Component content, float cw) {
        float y = 4f;

        // Explain relationship with vanilla audio sliders clearly
        int vanillaMusic = SPDSettings.musicVol() * 10;
        int vanillaSfx = SPDSettings.SFXVol() * 10;
        y = addInfoBanner(content, y,
                "Multiplies with Game Settings audio (Music: " + vanillaMusic + "%, SFX: " + vanillaSfx + "%). Changes apply live and are global.",
                0xBBBBCC);

        // ===== VOLUME MIXER =====
        y = addSectionHeader(content, y, Icons.AUDIO, "Volume Mixer");

        y = addFloatSliderRow(content, y, "Master Volume", CustomizationKeys.AUDIO_MASTER_VOLUME,
                0.0f, 1.0f, 0.05f, 1.0f, "0%", "100%",
                v -> Math.round(v * 100f) + "%",
                "Global volume multiplier applied on top of both Music and Sound Effects.",
                v -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_MASTER_VOLUME, v);
                    syncAudioEngines();
                });

        y = addFloatSliderRow(content, y, "Music Volume", CustomizationKeys.AUDIO_MUSIC_VOLUME,
                0.0f, 1.0f, 0.05f, 1.0f, "0%", "100%",
                v -> Math.round(v * 100f) + "%",
                "Custom music volume multiplier. Updates currently playing music immediately.",
                v -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_MUSIC_VOLUME, v);
                    syncAudioEngines();
                });

        y = addFloatSliderRow(content, y, "Sound Effects Volume", CustomizationKeys.AUDIO_SFX_VOLUME,
                0.0f, 1.0f, 0.05f, 1.0f, "0%", "100%",
                v -> Math.round(v * 100f) + "%",
                "Custom sound effects multiplier. Plays a preview chime when released.",
                v -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_SFX_VOLUME, v);
                    playTestSfx();
                });

        y = addToggleRow(content, y, "Mute All Audio", CustomizationKeys.AUDIO_MUTE_ALL, false,
                "Immediately silences all music and sound effects in Custom Mode.",
                value -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_MUTE_ALL, value);
                    syncAudioEngines();
                });

        // ===== SOUND EFFECTS & MUSIC =====
        y = addSectionHeader(content, y, Icons.PREFS, "Effects & Jukebox");

        y = addToggleRow(content, y, "UI Click Sounds", CustomizationKeys.AUDIO_UI_SOUNDS, true,
                "Enables or mutes button click sounds across menus and HUD windows.",
                value -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_UI_SOUNDS, value);
                    syncAudioEngines();
                });

        y = addFloatSliderRow(content, y, "SFX Pitch Shift", CustomizationKeys.AUDIO_SFX_PITCH,
                0.5f, 1.5f, 0.05f, 1.0f, "0.5x", "1.5x",
                v -> String.format(Locale.ROOT, "%.2fx", v),
                "Adjusts pitch of all sound effects for a retro deep (0.5x) or playful high (1.5x) sound.",
                v -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_SFX_PITCH, v);
                    playTestSfx();
                });

        y = addDropdownRow(content, y, "Music Jukebox", CustomizationKeys.AUDIO_MUSIC_JUKEBOX,
                JUKEBOX_OPTIONS, 0,
                "Override dungeon region music with a favorite soundtrack or shuffle across every region.",
                idx -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_MUSIC_JUKEBOX, idx);
                    syncAudioEngines();
                });

        y = addToggleRow(content, y, "Use Custom Music Pack", CustomizationKeys.AUDIO_CUSTOM_MUSIC_PACK, true,
                "When enabled, loads tracks from music/custom music/ if available instead of vanilla music.",
                value -> {
                    SPDSettings.put(CustomizationKeys.AUDIO_CUSTOM_MUSIC_PACK, value);
                    syncAudioEngines();
                });

        // ===== LIVE PREVIEW =====
        y = addSectionHeader(content, y, Icons.TARGET, "Live Test");

        y = addTwoButtonRow(content, y,
                "Test SFX", this::playTestSfx,
                "Preview Music", () -> {
                    syncAudioEngines();
                    Music.INSTANCE.previewCurrentSelection();
                });

        return y + 4;
    }

    @Override
    protected void onResetDefaults() {
        Customizations.resetCategory(CustomizationKeys.CAT_AUDIO);
        syncAudioEngines();
        refreshAll();
    }
}
