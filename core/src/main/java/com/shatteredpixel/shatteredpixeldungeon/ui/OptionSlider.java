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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameMath;
import com.watabou.utils.PointF;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;

public abstract class OptionSlider extends Component {

	/**
	 * Slider display type for proper formatting
	 */
	public enum SliderType {
		MULTIPLIER, // Display as "1.5x" with "x" suffix
		ABSOLUTE_VALUE, // Display as "100" with no suffix
		CELLS, // Display as "10 cells"
		GOLD // Display as "500 gold"
	}

	private PointerArea pointerArea;

	private RenderedTextBlock title;
	private RenderedTextBlock minTxt;
	private RenderedTextBlock maxTxt;
	private RenderedTextBlock valueTxt; // Current value display

	// Store text strings until components are created
	private String titleText;
	private String minText;
	private String maxText;

	// values are expressed internally as ints, but they can easily be interpreted
	// as something else externally.
	private int minVal;
	private int maxVal;
	private int selectedVal;

	// Display type for formatting
	private SliderType sliderType = SliderType.MULTIPLIER; // Default to multiplier

	private NinePatch sliderNode;
	private NinePatch BG;
	private ColorBlock sliderBG;
	private ColorBlock[] sliderTicks;
	private float tickDist;

	// Track theme to apply tint live
	private String lastTheme;
	// Colors
	private static final int TRACK_DEFAULT = 0xFF222222; // ARGB for ColorBlock
	private static final int TRACK_HALLOWEEN = 0xFF3A0052; // dark purple ARGB
	private static final int TINT_HALLOWEEN = 0x3A0052; // RGB for NinePatch.hardlight

