package com.bahoz.pomolofi.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object PreferencesKeys {
        val IS_LOOP_MODE_ENABLED = booleanPreferencesKey("is_loop_mode_enabled")
        val TARGET_CYCLES = intPreferencesKey("target_cycles")
        val SHORT_BREAK_DURATION = intPreferencesKey("short_break_duration")
        val LONG_BREAK_DURATION = intPreferencesKey("long_break_duration")
        val WHITELISTED_PACKAGES = stringSetPreferencesKey("whitelisted_packages")
    }

    val isLoopModeEnabledFlow: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[PreferencesKeys.IS_LOOP_MODE_ENABLED] ?: false
    }

    val targetCyclesFlow: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[PreferencesKeys.TARGET_CYCLES] ?: 4
    }

    val shortBreakDurationFlow: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[PreferencesKeys.SHORT_BREAK_DURATION] ?: 5
    }

    val longBreakDurationFlow: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[PreferencesKeys.LONG_BREAK_DURATION] ?: 15
    }

    val whitelistedPackagesFlow: Flow<Set<String>> = context.settingsDataStore.data.map { preferences ->
        preferences[PreferencesKeys.WHITELISTED_PACKAGES] ?: emptySet()
    }

    suspend fun setLoopModeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_LOOP_MODE_ENABLED] = enabled
        }
    }

    suspend fun setTargetCycles(cycles: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.TARGET_CYCLES] = cycles
        }
    }

    suspend fun setShortBreakDuration(minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.SHORT_BREAK_DURATION] = minutes
        }
    }

    suspend fun setLongBreakDuration(minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.LONG_BREAK_DURATION] = minutes
        }
    }

    suspend fun setWhitelistedPackages(packages: Set<String>) {
        context.settingsDataStore.edit { preferences ->
            preferences[PreferencesKeys.WHITELISTED_PACKAGES] = packages
        }
    }

    suspend fun toggleWhitelistedPackage(packageName: String) {
        context.settingsDataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.WHITELISTED_PACKAGES] ?: emptySet()
            val new = if (current.contains(packageName)) {
                current - packageName
            } else {
                current + packageName
            }
            preferences[PreferencesKeys.WHITELISTED_PACKAGES] = new
        }
    }
}
