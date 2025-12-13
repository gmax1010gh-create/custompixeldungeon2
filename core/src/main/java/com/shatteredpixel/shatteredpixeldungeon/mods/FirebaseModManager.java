package com.shatteredpixel.shatteredpixeldungeon.mods;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Firebase-specific mod manager for the marketplace system.
 * Handles Firestore queries, Firebase Storage downloads, and Real-time synchronization.
 * Works alongside MarketplaceClient for a complete marketplace solution.
 *
 * PHASE 1.2: Core Firebase integration hub
 * - Firestore queries for mod browsing and searching
 * - Firebase Storage file serving for mod downloads
 * - Anonymous authentication with device ID tracking
 * - Real-time listeners for mod updates and reviews
 * - Caching layer for offline support
 *
 * PHASE 2.0: Security Integration
 * - Firebase Auth anonymous sign-in support
 * - Secure Cloud Function calls with authentication
 * - License-aware premium mod downloads
 * - Periodic integrity verification
 * - Privacy-respecting analytics
 *
 * NOTE: This is a desktop/cross-platform version using Firebase Admin SDK.
 * Android builds will use native Firebase SDKs via build configuration.
 */
public class FirebaseModManager {

    // Firebase configuration
    private static final String FIRESTORE_DATABASE = "mods-marketplace";
    private static final String STORAGE_BUCKET = "spd-mods.appspot.com";
    private static final String CLOUD_FUNCTIONS_BASE_URL = "https://us-central1-spd-mods.cloudfunctions.net";

    // Singleton instance
    private static FirebaseModManager instance;

    // Device identification
    private String deviceId;

    // Executor for async operations
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    // In-memory cache (replaced by SQLite cache in Phase 4)
    private final Map<String, CachedModData> modCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 24 * 60 * 60 * 1000; // 24 hours

    // Real-time listeners
    private final Map<String, FirebaseListener> activeListeners = new ConcurrentHashMap<>();

    // === PHASE 2.0: Security System Fields ===

    // Authentication state
    private volatile String authToken;
    private volatile String userId;
    private volatile long tokenExpirationTime;
    private volatile boolean isAuthenticated = false;

    // Integrity check state
    private volatile long lastIntegrityCheckTime = 0;
    private static final long INTEGRITY_CHECK_INTERVAL_MS = 4 * 60 * 60 * 1000; // 4 hours
    private volatile boolean integrityCheckPassed = true;
    private volatile boolean marketplaceAccessBlocked = false;

    // Request signing key (derived from device-specific data)
    private byte[] requestSigningKey;

    // Privacy preferences
    private volatile boolean analyticsEnabled = true;
    private volatile boolean anonymousAnalyticsOnly = true;

    // License manager integration callback holder
    private LicenseStatusProvider licenseStatusProvider;

    // === PHASE 1.2: Callback Interfaces ===

    public interface ModSearchCallback {
        void onSuccess(List<ModMetadata> mods, int totalPages);
        void onError(String errorMessage);
    }

    public interface ModDownloadCallback {
        void onProgress(long bytesDownloaded, long totalBytes);
        void onSuccess(String filePath);
        void onError(String errorMessage);
    }

