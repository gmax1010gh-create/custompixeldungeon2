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

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Professional mod manager window with marketplace browsing and installed mods
 * management.
 * Features two tabs: MARKETPLACE and MY MODS
 */
public class WndModMarketplace extends WndTabbed {

	// Dynamic window sizing
	private int windowWidth;
	private int windowHeight;

	// Marketplace tab UI
	private Component marketplaceContent;
	private ScrollPane marketplaceScrollPane;
	private MarketplaceClient.SearchParams searchParams;
	private List<ModMetadata> currentSearchResults;
	private int currentTotalPages = 1;
	private Map<String, String> activeDownloads; // modId -> downloadId

	// My Mods tab UI
	private Component installedModsContent;
	private ScrollPane installedModsScrollPane;
	private List<Mod> installedMods;

	// Tab references
	private TabMode currentTab = TabMode.MARKETPLACE;

	private enum TabMode {
		MARKETPLACE, MY_MODS
	}

	// Marketplace category filter
	private String currentCategory = "";

	public WndModMarketplace() {
		super();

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
		windowWidth = Math.min(280, (int) (availW * 0.95f)); // Max 280 for tablets
		windowHeight = (int) (availH * 0.88f);

		resize(windowWidth, windowHeight);

		searchParams = new MarketplaceClient.SearchParams();
		searchParams.page = 1;
		searchParams.limit = 10;
		currentSearchResults = new ArrayList<>();
		activeDownloads = new HashMap<>();
		installedMods = new ArrayList<>();

		float pos = 0;

		// === TITLE ===
		RenderedTextBlock title = PixelScene.renderTextBlock("MOD MANAGER", 10);
		title.hardlight(TITLE_COLOR);
		title.setPos((windowWidth - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + 4;

		// === TABS ===
		add(new ModTab("MARKETPLACE", TabMode.MARKETPLACE));
		add(new ModTab("MY MODS", TabMode.MY_MODS));
		layoutTabs();

		// === TAB CONTENT AREA ===
		float contentY = pos;
		float contentHeight = windowHeight - contentY - tabHeight();

		// Marketplace content
		marketplaceContent = new Component();
		buildMarketplaceContent();
		marketplaceScrollPane = new ScrollPane(marketplaceContent);
		add(marketplaceScrollPane);
		marketplaceScrollPane.setRect(0, contentY, windowWidth, contentHeight);

		// Installed mods content
		installedModsContent = new Component();
		buildInstalledModsContent();
		installedModsScrollPane = new ScrollPane(installedModsContent);
		add(installedModsScrollPane);
		installedModsScrollPane.setRect(0, contentY, windowWidth, contentHeight);

		// Start with marketplace tab selected
		select(0);
	}

	// Custom tab implementation
	private class ModTab extends LabeledTab {
		private TabMode mode;

		public ModTab(String label, TabMode mode) {
			super(label);
			this.mode = mode;
		}

		@Override
		protected void select(boolean value) {
			super.select(value);
			if (value) {
				currentTab = mode;
				updateTabVisibility();
			}
		}
	}

	private void updateTabVisibility() {
		marketplaceScrollPane.visible = (currentTab == TabMode.MARKETPLACE);
		marketplaceScrollPane.active = (currentTab == TabMode.MARKETPLACE);

		installedModsScrollPane.visible = (currentTab == TabMode.MY_MODS);
		installedModsScrollPane.active = (currentTab == TabMode.MY_MODS);
	}

	// ==================== MARKETPLACE TAB ====================

	private void buildMarketplaceContent() {
		marketplaceContent.clear();

		float pos = 4;

		// Search bar
		RenderedTextBlock searchLabel = PixelScene.renderTextBlock("Search mods...", 7);
		searchLabel.hardlight(0xAAAAAA);
		searchLabel.setPos(4, pos);
		marketplaceContent.add(searchLabel);
		pos = searchLabel.bottom() + 4;

		// Category filter
		int categoryBtnHeight = AccessibilityConstants.getButtonHeight();
		RedButton categoryBtn = new RedButton(getCategoryLabel()) {
			@Override
			protected void onClick() {
				cycleCategory();
			}
		};
		categoryBtn.setRect(4, pos, windowWidth - 8, categoryBtnHeight);
		marketplaceContent.add(categoryBtn);
		pos = categoryBtn.bottom() + 4;

		// Separator
		ColorBlock separator = new ColorBlock(windowWidth - 8, 1, 0x444444);
		separator.x = 4;
		separator.y = pos;
		marketplaceContent.add(separator);
		pos += 3;

		// Mod cards
		if (currentSearchResults.isEmpty()) {
			// For beta: Use sample mods if marketplace results are empty
			if (MarketplaceClient.getInstance().isSampleMode()) {
				currentSearchResults.addAll(MarketplaceClient.getSampleMods());
				// Display sample mods
				for (ModMetadata mod : currentSearchResults) {
					pos = addModCard(mod, pos);
				}

				// Add note about demo mode
				RenderedTextBlock demoNote = PixelScene.renderTextBlock("* Sample mods for demo purposes", 6);
				demoNote.hardlight(0x888888);
				demoNote.setPos((windowWidth - demoNote.width()) / 2, pos + 8);
				marketplaceContent.add(demoNote);
				pos = demoNote.bottom() + 4;
			} else {
				// Loading state
				RenderedTextBlock loadingText = PixelScene.renderTextBlock("Loading marketplace...", 7);
				loadingText.hardlight(0x888888);
				loadingText.setPos((windowWidth - loadingText.width()) / 2, pos + 20);
				marketplaceContent.add(loadingText);
				pos = loadingText.bottom() + 40;

				// Trigger initial load
				loadMarketplaceMods();
			}
		} else {
			// Display mod cards
			for (ModMetadata mod : currentSearchResults) {
				pos = addModCard(mod, pos);
			}
		}

		// Load More button
		if (searchParams.page < currentTotalPages) {
			RedButton loadMoreBtn = new RedButton("LOAD MORE") {
				@Override
				protected void onClick() {
					searchParams.page++;
					loadMarketplaceMods();
				}
			};
			int loadMoreBtnHeight = AccessibilityConstants.getButtonHeight();
			loadMoreBtn.setRect(4, pos, windowWidth - 8, loadMoreBtnHeight);
			marketplaceContent.add(loadMoreBtn);
			pos = loadMoreBtn.bottom() + 4;
		}

		marketplaceContent.setSize(windowWidth, pos);
	}

	private String getCategoryLabel() {
		if (currentCategory.isEmpty()) {
			return "Filter: All Categories";
		} else {
			return "Filter: " + currentCategory;
		}
	}

	private void cycleCategory() {
		switch (currentCategory) {
			case "":
				currentCategory = "Combat";
				break;
			case "Combat":
				currentCategory = "Art";
				break;
			case "Art":
				currentCategory = "Utility";
				break;
			default:
				currentCategory = "";
				break;
		}

		searchParams.category = currentCategory;
		searchParams.page = 1;
		currentSearchResults.clear();
		buildMarketplaceContent();
		loadMarketplaceMods();
	}

	private void loadMarketplaceMods() {
		MarketplaceClient.getInstance().searchMods(searchParams, new MarketplaceClient.SearchCallback() {
			@Override
			public void onSuccess(List<ModMetadata> mods, int totalPages) {
				// Run on main thread
				Game.runOnRenderThread(() -> {
					if (searchParams.page == 1) {
						currentSearchResults.clear();
					}
					currentSearchResults.addAll(mods);
					currentTotalPages = totalPages;
					buildMarketplaceContent();
				});
			}

			@Override
			public void onError(MarketplaceClient.MarketplaceError error) {
				// Run on main thread
				Game.runOnRenderThread(() -> {
					showErrorMessage(error);
				});
			}
		});
	}

	private float addModCard(ModMetadata mod, float yPos) {
		// Platform-aware card height (mobile needs larger touch targets)
		final float CARD_HEIGHT = AccessibilityConstants.isTouchPlatform() ? 110 : 90;
		final float CARD_WIDTH = windowWidth - 8;

		// Card background
		ColorBlock cardBg = new ColorBlock(CARD_WIDTH, CARD_HEIGHT, 0x333333);
		cardBg.x = 4;
		cardBg.y = yPos;
		marketplaceContent.add(cardBg);

		float innerPos = yPos + 4;

		// Mod name (title)
		RenderedTextBlock nameText = PixelScene.renderTextBlock(mod.name, 8);
		nameText.hardlight(0xFFFFFF);
		nameText.maxWidth((int) (CARD_WIDTH - 8));
		nameText.setPos(8, innerPos);
		marketplaceContent.add(nameText);
		innerPos = nameText.bottom() + 2;

		// Author
		RenderedTextBlock authorText = PixelScene.renderTextBlock("by " + mod.author, 6);
		authorText.hardlight(0xAAAAAA);
		authorText.setPos(8, innerPos);
		marketplaceContent.add(authorText);
		innerPos = authorText.bottom() + 2;

		// Description (truncated)
		String shortDesc = mod.description;
		if (shortDesc.length() > 80) {
			shortDesc = shortDesc.substring(0, 77) + "...";
		}
		RenderedTextBlock descText = PixelScene.renderTextBlock(shortDesc, 6);
		descText.hardlight(0xCCCCCC);
		descText.maxWidth((int) (CARD_WIDTH - 16));
		descText.setPos(8, innerPos);
		marketplaceContent.add(descText);
		innerPos = descText.bottom() + 2;

		// Version
		RenderedTextBlock versionText = PixelScene.renderTextBlock("v" + mod.version, 6);
		versionText.hardlight(0x88FF88);
		versionText.setPos(8, innerPos);
		marketplaceContent.add(versionText);

		// Download button
		boolean isDownloading = activeDownloads.containsKey(mod.id);
		boolean isInstalled = ModRegistry.getInstance().isInstalled(mod.id);

		String buttonLabel;
		if (isDownloading) {
			buttonLabel = "DOWNLOADING...";
		} else if (isInstalled) {
			Mod installed = ModRegistry.getInstance().getModById(mod.id);
			if (installed != null && !installed.version.equals(mod.version)) {
				buttonLabel = "UPDATE";
			} else {
				buttonLabel = "INSTALLED";
			}
		} else {
			buttonLabel = "DOWNLOAD";
		}

		RedButton downloadBtn = new RedButton(buttonLabel) {
			@Override
			protected void onClick() {
				if (!isDownloading && !isInstalled) {
					downloadMod(mod);
				} else if (isInstalled && !ModRegistry.getInstance().getModById(mod.id).version.equals(mod.version)) {
					// Update available
					downloadMod(mod);
				}
			}
		};
		int downloadBtnHeight = AccessibilityConstants.getButtonHeight();
		// Position download button at bottom-right of card with proper spacing
		float btnBottomMargin = AccessibilityConstants.isTouchPlatform() ? 4 : 2;
		downloadBtn.setRect(CARD_WIDTH - 68, yPos + CARD_HEIGHT - downloadBtnHeight - btnBottomMargin, 64,
				downloadBtnHeight);
		downloadBtn.enable(!isDownloading && (!isInstalled ||
				(isInstalled && !ModRegistry.getInstance().getModById(mod.id).version.equals(mod.version))));
		marketplaceContent.add(downloadBtn);

		return yPos + CARD_HEIGHT + 4;
	}

	private void downloadMod(ModMetadata mod) {
		String downloadId = MarketplaceClient.getInstance().downloadMod(mod.id,
				new MarketplaceClient.DownloadCallback() {
					@Override
					public void onProgress(int bytesDownloaded, int totalBytes, float percentComplete) {
						// Could update progress bar here
					}

					@Override
					public void onSuccess(File modFile) {
						Game.runOnRenderThread(() -> {
							activeDownloads.remove(mod.id);
							try {
								ModRegistry.getInstance().installMod(modFile.getAbsolutePath());
								buildMarketplaceContent();
								buildInstalledModsContent();
								ShatteredPixelDungeon.scene().add(new WndMessage("Mod installed successfully!"));
							} catch (Exception e) {
								ShatteredPixelDungeon.scene().add(
										new WndMessage("Failed to install mod: " + e.getMessage()));
							}
						});
					}

					@Override
					public void onError(MarketplaceClient.MarketplaceError error) {
						Game.runOnRenderThread(() -> {
							activeDownloads.remove(mod.id);
							showErrorMessage(error);
							buildMarketplaceContent();
						});
					}
				});

		activeDownloads.put(mod.id, downloadId);
		buildMarketplaceContent();
	}

	// ==================== MY MODS TAB ====================

	private void buildInstalledModsContent() {
		installedModsContent.clear();

		// Load installed mods
		installedMods = ModRegistry.getInstance().getAllMods();

		float pos = 4;

		if (installedMods.isEmpty()) {
			// Empty state
			RenderedTextBlock emptyText = PixelScene.renderTextBlock(
					"No mods installed.\n\nBrowse marketplace\nto add mods.", 8);
			emptyText.hardlight(0x888888);
			emptyText.setPos((windowWidth - emptyText.width()) / 2, pos + 20);
			installedModsContent.add(emptyText);
			pos = emptyText.bottom() + 40;
		} else {
			// Mod list
			for (Mod mod : installedMods) {
				pos = addInstalledModEntry(mod, pos);
			}
		}

		// Upload new mod button
		RedButton uploadBtn = new RedButton("UPLOAD NEW MOD") {
			@Override
			protected void onClick() {
				// TODO: Implement file picker and upload
				ShatteredPixelDungeon.scene().add(
						new WndMessage("Upload functionality coming soon!"));
			}
		};
		int uploadBtnHeight = AccessibilityConstants.getButtonHeight();
		uploadBtn.setRect(4, pos, windowWidth - 8, uploadBtnHeight);
		installedModsContent.add(uploadBtn);
		pos = uploadBtn.bottom() + 4;

		installedModsContent.setSize(windowWidth, pos);
	}

	private float addInstalledModEntry(Mod mod, float yPos) {
		// Platform-aware entry height (mobile needs larger for touch targets)
		final float ENTRY_HEIGHT = AccessibilityConstants.isTouchPlatform() ? 80 : 64;
		final float ENTRY_WIDTH = windowWidth - 8;

		// Entry background
		ColorBlock entryBg = new ColorBlock(ENTRY_WIDTH, ENTRY_HEIGHT, 0x2A2A2A);
		entryBg.x = 4;
		entryBg.y = yPos;
		installedModsContent.add(entryBg);

		float innerPos = yPos + 4;

		// Mod name (bold)
		RenderedTextBlock nameText = PixelScene.renderTextBlock(mod.name, 8);
		nameText.hardlight(0xFFFFFF);
		nameText.maxWidth((int) (ENTRY_WIDTH - 80));
		nameText.setPos(8, innerPos);
		installedModsContent.add(nameText);
		innerPos = nameText.bottom() + 2;

		// Author + Version
		RenderedTextBlock infoText = PixelScene.renderTextBlock(
				"by " + mod.author + " - v" + mod.version, 6);
		infoText.hardlight(0xAAAAAA);
		infoText.setPos(8, innerPos);
		installedModsContent.add(infoText);
		innerPos = infoText.bottom() + 4;

		// Enable/Disable checkbox
		CheckBox enableCheckbox = new CheckBox("Enabled") {
			@Override
			protected void onClick() {
				super.onClick();
				try {
					if (checked()) {
						ModRegistry.getInstance().enableMod(mod.id);
						ShatteredPixelDungeon.scene().add(
								new WndMessage(mod.name + " enabled. Restart required."));
					} else {
						ModRegistry.getInstance().disableMod(mod.id);
						ShatteredPixelDungeon.scene().add(
								new WndMessage(mod.name + " disabled. Restart required."));
					}
					buildInstalledModsContent();
				} catch (Exception e) {
					ShatteredPixelDungeon.scene().add(
							new WndMessage("Error: " + e.getMessage()));
				}
			}
		};
		enableCheckbox.checked(mod.enabled);
		int checkboxHeight = AccessibilityConstants.getCheckBoxHeight();
		enableCheckbox.setRect(8, innerPos, 80, checkboxHeight); // Larger touch target
		installedModsContent.add(enableCheckbox);

		// Details button
		RedButton detailsBtn = new RedButton("i") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndModDetails(mod, ModRegistry.getInstance()));
			}
		};
		int iconSize = AccessibilityConstants.getInfoIconSize();
		float iconSpacing = AccessibilityConstants.isTouchPlatform() ? 4 : 2;
		detailsBtn.setRect(ENTRY_WIDTH - (iconSize * 3 + iconSpacing * 2), yPos + 4, iconSize, iconSize);
		installedModsContent.add(detailsBtn);

