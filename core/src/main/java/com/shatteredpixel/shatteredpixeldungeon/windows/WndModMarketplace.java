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
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient.CommunityMod;
import com.shatteredpixel.shatteredpixeldungeon.mods.MarketplaceClient.SortMode;
import com.shatteredpixel.shatteredpixeldungeon.mods.Mod;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModDownloadManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModMetadata;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModRegistry;
import com.shatteredpixel.shatteredpixeldungeon.mods.ModStorageManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.AccessibilityConstants;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 100% Free Community Mod Hub built on {@link WndCustomizationBase}.
 * Tabs:
 * - Browse: GitHub-hosted community catalog (free 1-click download & install)
 * - Direct URL: install any direct HTTPS `.zip` / `.c2mod` link
 * - Share: export `.zip`, copy SHA-256, and open a pre-filled free GitHub submission
 */
public class WndModMarketplace extends WndCustomizationBase {

	private static final int COLOR_FREE = 0x55EE77;
	private static final int COLOR_INSTALLED = 0x88CCFF;
	private static final int COLOR_CARD_BG = 0x44000000;
	private static final int COLOR_CARD_BORDER = 0x66FFFFFF;

	// Catalog state
	private List<CommunityMod> allMods = new ArrayList<>();
	private boolean catalogLoading = false;
	private boolean catalogLoadedOnce = false;
	private boolean catalogFromCache = false;
	private String catalogSourceLabel = "Loading catalog...";
	private String searchQuery = "";
	private String selectedCategory = "All";
	private SortMode sortMode = SortMode.NEWEST;

	// Active downloads: modId -> status text
	private final Map<String, String> downloadStatus = new ConcurrentHashMap<>();
	private final Map<String, String> downloadIds = new ConcurrentHashMap<>();

	// Direct URL tab state
	private String directUrlInput = "";
	private String directHashInput = "";
	private String directDownloadId = null;
	private String directStatusText = "";
	private boolean directDownloading = false;

	// Share tab state: modId -> last exported SHA-256
	private final Map<String, String> lastExportedHashes = new HashMap<>();

	private volatile boolean destroyed = false;

	public WndModMarketplace() {
		super("Free Community Mods", Icons.NEWS);
		addTab("Browse", this::buildBrowseTab);
		addTab("Direct URL", this::buildDirectUrlTab);
		addTab("Share Mod", this::buildShareTab);
		initUI();
		triggerCatalogFetch(false);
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
		return 360;
	}

	@Override
	protected int getPreferredMaxHeight() {
		return 280;
	}

	@Override
	public void updateModifiedBadge() {
		// Reuse the header pill to show that all community mods are free
		super.updateModifiedBadge();
		try {
			java.lang.reflect.Field f = WndCustomizationBase.class.getDeclaredField("modifiedBadge");
			java.lang.reflect.Field exitF = WndCustomizationBase.class.getDeclaredField("btnExit");
			f.setAccessible(true);
			exitF.setAccessible(true);
			RenderedTextBlock badge = (RenderedTextBlock) f.get(this);
			Component exitBtn = (Component) exitF.get(this);
			if (badge != null && exitBtn != null) {
				badge.text(isCompact() ? "FREE" : "100% FREE");
				badge.hardlight(COLOR_FREE);
				badge.setPos(exitBtn.left() - badge.width() - 4, (HEADER_H - badge.height()) / 2f);
				PixelScene.align(badge);
			}
		} catch (Exception ignored) {
		}
	}

	@Override
	public void destroy() {
		destroyed = true;
		super.destroy();
	}

	// =========================================================================
	// TAB 1: BROWSE FREE MODS
	// =========================================================================

