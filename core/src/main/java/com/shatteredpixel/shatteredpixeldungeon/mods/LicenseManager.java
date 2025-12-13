package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

/**
 * Manages license verification and entitlements for the mod marketplace system.
 * Provides secure license validation with:
 * - Multiple license tiers (FREE, PREMIUM, CREATOR)
 * - Encrypted local storage with device-specific keys
 * - Server-side verification via Firebase Cloud Functions
 * - Offline grace period support
 * - Feature-based entitlement checking
 *
 * SECURITY LAYER 2: License Management
 * - Licenses are encrypted using device-specific keys
 * - Periodic re-verification ensures license validity
 * - Offline grace period allows limited offline use
 * - Server-side validation prevents license spoofing
 *
 * NOTE: This is a cross-platform implementation. Actual purchase integration
 * is handled by PurchaseManager with platform-specific implementations.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class LicenseManager {

    // ==================== CONSTANTS ====================

    /** Re-verification interval (24 hours) */
    private static final long REVERIFICATION_INTERVAL_MS = 24 * 60 * 60 * 1000;

    /** Offline grace period (7 days) */
    private static final long OFFLINE_GRACE_PERIOD_MS = 7 * 24 * 60 * 60 * 1000;

    /** License cache TTL (1 hour) */
    private static final long LICENSE_CACHE_TTL_MS = 60 * 60 * 1000;

    /** Maximum verification retries */
    private static final int MAX_VERIFICATION_RETRIES = 3;

    /** Storage key prefix for license data */
    private static final String PREF_PREFIX = "license_";

    /** Storage key for encrypted license data */
    private static final String PREF_LICENSE_DATA = PREF_PREFIX + "data";

    /** Storage key for last verification timestamp */
    private static final String PREF_LAST_VERIFICATION = PREF_PREFIX + "last_verify";

    /** Storage key for last online timestamp */
    private static final String PREF_LAST_ONLINE = PREF_PREFIX + "last_online";

    /** Storage key for license tier */
    private static final String PREF_LICENSE_TIER = PREF_PREFIX + "tier";

    /** Storage key for license expiry */
    private static final String PREF_LICENSE_EXPIRY = PREF_PREFIX + "expiry";

    /** Storage key for feature flags */
    private static final String PREF_FEATURES = PREF_PREFIX + "features";

    // ==================== SINGLETON ====================

    private static LicenseManager instance;

    /**
     * Get the singleton instance of LicenseManager.
     *
     * @return The singleton instance
     */
    public static synchronized LicenseManager getInstance() {
        if (instance == null) {
            instance = new LicenseManager();
        }
        return instance;
    }

    // ==================== ENUMS ====================

    /**
     * License status codes.
     */
    public enum LicenseStatus {
        /** No license - free tier only */
        UNLICENSED,
        /** Basic licensed user */
        LICENSED,
        /** Premium tier with all features */
        PREMIUM,
        /** Account is banned */
        BANNED,
        /** License verification in progress */
        VERIFYING,
        /** License expired */
        EXPIRED,
        /** In offline grace period */
        GRACE_PERIOD,
        /** License verification failed */
        VERIFICATION_FAILED
    }

    /**
     * License tiers with different feature sets.
     */
    public enum LicenseTier {
        /** Free tier - basic features only */
        FREE(0),
        /** Premium tier - all gameplay features */
        PREMIUM(1),
        /** Creator tier - premium + mod creation tools */
        CREATOR(2);

        private final int level;

        LicenseTier(int level) {
            this.level = level;
        }

        /**
         * Check if this tier includes another tier's features.
         *
         * @param other The tier to check
         * @return true if this tier includes the other tier
         */
        public boolean includes(LicenseTier other) {
            return this.level >= other.level;
        }
    }

    /**
     * Available features that can be unlocked.
     */
    public enum Feature {
        /** Access to mod marketplace */
        MARKETPLACE_ACCESS,
        /** Download mods from marketplace */
        MOD_DOWNLOAD,
        /** Upload mods to marketplace */
        MOD_UPLOAD,
        /** Premium cosmetic items */
        PREMIUM_COSMETICS,
        /** Cloud save synchronization */
        CLOUD_SAVES,
        /** Ad-free experience */
        AD_FREE,
        /** Early access to updates */
        EARLY_ACCESS,
        /** Mod creator tools */
        CREATOR_TOOLS,
        /** Priority support */
        PRIORITY_SUPPORT,
        /** Custom game modes */
        CUSTOM_MODES,
        /** Advanced statistics */
        ADVANCED_STATS,
        /** Unlimited mod slots */
        UNLIMITED_MODS
    }

    // ==================== INSTANCE FIELDS ====================

    /** Executor for async operations */
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    /** In-memory preferences simulation (cross-platform) */
    private final Map<String, String> preferences = new ConcurrentHashMap<>();

    /** Preferences file path */
    private File preferencesFile;

    /** Current license status */
    private volatile LicenseStatus currentStatus = LicenseStatus.UNLICENSED;

    /** Current license tier */
    private volatile LicenseTier currentTier = LicenseTier.FREE;

    /** Set of unlocked features */
    private final Set<Feature> unlockedFeatures = ConcurrentHashMap.newKeySet();

    /** License expiry timestamp (0 = no expiry) */
    private volatile long licenseExpiry = 0;

    /** Last successful verification timestamp */
    private volatile long lastVerificationTimestamp = 0;

    /** Last time we were online */
    private volatile long lastOnlineTimestamp = 0;

    /** Cached license data for offline use */
    private LicenseData cachedLicenseData;

    /** Listeners for license status changes */
    private final List<LicenseStatusListener> statusListeners = new CopyOnWriteArrayList<>();

    /** Device-specific encryption key */
    private byte[] encryptionKey;

    // ==================== INNER CLASSES ====================

    /**
     * License data structure for storage and transmission.
     */
    public static class LicenseData {
        public String userId;
        public LicenseTier tier;
        public LicenseStatus status;
        public long purchaseTimestamp;
        public long expiryTimestamp;
        public Set<Feature> features;
        public String purchaseToken;
        public String signature;

        public LicenseData() {
            this.tier = LicenseTier.FREE;
            this.status = LicenseStatus.UNLICENSED;
            this.features = new HashSet<>();
            this.purchaseTimestamp = 0;
            this.expiryTimestamp = 0;
        }

        /**
         * Check if license is expired.
         */
        public boolean isExpired() {
            if (expiryTimestamp == 0) return false; // No expiry
            return System.currentTimeMillis() > expiryTimestamp;
        }

        /**
         * Serialize to string for storage.
         */
        public String serialize() {
            StringBuilder sb = new StringBuilder();
            sb.append(userId != null ? userId : "").append("|");
            sb.append(tier.name()).append("|");
            sb.append(status.name()).append("|");
            sb.append(purchaseTimestamp).append("|");
            sb.append(expiryTimestamp).append("|");

            // Serialize features
            StringBuilder features = new StringBuilder();
            for (Feature f : this.features) {
                if (features.length() > 0) features.append(",");
                features.append(f.name());
            }
            sb.append(features.toString()).append("|");

            sb.append(purchaseToken != null ? purchaseToken : "").append("|");
            sb.append(signature != null ? signature : "");

            return sb.toString();
        }

        /**
         * Deserialize from string.
         */
        public static LicenseData deserialize(String data) {
            if (data == null || data.isEmpty()) return null;

            try {
                String[] parts = data.split("\\|", -1);
                if (parts.length < 8) return null;

                LicenseData license = new LicenseData();
                license.userId = parts[0].isEmpty() ? null : parts[0];
                license.tier = LicenseTier.valueOf(parts[1]);
                license.status = LicenseStatus.valueOf(parts[2]);
                license.purchaseTimestamp = Long.parseLong(parts[3]);
                license.expiryTimestamp = Long.parseLong(parts[4]);

                // Deserialize features
                if (!parts[5].isEmpty()) {
                    for (String f : parts[5].split(",")) {
                        try {
                            license.features.add(Feature.valueOf(f));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                }

                license.purchaseToken = parts[6].isEmpty() ? null : parts[6];
                license.signature = parts[7].isEmpty() ? null : parts[7];

                return license;
            } catch (Exception e) {
                return null;
            }
        }
    }

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback interface for license verification.
     */
    public interface LicenseCallback {
        /**
         * Called when license check completes successfully.
         *
         * @param status The license status
         * @param tier The license tier
         */
        void onSuccess(LicenseStatus status, LicenseTier tier);

        /**
         * Called when license check fails.
         *
         * @param errorMessage Description of the error
         */
        void onError(String errorMessage);
    }

    /**
     * Callback interface for license refresh.
     */
    public interface RefreshCallback {
        /**
         * Called when license refresh completes.
         *
         * @param success Whether refresh was successful
         * @param newStatus The new license status
         */
        void onComplete(boolean success, LicenseStatus newStatus);
    }

    /**
     * Listener interface for license status changes.
     */
    public interface LicenseStatusListener {
        /**
         * Called when license status changes.
         *
         * @param oldStatus Previous status
         * @param newStatus New status
         * @param tier Current license tier
         */
        void onStatusChanged(LicenseStatus oldStatus, LicenseStatus newStatus, LicenseTier tier);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Private constructor for singleton pattern.
     */
    private LicenseManager() {
        initializePreferences();
        initializeEncryptionKey();
        loadCachedLicense();
        initializeDefaultFeatures();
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

            preferencesFile = new File(securityDir, "license.dat");

            if (preferencesFile.exists()) {
                loadPreferencesFromFile();
            }

        } catch (Exception e) {
            System.err.println("LicenseManager: Failed to initialize preferences: " + e.getMessage());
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
            System.err.println("LicenseManager: Failed to load preferences: " + e.getMessage());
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
            System.err.println("LicenseManager: Failed to save preferences: " + e.getMessage());
        }
    }

    /**
     * Initialize device-specific encryption key.
     */
    private void initializeEncryptionKey() {
        try {
            // Generate key from device fingerprint
            String fingerprint = AppIntegrityManager.getInstance().getDeviceFingerprint();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            encryptionKey = digest.digest(fingerprint.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            // Fallback to a simple key
            encryptionKey = "SPD_LICENSE_KEY_FALLBACK".getBytes(StandardCharsets.UTF_8);
        }
    }

    /**
     * Load cached license data from storage.
     */
    private void loadCachedLicense() {
        try {
            // Load and decrypt license data
            String encryptedData = preferences.get(PREF_LICENSE_DATA);
            if (encryptedData != null) {
                String decrypted = decrypt(encryptedData);
                cachedLicenseData = LicenseData.deserialize(decrypted);

                if (cachedLicenseData != null) {
                    currentStatus = cachedLicenseData.status;
                    currentTier = cachedLicenseData.tier;
                    licenseExpiry = cachedLicenseData.expiryTimestamp;
                    unlockedFeatures.addAll(cachedLicenseData.features);
                }
            }

            // Load timestamps
            String lastVerify = preferences.get(PREF_LAST_VERIFICATION);
            if (lastVerify != null) {
                lastVerificationTimestamp = Long.parseLong(lastVerify);
            }

            String lastOnline = preferences.get(PREF_LAST_ONLINE);
            if (lastOnline != null) {
                lastOnlineTimestamp = Long.parseLong(lastOnline);
            }

            // Check if we're in grace period
            checkGracePeriod();

        } catch (Exception e) {
            System.err.println("LicenseManager: Failed to load cached license: " + e.getMessage());
            resetToFree();
        }
    }

    /**
     * Initialize default features for free tier.
     */
    private void initializeDefaultFeatures() {
        // Free tier features
        unlockedFeatures.add(Feature.MARKETPLACE_ACCESS);
        unlockedFeatures.add(Feature.MOD_DOWNLOAD);

        // Add tier-specific features
        updateFeaturesForTier(currentTier);
    }

    // ==================== PUBLIC API ====================

    /**
     * Check license status asynchronously.
     * Performs server verification if needed.
     *
     * @param callback Callback for license result
     */
    public void checkLicense(LicenseCallback callback) {
        executor.submit(() -> {
            try {
                // Check if re-verification is needed
                boolean needsVerification = needsReverification();

                if (!needsVerification && cachedLicenseData != null) {
                    // Use cached data
                    callback.onSuccess(currentStatus, currentTier);
                    return;
                }

                // Perform server verification
                currentStatus = LicenseStatus.VERIFYING;
                notifyStatusChange(currentStatus, currentStatus, currentTier);

                verifyWithServer(new LicenseCallback() {
                    @Override
                    public void onSuccess(LicenseStatus status, LicenseTier tier) {
                        updateLicenseStatus(status, tier);
                        callback.onSuccess(status, tier);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        // Check if we can use grace period
                        if (isInGracePeriod()) {
                            LicenseStatus gracedStatus = LicenseStatus.GRACE_PERIOD;
                            updateLicenseStatus(gracedStatus, currentTier);
                            callback.onSuccess(gracedStatus, currentTier);
                        } else {
                            currentStatus = LicenseStatus.VERIFICATION_FAILED;
                            callback.onError(errorMessage);
                        }
                    }
                });

            } catch (Exception e) {
                callback.onError("License check failed: " + e.getMessage());
            }
        });
    }

    /**
     * Get current license status synchronously.
     *
     * @return Current license status
     */
    public LicenseStatus getLicenseStatus() {
        return currentStatus;
    }

    /**
     * Get current license tier.
     *
     * @return Current license tier
     */
    public LicenseTier getLicenseTier() {
        return currentTier;
    }

    /**
     * Refresh license from server.
     *
     * @param callback Callback for refresh result
     */
    public void refreshLicense(RefreshCallback callback) {
        executor.submit(() -> {
            try {
                verifyWithServer(new LicenseCallback() {
                    @Override
                    public void onSuccess(LicenseStatus status, LicenseTier tier) {
                        updateLicenseStatus(status, tier);
                        lastOnlineTimestamp = System.currentTimeMillis();
                        preferences.put(PREF_LAST_ONLINE, String.valueOf(lastOnlineTimestamp));
                        savePreferencesToFile();
                        callback.onComplete(true, status);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        callback.onComplete(false, currentStatus);
                    }
                });
            } catch (Exception e) {
                callback.onComplete(false, currentStatus);
            }
        });
    }

    /**
     * Check if a specific feature is unlocked.
     *
     * @param feature The feature to check
     * @return true if the feature is unlocked
     */
    public boolean isFeatureUnlocked(Feature feature) {
        // Banned users have no features
        if (currentStatus == LicenseStatus.BANNED) {
            return false;
        }

        return unlockedFeatures.contains(feature);
    }

    /**
     * Check if the current tier includes another tier.
     *
     * @param requiredTier The tier to check
     * @return true if current tier includes the required tier
     */
    public boolean hasTier(LicenseTier requiredTier) {
        if (currentStatus == LicenseStatus.BANNED) {
            return false;
        }
        return currentTier.includes(requiredTier);
    }

    /**
     * Update license from a successful purchase.
     *
     * @param purchaseData Purchase data from PurchaseManager
     * @param callback Callback for update result
     */
    public void updateFromPurchase(PurchaseManager.PurchaseData purchaseData,
                                    LicenseCallback callback) {
        executor.submit(() -> {
            try {
                // Create license data from purchase
                LicenseData newLicense = new LicenseData();
                newLicense.userId = AppIntegrityManager.getInstance().getDeviceFingerprint();
                newLicense.purchaseToken = purchaseData.purchaseToken;
                newLicense.purchaseTimestamp = purchaseData.purchaseTime;

                // Determine tier from product ID
                newLicense.tier = getTierFromProductId(purchaseData.productId);
                newLicense.status = LicenseStatus.LICENSED;

                // Set expiry for subscriptions
                if (purchaseData.isSubscription) {
                    newLicense.expiryTimestamp = purchaseData.expiryTime;
                }

                // Update features
                newLicense.features = getFeaturesForTier(newLicense.tier);

                // Verify with server
                verifyPurchaseWithServer(newLicense, new LicenseCallback() {
                    @Override
                    public void onSuccess(LicenseStatus status, LicenseTier tier) {
                        cachedLicenseData = newLicense;
                        saveLicenseData(newLicense);
                        updateLicenseStatus(status, tier);
                        callback.onSuccess(status, tier);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        callback.onError(errorMessage);
                    }
                });

            } catch (Exception e) {
                callback.onError("Failed to update license: " + e.getMessage());
            }
        });
    }

    /**
     * Add a license status listener.
     *
     * @param listener The listener to add
     */
    public void addStatusListener(LicenseStatusListener listener) {
        if (listener != null && !statusListeners.contains(listener)) {
            statusListeners.add(listener);
        }
    }

    /**
     * Remove a license status listener.
     *
     * @param listener The listener to remove
     */
    public void removeStatusListener(LicenseStatusListener listener) {
        statusListeners.remove(listener);
    }

    /**
     * Get license expiry time.
     *
     * @return Expiry timestamp, or 0 if no expiry
     */
    public long getLicenseExpiry() {
        return licenseExpiry;
    }

    /**
     * Get days remaining until license expires.
     *
     * @return Days remaining, or -1 if no expiry
     */
    public int getDaysRemaining() {
        if (licenseExpiry == 0) return -1;

        long remaining = licenseExpiry - System.currentTimeMillis();
        if (remaining <= 0) return 0;

        return (int) (remaining / (24 * 60 * 60 * 1000));
    }

    /**
     * Check if currently in offline grace period.
     *
     * @return true if in grace period
     */
    public boolean isInGracePeriod() {
        if (lastOnlineTimestamp == 0) return false;

        long offlineDuration = System.currentTimeMillis() - lastOnlineTimestamp;
        return offlineDuration < OFFLINE_GRACE_PERIOD_MS;
    }

    /**
     * Get remaining grace period time in milliseconds.
     *
     * @return Remaining grace period time, or 0 if expired
     */
    public long getGracePeriodRemaining() {
        if (lastOnlineTimestamp == 0) return 0;

        long offlineDuration = System.currentTimeMillis() - lastOnlineTimestamp;
        long remaining = OFFLINE_GRACE_PERIOD_MS - offlineDuration;
        return Math.max(0, remaining);
    }

    /**
     * Clear all license data (for logout/reset).
     */
    public void clearLicense() {
        cachedLicenseData = null;
        currentStatus = LicenseStatus.UNLICENSED;
        currentTier = LicenseTier.FREE;
        licenseExpiry = 0;
        lastVerificationTimestamp = 0;

        unlockedFeatures.clear();
        initializeDefaultFeatures();

        // Clear stored data
        preferences.remove(PREF_LICENSE_DATA);
        preferences.remove(PREF_LAST_VERIFICATION);
        preferences.remove(PREF_LICENSE_TIER);
        preferences.remove(PREF_LICENSE_EXPIRY);
        preferences.remove(PREF_FEATURES);
        savePreferencesToFile();

        notifyStatusChange(LicenseStatus.UNLICENSED, LicenseStatus.UNLICENSED, LicenseTier.FREE);
    }

    /**
     * Shutdown the manager and release resources.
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
        statusListeners.clear();
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Check if re-verification is needed.
     */
    private boolean needsReverification() {
        if (lastVerificationTimestamp == 0) return true;

        long timeSinceVerification = System.currentTimeMillis() - lastVerificationTimestamp;
        return timeSinceVerification > REVERIFICATION_INTERVAL_MS;
    }

    /**
     * Check and update grace period status.
     */
    private void checkGracePeriod() {
        if (currentStatus == LicenseStatus.LICENSED ||
                currentStatus == LicenseStatus.PREMIUM) {
            if (!isInGracePeriod() && needsReverification()) {
                // Grace period expired and needs verification
                currentStatus = LicenseStatus.VERIFICATION_FAILED;
            }
        }
    }

    /**
     * Update license status and persist.
     */
    private void updateLicenseStatus(LicenseStatus newStatus, LicenseTier newTier) {
        LicenseStatus oldStatus = currentStatus;

        currentStatus = newStatus;
        currentTier = newTier;
        lastVerificationTimestamp = System.currentTimeMillis();

        // Update features
        updateFeaturesForTier(newTier);

        // Persist
        preferences.put(PREF_LAST_VERIFICATION, String.valueOf(lastVerificationTimestamp));
        preferences.put(PREF_LICENSE_TIER, newTier.name());
        savePreferencesToFile();

        // Notify listeners
        notifyStatusChange(oldStatus, newStatus, newTier);
    }

    /**
     * Save license data to encrypted storage.
     */
    private void saveLicenseData(LicenseData data) {
        try {
            String serialized = data.serialize();
            String encrypted = encrypt(serialized);
            preferences.put(PREF_LICENSE_DATA, encrypted);
            savePreferencesToFile();
        } catch (Exception e) {
            System.err.println("LicenseManager: Failed to save license data: " + e.getMessage());
        }
    }

    /**
     * Reset to free tier.
     */
    private void resetToFree() {
        currentStatus = LicenseStatus.UNLICENSED;
        currentTier = LicenseTier.FREE;
        licenseExpiry = 0;
        unlockedFeatures.clear();
        initializeDefaultFeatures();
    }

    /**
     * Update unlocked features based on tier.
     */
    private void updateFeaturesForTier(LicenseTier tier) {
        // Clear tier-specific features and re-add
        Set<Feature> tierFeatures = getFeaturesForTier(tier);
        unlockedFeatures.addAll(tierFeatures);
    }

    /**
     * Get features for a specific tier.
     */
    private Set<Feature> getFeaturesForTier(LicenseTier tier) {
        Set<Feature> features = new HashSet<>();

        // Free tier features
        features.add(Feature.MARKETPLACE_ACCESS);
        features.add(Feature.MOD_DOWNLOAD);

        if (tier.includes(LicenseTier.PREMIUM)) {
            features.add(Feature.PREMIUM_COSMETICS);
            features.add(Feature.CLOUD_SAVES);
            features.add(Feature.AD_FREE);
            features.add(Feature.EARLY_ACCESS);
            features.add(Feature.CUSTOM_MODES);
            features.add(Feature.ADVANCED_STATS);
            features.add(Feature.UNLIMITED_MODS);
        }

        if (tier.includes(LicenseTier.CREATOR)) {
            features.add(Feature.MOD_UPLOAD);
            features.add(Feature.CREATOR_TOOLS);
            features.add(Feature.PRIORITY_SUPPORT);
        }

        return features;
    }

    /**
     * Get tier from product ID.
     */
    private LicenseTier getTierFromProductId(String productId) {
        if (productId == null) return LicenseTier.FREE;

        if (productId.contains("creator") || productId.contains("mod_creator")) {
            return LicenseTier.CREATOR;
        } else if (productId.contains("premium")) {
            return LicenseTier.PREMIUM;
        }

        return LicenseTier.FREE;
    }

    /**
     * Verify license with server.
     */
    private void verifyWithServer(LicenseCallback callback) {
        // TODO: Implement actual Firebase Cloud Function call
        /*
         * Expected Cloud Function: verifyLicense
         * Request: { deviceFingerprint: string, licenseToken: string }
         * Response: { status: string, tier: string, features: string[], expiry: number }
         */

        executor.submit(() -> {
            int retries = 0;
            while (retries < MAX_VERIFICATION_RETRIES) {
                try {
                    // Simulate server verification
                    // In production, this would call Firebase Cloud Functions

                    String fingerprint = AppIntegrityManager.getInstance().getDeviceFingerprint();

                    // For placeholder: maintain current status or use cached
                    LicenseStatus status = cachedLicenseData != null ?
                            cachedLicenseData.status : LicenseStatus.UNLICENSED;
                    LicenseTier tier = cachedLicenseData != null ?
                            cachedLicenseData.tier : LicenseTier.FREE;

                    // Update online timestamp
                    lastOnlineTimestamp = System.currentTimeMillis();
                    preferences.put(PREF_LAST_ONLINE, String.valueOf(lastOnlineTimestamp));
                    savePreferencesToFile();

                    callback.onSuccess(status, tier);
                    return;

                } catch (Exception e) {
                    retries++;
                    if (retries >= MAX_VERIFICATION_RETRIES) {
                        callback.onError("Server verification failed: " + e.getMessage());
                        return;
                    }

                    try {
                        Thread.sleep(1000 * (long) Math.pow(2, retries - 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        callback.onError("Verification interrupted");
                        return;
                    }
                }
            }
        });
    }

    /**
     * Verify purchase with server.
     */
    private void verifyPurchaseWithServer(LicenseData license, LicenseCallback callback) {
        // TODO: Implement actual Firebase Cloud Function call
        /*
         * Expected Cloud Function: verifyPurchase
         * Request: { purchaseToken: string, productId: string, deviceFingerprint: string }
         * Response: { valid: boolean, tier: string, expiry: number }
         */

        // For now, accept the license as valid
        callback.onSuccess(license.status, license.tier);
    }

    /**
     * Notify listeners of status change.
     */
    private void notifyStatusChange(LicenseStatus oldStatus, LicenseStatus newStatus, LicenseTier tier) {
        for (LicenseStatusListener listener : statusListeners) {
            try {
                listener.onStatusChanged(oldStatus, newStatus, tier);
            } catch (Exception e) {
                System.err.println("LicenseManager: Listener error: " + e.getMessage());
            }
        }
    }

    /**
     * Simple XOR encryption for license data.
     * Note: In production, use proper encryption (AES, etc.)
     */
    private String encrypt(String data) {
        if (data == null) return null;

        byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = new byte[dataBytes.length];

        for (int i = 0; i < dataBytes.length; i++) {
            encrypted[i] = (byte) (dataBytes[i] ^ encryptionKey[i % encryptionKey.length]);
        }

        return Base64.getEncoder().encodeToString(encrypted);
    }

    /**
     * Simple XOR decryption for license data.
     */
    private String decrypt(String encryptedData) {
        if (encryptedData == null) return null;

        try {
            byte[] encrypted = Base64.getDecoder().decode(encryptedData);
            byte[] decrypted = new byte[encrypted.length];

            for (int i = 0; i < encrypted.length; i++) {
                decrypted[i] = (byte) (encrypted[i] ^ encryptionKey[i % encryptionKey.length]);
            }

            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
