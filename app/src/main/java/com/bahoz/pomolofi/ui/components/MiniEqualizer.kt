package com.bahoz.pomolofi.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun BoxScope.MiniEqualizer(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "equalizer")
    
    @Composable
    fun Bar(duration: Int) {
        val height by infiniteTransition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(duration, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_height"
        )
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight(height)
                .background(color, RoundedCornerShape(1.dp))
        )
    }

    Row(
        modifier = Modifier
            .height(12.dp)
            .width(16.dp)
            .align(Alignment.BottomCenter)
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Bar(duration = 400)
        Bar(duration = 600)
        Bar(duration = 500)
    }
}
