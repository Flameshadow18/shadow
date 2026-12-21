package com.example.ui.theme

import android.content.Context
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.txt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(
    val code: String,
    val labelFr: String
) {
    SYSTEM("system", "Système"),
    LIGHT("light", "Clair"),
    DARK("dark", "Sombre");

    fun localizedLabel(lang: AppLanguage = LanguagePreferences.currentLanguage): String = when (this) {
        SYSTEM -> txt("Système", "System", "Sistema", lang)
        LIGHT -> txt("Clair", "Light", "Claro", lang)
        DARK -> txt("Sombre", "Dark", "Oscuro", lang)
    }

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: LIGHT
    }
}

object ThemePreferences {
    private const val PREFS_NAME = "app_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    private val _themeModeFlow = MutableStateFlow(AppThemeMode.LIGHT)
    val themeModeFlow: StateFlow<AppThemeMode> = _themeModeFlow.asStateFlow()

    fun getThemeMode(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val loaded = AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.code))
        if (_themeModeFlow.value != loaded) {
            _themeModeFlow.value = loaded
        }
        return loaded
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeModeFlow.value = mode
    }

    fun toggleLightDark(context: Context, currentlyDark: Boolean): AppThemeMode {
        val next = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(context, next)
        return next
    }
}
