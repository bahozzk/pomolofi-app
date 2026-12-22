package com.bahoz.pomolofi.view.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bahoz.pomolofi.ui.theme.*
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DynamicTimeOledBackground() {
    val calendar = Calendar.getInstance()
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    
    // OLED-friendly adaptive colors
    val targetColor = when (hour) {
        in 6..10 -> Color(0xFF1A1A2E) // Dawn
        in 11..16 -> Color(0xFF0F0F1B) // Day
        in 17..20 -> Color(0xFF1B0F1B) // Sunset
        else -> Color.Black // Night
    }
    
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(2000),
        label = "bg_color"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = animatedColor)
        }
        MistAuroraEffect()
    }
}

@Composable
fun MistAuroraEffect() {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .blur(100.dp)
    ) {
        val center = Offset(size.width / 2, size.height / 1.5f)
        val radius = size.width * 0.8f
        
        val x = center.x + cos(phase) * 100
        val y = center.y + sin(phase) * 50

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF6C63FF).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(x, y),
                radius = radius
            ),
            radius = radius,
            center = Offset(x, y)
        )
    }
}