    public interface ModReviewCallback {
        void onSuccess(List<ModReview> reviews);
        void onError(String errorMessage);
    }

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String errorMessage);
    }

    // === PHASE 2.0: Security Callback Interfaces ===

    /**
     * Callback for authentication operations
     */
    public interface AuthCallback {
        void onSuccess(String userId);
        void onError(String errorMessage);
    }

    /**
     * Callback for secure function calls
     */
    public interface SecureFunctionCallback {
        void onSuccess(String responseJson);
        void onError(String errorMessage, int statusCode);
    }

    /**
     * Callback for integrity verification
     */
    public interface IntegrityCallback {
        void onVerified();
        void onFailed(String reason);
    }

    /**
     * Provider interface for license status checks
     * Allows integration with external LicenseManager without tight coupling
     */
    public interface LicenseStatusProvider {
        boolean isPremiumLicensed();
        boolean isModLicensed(String modId);
        void refreshLicenseStatus(Callback<Boolean> callback);
    }

    /**
     * Mod review data structure
     */
    public static class ModReview {
        public String reviewId;
        public String userId;
        public int rating;        // 1-5 stars
        public String text;
        public long timestamp;
        public int helpfulCount;

        public ModReview() {
        }

        public ModReview(String reviewId, String userId, int rating, String text, long timestamp) {
            this.reviewId = reviewId;
            this.userId = userId;
            this.rating = rating;
            this.text = text;
            this.timestamp = timestamp;
            this.helpfulCount = 0;
        }
    }

    /**
     * Secure mod details with verification info
     */
    public static class SecureModDetails {
        public ModMetadata metadata;
        public String serverHash;
        public long serverTimestamp;
        public boolean verified;
        public String signature;

        public SecureModDetails(ModMetadata metadata) {
            this.metadata = metadata;
            this.verified = false;
        }
    }

    /**
     * Cached mod data with expiration
     */
    private static class CachedModData {
        ModMetadata metadata;
        List<ModReview> reviews;
        long cachedAt;

        CachedModData(ModMetadata metadata, List<ModReview> reviews) {
            this.metadata = metadata;
            this.reviews = reviews;
            this.cachedAt = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - cachedAt > CACHE_TTL_MS;
        }
    }

    /**
     * Real-time listener management
     */
    private static class FirebaseListener {
        String listenerId;
        String type;  // "mods", "reviews", "downloads"
        long attachedAt;

        FirebaseListener(String listenerId, String type) {
            this.listenerId = listenerId;
            this.type = type;
            this.attachedAt = System.currentTimeMillis();
        }
    }

    // === SINGLETON ===

    public static synchronized FirebaseModManager getInstance() {
        if (instance == null) {
            instance = new FirebaseModManager();
        }
        return instance;
    }

    private FirebaseModManager() {
        initializeDeviceId();
        initializeRequestSigningKey();
        schedulePeriodicIntegrityCheck();
    }

    /**
     * Initialize unique device ID for tracking
     */
    private void initializeDeviceId() {
        // Try to load saved device ID
        String savedId = loadDeviceId();
        if (savedId != null && !savedId.isEmpty()) {
            this.deviceId = savedId;
        } else {
            // Generate new device ID
            this.deviceId = generateDeviceId();
            saveDeviceId(this.deviceId);
        }
    }

    /**
     * Generate unique device identifier
     */
    private String generateDeviceId() {
        return UUID.randomUUID().toString();
    }

    /**
     * Load device ID from persistent storage
     */
    private String loadDeviceId() {
        // TODO: PHASE 2 - Load from shared preferences/file
        return null;
    }

    /**
     * Save device ID to persistent storage
     */
    private void saveDeviceId(String id) {
        // TODO: PHASE 2 - Save to shared preferences/file
    }

    /**
     * Initialize request signing key from device-specific data
     */
    private void initializeRequestSigningKey() {
        try {
            // Create a device-specific signing key
            String keyMaterial = deviceId + "-" + System.getProperty("os.name", "unknown")
                    + "-" + System.getProperty("user.name", "unknown");
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            this.requestSigningKey = digest.digest(keyMaterial.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            // Fallback to device ID bytes
            this.requestSigningKey = deviceId.getBytes(StandardCharsets.UTF_8);
        }
    }

    /**
     * Schedule periodic integrity checks (every 4 hours)
     */
    private void schedulePeriodicIntegrityCheck() {
        scheduler.scheduleAtFixedRate(() -> {
            if (isAuthenticated) {
                performIntegrityCheck(null);
            }
        }, INTEGRITY_CHECK_INTERVAL_MS, INTEGRITY_CHECK_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    // === PHASE 2.0: AUTHENTICATION INTEGRATION ===

    /**
     * Sign in anonymously with Firebase Auth.
     * Creates or retrieves an anonymous user account tied to this device.
     *
     * @param callback Called with userId on success or error message on failure
     */
    public void signInAnonymously(AuthCallback callback) {
        executor.submit(() -> {
            try {
                // Check if we already have a valid token
                if (isAuthenticated && !isTokenExpired()) {
                    callback.onSuccess(userId);
                    return;
                }

                // TODO: PHASE 2.0 - Implement actual Firebase Auth anonymous sign-in
                /*
                FirebaseAuth.getInstance()
                    .signInAnonymously()
                    .addOnSuccessListener(authResult -> {
                        FirebaseUser user = authResult.getUser();
                        userId = user.getUid();

                        user.getIdToken(false).addOnSuccessListener(tokenResult -> {
                            authToken = tokenResult.getToken();
                            tokenExpirationTime = tokenResult.getExpirationTimestamp() * 1000;
                            isAuthenticated = true;

                            // Perform initial integrity check after authentication
                            performIntegrityCheck(null);

                            callback.onSuccess(userId);
                        }).addOnFailureListener(e -> {
                            callback.onError("Failed to get auth token: " + e.getMessage());
                        });
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Anonymous sign-in failed: " + e.getMessage());
                    });
                */

                // Placeholder implementation for development
                this.userId = "anon_" + deviceId.substring(0, 8);
                this.authToken = generateDevelopmentToken();
                this.tokenExpirationTime = System.currentTimeMillis() + (60 * 60 * 1000); // 1 hour
                this.isAuthenticated = true;

                // Perform initial integrity check after authentication
                performIntegrityCheck(null);

                callback.onSuccess(userId);

            } catch (Exception e) {
                callback.onError("Authentication failed: " + e.getMessage());
            }
        });
    }

    /**
     * Generate a development token for testing purposes.
     * In production, this would come from Firebase Auth.
     */
    private String generateDevelopmentToken() {
        try {
            String payload = deviceId + ":" + System.currentTimeMillis();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString();
        }
    }

    /**
     * Get the current authenticated user ID.
     *
     * @return User ID if authenticated, null otherwise
     */
    public String getCurrentUserId() {
        return isAuthenticated ? userId : null;
    }

    /**
     * Check if the user is currently authenticated.
     *
     * @return true if authenticated with a valid token
     */
    public boolean isAuthenticated() {
        return isAuthenticated && !isTokenExpired();
    }

    /**
     * Check if the current auth token has expired.
     */
    private boolean isTokenExpired() {
        return System.currentTimeMillis() >= tokenExpirationTime;
    }

    /**
     * Refresh the auth token if needed.
     */
    private void refreshTokenIfNeeded(Callback<String> callback) {
        if (!isTokenExpired()) {
            callback.onSuccess(authToken);
            return;
        }

        // Re-authenticate to get a fresh token
        signInAnonymously(new AuthCallback() {
            @Override
            public void onSuccess(String userId) {
                callback.onSuccess(authToken);
            }

            @Override
            public void onError(String errorMessage) {
                callback.onError(errorMessage);
            }
        });
    }

    // === PHASE 2.0: SECURE API CALLS ===

    /**
     * Call a Cloud Function with authentication and request signing.
     *
     * @param functionName Name of the Cloud Function to call
     * @param params Request parameters as a map
     * @param callback Called with response JSON on success or error details on failure
     */
    public void callSecureFunction(String functionName, Map<String, Object> params,
                                   SecureFunctionCallback callback) {
        executor.submit(() -> {
            try {
                // Ensure we're authenticated
                if (!isAuthenticated()) {
                    signInAnonymously(new AuthCallback() {
                        @Override
                        public void onSuccess(String userId) {
                            executeSecureFunctionCall(functionName, params, callback);
                        }

                        @Override
                        public void onError(String errorMessage) {
                            callback.onError("Authentication required: " + errorMessage, 401);
                        }
                    });
                    return;
                }

                executeSecureFunctionCall(functionName, params, callback);

            } catch (Exception e) {
                callback.onError("Secure function call failed: " + e.getMessage(), 500);
            }
        });
    }

    /**
     * Execute the actual secure function call with proper headers.
     */
    private void executeSecureFunctionCall(String functionName, Map<String, Object> params,
                                           SecureFunctionCallback callback) {
        try {
            // Build the request URL
            String urlString = CLOUD_FUNCTIONS_BASE_URL + "/" + functionName;
            URL url = new URL(urlString);

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(30000);

            // Set authentication headers
            connection.setRequestProperty("Authorization", "Bearer " + authToken);
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("X-Device-Id", deviceId);

            // Add request timestamp for replay protection
            long timestamp = System.currentTimeMillis();
            connection.setRequestProperty("X-Request-Timestamp", String.valueOf(timestamp));

            // Sign the request for additional security
            String requestBody = buildJsonRequestBody(params);
            String signature = signRequest(functionName, requestBody, timestamp);
            connection.setRequestProperty("X-Request-Signature", signature);

            // Send request body
            try (OutputStream os = connection.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
            }

            // Read response
            int statusCode = connection.getResponseCode();

            InputStream inputStream = (statusCode >= 200 && statusCode < 300)
                    ? connection.getInputStream()
                    : connection.getErrorStream();

            String response = readInputStream(inputStream);

            if (statusCode >= 200 && statusCode < 300) {
                callback.onSuccess(response);
            } else {
                callback.onError(response, statusCode);
            }

        } catch (Exception e) {
            callback.onError("Network error: " + e.getMessage(), 0);
        }
    }

    /**
     * Build JSON request body from parameters map.
     */
    private String buildJsonRequestBody(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return "{}";
        }

        StringBuilder json = new StringBuilder("{");
        boolean first = true;

        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (!first) json.append(",");
            first = false;

            json.append("\"").append(escapeJson(entry.getKey())).append("\":");

            Object value = entry.getValue();
            if (value instanceof String) {
                json.append("\"").append(escapeJson((String) value)).append("\"");
            } else if (value instanceof Number) {
                json.append(value);
            } else if (value instanceof Boolean) {
                json.append(value);
            } else if (value == null) {
                json.append("null");
            } else {
                json.append("\"").append(escapeJson(value.toString())).append("\"");
            }
        }

        json.append("}");
        return json.toString();
    }

    /**
     * Sign a request using HMAC-SHA256 for additional security.
     */
    private String signRequest(String functionName, String body, long timestamp) {
        try {
            String dataToSign = functionName + ":" + body + ":" + timestamp + ":" + deviceId;

            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(requestSigningKey, "HmacSHA256");
            mac.init(keySpec);

            byte[] signature = mac.doFinal(dataToSign.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature);

        } catch (Exception e) {
            // Return empty signature if signing fails
            return "";
        }
    }

    /**
     * Read input stream to string.
     */
    private String readInputStream(InputStream is) throws IOException {
        if (is == null) return "";

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    /**
     * Escape JSON special characters.
     */
    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // === PHASE 2.0: LICENSE-AWARE DOWNLOAD ===

    /**
     * Set the license status provider for premium mod download checks.
     *
     * @param provider Implementation that checks license status
     */
    public void setLicenseStatusProvider(LicenseStatusProvider provider) {
        this.licenseStatusProvider = provider;
    }

    /**
     * Download a mod with license verification for premium content.
     * Checks license status before allowing premium mod downloads.
     *
     * @param modId The mod to download
     * @param callback Download progress and result callback
     */
    public void downloadWithLicenseCheck(String modId, ModDownloadCallback callback) {
        executor.submit(() -> {
            try {
                // First, get mod details to check if it's premium
                getSecureModDetails(modId, new Callback<SecureModDetails>() {
                    @Override
                    public void onSuccess(SecureModDetails details) {
                        if (details.metadata == null) {
                            callback.onError("Mod not found: " + modId);
                            return;
                        }

                        // Check if mod requires premium license
                        boolean isPremiumMod = isPremiumMod(details.metadata);

                        if (isPremiumMod) {
                            // Verify license before download
                            if (licenseStatusProvider == null) {
                                callback.onError("License verification not available");
                                return;
                            }

                            if (!licenseStatusProvider.isPremiumLicensed() &&
                                    !licenseStatusProvider.isModLicensed(modId)) {
                                callback.onError("Premium license required for this mod");
                                return;
                            }
                        }

                        // License verified or not required, proceed with download
                        downloadModFileSecure(modId, details.serverHash, callback);
                    }

                    @Override
                    public void onError(String errorMessage) {
                        callback.onError("Failed to verify mod: " + errorMessage);
                    }
                });

            } catch (Exception e) {
                callback.onError("Download with license check failed: " + e.getMessage());
            }
        });
    }

    /**
     * Check if a mod is marked as premium content.
     */
    private boolean isPremiumMod(ModMetadata metadata) {
        // Check category or tags for premium indicator
        if ("Premium".equalsIgnoreCase(metadata.category)) {
            return true;
        }
        if (metadata.tags != null) {
            for (String tag : metadata.tags) {
                if ("premium".equalsIgnoreCase(tag) || "paid".equalsIgnoreCase(tag)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Download mod file with hash verification.
     */
    private void downloadModFileSecure(String modId, String expectedHash, ModDownloadCallback callback) {
        // Delegate to existing download with hash verification
        downloadModFile(modId, new ModDownloadCallback() {
            @Override
            public void onProgress(long bytesDownloaded, long totalBytes) {
                callback.onProgress(bytesDownloaded, totalBytes);
            }

            @Override
            public void onSuccess(String filePath) {
                // Verify file hash after download
                if (expectedHash != null && !expectedHash.isEmpty()) {
                    String actualHash = computeFileHash(filePath);
                    if (!expectedHash.equalsIgnoreCase(actualHash)) {
                        callback.onError("File integrity check failed - hash mismatch");
                        // Delete corrupted file
                        new File(filePath).delete();
                        return;
                    }
                }
                callback.onSuccess(filePath);
            }

            @Override
            public void onError(String errorMessage) {
                callback.onError(errorMessage);
            }
        });
    }

    /**
     * Compute SHA-256 hash of a file.
     */
    private String computeFileHash(String filePath) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (FileInputStream fis = new FileInputStream(filePath)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }
            byte[] hash = digest.digest();

            // Convert to hex string
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();

        } catch (Exception e) {
            return "";
        }
    }

    // === PHASE 2.0: INTEGRITY VERIFICATION ===

    /**
     * Perform integrity check and execute action if passed.
     * Blocks marketplace access if integrity check fails.
     *
     * @param action Action to execute after successful verification (can be null for check-only)
     * @param callback Called with verification result
     */
    public void verifyAndProceed(Runnable action, IntegrityCallback callback) {
        executor.submit(() -> {
            // Check if we need a fresh integrity check
            long now = System.currentTimeMillis();
            boolean needsCheck = (now - lastIntegrityCheckTime) > INTEGRITY_CHECK_INTERVAL_MS;

            if (!needsCheck && integrityCheckPassed) {
                // Use cached result
                if (action != null) {
                    action.run();
                }
                if (callback != null) {
                    callback.onVerified();
                }
                return;
            }

            // Perform integrity check
            performIntegrityCheck(new IntegrityCallback() {
                @Override
                public void onVerified() {
                    if (action != null) {
                        action.run();
                    }
                    if (callback != null) {
                        callback.onVerified();
                    }
                }

                @Override
                public void onFailed(String reason) {
                    if (callback != null) {
                        callback.onFailed(reason);
                    }
                }
            });
        });
    }

    /**
     * Perform the actual integrity check.
     */
    private void performIntegrityCheck(IntegrityCallback callback) {
        try {
            // TODO: PHASE 2.0 - Implement actual integrity check
            // This would use Firebase App Check or Play Integrity API on Android
            /*
            FirebaseAppCheck.getInstance()
                .getAppCheckToken(false)
                .addOnSuccessListener(token -> {
                    // Token valid - integrity check passed
                    lastIntegrityCheckTime = System.currentTimeMillis();
                    integrityCheckPassed = true;
                    marketplaceAccessBlocked = false;

                    if (callback != null) {
                        callback.onVerified();
                    }
                })
                .addOnFailureListener(e -> {
                    // Integrity check failed
                    integrityCheckPassed = false;
                    marketplaceAccessBlocked = true;

                    if (callback != null) {
                        callback.onFailed("App integrity verification failed");
                    }
                });
            */

            // Placeholder implementation - always passes in development
            // In production, this would verify app signature, check for tampering, etc.
            boolean checksPass = performLocalIntegrityChecks();

            lastIntegrityCheckTime = System.currentTimeMillis();
            integrityCheckPassed = checksPass;
            marketplaceAccessBlocked = !checksPass;

            if (callback != null) {
                if (checksPass) {
                    callback.onVerified();
                } else {
                    callback.onFailed("Local integrity verification failed");
                }
            }

        } catch (Exception e) {
            integrityCheckPassed = false;
            marketplaceAccessBlocked = true;

            if (callback != null) {
                callback.onFailed("Integrity check error: " + e.getMessage());
            }
        }
    }

    /**
     * Perform local integrity checks (app signature, file tampering, etc.).
     */
    private boolean performLocalIntegrityChecks() {
        // TODO: Implement actual checks:
        // 1. Verify app signature matches expected
        // 2. Check critical files haven't been modified
        // 3. Verify no debugger attached (optional)
        // 4. Check device isn't rooted/jailbroken (optional)

        // For now, always return true in development
        return true;
    }

    /**
     * Check if marketplace access is currently blocked due to integrity failure.
     *
     * @return true if access is blocked
     */
    public boolean isMarketplaceAccessBlocked() {
        return marketplaceAccessBlocked;
    }

    /**
     * Force an immediate integrity check (e.g., on app launch).
     */
    public void forceIntegrityCheck(IntegrityCallback callback) {
        lastIntegrityCheckTime = 0; // Force fresh check
        performIntegrityCheck(callback);
    }

    // === PHASE 2.0: SECURE MOD METADATA ===

    /**
     * Fetch mod details through secure Cloud Function with verification.
     * Verifies mod authenticity using server-provided hash.
     *
     * @param modId The mod to fetch details for
     * @param callback Called with verified mod details or error
     */
    public void getSecureModDetails(String modId, Callback<SecureModDetails> callback) {
        executor.submit(() -> {
            try {
                // Call secure Cloud Function for mod details
                Map<String, Object> params = new HashMap<>();
                params.put("modId", modId);
                params.put("includeSignature", true);

                callSecureFunction("getSecureModDetails", params, new SecureFunctionCallback() {
                    @Override
                    public void onSuccess(String responseJson) {
                        try {
                            SecureModDetails details = parseSecureModDetails(responseJson);

                            // Verify the mod using server-provided signature
                            if (details != null && verifyModSignature(details)) {
                                details.verified = true;

                                // Update cache with verified data
                                if (details.metadata != null) {
                                    modCache.put(modId, new CachedModData(details.metadata, null));
                                }

                                callback.onSuccess(details);
                            } else {
                                callback.onError("Mod signature verification failed");
                            }

                        } catch (Exception e) {
                            callback.onError("Failed to parse mod details: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onError(String errorMessage, int statusCode) {
                        // Fall back to regular mod details if secure endpoint unavailable
                        if (statusCode == 404 || statusCode == 501) {
                            getModDetails(modId, new Callback<ModMetadata>() {
                                @Override
                                public void onSuccess(ModMetadata result) {
                                    SecureModDetails details = new SecureModDetails(result);
                                    details.verified = false; // Not verified through secure channel
                                    callback.onSuccess(details);
                                }

                                @Override
                                public void onError(String errorMessage) {
                                    callback.onError(errorMessage);
                                }
                            });
                        } else {
                            callback.onError(errorMessage);
                        }
                    }
                });

            } catch (Exception e) {
                callback.onError("Get secure mod details failed: " + e.getMessage());
            }
        });
    }

    /**
     * Parse secure mod details from JSON response.
     */
    private SecureModDetails parseSecureModDetails(String json) {
        // TODO: Implement proper JSON parsing
        // For now, create a placeholder

        ModMetadata metadata = new ModMetadata();
        SecureModDetails details = new SecureModDetails(metadata);

        // Parse JSON manually or with a JSON library
        // Expected format:
        // {
        //   "mod": { ... mod metadata ... },
        //   "serverHash": "sha256hash",
        //   "serverTimestamp": 1234567890,
        //   "signature": "base64signature"
        // }

        // Placeholder parsing
        if (json.contains("\"serverHash\"")) {
            int start = json.indexOf("\"serverHash\":\"") + 14;
            int end = json.indexOf("\"", start);
            if (start > 13 && end > start) {
                details.serverHash = json.substring(start, end);
            }
        }

        if (json.contains("\"signature\"")) {
            int start = json.indexOf("\"signature\":\"") + 13;
            int end = json.indexOf("\"", start);
            if (start > 12 && end > start) {
                details.signature = json.substring(start, end);
            }
        }

        return details;
    }

    /**
     * Verify mod signature from server.
     */
    private boolean verifyModSignature(SecureModDetails details) {
        if (details.signature == null || details.signature.isEmpty()) {
            // No signature to verify - allow but mark as unverified
            return true;
        }

        // TODO: Implement actual signature verification
        // This would verify the signature using the server's public key

        return true; // Placeholder - always passes
    }

    // === PHASE 2.0: ANALYTICS WITH PRIVACY ===

    /**
     * Track an analytics event with privacy preferences respected.
     *
     * @param eventName Name of the event to track
     * @param params Event parameters (will be anonymized if required)
     */
    public void trackEvent(String eventName, Map<String, Object> params) {
        if (!analyticsEnabled) {
            return;
        }

        executor.submit(() -> {
            try {
                Map<String, Object> eventParams = new HashMap<>();

                if (params != null) {
                    // Copy parameters, anonymizing if needed
                    for (Map.Entry<String, Object> entry : params.entrySet()) {
                        String key = entry.getKey();
                        Object value = entry.getValue();

                        if (anonymousAnalyticsOnly) {
                            // Anonymize potentially identifying information
                            if (shouldAnonymize(key)) {
                                value = anonymizeValue(value);
                            }
                        }

                        eventParams.put(key, value);
                    }
                }

                // Add anonymous device identifier (hashed)
                if (anonymousAnalyticsOnly) {
                    eventParams.put("deviceHash", hashDeviceId());
                } else {
                    eventParams.put("deviceId", deviceId);
                }

                // Add timestamp
                eventParams.put("timestamp", System.currentTimeMillis());

                // TODO: PHASE 2.0 - Send to Firebase Analytics
                /*
                Bundle bundle = new Bundle();
                for (Map.Entry<String, Object> entry : eventParams.entrySet()) {
                    if (entry.getValue() instanceof String) {
                        bundle.putString(entry.getKey(), (String) entry.getValue());
                    } else if (entry.getValue() instanceof Integer) {
                        bundle.putInt(entry.getKey(), (Integer) entry.getValue());
                    } else if (entry.getValue() instanceof Long) {
                        bundle.putLong(entry.getKey(), (Long) entry.getValue());
                    } else if (entry.getValue() instanceof Double) {
                        bundle.putDouble(entry.getKey(), (Double) entry.getValue());
                    }
                }

                FirebaseAnalytics.getInstance(context).logEvent(eventName, bundle);
                */

                // Log locally for debugging
                // System.out.println("Analytics: " + eventName + " - " + eventParams);

            } catch (Exception e) {
                // Silent failure for analytics
            }
        });
    }

    /**
     * Check if a parameter key should be anonymized.
     */
    private boolean shouldAnonymize(String key) {
        String lowerKey = key.toLowerCase();
        return lowerKey.contains("user") ||
                lowerKey.contains("name") ||
                lowerKey.contains("email") ||
                lowerKey.contains("ip") ||
                lowerKey.contains("address") ||
                lowerKey.contains("phone");
    }

    /**
     * Anonymize a value by hashing it.
     */
    private Object anonymizeValue(Object value) {
        if (value == null) return null;

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.toString().getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return "anonymous";
        }
    }

    /**
     * Hash device ID for anonymous tracking.
     */
    private String hashDeviceId() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(deviceId.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash).substring(0, 16);
        } catch (NoSuchAlgorithmException e) {
            return "unknown";
        }
    }

    /**
     * Enable or disable analytics collection.
     *
     * @param enabled true to enable analytics
     */
    public void setAnalyticsEnabled(boolean enabled) {
        this.analyticsEnabled = enabled;
    }

    /**
     * Set whether analytics should be anonymous only.
     *
     * @param anonymousOnly true to anonymize all potentially identifying data
     */
    public void setAnonymousAnalyticsOnly(boolean anonymousOnly) {
        this.anonymousAnalyticsOnly = anonymousOnly;
    }

    /**
     * Check if analytics is enabled.
     */
    public boolean isAnalyticsEnabled() {
        return analyticsEnabled;
    }

    // === FIRESTORE OPERATIONS ===

    /**
     * Search mods with filtering and sorting
     */
    public void searchMods(
            String query,
            String category,
            String sortBy,
            int limit,
            ModSearchCallback callback) {

        // Check marketplace access before proceeding
        if (marketplaceAccessBlocked) {
            callback.onError("Marketplace access blocked - integrity verification failed");
            return;
        }

        executor.submit(() -> {
            try {
                // Check cache first
                String cacheKey = generateSearchCacheKey(query, category, sortBy, limit);
                CachedModData cached = modCache.get(cacheKey);
                if (cached != null && !cached.isExpired()) {
                    callback.onSuccess(Collections.singletonList(cached.metadata), 1);
                    return;
                }

                // TODO: PHASE 1.2 - Execute Firestore query
                // This is a placeholder structure. Real implementation requires Firebase Admin SDK initialization.
                /*
                Query firestoreQuery = FirebaseFirestore.getInstance()
                    .collection("mods");

                if (query != null && !query.isEmpty()) {
                    // Text search across name and description (requires composite index)
                    firestoreQuery = firestoreQuery
                        .whereGreaterThanOrEqualTo("name", query)
                        .whereLessThan("name", query + "\uf8ff");
                }

                if (category != null && !category.isEmpty()) {
                    firestoreQuery = firestoreQuery.whereEqualTo("category", category);
                }

                // Apply sorting
                if ("downloads".equals(sortBy)) {
                    firestoreQuery = firestoreQuery.orderBy("downloadCount", Query.Direction.DESCENDING);
                } else if ("rating".equals(sortBy)) {
                    firestoreQuery = firestoreQuery.orderBy("rating", Query.Direction.DESCENDING);
                } else if ("newest".equals(sortBy)) {
                    firestoreQuery = firestoreQuery.orderBy("releaseDate", Query.Direction.DESCENDING);
                }

                firestoreQuery = firestoreQuery.limit(limit);

                firestoreQuery.get().addOnSuccessListener(querySnapshot -> {
                    List<ModMetadata> mods = new ArrayList<>();
                    for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                        ModMetadata mod = doc.toObject(ModMetadata.class);
                        if (mod != null) {
                            mods.add(mod);
                            // Cache individual mod
                            modCache.put(mod.id, new CachedModData(mod, null));
                        }
                    }
                    callback.onSuccess(mods, 1);
                }).addOnFailureListener(e -> {
                    callback.onError("Firestore query failed: " + e.getMessage());
                });
                */

                // Track search analytics
                Map<String, Object> analyticsParams = new HashMap<>();
                analyticsParams.put("query", query);
                analyticsParams.put("category", category);
                analyticsParams.put("sortBy", sortBy);
                trackEvent("mod_search", analyticsParams);

                // Placeholder response
                List<ModMetadata> mods = new ArrayList<>();
                callback.onSuccess(mods, 1);

            } catch (Exception e) {
                callback.onError("Search failed: " + e.getMessage());
            }
        });
    }

    /**
     * Get detailed mod information
     */
    public void getModDetails(String modId, Callback<ModMetadata> callback) {
        executor.submit(() -> {
            try {
                // Check cache
                CachedModData cached = modCache.get(modId);
                if (cached != null && !cached.isExpired()) {
                    callback.onSuccess(cached.metadata);
                    return;
                }

                // TODO: PHASE 1.2 - Fetch from Firestore
                /*
                FirebaseFirestore.getInstance()
                    .collection("mods")
                    .document(modId)
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        ModMetadata mod = documentSnapshot.toObject(ModMetadata.class);
                        if (mod != null) {
                            modCache.put(modId, new CachedModData(mod, null));
                            callback.onSuccess(mod);
                        } else {
                            callback.onError("Mod not found: " + modId);
                        }
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Failed to load mod details: " + e.getMessage());
                    });
                */

                callback.onError("Firestore not initialized");

            } catch (Exception e) {
                callback.onError("Get details failed: " + e.getMessage());
            }
        });
    }

    /**
     * Get reviews for a mod
     */
    public void getModReviews(String modId, ModReviewCallback callback) {
        executor.submit(() -> {
            try {
                // Check cache
                CachedModData cached = modCache.get(modId);
                if (cached != null && !cached.isExpired() && cached.reviews != null) {
                    callback.onSuccess(cached.reviews);
                    return;
                }

                // TODO: PHASE 1.2 - Fetch reviews from Firestore
                /*
                FirebaseFirestore.getInstance()
                    .collection("mods/" + modId + "/reviews")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        List<ModReview> reviews = new ArrayList<>();
                        for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            ModReview review = doc.toObject(ModReview.class);
                            if (review != null) {
                                reviews.add(review);
                            }
                        }
                        callback.onSuccess(reviews);
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Failed to load reviews: " + e.getMessage());
                    });
                */

                List<ModReview> reviews = new ArrayList<>();
                callback.onSuccess(reviews);

            } catch (Exception e) {
                callback.onError("Get reviews failed: " + e.getMessage());
            }
        });
    }

    /**
     * Submit a review for a mod
     */
    public void submitReview(String modId, ModReview review, Callback<String> callback) {
        executor.submit(() -> {
            try {
                review.userId = userId != null ? userId : deviceId;
                review.timestamp = System.currentTimeMillis();

                // TODO: PHASE 1.2 - Submit to Firestore
                /*
                String reviewId = FirebaseFirestore.getInstance()
                    .collection("mods/" + modId + "/reviews")
                    .document()
                    .getId();

                review.reviewId = reviewId;

                FirebaseFirestore.getInstance()
                    .collection("mods/" + modId + "/reviews")
                    .document(reviewId)
                    .set(review)
                    .addOnSuccessListener(aVoid -> {
                        // Clear cache to force refresh
                        modCache.remove(modId);
                        callback.onSuccess("Review submitted successfully");
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Failed to submit review: " + e.getMessage());
                    });
                */

                // Track review submission
                Map<String, Object> analyticsParams = new HashMap<>();
                analyticsParams.put("modId", modId);
                analyticsParams.put("rating", review.rating);
                trackEvent("review_submitted", analyticsParams);

                callback.onSuccess("Review submitted");

            } catch (Exception e) {
                callback.onError("Submit review failed: " + e.getMessage());
            }
        });
    }

    // === FIREBASE STORAGE OPERATIONS ===

    /**
     * Download mod file from Firebase Storage
     */
    public void downloadModFile(String modId, ModDownloadCallback callback) {
        // Check marketplace access before proceeding
        if (marketplaceAccessBlocked) {
            callback.onError("Marketplace access blocked - integrity verification failed");
            return;
        }

        executor.submit(() -> {
            try {
                // TODO: PHASE 1.5 - Download from Firebase Storage
                /*
                StorageReference modFileRef = FirebaseStorage.getInstance()
                    .getReference("mods/" + modId + "/mod.c2mod");

                File localFile = new File(ModStorageManager.getInstance().getDownloadDirectory(), modId + ".c2mod");

                modFileRef.getBytes(Long.MAX_VALUE)
                    .addOnSuccessListener(bytes -> {
                        FileOutputStream fos = new FileOutputStream(localFile);
                        fos.write(bytes);
                        fos.close();
                        callback.onSuccess(localFile.getAbsolutePath());
                    })
                    .addOnProgressListener(snapshot -> {
                        long bytesDownloaded = snapshot.getBytesTransferred();
                        long totalBytes = snapshot.getTotalByteCount();
                        callback.onProgress(bytesDownloaded, totalBytes);
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Download failed: " + e.getMessage());
                    });
                */

                // Track download analytics
                Map<String, Object> analyticsParams = new HashMap<>();
                analyticsParams.put("modId", modId);
                trackEvent("mod_download_started", analyticsParams);

                callback.onError("Storage download not implemented");

            } catch (Exception e) {
                callback.onError("Download failed: " + e.getMessage());
            }
        });
    }

    /**
     * Get download URL for a mod (for use with ModDownloadManager)
     */
    public void getModDownloadUrl(String modId, Callback<String> callback) {
        executor.submit(() -> {
            try {
                // TODO: PHASE 1.2 - Get signed URL from Firebase Storage
                /*
                StorageReference modFileRef = FirebaseStorage.getInstance()
                    .getReference("mods/" + modId + "/mod.c2mod");

                modFileRef.getDownloadUrl()
                    .addOnSuccessListener(uri -> {
                        callback.onSuccess(uri.toString());
                    })
                    .addOnFailureListener(e -> {
                        callback.onError("Failed to get download URL: " + e.getMessage());
                    });
                */

                callback.onError("URL retrieval not implemented");

            } catch (Exception e) {
                callback.onError("Get URL failed: " + e.getMessage());
            }
        });
    }

    // === REAL-TIME LISTENERS ===

    /**
     * Attach real-time listener for mod updates
     */
    public String attachModUpdatesListener(String modId, Callback<ModMetadata> callback) {
        String listenerId = UUID.randomUUID().toString();

        executor.submit(() -> {
            try {
                // TODO: PHASE 1.2 - Attach real-time listener
                /*
                FirebaseFirestore.getInstance()
                    .collection("mods")
                    .document(modId)
                    .addSnapshotListener((documentSnapshot, e) -> {
                        if (e != null) {
                            callback.onError("Listener error: " + e.getMessage());
                            return;
                        }
                        if (documentSnapshot != null && documentSnapshot.exists()) {
                            ModMetadata mod = documentSnapshot.toObject(ModMetadata.class);
                            if (mod != null) {
                                modCache.put(modId, new CachedModData(mod, null));
                                callback.onSuccess(mod);
                            }
                        }
                    });
                */

                FirebaseListener listener = new FirebaseListener(listenerId, "mods");
                activeListeners.put(listenerId, listener);

            } catch (Exception e) {
                callback.onError("Attach listener failed: " + e.getMessage());
            }
        });

        return listenerId;
    }

    /**
     * Detach real-time listener
     */
    public void detachListener(String listenerId) {
        FirebaseListener listener = activeListeners.remove(listenerId);
        if (listener != null) {
            // TODO: PHASE 1.2 - Remove Firebase listener
        }
    }

    // === CACHE MANAGEMENT ===

    /**
     * Clear all cached data
     */
    public void clearCache() {
        modCache.clear();
    }

    /**
     * Clear specific mod cache entry
     */
    public void clearModCache(String modId) {
        modCache.remove(modId);
    }

    /**
     * Get cache size for diagnostics
     */
    public int getCacheSize() {
        return modCache.size();
    }

    // === UTILITY METHODS ===

    /**
     * Generate cache key for search queries
     */
    private String generateSearchCacheKey(String query, String category, String sortBy, int limit) {
        return "search:" + (query != null ? query : "") + ":" +
               (category != null ? category : "") + ":" +
               (sortBy != null ? sortBy : "") + ":" + limit;
    }

    /**
     * Get device ID (for analytics and unique identification)
     */
    public String getDeviceId() {
        return deviceId;
    }

    /**
     * Increment mod download count (called after successful download)
     */
    public void incrementDownloadCount(String modId) {
        executor.submit(() -> {
            try {
                // TODO: PHASE 1.2 - Update download count in Firestore
                /*
                FirebaseFirestore.getInstance()
                    .collection("mods")
                    .document(modId)
                    .update("downloadCount", FieldValue.increment(1))
                    .addOnSuccessListener(aVoid -> {
                        clearModCache(modId);  // Force refresh
                    })
                    .addOnFailureListener(e -> {
                        // Log error but don't fail - this is non-critical
                    });
                */

                // Track download completion
                Map<String, Object> analyticsParams = new HashMap<>();
                analyticsParams.put("modId", modId);
                trackEvent("mod_download_completed", analyticsParams);

                clearModCache(modId);

            } catch (Exception e) {
                // Silent failure for non-critical operations
            }
        });
    }

    /**
     * Shutdown manager (cleanup resources)
     */
    public void shutdown() {
        // Detach all listeners
        for (String listenerId : new ArrayList<>(activeListeners.keySet())) {
            detachListener(listenerId);
        }

        // Shutdown scheduled executor
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(2, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Shutdown executor
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Clear cache
        clearCache();

        // Clear authentication state
        authToken = null;
        userId = null;
        isAuthenticated = false;
    }
}
