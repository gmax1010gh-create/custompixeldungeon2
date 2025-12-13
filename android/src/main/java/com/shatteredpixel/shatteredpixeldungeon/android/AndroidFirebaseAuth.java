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

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Android-specific Firebase Authentication integration.
 * Provides:
 * - Anonymous sign-in for immediate gameplay
 * - Google Sign-In for account linking
 * - ID token retrieval for Cloud Function authentication
 * - Auth state change monitoring
 * - Account linking (anonymous to permanent account)
 *
 * INTEGRATION NOTES:
 * - Initialize with Activity context for Google Sign-In
 * - Handle onActivityResult for Google Sign-In flow completion
 * - ID tokens should be refreshed before each Cloud Function call
 * - Anonymous accounts can be upgraded to permanent accounts
 *
 * @author Custom Pixel Dungeon Team
 * @version 1.0.0
 */
public class AndroidFirebaseAuth {

    private static final String TAG = "AndroidFirebaseAuth";

    // ==================== CONSTANTS ====================

    /** Request code for Google Sign-In intent */
    public static final int RC_SIGN_IN = 9001;

    /** Token refresh buffer (5 minutes before expiry) */
    private static final long TOKEN_REFRESH_BUFFER_MS = 5 * 60 * 1000;

    // ==================== INSTANCE FIELDS ====================

    /** Activity context for launching sign-in intents */
    private final Activity activity;

    /** Firebase Auth instance */
    private final FirebaseAuth firebaseAuth;

    /** Google Sign-In client */
    private GoogleSignInClient googleSignInClient;

    /** Executor for background operations */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Cached ID token */
    private volatile String cachedIdToken;

    /** Token expiry timestamp */
    private volatile long tokenExpiry;

    /** Auth state listeners */
    private final CopyOnWriteArrayList<AuthStateListener> authStateListeners = new CopyOnWriteArrayList<>();

    /** Pending sign-in callback (for Google Sign-In flow) */
    private AuthCallback pendingSignInCallback;

    /** Firebase auth state listener */
    private FirebaseAuth.AuthStateListener firebaseAuthStateListener;

    // ==================== CALLBACK INTERFACES ====================

    /**
     * Callback for authentication operations.
     */
    public interface AuthCallback {
        /**
         * Called on successful authentication.
         *
         * @param user The authenticated user
         */
        void onSuccess(UserInfo user);

        /**
         * Called on authentication failure.
         *
         * @param errorMessage Error description
         */
        void onError(String errorMessage);
    }

    /**
     * Callback for ID token retrieval.
     */
    public interface TokenCallback {
        /**
         * Called when token is retrieved successfully.
         *
         * @param token The ID token
         */
        void onSuccess(String token);

        /**
         * Called when token retrieval fails.
         *
         * @param errorMessage Error description
         */
        void onError(String errorMessage);
    }

    /**
     * Listener for auth state changes.
     */
    public interface AuthStateListener {
        /**
         * Called when auth state changes.
         *
         * @param user The current user or null if signed out
         */
        void onAuthStateChanged(@Nullable UserInfo user);
    }

    // ==================== DATA CLASSES ====================

    /**
     * User information structure.
     */
    public static class UserInfo {
        /** Firebase user ID */
        public String uid;

        /** Display name (may be null) */
        public String displayName;

        /** Email address (may be null for anonymous users) */
        public String email;

        /** Photo URL (may be null) */
        public String photoUrl;

        /** Whether this is an anonymous account */
        public boolean isAnonymous;

        /** Whether email is verified */
        public boolean isEmailVerified;

        /** Provider ID (e.g., "google.com", "password") */
        public String providerId;

        public UserInfo() {}

        public UserInfo(FirebaseUser firebaseUser) {
            if (firebaseUser != null) {
                this.uid = firebaseUser.getUid();
                this.displayName = firebaseUser.getDisplayName();
                this.email = firebaseUser.getEmail();
                this.photoUrl = firebaseUser.getPhotoUrl() != null ?
                        firebaseUser.getPhotoUrl().toString() : null;
                this.isAnonymous = firebaseUser.isAnonymous();
                this.isEmailVerified = firebaseUser.isEmailVerified();

                if (firebaseUser.getProviderData() != null &&
                        !firebaseUser.getProviderData().isEmpty()) {
                    this.providerId = firebaseUser.getProviderData().get(0).getProviderId();
                }
            }
        }

        @Override
        public String toString() {
            return "UserInfo{" +
                    "uid='" + uid + '\'' +
                    ", displayName='" + displayName + '\'' +
                    ", email='" + email + '\'' +
                    ", isAnonymous=" + isAnonymous +
                    '}';
        }
    }

