package com.sadhna.tracker.data.local

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light Paper"),
    DARK("Dark Ink")
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "sadhna_theme_prefs",
        Context.MODE_PRIVATE
    )

    fun load(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    fun save(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
    }
}