	public OptionSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal) {
		this(title, minTxt, maxTxt, minVal, maxVal, SliderType.MULTIPLIER);
	}

	public OptionSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal, SliderType type) {
		super();

		// shouldn't function if this happens.
		if (minVal > maxVal) {
			minVal = maxVal;
			active = false;
		}

		// Store text until components are created in createChildren()
		this.titleText = title;
		this.minText = minTxt;
		this.maxText = maxTxt;

		this.minVal = minVal;
		this.maxVal = maxVal;
		this.sliderType = type;

		sliderTicks = new ColorBlock[(maxVal - minVal) + 1];
		for (int i = 0; i < sliderTicks.length; i++) {
			add(sliderTicks[i] = new ColorBlock(1, 9, 0xFF222222));
		}
		add(sliderNode);
	}

	protected abstract void onChange();

	public int getSelectedValue() {
		return selectedVal;
	}

	public SliderType getType() {
		return sliderType;
	}

	public void setSelectedValue(int val) {
		// Clamp value to valid range
		this.selectedVal = Math.max(minVal, Math.min(maxVal, val));
		sliderNode.x = (int) (x + tickDist * (selectedVal - minVal)) + 0.5f;
		sliderNode.y = sliderBG.y - 4;
		PixelScene.align(sliderNode);
		updateValueDisplay();
	}

	private void updateValueDisplay() {
		if (valueTxt != null) {
			String displayText = formatValue(selectedVal);
			valueTxt.text(displayText);
			ThemeConfig theme = ThemeManager.getTheme();
			valueTxt.hardlight(theme.textPositive);
		}
	}

	/**
	 * Format value based on slider type
	 */
	private String formatValue(int rawValue) {
		switch (sliderType) {
			case MULTIPLIER:
				// Display as "1.5x" (rawValue is multiplier * 10)
				float mult = rawValue / 10f;
				return String.format("%.1fx", mult);
			case ABSOLUTE_VALUE:
				// Display as "100" (no suffix)
				return String.valueOf(rawValue);
			case CELLS:
				// Display as "10 cells"
				return rawValue + " cells";
			case GOLD:
				// Display as "500 gold"
				return rawValue + " gold";
			default:
				return String.valueOf(rawValue);
		}
	}

	public void enable( boolean value ) {
		active = value;
		title.alpha( value ? 1.0f : 0.3f );
		minTxt.alpha( value ? 1.0f : 0.3f );
		maxTxt.alpha( value ? 1.0f : 0.3f );
		sliderNode.alpha( value ? 1.0f : 0.3f );
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		add(BG = Chrome.get(Chrome.Type.RED_BUTTON));
		BG.alpha(0.5f);

		add(title = PixelScene.renderTextBlock(9));
		add(this.minTxt = PixelScene.renderTextBlock(6));
		add(this.maxTxt = PixelScene.renderTextBlock(6));
		add(valueTxt = PixelScene.renderTextBlock(7)); // Current value display

		// Apply stored text now that components exist
		if (titleText != null)
			title.text(titleText);
		if (minText != null)
			this.minTxt.text(minText);
		if (maxText != null)
			this.maxTxt.text(maxText);

		add(sliderBG = new ColorBlock(1, 1, 0xFF222222));
		sliderNode = Chrome.get(Chrome.Type.RED_BUTTON);
		sliderNode.size(4, 7);

		pointerArea = new PointerArea(0, 0, 0, 0) {
			boolean pressed = false;

			@Override
			protected void onPointerDown(PointerEvent event) {
				pressed = true;
				PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
				sliderNode.x = GameMath.gate(sliderBG.x - 2, p.x - sliderNode.width() / 2,
						sliderBG.x + sliderBG.width() - 2);
				sliderNode.brightness(1.5f);
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
			}

			@Override
			protected void onPointerUp(PointerEvent event) {
				if (pressed) {
					PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
					sliderNode.x = GameMath.gate(sliderBG.x - 2, p.x - sliderNode.width() / 2,
							sliderBG.x + sliderBG.width() - 2);
					sliderNode.resetColor();

					// sets the selected value
					selectedVal = minVal + Math.round((sliderNode.x - x) / tickDist);
					sliderNode.x = x + tickDist * (selectedVal - minVal) + 0.5f;
					PixelScene.align(sliderNode);

					updateValueDisplay();
					onChange();
					pressed = false;
				}
			}

			@Override
			protected void onDrag(PointerEvent event) {
				if (pressed) {
					PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
					sliderNode.x = GameMath.gate(sliderBG.x - 2, p.x - sliderNode.width() / 2,
							sliderBG.x + sliderBG.width() - 2);
				}
			}
		};
		add(pointerArea);

		// Initialize theme tinting
		lastTheme = SPDSettings.theme();
		applyThemeSliderTint();
	}

	@Override
	public void update() {
		super.update();
		// Live theme-change handling
		String theme = SPDSettings.theme();
		if (lastTheme == null)
			lastTheme = theme;
		if (!theme.equals(lastTheme)) {
			lastTheme = theme;
			applyThemeSliderTint();
		}
	}

	private void applyThemeSliderTint() {
		ThemeConfig theme = ThemeManager.getTheme();
		// Background plate
		if (BG != null) {
			BG.resetColor();
			BG.hardlight(theme.buttonBg);
			BG.alpha(0.5f);
		}
		// Slider knob
		if (sliderNode != null) {
			sliderNode.resetColor();
			sliderNode.hardlight(theme.sliderKnob);
		}
		// Track color - use theme slider background
		if (sliderBG != null) {
			sliderBG.color(theme.sliderBg);
		}
		// Ticks
		if (sliderTicks != null) {
			for (int i = 0; i < sliderTicks.length; i++) {
				if (sliderTicks[i] != null) {
					sliderTicks[i].color(theme.sliderBg);
				}
			}
		}
	}

	@Override
	protected void layout() {

		boolean shouldUseSmallText = false;
		if (isInCustomizerScene()) {
			shouldUseSmallText = true;
		} else if (title.width() > 0.6f * width) {
			shouldUseSmallText = true;
		}

		if (shouldUseSmallText) {
			String titleText = title.text;
			remove(title);
			title = PixelScene.renderTextBlock(6);
			add(title);
			title.text(titleText);
		}

		title.setPos(
				x + (width - title.width()) / 2,
				y + 2);
		PixelScene.align(title);
		sliderBG.y = y + height() - 7;
		sliderBG.x = x + 2;
		sliderBG.size(width - 5, 1);
		tickDist = sliderBG.width() / (maxVal - minVal);
		for (int i = 0; i < sliderTicks.length; i++) {
			sliderTicks[i].y = sliderBG.y - 4;
			sliderTicks[i].x = x + 2 + (tickDist * i);
			PixelScene.align(sliderTicks[i]);
		}

		minTxt.setPos(
				x + 1,
				sliderBG.y - 5 - minTxt.height());
		maxTxt.setPos(
				x + width() - maxTxt.width() - 1,
				sliderBG.y - 5 - minTxt.height());

		// Position value display centered between min and max
		updateValueDisplay();
		valueTxt.setPos(
				x + (width - valueTxt.width()) / 2,
				sliderBG.y - 5 - valueTxt.height());
		PixelScene.align(valueTxt);

		sliderNode.x = x + tickDist * (selectedVal - minVal) + 0.5f;
		sliderNode.y = sliderBG.y - 3;
		PixelScene.align(sliderNode);

		pointerArea.x = x;
		pointerArea.y = y;
		pointerArea.width = width();
		pointerArea.height = height();

		BG.size(width(), height());
		BG.x = x;
		BG.y = y;

	}

	private boolean isInCustomizerScene() {
		Component current = this;
		while (current != null) {
			String n = current.getClass().getName();
			if (n.contains("WndCharacters") || n.contains("WndItems") || n.contains("WndVisuals") ||
					n.contains("WndAudio") || n.contains("WndMechanics") || n.contains("WndPerformance") ||
					n.contains("WndCustomization") || n.contains("CustomizerScene")) {
				return true;
			}
			if (current.parent instanceof Component) {
				current = (Component) current.parent;
			} else {
				break;
			}
		}
		return false;
	}
}
