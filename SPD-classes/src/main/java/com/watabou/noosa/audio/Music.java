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

package com.watabou.noosa.audio;

import com.badlogic.gdx.Gdx;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

public enum Music {

	INSTANCE;

	private com.badlogic.gdx.audio.Music player;

	private String lastPlayed;
	private boolean looping;

	private boolean enabled = true;
	private float volume = 1f;

	private float fadeTime = -1f;
	private float fadeTotal = -1f;
	private Callback onFadeOut = null;

	String[] trackList;
	float[] trackChances;
	private final ArrayList<String> trackQueue = new ArrayList<>();
	private HashMap<String, com.badlogic.gdx.audio.Music> trackPlayers = new HashMap<>();
	boolean shuffle = false;

	// Remember original caller-requested music so changing Jukebox back to Default restores it
	private String[] requestedTrackList;
	private float[] requestedTrackChances;
	private boolean requestedShuffle = false;

	// Cached custom audio settings (refreshed lazily and on every UI/mode change)
	private boolean customSettingsLoaded = false;
	private boolean customModeActive = false;
	private boolean customMuteAll = false;
	private float customMasterVol = 1.0f;
	private float customMusicVol = 1.0f;
	private int customJukeboxMode = 0; // 0=Default, 1=Shuffle All, 2=Sewers, 3=Prison, 4=Caves, 5=City, 6=Halls, 7=Bosses
	private boolean customMusicPack = true;

	private static final String[] JUKEBOX_ALL_REGIONS = {
		"music/sewers_1.ogg", "music/sewers_2.ogg", "music/sewers_3.ogg",
		"music/prison_1.ogg", "music/prison_2.ogg", "music/prison_3.ogg",
		"music/caves_1.ogg",  "music/caves_2.ogg",  "music/caves_3.ogg",
		"music/city_1.ogg",   "music/city_2.ogg",   "music/city_3.ogg",
		"music/halls_1.ogg",  "music/halls_2.ogg",  "music/halls_3.ogg"
	};
	private static final String[] JUKEBOX_SEWERS = { "music/sewers_1.ogg", "music/sewers_2.ogg", "music/sewers_3.ogg" };
	private static final String[] JUKEBOX_PRISON = { "music/prison_1.ogg", "music/prison_2.ogg", "music/prison_3.ogg" };
	private static final String[] JUKEBOX_CAVES  = { "music/caves_1.ogg",  "music/caves_2.ogg",  "music/caves_3.ogg" };
	private static final String[] JUKEBOX_CITY   = { "music/city_1.ogg",   "music/city_2.ogg",   "music/city_3.ogg" };
	private static final String[] JUKEBOX_HALLS  = { "music/halls_1.ogg",  "music/halls_2.ogg",  "music/halls_3.ogg" };
	private static final String[] JUKEBOX_BOSSES = {
		"music/sewers_boss.ogg", "music/prison_boss.ogg", "music/caves_boss.ogg",
		"music/city_boss.ogg", "music/halls_boss.ogg"
	};

	private static String[] jukeboxTracksForMode(int mode) {
		switch (mode) {
			case 1: return JUKEBOX_ALL_REGIONS.clone();
			case 2: return JUKEBOX_SEWERS.clone();
			case 3: return JUKEBOX_PRISON.clone();
			case 4: return JUKEBOX_CAVES.clone();
			case 5: return JUKEBOX_CITY.clone();
			case 6: return JUKEBOX_HALLS.clone();
			case 7: return JUKEBOX_BOSSES.clone();
			default: return null;
		}
	}

	private static float[] uniformChances(int len) {
		float[] c = new float[len];
		for (int i = 0; i < len; i++) c[i] = 1f;
		return c;
	}

