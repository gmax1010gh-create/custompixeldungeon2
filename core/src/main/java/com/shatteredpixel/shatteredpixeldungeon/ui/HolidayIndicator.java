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

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.theme.ThemeManager;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * Compact HUD indicator displayed when a seasonal/holiday theme is active in Custom Mode.
 * Uses pixel-font-safe Icons.CALENDAR instead of unrenderable Unicode color emojis.
 */
public class HolidayIndicator extends Component {

	private Image icon;
	private RenderedTextBlock holidayLabel;
	private String lastThemeId = "";

	public HolidayIndicator() {
		super();
		icon = Icons.get(Icons.CALENDAR);
		if (icon.height() > 10) {
			icon.scale.set(10f / icon.height());
		}
		add(icon);

		holidayLabel = PixelScene.renderTextBlock(6);
		add(holidayLabel);

		refreshState();
	}

	private void refreshState() {
		if (!SPDSettings.customMode() || SPDSettings.moddedMode() || !isHolidayThemeActive()) {
			visible = false;
			return;
		}
		visible = true;
		String currentId = ThemeManager.getTheme().themeId;
		if (!currentId.equals(lastThemeId)) {
			lastThemeId = currentId;
			String themeName = ThemeManager.getCurrentThemeName();
			int color = getHolidayColor();
			icon.hardlight(color);
			holidayLabel.text(themeName);
			holidayLabel.hardlight(color);
			width = icon.width() + 2 + holidayLabel.width() + 4;
			height = Math.max(icon.height(), holidayLabel.height()) + 2;
			layout();
		}
	}

	@Override
	protected void layout() {
		super.layout();
		if (icon != null && holidayLabel != null) {
			icon.x = x + 2;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align(icon);

			holidayLabel.setPos(
					icon.x + icon.width() + 2,
					y + (height - holidayLabel.height()) / 2f);
			PixelScene.align(holidayLabel);
		}
	}

	public static boolean isHolidayThemeActive() {
		return ThemeManager.isHolidayTheme();
	}

	/**
	 * Short ASCII tag for current holiday theme (safe in pixel_font.ttf).
	 */
	public static String getHolidayEmoji() {
		if (!isHolidayThemeActive()) {
			return "";
		}

		String currentTheme = ThemeManager.getTheme().themeId;
		switch (currentTheme) {
			case "christmas":
			case "christmas_accessible":
				return "[XMAS]";
			case "easter":
				return "[EASTER]";
			case "halloween":
				return "[SPOOKY]";
			case "newyear":
				return "[NYE]";
			case "lunaryear":
				return "[LNY]";
			case "valentine":
				return "[LOVE]";
			case "diwali":
				return "[DIWALI]";
			case "winter":
				return "[WINTER]";
			default:
				return "[EVENT]";
		}
	}

	public static int getHolidayColor() {
		if (!isHolidayThemeActive()) {
			return 0xFFFFFFFF;
		}
		return ThemeManager.getTheme().textHighlight;
	}

	@Override
	public synchronized void update() {
		super.update();
		refreshState();
	}
}
