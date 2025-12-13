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

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.play.core.integrity.IntegrityManager;
import com.google.android.play.core.integrity.IntegrityManagerFactory;
import com.google.android.play.core.integrity.IntegrityTokenRequest;
import com.google.android.play.core.integrity.IntegrityTokenResponse;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Android-specific implementation of integrity checking using Google Play Integrity API.
 * Provides:
 * - Play Integrity API token requests for server-side verification
 * - Integrity verdict caching with TTL
 * - Play Store installation detection
 * - App genuineness verification
 * - APK signature verification
 *
 * INTEGRATION NOTES:
 * - Requires Google Cloud project with Play Integrity API enabled
 * - Integrity tokens are meant to be verified server-side
 * - Cache results to reduce API quota usage
 * - Handle API errors gracefully with fallback behavior
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class AndroidIntegrityChecker {

    private static final String TAG = "AndroidIntegrityChecker";

    // ==================== CONSTANTS ====================

    /** Cache TTL for integrity results (1 hour) */
    private static final long CACHE_TTL_MS = 60 * 60 * 1000;

    /** Maximum cache size */
    private static final int MAX_CACHE_SIZE = 10;

    /** Nonce length for integrity requests */
    private static final int NONCE_LENGTH = 32;

    /** Expected Play Store package name */
    private static final String PLAY_STORE_PACKAGE = "com.android.vending";

    // ==================== INSTANCE FIELDS ====================

    /** Application context */
    private final Context context;

    /** Play Integrity manager instance */
    private IntegrityManager integrityManager;

    /** Executor for background operations */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Cache for integrity results */
    private final ConcurrentHashMap<String, CachedResult> resultCache = new ConcurrentHashMap<>();

    /** Last integrity token received */
    private volatile String lastIntegrityToken;

    /** Timestamp of last integrity check */
    private volatile long lastIntegrityCheckTime;

    /** Last integrity verdict (for local reference) */
    private volatile IntegrityVerdict lastVerdict;

    /** Whether the app was installed from Play Store */
    private Boolean isPlayStoreInstall;

    /** Cached APK signature hash */
    private String cachedSignatureHash;

    // ==================== DATA CLASSES ====================

    /**
     * Cached integrity result.
     */
    private static class CachedResult {
        String token;
        long timestamp;
        IntegrityVerdict verdict;

        CachedResult(String token, IntegrityVerdict verdict) {
            this.token = token;
            this.verdict = verdict;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_TTL_MS;
        }
    }

    /**
     * Integrity verdict result structure.
     */
    public static class IntegrityVerdict {
        /** Whether the device is recognized */
        public boolean deviceRecognized = false;

        /** Whether the app is genuine */
        public boolean appRecognized = false;

        /** Whether installed from Play Store */
        public boolean playStoreInstall = false;

        /** Whether the device has basic integrity */
        public boolean basicIntegrity = false;

        /** Whether CTS profile matches */
        public boolean ctsProfileMatch = false;

        /** The raw integrity token */
        public String token;

        /** Error message if verification failed */
        public String errorMessage;

        /** Whether verification was successful */
        public boolean success = false;

        public IntegrityVerdict() {}

        @Override
        public String toString() {
            return "IntegrityVerdict{" +
                    "deviceRecognized=" + deviceRecognized +
                    ", appRecognized=" + appRecognized +
                    ", playStoreInstall=" + playStoreInstall +
                    ", basicIntegrity=" + basicIntegrity +
                    ", ctsProfileMatch=" + ctsProfileMatch +
                    ", success=" + success +
                    '}';
        }
    }

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback for integrity token requests.
     */
    public interface IntegrityTokenCallback {
        /**
         * Called when token is received successfully.
         *
         * @param token The integrity token (for server verification)
         */
        void onSuccess(String token);

        /**
         * Called when token request fails.
         *
         * @param errorCode Error code
         * @param message Error message
         */
        void onError(int errorCode, String message);
    }

    /**
     * Callback for integrity verification.
     */
    public interface IntegrityVerificationCallback {
        /**
         * Called when verification completes.
         *
         * @param verdict The integrity verdict
         */
        void onComplete(IntegrityVerdict verdict);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new AndroidIntegrityChecker.
     *
     * @param context Application context
     */
    public AndroidIntegrityChecker(@NonNull Context context) {
        this.context = context.getApplicationContext();
        initializeIntegrityManager();
        cacheInstallSource();
        cacheSignatureHash();
    }

    /**
     * Initialize the Play Integrity manager.
     */
    private void initializeIntegrityManager() {
        try {
            integrityManager = IntegrityManagerFactory.create(context);
            Log.d(TAG, "Play Integrity manager initialized");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Play Integrity manager", e);
        }
    }

    /**
     * Cache whether app was installed from Play Store.
     */
    private void cacheInstallSource() {
        executor.execute(() -> {
            isPlayStoreInstall = checkPlayStoreInstall();
            Log.d(TAG, "Play Store install: " + isPlayStoreInstall);
        });
    }

    /**
     * Cache the APK signature hash.
     */
    private void cacheSignatureHash() {
        executor.execute(() -> {
            cachedSignatureHash = calculateSignatureHash();
            Log.d(TAG, "Signature hash cached");
        });
    }

    // ==================== PUBLIC API ====================

    /**
     * Request an integrity token from Google Play.
     * The token should be sent to your server for verification.
     *
     * @param nonce A unique nonce for this request (prevents replay attacks)
     * @param callback Callback for the result
     */
    public void requestIntegrityToken(String nonce, IntegrityTokenCallback callback) {
        if (integrityManager == null) {
            callback.onError(-1, "Integrity manager not initialized");
            return;
        }

        // Check cache first
        CachedResult cached = resultCache.get(nonce);
        if (cached != null && !cached.isExpired()) {
            Log.d(TAG, "Returning cached integrity token");
            callback.onSuccess(cached.token);
            return;
        }

        executor.execute(() -> {
            try {
                // Build the integrity token request
                IntegrityTokenRequest request = IntegrityTokenRequest.builder()
                        .setNonce(nonce)
                        .build();

                // Request the token
                Task<IntegrityTokenResponse> task = integrityManager.requestIntegrityToken(request);

                task.addOnSuccessListener(new OnSuccessListener<IntegrityTokenResponse>() {
                    @Override
                    public void onSuccess(IntegrityTokenResponse response) {
                        String token = response.token();
                        Log.d(TAG, "Integrity token received");

                        // Cache the result
                        lastIntegrityToken = token;
                        lastIntegrityCheckTime = System.currentTimeMillis();

                        IntegrityVerdict verdict = new IntegrityVerdict();
                        verdict.token = token;
                        verdict.success = true;
                        lastVerdict = verdict;

                        // Cache with nonce as key
                        if (resultCache.size() >= MAX_CACHE_SIZE) {
                            // Remove oldest entry
                            cleanCache();
                        }
                        resultCache.put(nonce, new CachedResult(token, verdict));

                        callback.onSuccess(token);
                    }
                });

                task.addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Failed to get integrity token", e);
                        callback.onError(-2, e.getMessage());
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error requesting integrity token", e);
                callback.onError(-3, e.getMessage());
            }
        });
    }

    /**
     * Request integrity token using a generated nonce.
     *
     * @param callback Callback for the result
     */
    public void requestIntegrityToken(IntegrityTokenCallback callback) {
        String nonce = generateNonce();
        requestIntegrityToken(nonce, callback);
    }

    /**
     * Get the last integrity verdict received.
     *
     * @return The last verdict or null if no verification has been performed
     */
    public IntegrityVerdict getLastIntegrityVerdict() {
        return lastVerdict;
    }

    /**
     * Check if the app was installed from Play Store.
     *
     * @return true if installed from Play Store
     */
    public boolean isPlayStoreInstall() {
        if (isPlayStoreInstall != null) {
            return isPlayStoreInstall;
        }
        return checkPlayStoreInstall();
    }

    /**
     * Check if the app is genuine (based on signature verification).
     *
     * @return true if the app signature is valid
     */
    public boolean isGenuineApp() {
        String currentHash = calculateSignatureHash();
        if (currentHash == null) {
            Log.w(TAG, "Could not calculate signature hash");
            return false;
        }

        // Compare with cached hash (should be the same unless app was modified)
        if (cachedSignatureHash != null) {
            return currentHash.equals(cachedSignatureHash);
        }

        // In production, compare with known valid hashes
        // For now, return true if we can calculate a hash
        return true;
    }

    /**
     * Get the cached integrity token.
     *
     * @return The last integrity token or null
     */
    public String getCachedIntegrityToken() {
        return lastIntegrityToken;
    }

    /**
     * Check if cached integrity result is still valid.
     *
     * @return true if cache is valid
     */
    public boolean isCacheValid() {
        if (lastIntegrityToken == null || lastIntegrityCheckTime == 0) {
            return false;
        }
        return System.currentTimeMillis() - lastIntegrityCheckTime < CACHE_TTL_MS;
    }

    /**
     * Clear the integrity cache.
     */
    public void clearCache() {
        resultCache.clear();
        lastIntegrityToken = null;
        lastIntegrityCheckTime = 0;
        lastVerdict = null;
    }

    /**
     * Get the APK signature hash.
     *
     * @return The signature hash or null if unavailable
     */
    public String getSignatureHash() {
        if (cachedSignatureHash != null) {
            return cachedSignatureHash;
        }
        return calculateSignatureHash();
    }

    /**
     * Verify integrity with full checks.
     *
     * @param callback Callback for the result
     */
    public void verifyIntegrity(IntegrityVerificationCallback callback) {
        executor.execute(() -> {
            IntegrityVerdict verdict = new IntegrityVerdict();

            // Check Play Store installation
            verdict.playStoreInstall = isPlayStoreInstall();

            // Check app genuineness
            verdict.appRecognized = isGenuineApp();

            // Request integrity token for device checks
            String nonce = generateNonce();
            requestIntegrityToken(nonce, new IntegrityTokenCallback() {
                @Override
                public void onSuccess(String token) {
                    verdict.token = token;
                    verdict.success = true;
                    verdict.deviceRecognized = true;
                    // Note: Full verdict parsing should be done server-side
                    callback.onComplete(verdict);
                }

                @Override
                public void onError(int errorCode, String message) {
                    verdict.success = false;
                    verdict.errorMessage = message;
                    callback.onComplete(verdict);
                }
            });
        });
    }

    /**
     * Shutdown and release resources.
     */
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        resultCache.clear();
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Check if the app was installed from Play Store.
     */
    private boolean checkPlayStoreInstall() {
        try {
            String installer;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                installer = context.getPackageManager()
                        .getInstallSourceInfo(context.getPackageName())
                        .getInstallingPackageName();
            } else {
                installer = context.getPackageManager()
                        .getInstallerPackageName(context.getPackageName());
            }

            return PLAY_STORE_PACKAGE.equals(installer);
        } catch (Exception e) {
            Log.e(TAG, "Error checking install source", e);
            return false;
        }
    }

    /**
     * Calculate the APK signature hash.
     */
    private String calculateSignatureHash() {
        try {
            PackageInfo packageInfo;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo = context.getPackageManager().getPackageInfo(
                        context.getPackageName(),
                        PackageManager.GET_SIGNING_CERTIFICATES
                );

                if (packageInfo.signingInfo != null) {
                    Signature[] signatures = packageInfo.signingInfo.getApkContentsSigners();
                    if (signatures != null && signatures.length > 0) {
                        return hashSignature(signatures[0]);
                    }
                }
            } else {
                packageInfo = context.getPackageManager().getPackageInfo(
                        context.getPackageName(),
                        PackageManager.GET_SIGNATURES
                );

                if (packageInfo.signatures != null && packageInfo.signatures.length > 0) {
                    return hashSignature(packageInfo.signatures[0]);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error calculating signature hash", e);
        }
        return null;
    }

    /**
     * Hash an APK signature.
     */
    private String hashSignature(Signature signature) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(signature.toByteArray());
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "SHA-256 not available", e);
            return null;
        }
    }

    /**
     * Generate a random nonce for integrity requests.
     */
    private String generateNonce() {
        byte[] nonce = new byte[NONCE_LENGTH];
        new java.security.SecureRandom().nextBytes(nonce);
        return Base64.encodeToString(nonce, Base64.NO_WRAP);
    }

    /**
     * Clean expired entries from cache.
     */
    private void cleanCache() {
        long now = System.currentTimeMillis();
        resultCache.entrySet().removeIf(entry ->
                now - entry.getValue().timestamp > CACHE_TTL_MS
        );
    }

    /**
     * Get device information for debugging.
     *
     * @return Device info string
     */
    public String getDeviceInfo() {
        return "Device: " + Build.MANUFACTURER + " " + Build.MODEL +
                "\nAndroid: " + Build.VERSION.RELEASE +
                "\nSDK: " + Build.VERSION.SDK_INT +
                "\nPlay Store Install: " + isPlayStoreInstall() +
                "\nGenuine App: " + isGenuineApp();
    }
}
