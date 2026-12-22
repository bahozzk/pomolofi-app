package com.bahoz.pomolofi.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.*
import com.bahoz.pomolofi.MainActivity
import com.bahoz.pomolofi.R
import androidx.datastore.preferences.core.Preferences
import android.content.Intent

class LiveSessionPillWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val isTimerActive = prefs[PomoWidgetStateKeys.TIMER_ACTIVE] ?: false
            val isPlaying = prefs[PomoWidgetStateKeys.PLAYING] ?: false
            val timeRemaining = prefs[PomoWidgetStateKeys.TIME_REMAINING] ?: (25 * 60)
            val isFocusMode = prefs[PomoWidgetStateKeys.FOCUS_MODE] ?: true
            val isStrictZen = prefs[PomoWidgetStateKeys.STRICT_ZEN] ?: false
            
            val themeMode = prefs[PomoWidgetStateKeys.THEME_MODE] ?: 0
            val isOled = prefs[PomoWidgetStateKeys.OLED_MODE] ?: true
            val accentColorInt = prefs[PomoWidgetStateKeys.ACCENT_COLOR] ?: 0xFFD4FF2B.toInt()
            val accentColor = Color(accentColorInt)

            Content(isTimerActive, isPlaying, timeRemaining, isFocusMode, isStrictZen, themeMode, isOled, accentColor)
        }
    }

    @Composable
    private fun Content(
        isTimerActive: Boolean,
        isPlaying: Boolean,
        timeRemaining: Int,
        isFocusMode: Boolean,
        isStrictZen: Boolean,
        themeMode: Int,
        isOled: Boolean,
        accentColor: Color
    ) {
        val background = PomoWidgetTheme.getBackgroundColor(themeMode, isOled)
        val contentColor = PomoWidgetTheme.getContentColor(themeMode)
        val accentProvider = PomoWidgetTheme.getAccentColor(accentColor)
        val secondaryColor = PomoWidgetTheme.getSecondaryContentColor(themeMode)
        val context = LocalContext.current
        
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(background)
                .cornerRadius(50.dp) // Pill shape
                .padding(horizontal = 20.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isTimerActive) {
                // IDLE State
                Text(
                    text = context.getString(R.string.widget_ready_to_focus),
                    style = TextStyle(color = contentColor, fontSize = 16.sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight()
                )
                
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_play),
                    contentDescription = null,
                    modifier = GlanceModifier.size(32.dp).clickable(actionRunCallback<StartAction>()),
                    colorFilter = ColorFilter.tint(accentProvider)
                )
            } else {
                // ACTIVE State
                val minutes = timeRemaining / 60
                val seconds = timeRemaining % 60
                val timeStr = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = timeStr,
                        style = TextStyle(color = accentProvider, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (isStrictZen) context.getString(R.string.strict_zen).uppercase()
                               else if (isFocusMode) context.getString(R.string.focus_mode).uppercase()
                               else context.getString(R.string.break_mode).uppercase(),
                        style = TextStyle(color = secondaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Pause/Resume
                    Image(
                        provider = ImageProvider(if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
                        contentDescription = null,
                        modifier = GlanceModifier.size(32.dp).clickable(actionRunCallback<ToggleAction>()),
                        colorFilter = ColorFilter.tint(contentColor)
                    )
                    Spacer(modifier = GlanceModifier.width(16.dp))
                    // Stop
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_stop),
                        contentDescription = null,
                        modifier = GlanceModifier.size(32.dp).clickable(actionRunCallback<StopAction>()),
                        colorFilter = ColorFilter.tint(androidx.glance.color.ColorProvider(day = Color(0xFFFF4B4B), night = Color(0xFFFF4B4B)))
                    )
                }
            }
        }
    }
}

class StartAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val intent = Intent(context, com.bahoz.pomolofi.service.TimerService::class.java).apply {
            action = com.bahoz.pomolofi.service.TimerService.ACTION_START_TIMER
        }
        context.startForegroundService(intent)
    }
}

class ToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val intent = Intent(context, com.bahoz.pomolofi.service.TimerService::class.java).apply {
            action = com.bahoz.pomolofi.service.TimerService.ACTION_TOGGLE_TIMER
        }
        context.startForegroundService(intent)
    }
}

class StopAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val intent = Intent(context, com.bahoz.pomolofi.service.TimerService::class.java).apply {
            action = com.bahoz.pomolofi.service.TimerService.ACTION_STOP
        }
        context.startForegroundService(intent)
    }
}
