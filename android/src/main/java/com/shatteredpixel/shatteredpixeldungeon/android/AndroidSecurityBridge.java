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
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.shatteredpixel.shatteredpixeldungeon.mods.AppIntegrityManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.LicenseManager;
import com.shatteredpixel.shatteredpixeldungeon.mods.PurchaseManager;

/**
 * Bridge class connecting Android-specific security implementations to cross-platform managers.
 * Provides:
 * - Unified initialization of all Android security components
 * - Registration of platform handlers with core managers
 * - Lifecycle management (initialize on app start, cleanup on destroy)
 * - Access to Android-specific implementations
 *
 * USAGE:
 * 1. Call initialize(activity) in onCreate of main Activity
 * 2. Call handleActivityResult in onActivityResult for Google Sign-In
 * 3. Call shutdown() in onDestroy to release resources
 *
 * This class is designed as a singleton to ensure consistent state across the app.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class AndroidSecurityBridge {

    private static final String TAG = "AndroidSecurityBridge";

    // ==================== SINGLETON ====================

    private static AndroidSecurityBridge instance;

    /**
     * Get the singleton instance.
     *
     * @return The singleton instance
     */
    public static synchronized AndroidSecurityBridge getInstance() {
        if (instance == null) {
            instance = new AndroidSecurityBridge();
        }
        return instance;
    }

    // ==================== INSTANCE FIELDS ====================

    /** Whether the bridge has been initialized */
    private volatile boolean initialized = false;

    /** Activity context */
    private Activity activity;

    /** Android purchase handler */
    private AndroidPurchaseHandler purchaseHandler;

    /** Android integrity checker */
    private AndroidIntegrityChecker integrityChecker;

    /** Android Firebase auth */
    private AndroidFirebaseAuth firebaseAuth;

    /** Initialization callback */
    private InitializationCallback initCallback;

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback for initialization completion.
     */
    public interface InitializationCallback {
        /**
         * Called when initialization completes successfully.
         */
        void onInitialized();

        /**
         * Called when initialization fails.
         *
         * @param errorMessage Error description
         */
        void onError(String errorMessage);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Private constructor for singleton pattern.
     */
    private AndroidSecurityBridge() {
        // Private constructor
    }

    // ==================== PUBLIC API ====================

    /**
     * Initialize all Android security components.
     *
     * @param activity The main Activity context
     */
    public void initialize(@NonNull Activity activity) {
        initialize(activity, null);
    }

    /**
     * Initialize all Android security components with callback.
     *
     * @param activity The main Activity context
     * @param callback Callback for initialization result
     */
    public void initialize(@NonNull Activity activity, @Nullable InitializationCallback callback) {
        if (initialized) {
            Log.w(TAG, "Already initialized");
            if (callback != null) {
                callback.onInitialized();
            }
            return;
        }

        Log.d(TAG, "Initializing Android security components");

        this.activity = activity;
        this.initCallback = callback;

        try {
            // Initialize components in order
            initializeIntegrityChecker();
            initializeFirebaseAuth();
            initializePurchaseHandler();

            // Mark as initialized
            initialized = true;
            Log.d(TAG, "Android security components initialized successfully");

            if (callback != null) {
                callback.onInitialized();
            }

        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Android security components", e);
            if (callback != null) {
                callback.onError(e.getMessage());
            }
        }
    }

    /**
     * Initialize the integrity checker.
     */
    private void initializeIntegrityChecker() {
        Log.d(TAG, "Initializing integrity checker");
        integrityChecker = new AndroidIntegrityChecker(activity);

        // Perform initial integrity check
        integrityChecker.verifyIntegrity(new AndroidIntegrityChecker.IntegrityVerificationCallback() {
            @Override
            public void onComplete(AndroidIntegrityChecker.IntegrityVerdict verdict) {
                Log.d(TAG, "Initial integrity check complete: " + verdict);

                // Report to core integrity manager if needed
                if (!verdict.success || !verdict.appRecognized) {
                    AppIntegrityManager.getInstance().reportViolation(
                            AppIntegrityManager.ViolationType.TAMPERING_DETECTED,
                            null
                    );
                }
            }
        });
    }

    /**
     * Initialize Firebase authentication.
     */
    private void initializeFirebaseAuth() {
        Log.d(TAG, "Initializing Firebase auth");

        // Get web client ID from resources or use placeholder
        // In production, this should be set from google-services.json
        String webClientId = getWebClientId();

        if (webClientId != null && !webClientId.isEmpty()) {
            firebaseAuth = new AndroidFirebaseAuth(activity, webClientId);

            // Set up auth state listener to sync with license manager
            firebaseAuth.addAuthStateListener(new AndroidFirebaseAuth.AuthStateListener() {
                @Override
                public void onAuthStateChanged(@Nullable AndroidFirebaseAuth.UserInfo user) {
                    if (user != null) {
                        // User signed in - refresh license
                        LicenseManager.getInstance().refreshLicense(
                                new LicenseManager.RefreshCallback() {
                                    @Override
                                    public void onComplete(boolean success, LicenseManager.LicenseStatus newStatus) {
                                        Log.d(TAG, "License refresh after auth: " + success);
                                    }
                                }
                        );
                    }
                }
            });
        } else {
            Log.w(TAG, "Web client ID not configured, Firebase auth disabled");
        }
    }

    /**
     * Initialize the purchase handler.
     */
    private void initializePurchaseHandler() {
        Log.d(TAG, "Initializing purchase handler");
        purchaseHandler = new AndroidPurchaseHandler(activity);

        // Register with core PurchaseManager
        PurchaseManager.getInstance().setPlatformHandler(purchaseHandler);

        // Set up connection listener
        purchaseHandler.setConnectionStateListener(new AndroidPurchaseHandler.ConnectionStateListener() {
            @Override
            public void onConnected() {
                Log.d(TAG, "Billing client connected");
            }

            @Override
            public void onDisconnected() {
                Log.w(TAG, "Billing client disconnected");
            }

            @Override
            public void onConnectionFailed(int responseCode, String message) {
                Log.e(TAG, "Billing connection failed: " + responseCode + " - " + message);
            }
        });

        // Initialize the purchase manager
        PurchaseManager.getInstance().initialize(
                () -> Log.d(TAG, "PurchaseManager initialized"),
                () -> Log.e(TAG, "PurchaseManager initialization failed")
        );
    }

    /**
     * Get the Firebase web client ID.
     * In production, this should be retrieved from google-services.json.
     */
    private String getWebClientId() {
        try {
            // Try to get from resources
            int resId = activity.getResources().getIdentifier(
                    "default_web_client_id",
                    "string",
                    activity.getPackageName()
            );
            if (resId != 0) {
                return activity.getString(resId);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to get web client ID", e);
        }

        // Return null if not configured
        return null;
    }

    /**
     * Handle activity result for Google Sign-In.
     * Call this from Activity.onActivityResult.
     *
     * @param requestCode The request code from onActivityResult
     * @param resultCode The result code from onActivityResult
     * @param data The intent data from onActivityResult
     * @return true if the result was handled
     */
    public boolean handleActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == AndroidFirebaseAuth.RC_SIGN_IN) {
            if (firebaseAuth != null) {
                firebaseAuth.handleSignInResult(data);
                return true;
            }
        }
        return false;
    }

    /**
     * Shutdown and release all resources.
     * Call this in Activity.onDestroy.
     */
    public void shutdown() {
        Log.d(TAG, "Shutting down Android security components");

        if (purchaseHandler != null) {
            purchaseHandler.release();
            purchaseHandler = null;
        }

        if (integrityChecker != null) {
            integrityChecker.shutdown();
            integrityChecker = null;
        }

        if (firebaseAuth != null) {
            firebaseAuth.shutdown();
            firebaseAuth = null;
        }

        // Shutdown core managers
        PurchaseManager.getInstance().shutdown();
        LicenseManager.getInstance().shutdown();
        AppIntegrityManager.getInstance().shutdown();

        activity = null;
        initialized = false;
        initCallback = null;

        Log.d(TAG, "Android security components shutdown complete");
    }

    /**
     * Check if the bridge is initialized.
     *
     * @return true if initialized
     */
    public boolean isInitialized() {
        return initialized;
    }

    /**
     * Get the Android purchase handler.
     *
     * @return The purchase handler or null if not initialized
     */
    @Nullable
    public AndroidPurchaseHandler getPurchaseHandler() {
        return purchaseHandler;
    }

    /**
     * Get the Android integrity checker.
     *
     * @return The integrity checker or null if not initialized
     */
    @Nullable
    public AndroidIntegrityChecker getIntegrityChecker() {
        return integrityChecker;
    }

    /**
     * Get the Android Firebase auth handler.
     *
     * @return The Firebase auth handler or null if not initialized
     */
    @Nullable
    public AndroidFirebaseAuth getFirebaseAuth() {
        return firebaseAuth;
    }

    /**
     * Perform a full security check.
     *
     * @param callback Callback for the result
     */
    public void performSecurityCheck(SecurityCheckCallback callback) {
        if (!initialized) {
            callback.onComplete(false, "Security bridge not initialized");
            return;
        }

        Log.d(TAG, "Performing full security check");

        // Check integrity
        if (integrityChecker != null) {
            integrityChecker.verifyIntegrity(new AndroidIntegrityChecker.IntegrityVerificationCallback() {
                @Override
                public void onComplete(AndroidIntegrityChecker.IntegrityVerdict verdict) {
                    if (verdict.success && verdict.appRecognized) {
                        // Check license
                        LicenseManager.getInstance().checkLicense(new LicenseManager.LicenseCallback() {
                            @Override
                            public void onSuccess(LicenseManager.LicenseStatus status, LicenseManager.LicenseTier tier) {
                                if (status != LicenseManager.LicenseStatus.BANNED) {
                                    callback.onComplete(true, "Security check passed");
                                } else {
                                    callback.onComplete(false, "Account is banned");
                                }
                            }

                            @Override
                            public void onError(String errorMessage) {
                                // Allow offline play with warning
                                callback.onComplete(true, "License check failed, offline mode");
                            }
                        });
                    } else {
                        callback.onComplete(false, "Integrity check failed: " + verdict.errorMessage);
                    }
                }
            });
        } else {
            callback.onComplete(false, "Integrity checker not available");
        }
    }

    /**
     * Callback for security check results.
     */
    public interface SecurityCheckCallback {
        void onComplete(boolean passed, String message);
    }

    /**
     * Get debug information about security state.
     *
     * @return Debug information string
     */
    public String getDebugInfo() {
        StringBuilder info = new StringBuilder();
        info.append("=== Android Security Bridge Debug ===\n");
        info.append("Initialized: ").append(initialized).append("\n");

        if (integrityChecker != null) {
            info.append("\n--- Integrity Checker ---\n");
            info.append("Play Store Install: ").append(integrityChecker.isPlayStoreInstall()).append("\n");
            info.append("Genuine App: ").append(integrityChecker.isGenuineApp()).append("\n");
            info.append("Cache Valid: ").append(integrityChecker.isCacheValid()).append("\n");
        }

        if (firebaseAuth != null) {
            info.append("\n--- Firebase Auth ---\n");
            info.append("Signed In: ").append(firebaseAuth.isSignedIn()).append("\n");
            info.append("Anonymous: ").append(firebaseAuth.isAnonymous()).append("\n");

            AndroidFirebaseAuth.UserInfo user = firebaseAuth.getCurrentUser();
            if (user != null) {
                info.append("User ID: ").append(user.uid).append("\n");
                info.append("Email: ").append(user.email).append("\n");
            }
        }

        if (purchaseHandler != null) {
            info.append("\n--- Purchase Handler ---\n");
            info.append("Billing Supported: ").append(purchaseHandler.isBillingSupported()).append("\n");
        }

        info.append("\n--- License Manager ---\n");
        info.append("Status: ").append(LicenseManager.getInstance().getLicenseStatus()).append("\n");
        info.append("Tier: ").append(LicenseManager.getInstance().getLicenseTier()).append("\n");
        info.append("Grace Period: ").append(LicenseManager.getInstance().isInGracePeriod()).append("\n");

        return info.toString();
    }
}
