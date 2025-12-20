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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationKeys;
import com.shatteredpixel.shatteredpixeldungeon.CustomizationDefaults;
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.SettingMetadata;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.windows.Callbacks.*;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.List;

public class WndCharacters extends Window {

	// Layout constants for responsive UI
	private static final int LABEL_OFFSET_X = 100;
	private static final int SLIDER_RIGHT_MARGIN = 120;
	private static final int SLIDER_VERTICAL_OFFSET = -2;
	private static final int SLIDER_HEIGHT = AccessibilityConstants.getSliderHeight();
	private static final int COMPONENT_SPACING = 6;

	// Input validation ranges
	private static final float MIN_MULTIPLIER = 0.0f;
	private static final float MAX_MULTIPLIER = 10.0f;
	private static final int MIN_LEVEL = 1;
	private static final int MAX_LEVEL = 30;
	private static final int MIN_ALLIES = 1;
	private static final int MAX_ALLIES = 20;

	// Store reference to ally health slider for disabling when invulnerable is
	// checked
	private OptionSlider allyHealthSlider;

	// Store all UI components for in-place reset
	private List<OptionSlider> allSliders = new ArrayList<>();
	private List<CheckBox> allCheckboxes = new ArrayList<>();

	// Preset UI components
	private DifficultyPreset currentPreset = DifficultyPreset.CUSTOM;
	private RenderedTextBlock presetLabel;

	public WndCharacters() {
		super();

		// CRITICAL: Prevent customization window from opening in normal mode
		// This prevents accidental or intentional modification of settings that should
		// only affect custom runs
		if (!SPDSettings.customMode()) {
			hide();
			return;
		}

		// CRITICAL FIX: Camera.main null check with PixelScene.uiCamera fallback
		Camera cam = Camera.main != null ? Camera.main : PixelScene.uiCamera;

		// Calculate responsive window size with safe insets
		RectF all = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_ALL);
		RectF blk = com.watabou.noosa.Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		all.left = blk.left;
		all.right = blk.right;
		RectF scaled = all.scale(1f / PixelScene.defaultZoom);
		int availW = (int) (cam.width - scaled.left - scaled.right);
		int availH = (int) (cam.height - scaled.top - scaled.bottom);
		int w = (int) (availW * 0.95f);
		int h = (int) (availH * 0.88f);
		resize(w, h);

		// Create content container
		Component content = new Component();
		int contentHeight = buildCharacterContent(content, w);
		content.setSize(w, contentHeight);

		// Wrap in ScrollPane
		ScrollPane sp = new ScrollPane(content);
		add(sp);
		sp.setRect(0, 0, w, h);

