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

package com.shatteredpixel.shatteredpixeldungeon.android;

import android.app.Activity;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.AcknowledgePurchaseResponseListener;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.ConsumeResponseListener;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.ProductDetailsResponseListener;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesResponseListener;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android-specific implementation of PlatformPurchaseHandler using Google Play Billing Library v6+.
 * Handles all purchase-related operations on Android devices including:
 * - BillingClient connection management with automatic reconnection
 * - Product details queries for both in-app products and subscriptions
 * - Purchase flow initiation and result handling
 * - Purchase acknowledgement (required by Google Play)
 * - Consumable purchase consumption
 * - Purchase restoration for previous purchases
 *
 * INTEGRATION NOTES:
 * - This class must be initialized with an Activity context
 * - PurchasesUpdatedListener handles all purchase updates asynchronously
 * - All purchases must be acknowledged within 3 days or they will be refunded
 * - Consumable purchases must be consumed to allow repurchase
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class AndroidPurchaseHandler implements PurchaseManager.PlatformPurchaseHandler {

    private static final String TAG = "AndroidPurchaseHandler";

    // ==================== CONSTANTS ====================

    /** Maximum connection retries before giving up */
    private static final int MAX_CONNECTION_RETRIES = 3;

    /** Delay between connection retries (milliseconds) */
    private static final long RETRY_DELAY_MS = 2000;

    /** Response code for successful operations */
    private static final int BILLING_OK = BillingClient.BillingResponseCode.OK;

    // ==================== INSTANCE FIELDS ====================

    /** Activity context for launching billing flows */
    private final Activity activity;

    /** Google Play Billing client instance */
    private BillingClient billingClient;

    /** Whether billing client is connected and ready */
    private volatile boolean billingReady = false;

    /** Current connection retry count */
    private int connectionRetries = 0;

    /** Executor for background operations */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Cached product details from Play Store */
    private final Map<String, ProductDetails> productDetailsCache = new ConcurrentHashMap<>();

    /** Pending purchase callback (only one purchase flow at a time) */
    private volatile PurchaseManager.PurchaseCallback pendingPurchaseCallback;

    /** Pending product ID for current purchase flow */
    private volatile String pendingProductId;

    /** Initialization callbacks */
    private Runnable onReadyCallback;
    private Runnable onErrorCallback;

    /** Connection state listener for external monitoring */
    private ConnectionStateListener connectionStateListener;

    // ==================== LISTENER INTERFACES ====================

    /**
     * Listener for billing connection state changes.
     */
    public interface ConnectionStateListener {
        void onConnected();
        void onDisconnected();
        void onConnectionFailed(int responseCode, String message);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new AndroidPurchaseHandler.
     *
     * @param activity The activity context for launching billing flows
     */
    public AndroidPurchaseHandler(@NonNull Activity activity) {
        this.activity = activity;
        initializeBillingClient();
    }

    /**
     * Initialize the BillingClient instance.
     */
    private void initializeBillingClient() {
        billingClient = BillingClient.newBuilder(activity)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases()
                .build();
    }

    // ==================== PURCHASES UPDATED LISTENER ====================

    /**
     * Listener for purchase updates from Google Play.
     * Called when a purchase flow completes, fails, or is cancelled.
     */
    private final PurchasesUpdatedListener purchasesUpdatedListener = new PurchasesUpdatedListener() {
        @Override
        public void onPurchasesUpdated(@NonNull BillingResult billingResult,
                                       @Nullable List<Purchase> purchases) {
            int responseCode = billingResult.getResponseCode();

            Log.d(TAG, "onPurchasesUpdated: responseCode=" + responseCode);

            if (responseCode == BILLING_OK && purchases != null) {
                // Process successful purchases
                for (Purchase purchase : purchases) {
                    handlePurchase(purchase);
                }
            } else if (responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
                // User cancelled the purchase
                Log.d(TAG, "User cancelled purchase");
                notifyPurchaseCancelled();
            } else {
                // Purchase failed
                String errorMessage = getErrorMessage(responseCode, billingResult.getDebugMessage());
                Log.e(TAG, "Purchase failed: " + errorMessage);
                notifyPurchaseError(responseCode, errorMessage);
            }
        }
    };

    // ==================== PLATFORM PURCHASE HANDLER IMPLEMENTATION ====================

    @Override
    public void initialize(Runnable onReady, Runnable onError) {
        this.onReadyCallback = onReady;
        this.onErrorCallback = onError;
        startConnection();
    }

    @Override
    public void queryProducts(List<String> productIds, PurchaseManager.ProductQueryCallback callback) {
        if (!billingReady) {
            callback.onError("Billing not connected");
            return;
        }

        executor.execute(() -> {
            try {
                // Query both in-app products and subscriptions
                queryInAppProducts(productIds, new ProductDetailsResponseListener() {
                    @Override
                    public void onProductDetailsResponse(@NonNull BillingResult billingResult,
                                                         @NonNull List<ProductDetails> productDetailsList) {
                        if (billingResult.getResponseCode() == BILLING_OK) {
                            // Cache product details
                            for (ProductDetails details : productDetailsList) {
                                productDetailsCache.put(details.getProductId(), details);
                            }

                            // Query subscriptions
                            querySubscriptions(productIds, new ProductDetailsResponseListener() {
                                @Override
                                public void onProductDetailsResponse(@NonNull BillingResult subResult,
                                                                     @NonNull List<ProductDetails> subDetailsList) {
                                    if (subResult.getResponseCode() == BILLING_OK) {
                                        // Cache subscription details
                                        for (ProductDetails details : subDetailsList) {
                                            productDetailsCache.put(details.getProductId(), details);
                                        }
                                    }

                                    // Convert to ProductInfo list
                                    List<PurchaseManager.ProductInfo> products = convertToProductInfo(productIds);
                                    callback.onSuccess(products);
                                }
                            });
                        } else {
                            callback.onError("Failed to query products: " +
                                    billingResult.getDebugMessage());
                        }
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error querying products", e);
                callback.onError("Query error: " + e.getMessage());
            }
        });
    }

    @Override
    public void launchPurchaseFlow(String productId, PurchaseManager.PurchaseCallback callback) {
        if (!billingReady) {
            callback.onError(-1, "Billing not connected");
            return;
        }

        ProductDetails productDetails = productDetailsCache.get(productId);
        if (productDetails == null) {
            callback.onError(-2, "Product not found: " + productId);
            return;
        }

        // Store pending callback
        pendingPurchaseCallback = callback;
        pendingProductId = productId;

        // Build purchase flow params
        List<BillingFlowParams.ProductDetailsParams> productDetailsParamsList = new ArrayList<>();

        BillingFlowParams.ProductDetailsParams.Builder paramsBuilder =
                BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails);

        // For subscriptions, we need to specify an offer token
        if (productDetails.getSubscriptionOfferDetails() != null &&
                !productDetails.getSubscriptionOfferDetails().isEmpty()) {
            String offerToken = productDetails.getSubscriptionOfferDetails().get(0).getOfferToken();
            paramsBuilder.setOfferToken(offerToken);
        }

        productDetailsParamsList.add(paramsBuilder.build());

        BillingFlowParams billingFlowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(productDetailsParamsList)
                .build();

        // Launch the billing flow
        activity.runOnUiThread(() -> {
            BillingResult result = billingClient.launchBillingFlow(activity, billingFlowParams);
            if (result.getResponseCode() != BILLING_OK) {
                String errorMessage = getErrorMessage(result.getResponseCode(), result.getDebugMessage());
                Log.e(TAG, "Failed to launch billing flow: " + errorMessage);
                notifyPurchaseError(result.getResponseCode(), errorMessage);
            }
        });
    }

    @Override
    public void queryPurchases(PurchaseManager.RestoreCallback callback) {
        if (!billingReady) {
            callback.onError("Billing not connected");
            return;
        }

        executor.execute(() -> {
            List<PurchaseManager.PurchaseData> allPurchases = new ArrayList<>();

            // Query in-app purchases
            queryInAppPurchases(new PurchasesResponseListener() {
                @Override
                public void onQueryPurchasesResponse(@NonNull BillingResult billingResult,
                                                     @NonNull List<Purchase> purchases) {
                    if (billingResult.getResponseCode() == BILLING_OK) {
                        for (Purchase purchase : purchases) {
                            PurchaseManager.PurchaseData data = convertToPurchaseData(purchase);
                            if (data != null) {
                                allPurchases.add(data);
                            }
                        }
                    }

                    // Query subscriptions
                    querySubscriptionPurchases(new PurchasesResponseListener() {
                        @Override
                        public void onQueryPurchasesResponse(@NonNull BillingResult subResult,
                                                             @NonNull List<Purchase> subPurchases) {
                            if (subResult.getResponseCode() == BILLING_OK) {
                                for (Purchase purchase : subPurchases) {
                                    PurchaseManager.PurchaseData data = convertToPurchaseData(purchase);
                                    if (data != null) {
                                        data.isSubscription = true;
                                        allPurchases.add(data);
                                    }
                                }
                            }

                            callback.onSuccess(allPurchases);
                        }
                    });
                }
            });
        });
    }

    @Override
    public void acknowledgePurchase(String purchaseToken, Runnable onSuccess, Runnable onError) {
        if (!billingReady) {
            if (onError != null) onError.run();
            return;
        }

        AcknowledgePurchaseParams params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build();

        billingClient.acknowledgePurchase(params, new AcknowledgePurchaseResponseListener() {
            @Override
            public void onAcknowledgePurchaseResponse(@NonNull BillingResult billingResult) {
                if (billingResult.getResponseCode() == BILLING_OK) {
                    Log.d(TAG, "Purchase acknowledged successfully");
                    if (onSuccess != null) onSuccess.run();
                } else {
                    Log.e(TAG, "Failed to acknowledge purchase: " + billingResult.getDebugMessage());
                    if (onError != null) onError.run();
                }
            }
        });
    }

    @Override
    public void consumePurchase(String purchaseToken, Runnable onSuccess, Runnable onError) {
        if (!billingReady) {
            if (onError != null) onError.run();
            return;
        }

        ConsumeParams consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchaseToken)
                .build();

        billingClient.consumeAsync(consumeParams, new ConsumeResponseListener() {
            @Override
            public void onConsumeResponse(@NonNull BillingResult billingResult,
                                          @NonNull String purchaseToken) {
                if (billingResult.getResponseCode() == BILLING_OK) {
                    Log.d(TAG, "Purchase consumed successfully");
                    if (onSuccess != null) onSuccess.run();
                } else {
                    Log.e(TAG, "Failed to consume purchase: " + billingResult.getDebugMessage());
                    if (onError != null) onError.run();
                }
            }
        });
    }

    @Override
    public boolean isBillingSupported() {
        return billingReady;
    }

    @Override
    public void release() {
        Log.d(TAG, "Releasing billing client");

        if (billingClient != null && billingClient.isReady()) {
            billingClient.endConnection();
        }

        billingReady = false;
        productDetailsCache.clear();
        pendingPurchaseCallback = null;
        pendingProductId = null;

        executor.shutdown();
    }

    // ==================== CONNECTION MANAGEMENT ====================

    /**
     * Start connection to Google Play Billing service.
     */
    private void startConnection() {
        Log.d(TAG, "Starting billing connection (attempt " + (connectionRetries + 1) + ")");

        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(@NonNull BillingResult billingResult) {
                if (billingResult.getResponseCode() == BILLING_OK) {
                    Log.d(TAG, "Billing client connected");
                    billingReady = true;
                    connectionRetries = 0;

                    if (connectionStateListener != null) {
                        connectionStateListener.onConnected();
                    }

                    if (onReadyCallback != null) {
                        onReadyCallback.run();
                    }
                } else {
                    Log.e(TAG, "Billing setup failed: " + billingResult.getDebugMessage());
                    handleConnectionFailure(billingResult.getResponseCode(),
                            billingResult.getDebugMessage());
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Log.w(TAG, "Billing service disconnected");
                billingReady = false;

                if (connectionStateListener != null) {
                    connectionStateListener.onDisconnected();
                }

                // Attempt to reconnect
                retryConnection();
            }
        });
    }

    /**
     * Handle connection failure with retry logic.
     */
    private void handleConnectionFailure(int responseCode, String message) {
        billingReady = false;

        if (connectionStateListener != null) {
            connectionStateListener.onConnectionFailed(responseCode, message);
        }

        if (connectionRetries < MAX_CONNECTION_RETRIES) {
            retryConnection();
        } else {
            Log.e(TAG, "Max connection retries reached");
            if (onErrorCallback != null) {
                onErrorCallback.run();
            }
        }
    }

    /**
     * Retry connection after delay.
     */
    private void retryConnection() {
        connectionRetries++;

        executor.execute(() -> {
            try {
                Thread.sleep(RETRY_DELAY_MS * connectionRetries);
                startConnection();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.e(TAG, "Connection retry interrupted");
            }
        });
    }

    // ==================== PRODUCT QUERIES ====================

    /**
     * Query in-app product details.
     */
    private void queryInAppProducts(List<String> productIds, ProductDetailsResponseListener listener) {
        List<QueryProductDetailsParams.Product> productList = new ArrayList<>();

        for (String productId : productIds) {
            if (!PurchaseManager.Products.isSubscription(productId)) {
                productList.add(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(productId)
                                .setProductType(BillingClient.ProductType.INAPP)
                                .build()
                );
            }
        }

        if (productList.isEmpty()) {
            listener.onProductDetailsResponse(
                    BillingResult.newBuilder().setResponseCode(BILLING_OK).build(),
                    new ArrayList<>()
            );
            return;
        }

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build();

        billingClient.queryProductDetailsAsync(params, listener);
    }

    /**
     * Query subscription product details.
     */
    private void querySubscriptions(List<String> productIds, ProductDetailsResponseListener listener) {
        List<QueryProductDetailsParams.Product> productList = new ArrayList<>();

        for (String productId : productIds) {
            if (PurchaseManager.Products.isSubscription(productId)) {
                productList.add(
                        QueryProductDetailsParams.Product.newBuilder()
                                .setProductId(productId)
                                .setProductType(BillingClient.ProductType.SUBS)
                                .build()
                );
            }
        }

        if (productList.isEmpty()) {
            listener.onProductDetailsResponse(
                    BillingResult.newBuilder().setResponseCode(BILLING_OK).build(),
                    new ArrayList<>()
            );
            return;
        }

        QueryProductDetailsParams params = QueryProductDetailsParams.newBuilder()
                .setProductList(productList)
                .build();

        billingClient.queryProductDetailsAsync(params, listener);
    }

    // ==================== PURCHASE QUERIES ====================

    /**
     * Query existing in-app purchases.
     */
    private void queryInAppPurchases(PurchasesResponseListener listener) {
        QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build();

        billingClient.queryPurchasesAsync(params, listener);
    }

    /**
     * Query existing subscription purchases.
     */
    private void querySubscriptionPurchases(PurchasesResponseListener listener) {
        QueryPurchasesParams params = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build();

        billingClient.queryPurchasesAsync(params, listener);
    }

    // ==================== PURCHASE HANDLING ====================

    /**
     * Handle a completed purchase.
     */
    private void handlePurchase(Purchase purchase) {
        Log.d(TAG, "Handling purchase: " + purchase.getOrderId());

        int purchaseState = purchase.getPurchaseState();

        if (purchaseState == Purchase.PurchaseState.PURCHASED) {
            // Create purchase data
            PurchaseManager.PurchaseData purchaseData = convertToPurchaseData(purchase);

            if (purchaseData != null) {
                // Notify callback
                notifyPurchaseSuccess(purchaseData);

                // Check if this is a consumable and needs consumption
                for (String productId : purchase.getProducts()) {
                    if (PurchaseManager.Products.isConsumable(productId)) {
                        consumePurchase(purchase.getPurchaseToken(), null, null);
                        break;
                    }
                }
            }
        } else if (purchaseState == Purchase.PurchaseState.PENDING) {
            Log.d(TAG, "Purchase is pending");
            // Handle pending purchases (e.g., payment methods that require additional steps)
            PurchaseManager.PurchaseData purchaseData = convertToPurchaseData(purchase);
            if (purchaseData != null) {
                purchaseData.state = PurchaseManager.PurchaseState.PENDING;
                notifyPurchaseSuccess(purchaseData);
            }
        }
    }

    // ==================== CONVERSION UTILITIES ====================

    /**
     * Convert ProductDetails to ProductInfo list.
     */
    private List<PurchaseManager.ProductInfo> convertToProductInfo(List<String> productIds) {
        List<PurchaseManager.ProductInfo> products = new ArrayList<>();

        for (String productId : productIds) {
            ProductDetails details = productDetailsCache.get(productId);
            if (details != null) {
                PurchaseManager.ProductInfo info = new PurchaseManager.ProductInfo();
                info.productId = details.getProductId();
                info.name = details.getName();
                info.description = details.getDescription();

                // Get pricing info
                if (details.getOneTimePurchaseOfferDetails() != null) {
                    ProductDetails.OneTimePurchaseOfferDetails offer =
                            details.getOneTimePurchaseOfferDetails();
                    info.price = offer.getFormattedPrice();
                    info.currencyCode = offer.getPriceCurrencyCode();
                    info.priceAmountMicros = offer.getPriceAmountMicros();
                    info.type = PurchaseManager.Products.isConsumable(productId) ?
                            PurchaseManager.ProductType.CONSUMABLE :
                            PurchaseManager.ProductType.ONE_TIME;
                } else if (details.getSubscriptionOfferDetails() != null &&
                        !details.getSubscriptionOfferDetails().isEmpty()) {
                    ProductDetails.SubscriptionOfferDetails subOffer =
                            details.getSubscriptionOfferDetails().get(0);
                    if (!subOffer.getPricingPhases().getPricingPhaseList().isEmpty()) {
                        ProductDetails.PricingPhase phase =
                                subOffer.getPricingPhases().getPricingPhaseList().get(0);
                        info.price = phase.getFormattedPrice();
                        info.currencyCode = phase.getPriceCurrencyCode();
                        info.priceAmountMicros = phase.getPriceAmountMicros();
                        info.subscriptionPeriod = phase.getBillingPeriod();
                    }
                    info.type = PurchaseManager.ProductType.SUBSCRIPTION;
                }

                products.add(info);
            }
        }

        return products;
    }

    /**
     * Convert Purchase to PurchaseData.
     */
    private PurchaseManager.PurchaseData convertToPurchaseData(Purchase purchase) {
        if (purchase == null) return null;

        PurchaseManager.PurchaseData data = new PurchaseManager.PurchaseData();
        data.purchaseId = purchase.getOrderId();
        data.orderId = purchase.getOrderId();
        data.purchaseToken = purchase.getPurchaseToken();
        data.purchaseTime = purchase.getPurchaseTime();
        data.isAcknowledged = purchase.isAcknowledged();
        data.signature = purchase.getSignature();
        data.originalJson = purchase.getOriginalJson();

        // Get product ID (purchases can have multiple products)
        if (!purchase.getProducts().isEmpty()) {
            data.productId = purchase.getProducts().get(0);
        }

        // Set state based on purchase state
        switch (purchase.getPurchaseState()) {
            case Purchase.PurchaseState.PURCHASED:
                data.state = PurchaseManager.PurchaseState.COMPLETED;
                break;
            case Purchase.PurchaseState.PENDING:
                data.state = PurchaseManager.PurchaseState.PENDING;
                break;
            default:
                data.state = PurchaseManager.PurchaseState.FAILED;
                break;
        }

        return data;
    }

    // ==================== CALLBACK NOTIFICATION ====================

    /**
     * Notify pending callback of successful purchase.
     */
    private void notifyPurchaseSuccess(PurchaseManager.PurchaseData data) {
        PurchaseManager.PurchaseCallback callback = pendingPurchaseCallback;
        pendingPurchaseCallback = null;
        pendingProductId = null;

        if (callback != null) {
            callback.onSuccess(data);
        }
    }

    /**
     * Notify pending callback of purchase cancellation.
     */
    private void notifyPurchaseCancelled() {
        PurchaseManager.PurchaseCallback callback = pendingPurchaseCallback;
        pendingPurchaseCallback = null;
        pendingProductId = null;

        if (callback != null) {
            callback.onCanceled();
        }
    }

    /**
     * Notify pending callback of purchase error.
     */
    private void notifyPurchaseError(int errorCode, String message) {
        PurchaseManager.PurchaseCallback callback = pendingPurchaseCallback;
        pendingPurchaseCallback = null;
        pendingProductId = null;

        if (callback != null) {
            callback.onError(errorCode, message);
        }
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Get human-readable error message for billing response code.
     */
    private String getErrorMessage(int responseCode, String debugMessage) {
        String message;
        switch (responseCode) {
            case BillingClient.BillingResponseCode.SERVICE_TIMEOUT:
                message = "Service timeout";
                break;
            case BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED:
                message = "Feature not supported";
                break;
            case BillingClient.BillingResponseCode.SERVICE_DISCONNECTED:
                message = "Service disconnected";
                break;
            case BillingClient.BillingResponseCode.USER_CANCELED:
                message = "User cancelled";
                break;
            case BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE:
                message = "Service unavailable";
                break;
            case BillingClient.BillingResponseCode.BILLING_UNAVAILABLE:
                message = "Billing unavailable";
                break;
            case BillingClient.BillingResponseCode.ITEM_UNAVAILABLE:
                message = "Item unavailable";
                break;
            case BillingClient.BillingResponseCode.DEVELOPER_ERROR:
                message = "Developer error";
                break;
            case BillingClient.BillingResponseCode.ERROR:
                message = "General error";
                break;
            case BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED:
                message = "Item already owned";
                break;
            case BillingClient.BillingResponseCode.ITEM_NOT_OWNED:
                message = "Item not owned";
                break;
            case BillingClient.BillingResponseCode.NETWORK_ERROR:
                message = "Network error";
                break;
            default:
                message = "Unknown error (code " + responseCode + ")";
                break;
        }

        if (debugMessage != null && !debugMessage.isEmpty()) {
            message += ": " + debugMessage;
        }

        return message;
    }

    /**
     * Set connection state listener for external monitoring.
     *
     * @param listener The listener to set
     */
    public void setConnectionStateListener(ConnectionStateListener listener) {
        this.connectionStateListener = listener;
    }

    /**
     * Get cached product details.
     *
     * @param productId The product ID
     * @return The ProductDetails or null if not cached
     */
    public ProductDetails getCachedProductDetails(String productId) {
        return productDetailsCache.get(productId);
    }

    /**
     * Check if a product is cached.
     *
     * @param productId The product ID
     * @return true if product details are cached
     */
    public boolean isProductCached(String productId) {
        return productDetailsCache.containsKey(productId);
    }

    /**
     * Force reconnection to billing service.
     */
    public void reconnect() {
        if (!billingReady) {
            connectionRetries = 0;
            startConnection();
        }
    }
}