	public synchronized void play(String assetName, boolean looping) {
		ensureCustomSettingsLoaded();

		// iOS cannot play ogg, so we use an mp3 alternative instead
		if (assetName != null && DeviceCompat.isiOS()) {
			assetName = assetName.replace(".ogg", ".mp3");
		}

		if (player != null && lastPlayed != null && lastPlayed.equals( assetName )) {
			player.setVolume(volumeWithFade());
			if (!isPlaying()){
				player.play();
			}
			return;
		}

		reset();

		lastPlayed = assetName;
		trackList = null;
		requestedTrackList = null;
		requestedTrackChances = null;

		this.looping = looping;
		this.shuffle = false;

		if (!enabled || assetName == null) {
			return;
		}

		play(assetName, null);
	}

	public synchronized void playTracks(String[] tracks, float[] chances, boolean shuffle) {
		ensureCustomSettingsLoaded();

		if (tracks == null || tracks.length == 0 || tracks.length != chances.length) {
			stop();
			return;
		}

		// Save original caller-requested playlist before applying jukebox override
		requestedTrackList = tracks.clone();
		requestedTrackChances = chances.clone();
		requestedShuffle = shuffle;

		playTracksInternal(tracks, chances, shuffle, true);
	}

	private synchronized void playTracksInternal(String[] tracks, float[] chances, boolean shuffle, boolean allowJukeboxOverride) {
		if (tracks == null || tracks.length == 0 || tracks.length != chances.length) {
			stop();
			return;
		}

		String[] activeTracks = tracks.clone();
		float[] activeChances = chances.clone();
		boolean finalShuffle = shuffle;

		// Apply Music Jukebox override when in Custom Mode
		if (allowJukeboxOverride && customModeActive && customJukeboxMode > 0) {
			String[] jb = jukeboxTracksForMode(customJukeboxMode);
			if (jb != null) {
				activeTracks = jb;
				activeChances = uniformChances(jb.length);
				finalShuffle = true;
			}
		}

		// iOS cannot play ogg, so we use an mp3 alternative instead
		if (DeviceCompat.isiOS()) {
			for (int i = 0; i < activeTracks.length; i++) {
				activeTracks[i] = activeTracks[i].replace(".ogg", ".mp3");
			}
		}

		// RANDOMIZATION: Apply randomMusicTracks override from CustomRunConfig
		try {
			Class<?> dungeonClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.Dungeon");
			java.lang.reflect.Method isCustomRunMethod = dungeonClass.getMethod("isCustomRun");
			java.lang.reflect.Field customRunConfigField = dungeonClass.getField("customRunConfig");

			boolean isCustomRun = (Boolean) isCustomRunMethod.invoke(null);
			Object customRunConfig = customRunConfigField.get(null);

			if (isCustomRun && customRunConfig != null) {
				Class<?> configClass = customRunConfig.getClass();
				java.lang.reflect.Field randomizationField = configClass.getField("randomization");
				Object randomization = randomizationField.get(customRunConfig);

				if (randomization != null) {
					Class<?> randClass = randomization.getClass();
					java.lang.reflect.Field randomMusicField = randClass.getField("randomMusicTracks");
					boolean randomMusicTracks = (Boolean) randomMusicField.get(randomization);

					if (randomMusicTracks) {
						finalShuffle = true;
					}
				}
			}
		} catch (Exception e) {
			// Ignore reflection errors, use original shuffle setting
		}

		if (player != null && this.trackList != null && activeTracks.length == trackList.length) {

			// lists are considered the same if they are identical or merely shifted
			// e.g. the regular title theme and the victory theme are considered equivalent
			boolean sameList = false;
			for (int ofs = 0; ofs < activeTracks.length; ofs++) {
				sameList = true;
				for (int j = 0; j < activeTracks.length; j++) {
					int i = (j + ofs) % activeTracks.length;
					if (!activeTracks[i].equals(trackList[j]) || activeChances[i] != trackChances[j]) {
						sameList = false;
						break;
					}
				}
				if (sameList)
					break;
			}

			if (sameList) {
				player.setVolume(volumeWithFade());
				if (!isPlaying()){
					player.play();
				}
				return;
			}
		}

		reset();

		lastPlayed = null;
		trackList = activeTracks;
		trackChances = activeChances;
		trackQueue.clear();

		try {
			for (int i = 0; i < trackList.length; i++) {
				//create all the players we need pre-emptively, so they will be cached
				createPlayer(trackList[i]);
				if (Random.Float() < trackChances[i]) {
					trackQueue.add(trackList[i]);
				}
			}
			if (finalShuffle && trackQueue.size() > 1) {
				Collections.shuffle(trackQueue);
			}
		} catch (Exception e){
			Game.reportException(e);
			//clear any players that may have been created
			reset();
			trackQueue.clear();
		}

		this.looping = false;
		this.shuffle = finalShuffle;

		if (!enabled || trackQueue.isEmpty()) {
			return;
		}

		play(trackQueue.remove(0), trackLooper);
	}

