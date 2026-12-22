package com.bahoz.pomolofi.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ZenCanvasBackground(modifier: Modifier = Modifier) {
    val bgColor = MaterialTheme.colorScheme.background
    val isLightMode = bgColor.luminance() > 0.5f
    val isDark = !isLightMode
    val isOled = isDark && (bgColor == Color.Black || bgColor == Color(0xFF000000))
    val primaryColor = MaterialTheme.colorScheme.primary

    val infiniteTransition = rememberInfiniteTransition(label = "ZenCanvasTransition")

    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CelestialGlow"
    )

    val bladeRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WindmillRotation"
    )

    val cloudProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CloudDrift"
    )

    val starDriftProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(180000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "StarDrift"
    )

    val shootingStarProgress by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShootingStar"
    )

    val windTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WindPetals"
    )

    val twinkleTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = Math.PI.toFloat() * 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Twinkle"
    )

    val stars = remember {
        List(50) {
            StarData(
                relX = Random.nextFloat(),
                relY = Random.nextFloat() * 0.65f,
                radius = 0.8f + Random.nextFloat() * 2.2f,
                twinkleOffset = Random.nextFloat() * 6.28f,
                twinkleSpeed = 0.4f + Random.nextFloat() * 1.6f
            )
        }
    }

    val clouds = remember {
        List(3) {
            CloudData(
                relY = 0.08f + Random.nextFloat() * 0.3f,
                scale = 0.8f + Random.nextFloat() * 0.6f,
                speedMultiplier = 0.7f + Random.nextFloat() * 0.3f
            )
        }
    }

    val petals = remember {
        List(12) {
            PetalData(
                startX = Random.nextFloat(),
                startY = 0.5f + Random.nextFloat() * 0.4f,
                size = 4 + (Random.nextFloat() * 4),
                phase = Random.nextFloat() * 6.28f,
                driftSpeed = 0.8f + Random.nextFloat() * 0.5f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            drawZenSky(isDark, isOled)

            if (isLightMode) {
                drawSun(glowScale, width, height)
                drawClouds(clouds, cloudProgress, width, height)
                drawPetals(petals, windTime, width, height)
            } else {
                drawStars(stars, starDriftProgress, twinkleTime, width, height)
                drawShootingStar(shootingStarProgress, width, height)
                drawMoon(glowScale, width, height)
            }

            drawTerrain(isLightMode, isOled, primaryColor, width, height)
            drawAestheticWindmill(bladeRotation, isLightMode, isOled, primaryColor, width, height)
        }

        LegibilityOverlay(bgColor)
    }
}

private fun DrawScope.drawZenSky(isDark: Boolean, isOled: Boolean) {
    if (isOled) {
        drawRect(Color.Black)
    } else {
        val skyBrush = if (isDark) {
            Brush.verticalGradient(
                0f to Color(0xFF0A0F24),
                1f to Color(0xFF1A1A2E)
            )
        } else {
            Brush.verticalGradient(
                0f to Color(0xFF56CCF2),
                0.7f to Color(0xFFE0F6FF),
                1f to Color.White
            )
        }
        drawRect(brush = skyBrush)
    }
}

private fun DrawScope.drawSun(glowScale: Float, width: Float, height: Float) {
    val center = Offset(width * 0.8f, height * 0.15f)
    val sunRadius = 40.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFD700).copy(alpha = 0.3f),
            1f to Color.Transparent,
            center = center,
            radius = sunRadius * 3f * glowScale
        ),
        center = center,
        radius = sunRadius * 3f * glowScale
    )
    drawCircle(color = Color(0xFFFFEB3B), center = center, radius = sunRadius)
}

private fun DrawScope.drawMoon(glowScale: Float, width: Float, height: Float) {
    val center = Offset(width * 0.2f, height * 0.15f)
    val moonRadius = 30.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.12f),
            1f to Color.Transparent,
            center = center,
            radius = moonRadius * 3.5f * glowScale
        ),
        center = center,
        radius = moonRadius * 3.5f * glowScale
    )
    drawCircle(color = Color(0xFFFDFDFD), center = center, radius = moonRadius)
}

