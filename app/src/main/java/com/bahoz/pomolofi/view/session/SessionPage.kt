package com.bahoz.pomolofi.view.session

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.ui.components.MiniEqualizer
import com.bahoz.pomolofi.ui.theme.TextDisabled
import com.bahoz.pomolofi.ui.theme.TextPrimary
import com.bahoz.pomolofi.service.AVAILABLE_TRACKS
import com.bahoz.pomolofi.service.TrackState
import com.bahoz.pomolofi.service.TimerState
import com.bahoz.pomolofi.ui.components.ZenButton

@Composable
fun SessionPage(
    timeString: String,
    progress: Float,
    totalTimeSeconds: Int,
    timerState: TimerState,
    tracks: List<TrackState>,
    isStrictZen: Boolean,
    isPlaying: Boolean,
    onCancelFocus: () -> Unit,
    onStopTimer: () -> Unit,
    onSkipBreak: () -> Unit,
    isPremium: Boolean,
    isLoopModeEnabled: Boolean = false
) {
    val isFocusMode = timerState == TimerState.FOCUSING || timerState == TimerState.IDLE
    val isBreakMode = timerState == TimerState.SHORT_BREAK || timerState == TimerState.LONG_BREAK
    val isAdShowing = isBreakMode && isLoopModeEnabled && !isPremium
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        com.bahoz.pomolofi.ui.components.ZenCanvasBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (isAdShowing) Arrangement.Top else Arrangement.Center
        ) {
            if (isAdShowing) Spacer(modifier = Modifier.height(24.dp))
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                // Header
                val headerText = when (timerState) {
                    TimerState.FOCUSING -> stringResource(R.string.focus_mode).uppercase()
                    TimerState.SHORT_BREAK -> stringResource(R.string.short_break).uppercase()
                    TimerState.LONG_BREAK -> stringResource(R.string.long_break).uppercase()
                    else -> stringResource(R.string.focus_mode).uppercase()
                }
                val headerColor = if (isFocusMode) MaterialTheme.colorScheme.primary else Color(0xFFFF9500)

                Text(
                    text = headerText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = headerColor
                )

                Spacer(modifier = Modifier.height(if (isAdShowing) 12.dp else 48.dp))

                // Timer
                Box(
                    modifier = Modifier.scale(if (isAdShowing) 0.65f else 1.0f),
                    contentAlignment = Alignment.Center
                ) {
                    SessionTimer(
                        timeString = timeString,
                        progress = progress,
                        totalTimeSeconds = totalTimeSeconds,
                        isFocusMode = isFocusMode,
                        isPlaying = isPlaying
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isAdShowing) 16.dp else 64.dp))

            // Active Track Status & Ad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val activeTracks = tracks.filter { it.resId != 0 }
                val trackLabel = if (activeTracks.size > 1) "${activeTracks.size} Sounds"
                                 else activeTracks.firstOrNull()?.let { t -> 
                                     AVAILABLE_TRACKS.find { it.resId == t.resId }?.name 
                                 } ?: "Silent"

                if (activeTracks.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .scale(if (isAdShowing) 0.8f else 1.0f)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            MiniEqualizer(color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = trackLabel ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Native Ad during Loop Breaks
                if (isAdShowing) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(modifier = Modifier.fillMaxWidth(0.9f)) {
                        com.bahoz.pomolofi.monetization.NativeAdViewWrapper(
                            layoutRes = R.layout.ad_compact
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Controls
            if (isBreakMode) {
                Button(
                    onClick = onSkipBreak,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.1f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .padding(horizontal = 32.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skip_break),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            } else if (isStrictZen) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.strict_zen).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    IconButton(
                        onClick = onStopTimer,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.05f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel_label),
                            tint = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                IconButton(
                    onClick = onStopTimer,
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.05f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.stop),
                        tint = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
