package com.bahoz.pomolofi.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.bahoz.pomolofi.service.TimerStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetStateManager {
    private val scope = CoroutineScope(Dispatchers.IO)

    fun updateLiveState(context: Context) {
        scope.launch {
            val manager = GlanceAppWidgetManager(context)
            val pillIds = manager.getGlanceIds(LiveSessionPillWidget::class.java)
            
            pillIds.forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[PomoWidgetStateKeys.TIMER_ACTIVE] = TimerStateManager.isTimerActive.value
                        this[PomoWidgetStateKeys.PLAYING] = TimerStateManager.isPlaying.value
                        this[PomoWidgetStateKeys.TIME_REMAINING] = TimerStateManager.timeRemainingSeconds
                        this[PomoWidgetStateKeys.TOTAL_TIME] = TimerStateManager.totalTimeSeconds
                        this[PomoWidgetStateKeys.FOCUS_MODE] = TimerStateManager.isFocusMode.value
                        this[PomoWidgetStateKeys.STRICT_ZEN] = TimerStateManager.isStrictZen.value
                        
                        // We don't push theme here because it's static-ish, 
                        // but maybe we should if we want to ensure consistency?
                        // Let's keep it lean.
                    }
                }
                LiveSessionPillWidget().update(context, id)
            }
        }
    }

    fun updateStatsState(context: Context, streak: Int, weeklyMinutes: Int, weeklyHistory: List<Boolean>) {
        scope.launch {
            val manager = GlanceAppWidgetManager(context)
            val historyStr = weeklyHistory.joinToString(",") { if (it) "1" else "0" }

            // Update Mini Streak
            manager.getGlanceIds(MiniStreakWidget::class.java).forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[PomoWidgetStateKeys.STREAK] = streak
                    }
                }
                MiniStreakWidget().update(context, id)
            }

            // Update Weekly Dashboard
            manager.getGlanceIds(WeeklyDashboardWidget::class.java).forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[PomoWidgetStateKeys.STREAK] = streak
                        this[PomoWidgetStateKeys.WEEKLY_MINUTES] = weeklyMinutes
                        this[PomoWidgetStateKeys.WEEKLY_HISTORY] = historyStr
                    }
                }
                WeeklyDashboardWidget().update(context, id)
            }
        }
    }

    fun updateTheme(context: Context, themeMode: Int, isOled: Boolean, accentColor: Int) {
        scope.launch {
            val manager = GlanceAppWidgetManager(context)
            val widgets = listOf(
                MiniStreakWidget::class.java to { MiniStreakWidget() },
                WeeklyDashboardWidget::class.java to { WeeklyDashboardWidget() },
                LiveSessionPillWidget::class.java to { LiveSessionPillWidget() }
            )
            
            widgets.forEach { (clazz, provider) ->
                manager.getGlanceIds(clazz).forEach { id ->
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                        prefs.toMutablePreferences().apply {
                            this[PomoWidgetStateKeys.THEME_MODE] = themeMode
                            this[PomoWidgetStateKeys.OLED_MODE] = isOled
                            this[PomoWidgetStateKeys.ACCENT_COLOR] = accentColor
                        }
                    }
                    provider().update(context, id)
                }
            }
        }
    }
}
