package com.example.rozvrhnotif.data

import android.content.Context
import android.content.Context.MODE_PRIVATE

object Settings {
    private const val PREFS = "rozvrh_prefs"
    private const val KEY_NOTIFS = "notifs_enabled"

    fun isNotificationsEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, MODE_PRIVATE)
            .getBoolean(KEY_NOTIFS, true) // default ON
    }

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, MODE_PRIVATE)
            .edit().putBoolean(KEY_NOTIFS, enabled).apply()
    }
}
