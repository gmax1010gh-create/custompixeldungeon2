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
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;

import java.util.Locale;

/**
 * Curated Randomizer preset picker + Share Code (RND1:...) import/export modal.
 */
public class WndRandomizerPresets extends WndCustomizationBase {

	private static class PresetInfo {
		final String id;
		final String label;
		final String desc;
		final int accentColor;

		PresetInfo(String id, String label, String desc, int accentColor) {
			this.id = id;
			this.label = label;
			this.desc = desc;
			this.accentColor = accentColor;
		}
	}

	private static final PresetInfo[] PRESETS = new PresetInfo[] {
			new PresetInfo("VANILLA", "Vanilla",
					"No randomizers active. Pure Shattered PD baseline.", 0xFF8899AA),
			new PresetInfo("GENTLE", "Gentle Shuffle",
					"Light cosmetic, gear, and audio shuffles for a fresh run.", 0xFF55DD88),
			new PresetInfo("BALANCED", "Balanced Chaos",
					"Well-rounded hero, dungeon, item, and event variety.", 0xFF66CCFF),
			new PresetInfo("ROGUE_PURE", "Pure Roguelike",
					"True mystery consumables, loot pools, and unguided discovery.", 0xFFBB77FF),
			new PresetInfo("BOSS_RUSH", "Boss & Champion Chaos",
					"Shuffled bosses, rare champion variants, and intense floors.", 0xFFFF8844),
			new PresetInfo("GLASS_ANARCHY", "Glass Cannon Anarchy",
					"Wild hero stats, traps, surprises, and economy twists.", 0xFFFF55AA),
			new PresetInfo("DAILY_CHAOS", "Daily Seeded Chaos",
					"Deterministic chaos with today's locked run seed.", 0xFFFFCC44),
			new PresetInfo("MAXIMUM", "Maximum Chaos",
					"Every randomizer unleashed at peak intensity!", 0xFFFF4444)
	};

	private final CustomRunConfig config;
	private final Callback onApplied;

	public WndRandomizerPresets(CustomRunConfig config, Callback onApplied) {
		super("PRESETS & SHARE", Icons.SHUFFLE);
		this.config = config;
		this.onApplied = onApplied;

		addTab("Presets", this::buildPresetsTab);
		addTab("Share Code", this::buildShareTab);

		initUI();
	}

	@Override
	protected boolean requiresCustomMode() {
		return false;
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
	protected int getPreferredMaxWidth() {
		return 320;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 260;
	}

	@Override
	protected int getModifiedCount() {
		if (config == null || config.randomization == null) return 0;
		return config.randomization.getActiveCount();
	}

	@Override
	protected void onResetDefaults() {
		applyPresetById("VANILLA", "Vanilla");
	}

	private float buildPresetsTab(Component content, float width) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		if (config != null && config.randomization != null) {
			CustomRunConfig.RandomizationModifiers r = config.randomization;
			String banner = "Current: " + r.getChaosPercentage() + "% \u2022 " + r.getChaosTierName()
					+ " (" + r.getActiveCount() + "/" + r.getTotalOptionCount() + " active)";
			y = addInfoBanner(content, y, banner, r.getChaosTierColor());
		}

		y = addSectionHeader(content, y + 1f, Icons.TALENT, "CURATED PRESETS");

		for (final PresetInfo info : PRESETS) {
			y = addPresetCard(content, y, px, cw, info);
		}

		return y + 4f;
	}

	private float addPresetCard(Component content, float y, float px, float cw, final PresetInfo info) {
		CustomRunConfig preview = CustomRunConfig.createRandomizerPreset(info.id);
		int chaosPct = (preview != null && preview.randomization != null)
				? Math.max(0, Math.min(100, preview.randomization.getChaosPercentage()))
				: 0;
		float mult = preview != null ? CustomRunScoring.getRandomizationMultiplier(preview) : 1.0f;

		String titleStr = info.label;
		String badgeStr = String.format(Locale.ROOT, "%d%% \u2022 %.2fx", chaosPct, mult);

		RenderedTextBlock titleTxt = PixelScene.renderTextBlock(titleStr, isCompact() ? 7 : 8);
		titleTxt.hardlight(info.accentColor);

		RenderedTextBlock badgeTxt = PixelScene.renderTextBlock(badgeStr, 6);
		badgeTxt.hardlight(0xFFFFCC44);

		float rightReserve = badgeTxt.width() + 8f;
		float titleMaxW = Math.max(40f, cw - 12f - rightReserve);
		if (titleTxt.width() > titleMaxW) {
			titleTxt.maxWidth((int) titleMaxW);
		}

		RenderedTextBlock descTxt = PixelScene.renderTextBlock(info.desc, 6);
		descTxt.hardlight(0xCCCCCC);
		descTxt.maxWidth((int) Math.max(50f, cw - 12f));

		float innerTop = 4f;
		float titleRowH = Math.max(titleTxt.height(), badgeTxt.height());
		float cardH = innerTop + titleRowH + 2f + descTxt.height() + 5f;

		// Clickable StyledButton base card
		StyledButton btn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "", 6) {
			@Override
			protected void onClick() {
				super.onClick();
				applyPresetById(info.id, info.label);
			}
		};
		btn.setRect(px, y, cw, cardH);
		content.add(btn);

		ColorBlock accent = new ColorBlock(3f, cardH - 2f, info.accentColor);
		accent.x = px + 1f;
		accent.y = y + 1f;
		content.add(accent);

		titleTxt.setPos(px + 7f, y + innerTop);
		PixelScene.align(titleTxt);
		content.add(titleTxt);

