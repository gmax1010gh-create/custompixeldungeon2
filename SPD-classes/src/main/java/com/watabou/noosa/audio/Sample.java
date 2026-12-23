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
import com.badlogic.gdx.audio.Sound;
import com.watabou.noosa.Game;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;

public enum Sample {

	INSTANCE;

	protected HashMap<Object, Sound> ids = new HashMap<>();

	private boolean enabled = true;
	private float globalVolume = 1f;

	// Cached custom audio settings (eliminates reflection on every SFX play)
	private static final String UI_CLICK_ASSET = "sounds/click.mp3";
	private boolean customSettingsLoaded = false;
	private boolean customModeActive = false;
	private boolean customMuteAll = false;
	private float customMasterVol = 1.0f;
	private float customSfxVol = 1.0f;
	private boolean customUiSounds = true;
	private float customSfxPitch = 1.0f;

	public synchronized void refreshCustomSettings() {
		boolean newCustomMode = false;
		boolean newMuteAll = false;
		float newMaster = 1.0f;
		float newSfx = 1.0f;
		boolean newUiSounds = true;
		float newPitch = 1.0f;

		try {
			Class<?> spdSettingsClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.SPDSettings");
			java.lang.reflect.Method customModeMethod = spdSettingsClass.getMethod("customMode");
			newCustomMode = (Boolean) customModeMethod.invoke(null);
			if (newCustomMode) {
				java.lang.reflect.Method getBooleanMethod = spdSettingsClass.getMethod("getBoolean", String.class, boolean.class);
				java.lang.reflect.Method getFloatMethod = spdSettingsClass.getMethod("getFloat", String.class, float.class);

				newMuteAll = (Boolean) getBooleanMethod.invoke(null, "custom_audio_mute_all", false);
				newMaster = (Float) getFloatMethod.invoke(null, "custom_audio_master_volume", 1.0f);
				newSfx = (Float) getFloatMethod.invoke(null, "custom_audio_sfx_volume", 1.0f);
				newUiSounds = (Boolean) getBooleanMethod.invoke(null, "custom_audio_ui_sounds", true);
				newPitch = (Float) getFloatMethod.invoke(null, "custom_audio_sfx_pitch", 1.0f);
			}
		} catch (Exception e) {
			// Fallback to vanilla defaults
		}

		customSettingsLoaded = true;
		customModeActive = newCustomMode;
		customMuteAll = newMuteAll;
		customMasterVol = Math.max(0f, Math.min(1f, newMaster));
		customSfxVol = Math.max(0f, Math.min(1f, newSfx));
		customUiSounds = newUiSounds;
		customSfxPitch = Math.max(0.5f, Math.min(1.5f, newPitch));
	}

	public synchronized void applyCustomSettings(boolean muteAll, float masterVol, float sfxVol, boolean uiSounds, float sfxPitch) {
		customSettingsLoaded = true;
		customModeActive = true;
		customMuteAll = muteAll;
		customMasterVol = Math.max(0f, Math.min(1f, masterVol));
		customSfxVol = Math.max(0f, Math.min(1f, sfxVol));
		customUiSounds = uiSounds;
		customSfxPitch = Math.max(0.5f, Math.min(1.5f, sfxPitch));
	}

	public synchronized void reset() {

		for (Sound sound : ids.values()){
			sound.dispose();
		}
		
		ids.clear();
		delayedSFX.clear();

	}

	public synchronized void pause() {
		for (Sound sound : ids.values()) {
			sound.pause();
		}
	}

	public synchronized void resume() {
		for (Sound sound : ids.values()) {
			sound.resume();
		}
	}

