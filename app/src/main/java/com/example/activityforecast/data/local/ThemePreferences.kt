package com.example.activityforecast.data.local

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Lists the supported app appearance options for adaptive light and dark theming.
// Defaults to SYSTEM so the app automatically respects the device appearance setting.
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    fun next(): ThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> SYSTEM
    }
}

// Abstracts reading and saving the user's preferred light/dark theme mode.
// Interface-driven so ViewModel unit tests can mock theme storage cleanly.
interface ThemePreferenceStore {
    fun getThemeMode(): ThemeMode
    fun saveThemeMode(mode: ThemeMode)
}

// Persists the user's selected light/dark theme mode locally using SharedPreferences.
// Keeps theme preferences lightweight and immediately available on cold start.
@Singleton
class ThemePreferences @Inject constructor(
    @ApplicationContext context: Context
) : ThemePreferenceStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getThemeMode(): ThemeMode {
        val stored = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == stored } ?: ThemeMode.SYSTEM
    }

    override fun saveThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    companion object {
        private const val PREFS_NAME = "activity_forecast_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
