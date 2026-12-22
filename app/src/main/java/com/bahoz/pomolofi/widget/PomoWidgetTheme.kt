package com.bahoz.pomolofi.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider

object PomoWidgetTheme {
    val OLED_BLACK = Color(0xFF000000)
    // Glassmorphic dark background
    val ZEN_GLASS_DARK = Color(0xFF171717)
    val ZEN_LIGHT = Color(0xFFF8FAFC)

    /**
     * Resolves the background color based on app settings.
     * themeMode: 0 = System, 1 = Light, 2 = Dark
     */
    fun getBackgroundColor(themeMode: Int, isOled: Boolean): ColorProvider {
        val darkBg = if (isOled) OLED_BLACK else ZEN_GLASS_DARK.copy(alpha = 0.85f)
        
        return when (themeMode) {
            1 -> androidx.glance.color.ColorProvider(day = ZEN_LIGHT, night = ZEN_LIGHT)
            2 -> androidx.glance.color.ColorProvider(day = darkBg, night = darkBg)
            else -> androidx.glance.color.ColorProvider(day = ZEN_LIGHT, night = darkBg)
        }
    }

    /**
     * Resolves text/icon color with high contrast.
     */
    fun getContentColor(themeMode: Int): ColorProvider {
        return when (themeMode) {
            1 -> androidx.glance.color.ColorProvider(day = Color(0xFF0F172A), night = Color(0xFF0F172A))
            2 -> androidx.glance.color.ColorProvider(day = Color.White, night = Color.White)
            else -> androidx.glance.color.ColorProvider(day = Color(0xFF0F172A), night = Color.White)
        }
    }

    /**
     * Resolves secondary text/icon color with medium contrast.
     */
    fun getSecondaryContentColor(themeMode: Int): ColorProvider {
        val lightSecondary = Color(0xFF64748B)
        val darkSecondary = Color.White.copy(alpha = 0.65f)
        return when (themeMode) {
            1 -> androidx.glance.color.ColorProvider(day = lightSecondary, night = lightSecondary)
            2 -> androidx.glance.color.ColorProvider(day = darkSecondary, night = darkSecondary)
            else -> androidx.glance.color.ColorProvider(day = lightSecondary, night = darkSecondary)
        }
    }

    /**
     * Wraps a static color for Glance.
     */
    fun getAccentColor(accentColor: Color): ColorProvider {
        return androidx.glance.color.ColorProvider(day = accentColor, night = accentColor)
    }
}
