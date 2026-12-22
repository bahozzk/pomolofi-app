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

class MiniStreakWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val streak = prefs[PomoWidgetStateKeys.STREAK] ?: 0
            val themeMode = prefs[PomoWidgetStateKeys.THEME_MODE] ?: 0
            val isOled = prefs[PomoWidgetStateKeys.OLED_MODE] ?: true
            val accentColorInt = prefs[PomoWidgetStateKeys.ACCENT_COLOR] ?: 0xFFD4FF2B.toInt()
            val accentColor = Color(accentColorInt)
            
            Content(streak, themeMode, isOled, accentColor)
        }
    }

    @Composable
    private fun Content(streak: Int, themeMode: Int, isOled: Boolean, accentColor: Color) {
        val background = PomoWidgetTheme.getBackgroundColor(themeMode, isOled)
        val contentColor = PomoWidgetTheme.getContentColor(themeMode)
        val secondaryColor = PomoWidgetTheme.getSecondaryContentColor(themeMode)
        val accentProvider = androidx.glance.color.ColorProvider(day = accentColor, night = accentColor)
        
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(background)
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
                modifier = GlanceModifier.fillMaxSize().padding(8.dp)
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_flame),
                    contentDescription = null,
                    modifier = GlanceModifier.size(36.dp),
                    colorFilter = ColorFilter.tint(accentProvider)
                )
                
                Spacer(modifier = GlanceModifier.height(4.dp))
                
                Text(
                    text = streak.toString(),
                    style = TextStyle(
                        color = contentColor,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                
                Text(
                    text = LocalContext.current.getString(R.string.widget_day_streak).uppercase(),
                    style = TextStyle(
                        color = secondaryColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}
