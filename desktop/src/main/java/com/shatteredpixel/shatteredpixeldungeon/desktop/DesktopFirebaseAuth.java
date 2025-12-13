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

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.concurrent.*;

/**
 * Firebase Authentication for desktop using REST API.
 * Provides anonymous sign-in functionality with:
 * - Anonymous authentication via Firebase Auth REST endpoint
 * - Encrypted local token storage
 * - Automatic token refresh mechanism
 *
 * Note: This requires a valid Firebase API key to function.
 * For development, it operates in stub mode.
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class DesktopFirebaseAuth {

    // ==================== CONSTANTS ====================

    /** Firebase Auth REST API base URL */
    private static final String FIREBASE_AUTH_URL =
            "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=";

    /** Firebase token refresh URL */
    private static final String FIREBASE_REFRESH_URL =
            "https://securetoken.googleapis.com/v1/token?key=";

    /** Token storage file name */
    private static final String TOKEN_FILE = "auth_tokens.enc";

    /** Token expiry buffer (5 minutes before actual expiry) */
    private static final long TOKEN_EXPIRY_BUFFER_MS = 5 * 60 * 1000;

    /** Default token validity (1 hour) */
    private static final long DEFAULT_TOKEN_VALIDITY_MS = 60 * 60 * 1000;

    // ==================== INSTANCE FIELDS ====================

    /** Firebase API key */
    private String apiKey;

    /** Current ID token */
    private String idToken;

    /** Refresh token for obtaining new ID tokens */
    private String refreshToken;

    /** Local user ID (for anonymous auth) */
    private String localUserId;

    /** Token expiry timestamp */
    private long tokenExpiry;

    /** Whether currently authenticated */
    private volatile boolean authenticated = false;

    /** Token storage file */
    private File tokenFile;

    /** Encryption key for token storage */
    private byte[] encryptionKey;

    /** HTTP client for REST calls */
    private final SimpleHttpClient httpClient;

    /** Executor for async operations */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Whether operating in stub mode (no real Firebase) */
    private boolean stubMode = true;

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback for authentication operations.
     */
    public interface AuthCallback {
        /**
         * Called on successful authentication.
         *
         * @param userId The user ID
         * @param idToken The ID token
         */
        void onSuccess(String userId, String idToken);

        /**
         * Called on authentication failure.
         *
         * @param errorMessage Description of the error
         */
        void onError(String errorMessage);
    }

    /**
     * Callback for token refresh operations.
     */
    public interface RefreshCallback {
        /**
         * Called when refresh completes.
         *
         * @param success Whether refresh was successful
         * @param newToken The new ID token (null if failed)
         */
        void onComplete(boolean success, String newToken);
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new DesktopFirebaseAuth instance.
     */
    public DesktopFirebaseAuth() {
        this.httpClient = new SimpleHttpClient();
        initializeStorage();
        loadTokens();
    }

    /**
     * Create a new DesktopFirebaseAuth with a specific API key.
     *
     * @param apiKey Firebase API key
     */
    public DesktopFirebaseAuth(String apiKey) {
        this();
        setApiKey(apiKey);
    }

    // ==================== INITIALIZATION ====================

    /**
     * Initialize token storage.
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

            tokenFile = new File(securityDir, TOKEN_FILE);

            // Generate encryption key from device info
            initializeEncryptionKey();

        } catch (Exception e) {
            System.err.println("DesktopFirebaseAuth: Failed to initialize storage: " + e.getMessage());
        }
    }

    /**
     * Initialize device-specific encryption key.
     */
    private void initializeEncryptionKey() {
        try {
            StringBuilder keySource = new StringBuilder();
            keySource.append(System.getProperty("os.name", ""));
            keySource.append(System.getProperty("os.arch", ""));
            keySource.append(System.getProperty("user.name", ""));
            keySource.append("DesktopFirebaseAuth");

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(keySource.toString().getBytes(StandardCharsets.UTF_8));

            // Use first 16 bytes for AES-128
            encryptionKey = new byte[16];
            System.arraycopy(hash, 0, encryptionKey, 0, 16);

        } catch (Exception e) {
            // Fallback key
            encryptionKey = "SPD_Auth_Key_16!".getBytes(StandardCharsets.UTF_8);
        }
    }

    // ==================== CONFIGURATION ====================

    /**
     * Set the Firebase API key.
     *
     * @param apiKey The API key
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
        this.stubMode = (apiKey == null || apiKey.isEmpty() ||
                apiKey.equals("YOUR_FIREBASE_API_KEY"));
    }

    /**
     * Check if operating in stub mode.
     *
     * @return true if in stub mode (no real Firebase)
     */
    public boolean isStubMode() {
        return stubMode;
    }

    // ==================== PUBLIC API ====================

    /**
     * Sign in anonymously.
     *
     * @param callback Callback for authentication result
     */
    public void signInAnonymously(AuthCallback callback) {
        executor.submit(() -> {
            try {
                if (stubMode) {
                    // Stub mode - generate local credentials
                    signInStubMode(callback);
                    return;
                }

                // Real Firebase authentication
                String url = FIREBASE_AUTH_URL + apiKey;
                String body = SimpleHttpClient.buildJson(
                        "returnSecureToken", true
                );

                SimpleHttpClient.HttpResponse response = httpClient.post(url, body);

                if (response.success) {
                    parseAuthResponse(response.body, callback);
                } else {
                    callback.onError("Firebase auth failed: " + response.error);
                }

            } catch (Exception e) {
                callback.onError("Sign in failed: " + e.getMessage());
            }
        });
    }

    /**
     * Refresh the ID token.
     *
     * @param callback Callback for refresh result
     */
    public void refreshToken(RefreshCallback callback) {
        executor.submit(() -> {
            try {
                if (stubMode) {
                    // Stub mode - just extend the token
                    tokenExpiry = System.currentTimeMillis() + DEFAULT_TOKEN_VALIDITY_MS;
                    saveTokens();
                    callback.onComplete(true, idToken);
                    return;
                }

                if (refreshToken == null || refreshToken.isEmpty()) {
                    callback.onComplete(false, null);
                    return;
                }

                // Real Firebase token refresh
                String url = FIREBASE_REFRESH_URL + apiKey;
                String body = SimpleHttpClient.buildJson(
                        "grant_type", "refresh_token",
                        "refresh_token", refreshToken
                );

                SimpleHttpClient.HttpResponse response = httpClient.post(url, body);

                if (response.success) {
                    parseRefreshResponse(response.body, callback);
                } else {
                    callback.onComplete(false, null);
                }

            } catch (Exception e) {
                callback.onComplete(false, null);
            }
        });
    }

    /**
     * Get the current ID token.
     * Automatically refreshes if expired or near expiry.
     *
     * @param callback Callback with the token
     */
    public void getIdToken(AuthCallback callback) {
        if (!authenticated) {
            callback.onError("Not authenticated");
            return;
        }

        // Check if token needs refresh
        if (isTokenExpired()) {
            refreshToken(new RefreshCallback() {
                @Override
                public void onComplete(boolean success, String newToken) {
                    if (success) {
                        callback.onSuccess(localUserId, newToken);
                    } else {
                        // Try to re-authenticate
                        signInAnonymously(callback);
                    }
                }
            });
        } else {
            callback.onSuccess(localUserId, idToken);
        }
    }

    /**
     * Get the current ID token synchronously.
     * Returns null if not authenticated or token is expired.
     *
     * @return The ID token or null
     */
    public String getIdTokenSync() {
        if (!authenticated || isTokenExpired()) {
            return null;
        }
        return idToken;
    }

    /**
     * Sign out and clear stored credentials.
     */
    public void signOut() {
        authenticated = false;
        idToken = null;
        refreshToken = null;
        localUserId = null;
        tokenExpiry = 0;

        // Delete token file
        if (tokenFile != null && tokenFile.exists()) {
            tokenFile.delete();
        }

        System.out.println("DesktopFirebaseAuth: Signed out");
    }

    /**
     * Check if currently authenticated.
     *
     * @return true if authenticated
     */
    public boolean isAuthenticated() {
        return authenticated && !isTokenExpired();
    }

    /**
     * Get the current user ID.
     *
     * @return User ID or null if not authenticated
     */
    public String getUserId() {
        return localUserId;
    }

    /**
     * Shutdown and release resources.
     */
    public void shutdown() {
        saveTokens();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    // ==================== PRIVATE METHODS ====================

    /**
     * Check if token is expired or near expiry.
     */
    private boolean isTokenExpired() {
        return System.currentTimeMillis() >= (tokenExpiry - TOKEN_EXPIRY_BUFFER_MS);
    }

    /**
     * Sign in using stub mode (local-only authentication).
     */
    private void signInStubMode(AuthCallback callback) {
        try {
            // Generate or reuse local user ID
            if (localUserId == null || localUserId.isEmpty()) {
                localUserId = "desktop_user_" + java.util.UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 16);
            }

            // Generate stub token
            idToken = "stub_token_" + System.currentTimeMillis();
            refreshToken = "stub_refresh_" + System.currentTimeMillis();
            tokenExpiry = System.currentTimeMillis() + DEFAULT_TOKEN_VALIDITY_MS;
            authenticated = true;

            saveTokens();

            System.out.println("DesktopFirebaseAuth: Signed in (stub mode) as " + localUserId);
            callback.onSuccess(localUserId, idToken);

        } catch (Exception e) {
            callback.onError("Stub sign in failed: " + e.getMessage());
        }
    }

    /**
     * Parse Firebase auth response.
     */
    private void parseAuthResponse(String responseBody, AuthCallback callback) {
        try {
            idToken = SimpleHttpClient.extractJsonValue(responseBody, "idToken");
            refreshToken = SimpleHttpClient.extractJsonValue(responseBody, "refreshToken");
            localUserId = SimpleHttpClient.extractJsonValue(responseBody, "localId");

            String expiresIn = SimpleHttpClient.extractJsonValue(responseBody, "expiresIn");
            if (expiresIn != null) {
                long expirySeconds = Long.parseLong(expiresIn);
                tokenExpiry = System.currentTimeMillis() + (expirySeconds * 1000);
            } else {
                tokenExpiry = System.currentTimeMillis() + DEFAULT_TOKEN_VALIDITY_MS;
            }

            authenticated = true;
            saveTokens();

            System.out.println("DesktopFirebaseAuth: Signed in as " + localUserId);
            callback.onSuccess(localUserId, idToken);

        } catch (Exception e) {
            callback.onError("Failed to parse auth response: " + e.getMessage());
        }
    }

    /**
     * Parse Firebase token refresh response.
     */
    private void parseRefreshResponse(String responseBody, RefreshCallback callback) {
        try {
            idToken = SimpleHttpClient.extractJsonValue(responseBody, "id_token");
            String newRefresh = SimpleHttpClient.extractJsonValue(responseBody, "refresh_token");
            if (newRefresh != null && !newRefresh.isEmpty()) {
                refreshToken = newRefresh;
            }

            String expiresIn = SimpleHttpClient.extractJsonValue(responseBody, "expires_in");
            if (expiresIn != null) {
                long expirySeconds = Long.parseLong(expiresIn);
                tokenExpiry = System.currentTimeMillis() + (expirySeconds * 1000);
            } else {
                tokenExpiry = System.currentTimeMillis() + DEFAULT_TOKEN_VALIDITY_MS;
            }

            saveTokens();

            System.out.println("DesktopFirebaseAuth: Token refreshed");
            callback.onComplete(true, idToken);

        } catch (Exception e) {
            callback.onComplete(false, null);
        }
    }

    // ==================== TOKEN STORAGE ====================

    /**
     * Save tokens to encrypted file.
     */
    private void saveTokens() {
        if (tokenFile == null) return;

        try {
            StringBuilder data = new StringBuilder();
            data.append(localUserId != null ? localUserId : "").append("|");
            data.append(idToken != null ? idToken : "").append("|");
            data.append(refreshToken != null ? refreshToken : "").append("|");
            data.append(tokenExpiry);

            String encrypted = encrypt(data.toString());

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(tokenFile), StandardCharsets.UTF_8))) {
                writer.write(encrypted);
            }

        } catch (Exception e) {
            System.err.println("DesktopFirebaseAuth: Failed to save tokens: " + e.getMessage());
        }
    }

    /**
     * Load tokens from encrypted file.
     */
    private void loadTokens() {
        if (tokenFile == null || !tokenFile.exists()) return;

        try {
            StringBuilder encrypted = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(tokenFile), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    encrypted.append(line);
                }
            }

            String decrypted = decrypt(encrypted.toString());
            if (decrypted == null) return;

            String[] parts = decrypted.split("\\|", -1);
            if (parts.length >= 4) {
                localUserId = parts[0].isEmpty() ? null : parts[0];
                idToken = parts[1].isEmpty() ? null : parts[1];
                refreshToken = parts[2].isEmpty() ? null : parts[2];
                tokenExpiry = Long.parseLong(parts[3]);

                // Check if still valid
                if (!isTokenExpired() && idToken != null) {
                    authenticated = true;
                    System.out.println("DesktopFirebaseAuth: Loaded existing session for " + localUserId);
                }
            }

        } catch (Exception e) {
            System.err.println("DesktopFirebaseAuth: Failed to load tokens: " + e.getMessage());
        }
    }

    /**
     * Encrypt data using AES.
     */
    private String encrypt(String data) {
        try {
            SecretKey key = new SecretKeySpec(encryptionKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            // Fallback to simple XOR
            return simpleEncrypt(data);
        }
    }

    /**
     * Decrypt data using AES.
     */
    private String decrypt(String encryptedData) {
        try {
            SecretKey key = new SecretKeySpec(encryptionKey, "AES");
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, key);
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Try simple XOR fallback
            return simpleDecrypt(encryptedData);
        }
    }

    /**
     * Simple XOR encryption fallback.
     */
    private String simpleEncrypt(String data) {
        byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
        byte[] encrypted = new byte[dataBytes.length];
        for (int i = 0; i < dataBytes.length; i++) {
            encrypted[i] = (byte) (dataBytes[i] ^ encryptionKey[i % encryptionKey.length]);
        }
        return Base64.getEncoder().encodeToString(encrypted);
    }

    /**
     * Simple XOR decryption fallback.
     */
    private String simpleDecrypt(String encryptedData) {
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
