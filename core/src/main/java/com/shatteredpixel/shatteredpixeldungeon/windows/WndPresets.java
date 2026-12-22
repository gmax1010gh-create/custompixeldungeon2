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

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Customizations;
import com.shatteredpixel.shatteredpixeldungeon.DifficultyPreset;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;

import java.util.List;

/**
 * Unified scrollable preset manager built on WndCustomizationBase.
 *
 * Tab 1 ("Curated"): 8 built-in presets spanning Characters, Items, and Mechanics.
 * Tab 2 ("Saved & Share"): Save/Load/Delete named user presets + CPD2 Share Code copy/import.
 */
public class WndPresets extends WndCustomizationBase {

	private final Callback onPresetSelected;

	public WndPresets() {
		this(null);
	}

	public WndPresets(Callback onPresetSelected) {
		super("PRESETS", Icons.PREFS);
		this.onPresetSelected = onPresetSelected;

		addTab("Curated", this::buildCuratedTab);
		addTab("Saved & Share", this::buildSavedAndShareTab);

		initUI();
	}

	@Override
	protected boolean showResetButton() {
		return true;
	}

	@Override
	protected String getResetButtonLabel() {
		return "Vanilla";
	}

	@Override
	protected int getModifiedCount() {
		return Customizations.countAllModified();
	}

	@Override
	protected int getPreferredMaxWidth() {
		return 340;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected void onResetDefaults() {
		DifficultyPreset.NORMAL.apply();
		notifyChanged();
		rebuildContent();
	}

	private void notifyChanged() {
		updateModifiedBadge();
		if (onPresetSelected != null) {
			onPresetSelected.call();
		}
	}

	private float buildCuratedTab(Component content, float width) {
		float y = 4f;
		float cw = contentWidth();
		float px = padX();

		DifficultyPreset current = DifficultyPreset.detectCurrentPreset();
		y = addInfoBanner(content, y,
				"Active Preset: " + current.label + "  (" + Customizations.countAllModified() + " total tweaks)",
				current.accentColor);

		y = addSectionHeader(content, y + 2f, Icons.ENTER, "CURATED PRESETS (CHARS + ITEMS + MECH)");

		for (final DifficultyPreset preset : DifficultyPreset.curatedPresets()) {
			boolean active = (preset == current);
			y = addPresetCard(content, y, px, cw, preset, active);
		}

		return y + 6f;
	}

	private float addPresetCard(Component parent, float y, float px, float cw,
			final DifficultyPreset preset, boolean active) {
		float innerPad = 5f;
		float btnW = isCompact() ? 42f : 50f;
		float textMaxW = Math.max(50f, cw - btnW - innerPad * 3f);

		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(
				active ? preset.label + " (Active)" : preset.label,
				isCompact() ? 7 : 8);
		nameTxt.hardlight(preset.accentColor);
		nameTxt.maxWidth((int) textMaxW);

		RenderedTextBlock descTxt = PixelScene.renderTextBlock(preset.summary, 6);
		descTxt.hardlight(0xCCCCCC);
		descTxt.maxWidth((int) textMaxW);

		float cardH = Math.max(26f, nameTxt.height() + descTxt.height() + 9f);

		// Card background + accent left stripe
		ColorBlock bg = new ColorBlock(cw, cardH, active ? 0x88223322 : 0x55000000);
		bg.x = px;
		bg.y = y;
		parent.add(bg);

		ColorBlock accent = new ColorBlock(3f, cardH, 0xFF000000 | preset.accentColor);
		accent.x = px;
		accent.y = y;
		parent.add(accent);

		nameTxt.setPos(px + innerPad + 2f, y + 3f);
		PixelScene.align(nameTxt);
		parent.add(nameTxt);

		descTxt.setPos(px + innerPad + 2f, nameTxt.bottom() + 2f);
		PixelScene.align(descTxt);
		parent.add(descTxt);

		float btnH = Math.min(cardH - 6f, 18f);
		StyledButton btnApply = new StyledButton(Chrome.Type.RED_BUTTON, active ? "Reapply" : "Apply", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				confirmApplyPreset(preset);
			}
		};
		btnApply.textColor(active ? 0x88FF88 : TITLE_COLOR);
		btnApply.setRect(px + cw - btnW - 3f, y + (cardH - btnH) / 2f, btnW, btnH);
		parent.add(btnApply);

		return y + cardH + 4f;
	}