	private float buildBrowseTab(Component parent, float cw) {
		float y = 4;
		int btnH = AccessibilityConstants.getButtonHeight();
		float gap = 3;

		// Source / offline status banner
		int bannerColor = catalogFromCache ? COLOR_WARNING : COLOR_MUTED;
		String bannerText = catalogSourceLabel;
		if (MarketplaceClient.getInstance().isUsingCustomRegistry()) {
			bannerText = "Custom Registry: " + bannerText;
		}
		if (catalogFromCache) {
			bannerText += "\nShowing cached/starter free mods. Tap Refresh when online.";
		}
		y = addInfoBanner(parent, y, bannerText, bannerColor);

		// Row 1: Search + Refresh
		float refreshW = isCompact() ? 48 : 56;
		float searchW = cw - refreshW - gap;
		String searchLabel = searchQuery.isEmpty() ? "Search mods..." : "Search: " + searchQuery;
		StyledButton btnSearch = new StyledButton(Chrome.Type.GREY_BUTTON_TR, searchLabel, 6) {
			@Override
			protected void onClick() {
				promptSearchQuery();
			}
		};
		btnSearch.setRect(padX(), y, searchW, btnH);
		parent.add(btnSearch);

		StyledButton btnRefresh = new StyledButton(Chrome.Type.GREY_BUTTON_TR,
				catalogLoading ? "..." : "Refresh", 6) {
			@Override
			protected void onClick() {
				if (!catalogLoading) {
					triggerCatalogFetch(true);
				}
			}
		};
		btnRefresh.enable(!catalogLoading);
		btnRefresh.setRect(padX() + searchW + gap, y, refreshW, btnH);
		parent.add(btnRefresh);
		y += btnH + gap;

		// Row 2: Category + Sort (+ Registry Source)
		List<String> categories = MarketplaceClient.getAvailableCategories(allMods);
		if (isCompact()) {
			float halfW = (cw - gap) / 2f;

			StyledButton btnCat = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Cat: " + selectedCategory, 6) {
				@Override
				protected void onClick() {
					int idx = categories.indexOf(selectedCategory);
					selectedCategory = categories.get((idx + 1) % categories.size());
					rebuildContent();
				}
			};
			btnCat.setRect(padX(), y, halfW, btnH);
			parent.add(btnCat);

			StyledButton btnSort = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Sort: " + sortMode.label, 6) {
				@Override
				protected void onClick() {
					sortMode = sortMode.next();
					rebuildContent();
				}
			};
			btnSort.setRect(padX() + halfW + gap, y, halfW, btnH);
			parent.add(btnSort);
			y += btnH + gap;

