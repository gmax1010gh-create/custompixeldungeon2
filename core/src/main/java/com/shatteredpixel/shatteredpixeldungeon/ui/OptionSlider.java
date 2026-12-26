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
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameMath;
import com.watabou.utils.PointF;

import java.util.Locale;

public abstract class OptionSlider extends Component {

	/**
	 * Slider display type for built-in value formatting.
	 */
	public enum SliderType {
		NONE,           // Vanilla SPD default: no inline value text unless a ValueFormatter is supplied
		MULTIPLIER,     // Display as "1.5x" (rawValue / 10f)
		PERCENTAGE,     // Display as "100%"
		INTEGER,        // Display as "10"
		ABSOLUTE_VALUE, // Alias for INTEGER (backwards compatibility)
		CELLS,          // Display as "10 cells"
		GOLD            // Display as "500 gold"
	}

	/**
	 * Custom value formatter for live slider readouts.
	 */
	public interface ValueFormatter {
		String format(int value);
	}

	/**
	 * Listener notified live during pointer down, drag, release, and programmatic updates.
	 */
	public interface LiveValueListener {
		void onLiveValue(int value);
	}

	private static final int MAX_VISIBLE_TICKS = 25;
	private static final int DEFAULT_TRACK_COLOR = 0xFF222222;
	private static final int DEFAULT_VALUE_COLOR = 0xFFFF44;

	private PointerArea pointerArea;

	private RenderedTextBlock title;
	private RenderedTextBlock minTxt;
	private RenderedTextBlock maxTxt;
	private RenderedTextBlock valueTxt;

	private String titleText;
	private String minText;
	private String maxText;
	private int titleFontSize = 9;

	// values are expressed internally as ints, but they can easily be interpreted
	// as something else externally.
	private int minVal;
	private int maxVal;
	private int selectedVal;

	private SliderType sliderType = SliderType.NONE;
	private ValueFormatter valueFormatter;
	private LiveValueListener liveValueListener;

	private NinePatch sliderNode;
	private NinePatch BG;
	private ColorBlock sliderBG;
	private ColorBlock[] sliderTicks;
	private float tickDist;

	// Track theme to apply tint live
	private String lastThemeId;

