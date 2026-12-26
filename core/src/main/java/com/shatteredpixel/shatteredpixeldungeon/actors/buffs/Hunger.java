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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.customizer.CustomizerSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Hunger extends Buff implements Hero.Doom {

	public static final float HUNGRY	= 300f;
	public static final float STARVING	= 450f;

	// FIX LOW Hu-3: Extract magic numbers to named constants
	private static final int DEPTH_DAMAGE_DIVISOR = 5;  // Damage increases every 5 floors
	private static final int HP_SCALING_DIVISOR = 50;   // 1 damage per 50 max HP
	private static final int MAX_DAMAGE_PERCENT = 10;   // Cap at 10% of max HP

	// FIX MEDIUM R-3: Extract weakness duration to constant
	private static final float WEAKNESS_DURATION_ON_STARVE = 15f;  // Turns of weakness when starving

	private float level;
	private float partialDamage;

	private static final String LEVEL			= "level";
	private static final String PARTIALDAMAGE 	= "partialDamage";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( LEVEL, level );
		bundle.put( PARTIALDAMAGE, partialDamage );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		level = bundle.getFloat( LEVEL );
		partialDamage = bundle.getFloat(PARTIALDAMAGE);
	}

	/**
	 * FIX Bug Hu-2: Calculate starvation damage that scales with depth and custom run settings
	 */
	private int calculateStarvationDamage(Hero hero) {
		// Base damage scales with depth (harder at deeper levels)
		// FIX LOW Hu-3: Use named constant instead of magic number
		int baseDamage = 1 + (Dungeon.depth / DEPTH_DAMAGE_DIVISOR);

		// Scale with max HP - more threatening for tankier heroes
		// FIX LOW Hu-3: Use named constant instead of magic number
		int hpScaledDamage = Math.max(1, hero.HT / HP_SCALING_DIVISOR);

		// Use higher of the two
		int damage = Math.max(baseDamage, hpScaledDamage);

		// Apply custom run hunger rate multiplier
		if (Dungeon.isCustomRun() && Dungeon.customRunConfig != null
				&& Dungeon.customRunConfig.resources != null) {
			float hungerMult = Dungeon.customRunConfig.resources.hungerRate;

			// Higher hunger rate = more dangerous starvation
			// 2.0x hunger rate = 2.0x starvation damage
			damage = Math.round(damage * hungerMult);
		}

		// Cap to prevent instant death but make it threatening
		// FIX LOW Hu-3: Use named constant instead of magic number
		damage = Math.min(damage, hero.HT / MAX_DAMAGE_PERCENT); // Max 10% of HP

		return Math.max(1, damage); // Minimum 1
	}

	@Override
	public boolean act() {

		if (Dungeon.level.locked
				|| Dungeon.level instanceof VaultLevel
				|| target.buff(WellFed.class) != null
				|| (SPDSettings.intro() && Dungeon.isOriginalGame())
				|| target.buff(ScrollOfChallenge.ChallengeArena.class) != null
				|| com.shatteredpixel.shatteredpixeldungeon.Customizations.heroInfiniteHunger()){
			spend(TICK);
			return true;
		}

		if (target.isAlive() && target instanceof Hero) {

			Hero hero = (Hero)target;

			if (isStarving()) {

				// Get hunger effect mode from customizer (never applies in Randomizer mode)
				int hungerEffect = Dungeon.isRandomizerRun() ? 0 : SPDSettings.getInt(
						com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.MECH_HUNGER_EFFECT, 0);

				switch(hungerEffect) {
					case 0: // NORMAL - apply standard hunger damage
						partialDamage += target.HT/1000f;
						if (partialDamage > 1){
							target.damage( (int)partialDamage, this);
							partialDamage -= (int)partialDamage;
						}
						break;

					case 1: // WEAKNESS ONLY - no damage, just weakness debuff
						if (hero.buff(Weakness.class) == null) {
							// FIX R-3: Apply meaningful weakness debuff when starving
							Buff.affect(hero, Weakness.class, WEAKNESS_DURATION_ON_STARVE);
						}
						break;

					case 2: // DOUBLE DAMAGE - 2x hunger damage rate
						partialDamage += (target.HT/1000f) * 2f;
						if (partialDamage > 1){
							target.damage( (int)partialDamage, this);
							partialDamage -= (int)partialDamage;
						}
						break;

					case 3: // INSTANT DEATH - immediate death when starving
						target.damage(target.HP + 10, this); // Overkill to ensure death
						// FIX Bug Hu-1: Detach buff after dealing fatal damage to prevent infinite loop
						if (!target.isAlive()) {
							detach();
						}
						break;
				}

			} else {

				float hungerDelay = 1f;
				if (target.buff(Shadows.class) != null){
					hungerDelay *= 1.5f;
				}
				hungerDelay /= SaltCube.hungerGainMultiplier();

				float hungerGain = 1f / hungerDelay;
				if (Dungeon.isRandomizerRun()) {
					if (Dungeon.customRunConfig != null && Dungeon.customRunConfig.randomization != null
							&& Dungeon.customRunConfig.randomization.randomHunger) {
						float randHungerRate = com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer
								.getRandomizedHungerRate(Dungeon.customRunConfig.randomization, Dungeon.seed, Dungeon.depth);
						hungerGain *= randHungerRate;
					}
				} else {
					// Apply custom hunger rate multiplier (0.0x = no drain, 3.0x = 3x drain)
					float hungerRate = SPDSettings.getFloat(
							com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys.HUNGER_RATE_MULTIPLIER, 1.0f);
					if (hungerRate <= 0f) {
						spend(TICK);
						return true;
					}
					hungerGain *= hungerRate;
				}

				float newLevel = level + hungerGain;
				if (newLevel >= STARVING) {

					GLog.n( Messages.get(this, "onstarving") );
					int starvationDamage = (com.shatteredpixel.shatteredpixeldungeon.Customizations.isActiveCustomGameplay()
							|| (Dungeon.isCustomRun() && !Dungeon.isRandomizerRun()))
							? calculateStarvationDamage(hero)
							: 1;
					hero.damage( starvationDamage, this );

					hero.interrupt();
					newLevel = STARVING;

				} else if (newLevel >= HUNGRY && level < HUNGRY) {

					GLog.w( Messages.get(this, "onhungry") );

					if (Dungeon.isOriginalGame() && !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_FOOD)){
						GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_FOOD);
					}

				}
				level = newLevel;

			}
			
			spend( TICK );

		} else {

			diactivate();

		}

		return true;
	}

	public void satisfy( float energy ) {
		affectHunger( energy, false );
	}

	public void affectHunger(float energy ){
		affectHunger( energy, false );
	}

	public void affectHunger(float energy, boolean overrideLimits ) {

		if (energy < 0 && com.shatteredpixel.shatteredpixeldungeon.Customizations.heroInfiniteHunger()) {
			return;
		}

		if (energy < 0 && target.buff(WellFed.class) != null){
			target.buff(WellFed.class).left += energy;
			BuffIndicator.refreshHero();
			return;
		}

		float oldLevel = level;

		level -= energy;
		if (level < 0 && !overrideLimits) {
			level = 0;
		} else if (level > STARVING) {
			float excess = level - STARVING;
			level = STARVING;
			partialDamage += excess * (target.HT/1000f);
			if (partialDamage > 1f){
				target.damage( (int)partialDamage, this );
				partialDamage -= (int)partialDamage;
			}
		}

		if (oldLevel < HUNGRY && level >= HUNGRY){
			GLog.w( Messages.get(this, "onhungry") );
		} else if (oldLevel < STARVING && level >= STARVING){
			GLog.n( Messages.get(this, "onstarving") );
			target.damage( 1, this );
		}

		BuffIndicator.refreshHero();
	}

	public boolean isStarving() {
		return level >= STARVING;
	}

	public int hunger() {
		return (int)Math.ceil(level);
	}

	@Override
	public int icon() {
		if (level < HUNGRY) {
			return BuffIndicator.NONE;
		} else if (level < STARVING) {
			return BuffIndicator.HUNGER;
		} else {
			return BuffIndicator.STARVATION;
		}
	}

	@Override
	public String name() {
		if (level < STARVING) {
			return Messages.get(this, "hungry");
		} else {
			return Messages.get(this, "starving");
		}
	}

	@Override
	public String desc() {
		String result;
		if (level < STARVING) {
			result = Messages.get(this, "desc_intro_hungry");
		} else {
			result = Messages.get(this, "desc_intro_starving");
		}

		result += Messages.get(this, "desc");

		return result;
	}

	@Override
	public void onDeath() {

		Badges.validateDeathFromHunger();

		Dungeon.fail( this );
		GLog.n( Messages.get(this, "ondeath") );
	}
}
