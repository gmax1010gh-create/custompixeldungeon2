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

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager.*;

import java.awt.Desktop;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Desktop-specific implementation of PlatformPurchaseHandler.
 * Provides stub purchase functionality for desktop platforms with:
 * - Web browser redirect for real purchases
 * - Developer mode for testing purchases
 * - Local file storage for test purchase data
 *
 * On desktop, real purchases are handled by redirecting users to a web purchase
 * page. Developer mode allows testing purchase flows without real transactions.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class DesktopPurchaseHandler implements PurchaseManager.PlatformPurchaseHandler {

    // ==================== CONSTANTS ====================

    /** Base URL for web purchase page */
    private static final String PURCHASE_URL_BASE = "https://shatteredpixel.com/purchase/";

    /** Storage file name for test purchases */
    private static final String TEST_PURCHASES_FILE = "test_purchases.dat";

    /** Product price placeholders for desktop (in cents) */
    private static final Map<String, Long> PRODUCT_PRICES = new HashMap<>();

    static {
        // Premium products
        PRODUCT_PRICES.put(Products.PREMIUM_UNLOCK, 999L);
        PRODUCT_PRICES.put(Products.PREMIUM_UNLOCK_SALE, 499L);
        PRODUCT_PRICES.put(Products.MOD_CREATOR_LICENSE, 1499L);
        PRODUCT_PRICES.put(Products.MOD_CREATOR_BUNDLE, 1999L);

        // Subscriptions (monthly price)
        PRODUCT_PRICES.put(Products.PREMIUM_MONTHLY, 299L);
        PRODUCT_PRICES.put(Products.PREMIUM_YEARLY, 2499L);
        PRODUCT_PRICES.put(Products.CREATOR_MONTHLY, 499L);
        PRODUCT_PRICES.put(Products.CREATOR_YEARLY, 4999L);

        // Cosmetics
        PRODUCT_PRICES.put(Products.COSMETIC_SKIN_PACK_1, 299L);
        PRODUCT_PRICES.put(Products.COSMETIC_SKIN_PACK_2, 299L);
        PRODUCT_PRICES.put(Products.COSMETIC_EFFECTS_PACK, 199L);
        PRODUCT_PRICES.put(Products.COSMETIC_BUNDLE, 599L);

        // Supporter tiers
        PRODUCT_PRICES.put(Products.SUPPORTER_BRONZE, 299L);
        PRODUCT_PRICES.put(Products.SUPPORTER_SILVER, 599L);
        PRODUCT_PRICES.put(Products.SUPPORTER_GOLD, 999L);

        // Tips
        PRODUCT_PRICES.put(Products.TIP_SMALL, 99L);
        PRODUCT_PRICES.put(Products.TIP_MEDIUM, 299L);
        PRODUCT_PRICES.put(Products.TIP_LARGE, 499L);
    }

    // ==================== INSTANCE FIELDS ====================

    /** Whether handler is initialized */
    private boolean initialized = false;

    /** Developer mode flag - allows test purchases */
    private boolean developerMode = false;

    /** Test purchase storage file */
    private File testPurchasesFile;

    /** Stored test purchases */
    private final Map<String, PurchaseData> testPurchases = new HashMap<>();

    /** Active purchase callback */
    private PurchaseCallback activePurchaseCallback;

    /** Active product ID being purchased */
    private String activeProductId;

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new DesktopPurchaseHandler.
     */
    public DesktopPurchaseHandler() {
        initializeStorage();
    }

    /**
     * Initialize storage for test purchases.
     */
    private void initializeStorage() {
        try {
            String basePath = System.getProperty("user.home") +
                    File.separator + "ShatteredPixelDungeon" +
                    File.separator + "security";

            File securityDir = new File(basePath);
            if (!securityDir.exists()) {
                securityDir.mkdirs();
            }

            testPurchasesFile = new File(securityDir, TEST_PURCHASES_FILE);

            if (testPurchasesFile.exists()) {
                loadTestPurchases();
            }

        } catch (Exception e) {
            System.err.println("DesktopPurchaseHandler: Failed to initialize storage: " + e.getMessage());
        }
    }

    // ==================== DEVELOPER MODE ====================

    /**
     * Enable or disable developer mode.
     * In developer mode, purchases are simulated locally.
     *
     * @param enabled true to enable developer mode
     */
    public void setDeveloperMode(boolean enabled) {
        this.developerMode = enabled;
        System.out.println("DesktopPurchaseHandler: Developer mode " +
                (enabled ? "enabled" : "disabled"));
    }

    /**
     * Check if developer mode is enabled.
     *
     * @return true if developer mode is enabled
     */
    public boolean isDeveloperMode() {
        return developerMode;
    }

    // ==================== PLATFORM HANDLER INTERFACE ====================

    @Override
    public void initialize(Runnable onReady, Runnable onError) {
        try {
            initialized = true;
            System.out.println("DesktopPurchaseHandler: Initialized successfully");

            if (onReady != null) {
                onReady.run();
            }
        } catch (Exception e) {
            System.err.println("DesktopPurchaseHandler: Initialization failed: " + e.getMessage());
            if (onError != null) {
                onError.run();
            }
        }
    }

    @Override
    public void queryProducts(List<String> productIds, ProductQueryCallback callback) {
        if (!initialized) {
            callback.onError("Purchase handler not initialized");
            return;
        }

        List<ProductInfo> products = new ArrayList<>();

        for (String productId : productIds) {
            ProductInfo info = new ProductInfo();
            info.productId = productId;
            info.name = formatProductName(productId);
            info.description = getProductDescription(productId);

            // Get price
            Long priceCents = PRODUCT_PRICES.get(productId);
            if (priceCents != null) {
                info.priceAmountMicros = priceCents * 10000L; // Convert cents to micros
                info.price = formatPrice(priceCents);
                info.currencyCode = "USD";
            } else {
                info.price = "$0.00";
                info.priceAmountMicros = 0;
                info.currencyCode = "USD";
            }

            // Determine product type
            if (Products.isSubscription(productId)) {
                info.type = ProductType.SUBSCRIPTION;
                info.subscriptionPeriod = productId.contains("yearly") ? "P1Y" : "P1M";
            } else if (Products.isConsumable(productId)) {
                info.type = ProductType.CONSUMABLE;
            } else {
                info.type = ProductType.ONE_TIME;
            }

            products.add(info);
        }

        callback.onSuccess(products);
    }

    @Override
    public void launchPurchaseFlow(String productId, PurchaseCallback callback) {
        if (!initialized) {
            callback.onError(-1, "Purchase handler not initialized");
            return;
        }

        this.activeProductId = productId;
        this.activePurchaseCallback = callback;

        if (developerMode) {
            // Developer mode: simulate purchase
            simulateTestPurchase(productId, callback);
        } else {
            // Production mode: open web browser
            openPurchasePage(productId, callback);
        }
    }

    @Override
    public void queryPurchases(RestoreCallback callback) {
        if (!initialized) {
            callback.onError("Purchase handler not initialized");
            return;
        }

        List<PurchaseData> purchases = new ArrayList<>();

        if (developerMode) {
            // Return test purchases
            for (PurchaseData purchase : testPurchases.values()) {
                if (purchase.state == PurchaseState.VERIFIED ||
                        purchase.state == PurchaseState.COMPLETED) {
                    purchases.add(purchase);
                }
            }
        }

        // Desktop has no persistent purchase system outside of developer mode
        callback.onSuccess(purchases);
    }

    @Override
    public void acknowledgePurchase(String purchaseToken, Runnable onSuccess, Runnable onError) {
        // Desktop doesn't require acknowledgement
        if (onSuccess != null) {
            onSuccess.run();
        }
    }

    @Override
    public void consumePurchase(String purchaseToken, Runnable onSuccess, Runnable onError) {
        if (developerMode) {
            // Remove from test purchases
            String productIdToRemove = null;
            for (Map.Entry<String, PurchaseData> entry : testPurchases.entrySet()) {
                if (purchaseToken.equals(entry.getValue().purchaseToken)) {
                    productIdToRemove = entry.getKey();
                    break;
                }
            }
            if (productIdToRemove != null) {
                testPurchases.remove(productIdToRemove);
                saveTestPurchases();
            }
        }

        if (onSuccess != null) {
            onSuccess.run();
        }
    }

    @Override
    public boolean isBillingSupported() {
        // Desktop always supports billing (via web browser)
        return true;
    }

    @Override
    public void release() {
        initialized = false;
        activePurchaseCallback = null;
        activeProductId = null;
        saveTestPurchases();
        System.out.println("DesktopPurchaseHandler: Released");
    }

    // ==================== PURCHASE METHODS ====================

    /**
     * Simulate a test purchase in developer mode.
     */
    private void simulateTestPurchase(String productId, PurchaseCallback callback) {
        // Check if already purchased (non-consumables)
        if (!Products.isConsumable(productId) && testPurchases.containsKey(productId)) {
            callback.onError(-2, "Product already owned");
            return;
        }

        // Create purchase data
        PurchaseData purchase = new PurchaseData();
        purchase.purchaseId = "desktop_test_" + System.currentTimeMillis();
        purchase.productId = productId;
        purchase.purchaseToken = "desktop_token_" + UUID.randomUUID().toString();
        purchase.orderId = "desktop_order_" + System.currentTimeMillis();
        purchase.purchaseTime = System.currentTimeMillis();
        purchase.state = PurchaseState.COMPLETED;
        purchase.isSubscription = Products.isSubscription(productId);
        purchase.isAcknowledged = true;

        // Set expiry for subscriptions (30 days for monthly, 365 for yearly)
        if (purchase.isSubscription) {
            long daysToAdd = productId.contains("yearly") ? 365 : 30;
            purchase.expiryTime = System.currentTimeMillis() + (daysToAdd * 24 * 60 * 60 * 1000L);
        }

        // Store test purchase (non-consumables only)
        if (!Products.isConsumable(productId)) {
            testPurchases.put(productId, purchase);
            saveTestPurchases();
        }

        System.out.println("DesktopPurchaseHandler: Test purchase completed for " + productId);
        callback.onSuccess(purchase);
    }

    /**
     * Open web browser to purchase page.
     */
    private void openPurchasePage(String productId, PurchaseCallback callback) {
        try {
            String purchaseUrl = PURCHASE_URL_BASE + productId;

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(purchaseUrl));
                System.out.println("DesktopPurchaseHandler: Opened purchase page for " + productId);

                // Inform user that purchase is external
                callback.onError(0, "Purchase redirected to web browser. " +
                        "Please complete purchase on the website and restart the game to activate.");
            } else {
                callback.onError(-3, "Cannot open web browser. Please visit: " + purchaseUrl);
            }

        } catch (Exception e) {
            callback.onError(-4, "Failed to open purchase page: " + e.getMessage());
        }
    }

    // ==================== TEST PURCHASE STORAGE ====================

    /**
     * Load test purchases from file.
     */
    private void loadTestPurchases() {
        if (testPurchasesFile == null || !testPurchasesFile.exists()) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(testPurchasesFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                PurchaseData purchase = PurchaseData.deserialize(line);
                if (purchase != null && purchase.productId != null) {
                    testPurchases.put(purchase.productId, purchase);
                }
            }
            System.out.println("DesktopPurchaseHandler: Loaded " + testPurchases.size() + " test purchases");

        } catch (IOException e) {
            System.err.println("DesktopPurchaseHandler: Failed to load test purchases: " + e.getMessage());
        }
    }

    /**
     * Save test purchases to file.
     */
    private void saveTestPurchases() {
        if (testPurchasesFile == null) {
            return;
        }

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(testPurchasesFile), StandardCharsets.UTF_8))) {
            for (PurchaseData purchase : testPurchases.values()) {
                writer.write(purchase.serialize());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("DesktopPurchaseHandler: Failed to save test purchases: " + e.getMessage());
        }
    }

    /**
     * Clear all test purchases.
     */
    public void clearTestPurchases() {
        testPurchases.clear();
        saveTestPurchases();
        System.out.println("DesktopPurchaseHandler: Cleared all test purchases");
    }

    /**
     * Get all test purchases.
     *
     * @return Map of product ID to purchase data
     */
    public Map<String, PurchaseData> getTestPurchases() {
        return new HashMap<>(testPurchases);
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Format product ID into display name.
     */
    private String formatProductName(String productId) {
        if (productId == null) return "Unknown Product";

        String name = productId.replace("spd_", "")
                .replace("_", " ");

        StringBuilder formatted = new StringBuilder();
        for (String word : name.split(" ")) {
            if (formatted.length() > 0) formatted.append(" ");
            if (!word.isEmpty()) {
                formatted.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    formatted.append(word.substring(1));
                }
            }
        }

        return formatted.toString();
    }

    /**
     * Get product description.
     */
    private String getProductDescription(String productId) {
        if (productId == null) return "";

        if (productId.contains("premium_unlock")) {
            return "Unlock all premium features permanently";
        } else if (productId.contains("creator")) {
            return "Tools for creating and publishing mods";
        } else if (productId.contains("cosmetic")) {
            return "Exclusive visual customization options";
        } else if (productId.contains("supporter")) {
            return "Support the development of the game";
        } else if (productId.contains("tip")) {
            return "Leave a tip for the developers";
        } else if (productId.contains("premium_monthly") || productId.contains("premium_yearly")) {
            return "Premium subscription with all features";
        }

        return "Game enhancement";
    }

    /**
     * Format price from cents.
     */
    private String formatPrice(long cents) {
        return String.format("$%d.%02d", cents / 100, cents % 100);
    }
}
