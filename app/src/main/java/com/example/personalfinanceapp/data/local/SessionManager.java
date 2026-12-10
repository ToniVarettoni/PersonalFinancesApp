package com.example.personalfinanceapp.data.local;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Gestiona la sesión persistente del usuario activo mediante SharedPreferences.
 */
public class SessionManager {

    private static final String PREF_NAME = "finance_session_prefs";
    private static final String KEY_USER_ID = "logged_user_id";
    private static final String KEY_USER_NAME = "logged_user_name";
    private static final String KEY_USER_EMAIL = "logged_user_email";
    private static final String KEY_BASE_CURRENCY = "logged_base_currency";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(long userId, String name, String email, String baseCurrency) {
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_BASE_CURRENCY, baseCurrency)
                .apply();
    }

    public boolean isLoggedIn() {
        return getUserId() > 0;
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1L);
    }

    public String getUserName() {
        return prefs.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "");
    }

    public String getBaseCurrency() {
        return prefs.getString(KEY_BASE_CURRENCY, "EUR");
    }

    public void setBaseCurrency(String baseCurrency) {
        prefs.edit().putString(KEY_BASE_CURRENCY, baseCurrency).apply();
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
