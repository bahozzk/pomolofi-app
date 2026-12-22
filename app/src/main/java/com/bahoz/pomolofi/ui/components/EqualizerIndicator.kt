package com.bahoz.pomolofi.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun EqualizerIndicator(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier.height(12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        EqualizerBar(isActive, 0, color)
        EqualizerBar(isActive, 1, color)
        EqualizerBar(isActive, 2, color)
    }
}

@Composable
private fun EqualizerBar(
    isActive: Boolean,
    index: Int,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bar_anim")
    
    val heightScale by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 400 + (index * 150),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "height"
    )

    val currentScale by animateFloatAsState(
        targetValue = if (isActive) heightScale else 0.1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "active_scale"
    )

    Box(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight(currentScale)
            .clip(RoundedCornerShape(50))
            .background(color)
    )
}
