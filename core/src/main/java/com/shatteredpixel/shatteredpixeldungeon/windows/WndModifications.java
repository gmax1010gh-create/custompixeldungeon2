package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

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
public class WndModifications extends WndTabbed {

	private static final int WIDTH = 240;
	private static final int HEIGHT = 400;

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

	public WndModifications() {
		super();

		resize(WIDTH, HEIGHT);

		searchParams = new MarketplaceClient.SearchParams();
		searchParams.page = 1;
		searchParams.limit = 10;
		currentSearchResults = new ArrayList<>();
		activeDownloads = new HashMap<>();
		installedMods = new ArrayList<>();

		float pos = 0;

		// === TITLE ===
		RenderedTextBlock title = PixelScene.renderTextBlock("MOD MARKETPLACE", 10);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2, pos);
		PixelScene.align(title);
		add(title);
		pos = title.bottom() + 4;

		// === TABS ===
		add(new ModTab("MARKETPLACE", TabMode.MARKETPLACE));
		add(new ModTab("MY MODS", TabMode.MY_MODS));
		layoutTabs();

		// === TAB CONTENT AREA ===
		float contentY = pos;
		float contentHeight = HEIGHT - contentY - tabHeight();

		// Marketplace content
		marketplaceContent = new Component();
		buildMarketplaceContent();
		marketplaceScrollPane = new ScrollPane(marketplaceContent);
		add(marketplaceScrollPane);
		marketplaceScrollPane.setRect(0, contentY, WIDTH, contentHeight);

		// Installed mods content
		installedModsContent = new Component();
		buildInstalledModsContent();
		installedModsScrollPane = new ScrollPane(installedModsContent);
		add(installedModsScrollPane);
		installedModsScrollPane.setRect(0, contentY, WIDTH, contentHeight);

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
		RedButton categoryBtn = new RedButton(getCategoryLabel()) {
			@Override
			protected void onClick() {
				cycleCategory();
			}
		};
		categoryBtn.setRect(4, pos, WIDTH - 8, AccessibilityConstants.getButtonHeight());
		marketplaceContent.add(categoryBtn);
		pos = categoryBtn.bottom() + 4;

		// Separator
		ColorBlock separator = new ColorBlock(WIDTH - 8, 1, 0x444444);
		separator.x = 4;
		separator.y = pos;
		marketplaceContent.add(separator);
		pos += 3;

		// Mod cards
		if (currentSearchResults.isEmpty()) {
			// Loading state or no results
			RenderedTextBlock msgText = PixelScene
					.renderTextBlock(searchParams.page == 1 ? "Loading marketplace..." : "No mods found.", 7);
			msgText.hardlight(0x888888);
			msgText.setPos((WIDTH - msgText.width()) / 2, pos + 20);
			marketplaceContent.add(msgText);
			pos = msgText.bottom() + 40;

			// Trigger initial load
			if (searchParams.page == 1) {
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
			loadMoreBtn.setRect(4, pos, WIDTH - 8, AccessibilityConstants.getButtonHeight());
			marketplaceContent.add(loadMoreBtn);
			pos = loadMoreBtn.bottom() + 4;
		}

		marketplaceContent.setSize(WIDTH, pos);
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
		final float CARD_HEIGHT = 90;
		final float CARD_WIDTH = WIDTH - 8;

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
		downloadBtn.setRect(CARD_WIDTH - 68, yPos + CARD_HEIGHT - 20, 64, AccessibilityConstants.getButtonHeight());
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

		// Upload new mod button
		RedButton uploadBtn = new RedButton("UPLOAD NEW MOD") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndFilePicker("Select Mod ZIP", ".zip", (file) -> {
					// Handle file selection
					ShatteredPixelDungeon.scene()
							.add(new WndMessage("Selected: " + file.getName() + "\nUpload logic to be implemented."));
				}));
			}
		};
		uploadBtn.setRect(4, pos, WIDTH - 8, AccessibilityConstants.getButtonHeight());
		installedModsContent.add(uploadBtn);
		pos = uploadBtn.bottom() + 8;

		if (installedMods.isEmpty()) {
			// Empty state
			RenderedTextBlock emptyText = PixelScene.renderTextBlock(
					"No mods installed.\n\nBrowse marketplace\nto add mods.", 8);
			emptyText.hardlight(0x888888);
			emptyText.setPos((WIDTH - emptyText.width()) / 2, pos + 20);
			installedModsContent.add(emptyText);
			pos = emptyText.bottom() + 40;
		} else {
			// Mod list
			for (Mod mod : installedMods) {
				pos = addInstalledModEntry(mod, pos);
			}
		}

		installedModsContent.setSize(WIDTH, pos);
	}

	private float addInstalledModEntry(Mod mod, float yPos) {
		final float ENTRY_HEIGHT = 60;
		final float ENTRY_WIDTH = WIDTH - 8;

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
		enableCheckbox.setRect(8, innerPos, 60, checkboxHeight);
		installedModsContent.add(enableCheckbox);

		// Details button
		RedButton detailsBtn = new RedButton("i") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().add(new WndModDetails(mod, ModRegistry.getInstance()));
			}
		};
		int iconSize = AccessibilityConstants.getInfoIconSize();
		detailsBtn.setRect(ENTRY_WIDTH - 60, yPos + 4, iconSize, iconSize);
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
		uninstallBtn.setRect(ENTRY_WIDTH - 40, yPos + 4, iconSize, iconSize);
		installedModsContent.add(uninstallBtn);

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
		return 25;
	}
}
