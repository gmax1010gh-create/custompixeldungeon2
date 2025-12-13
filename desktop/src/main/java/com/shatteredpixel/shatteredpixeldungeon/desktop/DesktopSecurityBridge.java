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

import com.shatteredpixel.shatteredpixeldungeon.mods.AppIntegrityManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.LicenseManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager;

/**
 * Bridge class for desktop platform security components.
 * Initializes and manages all desktop-specific security handlers:
 * - DesktopPurchaseHandler for purchase operations
 * - DesktopIntegrityChecker for integrity verification
 * - DesktopFirebaseAuth for authentication
 *
 * Provides a single entry point for initializing the security system
 * and supports developer/debug mode for testing.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class DesktopSecurityBridge {

    // ==================== SINGLETON ====================

    private static DesktopSecurityBridge instance;

    /**
     * Get the singleton instance.
     *
     * @return The singleton instance
     */
    public static synchronized DesktopSecurityBridge getInstance() {
        if (instance == null) {
            instance = new DesktopSecurityBridge();
        }
        return instance;
    }

    // ==================== INSTANCE FIELDS ====================

    /** Desktop purchase handler */
    private DesktopPurchaseHandler purchaseHandler;

    /** Desktop integrity checker */
    private DesktopIntegrityChecker integrityChecker;

    /** Desktop Firebase auth */
    private DesktopFirebaseAuth firebaseAuth;

    /** Whether in developer mode */
    private boolean developerMode = false;

    /** Whether initialized */
    private boolean initialized = false;

    /** Firebase API key (set during initialization) */
    private String firebaseApiKey;

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback for initialization result.
     */
    public interface InitCallback {
        /**
         * Called when initialization completes.
         *
         * @param success Whether initialization was successful
         * @param message Status message
         */
        void onComplete(boolean success, String message);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Private constructor for singleton pattern.
     */
    private DesktopSecurityBridge() {
        // Create components but don't initialize yet
        purchaseHandler = new DesktopPurchaseHandler();
        integrityChecker = new DesktopIntegrityChecker();
        firebaseAuth = new DesktopFirebaseAuth();
    }

    // ==================== PUBLIC API ====================

    /**
     * Initialize all desktop security components.
     *
     * @param callback Callback for initialization result
     */
    public void initialize(InitCallback callback) {
        initialize(null, callback);
    }

    /**
     * Initialize all desktop security components with Firebase API key.
     *
     * @param apiKey Firebase API key (optional, can be null for stub mode)
     * @param callback Callback for initialization result
     */
    public void initialize(String apiKey, InitCallback callback) {
        if (initialized) {
            if (callback != null) {
                callback.onComplete(true, "Already initialized");
            }
            return;
        }

        try {
            System.out.println("DesktopSecurityBridge: Initializing security components...");

            // Store API key
            this.firebaseApiKey = apiKey;

            // Initialize Firebase Auth
            if (apiKey != null && !apiKey.isEmpty()) {
                firebaseAuth.setApiKey(apiKey);
            }

            // Initialize Purchase Handler
            purchaseHandler.initialize(
                    () -> {
                        System.out.println("DesktopSecurityBridge: Purchase handler ready");
                    },
                    () -> {
                        System.err.println("DesktopSecurityBridge: Purchase handler failed");
                    }
            );

            // Register purchase handler with core manager
            PurchaseManager.getInstance().setPlatformHandler(purchaseHandler);

            // Run initial integrity check
            DesktopIntegrityChecker.IntegrityResult integrityResult =
                    integrityChecker.getIntegrityReport();
            System.out.println("DesktopSecurityBridge: Integrity check - " + integrityResult);

            // Initialize license manager
            LicenseManager.getInstance().checkLicense(new LicenseManager.LicenseCallback() {
                @Override
                public void onSuccess(LicenseManager.LicenseStatus status, LicenseManager.LicenseTier tier) {
                    System.out.println("DesktopSecurityBridge: License status - " + status + ", tier - " + tier);
                }

                @Override
                public void onError(String errorMessage) {
                    System.err.println("DesktopSecurityBridge: License check error - " + errorMessage);
                }
            });

            // Initialize app integrity manager
            AppIntegrityManager.getInstance().verifyIntegrity(
                    new AppIntegrityManager.IntegrityCallback() {
                        @Override
                        public void onSuccess(AppIntegrityManager.IntegrityStatus status, String details) {
                            System.out.println("DesktopSecurityBridge: App integrity - " + status);
                        }

                        @Override
                        public void onError(AppIntegrityManager.IntegrityStatus status, String errorMessage) {
                            System.err.println("DesktopSecurityBridge: App integrity error - " + errorMessage);
                        }
                    },
                    false
            );

            initialized = true;
            System.out.println("DesktopSecurityBridge: Initialization complete");

            if (callback != null) {
                callback.onComplete(true, "Security components initialized");
            }

        } catch (Exception e) {
            System.err.println("DesktopSecurityBridge: Initialization failed - " + e.getMessage());
            if (callback != null) {
                callback.onComplete(false, "Initialization failed: " + e.getMessage());
            }
        }
    }

    /**
     * Shutdown all security components.
     */
    public void shutdown() {
        System.out.println("DesktopSecurityBridge: Shutting down security components...");

        try {
            // Release purchase handler
            if (purchaseHandler != null) {
                purchaseHandler.release();
            }

            // Shutdown Firebase auth
            if (firebaseAuth != null) {
                firebaseAuth.shutdown();
            }

            // Shutdown core managers
            PurchaseManager.getInstance().shutdown();
            LicenseManager.getInstance().shutdown();
            AppIntegrityManager.getInstance().shutdown();

            initialized = false;
            System.out.println("DesktopSecurityBridge: Shutdown complete");

        } catch (Exception e) {
            System.err.println("DesktopSecurityBridge: Shutdown error - " + e.getMessage());
        }
    }

    /**
     * Enable or disable developer mode.
     * In developer mode:
     * - Purchases are simulated locally
     * - Integrity checks are lenient
     * - Firebase uses stub mode
     *
     * @param enabled true to enable developer mode
     */
    public void setDeveloperMode(boolean enabled) {
        this.developerMode = enabled;

        // Update purchase handler
        if (purchaseHandler != null) {
            purchaseHandler.setDeveloperMode(enabled);
        }

        System.out.println("DesktopSecurityBridge: Developer mode " +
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

    /**
     * Check if initialized.
     *
     * @return true if initialized
     */
    public boolean isInitialized() {
        return initialized;
    }

    // ==================== COMPONENT ACCESSORS ====================

    /**
     * Get the desktop purchase handler.
     *
     * @return DesktopPurchaseHandler instance
     */
    public DesktopPurchaseHandler getPurchaseHandler() {
        return purchaseHandler;
    }

    /**
     * Get the desktop integrity checker.
     *
     * @return DesktopIntegrityChecker instance
     */
    public DesktopIntegrityChecker getIntegrityChecker() {
        return integrityChecker;
    }

    /**
     * Get the desktop Firebase auth handler.
     *
     * @return DesktopFirebaseAuth instance
     */
    public DesktopFirebaseAuth getFirebaseAuth() {
        return firebaseAuth;
    }

    // ==================== CONVENIENCE METHODS ====================

    /**
     * Sign in anonymously using Firebase.
     *
     * @param callback Callback for authentication result
     */
    public void signInAnonymously(DesktopFirebaseAuth.AuthCallback callback) {
        if (firebaseAuth != null) {
            firebaseAuth.signInAnonymously(callback);
        } else {
            callback.onError("Firebase auth not initialized");
        }
    }

    /**
     * Check if currently authenticated.
     *
     * @return true if authenticated
     */
    public boolean isAuthenticated() {
        return firebaseAuth != null && firebaseAuth.isAuthenticated();
    }

    /**
     * Get the current user ID.
     *
     * @return User ID or null if not authenticated
     */
    public String getUserId() {
        return firebaseAuth != null ? firebaseAuth.getUserId() : null;
    }

    /**
     * Run integrity check.
     *
     * @return IntegrityResult with check details
     */
    public DesktopIntegrityChecker.IntegrityResult checkIntegrity() {
        if (integrityChecker != null) {
            return integrityChecker.getIntegrityReport();
        }
        return null;
    }

    /**
     * Get the platform type identifier.
     *
     * @return Platform type string
     */
    public String getPlatformType() {
        return DesktopIntegrityChecker.PLATFORM_TYPE;
    }

    /**
     * Perform a test purchase (developer mode only).
     *
     * @param productId The product ID to purchase
     * @param callback Callback for purchase result
     */
    public void testPurchase(String productId, PurchaseManager.PurchaseCallback callback) {
        if (!developerMode) {
            callback.onError(-1, "Test purchases require developer mode");
            return;
        }

        if (purchaseHandler != null) {
            purchaseHandler.launchPurchaseFlow(productId, callback);
        } else {
            callback.onError(-2, "Purchase handler not initialized");
        }
    }

    /**
     * Clear all test purchase data (developer mode only).
     */
    public void clearTestPurchases() {
        if (developerMode && purchaseHandler != null) {
            purchaseHandler.clearTestPurchases();
        }
    }
}
