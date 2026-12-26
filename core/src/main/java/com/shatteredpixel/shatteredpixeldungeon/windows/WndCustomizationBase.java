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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SettingMetadata;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shared responsive base window for all Custom Mode customization windows.
 *
 * Features:
 * - Portrait mobile (MIN_WIDTH_P=135) and landscape/desktop responsive sizing with safe insets
 * - Fixed chrome header bar (icon + title + live modified-count badge + ExitButton) outside ScrollPane
 * - Optional horizontal tab bar with keyboard cycling (SPDAction.CYCLE)
 * - Fixed footer bar (Reset Defaults + Done) outside ScrollPane
 * - Safe static showModal() using ShatteredPixelDungeon.scene().addToFront()
 * - Reusable styled section headers, live-readout slider rows, tracked dropdown rows,
 *   toggle rows with clickable SettingMetadata info tooltips, and Custom Mode enable gate
 */
public abstract class WndCustomizationBase extends Window {

	public interface FloatConsumer {
		void accept(float value);
	}

	public interface IntConsumer {
		void accept(int value);
	}

	public interface BoolConsumer {
		void accept(boolean value);
	}

	public interface FloatFormatter {
		String format(float value);
	}

	public interface TabBuilder {
		float build(Component content, float width);
	}

	protected static final int HEADER_H = 22;
	protected static final int TAB_BAR_H = 18;
	protected static final int FOOTER_H = 22;
	protected static final float PAD_X = 6f;
	protected static final float SCROLL_GUTTER = 6f;

	protected static final int COLOR_MODIFIED = 0xFFFF44;
	protected static final int COLOR_DEFAULT = 0xCCCCCC;
	protected static final int COLOR_MUTED = 0x999999;
	protected static final int COLOR_WARNING = 0xFFAA44;
	protected static final int COLOR_ACCENT = 0xFFFFCC00;
	protected static final int COLOR_DIVIDER = 0xFF444455;
	protected static final int COLOR_HEADER_BG = 0x66000000;
	protected static final int COLOR_SECTION_BG = 0x55000000;

	private final String windowTitle;
	private final Icons windowIcon;

	private boolean compact;
	private RenderedTextBlock titleTxt;
	private float titleLeftPos;
	private RenderedTextBlock modifiedBadge;
	private ExitButton btnExit;

	private static class TabEntry {
		final String label;
		final TabBuilder builder;
		StyledButton button;
		ColorBlock underline;

		TabEntry(String label, TabBuilder builder) {
			this.label = label;
			this.builder = builder;
		}
	}

	private final List<TabEntry> tabEntries = new ArrayList<>();
	private int activeTabIndex = 0;
	private Signal.Listener<KeyEvent> tabCycleListener;

	protected ScrollPane scrollPane;
	protected Component scrollContent;
	private float bodyTop;
	private float bodyHeight;

	private Runnable onDismissCallback;
	private boolean dismissNotified = false;
	private boolean destroyed = false;

	// Tracked bindings for automatic refreshAll() & modified-count detection
	private interface ControlBinding {
		void refresh();
		boolean isModified();
	}

	private final List<ControlBinding> bindings = new ArrayList<>();

	// Last-created control handles for subclasses needing dynamic enable/disable
	private OptionSlider lastSlider;
	private CheckBox lastCheckBox;
	private StyledButton lastDropdown;

	protected WndCustomizationBase(String title, Icons titleIcon) {
		super();
		this.windowTitle = title != null ? title : "";
		this.windowIcon = titleIcon;
	}

	/**
	 * Safely shows a child modal window on the current active Scene.
	 * Always prefer this over GameScene.show(), which silently no-ops outside GameScene.
	 */
	public static void showModal(Window wnd) {
		if (wnd != null && ShatteredPixelDungeon.scene() != null) {
			ShatteredPixelDungeon.scene().addToFront(wnd);
		}
	}

	/**
	 * Register a callback invoked once when this window is dismissed.
	 */
	public WndCustomizationBase setOnDismiss(Runnable callback) {
		this.onDismissCallback = callback;
		return this;
	}

	/**
	 * Register a tab before calling initUI().
	 */
	protected void addTab(String label, TabBuilder builder) {
		tabEntries.add(new TabEntry(label, builder));
	}

	protected boolean requiresCustomMode() {
		return true;
	}

	protected boolean showResetButton() {
		return true;
	}

	protected String getResetButtonLabel() {
		return "Reset";
	}

	protected int getPreferredMaxWidth() {
		return 340;
	}

	protected int getPreferredMaxHeight() {
		return 260;
	}

	/**
	 * Optional category ID (from CustomizationKeys.CAT_*) for cross-tab modified counting.
	 */
	protected String getCategoryId() {
		return null;
	}

	/**
	 * Returns count of modified settings displayed in the header badge.
	 * Uses Customizations.countModifiedInCategory() when getCategoryId() is non-null,
	 * otherwise counts non-default bound controls on the current page.
	 */
	protected int getModifiedCount() {
		String cat = getCategoryId();
		if (cat != null && !cat.isEmpty()) {
			return com.shatteredpixel.shatteredpixeldungeon.Customizations.countModifiedInCategory(cat);
		}
		int count = 0;
		for (ControlBinding b : bindings) {
			if (b.isModified()) count++;
		}
		return count;
	}

	/**
	 * Override for single-page windows (when no tabs are registered via addTab).
	 */
	protected float buildSingleContent(Component content, float width) {
		return 0;
	}

	/**
	 * Called when the user confirms Reset Defaults in the footer.
	 */
	protected void onResetDefaults() {
		refreshAll();
	}

