package com.ian.grithaul.utils

import android.content.Context
import android.content.SharedPreferences

class SharedPrefsHelper(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(
            Constants.PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun saveUser(
        userId: String,
        name: String,
        email: String,
        role: String
    ) {

        prefs.edit()
            .putString(Constants.KEY_USER_ID, userId)
            .putString(Constants.KEY_USER_NAME, name)
            .putString(Constants.KEY_USER_EMAIL, email)
            .putString(Constants.KEY_USER_ROLE, role)
            .putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            .apply()
    }

    fun getUserId(): String {
        return prefs.getString(Constants.KEY_USER_ID, "") ?: ""
    }

    fun getUserName(): String {
        return prefs.getString(Constants.KEY_USER_NAME, "") ?: ""
    }

    fun getUserEmail(): String {
        return prefs.getString(Constants.KEY_USER_EMAIL, "") ?: ""
    }

    fun getUserRole(): String {
        return prefs.getString(Constants.KEY_USER_ROLE, "") ?: ""
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(Constants.KEY_IS_LOGGED_IN, false)
    }

    fun logout() {

        prefs.edit()
            .clear()
            .apply()
    }
}