		// Uninstall button
		RedButton uninstallBtn = new RedButton("X") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndOptions(
						"Uninstall Mod",
						"Are you sure you want to uninstall " + mod.name + "?",
						"Yes",
						"No") {
					@Override
					protected void onSelect(int index) {
						if (index == 0) {
							try {
								ModRegistry.getInstance().uninstallMod(mod.id);
								buildInstalledModsContent();
								buildMarketplaceContent();
								ShatteredPixelDungeon.scene().add(
										new WndMessage("Mod uninstalled successfully."));
							} catch (Exception e) {
								ShatteredPixelDungeon.scene().add(
										new WndMessage("Failed to uninstall: " + e.getMessage()));
							}
						}
					}
				});
			}
		};
		uninstallBtn.setRect(ENTRY_WIDTH - (iconSize * 2 + iconSpacing), yPos + 4, iconSize, iconSize);
		installedModsContent.add(uninstallBtn);

		// Upload to marketplace button (if not already uploaded)
		RedButton uploadBtn = new RedButton("UP") {
			@Override
			protected void onClick() {
				// TODO: Implement upload to marketplace
				ShatteredPixelDungeon.scene().add(
						new WndMessage("Upload to marketplace coming soon!"));
			}
		};
		uploadBtn.setRect(ENTRY_WIDTH - iconSize, yPos + 4, iconSize, iconSize);
		installedModsContent.add(uploadBtn);

		return yPos + ENTRY_HEIGHT + 4;
	}

	// ==================== ERROR HANDLING ====================

	private void showErrorMessage(MarketplaceClient.MarketplaceError error) {
		String message;
		switch (error.type) {
			case NETWORK_ERROR:
				message = "Connection failed. Check internet.";
				break;
			case SERVER_ERROR:
				message = "Server error. Try again later.";
				break;
			case NOT_FOUND:
				message = "Mod not found.";
				break;
			case VALIDATION_ERROR:
				message = "Mod corrupted or invalid format.";
				break;
			case CONFLICT:
				message = "Mod conflicts detected.";
				break;
			case RATE_LIMITED:
				message = "Too many requests. Wait a moment.";
				break;
			default:
				message = "Unknown error: " + error.message;
				break;
		}

		ShatteredPixelDungeon.scene().add(new WndMessage(message));
	}

	@Override
	protected int tabHeight() {
		// Platform-aware tab height
		return AccessibilityConstants.getButtonHeight() + 7;
	}
}