	/**
	 * Called at the end of refreshAll() for subclass-specific state sync.
	 */
	protected void onAfterRefresh() {
	}

	protected boolean isCompact() {
		return compact;
	}

	protected float padX() {
		return PAD_X;
	}

	protected float contentWidth() {
		return Math.max(80f, this.width - PAD_X - SCROLL_GUTTER);
	}

	protected int getActiveTabIndex() {
		return activeTabIndex;
	}

	protected OptionSlider getLastSlider() {
		return lastSlider;
	}

	protected CheckBox getLastCheckBox() {
		return lastCheckBox;
	}

	protected StyledButton getLastDropdown() {
		return lastDropdown;
	}

	/**
	 * Build the complete window frame, header, optional tabs, ScrollPane, and footer.
	 * Subclasses MUST call this at the end of their constructor.
	 */
	protected final void initUI() {
		// Always size relative to the UI camera / Window camera zoom (PixelScene.defaultZoom),
		// never Camera.main (which in GameScene is the zoomed dungeon world camera!).
		RectF blk = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK);
		float zoom = PixelScene.defaultZoom > 0 ? PixelScene.defaultZoom : 1f;
		int screenW = (int) (Game.width - blk.left - blk.right);
		int screenH = (int) (Game.height - blk.top - blk.bottom);
		int availW = Math.max(100, (int) (screenW / zoom));
		int availH = Math.max(120, (int) (screenH / zoom));

		if (PixelScene.uiCamera != null && PixelScene.uiCamera.width > 0 && PixelScene.uiCamera.height > 0) {
			RectF scaled = new RectF(blk).scale(1f / zoom);
			int uiW = Math.max(100, (int) (PixelScene.uiCamera.width - scaled.left - scaled.right));
			int uiH = Math.max(120, (int) (PixelScene.uiCamera.height - scaled.top - scaled.bottom));
			availW = Math.min(availW, uiW);
			availH = Math.min(availH, uiH);
		}

		int chromeHor = chrome != null ? chrome.marginHor() : 10;
		int chromeVer = chrome != null ? chrome.marginVer() : 10;
		int maxSafeW = Math.max(100, availW - chromeHor - 4);
		int maxSafeH = Math.max(120, availH - chromeVer - 8);

		compact = availW < 210;

		int w;
		int h;
		if (compact) {
			w = Math.min(maxSafeW, 200);
			h = Math.min(maxSafeH, Math.max(120, (int) (availH * 0.90f)));
		} else {
			w = Math.min(maxSafeW, Math.max(210, Math.min((int) (availW * 0.88f), getPreferredMaxWidth())));
			h = Math.min(maxSafeH, Math.max(140, Math.min((int) (availH * 0.88f), getPreferredMaxHeight())));
		}
		resize(w, h);

		buildHeaderBar(w);

		float curY = HEADER_H + 1;
		if (tabEntries.size() >= 2) {
			buildTabBar(w, curY);
			curY += TAB_BAR_H + 1;
		}

		bodyTop = curY;
		int footerY = h - FOOTER_H;
		bodyHeight = Math.max(40f, footerY - bodyTop);

		scrollContent = new Component();
		scrollPane = new ScrollPane(scrollContent);
		add(scrollPane);
		scrollPane.setRect(0, bodyTop, w, bodyHeight);

		buildFooter(footerY, FOOTER_H);

