package com.bahoz.pomolofi.view.session

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.media.MediaPlayer
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.monetization.SessionManager
import com.bahoz.pomolofi.ui.components.ZenButton
import com.bahoz.pomolofi.ui.theme.TextPrimary

@Composable
fun SummaryPage(
    isFocusMode: Boolean,
    onStartBreak: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    
    val accentColor = if (isFocusMode) Color(0xFFD4FF2B) else Color(0xFFFF9500)
    
    val infiniteTransition = rememberInfiniteTransition(label = "bloom")
    val bloomScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val bloomAlpha by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.15f,
        animationSpec = InfiniteRepeatableSpec(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    LaunchedEffect(Unit) {
        SessionManager.incrementCompletedSessions()
        
        // Cancel the alarm notification
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(999) // ALARM_NOTIFICATION_ID

        (context as? Activity)?.let { activity ->
            // Start alarm sound
            try {
                mediaPlayer = MediaPlayer.create(context, R.raw.alarm)?.apply {
                    isLooping = true
                    setVolume(0.5f, 0.5f)
                    start()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.bahoz.pomolofi.ui.components.ZenCanvasBackground()

        // Background Bloom
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(400.dp)
                .scale(bloomScale)
                .blur(80.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = bloomAlpha), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(32.dp))
                
                Text(
                    text = stringResource(R.string.complete_upper),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.ExtraLight,
                        fontSize = 56.sp,
                        letterSpacing = 12.sp
                    ),
                    color = accentColor.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = if (isFocusMode) stringResource(R.string.great_focus_session)
                           else stringResource(R.string.break_over_ready),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.sp
                    ),
                    color = TextPrimary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(accentColor.copy(alpha = 0.05f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isFocusMode) "🎯" else "☕",
                    fontSize = 56.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ZenButton(
                    text = (if (isFocusMode) stringResource(R.string.start_break) 
                           else stringResource(R.string.start_focus)).uppercase(),
                    onClick = {
                        mediaPlayer?.stop()
                        onStartBreak()
                    },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    containerColor = accentColor,
                    contentColor = Color.Black
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                TextButton(onClick = {
                    mediaPlayer?.stop()
                    onDismiss()
                }) {
                    Text(
                        stringResource(R.string.back_to_setup).uppercase(),
                        color = TextPrimary.copy(alpha = 0.4f),
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = 2.sp
                        )
                    )
                }
            }
        }
    }
}