	public OptionSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal) {
		this(title, minTxt, maxTxt, minVal, maxVal, SliderType.NONE);
	}

	public OptionSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal, SliderType type) {
		super();
		initSlider(title, minTxt, maxTxt, minVal, maxVal, type != null ? type : SliderType.NONE, null);
	}

	public OptionSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal, ValueFormatter formatter) {
		super();
		initSlider(title, minTxt, maxTxt, minVal, maxVal, SliderType.NONE, formatter);
	}

	private void initSlider(String title, String minTxt, String maxTxt, int minVal, int maxVal,
			SliderType type, ValueFormatter formatter) {
		// shouldn't function if this happens.
		if (minVal > maxVal) {
			minVal = maxVal;
			active = false;
		}

		this.titleText = title != null ? title : "";
		this.minText = minTxt != null ? minTxt : "";
		this.maxText = maxTxt != null ? maxTxt : "";

		this.minVal = minVal;
		this.maxVal = maxVal;
		this.selectedVal = minVal;
		this.sliderType = type;
		this.valueFormatter = formatter;

		// Apply stored text now that createChildren() has run in super()
		if (this.title != null) {
			this.title.text(this.titleText);
		}
		if (this.minTxt != null) {
			this.minTxt.text(this.minText);
		}
		if (this.maxTxt != null) {
			this.maxTxt.text(this.maxText);
		}

		int range = Math.max(0, maxVal - minVal);
		int tickCount = (range + 1 <= MAX_VISIBLE_TICKS) ? (range + 1) : 11;
		sliderTicks = new ColorBlock[Math.max(1, tickCount)];
		for (int i = 0; i < sliderTicks.length; i++) {
			add(sliderTicks[i] = new ColorBlock(1, 7, DEFAULT_TRACK_COLOR));
		}
		add(sliderNode);

		lastThemeId = ThemeManager.getTheme().themeId;
		applyThemeSliderTint();
		updateValueDisplay(selectedVal);
	}

	protected abstract void onChange();

	public int getSelectedValue() {
		return selectedVal;
	}

	public SliderType getType() {
		return sliderType;
	}

	public void setValueFormatter(ValueFormatter formatter) {
		this.valueFormatter = formatter;
		updateValueDisplay(selectedVal);
	}

	public void setLiveValueListener(LiveValueListener listener) {
		this.liveValueListener = listener;
		if (listener != null) {
			listener.onLiveValue(selectedVal);
		}
	}

	private boolean hasValueDisplay() {
		return valueFormatter != null || sliderType != SliderType.NONE;
	}

	private boolean hasTitle() {
		return titleText != null && !titleText.isEmpty();
	}

	public void setSelectedValue(int val) {
		this.selectedVal = Math.max(minVal, Math.min(maxVal, val));
		positionKnobForValue(this.selectedVal);
		updateValueDisplay(this.selectedVal);
		if (liveValueListener != null) {
			liveValueListener.onLiveValue(this.selectedVal);
		}
	}

	private void positionKnobForValue(int val) {
		if (sliderNode == null || sliderBG == null) return;
		float trackW = sliderBG.width();
		float frac = (maxVal > minVal) ? (val - minVal) / (float) (maxVal - minVal) : 0f;
		sliderNode.x = sliderBG.x + trackW * frac - sliderNode.width() / 2f;
		sliderNode.y = sliderBG.y - (sliderNode.height() - 1f) / 2f;
		PixelScene.align(sliderNode);
	}

	private int valueFromPointerX(float px) {
		if (sliderBG == null || maxVal <= minVal || sliderBG.width() <= 0f) {
			return minVal;
		}
		float clamped = GameMath.gate(sliderBG.x, px, sliderBG.x + sliderBG.width());
		float frac = (clamped - sliderBG.x) / sliderBG.width();
		int computed = minVal + Math.round(frac * (maxVal - minVal));
		return Math.max(minVal, Math.min(maxVal, computed));
	}

	private void updateValueDisplay(int displayVal) {
		if (valueTxt == null) return;
		if (!hasValueDisplay()) {
			valueTxt.visible = false;
			return;
		}
		valueTxt.visible = true;
		String displayText = formatValue(displayVal);
		valueTxt.text(displayText);

		ThemeConfig theme = ThemeManager.getTheme();
		if (theme == null || "default".equals(theme.themeId)) {
			valueTxt.hardlight(DEFAULT_VALUE_COLOR);
		} else {
			valueTxt.hardlight(theme.textPositive);
		}
		valueTxt.alpha(active ? 1.0f : 0.3f);
		alignValueText();
	}

	private void alignValueText() {
		if (valueTxt == null || !valueTxt.visible || width <= 0) return;
		if (hasTitle()) {
			// Header row: title top-left, live value top-right
			valueTxt.setPos(
					x + width - valueTxt.width() - 3,
					y + 1.5f);
		} else {
			// Compact headerless slider: centered above track between min/max
			valueTxt.setPos(
					x + (width - valueTxt.width()) / 2f,
					y + 1);
		}
		PixelScene.align(valueTxt);
	}

	/**
	 * Format value based on custom formatter or slider type.
	 */
	public String formatValue(int rawValue) {
		if (valueFormatter != null) {
			return valueFormatter.format(rawValue);
		}
		switch (sliderType) {
			case MULTIPLIER:
				return String.format(Locale.ROOT, "%.1fx", rawValue / 10f);
			case PERCENTAGE:
				return rawValue + "%";
			case INTEGER:
			case ABSOLUTE_VALUE:
				return String.valueOf(rawValue);
			case CELLS:
				return rawValue + " cells";
			case GOLD:
				return rawValue + " gold";
			case NONE:
			default:
				return String.valueOf(rawValue);
		}
	}

	public void enable(boolean value) {
		active = value;
		float a = value ? 1.0f : 0.3f;
		if (title != null) title.alpha(a);
		if (minTxt != null) minTxt.alpha(a);
		if (maxTxt != null) maxTxt.alpha(a);
		if (valueTxt != null) valueTxt.alpha(a);
		if (sliderNode != null) sliderNode.alpha(a);
		if (BG != null) BG.alpha(value ? 0.5f : 0.25f);
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		add(BG = Chrome.get(Chrome.Type.RED_BUTTON));
		BG.alpha(0.5f);

		titleFontSize = 9;
		add(title = PixelScene.renderTextBlock(titleFontSize));
		add(this.minTxt = PixelScene.renderTextBlock(6));
		add(this.maxTxt = PixelScene.renderTextBlock(6));
		add(valueTxt = PixelScene.renderTextBlock(6));

		add(sliderBG = new ColorBlock(1, 1, DEFAULT_TRACK_COLOR));
		sliderNode = Chrome.get(Chrome.Type.RED_BUTTON);
		sliderNode.size(4, 7);

		pointerArea = new PointerArea(0, 0, 0, 0) {
			boolean pressed = false;
			int dragStartVal = 0;

			@Override
			protected void onPointerDown(PointerEvent event) {
				if (!OptionSlider.this.exists || !OptionSlider.this.alive || OptionSlider.this.parent == null) {
					return;
				}
				pressed = true;
				dragStartVal = selectedVal;
				PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
				sliderNode.x = GameMath.gate(sliderBG.x - sliderNode.width() / 2f,
						p.x - sliderNode.width() / 2f,
						sliderBG.x + sliderBG.width() - sliderNode.width() / 2f);
				sliderNode.brightness(1.5f);
				int previewVal = valueFromPointerX(p.x);
				updateValueDisplay(previewVal);
				if (liveValueListener != null) {
					liveValueListener.onLiveValue(previewVal);
				}
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
			}

			@Override
			protected void onPointerUp(PointerEvent event) {
				if (pressed) {
					pressed = false;
					if (!OptionSlider.this.exists || !OptionSlider.this.alive || OptionSlider.this.parent == null) {
						return;
					}
					applyThemeKnobTint();

					if (event != null && event.type == PointerEvent.Type.CANCEL) {
						// Scroll cancelled drag: snap back without firing onChange
						selectedVal = dragStartVal;
						positionKnobForValue(selectedVal);
						updateValueDisplay(selectedVal);
						if (liveValueListener != null) {
							liveValueListener.onLiveValue(selectedVal);
						}
						return;
					}

					PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
					selectedVal = valueFromPointerX(p.x);
					positionKnobForValue(selectedVal);
					updateValueDisplay(selectedVal);
					if (liveValueListener != null) {
						liveValueListener.onLiveValue(selectedVal);
					}
					onChange();
				}
			}

			@Override
			protected void onDrag(PointerEvent event) {
				if (pressed) {
					if (!OptionSlider.this.exists || !OptionSlider.this.alive || OptionSlider.this.parent == null) {
						pressed = false;
						return;
					}
					PointF p = camera().screenToCamera((int) event.current.x, (int) event.current.y);
					sliderNode.x = GameMath.gate(sliderBG.x - sliderNode.width() / 2f,
							p.x - sliderNode.width() / 2f,
							sliderBG.x + sliderBG.width() - sliderNode.width() / 2f);
					int previewVal = valueFromPointerX(p.x);
					updateValueDisplay(previewVal);
					if (liveValueListener != null) {
						liveValueListener.onLiveValue(previewVal);
					}
				}
			}
		};
		add(pointerArea);
	}

	@Override
	public void update() {
		super.update();
		String themeId = ThemeManager.getTheme().themeId;
		if (lastThemeId == null) {
			lastThemeId = themeId;
		}
		if (!themeId.equals(lastThemeId)) {
			lastThemeId = themeId;
			applyThemeSliderTint();
			updateValueDisplay(selectedVal);
		}
	}

	private void applyThemeKnobTint() {
		if (sliderNode == null) return;
		sliderNode.resetColor();
		ThemeConfig theme = ThemeManager.getTheme();
		if (theme != null && !"default".equals(theme.themeId)) {
			sliderNode.hardlight(theme.sliderKnob);
		}
		sliderNode.alpha(active ? 1.0f : 0.3f);
	}

	private void applyThemeSliderTint() {
		ThemeConfig theme = ThemeManager.getTheme();
		boolean isDefault = (theme == null || "default".equals(theme.themeId));

		// Background plate
		if (BG != null) {
			BG.resetColor();
			if (!isDefault) {
				BG.hardlight(theme.buttonBg);
			}
			BG.alpha(active ? 0.5f : 0.25f);
		}

		// Slider knob
		applyThemeKnobTint();

		// Track and tick color (avoid DefaultTheme's 0xFFFFFFFF turning track stark white)
		int trackColor = DEFAULT_TRACK_COLOR;
		if (!isDefault && (theme.sliderBg & 0x00FFFFFF) != 0x00FFFFFF) {
			trackColor = theme.sliderBg;
		}
		if (sliderBG != null) {
			sliderBG.color(trackColor);
		}
		if (sliderTicks != null) {
			for (int i = 0; i < sliderTicks.length; i++) {
				if (sliderTicks[i] != null) {
					sliderTicks[i].color(trackColor);
				}
			}
		}
	}

	private void ensureTitleSize(int targetSize) {
		if (titleFontSize != targetSize) {
			titleFontSize = targetSize;
			remove(title);
			title = PixelScene.renderTextBlock(titleText, titleFontSize);
			title.alpha(active ? 1.0f : 0.3f);
			add(title);
		}
	}

	@Override
	protected void layout() {
		boolean showTitle = hasTitle();
		boolean showVal = hasValueDisplay();

		// Track spans inside with 4px side margin so knob stays comfortably inside bounds
		float trackLeft = x + 4;
		float trackWidth = Math.max(4, width - 8);
		float trackY = y + height() - 5;

		sliderBG.x = trackLeft;
		sliderBG.y = trackY;
		sliderBG.size(trackWidth, 1);

		int range = maxVal - minVal;
		tickDist = range > 0 ? (trackWidth / (float) range) : 0f;

		if (sliderTicks != null && sliderTicks.length > 0) {
			if (sliderTicks.length == 1) {
				sliderTicks[0].x = trackLeft;
				sliderTicks[0].y = trackY - 3;
				PixelScene.align(sliderTicks[0]);
			} else {
				float visualStep = trackWidth / (float) (sliderTicks.length - 1);
				for (int i = 0; i < sliderTicks.length; i++) {
					sliderTicks[i].x = trackLeft + visualStep * i;
					sliderTicks[i].y = trackY - 3;
					PixelScene.align(sliderTicks[i]);
				}
			}
		}

		if (showTitle) {
			title.visible = true;
			int desiredSize = showVal ? 6 : 9;
			ensureTitleSize(desiredSize);
			float maxAllowed = showVal ? (width * 0.62f) : (width * 0.68f);
			if (title.width() > maxAllowed && titleFontSize > 6) {
				ensureTitleSize(6);
			}

			if (showVal) {
				// Non-overlapping header row: title top-left, value top-right
				title.setPos(x + 3, y + 1.5f);
			} else {
				// Vanilla SPD centered title
				title.setPos(x + (width - title.width()) / 2f, y + 2);
			}
			PixelScene.align(title);
		} else {
			title.visible = false;
		}

		// Position min/max labels cleanly above track without colliding with header row
		float minMaxY = showTitle
				? (trackY - 4 - minTxt.height())
				: (y + 1);
		minTxt.setPos(x + 2, minMaxY);
		maxTxt.setPos(x + width() - maxTxt.width() - 2, minMaxY);
		PixelScene.align(minTxt);
		PixelScene.align(maxTxt);

		// Position value display and align cleanly
		updateValueDisplay(selectedVal);

		// Hide min/max only if header row would overlap them on an ultra-short slider
		if (showTitle && showVal) {
			boolean overlaps = minMaxY < title.bottom() - 1f;
			minTxt.visible = !overlaps;
			maxTxt.visible = !overlaps;
		} else {
			minTxt.visible = !minText.isEmpty();
			maxTxt.visible = !maxText.isEmpty();
		}

		positionKnobForValue(selectedVal);

		pointerArea.x = x;
		pointerArea.y = y;
		pointerArea.width = width();
		pointerArea.height = height();

		BG.size(width(), height());
		BG.x = x;
		BG.y = y;
	}
}
