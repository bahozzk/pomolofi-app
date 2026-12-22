package com.bahoz.pomolofi.view.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun ModeToggle(
    isFocusMode: Boolean,
    accentColor: Color,
    onSetMode: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    
    var containerWidth by remember { mutableStateOf(0f) }
    val tabWidth = if (containerWidth > 0) containerWidth / 2f else 0f
    
    val indicatorOffset by animateFloatAsState(
        targetValue = if (isFocusMode) 0f else tabWidth,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = 0.75f
        ),
        label = "indicator_offset"
    )

    // High contrast adaptive container background
    val containerBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Box(
        modifier = Modifier
            .width(280.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(50))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .onGloballyPositioned { containerWidth = it.size.width.toFloat() }
            .padding(4.dp)
    ) {
        // Sliding Indicator
        if (tabWidth > 0) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffset.roundToInt(), 0) }
                    .width(with(density) { (tabWidth - 8.dp.toPx()).toDp() })
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
            )
        }

        Row(modifier = Modifier.fillMaxSize()) {
            ModeTab(
                text = "CONCENTREZ-VOUS",
                isSelected = isFocusMode,
                modifier = Modifier.weight(1f),
                onClick = { 
                    if (!isFocusMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetMode(true)
                    }
                }
            )
            ModeTab(
                text = "PAUSE",
                isSelected = !isFocusMode,
                modifier = Modifier.weight(1f),
                onClick = { 
                    if (isFocusMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetMode(false)
                    }
                }
            )
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textColor by animateColorAsState(
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        },
        animationSpec = tween(400),
        label = "tab_text"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 1.sp,
                fontSize = 11.sp
            )
        )
    }
}
