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
    private static final String KEY_REMEMBER_ME = "remember_me";

    /**
     * Indica si el usuario inició sesión durante la ejecución actual de la app.
     * Al ser static vive en memoria: se pierde cuando Android cierra el proceso,
     * así que "Mantener sesión iniciada" solo afecta al volver a abrir la app.
     */
    private static boolean sessionActiveInThisRun = false;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(long userId, String name, String email, String baseCurrency, boolean rememberMe) {
        sessionActiveInThisRun = true;
        prefs.edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_BASE_CURRENCY, baseCurrency)
                .putBoolean(KEY_REMEMBER_ME, rememberMe)
                .apply();
    }

    public void saveSession(long userId, String name, String email, String baseCurrency) {
        saveSession(userId, name, email, baseCurrency, true);
    }

    public boolean isLoggedIn() {
        return getUserId() > 0 && (isRememberMeEnabled() || sessionActiveInThisRun);
    }

    public boolean isRememberMeEnabled() {
        return prefs.getBoolean(KEY_REMEMBER_ME, true);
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
        sessionActiveInThisRun = false;
        prefs.edit().clear().apply();
    }
}