    // ==================== CONSTRUCTOR ====================

    /**
     * Create a new AndroidFirebaseAuth instance.
     *
     * @param activity Activity context for sign-in flows
     * @param webClientId Web client ID from Firebase console (for Google Sign-In)
     */
    public AndroidFirebaseAuth(@NonNull Activity activity, @NonNull String webClientId) {
        this.activity = activity;
        this.firebaseAuth = FirebaseAuth.getInstance();

        initializeGoogleSignIn(webClientId);
        setupAuthStateListener();
    }

    /**
     * Initialize Google Sign-In client.
     */
    private void initializeGoogleSignIn(String webClientId) {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(activity, gso);
    }

    /**
     * Set up Firebase auth state listener.
     */
    private void setupAuthStateListener() {
        firebaseAuthStateListener = new FirebaseAuth.AuthStateListener() {
            @Override
            public void onAuthStateChanged(@NonNull FirebaseAuth firebaseAuth) {
                FirebaseUser user = firebaseAuth.getCurrentUser();
                UserInfo userInfo = user != null ? new UserInfo(user) : null;

                Log.d(TAG, "Auth state changed: " + (userInfo != null ? userInfo.uid : "null"));

                // Clear cached token on sign out
                if (user == null) {
                    cachedIdToken = null;
                    tokenExpiry = 0;
                }

                // Notify listeners
                for (AuthStateListener listener : authStateListeners) {
                    try {
                        listener.onAuthStateChanged(userInfo);
                    } catch (Exception e) {
                        Log.e(TAG, "Error in auth state listener", e);
                    }
                }
            }
        };

        firebaseAuth.addAuthStateListener(firebaseAuthStateListener);
    }

    // ==================== PUBLIC API ====================

