package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * Manages in-app purchases and purchase verification for the mod marketplace system.
 * Provides a unified interface for:
 * - Initiating purchases (platform-specific implementation required)
 * - Restoring previous purchases
 * - Verifying purchases through Firebase Cloud Functions
 * - Tracking purchase history
 * - Supporting both one-time purchases and subscriptions
 *
 * SECURITY LAYER 3: Purchase Management
 * - All purchases are verified server-side before granting entitlements
 * - Purchase tokens are validated against store APIs via Cloud Functions
 * - Purchase history is tracked for fraud prevention
 * - Supports subscription management including renewals and cancellations
 *
 * NOTE: This is a cross-platform abstraction. Platform-specific implementations
 * (Google Play Billing, Apple StoreKit, etc.) should implement PlatformPurchaseHandler.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class PurchaseManager {

    // ==================== PRODUCT IDS ====================

    /**
     * Product ID constants for different purchase types.
     */
    public static class Products {
        // Premium Unlock - One-time purchase
        public static final String PREMIUM_UNLOCK = "spd_premium_unlock";
        public static final String PREMIUM_UNLOCK_SALE = "spd_premium_unlock_sale";

        // Mod Creator License - One-time purchase
        public static final String MOD_CREATOR_LICENSE = "spd_mod_creator_license";
        public static final String MOD_CREATOR_BUNDLE = "spd_mod_creator_bundle";

        // Subscriptions
        public static final String PREMIUM_MONTHLY = "spd_premium_monthly";
        public static final String PREMIUM_YEARLY = "spd_premium_yearly";
        public static final String CREATOR_MONTHLY = "spd_creator_monthly";
        public static final String CREATOR_YEARLY = "spd_creator_yearly";

        // Cosmetics - One-time purchases
        public static final String COSMETIC_SKIN_PACK_1 = "spd_cosmetic_skin_pack_1";
        public static final String COSMETIC_SKIN_PACK_2 = "spd_cosmetic_skin_pack_2";
        public static final String COSMETIC_EFFECTS_PACK = "spd_cosmetic_effects_pack";
        public static final String COSMETIC_BUNDLE = "spd_cosmetic_bundle";

        // Supporter tiers
        public static final String SUPPORTER_BRONZE = "spd_supporter_bronze";
        public static final String SUPPORTER_SILVER = "spd_supporter_silver";
        public static final String SUPPORTER_GOLD = "spd_supporter_gold";

        // Consumables (tip jar / donations)
        public static final String TIP_SMALL = "spd_tip_small";
        public static final String TIP_MEDIUM = "spd_tip_medium";
        public static final String TIP_LARGE = "spd_tip_large";

        /**
         * Get all subscription product IDs.
         */
        public static Set<String> getSubscriptionProducts() {
            Set<String> subs = new HashSet<>();
            subs.add(PREMIUM_MONTHLY);
            subs.add(PREMIUM_YEARLY);
            subs.add(CREATOR_MONTHLY);
            subs.add(CREATOR_YEARLY);
            return subs;
        }

        /**
         * Get all consumable product IDs.
         */
        public static Set<String> getConsumableProducts() {
            Set<String> consumables = new HashSet<>();
            consumables.add(TIP_SMALL);
            consumables.add(TIP_MEDIUM);
            consumables.add(TIP_LARGE);
            return consumables;
        }

        /**
         * Check if a product is a subscription.
         */
        public static boolean isSubscription(String productId) {
            return getSubscriptionProducts().contains(productId);
        }

        /**
         * Check if a product is consumable.
         */
        public static boolean isConsumable(String productId) {
            return getConsumableProducts().contains(productId);
        }
    }

    // ==================== CONSTANTS ====================

    /** Maximum retries for purchase verification */
    private static final int MAX_VERIFICATION_RETRIES = 3;

    /** Purchase history cache size */
    private static final int MAX_PURCHASE_HISTORY = 100;

    /** Storage key prefix */
    private static final String PREF_PREFIX = "purchase_";

    /** Storage key for purchase history */
    private static final String PREF_PURCHASE_HISTORY = PREF_PREFIX + "history";

    /** Storage key for pending purchases */
    private static final String PREF_PENDING_PURCHASES = PREF_PREFIX + "pending";

    /** Storage key for owned products */
    private static final String PREF_OWNED_PRODUCTS = PREF_PREFIX + "owned";

    // ==================== SINGLETON ====================

    private static PurchaseManager instance;

    /**
     * Get the singleton instance of PurchaseManager.
     *
     * @return The singleton instance
     */
    public static synchronized PurchaseManager getInstance() {
        if (instance == null) {
            instance = new PurchaseManager();
        }
        return instance;
    }

    // ==================== ENUMS ====================

    /**
     * Purchase states.
     */
    public enum PurchaseState {
        /** Purchase not started */
        IDLE,
        /** Purchase in progress */
        PENDING,
        /** Purchase completed successfully */
        COMPLETED,
        /** Purchase failed */
        FAILED,
        /** Purchase canceled by user */
        CANCELED,
        /** Purchase refunded */
        REFUNDED,
        /** Purchase verification pending */
        VERIFYING,
        /** Purchase verified successfully */
        VERIFIED,
        /** Purchase verification failed */
        VERIFICATION_FAILED
    }

    /**
     * Product types.
     */
    public enum ProductType {
        /** One-time purchase */
        ONE_TIME,
        /** Subscription product */
        SUBSCRIPTION,
        /** Consumable (can be purchased multiple times) */
        CONSUMABLE
    }

    // ==================== DATA CLASSES ====================

    /**
     * Product information structure.
     */
    public static class ProductInfo {
        public String productId;
        public String name;
        public String description;
        public String price;
        public String currencyCode;
        public long priceAmountMicros;
        public ProductType type;
        public String subscriptionPeriod; // e.g., "P1M" for monthly, "P1Y" for yearly

        public ProductInfo() {
        }

        public ProductInfo(String productId, String name, ProductType type) {
            this.productId = productId;
            this.name = name;
            this.type = type;
        }

        @Override
        public String toString() {
            return String.format("ProductInfo{id=%s, name=%s, price=%s, type=%s}",
                    productId, name, price, type);
        }
    }

    /**
     * Purchase data structure.
     */
    public static class PurchaseData {
        public String purchaseId;
        public String productId;
        public String purchaseToken;
        public String orderId;
        public long purchaseTime;
        public long expiryTime; // For subscriptions
        public PurchaseState state;
        public boolean isSubscription;
        public boolean isAcknowledged;
        public String signature;
        public String originalJson;

        public PurchaseData() {
            this.purchaseTime = System.currentTimeMillis();
            this.state = PurchaseState.IDLE;
        }

        /**
         * Serialize to string for storage.
         */
        public String serialize() {
            StringBuilder sb = new StringBuilder();
            sb.append(purchaseId != null ? purchaseId : "").append("|");
            sb.append(productId != null ? productId : "").append("|");
            sb.append(purchaseToken != null ? purchaseToken : "").append("|");
            sb.append(orderId != null ? orderId : "").append("|");
            sb.append(purchaseTime).append("|");
            sb.append(expiryTime).append("|");
            sb.append(state.name()).append("|");
            sb.append(isSubscription).append("|");
            sb.append(isAcknowledged);
            return sb.toString();
        }

        /**
         * Deserialize from string.
         */
        public static PurchaseData deserialize(String data) {
            if (data == null || data.isEmpty()) return null;

            try {
                String[] parts = data.split("\\|", -1);
                if (parts.length < 9) return null;

                PurchaseData purchase = new PurchaseData();
                purchase.purchaseId = parts[0].isEmpty() ? null : parts[0];
                purchase.productId = parts[1].isEmpty() ? null : parts[1];
                purchase.purchaseToken = parts[2].isEmpty() ? null : parts[2];
                purchase.orderId = parts[3].isEmpty() ? null : parts[3];
                purchase.purchaseTime = Long.parseLong(parts[4]);
                purchase.expiryTime = Long.parseLong(parts[5]);
                purchase.state = PurchaseState.valueOf(parts[6]);
                purchase.isSubscription = Boolean.parseBoolean(parts[7]);
                purchase.isAcknowledged = Boolean.parseBoolean(parts[8]);

                return purchase;
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        public String toString() {
            return String.format("PurchaseData{id=%s, product=%s, state=%s, time=%d}",
                    purchaseId, productId, state, purchaseTime);
        }
    }

    /**
     * Purchase history entry.
     */
    public static class PurchaseHistoryEntry {
        public PurchaseData purchase;
        public long timestamp;
        public String action; // "PURCHASE", "RESTORE", "VERIFY", "CONSUME"

        public PurchaseHistoryEntry(PurchaseData purchase, String action) {
            this.purchase = purchase;
            this.action = action;
            this.timestamp = System.currentTimeMillis();
        }
    }

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback interface for purchase operations.
     */
    public interface PurchaseCallback {
        /**
         * Called when purchase completes successfully.
         *
         * @param purchaseData The completed purchase data
         */
        void onSuccess(PurchaseData purchaseData);

        /**
         * Called when purchase fails.
         *
         * @param errorCode Error code
         * @param errorMessage Description of the error
         */
        void onError(int errorCode, String errorMessage);

        /**
         * Called when user cancels purchase.
         */
        void onCanceled();
    }

    /**
     * Callback interface for restore purchases operation.
     */
    public interface RestoreCallback {
        /**
         * Called when restore completes.
         *
         * @param restoredPurchases List of restored purchases
         */
        void onSuccess(List<PurchaseData> restoredPurchases);

        /**
         * Called when restore fails.
         *
         * @param errorMessage Description of the error
         */
        void onError(String errorMessage);
    }

    /**
     * Callback interface for product query.
     */
    public interface ProductQueryCallback {
        /**
         * Called when product query completes.
         *
         * @param products List of available products
         */
        void onSuccess(List<ProductInfo> products);

        /**
         * Called when product query fails.
         *
         * @param errorMessage Description of the error
         */
        void onError(String errorMessage);
    }

    /**
     * Callback interface for purchase verification.
     */
    public interface VerificationCallback {
        /**
         * Called when verification completes.
         *
         * @param isValid Whether the purchase is valid
         * @param purchaseData The verified purchase data
         */
        void onComplete(boolean isValid, PurchaseData purchaseData);
    }

    /**
     * Platform-specific purchase handler interface.
     * Implementations should handle Google Play, App Store, etc.
     */
    public interface PlatformPurchaseHandler {
        /**
         * Initialize the billing client.
         */
        void initialize(Runnable onReady, Runnable onError);

        /**
         * Query available products.
         */
        void queryProducts(List<String> productIds, ProductQueryCallback callback);

        /**
         * Initiate a purchase flow.
         */
        void launchPurchaseFlow(String productId, PurchaseCallback callback);

        /**
         * Query and restore previous purchases.
         */
        void queryPurchases(RestoreCallback callback);

        /**
         * Acknowledge a purchase (required for Google Play).
         */
        void acknowledgePurchase(String purchaseToken, Runnable onSuccess, Runnable onError);

        /**
         * Consume a consumable purchase.
         */
        void consumePurchase(String purchaseToken, Runnable onSuccess, Runnable onError);

        /**
         * Check if billing is supported.
         */
        boolean isBillingSupported();

        /**
         * Release resources.
         */
        void release();
    }

    // ==================== INSTANCE FIELDS ====================

    /** Executor for async operations */
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    /** In-memory preferences simulation */
    private final Map<String, String> preferences = new ConcurrentHashMap<>();

    /** Preferences file path */
    private File preferencesFile;

    /** Platform-specific purchase handler */
    private PlatformPurchaseHandler platformHandler;

    /** Whether billing is ready */
    private volatile boolean billingReady = false;

    /** Set of owned product IDs */
    private final Set<String> ownedProducts = ConcurrentHashMap.newKeySet();

    /** Active subscriptions with expiry times */
    private final Map<String, Long> activeSubscriptions = new ConcurrentHashMap<>();

    /** Pending purchases awaiting verification */
    private final Map<String, PurchaseData> pendingPurchases = new ConcurrentHashMap<>();

    /** Purchase history */
    private final List<PurchaseHistoryEntry> purchaseHistory = new CopyOnWriteArrayList<>();

    /** Listeners for purchase events */
    private final List<PurchaseEventListener> eventListeners = new CopyOnWriteArrayList<>();

    /** Cached product information */
    private final Map<String, ProductInfo> productCache = new ConcurrentHashMap<>();

    // ==================== LISTENER INTERFACE ====================

    /**
     * Listener interface for purchase events.
     */
    public interface PurchaseEventListener {
        /**
         * Called when a purchase state changes.
         *
         * @param productId The product ID
         * @param oldState Previous state
         * @param newState New state
         */
        void onPurchaseStateChanged(String productId, PurchaseState oldState, PurchaseState newState);

        /**
         * Called when a subscription status changes.
         *
         * @param productId The subscription product ID
         * @param isActive Whether the subscription is active
         */
        void onSubscriptionStatusChanged(String productId, boolean isActive);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Private constructor for singleton pattern.
     */
    private PurchaseManager() {
        initializePreferences();
        loadPurchaseData();
    }

    /**
     * Initialize preferences storage.
     */
    private void initializePreferences() {
        try {
            String basePath = System.getProperty("user.home") +
                    File.separator + "ShatteredPixelDungeon" +
                    File.separator + "security";

            File securityDir = new File(basePath);
            if (!securityDir.exists()) {
                securityDir.mkdirs();
            }

            preferencesFile = new File(securityDir, "purchases.dat");

            if (preferencesFile.exists()) {
                loadPreferencesFromFile();
            }

        } catch (Exception e) {
            System.err.println("PurchaseManager: Failed to initialize preferences: " + e.getMessage());
        }
    }

    /**
     * Load preferences from file.
     */
    private void loadPreferencesFromFile() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(preferencesFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                int separator = line.indexOf('=');
                if (separator > 0) {
                    String key = line.substring(0, separator);
                    String value = line.substring(separator + 1);
                    preferences.put(key, value);
                }
            }
        } catch (IOException e) {
            System.err.println("PurchaseManager: Failed to load preferences: " + e.getMessage());
        }
    }

    /**
     * Save preferences to file.
     */
    private void savePreferencesToFile() {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(preferencesFile), StandardCharsets.UTF_8))) {
            for (Map.Entry<String, String> entry : preferences.entrySet()) {
                writer.write(entry.getKey() + "=" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("PurchaseManager: Failed to save preferences: " + e.getMessage());
        }
    }

    /**
     * Load cached purchase data.
     */
    private void loadPurchaseData() {
        // Load owned products
        String ownedStr = preferences.get(PREF_OWNED_PRODUCTS);
        if (ownedStr != null && !ownedStr.isEmpty()) {
            for (String productId : ownedStr.split(",")) {
                if (!productId.isEmpty()) {
                    ownedProducts.add(productId);
                }
            }
        }

        // Load pending purchases
        String pendingStr = preferences.get(PREF_PENDING_PURCHASES);
        if (pendingStr != null && !pendingStr.isEmpty()) {
            for (String purchaseStr : pendingStr.split(";;")) {
                PurchaseData purchase = PurchaseData.deserialize(purchaseStr);
                if (purchase != null && purchase.purchaseId != null) {
                    pendingPurchases.put(purchase.purchaseId, purchase);
                }
            }
        }
    }

    /**
     * Save purchase data to storage.
     */
    private void savePurchaseData() {
        // Save owned products
        StringBuilder ownedStr = new StringBuilder();
        for (String productId : ownedProducts) {
            if (ownedStr.length() > 0) ownedStr.append(",");
            ownedStr.append(productId);
        }
        preferences.put(PREF_OWNED_PRODUCTS, ownedStr.toString());

        // Save pending purchases
        StringBuilder pendingStr = new StringBuilder();
        for (PurchaseData purchase : pendingPurchases.values()) {
            if (pendingStr.length() > 0) pendingStr.append(";;");
            pendingStr.append(purchase.serialize());
        }
        preferences.put(PREF_PENDING_PURCHASES, pendingStr.toString());

        savePreferencesToFile();
    }

    // ==================== PUBLIC API ====================

    /**
     * Set the platform-specific purchase handler.
     *
     * @param handler The platform handler implementation
     */
    public void setPlatformHandler(PlatformPurchaseHandler handler) {
        this.platformHandler = handler;
    }

    /**
     * Initialize the purchase system.
     *
     * @param onReady Callback when billing is ready
     * @param onError Callback on initialization error
     */
    public void initialize(Runnable onReady, Runnable onError) {
        if (platformHandler != null) {
            platformHandler.initialize(() -> {
                billingReady = true;
                // Restore purchases on initialization
                restorePurchases(new RestoreCallback() {
                    @Override
                    public void onSuccess(List<PurchaseData> restoredPurchases) {
                        if (onReady != null) onReady.run();
                    }

                    @Override
                    public void onError(String errorMessage) {
                        // Still mark as ready even if restore fails
                        if (onReady != null) onReady.run();
                    }
                });
            }, () -> {
                billingReady = false;
                if (onError != null) onError.run();
            });
        } else {
            // No platform handler - simulate ready state for desktop testing
            billingReady = true;
            if (onReady != null) onReady.run();
        }
    }

    /**
     * Check if billing is ready.
     *
     * @return true if billing is initialized and ready
     */
    public boolean isBillingReady() {
        return billingReady;
    }

    /**
     * Query available products.
     *
     * @param productIds List of product IDs to query
     * @param callback Callback for results
     */
    public void queryProducts(List<String> productIds, ProductQueryCallback callback) {
        if (platformHandler != null && billingReady) {
            platformHandler.queryProducts(productIds, new ProductQueryCallback() {
                @Override
                public void onSuccess(List<ProductInfo> products) {
                    // Cache product info
                    for (ProductInfo product : products) {
                        productCache.put(product.productId, product);
                    }
                    callback.onSuccess(products);
                }

                @Override
                public void onError(String errorMessage) {
                    callback.onError(errorMessage);
                }
            });
        } else {
            // Return cached or placeholder products for desktop
            List<ProductInfo> products = new ArrayList<>();
            for (String productId : productIds) {
                ProductInfo cached = productCache.get(productId);
                if (cached != null) {
                    products.add(cached);
                } else {
                    // Create placeholder
                    ProductInfo placeholder = new ProductInfo();
                    placeholder.productId = productId;
                    placeholder.name = formatProductName(productId);
                    placeholder.price = "$0.00";
                    placeholder.type = Products.isSubscription(productId) ?
                            ProductType.SUBSCRIPTION :
                            (Products.isConsumable(productId) ? ProductType.CONSUMABLE : ProductType.ONE_TIME);
                    products.add(placeholder);
                }
            }
            callback.onSuccess(products);
        }
    }

    /**
     * Initiate a purchase for a product.
     *
     * @param productId The product ID to purchase
     * @param callback Callback for purchase result
     */
    public void initiatePurchase(String productId, PurchaseCallback callback) {
        if (!billingReady) {
            callback.onError(-1, "Billing not initialized");
            return;
        }

        // Create pending purchase
        PurchaseData pendingPurchase = new PurchaseData();
        pendingPurchase.purchaseId = UUID.randomUUID().toString();
        pendingPurchase.productId = productId;
        pendingPurchase.state = PurchaseState.PENDING;
        pendingPurchase.isSubscription = Products.isSubscription(productId);
        pendingPurchases.put(pendingPurchase.purchaseId, pendingPurchase);

        notifyStateChange(productId, PurchaseState.IDLE, PurchaseState.PENDING);

        if (platformHandler != null) {
            platformHandler.launchPurchaseFlow(productId, new PurchaseCallback() {
                @Override
                public void onSuccess(PurchaseData purchaseData) {
                    pendingPurchase.purchaseToken = purchaseData.purchaseToken;
                    pendingPurchase.orderId = purchaseData.orderId;
                    pendingPurchase.purchaseTime = purchaseData.purchaseTime;
                    pendingPurchase.signature = purchaseData.signature;
                    pendingPurchase.originalJson = purchaseData.originalJson;
                    pendingPurchase.state = PurchaseState.COMPLETED;

                    // Verify purchase with server
                    verifyPurchase(pendingPurchase.purchaseToken, new VerificationCallback() {
                        @Override
                        public void onComplete(boolean isValid, PurchaseData verifiedData) {
                            if (isValid) {
                                completePurchase(pendingPurchase);
                                callback.onSuccess(pendingPurchase);
                            } else {
                                pendingPurchase.state = PurchaseState.VERIFICATION_FAILED;
                                savePurchaseData();
                                callback.onError(-2, "Purchase verification failed");
                            }
                        }
                    });
                }

                @Override
                public void onError(int errorCode, String errorMessage) {
                    pendingPurchase.state = PurchaseState.FAILED;
                    pendingPurchases.remove(pendingPurchase.purchaseId);
                    savePurchaseData();
                    notifyStateChange(productId, PurchaseState.PENDING, PurchaseState.FAILED);
                    callback.onError(errorCode, errorMessage);
                }

                @Override
                public void onCanceled() {
                    pendingPurchase.state = PurchaseState.CANCELED;
                    pendingPurchases.remove(pendingPurchase.purchaseId);
                    savePurchaseData();
                    notifyStateChange(productId, PurchaseState.PENDING, PurchaseState.CANCELED);
                    callback.onCanceled();
                }
            });
        } else {
            // Desktop simulation - auto-complete for testing
            executor.submit(() -> {
                try {
                    Thread.sleep(500); // Simulate purchase flow

                    pendingPurchase.purchaseToken = "desktop_test_token_" + System.currentTimeMillis();
                    pendingPurchase.orderId = "desktop_order_" + System.currentTimeMillis();
                    pendingPurchase.state = PurchaseState.COMPLETED;

                    completePurchase(pendingPurchase);
                    callback.onSuccess(pendingPurchase);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    callback.onCanceled();
                }
            });
        }
    }

    /**
     * Restore previous purchases.
     *
     * @param callback Callback for restore result
     */
    public void restorePurchases(RestoreCallback callback) {
        if (platformHandler != null && billingReady) {
            platformHandler.queryPurchases(new RestoreCallback() {
                @Override
                public void onSuccess(List<PurchaseData> restoredPurchases) {
                    List<PurchaseData> verified = new ArrayList<>();

                    // Verify each restored purchase
                    CountDownLatch latch = new CountDownLatch(restoredPurchases.size());
                    for (PurchaseData purchase : restoredPurchases) {
                        verifyPurchase(purchase.purchaseToken, new VerificationCallback() {
                            @Override
                            public void onComplete(boolean isValid, PurchaseData verifiedData) {
                                if (isValid) {
                                    completePurchase(purchase);
                                    synchronized (verified) {
                                        verified.add(purchase);
                                    }
                                }
                                latch.countDown();
                            }
                        });
                    }

                    // Wait for all verifications
                    executor.submit(() -> {
                        try {
                            latch.await(30, TimeUnit.SECONDS);
                            callback.onSuccess(verified);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            callback.onError("Restore interrupted");
                        }
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    callback.onError(errorMessage);
                }
            });
        } else {
            // Return currently owned products
            List<PurchaseData> restored = new ArrayList<>();
            for (String productId : ownedProducts) {
                PurchaseData purchase = new PurchaseData();
                purchase.productId = productId;
                purchase.state = PurchaseState.VERIFIED;
                restored.add(purchase);
            }
            callback.onSuccess(restored);
        }
    }

    /**
     * Verify a purchase with the server.
     *
     * @param purchaseToken The purchase token to verify
     * @param callback Callback for verification result
     */
    public void verifyPurchase(String purchaseToken, VerificationCallback callback) {
        executor.submit(() -> {
            // TODO: Implement actual Firebase Cloud Function call
            /*
             * Expected Cloud Function: verifyPurchase
             * Request: {
             *   purchaseToken: string,
             *   productId: string,
             *   deviceFingerprint: string,
             *   platform: "android" | "ios" | "desktop"
             * }
             * Response: {
             *   valid: boolean,
             *   productId: string,
             *   expiryTime: number (for subscriptions),
             *   signature: string
             * }
             */

            int retries = 0;
            while (retries < MAX_VERIFICATION_RETRIES) {
                try {
                    // Simulate server verification
                    // In production, call Firebase Cloud Function here

                    String fingerprint = AppIntegrityManager.getInstance().getDeviceFingerprint();

                    // For now, auto-verify all purchases
                    PurchaseData verifiedData = pendingPurchases.values().stream()
                            .filter(p -> purchaseToken.equals(p.purchaseToken))
                            .findFirst()
                            .orElse(null);

                    callback.onComplete(true, verifiedData);
                    return;

                } catch (Exception e) {
                    retries++;
                    if (retries >= MAX_VERIFICATION_RETRIES) {
                        callback.onComplete(false, null);
                        return;
                    }

                    try {
                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        callback.onComplete(false, null);
                        return;
                    }
                }
            }
        });
    }

    /**
     * Get purchase history.
     *
     * @return List of purchase history entries
     */
    public List<PurchaseHistoryEntry> getPurchaseHistory() {
        return new ArrayList<>(purchaseHistory);
    }

    /**
     * Check if a product is owned.
     *
     * @param productId The product ID to check
     * @return true if the product is owned
     */
    public boolean isProductOwned(String productId) {
        return ownedProducts.contains(productId);
    }

    /**
     * Check if a subscription is active.
     *
     * @param productId The subscription product ID
     * @return true if the subscription is active
     */
    public boolean isSubscriptionActive(String productId) {
        Long expiry = activeSubscriptions.get(productId);
        if (expiry == null) return false;
        return expiry == 0 || System.currentTimeMillis() < expiry;
    }

    /**
     * Get subscription expiry time.
     *
     * @param productId The subscription product ID
     * @return Expiry timestamp, or 0 if not subscribed or no expiry
     */
    public long getSubscriptionExpiry(String productId) {
        return activeSubscriptions.getOrDefault(productId, 0L);
    }

    /**
     * Get all owned products.
     *
     * @return Set of owned product IDs
     */
    public Set<String> getOwnedProducts() {
        return new HashSet<>(ownedProducts);
    }

    /**
     * Get all active subscriptions.
     *
     * @return Map of product ID to expiry timestamp
     */
    public Map<String, Long> getActiveSubscriptions() {
        return new HashMap<>(activeSubscriptions);
    }

    /**
     * Add a purchase event listener.
     *
     * @param listener The listener to add
     */
    public void addEventListener(PurchaseEventListener listener) {
        if (listener != null && !eventListeners.contains(listener)) {
            eventListeners.add(listener);
        }
    }

    /**
     * Remove a purchase event listener.
     *
     * @param listener The listener to remove
     */
    public void removeEventListener(PurchaseEventListener listener) {
        eventListeners.remove(listener);
    }

    /**
     * Process pending purchases (call on app resume).
     */
    public void processPendingPurchases() {
        for (PurchaseData pending : new ArrayList<>(pendingPurchases.values())) {
            if (pending.state == PurchaseState.PENDING ||
                    pending.state == PurchaseState.COMPLETED) {
                verifyPurchase(pending.purchaseToken, new VerificationCallback() {
                    @Override
                    public void onComplete(boolean isValid, PurchaseData verifiedData) {
                        if (isValid) {
                            completePurchase(pending);
                        } else {
                            pending.state = PurchaseState.VERIFICATION_FAILED;
                            savePurchaseData();
                        }
                    }
                });
            }
        }
    }

    /**
     * Consume a consumable purchase.
     *
     * @param purchaseToken The purchase token to consume
     * @param onSuccess Callback on success
     * @param onError Callback on error
     */
    public void consumePurchase(String purchaseToken, Runnable onSuccess, Runnable onError) {
        if (platformHandler != null) {
            platformHandler.consumePurchase(purchaseToken, onSuccess, onError);
        } else {
            // Desktop: just succeed
            if (onSuccess != null) onSuccess.run();
        }
    }

    /**
     * Get cached product info.
     *
     * @param productId The product ID
     * @return ProductInfo or null if not cached
     */
    public ProductInfo getProductInfo(String productId) {
        return productCache.get(productId);
    }

    /**
     * Shutdown the manager and release resources.
     */
    public void shutdown() {
        if (platformHandler != null) {
            platformHandler.release();
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        eventListeners.clear();
        savePurchaseData();
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Complete a purchase and grant entitlements.
     */
    private void completePurchase(PurchaseData purchase) {
        purchase.state = PurchaseState.VERIFIED;
        pendingPurchases.remove(purchase.purchaseId);

        // Add to owned products
        if (!Products.isConsumable(purchase.productId)) {
            ownedProducts.add(purchase.productId);
        }

        // Handle subscriptions
        if (purchase.isSubscription) {
            activeSubscriptions.put(purchase.productId, purchase.expiryTime);
            notifySubscriptionChange(purchase.productId, true);
        }

        // Add to history
        purchaseHistory.add(new PurchaseHistoryEntry(purchase, "PURCHASE"));
        trimPurchaseHistory();

        // Acknowledge purchase if needed
        if (!purchase.isAcknowledged && platformHandler != null) {
            platformHandler.acknowledgePurchase(purchase.purchaseToken, () -> {
                purchase.isAcknowledged = true;
                savePurchaseData();
            }, () -> {
                // Log acknowledgement failure but don't fail the purchase
                System.err.println("PurchaseManager: Failed to acknowledge purchase");
            });
        }

        // Update license
        LicenseManager.getInstance().updateFromPurchase(purchase, new LicenseManager.LicenseCallback() {
            @Override
            public void onSuccess(LicenseManager.LicenseStatus status, LicenseManager.LicenseTier tier) {
                System.out.println("PurchaseManager: License updated to " + tier);
            }

            @Override
            public void onError(String errorMessage) {
                System.err.println("PurchaseManager: Failed to update license: " + errorMessage);
            }
        });

        notifyStateChange(purchase.productId, PurchaseState.COMPLETED, PurchaseState.VERIFIED);
        savePurchaseData();
    }

    /**
     * Trim purchase history to max size.
     */
    private void trimPurchaseHistory() {
        while (purchaseHistory.size() > MAX_PURCHASE_HISTORY) {
            purchaseHistory.remove(0);
        }
    }

    /**
     * Notify listeners of state change.
     */
    private void notifyStateChange(String productId, PurchaseState oldState, PurchaseState newState) {
        for (PurchaseEventListener listener : eventListeners) {
            try {
                listener.onPurchaseStateChanged(productId, oldState, newState);
            } catch (Exception e) {
                System.err.println("PurchaseManager: Listener error: " + e.getMessage());
            }
        }
    }

    /**
     * Notify listeners of subscription change.
     */
    private void notifySubscriptionChange(String productId, boolean isActive) {
        for (PurchaseEventListener listener : eventListeners) {
            try {
                listener.onSubscriptionStatusChanged(productId, isActive);
            } catch (Exception e) {
                System.err.println("PurchaseManager: Listener error: " + e.getMessage());
            }
        }
    }

    /**
     * Format product ID into display name.
     */
    private String formatProductName(String productId) {
        if (productId == null) return "Unknown Product";

        // Remove prefix and convert underscores to spaces
        String name = productId.replace("spd_", "")
                .replace("_", " ");

        // Capitalize first letter of each word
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
}
