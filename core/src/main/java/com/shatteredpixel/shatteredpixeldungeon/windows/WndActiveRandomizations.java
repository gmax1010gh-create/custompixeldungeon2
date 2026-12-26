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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunConfig;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunScoring;
import com.shatteredpixel.shatteredpixeldungeon.customruns.CustomRunStatistics;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.List;
import java.util.Locale;

/**
 * In-run read-only viewer displaying the active Randomizer configuration:
 * Chaos %, Tier, Score Multiplier, live run score, Run Seed with Copy button,
 * and a scrollable list of all active randomization modifiers.
 */
public class WndActiveRandomizations extends WndCustomizationBase {

	private final CustomRunConfig config;
	private final long seed;

	public WndActiveRandomizations() {
		this(Dungeon.customRunConfig, Dungeon.seed);
	}

	public WndActiveRandomizations(CustomRunConfig config, long seed) {
		super("RANDOMIZATIONS", Icons.SHUFFLE);
		this.config = config;
		this.seed = seed;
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
		return 280;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 240;
	}

	@Override
	protected int getModifiedCount() {
		if (config == null || config.randomization == null) return 0;
		return config.randomization.getActiveCount();
	}

	@Override
	protected float buildSingleContent(Component content, float width) {
		float px = padX();
		float cw = contentWidth();
		float y = 4f;

		if (config == null || config.randomization == null) {
			return addInfoBanner(content, y, "No active randomization configuration for this run.", COLOR_MUTED);
		}

		CustomRunConfig.RandomizationModifiers rand = config.randomization;
		int chaosPct = Math.max(0, Math.min(100, rand.getChaosPercentage()));
		String tierName = rand.getChaosTierName();
		int tierColor = rand.getChaosTierColor();
		float multiplier = CustomRunScoring.getRandomizationMultiplier(config);
		int activeCount = rand.getActiveCount();
		int totalCount = rand.getTotalOptionCount();

		// === CHAOS SUMMARY CARD ===
		float gap = isCompact() ? 4f : 6f;
		float barH = 4f;
		float barW = cw - 12f;

		RenderedTextBlock chaosTitle = PixelScene.renderTextBlock(
				"CHAOS " + chaosPct + "% \u2022 " + tierName, isCompact() ? 6 : 8);
		chaosTitle.hardlight(tierColor);
		chaosTitle.maxWidth((int) Math.max(40f, cw - 12f));

		RenderedTextBlock multText = PixelScene.renderTextBlock(
				String.format(Locale.ROOT, isCompact() ? "%.2fx" : "%.2fx SCORE", multiplier), 6);
		multText.hardlight(0xFFFFCC44);

		RenderedTextBlock countText = PixelScene.renderTextBlock(
				activeCount + "/" + totalCount + (isCompact() ? "" : " active"), 6);
		countText.hardlight(COLOR_MUTED);

		float metaH = Math.max(multText.height(), countText.height());
		float cardPadY = isCompact() ? 3f : 4f;
		float cardH = cardPadY + chaosTitle.height() + 3f + barH + 3f + metaH + cardPadY;

		ColorBlock cardBg = new ColorBlock(cw, cardH, 0xCC1E1430);
		cardBg.x = px;
		cardBg.y = y;
		content.add(cardBg);

		ColorBlock accent = new ColorBlock(3f, cardH, tierColor);
		accent.x = px;
		accent.y = y;
		content.add(accent);

		chaosTitle.setPos(px + 7f, y + cardPadY);
		PixelScene.align(chaosTitle);
		content.add(chaosTitle);

		// Chaos progress bar
		float barX = px + 7f;
		float barY = chaosTitle.bottom() + 3f;

		ColorBlock barBg = new ColorBlock(barW, barH, 0xFF2D2242);
		barBg.x = barX;
		barBg.y = barY;
		content.add(barBg);

		float fillW = Math.max(1f, barW * (chaosPct / 100f));
		ColorBlock barFill = new ColorBlock(fillW, barH, tierColor);
		barFill.x = barX;
		barFill.y = barY;
		content.add(barFill);

		// Multiplier + active count row
		float metaY = barY + barH + 3f;
		multText.setPos(px + 7f, metaY);
		PixelScene.align(multText);
		content.add(multText);

		countText.setPos(px + cw - countText.width() - 5f, metaY);
		PixelScene.align(countText);
		content.add(countText);

		y += cardH + gap;

		// === LIVE SCORE ROW (when in an active run with stats) ===
		CustomRunStatistics stats = Dungeon.customRunStats;
		if (stats != null && Dungeon.isRandomizerRun()) {
			int curScore = CustomRunScoring.getCurrentScore(config, stats);
			float scoreH = isCompact() ? 14f : 16f;
			ColorBlock scoreBg = new ColorBlock(cw, scoreH, 0x66181028);
			scoreBg.x = px;
			scoreBg.y = y;
			content.add(scoreBg);

			RenderedTextBlock sLabel = PixelScene.renderTextBlock("Current Score", 6);
			sLabel.hardlight(COLOR_MUTED);
			sLabel.setPos(px + 6f, y + (scoreH - sLabel.height()) / 2f);
			PixelScene.align(sLabel);
			content.add(sLabel);

			RenderedTextBlock sVal = PixelScene.renderTextBlock(String.valueOf(curScore), isCompact() ? 6 : 7);
			sVal.hardlight(0xFFFFCC44);
			sVal.setPos(px + cw - sVal.width() - 6f, y + (scoreH - sVal.height()) / 2f);
			PixelScene.align(sVal);
			content.add(sVal);

			y += scoreH + (isCompact() ? 3f : 4f);
		}

		// === RUN SEED + COPY BUTTON ===
		String seedCode = formatSeedCode(seed);
		y = addSectionHeader(content, y, Icons.SEED, "RUN SEED");

		float copyBtnW = isCompact() ? 34f : 50f;
		float seedBoxW = Math.max(40f, cw - copyBtnW - 3f);

		RenderedTextBlock seedText = PixelScene.renderTextBlock(seedCode, isCompact() ? 6 : 8);
		seedText.hardlight(0xFF99EEFF);
		seedText.maxWidth((int) Math.max(30f, seedBoxW - 6f));

		float seedBoxH = Math.max(isCompact() ? 16f : 18f, seedText.height() + 6f);

		ColorBlock seedBg = new ColorBlock(seedBoxW, seedBoxH, 0x88241838);
		seedBg.x = px;
		seedBg.y = y;
		content.add(seedBg);

		seedText.setPos(px + 4f, y + (seedBoxH - seedText.height()) / 2f);
		PixelScene.align(seedText);
		content.add(seedText);

		RedButton btnCopySeed = new RedButton("Copy", isCompact() ? 6 : 7) {
			@Override
			protected void onClick() {
				super.onClick();
				try {
					if (Gdx.app != null && Gdx.app.getClipboard() != null) {
						Gdx.app.getClipboard().setContents(seedCode);
					}
					showModal(new WndMessage("Seed copied: " + seedCode));
				} catch (Exception e) {
					showModal(new WndMessage("Could not copy seed to clipboard."));
				}
			}
		};
		btnCopySeed.setRect(px + cw - copyBtnW, y, copyBtnW, seedBoxH);
		content.add(btnCopySeed);
		y += seedBoxH + gap;

		// === SHARE CODE COPY ===
		float copyCodeH = isCompact() ? 15f : 16f;
		RedButton btnCopyCode = new RedButton(
				isCompact() ? "Copy Share Code" : "Copy Config Share Code", isCompact() ? 6 : 7) {
			@Override
			protected void onClick() {
				super.onClick();
				try {
					String code = config.toShareCode();
					if (Gdx.app != null && Gdx.app.getClipboard() != null) {
						Gdx.app.getClipboard().setContents(code);
					}
					showModal(new WndMessage("Share code copied!\n" + code));
				} catch (Exception e) {
					showModal(new WndMessage("Could not copy share code."));
				}
			}
		};
		com.watabou.noosa.Image copyIc = Icons.get(Icons.COPY);
		if (isCompact() && copyIc.height() > 10f) {
			copyIc.scale.set(10f / copyIc.height());
		}
		btnCopyCode.icon(copyIc);
		btnCopyCode.setRect(px, y, cw, copyCodeH);
		content.add(btnCopyCode);
		y += copyCodeH + gap;

		// === ACTIVE RANDOMIZATIONS LIST ===
		y = addSectionHeader(content, y, Icons.SHUFFLE,
				(isCompact() ? "ACTIVE MODS (" : "ACTIVE MODIFIERS (") + activeCount + ")");

		List<String> descriptions = rand.getActiveDescriptions();
		if (descriptions == null || descriptions.isEmpty()) {
			y = addInfoBanner(content, y, "Vanilla settings — no randomizers active.", COLOR_MUTED);
		} else {
			for (String desc : descriptions) {
				if (desc == null || desc.trim().isEmpty()) continue;

				if (Dungeon.isRandomizerRun() && Dungeon.depth > 0) {
					if (desc.startsWith("Random Level Sizes") && rand.randomLevelSize) {
						float rolledSize = com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer
								.getRandomizedLevelSize(rand, seed, Dungeon.depth);
						desc = String.format(Locale.ROOT, "Random Level Sizes (Floor %d: %.1fx)", Dungeon.depth, rolledSize);
					} else if (desc.startsWith("Random Hunger Rate") && rand.randomHunger) {
						float rolledHunger = com.shatteredpixel.shatteredpixeldungeon.customruns.randomization.MechanicalRandomizer
								.getRandomizedHungerRate(rand, seed, Dungeon.depth);
						desc = String.format(Locale.ROOT, "Random Hunger Rate (Floor %d: %.1fx)", Dungeon.depth, rolledHunger);
					}
				}

				RenderedTextBlock itemTxt = PixelScene.renderTextBlock(desc, isCompact() ? 6 : 7);
				itemTxt.hardlight(0xFFEAE4F5);
				itemTxt.maxWidth((int) Math.max(40f, cw - 12f));

				float rowH = Math.max(isCompact() ? 12f : 13f, itemTxt.height() + (isCompact() ? 4f : 5f));
				ColorBlock rowBg = new ColorBlock(cw, rowH, 0x66201830);
				rowBg.x = px;
				rowBg.y = y;
				content.add(rowBg);

				ColorBlock bullet = new ColorBlock(2f, rowH, 0xFFBB77FF);
				bullet.x = px;
				bullet.y = y;
				content.add(bullet);

				itemTxt.setPos(px + 6f, y + (rowH - itemTxt.height()) / 2f);
				PixelScene.align(itemTxt);
				content.add(itemTxt);

				y += rowH + 2f;
			}
		}

		return y + 4f;
	}

	private static String formatSeedCode(long s) {
		try {
			if (s >= 0 && s < DungeonSeed.TOTAL_SEEDS) {
				return DungeonSeed.convertToCode(s);
			}
		} catch (Exception ignored) {
		}
		return Long.toString(s);
	}
}