	public synchronized void fadeOut(float duration, Callback onComplete) {
		if (fadeTotal == -1f) {
			fadeTotal = duration;
			fadeTime = 0f;
		} else {
			fadeTime = (fadeTime / fadeTotal) * duration;
			fadeTotal = duration;
		}
		onFadeOut = onComplete;
	}

	public synchronized void update() {
		if (fadeTotal > 0f && !paused) {
			fadeTime += Game.elapsed;

			if (player != null) {
				player.setVolume(volumeWithFade());
			}

			if (fadeTime >= fadeTotal) {
				fadeTime = fadeTotal = -1f;
				if (onFadeOut != null) {
					onFadeOut.call();
				}
			}
		}
	}

	private com.badlogic.gdx.audio.Music.OnCompletionListener trackLooper = new com.badlogic.gdx.audio.Music.OnCompletionListener() {
		@Override
		public void onCompletion(com.badlogic.gdx.audio.Music music) {
			// don't play the next track if we're currently in the middle of a fade
			if (fadeTotal == -1f) {
				playNextTrack(music);
			}
		}
	};

	private synchronized void playNextTrack(com.badlogic.gdx.audio.Music music) {
		if (trackList == null || trackList.length == 0 || music != player || player.isLooping()) {
			return;
		}

		Music.this.stop();

		if (trackQueue.isEmpty()) {
			for (int i = 0; i < trackList.length; i++) {
				if (Random.Float() < trackChances[i]) {
					trackQueue.add(trackList[i]);
				}
			}
			if (shuffle)
				Collections.shuffle(trackQueue);
		}

		if (!enabled || trackQueue.isEmpty()) {
			return;
		}

		play(trackQueue.remove(0), trackLooper);
	};

	private synchronized void play(String track, com.badlogic.gdx.audio.Music.OnCompletionListener listener) {
		try {
			fadeTime = fadeTotal = -1;

			player = createPlayer(track);
			player.setLooping(looping);
			player.setVolume(volumeWithFade());
			if (!paused)
				player.play();
			if (listener != null) {
				player.setOnCompletionListener(listener);
			} else {
				player.setOnCompletionListener(null);
			}
		} catch (Exception e) {
			Game.reportException(e);
			player = null;
		}
	}

	public synchronized void end() {
		lastPlayed = null;
		trackList = null;
		requestedTrackList = null;
		requestedTrackChances = null;
		stop();
	}

	private boolean paused = false;

	public synchronized boolean paused() {
		return paused;
	}

	public synchronized void pause() {
		paused = true;
		if (player != null) {
			player.pause();
		}
	}

	public synchronized void resume() {
		paused = false;
		if (player != null) {
			player.play();
			player.setLooping(looping);
		}
	}

	public synchronized void stop() {
		if (player != null) {
			player.stop();
			player = null;
		}
	}

	public synchronized void reset() {
		if (player != null) {
			player.stop();
			player = null;
		}
		for (com.badlogic.gdx.audio.Music cached : trackPlayers.values()){
			cached.dispose();
		}
		trackPlayers.clear();
	}

