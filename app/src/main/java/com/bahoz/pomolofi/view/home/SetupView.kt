package com.bahoz.pomolofi.view.home

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.bahoz.pomolofi.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.service.TimerStateManager
import com.bahoz.pomolofi.view.settings.SettingsSection
import com.google.firebase.auth.FirebaseUser

enum class AnimationDirection {
    UP, DOWN, LEFT, RIGHT, NONE
}

@Composable
fun SetupView(
    currentUser: FirebaseUser?,
    timeString: String,
    isPlaying: Boolean,
    isFocusMode: Boolean,
    isGuest: Boolean,
    isPremium: Boolean,
    isOledMode: Boolean,
    accentColor: Color,
    shouldResetStrictAnimation: Boolean,
    onToggleTimer: () -> Unit,
    onStartStrictZen: () -> Unit,
    onSetMode: (Boolean) -> Unit,
    onAdjustTime: (Int) -> Unit,
    onOpenMixer: () -> Unit,
    userTags: List<String>,
    selectedTag: String?,
    onTagSelected: (String?) -> Unit,
    onNavigateToSubscription: () -> Unit,
    onNavigateToProfile: (SettingsSection?) -> Unit,
    onNavigateToStats: () -> Unit,
    isLoopModeEnabled: Boolean = false,
    currentCycle: Int = 1,
    targetCycles: Int = 4
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showTimePicker by remember { mutableStateOf(false) }
    var animationDirection by remember { mutableStateOf(AnimationDirection.NONE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HomeTopBar(
            currentUser = currentUser,
            onNavigateToSubscription = onNavigateToSubscription,
            onNavigateToStats = onNavigateToStats,
            onNavigateToProfile = onNavigateToProfile
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Hero Element: Time Selector
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (!isPlaying) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.content_description_increase_time),
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                animationDirection = AnimationDirection.UP
                                val currentSeconds = TimerStateManager.timeRemainingSeconds
                                val adjustment = if (currentSeconds >= 60) 60 else 10
                                onAdjustTime(adjustment)
                            }
                    )
                }

                AnimatedContent(
                    targetState = timeString,
                    transitionSpec = {
                        when (animationDirection) {
                            AnimationDirection.UP -> {
                                (slideInVertically { height -> height } + fadeIn()) togetherWith
                                        (slideOutVertically { height -> -height } + fadeOut())
                            }
                            AnimationDirection.DOWN -> {
                                (slideInVertically { height -> -height } + fadeIn()) togetherWith
                                        (slideOutVertically { height -> height } + fadeOut())
                            }
                            AnimationDirection.LEFT -> {
                                (slideInHorizontally { width -> width } + fadeIn()) togetherWith
                                        (slideOutHorizontally { width -> -width } + fadeOut())
                            }
                            AnimationDirection.RIGHT -> {
                                (slideInHorizontally { width -> -width } + fadeIn()) togetherWith
                                        (slideOutHorizontally { width -> width } + fadeOut())
                            }
                            else -> fadeIn() togetherWith fadeOut()
                        }
                    },
                    label = "time_rolling",
                    modifier = Modifier
                        .semantics {
                            contentDescription = context.getString(R.string.content_description_timer_hint, timeString)
                            role = Role.Button
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showTimePicker = true },
                                onDoubleTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    animationDirection = AnimationDirection.NONE
                                    TimerStateManager.toggleMode()
                                }
                            )
                        }.pointerInput(Unit) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (totalDrag > 50) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        animationDirection = AnimationDirection.RIGHT
                                        TimerStateManager.cyclePresets(false)
                                    } else if (totalDrag < -50) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        animationDirection = AnimationDirection.LEFT
                                        TimerStateManager.cyclePresets(true)
                                    }
                                    totalDrag = 0f
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    totalDrag += dragAmount
                                }
                            )
                        }
                ) { targetTime ->
                    Text(
                        text = targetTime,
                        color = MaterialTheme.colorScheme.onBackground,
                        style = TextStyle(
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp
                        )
                    )
                }

                if (!isPlaying) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.content_description_decrease_time),
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.3f),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                animationDirection = AnimationDirection.DOWN
                                val currentSeconds = TimerStateManager.timeRemainingSeconds
                                val adjustment = if (currentSeconds > 60) -60 else -10
                                onAdjustTime(adjustment)
                            }
                    )
                }
            }

            if (isLoopModeEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                CycleProgressIndicator(
                    currentCycle = currentCycle,
                    targetCycles = targetCycles
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, 
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                ),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                com.bahoz.pomolofi.ui.components.TagSelector(
                    tags = userTags,
                    selectedTag = selectedTag,
                    accentColor = accentColor,
                    onTagSelected = onTagSelected,
                    onEditTags = { onNavigateToProfile(SettingsSection.TAGS) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            ModeToggle(
                isFocusMode = isFocusMode, 
                accentColor = accentColor,
                onSetMode = onSetMode
            )

            Spacer(modifier = Modifier.height(48.dp))

            FuseStartButton(
                accentColor = accentColor,
                shouldResetStrictAnimation = shouldResetStrictAnimation,
                onToggleTimer = onToggleTimer,
                onStartStrictZen = onStartStrictZen
            )
        }

        SoundOrbRow(
            onOpenMixer = onOpenMixer,
            modifier = Modifier.padding(bottom = 32.dp)
        )
    }

    if (showTimePicker) {
        val total = TimerStateManager.timeRemainingSeconds
        TimePickerDialogSheet(
            initialMinutes = total / 60,
            initialSeconds = total % 60,
            onConfirm = { m, s ->
                animationDirection = AnimationDirection.NONE
                TimerStateManager.setManualTime(m, s)
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}