	public synchronized void load( final String asset){
		if (asset != null) {
			try {
				com.badlogic.gdx.files.FileHandle handle = null;
				if (Game.assetFileResolver != null) {
					handle = Game.assetFileResolver.resolve(asset);
				}
				if (handle == null || !handle.exists()) {
					String path = asset;
					if (Game.assetRemapper != null) {
						path = Game.assetRemapper.remap(path);
					}
					handle = Gdx.files.internal(path);
				}
				Sound newSound = Gdx.audio.newSound(handle);
				ids.put(asset, newSound);
			} catch (Exception e){
				Game.reportException(e);
			}
		}
	}

	private static final LinkedList<String> loadingQueue = new LinkedList<>();

	//queues multiple assets for loading, which happens in update()
	// this prevents blocking while we load many assets
	public void load( final String[] assets ) {
		synchronized (loadingQueue) {
			for (String asset : assets) {
				if (!ids.containsKey(asset) && !loadingQueue.contains(asset)) {
					loadingQueue.add(asset);
				}
			}
		}
	}

	public synchronized void unload( Object src ) {
		if (ids.containsKey( src )) {
			ids.get( src ).dispose();
			ids.remove( src );
		}
	}

	public long play( Object id ) {
		return play( id, 1 );
	}

	public long play( Object id, float volume ) {
		return play( id, volume, volume, 1 );
	}
	
	public long play( Object id, float volume, float pitch ) {
		return play( id, volume, volume, pitch );
	}
	
	public synchronized long play( Object id, float leftVolume, float rightVolume, float pitch ) {
		if (!customSettingsLoaded) {
			refreshCustomSettings();
		}

		float volume = Math.max(leftVolume, rightVolume);
		float pan = rightVolume - leftVolume;

		if (customModeActive) {
			if (customMuteAll) {
				return -1;
			}
			if (!customUiSounds && UI_CLICK_ASSET.equals(id)) {
				return -1;
			}
			volume = volume * customMasterVol * customSfxVol;
			pitch = Math.max(0.5f, Math.min(2.0f, pitch * customSfxPitch));
		}

		if (enabled && volume > 0f && ids.containsKey( id )) {
			return ids.get(id).play( globalVolume*volume, pitch, pan );
		} else {
			return -1;
		}
	}

	private class DelayedSoundEffect{
		Object id;
		float delay;

		float leftVol;
		float rightVol;
		float pitch;
	}

	private static final HashSet<DelayedSoundEffect> delayedSFX = new HashSet<>();

	public void playDelayed( Object id, float delay ){
		playDelayed( id, delay, 1 );
	}

	public void playDelayed( Object id, float delay, float volume ) {
		playDelayed( id, delay, volume, volume, 1 );
	}

	public void playDelayed( Object id, float delay, float volume, float pitch ) {
		playDelayed( id, delay, volume, volume, pitch );
	}

	public void playDelayed( Object id, float delay, float leftVolume, float rightVolume, float pitch ) {
		if (delay <= 0) {
			play(id, leftVolume, rightVolume, pitch);
			return;
		}
		DelayedSoundEffect sfx = new DelayedSoundEffect();
		sfx.id = id;
		sfx.delay = delay;
		sfx.leftVol = leftVolume;
		sfx.rightVol = rightVolume;
		sfx.pitch = pitch;
		synchronized (delayedSFX) {
			delayedSFX.add(sfx);
		}
	}

	public void update(){
		synchronized (loadingQueue) {
			if (!loadingQueue.isEmpty()) {
				load(loadingQueue.poll());
			}
		}

		synchronized (delayedSFX) {
			if (delayedSFX.isEmpty()) return;
			for (DelayedSoundEffect sfx : delayedSFX.toArray(new DelayedSoundEffect[0])) {
				sfx.delay -= Game.elapsed;
				if (sfx.delay <= 0) {
					delayedSFX.remove(sfx);
					play(sfx.id, sfx.leftVol, sfx.rightVol, sfx.pitch);
				}
			}
		}
	}

	public void enable( boolean value ) {
		enabled = value;
	}

	public void volume( float value ) {
		globalVolume = value;
	}

	public boolean isEnabled() {
		return enabled;
	}
	
}