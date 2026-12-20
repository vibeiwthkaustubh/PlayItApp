package com.example.playit;

import android.content.Context;
import android.net.Uri;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;


public class GoogleAuthHelper {

    private static final String TAG = "PlayItAuth";

    // TODO: Replace with your Google Cloud OAuth 2.0 Web Client ID (NOT the Android Client ID)
    public static final String WEB_CLIENT_ID = "313362684322-sk3okor579cbn8qd2p73t594a5cd9h4u.apps.googleusercontent.com";

    public interface AuthCallback {
        void onSuccess(String email, String displayName, String photoUri);
        void onError(String message);
    }

    public interface SignOutCallback {
        void onSignedOut();
    }

    private final CredentialManager credentialManager;
    private final SessionManager sessionManager;

    public GoogleAuthHelper(Context context) {
        this.credentialManager = CredentialManager.create(context);
        this.sessionManager = new SessionManager(context);
    }

    /**
     * Bottom-sheet sign-in (GetGoogleIdOption).
     * Tries authorized accounts first; falls back to all accounts if none are authorized yet.
     */
    public void launchBottomSheetSignIn(Context activityContext, AuthCallback callback) {
        requestGoogleId(activityContext, true, callback);
    }

    private void requestGoogleId(Context activityContext, boolean authorizedOnly, AuthCallback callback) {
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(authorizedOnly)
                .setServerClientId(WEB_CLIENT_ID)
                .setAutoSelectEnabled(authorizedOnly)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        credentialManager.getCredentialAsync(
                activityContext,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activityContext),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleCredential(result.getCredential(), callback);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (authorizedOnly && e instanceof NoCredentialException) {
                            requestGoogleId(activityContext, false, callback);
                        } else {
                            Log.e(TAG, "Bottom sheet sign-in error: " + e.getMessage());
                            callback.onError(e.getMessage() != null ? e.getMessage() : "Sign-in cancelled");
                        }
                    }
                }
        );
    }

    /**
     * Explicit "Sign in with Google" button flow (GetSignInWithGoogleOption).
     */
    public void launchButtonSignIn(Context activityContext, AuthCallback callback) {
        GetSignInWithGoogleOption signInOption = new GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build();

        credentialManager.getCredentialAsync(
                activityContext,
                request,
                new CancellationSignal(),
                ContextCompat.getMainExecutor(activityContext),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleCredential(result.getCredential(), callback);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        Log.e(TAG, "Button sign-in error: " + e.getMessage());
                        callback.onError(e.getMessage() != null ? e.getMessage() : "Sign-in failed");
                    }
                }
        );
    }

    private void handleCredential(Credential credential, AuthCallback callback) {
        if (credential instanceof CustomCredential
                && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            try {
                GoogleIdTokenCredential googleCred =
                        GoogleIdTokenCredential.createFrom(credential.getData());

                String email = googleCred.getId();
                String displayName = googleCred.getDisplayName();
                Uri photo = googleCred.getProfilePictureUri();
                String photoUri = photo != null ? photo.toString() : "";

                sessionManager.saveUser(email, displayName, photoUri);
                callback.onSuccess(email, displayName, photoUri);
            } catch (Exception e) {
                Log.e(TAG, "Failed to parse Google ID token", e);
                callback.onError("Invalid Google credential");
            }
        } else {
            callback.onError("Unexpected credential type");
        }
    }

    /**
     * Clears local session immediately and notifies Credential Manager providers in the background.
     */
    public void signOut(Context context, SignOutCallback callback) {
        sessionManager.clearSession();

        // Update UI and navigate immediately without waiting on Play Services
        if (callback != null) {
            callback.onSignedOut();
        }

        try {
            Context appContext = context.getApplicationContext();
            ClearCredentialStateRequest clearRequest = new ClearCredentialStateRequest();
            credentialManager.clearCredentialStateAsync(
                    clearRequest,
                    new CancellationSignal(),
                    ContextCompat.getMainExecutor(appContext),
                    new CredentialManagerCallback<Void, ClearCredentialException>() {
                        @Override
                        public void onResult(Void result) {
                            Log.d(TAG, "Credential state cleared");
                        }

                        @Override
                        public void onError(@NonNull ClearCredentialException e) {
                            Log.e(TAG, "Clear credential state error: " + e.getMessage());
                        }
                    }
            );
        } catch (Exception e) {
            Log.e(TAG, "Clear credential state failed: " + e.getMessage());
        }
    }
}