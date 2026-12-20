package com.example.playit;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "playit_user_session";
    private static final String KEY_LOGGED_IN = "is_logged_in";
    private static final String KEY_EMAIL = "user_email";
    private static final String KEY_DISPLAY_NAME = "user_display_name";
    private static final String KEY_PHOTO_URI = "user_photo_uri";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUser(String email, String displayName, String photoUri) {
        prefs.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putString(KEY_EMAIL, email != null ? email : "")
                .putString(KEY_DISPLAY_NAME, displayName != null ? displayName : "")
                .putString(KEY_PHOTO_URI, photoUri != null ? photoUri : "")
                .apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getDisplayName() {
        return prefs.getString(KEY_DISPLAY_NAME, "");
    }

    public String getPhotoUri() {
        return prefs.getString(KEY_PHOTO_URI, "");
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}