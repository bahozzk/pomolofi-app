package com.bahoz.pomolofi.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

// Helper to generate the 7 Custom Dark/Light Schemes
@Composable
private fun getPaletteScheme(paletteId: Int, isDark: Boolean, isOled: Boolean): androidx.compose.material3.ColorScheme {
    val (primary, secondary) = when (paletteId) {
        0 -> FlamePrimary to FlameSecondary
        1 -> MatchaPrimary to MatchaSecondary
        2 -> OceanPrimary to OceanSecondary
        3 -> LavenderPrimary to LavenderSecondary
        4 -> SunsetPrimary to SunsetSecondary
        5 -> BlossomPrimary to BlossomSecondary
        6 -> AshPrimary to AshSecondary
        else -> FlamePrimary to FlameSecondary
    }

    return if (isDark) {
        val darkBg = if (isOled) Color(0xFF000000) else Color(0xFF121212)
        val darkSurface = if (isOled) Color(0xFF000000) else Color(0xFF1A1A1A)
        val darkSurfaceVariant = if (isOled) Color(0xFF121212) else Color(0xFF2A2A2A)
        darkColorScheme(
            primary = primary,
            secondary = secondary,
            background = darkBg,
            surface = darkSurface,
            surfaceVariant = darkSurfaceVariant,
            outline = BorderSubtle,
            outlineVariant = BorderActive,
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White,
            onSurfaceVariant = Color.White.copy(alpha = 0.7f),
        )
    } else {
        lightColorScheme(
            primary = primary,
            secondary = secondary,
            background = PureWhite,
            surface = PureWhite,
            surfaceVariant = SurfaceElevatedLight,
            outline = BorderSubtleLight,
            outlineVariant = BorderActiveLight,
            onPrimary = Color.White,
            onBackground = TextPrimaryLight,
            onSurface = TextPrimaryLight,
            onSurfaceVariant = TextSecondaryLight,
        )
    }
}

@Composable
fun PomoLofiTheme(
    themeMode: Int = 0, // 0 = System, 1 = Light, 2 = Dark
    isOledPureBlack: Boolean = true,
    selectedPalette: Int = 0,
    isSystemColorSyncEnabled: Boolean = true,
    isPremium: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }

    val useDynamicColor = isPremium && isSystemColorSyncEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme = when {
        useDynamicColor -> {
            val context = LocalContext.current
            if (isDark) {
                val darkBg = if (isOledPureBlack) Color.Black else Color(0xFF121212)
                val darkSurface = if (isOledPureBlack) Color(0xFF000000) else Color(0xFF1A1A1A)
                val darkSurfaceVariant = if (isOledPureBlack) Color(0xFF121212) else Color(0xFF2A2A2A)
                dynamicDarkColorScheme(context).copy(
                    background = darkBg, 
                    surface = darkSurface, 
                    surfaceVariant = darkSurfaceVariant,
                    outline = BorderSubtle, 
                    outlineVariant = BorderActive,
                    onBackground = Color.White, 
                    onSurface = Color.White, 
                    onSurfaceVariant = Color.White.copy(alpha = 0.7f)
                )
            } else {
                dynamicLightColorScheme(context).copy(
                    background = PureWhite, surface = PureWhite, surfaceVariant = SurfaceElevatedLight,
                    outline = BorderSubtleLight, outlineVariant = BorderActiveLight,
                    onBackground = TextPrimaryLight, onSurface = TextPrimaryLight, onSurfaceVariant = TextSecondaryLight
                )
            }
        }
        else -> getPaletteScheme(selectedPalette, isDark, isOledPureBlack)
    }

    val context = LocalContext.current
    if (context is Activity) {
        SideEffect {
            val window = context.window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}