	private com.badlogic.gdx.audio.Music createPlayer(String asset){
		com.badlogic.gdx.files.FileHandle resolved = null;
		if (Game.assetFileResolver != null) {
			resolved = Game.assetFileResolver.resolve(asset);
		}
		if (resolved != null && resolved.exists()) {
			String cacheKey = "mod:" + resolved.path();
			if (trackPlayers.containsKey(cacheKey)) {
				return trackPlayers.get(cacheKey);
			}
			com.badlogic.gdx.audio.Music player = Gdx.audio.newMusic(resolved);
			trackPlayers.put(cacheKey, player);
			return player;
		}
		if (Game.assetRemapper != null) {
			asset = Game.assetRemapper.remap(asset);
		}
		if (trackPlayers.containsKey(asset)){
			return trackPlayers.get(asset);
		} else {
			com.badlogic.gdx.audio.Music player = Gdx.audio.newMusic(Gdx.files.internal(asset));
			trackPlayers.put(asset, player);
			return player;
		}
	}
	
	public synchronized void volume( float value ) {
		volume = value;
		if (player != null) {
			player.setVolume(volumeWithFade());
		}
	}

	private void ensureCustomSettingsLoaded() {
		if (!customSettingsLoaded) {
			refreshCustomSettings();
		}
	}

	// Refreshes cached custom audio settings from SPDSettings and immediately applies volume / pack / jukebox changes
	public synchronized void refreshVolume() {
		refreshCustomSettings();
	}

	public synchronized void refreshCustomSettings() {
		boolean prevCustomMode = customModeActive;
		boolean prevCustomPack = customMusicPack;
		int prevJukebox = customJukeboxMode;

		boolean newCustomMode = false;
		boolean newMuteAll = false;
		float newMaster = 1.0f;
		float newMusic = 1.0f;
		int newJukebox = 0;
		boolean newPack = true;

		try {
			Class<?> spdSettingsClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.SPDSettings");
			java.lang.reflect.Method customModeMethod = spdSettingsClass.getMethod("customMode");
			newCustomMode = (Boolean) customModeMethod.invoke(null);
			if (newCustomMode) {
				java.lang.reflect.Method getBooleanMethod = spdSettingsClass.getMethod("getBoolean", String.class, boolean.class);
				java.lang.reflect.Method getFloatMethod = spdSettingsClass.getMethod("getFloat", String.class, float.class);
				java.lang.reflect.Method getIntMethod = spdSettingsClass.getMethod("getInt", String.class, int.class);

				newMuteAll = (Boolean) getBooleanMethod.invoke(null, "custom_audio_mute_all", false);
				newMaster = (Float) getFloatMethod.invoke(null, "custom_audio_master_volume", 1.0f);
				newMusic = (Float) getFloatMethod.invoke(null, "custom_audio_music_volume", 1.0f);
				newJukebox = (Integer) getIntMethod.invoke(null, "custom_audio_music_jukebox", 0);
				newPack = (Boolean) getBooleanMethod.invoke(null, "custom_audio_custom_pack", true);
			}
		} catch (Exception e) {
			// Fallback to vanilla defaults
		}

		boolean wasLoaded = customSettingsLoaded;
		customSettingsLoaded = true;
		customModeActive = newCustomMode;
		customMuteAll = newMuteAll;
		customMasterVol = Math.max(0f, Math.min(1f, newMaster));
		customMusicVol = Math.max(0f, Math.min(1f, newMusic));
		customJukeboxMode = Math.max(0, Math.min(7, newJukebox));
		customMusicPack = newPack;

		if (wasLoaded && (prevCustomMode != customModeActive || prevCustomPack != customMusicPack)) {
			// Asset remapping source changed: flush cached players and restart active playlist cleanly
			reapplyActivePlayback(true);
		} else if (wasLoaded && prevJukebox != customJukeboxMode) {
			reapplyActivePlayback(false);
		} else if (player != null) {
			player.setVolume(volumeWithFade());
		}
	}