		// Populate initial content
		rebuildContent();
	}

	private void buildHeaderBar(int w) {
		ColorBlock headerBg = new ColorBlock(w, HEADER_H, COLOR_HEADER_BG);
		headerBg.x = 0;
		headerBg.y = 0;
		add(headerBg);

		ColorBlock headerRule = new ColorBlock(w, 1, COLOR_DIVIDER);
		headerRule.x = 0;
		headerRule.y = HEADER_H;
		add(headerRule);

		float titleLeft = 4;
		if (windowIcon != null) {
			Image ic = Icons.get(windowIcon);
			if (ic.height() > 14) {
				float s = 14f / ic.height();
				ic.scale.set(s);
			}
			ic.x = 4;
			ic.y = (HEADER_H - ic.height()) / 2f;
			PixelScene.align(ic);
			add(ic);
			titleLeft = ic.x + ic.width() + 4;
		}

		// Dedicated compact exit button (fixed 20x20, never overlaps scrolling content)
		btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				hide();
			}
		};
		btnExit.setRect(w - 20, 1, 20, 20);
		add(btnExit);

		// Modified badge sits left of exit button
		modifiedBadge = PixelScene.renderTextBlock("", 6);
		add(modifiedBadge);

		// Title
		titleLeftPos = titleLeft;
		titleTxt = PixelScene.renderTextBlock(windowTitle, compact ? 7 : 9);
		titleTxt.hardlight(TITLE_COLOR);
		float maxTitleW = Math.max(32, btnExit.left() - titleLeftPos - (compact ? 32 : 48));
		if (titleTxt.width() > maxTitleW) {
			titleTxt.maxWidth((int) maxTitleW);
		}
		titleTxt.setPos(titleLeftPos, (HEADER_H - titleTxt.height()) / 2f);
		PixelScene.align(titleTxt);
		add(titleTxt);
	}

	private void buildTabBar(int w, float tabY) {
		ColorBlock tabBg = new ColorBlock(w, TAB_BAR_H, 0x44000000);
		tabBg.x = 0;
		tabBg.y = tabY;
		add(tabBg);

		int count = tabEntries.size();
		float gap = 1f;
		float tabW = (w - gap * (count - 1)) / (float) count;

		for (int i = 0; i < count; i++) {
			final int idx = i;
			TabEntry entry = tabEntries.get(i);
			int fontSize = compact ? 6 : 7;
			StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, entry.label, fontSize) {
				@Override
				protected void onClick() {
					super.onClick();
					if (activeTabIndex != idx) {
						selectTab(idx);
					}
				}
			};
			float tx = i * (tabW + gap);
			btn.setRect(tx, tabY, tabW, TAB_BAR_H - 1);
			add(btn);
			entry.button = btn;

			ColorBlock underline = new ColorBlock(tabW, 2, COLOR_ACCENT);
			underline.x = tx;
			underline.y = tabY + TAB_BAR_H - 2;
			underline.visible = (i == activeTabIndex);
			add(underline);
			entry.underline = underline;
		}

		ColorBlock tabRule = new ColorBlock(w, 1, COLOR_DIVIDER);
		tabRule.x = 0;
		tabRule.y = tabY + TAB_BAR_H;
		add(tabRule);

		updateTabVisuals();

		KeyEvent.addKeyListener(tabCycleListener = new Signal.Listener<KeyEvent>() {
			@Override
			public boolean onSignal(KeyEvent keyEvent) {
				if (!keyEvent.pressed && KeyBindings.getActionForKey(keyEvent) == SPDAction.CYCLE) {
					if (tabEntries.size() >= 2) {
						selectTab((activeTabIndex + 1) % tabEntries.size());
						return true;
					}
				}
				return false;
			}
		});
	}

	private void updateTabVisuals() {
		for (int i = 0; i < tabEntries.size(); i++) {
			TabEntry entry = tabEntries.get(i);
			boolean selected = (i == activeTabIndex);
			if (entry.button != null) {
				entry.button.textColor(selected ? TITLE_COLOR : COLOR_MUTED);
			}
			if (entry.underline != null) {
				entry.underline.visible = selected;
			}
		}
	}

	public void selectTab(int index) {
		if (tabEntries.isEmpty()) return;
		activeTabIndex = Math.max(0, Math.min(tabEntries.size() - 1, index));
		updateTabVisuals();
		rebuildContent();
	}

	/**
	 * Footer action bar (fixed outside ScrollPane). Subclasses may override.
	 */
	protected void buildFooter(int footerY, int footerH) {
		ColorBlock footerBg = new ColorBlock(width, footerH, COLOR_HEADER_BG);
		footerBg.x = 0;
		footerBg.y = footerY;
		add(footerBg);

		ColorBlock footerRule = new ColorBlock(width, 1, COLOR_DIVIDER);
		footerRule.x = 0;
		footerRule.y = footerY;
		add(footerRule);

		int btnH = footerH - 4;
		int btnY = footerY + 2;
		int textSize = compact ? 7 : 8;

		if (showResetButton()) {
			int gap = 4;
			int halfW = (width - 8 - gap) / 2;

			RedButton btnReset = new RedButton(getResetButtonLabel(), textSize) {
				@Override
				protected void onClick() {
					super.onClick();
					confirmAndReset();
				}
			};
			btnReset.setRect(4, btnY, halfW, btnH);
			add(btnReset);

			RedButton btnDone = new RedButton("Done", textSize) {
				@Override
				protected void onClick() {
					super.onClick();
					hide();
				}
			};
			btnDone.setRect(4 + halfW + gap, btnY, width - 8 - halfW - gap, btnH);
			add(btnDone);
		} else {
			RedButton btnDone = new RedButton("Done", textSize) {
				@Override
				protected void onClick() {
					super.onClick();
					hide();
				}
			};
			btnDone.setRect(4, btnY, width - 8, btnH);
			add(btnDone);
		}
	}

	protected void confirmAndReset() {
		showModal(new WndOptions(
				Icons.get(Icons.WARNING),
				"Reset " + windowTitle + "?",
				"Restore all settings in " + windowTitle + " back to their default values?",
				"Reset Defaults",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					onResetDefaults();
					updateModifiedBadge();
				}
			}
		});
	}

	/**
	 * Clears and rebuilds the active scrollable content (respecting the Custom Mode gate).
	 */
	public void rebuildContent() {
		if (destroyed || scrollContent == null || scrollPane == null) return;

		bindings.clear();
		lastSlider = null;
		lastCheckBox = null;
		lastDropdown = null;
		scrollContent.destroyAll();

		float cw = contentWidth();
		float contentH;

		if (requiresCustomMode() && com.shatteredpixel.shatteredpixeldungeon.Customizations.hasActiveEnabledMods()) {
			contentH = buildModsActiveGate(scrollContent, cw);
		} else if (requiresCustomMode() && !SPDSettings.customMode()) {
			contentH = buildCustomModeGate(scrollContent, cw);
		} else if (!tabEntries.isEmpty()) {
			contentH = tabEntries.get(activeTabIndex).builder.build(scrollContent, cw);
		} else {
			contentH = buildSingleContent(scrollContent, cw);
		}

		scrollContent.setSize(width, Math.max(bodyHeight, contentH + 8));
		scrollPane.setRect(0, bodyTop, width, bodyHeight);
		scrollPane.scrollTo(0, 0);
		scrollPane.giveScrollPriority();

		updateModifiedBadge();
		onAfterRefresh();
	}

	private float buildModsActiveGate(Component parent, float cw) {
		float y = 14;
		Image warnIcon = Icons.get(Icons.WARNING);
		warnIcon.hardlight(0xFFFF8844);
		warnIcon.x = padX() + (cw - warnIcon.width()) / 2f;
		warnIcon.y = y;
		parent.add(warnIcon);
		y = warnIcon.y + warnIcon.height() + 6;

		RenderedTextBlock heading = PixelScene.renderTextBlock("Customizations Disabled", compact ? 8 : 9);
		heading.hardlight(Window.TITLE_COLOR);
		heading.maxWidth((int) cw);
		heading.align(RenderedTextBlock.CENTER_ALIGN);
		heading.setPos(padX() + (cw - heading.width()) / 2f, y);
		parent.add(heading);
		y = heading.bottom() + 6;

		RenderedTextBlock msg = PixelScene.renderTextBlock(
				"Active mods are currently enabled.\n\nDisable all mods in Modifications to edit or play " + windowTitle + " customizations.",
				compact ? 7 : 8);
		msg.maxWidth((int) cw);
		msg.align(RenderedTextBlock.CENTER_ALIGN);
		msg.setPos(padX() + (cw - msg.width()) / 2f, y);
		parent.add(msg);
		y = msg.bottom() + 10;

		int btnH = AccessibilityConstants.getButtonHeight();
		RedButton btnMods = new RedButton("Open Modifications", compact ? 7 : 8) {
			@Override
			protected void onClick() {
				super.onClick();
				hide();
				ShatteredPixelDungeon.switchNoFade(
						com.shatteredpixel.shatteredpixeldungeon.scenes.ModificationsScene.class);
			}
		};
		btnMods.icon(Icons.get(Icons.CHANGES));
		btnMods.setRect(padX(), y, cw, btnH);
		parent.add(btnMods);
		return btnMods.bottom() + 12;
	}

	private float buildCustomModeGate(Component parent, float cw) {
		float y = 14;
		Image warnIcon = Icons.get(Icons.WARNING);
		warnIcon.x = padX() + (cw - warnIcon.width()) / 2f;
		warnIcon.y = y;
		parent.add(warnIcon);
		y = warnIcon.y + warnIcon.height() + 6;

		RenderedTextBlock msg = PixelScene.renderTextBlock(
				"Custom Mode is currently disabled.\n\nEnable Custom Mode to customize " + windowTitle + " settings.",
				compact ? 7 : 8);
		msg.maxWidth((int) cw);
		msg.align(RenderedTextBlock.CENTER_ALIGN);
		msg.setPos(padX() + (cw - msg.width()) / 2f, y);
		parent.add(msg);
		y = msg.bottom() + 10;

		int btnH = AccessibilityConstants.getButtonHeight();
		RedButton btnEnable = new RedButton("Enable Custom Mode", compact ? 7 : 8) {
			@Override
			protected void onClick() {
				super.onClick();
				if (com.shatteredpixel.shatteredpixeldungeon.Customizations.hasActiveEnabledMods()) {
					rebuildContent();
					return;
				}
				SPDSettings.customMode(true);
				rebuildContent();
			}
		};
		btnEnable.setRect(padX(), y, cw, btnH);
		parent.add(btnEnable);
		return btnEnable.bottom() + 12;
	}

	/**
	 * Refresh all bound controls in-place from SPDSettings without tearing down scroll position.
	 */
	public void refreshAll() {
		if (destroyed) return;
		for (ControlBinding b : bindings) {
			b.refresh();
		}
		updateModifiedBadge();
		onAfterRefresh();
	}

	/**
	 * Update the header modified-count pill ("3 mod" / "Default").
	 */
	public void updateModifiedBadge() {
		if (destroyed || modifiedBadge == null || btnExit == null) return;
		int count = getModifiedCount();
		if (count > 0) {
			modifiedBadge.text(count + (compact ? " mod" : " modified"));
			modifiedBadge.hardlight(COLOR_MODIFIED);
		} else {
			modifiedBadge.text("Default");
			modifiedBadge.hardlight(COLOR_MUTED);
		}
		modifiedBadge.setPos(
				btnExit.left() - modifiedBadge.width() - 4,
				(HEADER_H - modifiedBadge.height()) / 2f);
		PixelScene.align(modifiedBadge);

		if (titleTxt != null) {
			float maxTitleW = Math.max(24, modifiedBadge.left() - titleLeftPos - 3);
			titleTxt.maxWidth((int) maxTitleW);
			titleTxt.setPos(titleLeftPos, (HEADER_H - titleTxt.height()) / 2f);
			PixelScene.align(titleTxt);
		}
	}

	// =========================================================================
	// REUSABLE SECTION & CONTROL BUILDERS
	// =========================================================================

	protected float addSectionHeader(Component parent, float y, String title) {
		return addSectionHeader(parent, y, null, title);
	}

	protected float addSectionHeader(Component parent, float y, Icons icon, String title) {
		float cw = contentWidth();
		float headerH = 15f;

		ColorBlock bg = new ColorBlock(cw, headerH, COLOR_SECTION_BG);
		bg.x = padX();
		bg.y = y;
		parent.add(bg);

		ColorBlock accent = new ColorBlock(2, headerH, COLOR_ACCENT);
		accent.x = padX();
		accent.y = y;
		parent.add(accent);

		float textX = padX() + 5;
		if (icon != null) {
			Image ic = Icons.get(icon);
			if (ic.height() > 11) {
				ic.scale.set(11f / ic.height());
			}
			ic.x = textX;
			ic.y = y + (headerH - ic.height()) / 2f;
			PixelScene.align(ic);
			parent.add(ic);
			textX = ic.x + ic.width() + 3;
		}

		RenderedTextBlock lbl = PixelScene.renderTextBlock(title, compact ? 7 : 8);
		lbl.hardlight(TITLE_COLOR);
		lbl.setPos(textX, y + (headerH - lbl.height()) / 2f);
		PixelScene.align(lbl);
		parent.add(lbl);

		return y + headerH + 4;
	}

	protected float addInfoBanner(Component parent, float y, String text, int textColor) {
		float cw = contentWidth();
		RenderedTextBlock txt = PixelScene.renderTextBlock(text, 6);
		txt.hardlight(textColor);
		txt.maxWidth((int) (cw - 8));
		float boxH = txt.height() + 6;

		ColorBlock bg = new ColorBlock(cw, boxH, 0x33000000);
		bg.x = padX();
		bg.y = y;
		parent.add(bg);

		txt.setPos(padX() + 4, y + 3);
		PixelScene.align(txt);
		parent.add(txt);

		return y + boxH + 4;
	}

	/**
	 * Convenience builder for standard 0.1x-step float multiplier sliders.
	 */
	protected float addMultiplierSliderRow(Component parent, float y, String label, String key,
			float minVal, float maxVal, float defaultVal, FloatConsumer onChange) {
		return addFloatSliderRow(parent, y, label, key,
				minVal, maxVal, 0.1f, defaultVal,
				String.format(Locale.ROOT, "%.1fx", minVal),
				String.format(Locale.ROOT, "%.1fx", maxVal),
				v -> String.format(Locale.ROOT, "%.1fx", v),
				null, onChange);
	}

	/**
	 * Stacked responsive float slider row:
	 * Top row: Label (+ optional clickable SettingMetadata info button) + right-aligned live value readout.
	 * Bottom row: Full-width OptionSlider with live drag feedback.
	 */
	protected float addFloatSliderRow(Component parent, float y, String label, String key,
			float minVal, float maxVal, float step, float defaultVal,
			String minLabel, String maxLabel,
			FloatFormatter formatter, String explicitTooltip,
			FloatConsumer onChange) {

		float cw = contentWidth();
		float safeStep = step > 0f ? step : 0.1f;
		int maxIdx = Math.max(1, Math.round((maxVal - minVal) / safeStep));
		FloatFormatter fmt = formatter != null ? formatter : (v -> String.format(Locale.ROOT, "%.1fx", v));

		String tooltip = resolveTooltip(key, explicitTooltip);
		boolean dangerous = SettingMetadata.isDangerous(key);

		// Top row: label + optional info button + live right-aligned readout
		RenderedTextBlock valueLabel = PixelScene.renderTextBlock(fmt.format(defaultVal), 7);
		parent.add(valueLabel);

		IconButton infoBtn = null;
		float infoW = 0f;
		if (!tooltip.isEmpty()) {
			infoBtn = createInfoButton(label, tooltip, dangerous);
			infoW = infoBtn.width() + 2;
		}

		RenderedTextBlock nameLabel = PixelScene.renderTextBlock(label, 7);
		if (dangerous) {
			nameLabel.hardlight(COLOR_WARNING);
		}
		float maxNameW = Math.max(40f, cw - infoW - 38f);
		if (nameLabel.width() > maxNameW) {
			nameLabel.maxWidth((int) maxNameW);
		}
		nameLabel.setPos(padX(), y);
		PixelScene.align(nameLabel);
		parent.add(nameLabel);

		if (infoBtn != null) {
			infoBtn.setPos(nameLabel.right() + 2, y + (nameLabel.height() - infoBtn.height()) / 2f);
			PixelScene.align(infoBtn);
			parent.add(infoBtn);
		}

		final float rowTopY = y;
		final float rowRightX = padX() + cw;
		Runnable positionReadout = () -> {
			valueLabel.setPos(rowRightX - valueLabel.width(), rowTopY);
			PixelScene.align(valueLabel);
		};

		float saved = SPDSettings.getFloat(key, defaultVal);
		if (Float.isNaN(saved) || Float.isInfinite(saved)) saved = defaultVal;
		saved = Math.max(minVal, Math.min(maxVal, saved));
		int initIdx = Math.max(0, Math.min(maxIdx, Math.round((saved - minVal) / safeStep)));

		y = Math.max(nameLabel.bottom(), infoBtn != null ? infoBtn.bottom() : 0) + 1;

		OptionSlider slider = new OptionSlider("", minLabel, maxLabel, 0, maxIdx, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				if (destroyed) return;
				float newVal = roundToStep(minVal + getSelectedValue() * safeStep, safeStep);
				newVal = Math.max(minVal, Math.min(maxVal, newVal));
				if (onChange != null) {
					onChange.accept(newVal);
				} else {
					SPDSettings.put(key, newVal);
				}
				updateModifiedBadge();
			}
		};

		slider.setLiveValueListener(idx -> {
			float v = roundToStep(minVal + idx * safeStep, safeStep);
			v = Math.max(minVal, Math.min(maxVal, v));
			valueLabel.text(fmt.format(v));
			boolean modified = Math.abs(v - defaultVal) > (safeStep * 0.25f);
			valueLabel.hardlight(modified ? COLOR_MODIFIED : COLOR_DEFAULT);
			positionReadout.run();
		});

		float sliderH = compact ? 18f : 17f;
		slider.setRect(padX(), y, cw, sliderH);
		slider.setSelectedValue(initIdx);
		parent.add(slider);
		lastSlider = slider;

		bindings.add(new ControlBinding() {
			@Override
			public void refresh() {
				float cur = SPDSettings.getFloat(key, defaultVal);
				if (Float.isNaN(cur) || Float.isInfinite(cur)) cur = defaultVal;
				cur = Math.max(minVal, Math.min(maxVal, cur));
				int idx = Math.max(0, Math.min(maxIdx, Math.round((cur - minVal) / safeStep)));
				slider.setSelectedValue(idx);
			}

			@Override
			public boolean isModified() {
				float cur = SPDSettings.getFloat(key, defaultVal);
				if (Float.isNaN(cur) || Float.isInfinite(cur)) return false;
				return Math.abs(cur - defaultVal) > (safeStep * 0.25f);
			}
		});

		return slider.bottom() + 5;
	}

	/**
	 * Stacked responsive integer slider row (step-aware, e.g. Gold 0..5000 step 100, Level 1..30 step 1).
	 */
	protected float addIntSliderRow(Component parent, float y, String label, String key,
			int minVal, int maxVal, int step, int defaultVal,
			String minLabel, String maxLabel,
			OptionSlider.ValueFormatter formatter, String explicitTooltip,
			IntConsumer onChange) {

		float cw = contentWidth();
		int safeStep = Math.max(1, step);
		int maxIdx = Math.max(1, (maxVal - minVal) / safeStep);
		OptionSlider.ValueFormatter fmt = formatter != null ? formatter : String::valueOf;

		String tooltip = resolveTooltip(key, explicitTooltip);
		boolean dangerous = SettingMetadata.isDangerous(key);

		RenderedTextBlock valueLabel = PixelScene.renderTextBlock(fmt.format(defaultVal), 7);
		parent.add(valueLabel);

		IconButton infoBtn = null;
		float infoW = 0f;
		if (!tooltip.isEmpty()) {
			infoBtn = createInfoButton(label, tooltip, dangerous);
			infoW = infoBtn.width() + 2;
		}

		RenderedTextBlock nameLabel = PixelScene.renderTextBlock(label, 7);
		if (dangerous) {
			nameLabel.hardlight(COLOR_WARNING);
		}
		float maxNameW = Math.max(40f, cw - infoW - 38f);
		if (nameLabel.width() > maxNameW) {
			nameLabel.maxWidth((int) maxNameW);
		}
		nameLabel.setPos(padX(), y);
		PixelScene.align(nameLabel);
		parent.add(nameLabel);

		if (infoBtn != null) {
			infoBtn.setPos(nameLabel.right() + 2, y + (nameLabel.height() - infoBtn.height()) / 2f);
			PixelScene.align(infoBtn);
			parent.add(infoBtn);
		}

		final float rowTopY = y;
		final float rowRightX = padX() + cw;
		Runnable positionReadout = () -> {
			valueLabel.setPos(rowRightX - valueLabel.width(), rowTopY);
			PixelScene.align(valueLabel);
		};

		int saved = Math.max(minVal, Math.min(maxVal, SPDSettings.getInt(key, defaultVal)));
		int initIdx = Math.max(0, Math.min(maxIdx, Math.round((saved - minVal) / (float) safeStep)));

		y = Math.max(nameLabel.bottom(), infoBtn != null ? infoBtn.bottom() : 0) + 1;

		OptionSlider slider = new OptionSlider("", minLabel, maxLabel, 0, maxIdx, OptionSlider.SliderType.NONE) {
			@Override
			protected void onChange() {
				if (destroyed) return;
				int newVal = Math.max(minVal, Math.min(maxVal, minVal + getSelectedValue() * safeStep));
				if (onChange != null) {
					onChange.accept(newVal);
				} else {
					SPDSettings.put(key, newVal);
				}
				updateModifiedBadge();
			}
		};

		slider.setLiveValueListener(idx -> {
			int v = Math.max(minVal, Math.min(maxVal, minVal + idx * safeStep));
			valueLabel.text(fmt.format(v));
			valueLabel.hardlight(v != defaultVal ? COLOR_MODIFIED : COLOR_DEFAULT);
			positionReadout.run();
		});

		float sliderH = compact ? 18f : 17f;
		slider.setRect(padX(), y, cw, sliderH);
		slider.setSelectedValue(initIdx);
		parent.add(slider);
		lastSlider = slider;

		bindings.add(new ControlBinding() {
			@Override
			public void refresh() {
				int cur = Math.max(minVal, Math.min(maxVal, SPDSettings.getInt(key, defaultVal)));
				int idx = Math.max(0, Math.min(maxIdx, Math.round((cur - minVal) / (float) safeStep)));
				slider.setSelectedValue(idx);
			}

			@Override
			public boolean isModified() {
				return SPDSettings.getInt(key, defaultVal) != defaultVal;
			}
		});

		return slider.bottom() + 5;
	}

	/**
	 * Tracked responsive dropdown row. Uses showModal() so it ALWAYS opens cleanly outside GameScene,
	 * and updates button label + highlight automatically on refreshAll().
	 */
	protected float addDropdownRow(Component parent, float y, String label, String key,
			String[] options, int defaultIndex, String explicitTooltip, IntConsumer onChange) {

		float cw = contentWidth();
		int safeDef = (options != null && options.length > 0)
				? Math.max(0, Math.min(options.length - 1, defaultIndex))
				: 0;
		int curIdx = SPDSettings.getInt(key, safeDef);
		if (options == null || options.length == 0) return y;
		if (curIdx < 0 || curIdx >= options.length) curIdx = safeDef;

		String tooltip = resolveTooltip(key, explicitTooltip);
		boolean dangerous = SettingMetadata.isDangerous(key);

		IconButton infoBtn = null;
		float infoW = 0f;
		if (!tooltip.isEmpty()) {
			infoBtn = createInfoButton(label, tooltip, dangerous);
			infoW = infoBtn.width() + 2;
		}

		RenderedTextBlock nameLabel = PixelScene.renderTextBlock(label, 7);
		if (dangerous) {
			nameLabel.hardlight(COLOR_WARNING);
		}

		int dropH = AccessibilityConstants.getDropDownHeight();
		int dropTextSize = compact ? 7 : 8;

		final StyledButton dropdown = new StyledButton(Chrome.Type.GREY_BUTTON_TR, options[curIdx], dropTextSize) {
			@Override
			protected void onClick() {
				super.onClick();
				WndOptions optWnd = new WndOptions(label,
						!tooltip.isEmpty() ? tooltip : ("Choose " + label.toLowerCase(Locale.ROOT) + ":"),
						options) {
					@Override
					protected void onSelect(int index) {
						if (index < 0 || index >= options.length) return;
						text(options[index]);
						textColor(index != safeDef ? COLOR_MODIFIED : Window.WHITE);
						if (onChange != null) {
							onChange.accept(index);
						} else {
							SPDSettings.put(key, index);
						}
						updateModifiedBadge();
					}
				};
				showModal(optWnd);
			}
		};
		dropdown.textColor(curIdx != safeDef ? COLOR_MODIFIED : Window.WHITE);

		float nextY;
		if (compact) {
			// Stacked on narrow portrait screens: zero clipping
			float maxNameW = Math.max(40f, cw - infoW - 2f);
			if (nameLabel.width() > maxNameW) {
				nameLabel.maxWidth((int) maxNameW);
			}
			nameLabel.setPos(padX(), y);
			PixelScene.align(nameLabel);
			parent.add(nameLabel);

			if (infoBtn != null) {
				infoBtn.setPos(nameLabel.right() + 2, y + (nameLabel.height() - infoBtn.height()) / 2f);
				PixelScene.align(infoBtn);
				parent.add(infoBtn);
			}

			float btnY = Math.max(nameLabel.bottom(), infoBtn != null ? infoBtn.bottom() : 0) + 2;
			dropdown.setRect(padX(), btnY, cw, dropH);
			parent.add(dropdown);
			nextY = dropdown.bottom() + 5;
		} else {
			// Two-column split on landscape/desktop
			float dropW = Math.max(84f, cw * 0.44f);
			float labelAreaW = cw - dropW - 6f;
			float maxNameW = Math.max(40f, labelAreaW - infoW);
			if (nameLabel.width() > maxNameW) {
				nameLabel.maxWidth((int) maxNameW);
			}
			float rowH = Math.max(dropH, nameLabel.height());
			nameLabel.setPos(padX(), y + (rowH - nameLabel.height()) / 2f);
			PixelScene.align(nameLabel);
			parent.add(nameLabel);

			if (infoBtn != null) {
				infoBtn.setPos(nameLabel.right() + 2, y + (rowH - infoBtn.height()) / 2f);
				PixelScene.align(infoBtn);
				parent.add(infoBtn);
			}

			dropdown.setRect(padX() + cw - dropW, y + (rowH - dropH) / 2f, dropW, dropH);
			parent.add(dropdown);
			nextY = y + rowH + 5;
		}

		lastDropdown = dropdown;

		bindings.add(new ControlBinding() {
			@Override
			public void refresh() {
				int idx = SPDSettings.getInt(key, safeDef);
				if (idx < 0 || idx >= options.length) idx = safeDef;
				dropdown.text(options[idx]);
				dropdown.textColor(idx != safeDef ? COLOR_MODIFIED : Window.WHITE);
			}

			@Override
			public boolean isModified() {
				int idx = SPDSettings.getInt(key, safeDef);
				return idx != safeDef;
			}
		});

		return nextY;
	}

	/**
	 * Tracked checkbox toggle row with optional clickable SettingMetadata info button & danger highlight.
	 */
	protected float addToggleRow(Component parent, float y, String label, String key,
			boolean defaultVal, String explicitTooltip, BoolConsumer onChange) {

		float cw = contentWidth();
		int cbH = AccessibilityConstants.getCheckBoxHeight();
		String tooltip = resolveTooltip(key, explicitTooltip);
		boolean dangerous = SettingMetadata.isDangerous(key);

		IconButton infoBtn = null;
		float cbW = cw;
		if (!tooltip.isEmpty()) {
			infoBtn = createInfoButton(label, tooltip, dangerous);
			cbW = Math.max(60f, cw - infoBtn.width() - 3f);
		}

		boolean cur = SPDSettings.getBoolean(key, defaultVal);
		CheckBox cb = new CheckBox(label) {
			@Override
			protected void onClick() {
				super.onClick();
				boolean val = checked();
				textColor(val != defaultVal ? (dangerous ? COLOR_WARNING : COLOR_MODIFIED) : Window.WHITE);
				if (onChange != null) {
					onChange.accept(val);
				} else {
					SPDSettings.put(key, val);
				}
				updateModifiedBadge();
			}
		};
		cb.checked(cur);
		cb.setRect(padX(), y, cbW, cbH);
		cb.textColor(cur != defaultVal ? (dangerous ? COLOR_WARNING : COLOR_MODIFIED) : Window.WHITE);
		parent.add(cb);
		lastCheckBox = cb;

		if (infoBtn != null) {
			infoBtn.setPos(padX() + cw - infoBtn.width(), y + (cbH - infoBtn.height()) / 2f);
			PixelScene.align(infoBtn);
			parent.add(infoBtn);
		}

		bindings.add(new ControlBinding() {
			@Override
			public void refresh() {
				boolean v = SPDSettings.getBoolean(key, defaultVal);
				cb.checked(v);
				cb.textColor(v != defaultVal ? (dangerous ? COLOR_WARNING : COLOR_MODIFIED) : Window.WHITE);
			}

			@Override
			public boolean isModified() {
				return SPDSettings.getBoolean(key, defaultVal) != defaultVal;
			}
		});

		return cb.bottom() + 4;
	}

	/**
	 * Full-width action button row inside scrollable content.
	 */
	protected float addButtonRow(Component parent, float y, String label, Runnable onClick) {
		return addButtonRow(parent, y, label, 0, onClick);
	}

	/**
	 * Full-width action button row with optional custom text color inside scrollable content.
	 */
	protected float addButtonRow(Component parent, float y, String label, int textColor, Runnable onClick) {
		float cw = contentWidth();
		int btnH = AccessibilityConstants.getButtonHeight();
		RedButton btn = new RedButton(label, AccessibilityConstants.getButtonTextSize()) {
			@Override
			protected void onClick() {
				super.onClick();
				if (onClick != null) onClick.run();
			}
		};
		if (textColor != 0) {
			btn.textColor(textColor);
		}
		btn.setRect(padX(), y, cw, btnH);
		parent.add(btn);
		return btn.bottom() + 4;
	}

	/**
	 * Responsive multi-column button grid (e.g. for presets). Highlights activeIndex in green if >= 0.
	 */
	protected float addButtonGrid(Component parent, float y, String[] labels, int activeIndex,
			int desktopCols, int portraitCols, IntConsumer onClick) {
		if (labels == null || labels.length == 0) return y;
		int cols = Math.max(1, compact ? portraitCols : desktopCols);
		float cw = contentWidth();
		float gap = 3f;
		float cellW = (cw - gap * (cols - 1)) / (float) cols;
		int btnH = AccessibilityConstants.getButtonHeight();
		int textSize = compact ? 7 : 8;

		float curY = y;
		for (int i = 0; i < labels.length; i++) {
			final int idx = i;
			int col = i % cols;
			int row = i / cols;
			float bx = padX() + col * (cellW + gap);
			float by = y + row * (btnH + gap);

			RedButton btn = new RedButton(labels[i], textSize) {
				@Override
				protected void onClick() {
					super.onClick();
					if (onClick != null) onClick.accept(idx);
				}
			};
			if (i == activeIndex) {
				btn.textColor(0x44FF44);
			}
			btn.setRect(bx, by, cellW, btnH);
			parent.add(btn);
			curY = Math.max(curY, btn.bottom());
		}
		return curY + 5;
	}

	/**
	 * Two side-by-side buttons inside scrollable content.
	 */
	protected float addTwoButtonRow(Component parent, float y,
			String leftLabel, Runnable leftClick,
			String rightLabel, Runnable rightClick) {
		float cw = contentWidth();
		int btnH = AccessibilityConstants.getButtonHeight();
		int textSize = compact ? 7 : 8;
		float gap = 4f;
		float halfW = (cw - gap) / 2f;

		RedButton leftBtn = new RedButton(leftLabel, textSize) {
			@Override
			protected void onClick() {
				super.onClick();
				if (leftClick != null) leftClick.run();
			}
		};
		leftBtn.setRect(padX(), y, halfW, btnH);
		parent.add(leftBtn);

		RedButton rightBtn = new RedButton(rightLabel, textSize) {
			@Override
			protected void onClick() {
				super.onClick();
				if (rightClick != null) rightClick.run();
			}
		};
		rightBtn.setRect(padX() + halfW + gap, y, cw - halfW - gap, btnH);
		parent.add(rightBtn);

		return y + btnH + 4;
	}

	/**
	 * Creates a compact clickable info icon button opening a WndTitledMessage tooltip dialog.
	 */
	protected IconButton createInfoButton(String title, String tooltip, boolean dangerous) {
		Image icon = Icons.get(dangerous ? Icons.WARNING : Icons.INFO);
		if (icon.height() > 11) {
			icon.scale.set(11f / icon.height());
		}
		if (dangerous) {
			icon.hardlight(COLOR_WARNING);
		} else {
			icon.hardlight(0xAAAAFF);
		}

		IconButton btn = new IconButton(icon) {
			@Override
			protected void onClick() {
				super.onClick();
				Image dlgIcon = Icons.get(dangerous ? Icons.WARNING : Icons.INFO);
				if (dangerous) {
					dlgIcon.hardlight(COLOR_WARNING);
				}
				showModal(new WndTitledMessage(dlgIcon, title, tooltip));
			}

			@Override
			protected String hoverText() {
				return tooltip;
			}
		};
		int sz = compact ? 14 : 14;
		btn.setSize(sz, sz);
		return btn;
	}

	protected static String resolveTooltip(String key, String explicitTooltip) {
		if (explicitTooltip != null && !explicitTooltip.isEmpty()) {
			return explicitTooltip;
		}
		if (key != null && !key.isEmpty()) {
			String meta = SettingMetadata.getTooltip(key);
			if (meta != null && !meta.isEmpty()) {
				return meta;
			}
		}
		return "";
	}

	private static float roundToStep(float value, float step) {
		if (step <= 0f) return value;
		// Snap away IEEE-754 drift (e.g. 0.30000001f -> 0.3f)
		double inv = 1.0 / step;
		if (Math.abs(inv - Math.round(inv)) < 1e-4) {
			long factor = Math.round(inv);
			return (float) (Math.round(value * factor) / (double) factor);
		}
		return Math.round(value / step) * step;
	}

	@Override
	public void hide() {
		if (!dismissNotified) {
			dismissNotified = true;
			if (onDismissCallback != null) {
				Runnable cb = onDismissCallback;
				onDismissCallback = null;
				cb.run();
			}
		}
		super.hide();
	}

	@Override
	public void destroy() {
		destroyed = true;
		super.destroy();
		modifiedBadge = null;
		titleTxt = null;
		if (tabCycleListener != null) {
			KeyEvent.removeKeyListener(tabCycleListener);
			tabCycleListener = null;
		}
	}
}
