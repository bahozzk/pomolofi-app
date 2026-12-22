package com.bahoz.pomolofi.view.session

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.ui.theme.TextPrimary
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset

@Composable
fun SessionTimer(
    timeString: String,
    progress: Float,
    totalTimeSeconds: Int,
    isFocusMode: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val progressColor by animateColorAsState(
        if (isFocusMode) MaterialTheme.colorScheme.primary else Color(0xFFFF9500),
        animationSpec = tween(500),
        label = "progress_color"
    )

    // Calculate the target progress: if playing, we look ahead by 1 second to start animating immediately.
    val targetProgress = if (isPlaying && totalTimeSeconds > 0) {
        (progress - (1f / totalTimeSeconds)).coerceAtLeast(0f)
    } else {
        progress
    }

    // Smoothly animate the progress value to avoid 1-second jumps.
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (isPlaying) {
            tween(durationMillis = 1000, easing = LinearEasing)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow)
        },
        label = "smooth_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(280.dp)
    ) {
        // Background Track
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = Color.White.copy(alpha = 0.05f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            )
            
            // Active Progress
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            )

            // OPTIONAL: "Burning Match" Tip Glow
            if (animatedProgress > 0f && animatedProgress < 1f) {
                val angleRad = Math.toRadians((animatedProgress * 360.0) - 90.0)
                val radius = size.width / 2
                val tipX = center.x + radius * Math.cos(angleRad).toFloat()
                val tipY = center.y + radius * Math.sin(angleRad).toFloat()

                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(progressColor.copy(alpha = 0.8f), Color.Transparent),
                        center = Offset(tipX, tipY),
                        radius = 20.dp.toPx()
                    ),
                    center = Offset(tipX, tipY),
                    radius = 20.dp.toPx()
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeString,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Light,
                    shadow = Shadow(
                        color = progressColor.copy(alpha = 0.3f),
                        blurRadius = 20f,
                        offset = Offset(0f, 0f)
                    )
                ),
                color = TextPrimary
            )
        }
    }
}