		badgeTxt.setPos(px + cw - badgeTxt.width() - 5f, y + innerTop + (titleRowH - badgeTxt.height()) / 2f);
		PixelScene.align(badgeTxt);
		content.add(badgeTxt);

		descTxt.setPos(px + 7f, y + innerTop + titleRowH + 2f);
		PixelScene.align(descTxt);
		content.add(descTxt);

		return y + cardH + 3f;
	}

	private float buildShareTab(Component content, float width) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		y = addSectionHeader(content, y, Icons.COPY, "RANDOMIZER SHARE CODE");
		y = addInfoBanner(content, y,
				"Share your exact Randomizer setup with friends or import a code starting with RND1:.",
				0xFFCCCCCC);

		String currentCode = "";
		try {
			currentCode = config != null ? config.toShareCode() : "";
		} catch (Exception e) {
			currentCode = "";
		}

		// Preview box
		String previewStr = currentCode.isEmpty() ? "(unavailable)" : currentCode;
		RenderedTextBlock codeTxt = PixelScene.renderTextBlock(previewStr, 6);
		codeTxt.hardlight(0xFF99EEFF);
		codeTxt.maxWidth((int) Math.max(40f, cw - 10f));

		float boxH = Math.max(20f, codeTxt.height() + 8f);
		ColorBlock codeBg = new ColorBlock(cw, boxH, 0xCC1E1430);
		codeBg.x = px;
		codeBg.y = y;
		content.add(codeBg);

		ColorBlock codeAccent = new ColorBlock(2f, boxH, 0xFF44DDDD);
		codeAccent.x = px;
		codeAccent.y = y;
		content.add(codeAccent);

		codeTxt.setPos(px + 6f, y + (boxH - codeTxt.height()) / 2f);
		PixelScene.align(codeTxt);
		content.add(codeTxt);
		y += boxH + 6f;

		final String codeToCopy = currentCode;
		RedButton btnCopy = new RedButton("Copy Current Code", isCompact() ? 7 : 8) {
			@Override
			protected void onClick() {
				super.onClick();
				if (codeToCopy.isEmpty()) {
					showModal(new WndMessage("No share code available."));
					return;
				}
				try {
					if (Gdx.app != null && Gdx.app.getClipboard() != null) {
						Gdx.app.getClipboard().setContents(codeToCopy);
					}
					showModal(new WndMessage("Randomizer share code copied to clipboard!"));
				} catch (Exception e) {
					showModal(new WndMessage("Failed to access clipboard."));
				}
			}
		};
		com.watabou.noosa.Image copyIc = Icons.get(Icons.COPY);
		if (isCompact() && copyIc.height() > 10f) {
			copyIc.scale.set(10f / copyIc.height());
		}
		btnCopy.icon(copyIc);
		btnCopy.setRect(px, y, cw, isCompact() ? 18f : 20f);
		content.add(btnCopy);
		y += isCompact() ? 22f : 24f;

		RedButton btnImport = new RedButton(
				isCompact() ? "Import Share Code" : "Import Share Code (RND1:...)", isCompact() ? 6 : 8) {
			@Override
			protected void onClick() {
				super.onClick();
				String clipboardHint = "";
				try {
					if (Gdx.app != null && Gdx.app.getClipboard() != null) {
						String clip = Gdx.app.getClipboard().getContents();
						if (clip != null && clip.trim().startsWith("RND1:")) {
							clipboardHint = clip.trim();
						}
					}
				} catch (Exception ignored) {
				}

				showModal(new WndTextInput(
						"Import Randomizer Code",
						"Paste a share code (RND1:...) to apply its settings.",
						clipboardHint,
						120,
						false,
						"Import",
						"Cancel") {
					@Override
					public void onSelect(boolean positive, String text) {
						if (!positive || text == null || text.trim().isEmpty()) return;
						CustomRunConfig imported = CustomRunConfig.fromShareCode(text.trim());
						if (imported == null || imported.randomization == null) {
							showModal(new WndMessage(
									"Invalid share code.\nMake sure it begins with RND1: and wasn't truncated."));
							return;
						}
						copyIntoCurrentConfig(imported);
						notifyApplied();
						hide();
						showModal(new WndMessage(
								"Imported! Chaos " + config.randomization.getChaosPercentage() + "% \u2022 "
										+ config.randomization.getChaosTierName()));
					}
				});
			}
		};
		com.watabou.noosa.Image pasteIc = Icons.get(Icons.PASTE);
		if (isCompact() && pasteIc.height() > 10f) {
			pasteIc.scale.set(10f / pasteIc.height());
		}
		btnImport.icon(pasteIc);
		btnImport.setRect(px, y, cw, isCompact() ? 18f : 20f);
		content.add(btnImport);
		y += isCompact() ? 22f : 24f;

		return y + 4f;
	}

	private void applyPresetById(String id, String label) {
		CustomRunConfig preset = CustomRunConfig.createRandomizerPreset(id);
		if (preset == null || preset.randomization == null) return;
		copyIntoCurrentConfig(preset);
		notifyApplied();
		hide();
	}

	private void copyIntoCurrentConfig(CustomRunConfig source) {
		if (config == null || source == null) return;
		String json = source.toJson();
		CustomRunConfig parsed = CustomRunConfig.fromJson(json);
		if (parsed != null && parsed.randomization != null) {
			config.randomization = parsed.randomization;
			config.configSeed = parsed.configSeed;
			config.isRandomizerRun = true;
		}
	}

	private void notifyApplied() {
		updateModifiedBadge();
		if (onApplied != null) {
			onApplied.call();
		}
	}
}
