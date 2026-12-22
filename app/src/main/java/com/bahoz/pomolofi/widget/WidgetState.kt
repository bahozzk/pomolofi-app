package com.bahoz.pomolofi.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.state.PreferencesGlanceStateDefinition
import kotlinx.serialization.Serializable

@Serializable
data class PomoWidgetState(
    val streak: Int = 0,
    val weeklyFocusMinutes: Int = 0,
    val weeklyHistory: List<Boolean> = List(7) { false }, // Mon-Sun
    val isTimerActive: Boolean = false,
    val isPlaying: Boolean = false,
    val timeRemainingSeconds: Int = 25 * 60,
    val totalTimeSeconds: Int = 25 * 60,
    val isFocusMode: Boolean = true,
    val isStrictZen: Boolean = false,
    val isOledMode: Boolean = true,
    val accentColor: Int = 0xFFD4FF2B.toInt()
)

object PomoWidgetStateKeys {
    val STREAK = intPreferencesKey("streak")
    val WEEKLY_MINUTES = intPreferencesKey("weekly_minutes")
    val WEEKLY_HISTORY = stringPreferencesKey("weekly_history") // "1,0,1..."
    val TIMER_ACTIVE = booleanPreferencesKey("timer_active")
    val PLAYING = booleanPreferencesKey("playing")
    val TIME_REMAINING = intPreferencesKey("time_remaining")
    val TOTAL_TIME = intPreferencesKey("total_time")
    val FOCUS_MODE = booleanPreferencesKey("focus_mode")
    val STRICT_ZEN = booleanPreferencesKey("strict_zen")
    val THEME_MODE = intPreferencesKey("theme_mode") // 0: System, 1: Light, 2: Dark
    val OLED_MODE = booleanPreferencesKey("oled_mode")
    val ACCENT_COLOR = intPreferencesKey("accent_color")
}