	// Direct zero-reflection update from WndAudio
	public synchronized void applyCustomAudio(boolean muteAll, float masterVol, float musicVol, int jukeboxMode, boolean customPack) {
		boolean prevPack = customMusicPack;
		int prevJukebox = customJukeboxMode;

		customSettingsLoaded = true;
		customModeActive = true;
		customMuteAll = muteAll;
		customMasterVol = Math.max(0f, Math.min(1f, masterVol));
		customMusicVol = Math.max(0f, Math.min(1f, musicVol));
		customJukeboxMode = Math.max(0, Math.min(7, jukeboxMode));
		customMusicPack = customPack;

		if (prevPack != customMusicPack) {
			reapplyActivePlayback(true);
		} else if (prevJukebox != customJukeboxMode) {
			reapplyActivePlayback(false);
		} else if (player != null) {
			player.setVolume(volumeWithFade());
		}
	}

	private synchronized void reapplyActivePlayback(boolean forceResetCache) {
		if (!enabled) {
			if (forceResetCache) reset();
			return;
		}
		if (requestedTrackList != null && requestedTrackChances != null) {
			if (forceResetCache) {
				reset();
				trackList = null;
			}
			playTracksInternal(requestedTrackList, requestedTrackChances, requestedShuffle, true);
		} else if (lastPlayed != null) {
			String track = lastPlayed;
			boolean loop = looping;
			if (forceResetCache) {
				reset();
				lastPlayed = null;
			}
			play(track, loop);
		} else if (forceResetCache) {
			reset();
		}
	}

	// Plays a live preview track for WndAudio's "Preview Music" button
	public synchronized void previewCurrentSelection() {
		refreshCustomSettings();
		if (!enabled || customMuteAll) return;

		String[] previewList = jukeboxTracksForMode(customJukeboxMode);
		if (previewList != null && previewList.length > 0) {
			String pick = previewList[Random.Int(previewList.length)];
			if (DeviceCompat.isiOS()) pick = pick.replace(".ogg", ".mp3");
			play(pick, null);
		} else if (player != null) {
			player.setVolume(volumeWithFade());
			if (!isPlaying()) player.play();
		} else {
			String fallback = DeviceCompat.isiOS() ? "music/theme_1.mp3" : "music/theme_1.ogg";
			play(fallback, null);
		}
	}

	public synchronized boolean isCustomMusicPackEnabled() {
		ensureCustomSettingsLoaded();
		return !customModeActive || customMusicPack;
	}

	// CUSTOM AUDIO INTEGRATION - Cached volume multiplier (0 when muted)
	public synchronized float getCustomVolumeMultiplier() {
		ensureCustomSettingsLoaded();
		if (!customModeActive) return 1.0f;
		if (customMuteAll) return 0f;
		return customMasterVol * customMusicVol;
	}

	private synchronized float volumeWithFade() {
		// CUSTOM AUDIO INTEGRATION - Apply cached custom volume multiplier
		float baseVolume = volume * getCustomVolumeMultiplier();

		if (fadeTotal > 0f) {
			return Math.max(0, baseVolume * ((fadeTotal - fadeTime) / fadeTotal));
		} else {
			return baseVolume;
		}
	}

	public synchronized boolean isPlaying() {
		return player != null && player.isPlaying();
	}

	public synchronized void enable(boolean value) {
		enabled = value;
		if (isPlaying() && !value) {
			stop();
		} else if (!isPlaying() && value) {
			if (requestedTrackList != null) {
				playTracksInternal(requestedTrackList, requestedTrackChances, requestedShuffle, true);
			} else if (trackList != null) {
				playTracksInternal(trackList, trackChances, shuffle, false);
			} else if (lastPlayed != null) {
				play(lastPlayed, looping);
			}
		}
	}

	public synchronized boolean isEnabled() {
		return enabled;
	}

}
