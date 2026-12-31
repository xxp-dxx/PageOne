package com.example.data.theme

import android.content.Context
import androidx.core.content.edit
import com.example.data.model.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ThemePreferences {
    private const val PREFS_NAME = "page_one_theme_prefs"
    private const val KEY_THEME = "selected_app_theme"

    private val _currentTheme = MutableStateFlow(AppTheme.LIGHT_BLUE_BLACK)
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val savedId = prefs.getString(KEY_THEME, AppTheme.LIGHT_BLUE_BLACK.id)
                _currentTheme.value = AppTheme.fromId(savedId)
                initialized = true
            }
        }
    }

    fun setTheme(context: Context, theme: AppTheme) {
        _currentTheme.value = theme
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_THEME, theme.id) }
        initialized = true
    }

    fun syncFromRemote(context: Context, remoteThemeId: String?) {
        if (remoteThemeId.isNullOrBlank()) return
        val remote = AppTheme.fromId(remoteThemeId)
        if (_currentTheme.value != remote) {
            setTheme(context, remote)
        }
    }
}
