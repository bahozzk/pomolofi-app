package com.bahoz.pomolofi.view.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FuseStartButton(
    accentColor: Color,
    shouldResetStrictAnimation: Boolean,
    onToggleTimer: () -> Unit,
    onStartStrictZen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fillingProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var pressJob by remember { mutableStateOf<Job?>(null) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(shouldResetStrictAnimation) {
        if (shouldResetStrictAnimation) {
            pressJob?.cancel()
            fillingProgress.snapTo(0f)
        }
    }

    LaunchedEffect(fillingProgress.value) {
        if (fillingProgress.value > 0f && fillingProgress.value < 1f) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val isPressed = fillingProgress.value > 0f
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioLowBouncy
        ),
        label = "scale"
    )

    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .height(72.dp)
            .fillMaxWidth(0.8f)
            .clip(RoundedCornerShape(50))
            .background(
                brush = Brush.horizontalGradient(
                    colors = if (isPressed) 
                        listOf(surfaceVariant, surfaceVariant.copy(alpha = 0.8f))
                    else 
                        listOf(accentColor, accentColor.copy(alpha = 0.7f))
                )
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val startTime = down.uptimeMillis
                    var strictTriggered = false
                    
                    val animationJob = scope.launch {
                        delay(150)
                        fillingProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = 1500, 
                                easing = LinearEasing
                            )
                        )
                        strictTriggered = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartStrictZen()
                    }
                    pressJob = animationJob

                    val up = waitForUpOrCancellation()
                    animationJob.cancel()
                    
                    if (up != null && !strictTriggered) {
                        val holdDuration = up.uptimeMillis - startTime
                        if (holdDuration < 300) {
                            onToggleTimer()
                        }
                    }
                    
                    scope.launch {
                        fillingProgress.animateTo(0f, tween(300))
                    }
                }
            }
            .drawWithCache {
                val path = Path().apply {
                    val w = size.width
                    val h = size.height
                    val r = h / 2f
                    
                    moveTo(w / 2f, 0f)
                    lineTo(r, 0f)
                    arcTo(
                        rect = Rect(0f, 0f, 2 * r, h),
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = -180f,
                        forceMoveTo = false
                    )
                    lineTo(w - r, h)
                    arcTo(
                        rect = Rect(w - 2 * r, 0f, w, h),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = -180f,
                        forceMoveTo = false
                    )
                    lineTo(w / 2f, 0f)
                }
                val pathMeasure = PathMeasure().apply { setPath(path, false) }
                val length = pathMeasure.length
                val destinationPath = Path()

                onDrawWithContent {
                    drawContent()
                    
                    if (fillingProgress.value < 1f && fillingProgress.value > 0f) {
                        destinationPath.reset()
                        pathMeasure.getSegment(
                            length * fillingProgress.value,
                            length,
                            destinationPath,
                            true
                        )
                        drawPath(
                            path = destinationPath,
                            color = onPrimaryColor.copy(alpha = 0.3f),
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = "DÉMARRER",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = if (isPressed) MaterialTheme.colorScheme.onSurfaceVariant else onPrimaryColor
            )
            Text(
                text = "maintenir pour le mode zen",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp
                ),
                color = if (isPressed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f) 
                        else onPrimaryColor.copy(alpha = 0.6f),
                maxLines = 1
            )
        }
    }
}
