package com.example.ui.theme

import android.content.Context

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Follow device"),
    LIGHT("Light", "Fresh sage"),
    DARK("Dark", "Night forest");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

object ThemePreferences {
    private const val PREFS_NAME = "mera_khana_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    fun loadThemeMode(context: Context): ThemeMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.fromRaw(raw)
    }

    fun saveThemeMode(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }
}
