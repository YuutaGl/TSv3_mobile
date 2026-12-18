package com.tsv3.mobile.data.config

import android.content.Context

/** Тема и аватар живут на устройстве — сервер хранит только имя и пароль. */
class ThemeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var theme: String
        get() = prefs.getString(KEY_THEME, THEME_DARK) ?: THEME_DARK
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var avatar: String
        get() = prefs.getString(KEY_AVATAR, "") ?: ""
        set(value) = prefs.edit().putString(KEY_AVATAR, value).apply()

    companion object {
        const val THEME_DARK = "dark"
        const val THEME_LIGHT = "light"
        const val THEME_MIDNIGHT = "midnight"
        val ALL = listOf(THEME_DARK, THEME_LIGHT, THEME_MIDNIGHT)

        private const val PREFS = "tsv3_ui"
        private const val KEY_THEME = "theme"
        private const val KEY_AVATAR = "avatar"
    }
}