    /**
     * Sign in anonymously.
     * Creates a temporary account that can be upgraded later.
     *
     * @param callback Callback for the result
     */
    public void signInAnonymously(AuthCallback callback) {
        Log.d(TAG, "Signing in anonymously");

        firebaseAuth.signInAnonymously()
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        FirebaseUser user = authResult.getUser();
                        Log.d(TAG, "Anonymous sign-in successful: " + user.getUid());
                        callback.onSuccess(new UserInfo(user));
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Anonymous sign-in failed", e);
                        callback.onError(e.getMessage());
                    }
                });
    }

    /**
     * Start Google Sign-In flow.
     * Call handleSignInResult from onActivityResult with RC_SIGN_IN.
     *
     * @param callback Callback for the result (called after handleSignInResult)
     */
    public void signInWithGoogle(AuthCallback callback) {
        Log.d(TAG, "Starting Google Sign-In");

        pendingSignInCallback = callback;

        Intent signInIntent = googleSignInClient.getSignInIntent();
        activity.startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    /**
     * Handle the result from Google Sign-In intent.
     * Call this from Activity.onActivityResult when requestCode == RC_SIGN_IN.
     *
     * @param data The intent data from onActivityResult
     */
    public void handleSignInResult(Intent data) {
        try {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            GoogleSignInAccount account = task.getResult(ApiException.class);

            if (account != null) {
                Log.d(TAG, "Google Sign-In successful, authenticating with Firebase");
                firebaseAuthWithGoogle(account);
            } else {
                notifySignInError("No Google account received");
            }
        } catch (ApiException e) {
            Log.e(TAG, "Google Sign-In failed: " + e.getStatusCode(), e);
            notifySignInError("Google Sign-In failed: " + e.getMessage());
        }
    }

    /**
     * Link anonymous account with Google credential.
     * Allows upgrading an anonymous account to a permanent account.
     *
     * @param callback Callback for the result
     */
    public void linkWithCredential(AuthCallback callback) {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            callback.onError("No user signed in");
            return;
        }

        if (!currentUser.isAnonymous()) {
            callback.onError("User is not anonymous");
            return;
        }

        // Start Google Sign-In for linking
        pendingSignInCallback = new AuthCallback() {
            @Override
            public void onSuccess(UserInfo user) {
                // Account linked successfully
                callback.onSuccess(user);
            }

            @Override
            public void onError(String errorMessage) {
                callback.onError(errorMessage);
            }
        };

        Intent signInIntent = googleSignInClient.getSignInIntent();
        activity.startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    /**
     * Get ID token for Cloud Function authentication.
     * Tokens are cached and refreshed when needed.
     *
     * @param forceRefresh Force token refresh even if cached
     * @param callback Callback for the result
     */
    public void getIdToken(boolean forceRefresh, TokenCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            callback.onError("No user signed in");
            return;
        }

        // Check cache first
        if (!forceRefresh && cachedIdToken != null &&
                System.currentTimeMillis() < tokenExpiry - TOKEN_REFRESH_BUFFER_MS) {
            callback.onSuccess(cachedIdToken);
            return;
        }

        // Get fresh token
        user.getIdToken(forceRefresh)
                .addOnSuccessListener(new OnSuccessListener<GetTokenResult>() {
                    @Override
                    public void onSuccess(GetTokenResult result) {
                        String token = result.getToken();
                        cachedIdToken = token;

                        // Token is valid for 1 hour
                        tokenExpiry = System.currentTimeMillis() + (60 * 60 * 1000);

                        Log.d(TAG, "ID token retrieved successfully");
                        callback.onSuccess(token);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Failed to get ID token", e);
                        callback.onError(e.getMessage());
                    }
                });
    }

    /**
     * Get ID token synchronously with default refresh behavior.
     *
     * @param callback Callback for the result
     */
    public void getIdToken(TokenCallback callback) {
        getIdToken(false, callback);
    }

    /**
     * Sign out the current user.
     */
    public void signOut() {
        Log.d(TAG, "Signing out");

        // Sign out from Firebase
        firebaseAuth.signOut();

        // Sign out from Google
        googleSignInClient.signOut();

        // Clear cached data
        cachedIdToken = null;
        tokenExpiry = 0;
    }

    /**
     * Get the currently signed-in user.
     *
     * @return Current user info or null if not signed in
     */
    @Nullable
    public UserInfo getCurrentUser() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null ? new UserInfo(user) : null;
    }

    /**
     * Check if a user is signed in.
     *
     * @return true if a user is signed in
     */
    public boolean isSignedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    /**
     * Check if current user is anonymous.
     *
     * @return true if current user is anonymous
     */
    public boolean isAnonymous() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        return user != null && user.isAnonymous();
    }

    /**
     * Add an auth state listener.
     *
     * @param listener The listener to add
     */
    public void addAuthStateListener(AuthStateListener listener) {
        if (listener != null && !authStateListeners.contains(listener)) {
            authStateListeners.add(listener);
        }
    }

    /**
     * Remove an auth state listener.
     *
     * @param listener The listener to remove
     */
    public void removeAuthStateListener(AuthStateListener listener) {
        authStateListeners.remove(listener);
    }

    /**
     * Delete the current user's account.
     *
     * @param callback Callback for the result
     */
    public void deleteAccount(AuthCallback callback) {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            callback.onError("No user signed in");
            return;
        }

        user.delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        Log.d(TAG, "Account deleted successfully");
                        callback.onSuccess(null);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Failed to delete account", e);
                        callback.onError(e.getMessage());
                    }
                });
    }

    /**
     * Shutdown and release resources.
     */
    public void shutdown() {
        if (firebaseAuthStateListener != null) {
            firebaseAuth.removeAuthStateListener(firebaseAuthStateListener);
        }

        authStateListeners.clear();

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
     * Authenticate with Firebase using Google credentials.
     */
    private void firebaseAuthWithGoogle(GoogleSignInAccount account) {
        AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser != null && currentUser.isAnonymous()) {
            // Link anonymous account with Google
            currentUser.linkWithCredential(credential)
                    .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                        @Override
                        public void onSuccess(AuthResult authResult) {
                            Log.d(TAG, "Account linked successfully");
                            notifySignInSuccess(new UserInfo(authResult.getUser()));
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.e(TAG, "Failed to link account", e);

                            // If linking fails (account already exists), try signing in instead
                            signInWithFirebaseCredential(credential);
                        }
                    });
        } else {
            // Regular sign-in
            signInWithFirebaseCredential(credential);
        }
    }

    /**
     * Sign in to Firebase with credential.
     */
    private void signInWithFirebaseCredential(AuthCredential credential) {
        firebaseAuth.signInWithCredential(credential)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        Log.d(TAG, "Firebase auth with Google successful");
                        notifySignInSuccess(new UserInfo(authResult.getUser()));
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Firebase auth with Google failed", e);
                        notifySignInError(e.getMessage());
                    }
                });
    }

    /**
     * Notify pending callback of successful sign-in.
     */
    private void notifySignInSuccess(UserInfo user) {
        AuthCallback callback = pendingSignInCallback;
        pendingSignInCallback = null;

        if (callback != null) {
            callback.onSuccess(user);
        }
    }

    /**
     * Notify pending callback of sign-in error.
     */
    private void notifySignInError(String message) {
        AuthCallback callback = pendingSignInCallback;
        pendingSignInCallback = null;

        if (callback != null) {
            callback.onError(message);
        }
    }
}
