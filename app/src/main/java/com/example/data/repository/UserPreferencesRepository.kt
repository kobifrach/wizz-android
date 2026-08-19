package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences

class UserPreferencesRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("wizz_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USERNAME = "pref_username"
        private const val KEY_PASSWORD = "pref_password"
        private const val KEY_REMEMBER = "pref_remember"
    }

    fun saveCredentials(username: String, password: String, remember: Boolean) {
        if (remember) {
            prefs.edit()
                .putString(KEY_USERNAME, username)
                .putString(KEY_PASSWORD, password)
                .putBoolean(KEY_REMEMBER, true)
                .apply()
        } else {
            prefs.edit()
                .remove(KEY_USERNAME)
                .remove(KEY_PASSWORD)
                .putBoolean(KEY_REMEMBER, false)
                .apply()
        }
    }

    fun getSavedUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""
    fun getSavedPassword(): String = prefs.getString(KEY_PASSWORD, "") ?: ""
    fun isRemembered(): Boolean = prefs.getBoolean(KEY_REMEMBER, true)
}
