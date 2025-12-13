package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.*;

/**
 * Manages application integrity verification for the mod marketplace system.
 * Provides client-side security checks including:
 * - Device fingerprinting for unique identification
 * - APK/app signature verification to detect tampering
 * - Server-side integrity verification via Firebase Cloud Functions
 * - Violation reporting for security incidents
 *
 * SECURITY LAYER 1: App Integrity
 * - Generates device fingerprints combining hardware ID, app signature, and install time
 * - Calculates and verifies app signature hashes
 * - Caches integrity status with configurable TTL
 * - Reports violations to server for ban consideration
 *
 * NOTE: This is a cross-platform implementation. Platform-specific implementations
 * (e.g., Android SafetyNet/Play Integrity API) should extend or wrap this class.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class AppIntegrityManager {

    // ==================== CONSTANTS ====================

    /** Cache TTL for integrity verification results (1 hour) */
    private static final long INTEGRITY_CACHE_TTL_MS = 60 * 60 * 1000;

    /** Maximum retries for server verification */
    private static final int MAX_VERIFICATION_RETRIES = 3;

    /** Retry delay base (exponential backoff) */
    private static final long RETRY_DELAY_BASE_MS = 1000;

    /** Storage key for device fingerprint */
    private static final String PREF_DEVICE_FINGERPRINT = "security_device_fingerprint";

    /** Storage key for install timestamp */
    private static final String PREF_INSTALL_TIMESTAMP = "security_install_timestamp";

    /** Storage key for cached integrity status */
    private static final String PREF_INTEGRITY_STATUS = "security_integrity_status";

    /** Storage key for integrity cache timestamp */
    private static final String PREF_INTEGRITY_TIMESTAMP = "security_integrity_timestamp";

    /** Expected app signature hashes (populated during build for release builds) */
    private static final Set<String> VALID_SIGNATURE_HASHES = new HashSet<>(Arrays.asList(
            // Release signature hash (placeholder - replace with actual during build)
            "RELEASE_SIGNATURE_HASH_PLACEHOLDER",
            // Debug signature hash (for development)
            "DEBUG_SIGNATURE_HASH_PLACEHOLDER"
    ));

    // ==================== SINGLETON ====================

    private static AppIntegrityManager instance;

    /**
     * Get the singleton instance of AppIntegrityManager.
     *
     * @return The singleton instance
     */
    public static synchronized AppIntegrityManager getInstance() {
        if (instance == null) {
            instance = new AppIntegrityManager();
        }
        return instance;
    }

    // ==================== INSTANCE FIELDS ====================

    /** Executor for async operations */
    private final ExecutorService executor = Executors.newFixedThreadPool(2);

    /** In-memory preferences simulation (cross-platform) */
    private final Map<String, String> preferences = new ConcurrentHashMap<>();

    /** Preferences file path */
    private File preferencesFile;

    /** Cached device fingerprint */
    private String cachedFingerprint;

    /** Cached integrity status */
    private IntegrityStatus cachedIntegrityStatus;

    /** Timestamp of last integrity verification */
    private long lastIntegrityCheckTimestamp;

    /** Flag indicating if integrity has been verified at least once */
    private volatile boolean integrityVerifiedOnce = false;

    /** Listeners for integrity status changes */
    private final List<IntegrityStatusListener> statusListeners = new CopyOnWriteArrayList<>();

    // ==================== ENUMS ====================

    /**
     * Integrity verification status codes.
     */
    public enum IntegrityStatus {
        /** Not yet verified */
        UNKNOWN,
        /** Verification passed - app is genuine */
        VERIFIED,
        /** Verification failed - app may be tampered */
        FAILED,
        /** Server verification pending */
        PENDING,
        /** Could not reach server (offline/network error) */
        NETWORK_ERROR,
        /** Server rejected the verification request */
        SERVER_REJECTED,
        /** Device/app is banned */
        BANNED
    }

    /**
     * Violation types for reporting.
     */
    public enum ViolationType {
        /** App signature mismatch */
        SIGNATURE_MISMATCH,
        /** Device fingerprint changed unexpectedly */
        FINGERPRINT_CHANGED,
        /** Detected debugging/instrumentation */
        DEBUGGER_DETECTED,
        /** Root/jailbreak detected */
        ROOT_DETECTED,
        /** Emulator detected */
        EMULATOR_DETECTED,
        /** License violation */
        LICENSE_VIOLATION,
        /** Purchase fraud attempt */
        PURCHASE_FRAUD,
        /** General tampering detected */
        TAMPERING_DETECTED,
        /** Mod verification failed */
        MOD_VERIFICATION_FAILED
    }

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback interface for async integrity verification.
     */
    public interface IntegrityCallback {
        /**
         * Called when verification succeeds.
         *
         * @param status The verification result status
         * @param details Additional details about the verification
         */
        void onSuccess(IntegrityStatus status, String details);

        /**
         * Called when verification fails.
         *
         * @param status The error status
         * @param errorMessage Description of the error
         */
        void onError(IntegrityStatus status, String errorMessage);
    }

    /**
     * Callback interface for violation reporting.
     */
    public interface ViolationReportCallback {
        /**
         * Called when violation report is submitted successfully.
         */
        void onReported();

        /**
         * Called when violation report fails to submit.
         *
         * @param errorMessage Description of the error
         */
        void onError(String errorMessage);
    }

    /**
     * Listener interface for integrity status changes.
     */
    public interface IntegrityStatusListener {
        /**
         * Called when integrity status changes.
         *
         * @param oldStatus Previous status
         * @param newStatus New status
         */
        void onStatusChanged(IntegrityStatus oldStatus, IntegrityStatus newStatus);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Private constructor for singleton pattern.
     * Initializes preferences storage and loads cached data.
     */
    private AppIntegrityManager() {
        initializePreferences();
        loadCachedData();
    }

    /**
     * Initialize preferences storage file.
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

            preferencesFile = new File(securityDir, "integrity.dat");

            // Load existing preferences if file exists
            if (preferencesFile.exists()) {
                loadPreferencesFromFile();
            }

        } catch (Exception e) {
            System.err.println("AppIntegrityManager: Failed to initialize preferences: " + e.getMessage());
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
            System.err.println("AppIntegrityManager: Failed to load preferences: " + e.getMessage());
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
            System.err.println("AppIntegrityManager: Failed to save preferences: " + e.getMessage());
        }
    }

    /**
     * Load cached integrity data.
     */
    private void loadCachedData() {
        // Load cached fingerprint
        cachedFingerprint = preferences.get(PREF_DEVICE_FINGERPRINT);

        // Load cached integrity status
        String statusStr = preferences.get(PREF_INTEGRITY_STATUS);
        if (statusStr != null) {
            try {
                cachedIntegrityStatus = IntegrityStatus.valueOf(statusStr);
            } catch (IllegalArgumentException e) {
                cachedIntegrityStatus = IntegrityStatus.UNKNOWN;
            }
        } else {
            cachedIntegrityStatus = IntegrityStatus.UNKNOWN;
        }

        // Load timestamp
        String timestampStr = preferences.get(PREF_INTEGRITY_TIMESTAMP);
        if (timestampStr != null) {
            try {
                lastIntegrityCheckTimestamp = Long.parseLong(timestampStr);
            } catch (NumberFormatException e) {
                lastIntegrityCheckTimestamp = 0;
            }
        }
    }

    // ==================== PUBLIC API ====================

    /**
     * Verify app integrity asynchronously.
     * Performs local signature verification and optionally server verification.
     *
     * @param callback Callback for verification result
     * @param forceServerCheck If true, always perform server verification even if cached
     */
    public void verifyIntegrity(IntegrityCallback callback, boolean forceServerCheck) {
        executor.submit(() -> {
            try {
                // Check if cached result is still valid
                if (!forceServerCheck && isCacheValid()) {
                    callback.onSuccess(cachedIntegrityStatus,
                            "Using cached integrity status");
                    return;
                }

                // Step 1: Local signature verification
                boolean localVerified = verifyLocalSignature();
                if (!localVerified) {
                    updateIntegrityStatus(IntegrityStatus.FAILED);
                    callback.onError(IntegrityStatus.FAILED,
                            "Local signature verification failed");
                    reportViolation(ViolationType.SIGNATURE_MISMATCH, null);
                    return;
                }

                // Step 2: Generate/verify device fingerprint
                String fingerprint = getDeviceFingerprint();
                if (fingerprint == null || fingerprint.isEmpty()) {
                    callback.onError(IntegrityStatus.FAILED,
                            "Failed to generate device fingerprint");
                    return;
                }

                // Step 3: Server verification
                updateIntegrityStatus(IntegrityStatus.PENDING);
                verifyWithServer(fingerprint, new IntegrityCallback() {
                    @Override
                    public void onSuccess(IntegrityStatus status, String details) {
                        updateIntegrityStatus(status);
                        integrityVerifiedOnce = true;
                        callback.onSuccess(status, details);
                    }

                    @Override
                    public void onError(IntegrityStatus status, String errorMessage) {
                        // On network error, use local verification result
                        if (status == IntegrityStatus.NETWORK_ERROR && localVerified) {
                            updateIntegrityStatus(IntegrityStatus.VERIFIED);
                            callback.onSuccess(IntegrityStatus.VERIFIED,
                                    "Local verification passed (server unreachable)");
                        } else {
                            updateIntegrityStatus(status);
                            callback.onError(status, errorMessage);
                        }
                    }
                });

            } catch (Exception e) {
                callback.onError(IntegrityStatus.FAILED,
                        "Integrity verification error: " + e.getMessage());
            }
        });
    }

    /**
     * Verify integrity synchronously (blocking).
     * Use with caution - prefer async version.
     *
     * @param forceServerCheck If true, always perform server verification
     * @return The integrity status
     */
    public IntegrityStatus verifyIntegritySync(boolean forceServerCheck) {
        CountDownLatch latch = new CountDownLatch(1);
        final IntegrityStatus[] result = {IntegrityStatus.UNKNOWN};

        verifyIntegrity(new IntegrityCallback() {
            @Override
            public void onSuccess(IntegrityStatus status, String details) {
                result[0] = status;
                latch.countDown();
            }

            @Override
            public void onError(IntegrityStatus status, String errorMessage) {
                result[0] = status;
                latch.countDown();
            }
        }, forceServerCheck);

        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return IntegrityStatus.FAILED;
        }

        return result[0];
    }

    /**
     * Get the device fingerprint.
     * Generates a new fingerprint if none exists.
     *
     * @return The device fingerprint string
     */
    public String getDeviceFingerprint() {
        if (cachedFingerprint != null && !cachedFingerprint.isEmpty()) {
            return cachedFingerprint;
        }

        // Generate new fingerprint
        cachedFingerprint = generateDeviceFingerprint();

        // Store it
        preferences.put(PREF_DEVICE_FINGERPRINT, cachedFingerprint);
        savePreferencesToFile();

        return cachedFingerprint;
    }

    /**
     * Check if integrity has been verified successfully.
     *
     * @return true if integrity is verified
     */
    public boolean isIntegrityVerified() {
        return cachedIntegrityStatus == IntegrityStatus.VERIFIED;
    }

    /**
     * Get the current integrity status.
     *
     * @return The current integrity status
     */
    public IntegrityStatus getIntegrityStatus() {
        return cachedIntegrityStatus;
    }

    /**
     * Report a security violation to the server.
     *
     * @param type The type of violation
     * @param callback Optional callback for report result
     */
    public void reportViolation(ViolationType type, ViolationReportCallback callback) {
        executor.submit(() -> {
            try {
                String fingerprint = getDeviceFingerprint();
                String details = buildViolationDetails(type);

                // Call Firebase Cloud Function to report violation
                reportViolationToServer(fingerprint, type, details, callback);

            } catch (Exception e) {
                if (callback != null) {
                    callback.onError("Failed to report violation: " + e.getMessage());
                }
            }
        });
    }

    /**
     * Add a listener for integrity status changes.
     *
     * @param listener The listener to add
     */
    public void addStatusListener(IntegrityStatusListener listener) {
        if (listener != null && !statusListeners.contains(listener)) {
            statusListeners.add(listener);
        }
    }

    /**
     * Remove a status listener.
     *
     * @param listener The listener to remove
     */
    public void removeStatusListener(IntegrityStatusListener listener) {
        statusListeners.remove(listener);
    }

    /**
     * Clear cached integrity data.
     * Forces re-verification on next check.
     */
    public void clearCache() {
        cachedIntegrityStatus = IntegrityStatus.UNKNOWN;
        lastIntegrityCheckTimestamp = 0;
        preferences.remove(PREF_INTEGRITY_STATUS);
        preferences.remove(PREF_INTEGRITY_TIMESTAMP);
        savePreferencesToFile();
    }

    /**
     * Get the app signature hash for verification.
     *
     * @return The calculated app signature hash, or null if unavailable
     */
    public String getAppSignatureHash() {
        return calculateAppSignatureHash();
    }

    /**
     * Get install timestamp.
     *
     * @return The app install timestamp
     */
    public long getInstallTimestamp() {
        String timestampStr = preferences.get(PREF_INSTALL_TIMESTAMP);
        if (timestampStr != null) {
            try {
                return Long.parseLong(timestampStr);
            } catch (NumberFormatException e) {
                // Fall through to generate new timestamp
            }
        }

        // First run - record install timestamp
        long timestamp = System.currentTimeMillis();
        preferences.put(PREF_INSTALL_TIMESTAMP, String.valueOf(timestamp));
        savePreferencesToFile();
        return timestamp;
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
     * Check if cached integrity status is still valid.
     */
    private boolean isCacheValid() {
        if (cachedIntegrityStatus == IntegrityStatus.UNKNOWN ||
                cachedIntegrityStatus == IntegrityStatus.PENDING) {
            return false;
        }

        long now = System.currentTimeMillis();
        return (now - lastIntegrityCheckTimestamp) < INTEGRITY_CACHE_TTL_MS;
    }

    /**
     * Update integrity status and notify listeners.
     */
    private void updateIntegrityStatus(IntegrityStatus newStatus) {
        IntegrityStatus oldStatus = cachedIntegrityStatus;
        cachedIntegrityStatus = newStatus;
        lastIntegrityCheckTimestamp = System.currentTimeMillis();

        // Persist to storage
        preferences.put(PREF_INTEGRITY_STATUS, newStatus.name());
        preferences.put(PREF_INTEGRITY_TIMESTAMP, String.valueOf(lastIntegrityCheckTimestamp));
        savePreferencesToFile();

        // Notify listeners
        if (oldStatus != newStatus) {
            for (IntegrityStatusListener listener : statusListeners) {
                try {
                    listener.onStatusChanged(oldStatus, newStatus);
                } catch (Exception e) {
                    System.err.println("AppIntegrityManager: Listener error: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Generate a unique device fingerprint.
     */
    private String generateDeviceFingerprint() {
        StringBuilder components = new StringBuilder();

        // Component 1: System properties
        components.append(System.getProperty("os.name", "unknown"));
        components.append(System.getProperty("os.arch", "unknown"));
        components.append(System.getProperty("os.version", "unknown"));
        components.append(System.getProperty("user.name", "unknown"));

        // Component 2: App signature hash
        String signatureHash = calculateAppSignatureHash();
        if (signatureHash != null) {
            components.append(signatureHash);
        }

        // Component 3: Install timestamp
        components.append(getInstallTimestamp());

        // Component 4: Random UUID for this installation
        String installId = preferences.get("install_uuid");
        if (installId == null) {
            installId = UUID.randomUUID().toString();
            preferences.put("install_uuid", installId);
        }
        components.append(installId);

        // Generate SHA-256 hash of all components
        return hashString(components.toString());
    }

    /**
     * Calculate the app signature hash.
     * Platform-specific implementations should override this.
     */
    private String calculateAppSignatureHash() {
        // Desktop implementation: hash the JAR file or class files
        try {
            // Get the location of this class
            String classPath = AppIntegrityManager.class.getProtectionDomain()
                    .getCodeSource().getLocation().getPath();

            File classFile = new File(classPath);
            if (classFile.exists()) {
                return hashFile(classFile);
            }
        } catch (Exception e) {
            System.err.println("AppIntegrityManager: Failed to calculate signature: " + e.getMessage());
        }

        // Fallback: generate a consistent hash from class metadata
        return hashString(AppIntegrityManager.class.getName() +
                AppIntegrityManager.class.getPackage().getName());
    }

    /**
     * Verify local app signature against known valid hashes.
     */
    private boolean verifyLocalSignature() {
        String currentHash = calculateAppSignatureHash();
        if (currentHash == null) {
            // Cannot verify - allow but log warning
            System.err.println("AppIntegrityManager: Cannot verify signature - hash unavailable");
            return true;
        }

        // In development/debug mode, always pass
        // Production builds should have proper signature validation
        if (VALID_SIGNATURE_HASHES.contains("DEBUG_SIGNATURE_HASH_PLACEHOLDER")) {
            return true;
        }

        return VALID_SIGNATURE_HASHES.contains(currentHash);
    }

    /**
     * Verify integrity with Firebase Cloud Function.
     */
    private void verifyWithServer(String fingerprint, IntegrityCallback callback) {
        // TODO: Implement actual Firebase Cloud Function call
        // This is a placeholder implementation
        /*
         * Expected Cloud Function: verifyAppIntegrity
         * Request: { deviceFingerprint: string, signatureHash: string, timestamp: number }
         * Response: { status: "VERIFIED" | "FAILED" | "BANNED", message: string }
         */

        executor.submit(() -> {
            int retries = 0;
            while (retries < MAX_VERIFICATION_RETRIES) {
                try {
                    // Simulate server verification
                    // In production, this would call Firebase Cloud Functions

                    // Build verification request
                    String signatureHash = calculateAppSignatureHash();
                    long timestamp = System.currentTimeMillis();

                    // For now, return success if local verification passed
                    // Real implementation would make HTTP request to Cloud Function
                    callback.onSuccess(IntegrityStatus.VERIFIED,
                            "Server verification successful");
                    return;

                } catch (Exception e) {
                    retries++;
                    if (retries >= MAX_VERIFICATION_RETRIES) {
                        callback.onError(IntegrityStatus.NETWORK_ERROR,
                                "Server verification failed after " + retries + " retries: " + e.getMessage());
                        return;
                    }

                    // Exponential backoff
                    try {
                        Thread.sleep(RETRY_DELAY_BASE_MS * (long) Math.pow(2, retries - 1));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        callback.onError(IntegrityStatus.FAILED, "Verification interrupted");
                        return;
                    }
                }
            }
        });
    }

    /**
     * Report violation to Firebase Cloud Function.
     */
    private void reportViolationToServer(String fingerprint, ViolationType type,
                                         String details, ViolationReportCallback callback) {
        // TODO: Implement actual Firebase Cloud Function call
        // This is a placeholder implementation
        /*
         * Expected Cloud Function: reportViolation
         * Request: { deviceFingerprint: string, violationType: string, details: string, timestamp: number }
         * Response: { success: boolean, action: "WARN" | "BAN" | "NONE" }
         */

        try {
            // Simulate server report
            // In production, this would call Firebase Cloud Functions

            System.out.println("AppIntegrityManager: Violation reported - Type: " + type +
                    ", Fingerprint: " + fingerprint.substring(0, 8) + "...");

            if (callback != null) {
                callback.onReported();
            }

        } catch (Exception e) {
            if (callback != null) {
                callback.onError("Failed to report violation: " + e.getMessage());
            }
        }
    }

    /**
     * Build detailed information about a violation.
     */
    private String buildViolationDetails(ViolationType type) {
        StringBuilder details = new StringBuilder();
        details.append("Type: ").append(type.name());
        details.append(", OS: ").append(System.getProperty("os.name"));
        details.append(", Arch: ").append(System.getProperty("os.arch"));
        details.append(", Timestamp: ").append(System.currentTimeMillis());
        return details.toString();
    }

    /**
     * Hash a string using SHA-256.
     */
    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // Fallback to simple hash
            return Integer.toHexString(input.hashCode());
        }
    }

    /**
     * Hash a file using SHA-256.
     */
    private String hashFile(File file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            return bytesToHex(digest.digest());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Convert byte array to hex string.
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
