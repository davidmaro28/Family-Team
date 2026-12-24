package com.example.ui.theme

import android.content.Context

enum class ThemeMode(val label: String) {
    DAY("Día"),
    NIGHT("Noche"),
    SYSTEM("Sistema"),
}

private const val PREFS_NAME = "equilibra_prefs"
private const val KEY_THEME_MODE = "theme_mode"

fun loadThemeMode(context: Context): ThemeMode {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DAY.name)
    return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DAY
}

fun saveThemeMode(context: Context, mode: ThemeMode) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_THEME_MODE, mode.name)
        .apply()
}
