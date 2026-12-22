package com.bahoz.pomolofi.view.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DynamicAmbientBackground(
    accentColor: Color,
    isOledMode: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val effectiveOled = isOledMode && isDark
    
    val backgroundColor = if (effectiveOled) Color.Black else MaterialTheme.colorScheme.background
    val lifecycleOwner = LocalLifecycleOwner.current
    
    val tertiary = MaterialTheme.colorScheme.tertiary
    val orbs = remember(accentColor, effectiveOled) {
        List(if (effectiveOled) 2 else 5) { index ->
            AmbientOrb(
                color = if (index % 2 == 0) accentColor else tertiary,
                isOled = effectiveOled
            )
        }
    }

    LaunchedEffect(lifecycleOwner, isOledMode) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val startTime = System.currentTimeMillis()
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                orbs.forEach { it.update(elapsed) }
                delay(16) // ~60fps
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = backgroundColor)
        
        orbs.forEach { orb ->
            val center = Offset(
                x = orb.x * size.width,
                y = orb.y * size.height
            )
            val radius = orb.radius * size.minDimension
            
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orb.color.copy(alpha = orb.alpha),
                        orb.color.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = radius
                ),
                center = center,
                radius = radius
            )
        }
    }
}

private class AmbientOrb(
    val color: Color,
    val isOled: Boolean
) {
    var x by mutableStateOf(Random.nextFloat())
    var y by mutableStateOf(Random.nextFloat())
    var radius by mutableStateOf(if (isOled) 0.4f else 0.7f + Random.nextFloat() * 0.5f)
    var alpha by mutableStateOf(if (isOled) 0.03f else 0.12f + Random.nextFloat() * 0.18f)
    
    // Increased speed (from 0.0002 to 0.0004 range)
    private val xSpeed = (Random.nextFloat() - 0.5f) * 0.0004f
    private val ySpeed = (Random.nextFloat() - 0.5f) * 0.0004f
    private val phaseShift = Random.nextFloat() * 2 * Math.PI.toFloat()

    fun update(elapsed: Long) {
        x = (0.5f + 0.45f * sin(elapsed.toDouble() * xSpeed + phaseShift).toFloat()).coerceIn(0f, 1f)
        y = (0.5f + 0.45f * cos(elapsed.toDouble() * ySpeed + phaseShift).toFloat()).coerceIn(0f, 1f)
        
        if (!isOled) {
            // Subtle alpha pulse
            alpha = (0.18f + 0.08f * sin(elapsed.toDouble() * 0.0008f + phaseShift).toFloat()).coerceIn(0f, 1f)
        }
    }
}
