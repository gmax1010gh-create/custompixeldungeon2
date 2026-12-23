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

import com.shatteredpixel.shatteredpixeldungeon.messages.ArabicUtils;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.RenderedText;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public class RenderedTextBlock extends Component {

	private int maxWidth = Integer.MAX_VALUE;
	public int nLines;

	private static final RenderedText SPACE = new RenderedText();
	private static final RenderedText NEWLINE = new RenderedText();

	protected String text;
	protected String[] tokens = null;
	protected ArrayList<RenderedText> words = new ArrayList<>();
	protected boolean multiline = false;

	private int size;
	private float zoom;
	private int color = -1;

	private int hightlightColor = Window.TITLE_COLOR;
	private boolean highlightingEnabled = true;

	// New: allow opting out of global custom color tinting for this block
	private boolean obeyGlobalCustomColor = true;

	// New: border color for all text in this block (default black)
	private int borderColor = 0xFF000000;
	// New: optional intrinsic fill color for all text in this block; if set, words
	// render with this fill and no tinting is needed
	private Integer fillColor = null;

	public static final int LEFT_ALIGN = 1;
	public static final int CENTER_ALIGN = 2;
	public static final int RIGHT_ALIGN = 3;

	private int alignment = LEFT_ALIGN;

	//set when Arabic characters are detected
	public boolean rightToLeft = false;

	public RenderedTextBlock(int size) {
		this.size = size;
	}

	public RenderedTextBlock(String text, int size) {
		this.size = size;
		text(text);
	}

	public void text(String text){
		//we persist the text here before editing it for displaying
		this.text = text;

		//if text contains Arabic characters, we need to perform various conversions on it
		if (text != null && ArabicUtils.containsARChars(text)) {
			rightToLeft = true;
			text = ArabicUtils.convertTextBlockForDisplay(text);
		} else {
			rightToLeft = false;
		}

		if (text != null && !text.equals("")) {

			//if we're RTL we have to split on words because of word reversing
			tokens = Game.platform.splitforTextBlock(text, multiline || rightToLeft);
			
			build();
		}
	}

	// for manual text block splitting, a space between each word is assumed
	public void tokens(String... words) {
		StringBuilder fullText = new StringBuilder();
		for (String word : words) {
			fullText.append(word);
		}
		text = fullText.toString();

		tokens = words;
		build();
	}

	public void text(String text, int maxWidth) {
		this.maxWidth = maxWidth;
		multiline = true;
		text(text);
	}

	public String text() {
		return text;
	}

	public void maxWidth(float maxWidth) {
		if (this.maxWidth != maxWidth) {
			this.maxWidth = (int) maxWidth;
			multiline = true;
			text(text);
		}
	}

	public int maxWidth() {
		return maxWidth;
	}

	// Track applied custom text color version for live updates
	private int appliedCustomColorVersion = -1;

	private synchronized void build() {
		if (tokens == null)
			return;

		clear();
		words = new ArrayList<>();
		boolean highlighting = false;
		// detect global custom text color
		boolean inCustom = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customMode()
				&& !com.shatteredpixel.shatteredpixeldungeon.SPDSettings.moddedMode();
		int globalCustom = inCustom ? com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customTextColor() : 0xFFFFFFFF;
		boolean isDefaultWhite = !inCustom || (globalCustom == 0xFFFFFFFF) || (globalCustom == 0x00FFFFFF);
		boolean wantsBlack = inCustom && !isDefaultWhite && ((globalCustom & 0x00FFFFFF) == 0);

		for (String str : tokens) {

			// if highlighting is enabled, '_' or '**' is used to toggle highlighting on or
			// off
			// the actual symbols are not rendered
			if ((str.equals("_") || str.equals("**")) && highlightingEnabled) {
				highlighting = !highlighting;
			} else if (str.equals("\n")) {
				words.add(NEWLINE);
			} else if (str.equals(" ")) {
				words.add(SPACE);
			} else {
				boolean overlapping = ArabicUtils.containsARChars(str);
				int wordBorder;
				Integer wordFill;
				int tintColor = -1;

				if (!obeyGlobalCustomColor) {
					// Respect explicit block fill/border if set; otherwise standard white fill + black border
					wordFill = this.fillColor;
					wordBorder = this.borderColor;
					if (this.fillColor != null) {
						tintColor = 0xFFFFFFFF;
					} else if (highlighting) {
						tintColor = hightlightColor;
					} else if (color != -1) {
						tintColor = color;
					}
				} else if (wantsBlack) {
					// Global black text -> intrinsic black fill, white outline, neutral tint so border stays white
					wordFill = 0xFF000000;
					wordBorder = 0xFFFFFFFF;
					tintColor = 0xFFFFFFFF;
				} else if (!isDefaultWhite) {
					// Custom non-white color: intrinsic fill, black outline, keep highlights intact
					wordFill = 0xFF000000 | (globalCustom & 0x00FFFFFF);
					wordBorder = 0xFF000000;
					tintColor = highlighting ? hightlightColor : 0xFFFFFFFF;
				} else {
					// Default white text: preserve vanilla tinting (explicit block color & highlights)
					wordFill = null;
					wordBorder = 0xFF000000;
					if (highlighting) {
						tintColor = hightlightColor;
					} else if (color != -1) {
						tintColor = color;
					}
				}

				RenderedText word = new RenderedText(str, size, overlapping, wordBorder, wordFill);
				if (tintColor != -1) {
					word.hardlight(tintColor);
				}
				word.scale.set(zoom);

				words.add(word);
				add(word);

				if (height < word.height())
					height = word.height();
			}
		}
		// capture the version applied in this build (or -1 if not in pure custom mode)
		appliedCustomColorVersion = (com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customMode()
				&& !com.shatteredpixel.shatteredpixeldungeon.SPDSettings.moddedMode())
				? com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customTextColorVersion()
				: -1;
		layout();
	}

	@Override
	public void update() {
		super.update();
		// if opted out, ignore global custom color changes
		if (!obeyGlobalCustomColor)
			return;
		// live-update text color if custom color changed or if exiting custom mode
		boolean inCustom = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customMode()
				&& !com.shatteredpixel.shatteredpixeldungeon.SPDSettings.moddedMode();
		int currentVer = inCustom ? com.shatteredpixel.shatteredpixeldungeon.SPDSettings.customTextColorVersion() : -1;
		if (currentVer != appliedCustomColorVersion) {
			build();
		}
	}

	public synchronized void zoom(float zoom) {
		this.zoom = zoom;
		for (RenderedText word : words) {
			if (word != null)
				word.scale.set(zoom);
		}
		layout();
	}

	public synchronized void hardlight(int color) {
		this.color = color;
		for (RenderedText word : words) {
			if (word != null)
				word.hardlight(color);
		}
	}

	// New: setter for border color applied to words
	public synchronized void textBorderColor(int color) {
		if (this.borderColor != color) {
			this.borderColor = color;
			for (RenderedText word : words) {
				if (word != null)
					word.borderColor(color);
			}
			layout();
		}
	}

	// New: setter for intrinsic fill color applied to words; null resets to default
	public synchronized void textFillColor(Integer color) {
		boolean changed = (this.fillColor == null && color != null)
				|| (this.fillColor != null && !this.fillColor.equals(color));
		if (changed) {
			this.fillColor = color;
			for (RenderedText word : words) {
				if (word != null)
					word.fillColor(color);
			}
			layout();
		}
	}

	public synchronized void resetColor() {
		this.color = -1;
		for (RenderedText word : words) {
			if (word != null)
				word.resetColor();
		}
	}

	public synchronized void alpha(float value) {
		for (RenderedText word : words) {
			if (word != null)
				word.alpha(value);
		}
	}

	public synchronized void setHightlighting(boolean enabled) {
		setHightlighting(enabled, Window.TITLE_COLOR);
	}

	public synchronized void setHightlighting(boolean enabled, int color) {
		if (enabled != highlightingEnabled || color != hightlightColor) {
			hightlightColor = color;
			highlightingEnabled = enabled;
			build();
		}
	}

	// New: control whether this text block follows the global custom text color
	public synchronized void obeyGlobalCustomColor(boolean obey) {
		if (this.obeyGlobalCustomColor != obey) {
			this.obeyGlobalCustomColor = obey;
			build();
		}
	}

	public synchronized void invert() {
		if (words != null) {
			for (RenderedText word : words) {
				if (word != null) {
					word.ra = 0.77f;
					word.ga = 0.73f;
					word.ba = 0.62f;
					word.rm = -0.77f;
					word.gm = -0.73f;
					word.bm = -0.62f;
				}
			}
		}
	}

	public synchronized void align(int align) {
		alignment = align;
		layout();
	}

	@Override
	protected synchronized void layout() {
		super.layout();
		float x = this.x;
		float y = this.y;
		float height = 0;
		nLines = 1;

		ArrayList<ArrayList<RenderedText>> lines = new ArrayList<>();
		ArrayList<RenderedText> curLine = new ArrayList<>();
		lines.add(curLine);

		width = 0;
		for (int i = 0; i < words.size(); i++) {
			RenderedText word = words.get(i);
			if (word == SPACE) {
				x += 1.667f;
			} else if (word == NEWLINE) {
				// newline
				y += height + 2f;
				x = this.x;
				nLines++;
				curLine = new ArrayList<>();
				lines.add(curLine);
			} else {
				if (word.height() > height)
					height = word.height();

				float fullWidth = word.width();
				int j = i + 1;

				// this is so that words split only by highlighting are still grouped in layout
				// Chinese/Japanese always render every character separately without spaces
				// however
				while (Messages.lang() != Languages.CHI_SMPL && Messages.lang() != Languages.CHI_TRAD
						&& Messages.lang() != Languages.JAPANESE
						&& j < words.size() && words.get(j) != SPACE && words.get(j) != NEWLINE) {
					fullWidth += words.get(j).width() - 0.667f;
					j++;
				}

				if ((x - this.x) + fullWidth - 0.001f > maxWidth && !curLine.isEmpty()) {
					y += height + 2f;
					x = this.x;
					nLines++;
					curLine = new ArrayList<>();
					lines.add(curLine);
				}

				word.x = x;
				word.y = y;
				PixelScene.align(word);
				x += word.width();
				curLine.add(word);

				if ((x - this.x) > width)
					width = (x - this.x);

				// Note that spacing currently doesn't factor in halfwidth and fullwidth
				// characters
				// (e.g. Ideographic full stop)
				x -= 0.667f;

			}
		}
		this.height = (y - this.y) + height;

		if (alignment != LEFT_ALIGN) {
			for (ArrayList<RenderedText> line : lines) {
				if (line.size() == 0)
					continue;
				float lineWidth = line.get(line.size() - 1).width() + line.get(line.size() - 1).x - this.x;
				if (alignment == CENTER_ALIGN) {
					for (RenderedText text : line) {
						text.x += (width() - lineWidth) / 2f;
						PixelScene.align(text);
					}
				} else if (alignment == RIGHT_ALIGN) {
					for (RenderedText text : line) {
						text.x += width() - lineWidth;
						PixelScene.align(text);
					}
				}
			}
		}

		if (rightToLeft){
			for (ArrayList<RenderedText> line : lines) {
				for (RenderedText text : line) {
					float ofs = text.x - this.x;
					text.x = this.x + this.width() - ofs - text.width();
					PixelScene.align(text);
				}
			}
		}
	}
}