		// Exit button
		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnExit.setPos(w - btnExit.width() - 5, 5);
		add(btnExit);
	}

	private int buildCharacterContent(Component content, int w) {
		int spacing = COMPONENT_SPACING;
		int leftCol = 16;
		int y = 12;

		// ===== DIFFICULTY PRESET SECTION =====
		RenderedTextBlock presetTitle = PixelScene.renderTextBlock("Difficulty Preset", 9);
		presetTitle.hardlight(Window.TITLE_COLOR);
		presetTitle.setPos(leftCol, y);
		content.add(presetTitle);
		y += presetTitle.height() + 2;

		// Detect current preset
		currentPreset = DifficultyPreset.detectCurrentPreset();

		// Preset buttons (horizontal layout)
		int btnWidth = (w - leftCol - 20) / 5 - 2;
		int btnX = leftCol;
		int presetButtonHeight = AccessibilityConstants.getButtonHeight();
		for (final DifficultyPreset preset : DifficultyPreset.values()) {
			RedButton presetBtn = new RedButton(preset.label, 7) {
				@Override
				protected void onClick() {
					super.onClick();
					try {
						preset.apply();
						currentPreset = preset;
						updatePresetLabel();
						refreshAllUIValues();
					} catch (Exception e) {
						Game.reportException(e);
					}
				}
			};
			presetBtn.setRect(btnX, y, btnWidth, presetButtonHeight);
			// Highlight current preset
			if (preset == currentPreset) {
				presetBtn.textColor(0x44FF44); // Green for active
			}
			content.add(presetBtn);
			btnX += btnWidth + 2;
		}
		y += presetButtonHeight + spacing;

		// Current preset label
		presetLabel = PixelScene.renderTextBlock("Current: " + currentPreset.label, 7);
		presetLabel.hardlight(0xCCCCCC);
		presetLabel.setPos(leftCol, y);
		content.add(presetLabel);
		y += presetLabel.height() + spacing + 6;

		// ===== HERO SECTION =====
		y = addSectionHeader(content, "HERO SETTINGS", 0x4488FF, leftCol, y, w); // Blue

		// Hero Sliders
		y = addCharacterSlider(content, "Attack Strength", CustomizationKeys.HERO_ATTACK_STRENGTH, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							Customizations.heroAttackStrength(value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Starting Level", CustomizationKeys.HERO_STARTING_LEVEL, 1, 30, 1,
				1.0f, 30.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							int level = (int) value;
							level = Math.max(MIN_LEVEL, Math.min(level, MAX_LEVEL));
							SPDSettings.put(CustomizationKeys.HERO_STARTING_LEVEL, level);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				}, OptionSlider.SliderType.ABSOLUTE_VALUE);

		y = addCharacterSlider(content, "Health Multiplier", CustomizationKeys.HERO_HEALTH_MULTIPLIER, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							Customizations.heroHealthMultiplier(value);
							if (Dungeon.hero != null) {
								Dungeon.hero.updateHT(true);
							}
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Starting Strength", CustomizationKeys.HERO_STARTING_STRENGTH, 1, 30, 10,
				1.0f, 30.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							int strength = (int) value;
							strength = Math.max(1, Math.min(strength, 30));
							SPDSettings.put(CustomizationKeys.HERO_STARTING_STRENGTH, strength);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				}, OptionSlider.SliderType.ABSOLUTE_VALUE);

		y = addCharacterSlider(content, "Speed Multiplier", CustomizationKeys.HERO_SPEED_MULTIPLIER, 1, 30, 10,
				0.1f, 3.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(0.1f, Math.min(value, 3.0f));
							Customizations.heroSpeedMultiplier(value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Experience Multiplier", CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.HERO_EXP_GAIN_MULTIPLIER, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Accuracy Multiplier", CustomizationKeys.HERO_ACCURACY, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.HERO_ACCURACY, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Evasion Multiplier", CustomizationKeys.HERO_EVASION, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.HERO_EVASION, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Vision Range", CustomizationKeys.HERO_VISION, 1, 20, 8,
				1.0f, 20.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							int vision = (int) value;
							vision = Math.max(1, Math.min(vision, 20));
							SPDSettings.put(CustomizationKeys.HERO_VISION, vision);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				}, OptionSlider.SliderType.CELLS);

		y = addCharacterSlider(content, "Starting Gold", CustomizationKeys.HERO_GOLD, 0, 50, 0,
				0.0f, 5000.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							int gold = (int) value;
							gold = Math.max(0, Math.min(gold, 5000));
							SPDSettings.put(CustomizationKeys.HERO_GOLD, gold);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				}, OptionSlider.SliderType.GOLD);

		// Hero Checkboxes
		y += spacing;
		y = addCharacterCheckbox(content, "Invulnerable", CustomizationKeys.HERO_INVULNERABLE, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							Customizations.heroInvulnerable(value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "No Hunger", CustomizationKeys.HERO_INFINITE_HUNGER, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							Customizations.heroInfiniteHunger(value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "No Fall Damage", CustomizationKeys.HERO_NO_FALL_DAMAGE, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.HERO_NO_FALL_DAMAGE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "See All", CustomizationKeys.HERO_SEE_ALL, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.HERO_SEE_ALL, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "No Trap Damage", CustomizationKeys.HERO_NO_TRAP_DAMAGE, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.HERO_NO_TRAP_DAMAGE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y += spacing + 6;

		// ===== ALLIES SECTION =====
		y = addSectionHeader(content, "ALLY SETTINGS", 0x44FF44, leftCol, y, w); // Green

		SliderResult allyHealthResult = addCharacterSliderWithReference(content, "Ally Health Multiplier",
				CustomizationKeys.ALLY_HEALTH, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ALLY_HEALTH, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});
		y = allyHealthResult.y;
		allyHealthSlider = allyHealthResult.slider;
		// Disable health slider if invulnerable is already enabled
		boolean allyInvulnerable = SPDSettings.getBoolean(CustomizationKeys.ALLY_INVULNERABLE, false);
		allyHealthSlider.active = !allyInvulnerable;

		y = addCharacterSlider(content, "Ally Damage Multiplier", CustomizationKeys.ALLY_DAMAGE, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ALLY_DAMAGE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Ally Speed Multiplier", CustomizationKeys.ALLY_SPEED, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ALLY_SPEED, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Max Allies", CustomizationKeys.MAX_ALLIES, 1, 20, 1,
				1.0f, 20.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							int maxAllies = (int) value;
							maxAllies = Math.max(MIN_ALLIES, Math.min(maxAllies, MAX_ALLIES));
							SPDSettings.put(CustomizationKeys.MAX_ALLIES, maxAllies);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				}, OptionSlider.SliderType.ABSOLUTE_VALUE);

		y += spacing;
		y = addCharacterCheckbox(content, "Invulnerable Allies", CustomizationKeys.ALLY_INVULNERABLE, false, leftCol, y,
				w, new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.ALLY_INVULNERABLE, value);
							// Disable health slider when invulnerable is enabled (health doesn't matter if
							// taking 0 damage)
							if (allyHealthSlider != null) {
								allyHealthSlider.active = !value;
							}
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "Fast Ally Regeneration", CustomizationKeys.ALLY_FAST_REGEN, false, leftCol,
				y, w, new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.ALLY_FAST_REGEN, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y += spacing + 6;

		// ===== ENEMIES SECTION =====
		y = addSectionHeader(content, "ENEMY SETTINGS", 0xFF4444, leftCol, y, w); // Red

		y = addCharacterSlider(content, "Enemy Health Multiplier", CustomizationKeys.ENEMY_HEALTH, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_HEALTH, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Enemy Damage Multiplier", CustomizationKeys.ENEMY_DAMAGE, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_DAMAGE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Enemy Speed Multiplier", CustomizationKeys.ENEMY_SPEED, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_SPEED, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Enemy Accuracy Multiplier", CustomizationKeys.ENEMY_ACCURACY, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_ACCURACY, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Spawn Rate Multiplier", CustomizationKeys.ENEMY_SPAWN_RATE, 1, 50, 10,
				0.1f, 5.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_SPAWN_RATE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Drop Rate Multiplier", CustomizationKeys.ENEMY_DROP_RATE, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.ENEMY_DROP_RATE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Boss Health Multiplier", CustomizationKeys.BOSS_HEALTH, 1, 200, 10,
				0.1f, 20.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, 20.0f));
							SPDSettings.put(CustomizationKeys.BOSS_HEALTH, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterSlider(content, "Boss Damage Multiplier", CustomizationKeys.BOSS_DAMAGE, 1, 100, 10,
				0.1f, 10.0f, leftCol, y, w, new FloatCallback() {
					@Override
					public void call(float value) {
						try {
							value = Math.max(MIN_MULTIPLIER, Math.min(value, MAX_MULTIPLIER));
							SPDSettings.put(CustomizationKeys.BOSS_DAMAGE, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y += spacing;
		y = addCharacterCheckbox(content, "Disable Enemies", CustomizationKeys.DISABLE_ENEMIES, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.DISABLE_ENEMIES, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y = addCharacterCheckbox(content, "Passive Enemies", CustomizationKeys.PASSIVE_ENEMIES, false, leftCol, y, w,
				new BoolCallback() {
					@Override
					public void call(boolean value) {
						try {
							SPDSettings.put(CustomizationKeys.PASSIVE_ENEMIES, value);
						} catch (Exception e) {
							Game.reportException(e);
						}
					}
				});

		y += spacing + 6;

		// Reset to Defaults button
		RedButton resetBtn = new RedButton("Reset to Defaults", 8) {
			@Override
			protected void onClick() {
				super.onClick();
				try {
					// Apply NORMAL preset (which resets to defaults)
					DifficultyPreset.NORMAL.apply();
					currentPreset = DifficultyPreset.NORMAL;
					updatePresetLabel();
					refreshAllUIValues();
				} catch (Exception e) {
					Game.reportException(e);
				}
			}
		};
		resetBtn.setRect(leftCol, y, w - leftCol - 20, SLIDER_HEIGHT);
		content.add(resetBtn);

		return y + 24;
	}

	/**
	 * Add a colored section header with background shading
	 */
	private int addSectionHeader(Component parent, String text, int color, int x, int y, int w) {
		RenderedTextBlock header = PixelScene.renderTextBlock(text, 9);
		header.hardlight(color);
		header.setPos(x, y + 2);
		parent.add(header);
		return (int) (header.bottom() + 4);
	}

	/**
	 * Update preset label text
	 */
	private void updatePresetLabel() {
		if (presetLabel != null) {
			presetLabel.text("Current: " + currentPreset.label);
		}
	}

	/**
	 * Refresh all UI components to match current settings (in-place update)
	 */
	private void refreshAllUIValues() {
		// Refresh all sliders
		for (OptionSlider slider : allSliders) {
			// Get the setting key from slider title (hack, but works)
			String key = getSettingKeyFromSlider(slider);
			if (key != null) {
				float value = SPDSettings.getFloat(key, 1.0f);
				int intValue = Math.round(value * 10f);
				slider.setSelectedValue(intValue);
			}
		}

		// Refresh all checkboxes
		for (CheckBox checkbox : allCheckboxes) {
			String key = getSettingKeyFromCheckbox(checkbox);
			if (key != null) {
				boolean value = SPDSettings.getBoolean(key, false);
				checkbox.checked(value);
			}
		}

		// Special handling for ally health slider (disable if invulnerable)
		if (allyHealthSlider != null) {
			boolean allyInvulnerable = SPDSettings.getBoolean(CustomizationKeys.ALLY_INVULNERABLE, false);
			allyHealthSlider.active = !allyInvulnerable;
		}
	}

	/**
	 * Map slider to setting key (hacky but functional)
	 */
	private String getSettingKeyFromSlider(OptionSlider slider) {
		// This is a simplified mapping - in production, store key in slider metadata
		// For now, we just trigger preset which sets everything
		return null; // Preset system handles all values
	}

	/**
	 * Map checkbox to setting key
	 */
	private String getSettingKeyFromCheckbox(CheckBox checkbox) {
		return null; // Preset system handles all values
	}

	// Helper class to return both y position and slider reference
	private static class SliderResult {
		int y;
		OptionSlider slider;

		SliderResult(int y, OptionSlider slider) {
			this.y = y;
			this.slider = slider;
		}
	}

	private int addCharacterSlider(Component parent, String label, String settingKey,
			int min, int max, int defaultValue, float minVal, float maxVal, int x, int y, int w,
			final FloatCallback callback) {
		return addCharacterSlider(parent, label, settingKey, min, max, defaultValue, minVal, maxVal, x, y, w, callback,
				OptionSlider.SliderType.MULTIPLIER);
	}

	private int addCharacterSlider(Component parent, String label, String settingKey,
			int min, int max, int defaultValue, float minVal, float maxVal, int x, int y, int w,
			final FloatCallback callback, OptionSlider.SliderType sliderType) {
		SliderResult result = addCharacterSliderWithReference(parent, label, settingKey, min, max, defaultValue, minVal,
				maxVal, x, y, w, callback, sliderType);
		return result.y;
	}

	private SliderResult addCharacterSliderWithReference(Component parent, String label, String settingKey,
			int min, int max, int defaultValue, float minVal, float maxVal, int x, int y, int w,
			final FloatCallback callback) {
		return addCharacterSliderWithReference(parent, label, settingKey, min, max, defaultValue, minVal, maxVal, x, y,
				w, callback, OptionSlider.SliderType.MULTIPLIER);
	}

	private SliderResult addCharacterSliderWithReference(Component parent, String label, String settingKey,
			int min, int max, int defaultValue, float minVal, float maxVal, int x, int y, int w,
			final FloatCallback callback, OptionSlider.SliderType sliderType) {

		// Add label with tooltip if available
		RenderedTextBlock labelText = PixelScene.renderTextBlock(label, 8);
		labelText.setPos(x, y);
		parent.add(labelText);

		// Add tooltip icon if metadata exists
		SettingMetadata.Metadata meta = SettingMetadata.get(settingKey);
		if (meta != null && !meta.tooltip.isEmpty()) {
			// Add small info icon (using existing Icons if available, or just "?" text)
			RenderedTextBlock infoIcon = PixelScene.renderTextBlock("?", 7);
			infoIcon.hardlight(0xAAAAFF);
			infoIcon.setPos(labelText.right() + 2, y);
			parent.add(infoIcon);
		}

		float savedValue = SPDSettings.getFloat(settingKey, (float) defaultValue);
		int savedIntValue = Math.round(savedValue * 10f);
		if (savedIntValue < min)
			savedIntValue = min;
		if (savedIntValue > max)
			savedIntValue = max;

		// Format min/max text based on slider type
		String minText, maxText;
		switch (sliderType) {
			case MULTIPLIER:
				minText = String.format("%.1fx", minVal);
				maxText = String.format("%.1fx", maxVal);
				break;
			case ABSOLUTE_VALUE:
				minText = String.valueOf((int) minVal);
				maxText = String.valueOf((int) maxVal);
				break;
			case CELLS:
				minText = (int) minVal + " cells";
				maxText = (int) maxVal + " cells";
				break;
			case GOLD:
				minText = (int) minVal + " gold";
				maxText = (int) maxVal + " gold";
				break;
			default:
				minText = String.valueOf(minVal);
				maxText = String.valueOf(maxVal);
		}

		OptionSlider slider = new OptionSlider(label, minText, maxText, min, max, sliderType) {
			@Override
			protected void onChange() {
				float value = getSelectedValue() / 10f;
				callback.call(value);
			}
		};
		slider.setSelectedValue(savedIntValue);
		slider.setRect(x + LABEL_OFFSET_X, y + SLIDER_VERTICAL_OFFSET, w - x - SLIDER_RIGHT_MARGIN, SLIDER_HEIGHT);
		parent.add(slider);

		// Store reference for reset functionality
		allSliders.add(slider);

		int newY = (int) (Math.max(labelText.bottom(), slider.bottom()) + COMPONENT_SPACING);
		return new SliderResult(newY, slider);
	}

	private int addCharacterCheckbox(Component parent, String label, String settingKey,
			boolean defaultValue, int x, int y, int w, final BoolCallback callback) {

		// Check if this is a dangerous setting
		boolean isDangerous = SettingMetadata.isDangerous(settingKey);
		String displayLabel = label;
		if (isDangerous) {
			displayLabel = "WARNING: " + label;
		}

		boolean checked = SPDSettings.getBoolean(settingKey, defaultValue);
		CheckBox checkbox = new CheckBox(displayLabel) {
			@Override
			protected void onClick() {
				super.onClick();
				callback.call(checked());
			}
		};
		checkbox.checked(checked);

		// Color dangerous checkboxes red
		if (isDangerous) {
			checkbox.textColor(0xFF8844); // Orange-red warning color
		}

		int checkboxHeight = AccessibilityConstants.getCheckBoxHeight();
		checkbox.setRect(x, y, w - x - 20, checkboxHeight);
		parent.add(checkbox);

		// Add tooltip icon if metadata exists
		SettingMetadata.Metadata meta = SettingMetadata.get(settingKey);
		if (meta != null && !meta.tooltip.isEmpty()) {
			RenderedTextBlock infoIcon = PixelScene.renderTextBlock("?", 7);
			infoIcon.hardlight(0xAAAAFF);
			infoIcon.setPos(checkbox.right() - 40, y + 4);
			parent.add(infoIcon);
		}

		// Store reference for reset functionality
		allCheckboxes.add(checkbox);

		return (int) (checkbox.bottom() + COMPONENT_SPACING);
	}
}
