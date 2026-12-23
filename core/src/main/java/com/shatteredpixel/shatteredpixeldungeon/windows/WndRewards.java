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

import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunRewards;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Responsive Rewards Shop built on WndCustomizationBase.
 * Fixes title/cost overlap, dynamic card heights for wrapped descriptions + prerequisites,
 * and properly re-centered points display updates after unlocking.
 */
public class WndRewards extends WndCustomizationBase {

	private enum FilterMode {
		AVAILABLE, LOCKED, UNLOCKED
	}

	public WndRewards() {
		super("REWARDS SHOP", Icons.GOLD);

		addTab("Available", (content, width) -> buildFilterTab(content, FilterMode.AVAILABLE));
		addTab("Locked", (content, width) -> buildFilterTab(content, FilterMode.LOCKED));
		addTab("Owned", (content, width) -> buildFilterTab(content, FilterMode.UNLOCKED));

		initUI();
	}

	@Override
	protected boolean requiresCustomMode() {
		return false;
	}

	@Override
	protected boolean showResetButton() {
		return false;
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 320;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected int getModifiedCount() {
		int owned = 0;
		for (CustomRunRewards.Unlockable u : CustomRunRewards.getAllUnlockables()) {
			if (CustomRunRewards.isUnlocked(u.id)) owned++;
		}
		return owned;
	}

	private float buildFilterTab(Component content, FilterMode mode) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		int earned = CustomRunRewards.getTotalPointsEarned();
		int available = CustomRunRewards.getAvailablePoints();

		// Centered points card (re-built on every refresh so it is ALWAYS perfectly centered)
		String ptsStr = String.format(Locale.ROOT, "Points: %d available / %d total", available, earned);
		RenderedTextBlock ptsTxt = PixelScene.renderTextBlock(ptsStr, isCompact() ? 6 : 7);
		ptsTxt.hardlight(0xFFFFD700);
		float bannerH = ptsTxt.height() + 8f;
		ColorBlock ptsBg = new ColorBlock(cw, bannerH, 0xCC1E1430);
		ptsBg.x = px;
		ptsBg.y = y;
		content.add(ptsBg);

		ColorBlock ptsAccent = new ColorBlock(3f, bannerH, 0xFFFFD700);
		ptsAccent.x = px;
		ptsAccent.y = y;
		content.add(ptsAccent);

		ptsTxt.setPos(px + (cw - ptsTxt.width()) / 2f, y + 4f);
		PixelScene.align(ptsTxt);
		content.add(ptsTxt);
		y += bannerH + 5f;

		ArrayList<CustomRunRewards.Unlockable> filtered = new ArrayList<>();
		for (CustomRunRewards.Unlockable unlock : CustomRunRewards.getAllUnlockables()) {
			boolean isUnlocked = CustomRunRewards.isUnlocked(unlock.id);
			boolean canAfford = available >= unlock.cost;
			boolean hasPrereq = unlock.prerequisite == null || CustomRunRewards.isUnlocked(unlock.prerequisite);

			switch (mode) {
				case AVAILABLE:
					if (!isUnlocked && canAfford && hasPrereq) filtered.add(unlock);
					break;
				case LOCKED:
					if (!isUnlocked && (!canAfford || !hasPrereq)) filtered.add(unlock);
					break;
				case UNLOCKED:
					if (isUnlocked) filtered.add(unlock);
					break;
			}
		}

		if (filtered.isEmpty()) {
			String emptyMsg;
			switch (mode) {
				case AVAILABLE:
					emptyMsg = "No unlocks available right now.\nComplete runs to earn more points!";
					break;
				case LOCKED:
					emptyMsg = "No locked items remaining.";
					break;
				default:
					emptyMsg = "No rewards unlocked yet.";
					break;
			}
			return addInfoBanner(content, y + 6f, emptyMsg, COLOR_MUTED) + 6f;
		}

		for (CustomRunRewards.Unlockable unlock : filtered) {
			y = addUnlockCard(content, y, px, cw, unlock, mode);
		}

		return y + 4f;
	}

