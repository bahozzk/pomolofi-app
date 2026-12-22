package com.bahoz.pomolofi.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bahoz.pomolofi.widget.WidgetStateManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_settings")

/**
 * Repository to manage theme preferences using DataStore.
 */
class ThemePreferences(private val context: Context) {

    companion object {
        val THEME_MODE = intPreferencesKey("theme_mode") // 0: System, 1: Light, 2: Dark
        val IS_OLED_PURE_BLACK = booleanPreferencesKey("is_oled_pure_black") // true or false
        val SELECTED_PALETTE = intPreferencesKey("selected_palette") // 0 to 6
        val IS_SYSTEM_COLOR_SYNC_ENABLED = booleanPreferencesKey("is_system_color_sync_enabled")

        // Map Palette ID to Primary Color
        fun getPrimaryColorForPalette(paletteId: Int): Int {
            return when (paletteId) {
                0 -> 0xFF9AA0A6.toInt() // Flame
                1 -> 0xFF88B04B.toInt() // Matcha
                2 -> 0xFF005F73.toInt() // Ocean
                3 -> 0xFFB08CFF.toInt() // Lavender
                4 -> 0xFFF4A261.toInt() // Sunset
                5 -> 0xFFFFB7B2.toInt() // Blossom
                6 -> 0xFF9E9E9E.toInt() // Ash
                else -> 0xFF9AA0A6.toInt()
            }
        }
    }

    val themeModeFlow: Flow<Int> = context.themeDataStore.data.map { preferences ->
        preferences[THEME_MODE] ?: 0
    }

    val isOledPureBlackFlow: Flow<Boolean> = context.themeDataStore.data.map { preferences ->
        preferences[IS_OLED_PURE_BLACK] ?: true
    }

    val selectedPaletteFlow: Flow<Int> = context.themeDataStore.data.map { preferences ->
        preferences[SELECTED_PALETTE] ?: 0
    }

    val isSystemColorSyncEnabledFlow: Flow<Boolean> = context.themeDataStore.data.map { preferences ->
        preferences[IS_SYSTEM_COLOR_SYNC_ENABLED] ?: true
    }

    suspend fun setThemeMode(mode: Int) {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
            
            // Sync with Widgets
            val isOled = preferences[IS_OLED_PURE_BLACK] ?: true
            val paletteId = preferences[SELECTED_PALETTE] ?: 0
            WidgetStateManager.updateTheme(context, mode, isOled, getPrimaryColorForPalette(paletteId))
        }
    }

    suspend fun setOledPureBlack(enabled: Boolean) {
        context.themeDataStore.edit { preferences ->
            preferences[IS_OLED_PURE_BLACK] = enabled
            
            // Sync with Widgets
            val themeMode = preferences[THEME_MODE] ?: 0
            val paletteId = preferences[SELECTED_PALETTE] ?: 0
            WidgetStateManager.updateTheme(context, themeMode, enabled, getPrimaryColorForPalette(paletteId))
        }
    }

    suspend fun setSelectedPalette(paletteId: Int) {
        context.themeDataStore.edit { preferences ->
            preferences[SELECTED_PALETTE] = paletteId
            
            // Sync with Widgets
            val themeMode = preferences[THEME_MODE] ?: 0
            val isOled = preferences[IS_OLED_PURE_BLACK] ?: true
            WidgetStateManager.updateTheme(context, themeMode, isOled, getPrimaryColorForPalette(paletteId))
        }
    }

    suspend fun setSystemColorSyncEnabled(enabled: Boolean) {
        context.themeDataStore.edit { preferences ->
            preferences[IS_SYSTEM_COLOR_SYNC_ENABLED] = enabled
        }
    }

    suspend fun resetToDefaults() {
        context.themeDataStore.edit { preferences ->
            preferences[THEME_MODE] = 0
            preferences[IS_OLED_PURE_BLACK] = true
            preferences[SELECTED_PALETTE] = 0
            preferences[IS_SYSTEM_COLOR_SYNC_ENABLED] = true
            
            WidgetStateManager.updateTheme(context, 0, true, getPrimaryColorForPalette(0))
        }
    }
}
