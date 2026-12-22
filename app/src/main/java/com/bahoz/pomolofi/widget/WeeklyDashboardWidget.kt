package com.bahoz.pomolofi.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.*
import com.bahoz.pomolofi.MainActivity
import com.bahoz.pomolofi.R
import androidx.datastore.preferences.core.Preferences

class WeeklyDashboardWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val streak = prefs[PomoWidgetStateKeys.STREAK] ?: 0
            val weeklyMinutes = prefs[PomoWidgetStateKeys.WEEKLY_MINUTES] ?: 0
            val weeklyHistoryStr = prefs[PomoWidgetStateKeys.WEEKLY_HISTORY] ?: "0,0,0,0,0,0,0"
            val weeklyHistory = weeklyHistoryStr.split(",").map { it == "1" }
            
            val themeMode = prefs[PomoWidgetStateKeys.THEME_MODE] ?: 0
            val isOled = prefs[PomoWidgetStateKeys.OLED_MODE] ?: true
            val accentColorInt = prefs[PomoWidgetStateKeys.ACCENT_COLOR] ?: 0xFFD4FF2B.toInt()
            val accentColor = Color(accentColorInt)

            Content(streak, weeklyMinutes, weeklyHistory, themeMode, isOled, accentColor)
        }
    }

    @Composable
    private fun Content(
        streak: Int, 
        weeklyMinutes: Int, 
        weeklyHistory: List<Boolean>, 
        themeMode: Int,
        isOled: Boolean, 
        accentColor: Color
    ) {
        val background = PomoWidgetTheme.getBackgroundColor(themeMode, isOled)
        val contentColor = PomoWidgetTheme.getContentColor(themeMode)
        val secondaryColor = PomoWidgetTheme.getSecondaryContentColor(themeMode)
        val accentProvider = androidx.glance.color.ColorProvider(day = accentColor, night = accentColor)
        val context = LocalContext.current
        
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(background)
                .cornerRadius(28.dp)
                .padding(20.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Top Section: Stats
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Streak
                Row(modifier = GlanceModifier.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_flame),
                        contentDescription = null,
                        modifier = GlanceModifier.size(32.dp),
                        colorFilter = ColorFilter.tint(accentProvider)
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                    Column {
                        Text(
                            text = streak.toString(),
                            style = TextStyle(color = contentColor, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = context.getString(R.string.widget_day_streak).uppercase(),
                            style = TextStyle(color = secondaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                
                // Weekly Time
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_timer),
                        contentDescription = null,
                        modifier = GlanceModifier.size(32.dp),
                        colorFilter = ColorFilter.tint(accentProvider)
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${weeklyMinutes}m",
                            style = TextStyle(color = contentColor, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = context.getString(R.string.widget_weekly_focus).uppercase(),
                            style = TextStyle(color = secondaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
            
            Spacer(modifier = GlanceModifier.height(24.dp))
            
            // Bottom Section: 7-Day History
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.Bottom
            ) {
                val days = listOf(
                    R.string.widget_mon, R.string.widget_tue, R.string.widget_wed,
                    R.string.widget_thu, R.string.widget_fri, R.string.widget_sat, R.string.widget_sun
                )
                
                days.forEachIndexed { index, dayRes ->
                    val isActive = weeklyHistory.getOrElse(index) { false }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = GlanceModifier.defaultWeight()
                    ) {
                        Box(
                            modifier = GlanceModifier.size(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isActive) {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_widget_flame),
                                    contentDescription = null,
                                    modifier = GlanceModifier.size(18.dp),
                                    colorFilter = ColorFilter.tint(accentProvider)
                                )
                            } else {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_widget_dot),
                                    contentDescription = null,
                                    modifier = GlanceModifier.size(8.dp),
                                    colorFilter = ColorFilter.tint(secondaryColor)
                                )
                            }
                        }
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text(
                            text = context.getString(dayRes).uppercase(),
                            style = TextStyle(color = secondaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