	private void confirmApplyPreset(final DifficultyPreset preset) {
		showModal(new WndOptions(
				Icons.get(Icons.PREFS),
				"Apply " + preset.label + "?",
				preset.description + "\n\n" + preset.summary + "\n\nThis resets Characters, Items, and Mechanics before applying.",
				"Apply Preset",
				"Cancel") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					preset.apply();
					notifyChanged();
					rebuildContent();
				}
			}
		});
	}

	private float buildSavedAndShareTab(Component content, float width) {
		float y = 4f;
		float cw = contentWidth();
		float px = padX();

		// === SHARE CODES ===
		y = addSectionHeader(content, y, Icons.CHANGES, "SHARE CODE (EXPORT / IMPORT)");
		y = addTwoButtonRow(content, y,
				"Copy Code", () -> {
					String code = DifficultyPreset.exportShareCode();
					try {
						Gdx.app.getClipboard().setContents(code);
						showModal(new WndTitledMessage(
								Icons.get(Icons.CHECKED),
								"Share Code Copied",
								"Copied to clipboard!\n\n" + code));
					} catch (Exception e) {
						showModal(new WndTitledMessage(
								Icons.get(Icons.INFO),
								"Share Code",
								code));
					}
				},
				"Import Code", () -> {
					String initial = "";
					try {
						String clip = Gdx.app.getClipboard().getContents();
						if (clip != null && clip.trim().startsWith("CPD2:")) {
							initial = clip.trim();
						}
					} catch (Exception ignored) {
					}
					showModal(new WndTextInput(
							"Import Preset Code",
							"Paste a CPD2:... share code below to apply it across Characters, Items, and Mechanics:",
							initial, 2000, true, "Import", "Cancel") {
						@Override
						public void onSelect(boolean positive, String text) {
							if (!positive) return;
							String err = DifficultyPreset.importShareCode(text);
							if (err != null) {
								showModal(new WndTitledMessage(Icons.get(Icons.WARNING), "Import Failed", err));
							} else {
								notifyChanged();
								rebuildContent();
								showModal(new WndTitledMessage(
										Icons.get(Icons.CHECKED),
										"Preset Imported",
										"Successfully imported preset (" + Customizations.countAllModified() + " total tweaks)."));
							}
						}
					});
				});

		// === USER PRESETS ===
		y = addSectionHeader(content, y + 6f, Icons.BACKPACK, "SAVED USER PRESETS");
		y = addButtonRow(content, y, "+ Save Current Settings as Preset", COLOR_MODIFIED, () -> {
			showModal(new WndTextInput(
					"Save User Preset",
					"Enter a name for your current customization setup:",
					"", 28, false, "Save", "Cancel") {
				@Override
				public void onSelect(boolean positive, String text) {
					if (!positive) return;
					if (DifficultyPreset.saveUserPreset(text)) {
						rebuildContent();
					} else {
						showModal(new WndTitledMessage(
								Icons.get(Icons.WARNING),
								"Invalid Name",
								"Please enter a non-empty preset name."));
					}
				}
			});
		});

		List<DifficultyPreset.UserPreset> saved = DifficultyPreset.listUserPresets();
		if (saved.isEmpty()) {
			y = addInfoBanner(content, y + 2f,
					"No custom presets saved yet. Configure your settings and tap Save above!",
					0xAAAAAA);
		} else {
			for (final DifficultyPreset.UserPreset up : saved) {
				y = addUserPresetRow(content, y, px, cw, up);
			}
		}

		return y + 6f;
	}

	private float addUserPresetRow(Component parent, float y, float px, float cw,
			final DifficultyPreset.UserPreset up) {
		float loadW = isCompact() ? 36f : 42f;
		float delW = isCompact() ? 22f : 26f;
		float textMaxW = Math.max(40f, cw - loadW - delW - 14f);

		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(up.name, 7);
		nameTxt.hardlight(TITLE_COLOR);
		nameTxt.maxWidth((int) textMaxW);

		RenderedTextBlock countTxt = PixelScene.renderTextBlock(up.modifiedCount + " tweaks", 6);
		countTxt.hardlight(0xAAAAAA);

		float rowH = Math.max(24f, nameTxt.height() + countTxt.height() + 8f);
		ColorBlock bg = new ColorBlock(cw, rowH, 0x55000000);
		bg.x = px;
		bg.y = y;
		parent.add(bg);

		nameTxt.setPos(px + 4f, y + 3f);
		PixelScene.align(nameTxt);
		parent.add(nameTxt);

		countTxt.setPos(px + 4f, nameTxt.bottom() + 1f);
		PixelScene.align(countTxt);
		parent.add(countTxt);

		float btnH = Math.min(rowH - 4f, 18f);
		RedButton btnDel = new RedButton("X", 7) {
			@Override
			protected void onClick() {
				super.onClick();
				showModal(new WndOptions(
						Icons.get(Icons.WARNING),
						"Delete Preset?",
						"Delete saved preset \"" + up.name + "\"?",
						"Delete",
						"Cancel") {
					@Override
					protected void onSelect(int index) {
						if (index == 0) {
							DifficultyPreset.deleteUserPreset(up.name);
							rebuildContent();
						}
					}
				});
			}
		};
		btnDel.textColor(0xFF6666);
		btnDel.setRect(px + cw - delW - 2f, y + (rowH - btnH) / 2f, delW, btnH);
		parent.add(btnDel);

		RedButton btnLoad = new RedButton("Load", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				String err = DifficultyPreset.loadUserPreset(up.name);
				if (err != null) {
					showModal(new WndTitledMessage(Icons.get(Icons.WARNING), "Load Failed", err));
				} else {
					notifyChanged();
					rebuildContent();
				}
			}
		};
		btnLoad.textColor(0x88FF88);
		btnLoad.setRect(btnDel.left() - loadW - 2f, y + (rowH - btnH) / 2f, loadW, btnH);
		parent.add(btnLoad);

		return y + rowH + 4f;
	}
}
