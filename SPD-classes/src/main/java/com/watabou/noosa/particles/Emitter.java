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

package com.watabou.noosa.particles;

import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class Emitter extends Group {

	protected boolean lightMode = false;
	
	public float x;
	public float y;
	public float width;
	public float height;
	
	protected Visual target;
	public boolean fillTarget = true;
	
	protected float interval;
	protected int quantity;
	
	public boolean on = false;

	private boolean started = false;
	public boolean autoKill = true;
	
	protected int count;
	protected float time;
	
	protected Factory factory;
	
	public void pos( float x, float y ) {
		pos( x, y, 0, 0 );
	}
	
	public void pos( PointF p ) {
		pos( p.x, p.y, 0, 0 );
	}
	
	public void pos( float x, float y, float width, float height ) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		
		target = null;
	}

	public void pos( Visual target ) {
		this.target = target;
	}

	public void pos( Visual target, float x, float y, float width, float height ) {
		pos(x, y, width, height);
		pos(target);
	}
	
	public void burst( Factory factory, int quantity ) {
		start( factory, 0, quantity );
	}
	
	public void pour( Factory factory, float interval ) {
		start( factory, interval, 0 );
	}

	public void start( Factory factory, float interval, int quantity ) {
		//by default the delay is random, up to the interval
		startDelayed( factory, interval, quantity, Random.Float(interval));
	}

	public void startDelayed( Factory factory, float interval, int quantity, float delay ) {
		this.factory = factory;
		this.lightMode = factory.lightMode();

		this.interval = interval;
		this.quantity = quantity;

		count = 0;
		time = interval - delay;

		on = true;
		started = true;
	}

	public static boolean freezeEmitters = false;

	// Custom Particle Density: 0=Off (0.0x), 1=Low (0.35x), 2=Normal (1.0x), 3=High (1.5x)
	private static float particleDensity = 1.0f;
	private static boolean densityLoaded = false;

	public static void setParticleDensity(float density) {
		particleDensity = Math.max(0f, Math.min(2.0f, density));
		densityLoaded = true;
	}

	public static float getParticleDensity() {
		return particleDensity;
	}

	public static void setParticleLevel(int level) {
		switch (level) {
			case 0: setParticleDensity(0f); break;
			case 1: setParticleDensity(0.35f); break;
			case 3: setParticleDensity(1.5f); break;
			case 2:
			default: setParticleDensity(1.0f); break;
		}
	}

	public static void refreshParticleSettings() {
		try {
			Class<?> spdSettingsClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.SPDSettings");
			java.lang.reflect.Method customModeMethod = spdSettingsClass.getMethod("customMode");
			boolean customMode = (Boolean) customModeMethod.invoke(null);
			if (!customMode) {
				setParticleDensity(1.0f);
				return;
			}
			java.lang.reflect.Method getIntMethod = spdSettingsClass.getMethod("getInt", String.class, int.class);
			int level = (Integer) getIntMethod.invoke(null, "custom_perf_particles", 2);
			setParticleLevel(level);
		} catch (Exception e) {
			setParticleDensity(1.0f);
		}
	}

	protected boolean isFrozen(){
		return Game.timeTotal > 1 && freezeEmitters;
	}
	
	@Override
	public void update() {

		if (isFrozen()){
			return;
		}

		if (!densityLoaded) {
			refreshParticleSettings();
		}

		float density = particleDensity;
		if (on) {
			if (density <= 0f) {
				// Off: finish finite bursts cleanly; pause continuous emitters so re-enabling resumes them
				if (quantity > 0) {
					on = false;
				}
			} else if (interval <= 0f) {
				// Instant burst: scale emitted particle count
				int targetQty = quantity > 0 ? Math.max(1, Math.round(quantity * density)) : 1;
				while (count < targetQty) {
					emit( count++ );
				}
				on = false;
			} else {
				// Timed/continuous emission: scale time progression by density
				int targetQty = quantity > 0 ? Math.max(1, Math.round(quantity * density)) : 0;
				time += Game.elapsed * density;
				while (time > interval) {
					time -= interval;
					emit( count++ );
					if (targetQty > 0 && count >= targetQty) {
						on = false;
						break;
					}
				}
			}
		} else if (started && autoKill && countLiving() == 0) {
			kill();
		}
		
		super.update();
	}

	@Override
	public void revive() {
		//ensure certain emitter variables default to true
		started = false;
		visible = true;
		fillTarget = true;
		autoKill = true;
		super.revive();
	}

	protected void emit( int index ) {
		if (target == null) {
			factory.emit(
				this,
				index,
				x + Random.Float( width ),
				y + Random.Float( height ) );
		} else {
			if (fillTarget) {
				factory.emit(
						this,
						index,
						target.x + Random.Float( target.width() ),
						target.y + Random.Float( target.height() ) );
			} else {
				factory.emit(
						this,
						index,
						target.x + x + Random.Float( width ),
						target.y + y + Random.Float( height ) );
			}
		}
	}
	
	@Override
	public void draw() {
		if (lightMode) {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		} else {
			super.draw();
		}
	}
	
	abstract public static class Factory {
		
		abstract public void emit( Emitter emitter, int index, float x, float y );
		
		public boolean lightMode() {
			return false;
		}
	}
}