			StyledButton btnRegistry = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Registry Source", 6) {
				@Override
				protected void onClick() {
					promptCustomRegistryUrl();
				}
			};
			btnRegistry.setRect(padX(), y, cw, btnH);
			parent.add(btnRegistry);
			y += btnH + 5;
		} else {
			float regW = 52;
			float splitW = (cw - regW - gap * 2) / 2f;

			StyledButton btnCat = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Cat: " + selectedCategory, 6) {
				@Override
				protected void onClick() {
					int idx = categories.indexOf(selectedCategory);
					selectedCategory = categories.get((idx + 1) % categories.size());
					rebuildContent();
				}
			};
			btnCat.setRect(padX(), y, splitW, btnH);
			parent.add(btnCat);

			StyledButton btnSort = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Sort: " + sortMode.label, 6) {
				@Override
				protected void onClick() {
					sortMode = sortMode.next();
					rebuildContent();
				}
			};
			btnSort.setRect(padX() + splitW + gap, y, splitW, btnH);
			parent.add(btnSort);

			StyledButton btnRegistry = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Source", 6) {
				@Override
				protected void onClick() {
					promptCustomRegistryUrl();
				}
			};
			btnRegistry.setRect(padX() + (splitW + gap) * 2, y, regW, btnH);
			parent.add(btnRegistry);
			y += btnH + 5;
		}

		// Filtered list
		List<CommunityMod> filtered = MarketplaceClient.filterAndSort(
				allMods, searchQuery, selectedCategory, sortMode);

		if (catalogLoading && allMods.isEmpty()) {
			y = addInfoBanner(parent, y, "Loading free community mods from GitHub...", 0xCCCCCC);
			return y;
		}

		if (filtered.isEmpty()) {
			String msg = catalogLoadedOnce
					? "No mods match your current search or category filter."
					: "No mods loaded yet. Tap Refresh to fetch the catalog.";
			y = addInfoBanner(parent, y, msg, COLOR_MUTED);
			return y;
		}

		for (CommunityMod mod : filtered) {
			y = addCommunityModCard(parent, y, cw, mod);
		}

		return y + 4;
	}

	private float addCommunityModCard(Component parent, float y, float cw, CommunityMod mod) {
		float pad = 5;
		float innerW = cw - pad * 2;
		int btnH = AccessibilityConstants.getButtonHeight();

		// Measure text first so card height never clips or overlaps
		RenderedTextBlock nameTxt = PixelScene.renderTextBlock(mod.name, isCompact() ? 7 : 8);
		nameTxt.hardlight(TITLE_COLOR);
		nameTxt.maxWidth((int) (innerW - 34));

		RenderedTextBlock freePill = PixelScene.renderTextBlock("FREE", 6);
		freePill.hardlight(COLOR_FREE);

		String metaLine = "by " + mod.author + "  •  v" + mod.version + "  •  " + mod.category;
		String size = mod.getFormattedSize();
		if (!size.isEmpty()) metaLine += "  •  " + size;
		RenderedTextBlock metaTxt = PixelScene.renderTextBlock(metaLine, 6);
		metaTxt.hardlight(0xBBBBBB);
		metaTxt.maxWidth((int) innerW);

		String shortDesc = mod.description != null ? mod.description.trim() : "";
		if (shortDesc.length() > 140) shortDesc = shortDesc.substring(0, 137) + "...";
		RenderedTextBlock descTxt = PixelScene.renderTextBlock(shortDesc, 6);
		descTxt.hardlight(0xE0E0E0);
		descTxt.maxWidth((int) innerW);

		boolean isDownloading = downloadStatus.containsKey(mod.id);
		String activeStatus = downloadStatus.get(mod.id);
		RenderedTextBlock statusTxt = null;
		if (activeStatus != null && !activeStatus.isEmpty()) {
			statusTxt = PixelScene.renderTextBlock(activeStatus, 6);
			statusTxt.hardlight(COLOR_INSTALLED);
			statusTxt.maxWidth((int) innerW);
		}

		float cardH = pad + nameTxt.height() + 2 + metaTxt.height() + 3
				+ (shortDesc.isEmpty() ? 0 : descTxt.height() + 4)
				+ (statusTxt != null ? statusTxt.height() + 3 : 0)
				+ btnH + pad;

		ColorBlock bg = new ColorBlock(cw, cardH, COLOR_CARD_BG);
		bg.x = padX();
		bg.y = y;
		parent.add(bg);

		ColorBlock border = new ColorBlock(2, cardH, COLOR_FREE);
		border.x = padX();
		border.y = y;
		parent.add(border);

		float cy = y + pad;
		nameTxt.setPos(padX() + pad, cy);
		PixelScene.align(nameTxt);
		parent.add(nameTxt);

		freePill.setPos(padX() + cw - pad - freePill.width(), cy + 1);
		PixelScene.align(freePill);
		parent.add(freePill);
		cy = Math.max(nameTxt.bottom(), freePill.bottom()) + 2;

		metaTxt.setPos(padX() + pad, cy);
		PixelScene.align(metaTxt);
		parent.add(metaTxt);
		cy = metaTxt.bottom() + 3;

		if (!shortDesc.isEmpty()) {
			descTxt.setPos(padX() + pad, cy);
			PixelScene.align(descTxt);
			parent.add(descTxt);
			cy = descTxt.bottom() + 4;
		}

		if (statusTxt != null) {
			statusTxt.setPos(padX() + pad, cy);
			PixelScene.align(statusTxt);
			parent.add(statusTxt);
			cy = statusTxt.bottom() + 3;
		}

		// Action buttons
		boolean isInstalled = ModRegistry.getInstance().isInstalled(mod.id);
		Mod installedMod = isInstalled ? ModRegistry.getInstance().getModById(mod.id) : null;
		boolean hasUpdate = isInstalled && installedMod != null
				&& installedMod.version != null && !installedMod.version.equals(mod.version);

		String actionLabel;
		boolean actionEnabled;
		if (isDownloading) {
			actionLabel = "Cancel";
			actionEnabled = true;
		} else if (hasUpdate) {
			actionLabel = isCompact() ? "Update" : "Update Free";
			actionEnabled = true;
		} else if (isInstalled) {
			actionLabel = "Installed";
			actionEnabled = false;
		} else {
			actionLabel = isCompact() ? "Install" : "Download & Install";
			actionEnabled = (mod.downloadUrl != null && !mod.downloadUrl.trim().isEmpty())
					|| MarketplaceClient.getBundledAssetPath(mod) != null;
		}

		float detailsW = isCompact() ? 34 : 54;
		float actionW = innerW - detailsW - 3;

		RedButton btnAction = new RedButton(actionLabel, 6) {
			@Override
			protected void onClick() {
				if (isDownloading) {
					String dlId = downloadIds.remove(mod.id);
					downloadStatus.remove(mod.id);
					ModDownloadManager.getInstance().cancelDownload(dlId);
					rebuildContent();
				} else if (actionEnabled) {
					startCatalogDownload(mod);
				}
			}
		};
		btnAction.enable(actionEnabled);
		btnAction.setRect(padX() + pad, cy, actionW, btnH);
		parent.add(btnAction);

		StyledButton btnDetails = new StyledButton(Chrome.Type.GREY_BUTTON_TR,
				isCompact() ? "Info" : "Details", 6) {
			@Override
			protected void onClick() {
				showCommunityModDetails(mod);
			}
		};
		btnDetails.setRect(padX() + pad + actionW + 3, cy, detailsW, btnH);
		parent.add(btnDetails);

		return y + cardH + 4;
	}

	private void showCommunityModDetails(CommunityMod mod) {
		StringBuilder body = new StringBuilder();
		body.append(mod.name).append(" v").append(mod.version).append(" (FREE)\n");
		body.append("by ").append(mod.author).append(" • ").append(mod.category).append("\n");
		if (mod.minGameVersion != null && !mod.minGameVersion.isEmpty()) {
			body.append("Min Game Version: ").append(mod.minGameVersion).append("\n");
		}
		if (!mod.getFormattedSize().isEmpty()) {
			body.append("Size: ").append(mod.getFormattedSize()).append("\n");
		}
		if (MarketplaceClient.getBundledAssetPath(mod) != null) {
			body.append("Offline: Bundled copy included\n");
		}
		if (mod.tags != null && !mod.tags.isEmpty()) {
			body.append("Tags: ").append(joinStrings(mod.tags)).append("\n");
		}
		body.append("\n").append(mod.description).append("\n");
		if (mod.sha256 != null && !mod.sha256.isEmpty()) {
			body.append("\nSHA-256: ").append(mod.sha256);
		}
		if (mod.sourceUrl != null && !mod.sourceUrl.isEmpty()) {
			body.append("\nSource: ").append(mod.sourceUrl);
		}

		String openUrl = (mod.sourceUrl != null && !mod.sourceUrl.isEmpty())
				? mod.sourceUrl : mod.homepage;
		if (openUrl != null && !openUrl.isEmpty()) {
			showModal(new WndOptions(mod.name, body.toString(), "Open Source / Page", "Close") {
				@Override
				protected void onSelect(int index) {
					if (index == 0 && Game.platform != null) {
						Game.platform.openURI(openUrl);
					}
				}
			});
		} else {
			showModal(new WndTitledMessage(Icons.get(Icons.INFO), mod.name, body.toString()));
		}
	}

	private void startCatalogDownload(CommunityMod mod) {
		downloadStatus.put(mod.id, "Starting download...");
		String dlId = MarketplaceClient.getInstance().downloadAndInstall(mod,
				new MarketplaceClient.DownloadCallback() {
					@Override
					public void onProgress(long bytes, long total, float pct) {
						if (destroyed) return;
						String text = total > 0
								? String.format(Locale.US, "Downloading... %.0f%% (%s / %s)",
										pct, formatBytes(bytes), formatBytes(total))
								: "Downloading... " + formatBytes(bytes);
						downloadStatus.put(mod.id, text);
					}

					@Override
					public void onSuccess(Mod installedMod, String actualSha256) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							downloadStatus.remove(mod.id);
							downloadIds.remove(mod.id);
							rebuildContent();
							String display = (installedMod != null && installedMod.name != null)
									? installedMod.name + " v" + installedMod.version
									: mod.name;
							showModal(new WndMessage(
									"Installed FREE mod!\n\n" + display
											+ "\n\nEnable it in Manage Mods to play in Modded Mode (slots 301-305)."));
						});
					}

					@Override
					public void onError(String message) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							downloadStatus.remove(mod.id);
							downloadIds.remove(mod.id);
							rebuildContent();
							showModal(new WndMessage("Download failed:\n\n" + message));
						});
					}
				});
		if (dlId != null) {
			downloadIds.put(mod.id, dlId);
		} else {
			downloadStatus.remove(mod.id);
		}
		rebuildContent();
	}

	private void triggerCatalogFetch(boolean forceRefresh) {
		catalogLoading = true;
		if (scrollContent != null) rebuildContent();

		MarketplaceClient.getInstance().fetchCatalogAsync(forceRefresh,
				new MarketplaceClient.CatalogCallback() {
					@Override
					public void onSuccess(List<CommunityMod> mods, String sourceLabel, boolean fromCache) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							catalogLoading = false;
							catalogLoadedOnce = true;
							catalogFromCache = fromCache;
							catalogSourceLabel = sourceLabel;
							allMods = mods != null ? mods : new ArrayList<>();
							rebuildContent();
						});
					}

					@Override
					public void onError(String message) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							catalogLoading = false;
							catalogLoadedOnce = true;
							catalogFromCache = true;
							catalogSourceLabel = "Offline: " + message;
							rebuildContent();
						});
					}
				});
	}

	private void promptSearchQuery() {
		showModal(new WndTextInput(
				"Search Free Mods",
				"Filter by name, author, tag, or description (leave blank to show all):",
				searchQuery,
				80,
				false,
				"Apply",
				"Clear") {
			@Override
			public void onSelect(boolean positive, String text) {
				searchQuery = positive && text != null ? text.trim() : "";
				rebuildContent();
			}
		});
	}

	private void promptCustomRegistryUrl() {
		String current = MarketplaceClient.getInstance().getRegistryUrl();
		showModal(new WndTextInput(
				"Community Registry URL",
				"Paste a JSON registry URL for custom/friend mod packs.\nLeave blank or tap Reset Default for the official free registry.",
				MarketplaceClient.getInstance().isUsingCustomRegistry() ? current : "",
				300,
				false,
				"Save URL",
				"Reset Default") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null && !text.trim().isEmpty()) {
					MarketplaceClient.getInstance().setRegistryUrl(text.trim());
				} else {
					MarketplaceClient.getInstance().setRegistryUrl("");
				}
				triggerCatalogFetch(true);
			}
		});
	}

	// =========================================================================
	// TAB 2: DIRECT URL INSTALL
	// =========================================================================

	private float buildDirectUrlTab(Component parent, float cw) {
		float y = 4;
		int btnH = AccessibilityConstants.getButtonHeight();

		y = addSectionHeader(parent, y, Icons.CHANGES, "Install Mod from Direct URL");
		y = addInfoBanner(parent, y,
				"Paste any direct HTTPS link to a free .zip or .c2mod package "
						+ "(GitHub Release asset, raw GitHub URL, or custom host). "
						+ "The archive will be validated before installing.",
				0xE0E0E0);

		// URL display box
		String urlDisplay = directUrlInput.isEmpty() ? "(No URL entered yet)" : directUrlInput;
		y = addInfoBanner(parent, y, "URL: " + urlDisplay,
				directUrlInput.isEmpty() ? COLOR_MUTED : 0xFFFFFF);

		StyledButton btnEditUrl = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Enter / Paste .zip URL", 7) {
			@Override
			protected void onClick() {
				showModal(new WndTextInput(
						"Direct Mod URL",
						"Enter a direct HTTPS link to a .zip or .c2mod file:",
						directUrlInput,
						500,
						false,
						"Set URL",
						"Cancel") {
					@Override
					public void onSelect(boolean positive, String text) {
						if (positive && text != null) {
							directUrlInput = text.trim();
							rebuildContent();
						}
					}
				});
			}
		};
		btnEditUrl.setRect(padX(), y, cw, btnH);
		parent.add(btnEditUrl);
		y += btnH + 4;

		// Optional SHA-256 display & input
		String hashDisplay = directHashInput.isEmpty()
				? "SHA-256: (Optional — leave blank to compute & show)"
				: "SHA-256: " + directHashInput;
		y = addInfoBanner(parent, y, hashDisplay,
				directHashInput.isEmpty() ? COLOR_MUTED : COLOR_INSTALLED);

		StyledButton btnEditHash = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Optional: Set SHA-256 Hash", 6) {
			@Override
			protected void onClick() {
				showModal(new WndTextInput(
						"Expected SHA-256 (Optional)",
						"Paste a 64-character hex SHA-256 checksum to verify the download, or leave blank:",
						directHashInput,
						128,
						false,
						"Save",
						"Clear") {
					@Override
					public void onSelect(boolean positive, String text) {
						directHashInput = (positive && text != null) ? text.trim() : "";
						rebuildContent();
					}
				});
			}
		};
		btnEditHash.setRect(padX(), y, cw, btnH);
		parent.add(btnEditHash);
		y += btnH + 6;

		if (!directStatusText.isEmpty()) {
			y = addInfoBanner(parent, y, directStatusText, COLOR_INSTALLED);
		}

		RedButton btnInstall = new RedButton(
				directDownloading ? "Cancel Download" : "Download, Verify & Install", 7) {
			@Override
			protected void onClick() {
				if (directDownloading) {
					ModDownloadManager.getInstance().cancelDownload(directDownloadId);
					directDownloading = false;
					directDownloadId = null;
					directStatusText = "Cancelled.";
					rebuildContent();
				} else {
					startDirectUrlInstall();
				}
			}
		};
		btnInstall.enable(directDownloading || !directUrlInput.isEmpty());
		btnInstall.setRect(padX(), y, cw, btnH + 2);
		parent.add(btnInstall);
		y += btnH + 8;

		return y;
	}

	private void startDirectUrlInstall() {
		if (directUrlInput.isEmpty()) {
			showModal(new WndMessage("Please enter a direct HTTPS .zip URL first."));
			return;
		}
		directDownloading = true;
		directStatusText = "Connecting...";
		rebuildContent();

		directDownloadId = MarketplaceClient.getInstance().downloadAndInstallFromUrl(
				null,
				directUrlInput,
				directHashInput.isEmpty() ? null : directHashInput,
				new MarketplaceClient.DownloadCallback() {
					@Override
					public void onProgress(long bytes, long total, float pct) {
						if (destroyed) return;
						directStatusText = total > 0
								? String.format(Locale.US, "Downloading... %.0f%% (%s / %s)",
										pct, formatBytes(bytes), formatBytes(total))
								: "Downloading... " + formatBytes(bytes);
					}

					@Override
					public void onSuccess(Mod installedMod, String actualSha256) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							directDownloading = false;
							directDownloadId = null;
							directStatusText = "Installed successfully!";
							rebuildContent();
							String name = installedMod != null ? installedMod.name + " v" + installedMod.version : "Mod";
							showModal(new WndMessage(
									"Installed successfully!\n\n" + name
											+ "\n\nSHA-256:\n" + actualSha256
											+ "\n\nEnable it in Manage Mods to play."));
						});
					}

					@Override
					public void onError(String message) {
						Game.runOnRenderThread(() -> {
							if (destroyed) return;
							directDownloading = false;
							directDownloadId = null;
							directStatusText = "Error: " + message;
							rebuildContent();
							showModal(new WndMessage("Direct URL install failed:\n\n" + message));
						});
					}
				});
	}

	// =========================================================================
	// TAB 3: UPLOAD / SHARE FREE MOD
	// =========================================================================

	private float buildShareTab(Component parent, float cw) {
		float y = 4;
		int btnH = AccessibilityConstants.getButtonHeight();

		y = addSectionHeader(parent, y, Icons.CHECKED, "Share Your Free Mod (Zero Cost)");
		y = addInfoBanner(parent, y,
				"All Custom Pixel Dungeon 2 mods are 100% free — no accounts, fees, or server bills!\n\n"
						+ "1. Tap Export .zip & Copy SHA-256 on your mod below.\n"
						+ "2. Host the .zip on a GitHub Release (or drag-and-drop it into the GitHub issue).\n"
						+ "3. Tap Submit Free Mod to open the pre-filled community submission form.",
				0xE0E0E0);

		List<Mod> installed = ModRegistry.getInstance().getAllMods();
		if (installed.isEmpty()) {
			y = addInfoBanner(parent, y,
					"No local mods installed yet.\nCreate one in Modifications -> Mod Creator, "
							+ "or submit an external .zip using the button below.",
					COLOR_MUTED);
		} else {
			y = addSectionHeader(parent, y, "Your Installed Mods");
			for (Mod mod : installed) {
				y = addShareModCard(parent, y, cw, mod);
			}
		}

		// External / blank submission button
		y += 2;
		RedButton btnBlankSubmit = new RedButton("Open Free Community Submission Form", 7) {
			@Override
			protected void onClick() {
				openSubmissionWithFeedback(null, "", "");
			}
		};
		btnBlankSubmit.setRect(padX(), y, cw, btnH + 2);
		parent.add(btnBlankSubmit);
		y += btnH + 8;

		return y;
	}

	private float addShareModCard(Component parent, float y, float cw, Mod mod) {
		float pad = 5;
		float innerW = cw - pad * 2;
		int btnH = AccessibilityConstants.getButtonHeight();

		RenderedTextBlock title = PixelScene.renderTextBlock(mod.name + " v" + mod.version, 7);
		title.hardlight(TITLE_COLOR);
		title.maxWidth((int) innerW);

		RenderedTextBlock sub = PixelScene.renderTextBlock(
				"id: " + mod.id + "  •  by " + (mod.author != null ? mod.author : "Unknown"), 6);
		sub.hardlight(0xBBBBBB);
		sub.maxWidth((int) innerW);

		String savedHash = lastExportedHashes.get(mod.id);
		RenderedTextBlock hashTxt = null;
		if (savedHash != null && !savedHash.isEmpty()) {
			String shortHash = savedHash.length() > 24
					? savedHash.substring(0, 24) + "..." : savedHash;
			hashTxt = PixelScene.renderTextBlock("Exported SHA-256: " + shortHash, 6);
			hashTxt.hardlight(COLOR_FREE);
			hashTxt.maxWidth((int) innerW);
		}

		float cardH = pad + title.height() + 2 + sub.height() + 4
				+ (hashTxt != null ? hashTxt.height() + 3 : 0)
				+ btnH + pad;

		ColorBlock bg = new ColorBlock(cw, cardH, COLOR_CARD_BG);
		bg.x = padX();
		bg.y = y;
		parent.add(bg);

		float cy = y + pad;
		title.setPos(padX() + pad, cy);
		PixelScene.align(title);
		parent.add(title);
		cy = title.bottom() + 2;

		sub.setPos(padX() + pad, cy);
		PixelScene.align(sub);
		parent.add(sub);
		cy = sub.bottom() + 4;

		if (hashTxt != null) {
			hashTxt.setPos(padX() + pad, cy);
			PixelScene.align(hashTxt);
			parent.add(hashTxt);
			cy = hashTxt.bottom() + 3;
		}

		float halfW = (innerW - 3) / 2f;
		StyledButton btnExport = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "Export .zip", 6) {
			@Override
			protected void onClick() {
				exportAndHashMod(mod);
			}
		};
		btnExport.setRect(padX() + pad, cy, halfW, btnH);
		parent.add(btnExport);

		RedButton btnSubmit = new RedButton("Submit Free", 6) {
			@Override
			protected void onClick() {
				promptAndSubmitMod(mod);
			}
		};
		btnSubmit.setRect(padX() + pad + halfW + 3, cy, halfW, btnH);
		parent.add(btnSubmit);

		return y + cardH + 4;
	}

	private void exportAndHashMod(Mod mod) {
		try {
			File exportsDir = ModStorageManager.getInstance().getExportsDir();
			if (!exportsDir.exists()) exportsDir.mkdirs();
			String safeName = mod.id.replaceAll("[^a-zA-Z0-9._-]", "_")
					+ "-" + mod.version.replaceAll("[^a-zA-Z0-9._-]", "_") + ".zip";
			File outZip = new File(exportsDir, safeName);

			ModRegistry.getInstance().exportModToZip(mod.id, outZip);
			String sha256 = ModDownloadManager.calculateFileHash(outZip);
			lastExportedHashes.put(mod.id, sha256);

			boolean copied = copyToClipboard(sha256);
			rebuildContent();
			showModal(new WndMessage(
					"Exported " + mod.name + "!\n\nFile:\n" + outZip.getAbsolutePath()
							+ "\n\nSHA-256" + (copied ? " (copied to clipboard):" : ":")
							+ "\n" + sha256));
		} catch (Exception e) {
			showModal(new WndMessage("Export failed:\n\n" + e.getMessage()));
		}
	}

	private void promptAndSubmitMod(Mod mod) {
		String sha = lastExportedHashes.get(mod.id);
		if (sha == null) sha = "";
		final String finalSha = sha;

		ModMetadata meta = mod.metadata != null ? mod.metadata : new ModMetadata();
		if (meta.id == null || meta.id.isEmpty()) meta.id = mod.id;
		if (meta.name == null || meta.name.isEmpty()) meta.name = mod.name;
		if (meta.author == null || meta.author.isEmpty()) meta.author = mod.author;
		if (meta.version == null || meta.version.isEmpty()) meta.version = mod.version;
		if (meta.description == null || meta.description.isEmpty()) meta.description = mod.description;

		showModal(new WndTextInput(
				"Submit Free Mod",
				"Optional: paste your GitHub Release / direct .zip download URL (or leave blank to drag-and-drop the .zip into the GitHub issue):",
				"",
				500,
				false,
				"Open GitHub Form",
				"Cancel") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive) {
					openSubmissionWithFeedback(meta, finalSha, text != null ? text.trim() : "");
				}
			}
		});
	}

	private void openSubmissionWithFeedback(ModMetadata meta, String sha256, String downloadUrl) {
		boolean opened = MarketplaceClient.getInstance().openCommunitySubmission(meta, sha256, downloadUrl);
		if (!opened) {
			String url = MarketplaceClient.getInstance().buildCommunitySubmissionUrl(meta, sha256, downloadUrl);
			copyToClipboard(url);
			showModal(new WndMessage(
					"Could not open browser automatically.\nSubmission URL copied to clipboard:\n\n" + url));
		}
	}

	// =========================================================================
	// HELPERS
	// =========================================================================

	private static boolean copyToClipboard(String text) {
		try {
			if (Gdx.app != null && Gdx.app.getClipboard() != null) {
				Gdx.app.getClipboard().setContents(text);
				return true;
			}
		} catch (Exception ignored) {
		}
		return false;
	}

	private static String formatBytes(long bytes) {
		if (bytes < 1024) return bytes + " B";
		if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024f);
		return String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f));
	}

	private static String joinStrings(List<String> list) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) sb.append(", ");
			sb.append(list.get(i));
		}
		return sb.toString();
	}
}