	private float addUnlockCard(Component content, float y, float px, float cw,
			CustomRunRewards.Unlockable unlock, FilterMode mode) {

		boolean isUnlocked = CustomRunRewards.isUnlocked(unlock.id);
		boolean canAfford = CustomRunRewards.getAvailablePoints() >= unlock.cost;
		boolean hasPrereq = unlock.prerequisite == null || CustomRunRewards.isUnlocked(unlock.prerequisite);

		int accentColor = typeColor(unlock.type);
		Image icon = typeIcon(unlock.type);
		if (icon != null) {
			if (icon.height() > 12f) icon.scale.set(12f / icon.height());
			icon.hardlight(accentColor);
		}

		// Right-aligned cost badge
		String costStr = isUnlocked ? "OWNED" : (unlock.cost == 0 ? "FREE" : (unlock.cost + " pts"));
		RenderedTextBlock costTxt = PixelScene.renderTextBlock(costStr, 6);
		if (isUnlocked) costTxt.hardlight(0xFF55FF88);
		else if (canAfford) costTxt.hardlight(0xFFFFD700);
		else costTxt.hardlight(0xFFFF5555);

		float iconReserve = icon != null ? (icon.width() + 4f) : 0f;
		float costReserve = costTxt.width() + 8f;
		float nameMaxW = Math.max(40f, cw - 12f - iconReserve - costReserve);

		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(unlock.displayName, isCompact() ? 7 : 8);
		nameTxt.hardlight(isUnlocked ? 0xFF55FF88 : ((canAfford && hasPrereq) ? 0xFFFFFFFF : 0xFF999999));
		if (nameTxt.width() > nameMaxW) {
			nameTxt.maxWidth((int) nameMaxW);
		}

		RenderedTextBlock descTxt = PixelScene.renderTextBlock(unlock.description, 6);
		descTxt.hardlight(0xFFCCCCCC);
		descTxt.maxWidth((int) Math.max(40f, cw - 12f));

		RenderedTextBlock prereqTxt = null;
		if (!isUnlocked && !hasPrereq && unlock.prerequisite != null) {
			CustomRunRewards.Unlockable prereq = CustomRunRewards.getUnlockable(unlock.prerequisite);
			if (prereq != null) {
				prereqTxt = PixelScene.renderTextBlock("Requires: " + prereq.displayName, 5);
				prereqTxt.hardlight(0xFFFFAA44);
				prereqTxt.maxWidth((int) Math.max(40f, cw - 12f));
			}
		}

		boolean showBuyBtn = (!isUnlocked && mode == FilterMode.AVAILABLE);
		float buyBtnH = 16f;

		float topRowH = Math.max(Math.max(nameTxt.height(), costTxt.height()), icon != null ? icon.height() : 0f);
		float cardH = 5f + topRowH + 3f + descTxt.height() + 4f;
		if (prereqTxt != null) {
			cardH += prereqTxt.height() + 3f;
		}
		if (showBuyBtn) {
			cardH += buyBtnH + 3f;
		}

		ColorBlock bg = new ColorBlock(cw, cardH, isUnlocked ? 0x88143020 : 0xCC1E1430);
		bg.x = px;
		bg.y = y;
		content.add(bg);

		ColorBlock accent = new ColorBlock(3f, cardH, isUnlocked ? 0xFF55FF88 : accentColor);
		accent.x = px;
		accent.y = y;
		content.add(accent);

		float curX = px + 6f;
		float topY = y + 4f;
		if (icon != null) {
			icon.x = curX;
			icon.y = topY + (topRowH - icon.height()) / 2f;
			PixelScene.align(icon);
			content.add(icon);
			curX = icon.x + icon.width() + 4f;
		}

		nameTxt.setPos(curX, topY + (topRowH - nameTxt.height()) / 2f);
		PixelScene.align(nameTxt);
		content.add(nameTxt);

		costTxt.setPos(px + cw - costTxt.width() - 5f, topY + (topRowH - costTxt.height()) / 2f);
		PixelScene.align(costTxt);
		content.add(costTxt);

		float innerY = topY + topRowH + 3f;
		descTxt.setPos(px + 6f, innerY);
		PixelScene.align(descTxt);
		content.add(descTxt);
		innerY = descTxt.bottom() + 3f;

		if (prereqTxt != null) {
			prereqTxt.setPos(px + 6f, innerY);
			PixelScene.align(prereqTxt);
			content.add(prereqTxt);
			innerY = prereqTxt.bottom() + 3f;
		}

		if (showBuyBtn) {
			RedButton btnUnlock = new RedButton("Unlock", 7) {
				@Override
				protected void onClick() {
					super.onClick();
					if (CustomRunRewards.purchaseUnlock(unlock.id)) {
						rebuildContent();
						showModal(new WndMessage("Unlocked: " + unlock.displayName + "!"));
					} else {
						showModal(new WndMessage("Cannot unlock: insufficient points or missing prerequisite."));
					}
				}
			};
			btnUnlock.enable(canAfford && hasPrereq);
			btnUnlock.setRect(px + 6f, innerY, cw - 12f, buyBtnH);
			content.add(btnUnlock);
		}

		return y + cardH + 3f;
	}

	private static int typeColor(CustomRunRewards.UnlockableType type) {
		switch (type) {
			case COSMETIC: return 0xFFFF77FF;
			case MODIFIER: return 0xFFFF6666;
			case PRESET: return 0xFF44DDDD;
			case TITLE: return 0xFFFFD700;
			case ACHIEVEMENT: return 0xFF55FF88;
			default: return 0xFFCCCCCC;
		}
	}

	private static Image typeIcon(CustomRunRewards.UnlockableType type) {
		switch (type) {
			case COSMETIC: return Icons.get(Icons.PREFS);
			case MODIFIER: return Icons.get(Icons.CHALLENGE_COLOR);
			case PRESET: return Icons.get(Icons.RANKINGS);
			case TITLE: return Icons.get(Icons.TALENT);
			case ACHIEVEMENT: return Icons.get(Icons.CHECKED);
			default: return Icons.get(Icons.INFO);
		}
	}
}