private fun DrawScope.drawClouds(clouds: List<CloudData>, progress: Float, width: Float, height: Float) {
    val offscreenBuffer = 200.dp.toPx()
    clouds.forEachIndexed { index, cloud ->
        val individualProgress = (progress * cloud.speedMultiplier + index * 0.33f) % 1f
        val x = width - (individualProgress * (width + offscreenBuffer))
        val y = height * cloud.relY
        
        translate(x, y) {
            val scale = cloud.scale
            val cloudPath = Path().apply {
                val baseW = 100.dp.toPx() * scale
                val baseH = 30.dp.toPx() * scale
                moveTo(0f, baseH)
                lineTo(baseW, baseH)
                cubicTo(baseW * 1.1f, baseH * 0.8f, baseW * 0.9f, 0f, baseW * 0.6f, baseH * 0.2f)
                cubicTo(baseW * 0.5f, -baseH * 0.3f, baseW * 0.2f, -baseH * 0.1f, baseW * 0.2f, baseH * 0.3f)
                cubicTo(baseW * 0.1f, baseH * 0.2f, -baseW * 0.1f, baseH * 0.5f, 0f, baseH)
                close()
            }
            drawPath(cloudPath, Color.White.copy(alpha = 0.35f))
        }
    }
}

private fun DrawScope.drawPetals(petals: List<PetalData>, time: Float, width: Float, height: Float) {
    petals.forEach { petal ->
        val progress = (time * petal.driftSpeed + petal.startX) % 1f
        val x = width - (progress * (width + 100.dp.toPx()))
        val y = petal.startY * height + sin(time * 10f + petal.phase) * 20.dp.toPx()
        
        rotate(time * 360f + petal.phase * 100f, Offset(x, y)) {
            drawOval(
                color = Color(0xFFFFC0CB).copy(alpha = 0.6f),
                topLeft = Offset(x, y),
                size = Size(petal.size.dp.toPx(), (petal.size * 0.6f).dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawStars(stars: List<StarData>, drift: Float, twinkleTime: Float, width: Float, height: Float) {
    stars.forEach { star ->
        val x = ((star.relX + drift) % 1f) * width
        val y = star.relY * height
        val alpha = 0.2f + 0.8f * ((sin(twinkleTime * star.twinkleSpeed + star.twinkleOffset) + 1f) / 2f)
        drawCircle(color = Color.White.copy(alpha = alpha), radius = star.radius, center = Offset(x, y))
    }
}

private fun DrawScope.drawShootingStar(progress: Float, width: Float, height: Float) {
    if (progress < 0f || progress > 1f) return
    val startX = width * 0.8f
    val startY = height * 0.1f
    val length = 80.dp.toPx()
    val x = startX - progress * width * 0.6f
    val y = startY + progress * height * 0.2f
    
    val tailColor = Color.White.copy(alpha = 0.8f * (1f - progress))
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, tailColor),
            start = Offset(x + length, y - length * 0.3f),
            end = Offset(x, y)
        ),
        start = Offset(x + length, y - length * 0.3f),
        end = Offset(x, y),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawTerrain(isLight: Boolean, isOled: Boolean, primary: Color, width: Float, height: Float) {
    val hillConfigs = listOf(
        HillConfig(0.25f, 0.40f, 0.35f, 0.25f, 0.22f),
        HillConfig(0.18f, 0.70f, 0.60f, 0.45f, 0.18f),
        HillConfig(0.12f, 1.00f, 0.90f, 0.35f, 0.14f)
    )

    hillConfigs.forEachIndexed { index, config ->
        val colorTop = when {
            isOled -> Color.Black
            !isLight -> Color(0xFF1A1A1A).copy(alpha = 1f - (index * 0.2f))
            else -> primary.copy(alpha = config.colorAlpha)
        }
        val colorBottom = if (isLight) colorTop.darken(0.15f) else colorTop
        
        val path = Path().apply {
            moveTo(0f, height)
            lineTo(0f, height * (1f - config.heightFactor))
            cubicTo(width * 0.3f, height * (1f - config.heightFactor * 1.2f),
                    width * 0.7f, height * (1f - config.heightFactor * 0.8f),
                    width, height * (1f - config.heightFactor * 1.1f))
            lineTo(width, height)
            close()
        }
        
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(colorTop, colorBottom),
                startY = height * (1f - config.heightFactor),
                endY = height
            )
        )
        
        if (index == 2 && isLight) {
            repeat(15) { i ->
                val gx = (i * 0.07f * width) % width
                val gy = height * (1f - config.heightFactor * 0.9f)
                drawArc(
                    color = colorTop.darken(0.1f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(gx, gy),
                    size = Size(8.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawAestheticWindmill(rotation: Float, isLight: Boolean, isOled: Boolean, primary: Color, width: Float, height: Float) {
    val x = width * 0.22f
    val y = height * 0.85f
    val color = if (isLight) primary.darken(0.3f) else Color(0xFF0A0A0A)
    
    // Tower
    val towerPath = Path().apply {
        moveTo(x - 12.dp.toPx(), y + 50.dp.toPx())
        lineTo(x + 12.dp.toPx(), y + 50.dp.toPx())
        lineTo(x + 8.dp.toPx(), y)
        arcTo(Rect(x - 8.dp.toPx(), y - 8.dp.toPx(), x + 8.dp.toPx(), y + 8.dp.toPx()), 180f, 180f, false)
        lineTo(x - 8.dp.toPx(), y)
        close()
    }
    drawPath(towerPath, color)
    
    // Window
    val winColor = if (!isLight) Color(0xFFFFD54F) else Color.Black.copy(alpha = 0.2f)
    if (!isLight) {
        drawCircle(
            brush = Brush.radialGradient(listOf(winColor.copy(alpha = 0.4f), Color.Transparent), center = Offset(x, y + 15.dp.toPx()), radius = 20.dp.toPx()),
            center = Offset(x, y + 15.dp.toPx()), radius = 20.dp.toPx()
        )
    }
    drawRoundRect(winColor, Offset(x - 3.dp.toPx(), y + 12.dp.toPx()), Size(6.dp.toPx(), 8.dp.toPx()), CornerRadius(2.dp.toPx()))

    // Blades
    val hub = Offset(x, y + 5.dp.toPx())
    rotate(rotation, hub) {
        drawCircle(color, 4.dp.toPx(), hub)
        for (i in 0 until 4) {
            rotate(i * 90f, hub) {
                drawLine(color, hub, Offset(hub.x, hub.y - 45.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                val sailPath = Path().apply {
                    moveTo(hub.x, hub.y - 10.dp.toPx())
                    lineTo(hub.x + 15.dp.toPx(), hub.y - 15.dp.toPx())
                    lineTo(hub.x + 12.dp.toPx(), hub.y - 40.dp.toPx())
                    lineTo(hub.x, hub.y - 45.dp.toPx())
                    close()
                }
                drawPath(sailPath, color.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun LegibilityOverlay(bgColor: Color) {
    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1.0f to bgColor.copy(alpha = 0.95f))))
}

private fun Color.darken(factor: Float): Color = Color(red * (1f - factor), green * (1f - factor), blue * (1f - factor), alpha)

private data class StarData(val relX: Float, val relY: Float, val radius: Float, val twinkleOffset: Float, val twinkleSpeed: Float)
private data class CloudData(val relY: Float, val scale: Float, val speedMultiplier: Float)
private data class PetalData(val startX: Float, val startY: Float, val size: Float, val phase: Float, val driftSpeed: Float)
private data class HillConfig(val heightFactor: Float, val colorAlpha: Float, val cp1X: Float, val cp2X: Float, val endYFactor: Float)
