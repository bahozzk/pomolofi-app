package com.bahoz.pomolofi.view.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.monetization.SessionManager
import com.bahoz.pomolofi.repository.ThemePreferences
import com.bahoz.pomolofi.view.settings.SettingsSection
import com.bahoz.pomolofi.ui.components.ZenDialog
import com.bahoz.pomolofi.ui.components.ZenCanvasBackground
import com.bahoz.pomolofi.ui.theme.TextDisabled
import com.bahoz.pomolofi.ui.theme.TextPrimary
import com.bahoz.pomolofi.view.session.DynamicTimeOledBackground
import com.bahoz.pomolofi.view.session.SessionPage
import com.bahoz.pomolofi.view.session.SummaryPage
import com.bahoz.pomolofi.viewmodel.HomeViewModel

@Composable
fun HomePage(
    viewModel: HomeViewModel = viewModel(),
    onNavigateToProfile: (SettingsSection?) -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    onNavigateToSubscription: () -> Unit = {}
) {
    val timeString by viewModel.timeString.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val totalTimeSeconds by viewModel.totalTimeSeconds.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isFocusMode by viewModel.isFocusMode.collectAsState()
    val isTimerActive by viewModel.isTimerActive.collectAsState()
    val showSummary by viewModel.showSummary.collectAsState()
    val timerState by viewModel.timerState.collectAsState()

    val isStrictZen by viewModel.isStrictZen.collectAsState()
    val sessionFailed by viewModel.sessionFailed.collectAsState()
    val isGuest by viewModel.isGuest.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    
    val isLoopModeEnabled by viewModel.isLoopModeEnabled.collectAsState()
    val targetCycles by viewModel.targetCycles.collectAsState()
    val currentCycle by viewModel.currentCycle.collectAsState()

    var showZenPermissionDialog by remember { mutableStateOf(false) }
    var showFullScreenIntentDialog by remember { mutableStateOf(false) }
    var showStartPermissionDialog by remember { mutableStateOf(false) }
    var showGuestSheet by remember { mutableStateOf(false) }
    var showMixerSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val themePrefs = remember { ThemePreferences(context) }
    val isOledMode by themePrefs.isOledPureBlackFlow.collectAsState(initial = true)
    val selectedPalette by themePrefs.selectedPaletteFlow.collectAsState(initial = 0)
    val isSystemColorSyncEnabled by themePrefs.isSystemColorSyncEnabledFlow.collectAsState(initial = true)

    val accentColor = if (isSystemColorSyncEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(ThemePreferences.getPrimaryColorForPalette(selectedPalette))
    }
    
    val haptic = LocalHapticFeedback.current

    fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureStartPermissionsOrPrompt(onGranted: () -> Unit) {
        val exactAlarmGranted = viewModel.canScheduleExactAlarms(context)
        val notificationsGranted = canPostNotifications()
        if (exactAlarmGranted && notificationsGranted) {
            onGranted()
        } else {
            showStartPermissionDialog = true
        }
    }

    if (isTimerActive && !showSummary) {
        DisposableEffect(Unit) {
            val window = (context as? Activity)?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ZenCanvasBackground()
        
        Crossfade(
            targetState = if (showSummary) 2 else if (isTimerActive) 1 else 0,
            label = "screen_transition",
            animationSpec = tween(400)
        ) { state ->
            when (state) {
                2 -> {
                    BackHandler(enabled = true) { }
                    SummaryPage(
                        isFocusMode = isFocusMode,
                        onStartBreak = { viewModel.startNextPhase() },
                        onDismiss = {
                            if (!isPremium) {
                                com.bahoz.pomolofi.monetization.AdManager.showInterstitial(context as Activity) {
                                    viewModel.dismissSummary()
                                }
                            } else {
                                viewModel.dismissSummary()
                            }
                        }
                    )
                }
                1 -> {
                    BackHandler(enabled = true) { }
                    SessionPage(
                        timeString = timeString,
                        progress = progress,
                        totalTimeSeconds = totalTimeSeconds,
                        timerState = timerState,
                        tracks = viewModel.tracks.collectAsState().value,
                        isStrictZen = isStrictZen,
                        isPlaying = isPlaying,
                        onCancelFocus = { viewModel.resetTimer() },
                        onStopTimer = { viewModel.resetTimer() },
                        onSkipBreak = { viewModel.skipBreak() },
                        isPremium = isPremium,
                        isLoopModeEnabled = isLoopModeEnabled
                    )
                }
                0 -> {
                    val anyDialogShowing = showZenPermissionDialog || showFullScreenIntentDialog || showStartPermissionDialog || showGuestSheet || showMixerSheet
                    
                    SetupView(
                        currentUser = viewModel.currentUser.collectAsState().value,
                        timeString = timeString,
                        isPlaying = isPlaying,
                        isFocusMode = isFocusMode,
                        isGuest = isGuest,
                        isPremium = isPremium,
                        isOledMode = isOledMode,
                        accentColor = accentColor,
                        shouldResetStrictAnimation = anyDialogShowing,
                        onToggleTimer = {
                            ensureStartPermissionsOrPrompt {
                                if (!viewModel.canUseFullScreenIntent()) {
                                    showFullScreenIntentDialog = true
                                } else {
                                    viewModel.startTimer()
                                }
                            }
                        },
                        onStartStrictZen = {
                            ensureStartPermissionsOrPrompt {
                                if (!viewModel.canUseFullScreenIntent()) {
                                    showFullScreenIntentDialog = true
                                } else if (viewModel.hasAllZenPermissions()) {
                                    viewModel.startStrictZen()
                                    viewModel.startTimer()
                                } else {
                                    showZenPermissionDialog = true
                                }
                            }
                        },
                        onSetMode = { viewModel.setMode(it) },
                        onAdjustTime = { viewModel.adjustTime(it) },
                        onOpenMixer = { showMixerSheet = true },
                        userTags = viewModel.userTags.collectAsState().value,
                        selectedTag = viewModel.selectedTag.collectAsState().value,
                        onTagSelected = { viewModel.setSelectedTag(it) },
                        onNavigateToSubscription = onNavigateToSubscription,
                        onNavigateToProfile = onNavigateToProfile,
                        onNavigateToStats = {
                            if (isGuest) {
                                showGuestSheet = true
                            } else {
                                onNavigateToStats()
                            }
                        },
                        isLoopModeEnabled = isLoopModeEnabled,
                        currentCycle = currentCycle,
                        targetCycles = targetCycles
                    )
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showMixerSheet) {
        SoundscapeMixerSheet(
            tracks = viewModel.tracks.collectAsState().value,
            isPremium = isPremium,
            onVolumeChange = { id, vol -> viewModel.updateVolume(id, vol) },
            onTrackChange = { id, resId, premium -> viewModel.updateTrack(id, resId, premium) },
            onRemoveTrack = { id -> viewModel.removeTrack(id) },
            saveDefaultMix = viewModel.saveDefaultMix.collectAsState().value,
            onSaveDefaultMixChange = { viewModel.setSaveDefaultMix(it) },
            autoPlayOnStart = viewModel.autoPlayOnStart.collectAsState().value,
            onAutoPlayOnStartChange = { viewModel.setAutoPlayOnStart(it) },
            onDismiss = { showMixerSheet = false }
        )
    }

    if (showGuestSheet) {
        GuestLockSheet(onDismiss = { showGuestSheet = false })
    }

    if (showZenPermissionDialog) {
        val needsUsageStats = !viewModel.hasUsageStatsPermission()
        val needsOverlay = !viewModel.hasOverlayPermission()
        
        ZenPermissionSheet(
            title = stringResource(R.string.strict_zen_mode),
            description = stringResource(R.string.strict_zen_needs_permissions),
            confirmText = if (needsUsageStats) stringResource(R.string.usage_access) else stringResource(R.string.display_over_apps),
            dismissText = stringResource(R.string.maybe_later),
            onConfirm = {
                showZenPermissionDialog = false
                if (needsUsageStats) viewModel.openUsageStatsSettings(context) 
                else viewModel.openOverlaySettings(context)
            },
            onDismiss = { showZenPermissionDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PermissionItemRow(
                    title = stringResource(R.string.usage_access),
                    isGranted = !needsUsageStats
                )
                PermissionItemRow(
                    title = stringResource(R.string.display_over_apps),
                    isGranted = !needsOverlay
                )
            }
        }
    }

    if (showFullScreenIntentDialog) {
        ZenPermissionSheet(
            title = stringResource(R.string.home_alarm_permission_needed_title),
            description = stringResource(R.string.home_alarm_permission_needed_message),
            confirmText = stringResource(R.string.grant_permission),
            dismissText = stringResource(R.string.start_anyway),
            onConfirm = {
                showFullScreenIntentDialog = false
                viewModel.openFullScreenIntentSettings(context)
            },
            onDismiss = {
                showFullScreenIntentDialog = false
                viewModel.startTimer()
            }
        )
    }

    if (showStartPermissionDialog) {
        val needsExactAlarm = !viewModel.canScheduleExactAlarms(context)
        val needsNotifications = !canPostNotifications()
        
        ZenPermissionSheet(
            title = stringResource(R.string.home_permission_needed_title),
            description = stringResource(R.string.home_permission_needed_intro),
            confirmText = when {
                needsNotifications -> stringResource(R.string.grant_notifications)
                needsExactAlarm -> stringResource(R.string.grant_exact_alarm)
                else -> stringResource(R.string.continue_label)
            },
            dismissText = stringResource(R.string.cancel_label),
            onConfirm = {
                showStartPermissionDialog = false
                if (needsNotifications) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        (context as? Activity)?.requestPermissions(
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            1001
                        )
                    }
                } else if (needsExactAlarm) {
                    viewModel.openExactAlarmSettings(context)
                } else {
                    viewModel.startTimer()
                }
            },
            onDismiss = { showStartPermissionDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (needsExactAlarm) {
                    PermissionItemRow(
                        title = stringResource(R.string.home_permission_needed_exact_alarm_bullet).removePrefix("• "),
                        isGranted = false
                    )
                }
                if (needsNotifications) {
                    PermissionItemRow(
                        title = stringResource(R.string.home_permission_needed_notifications_bullet).removePrefix("• "),
                        isGranted = false
                    )
                }
            }
        }
    }

    if (sessionFailed) {
        ZenDialog(
            onDismissRequest = { viewModel.dismissSessionFailed() },
            title = stringResource(R.string.session_failed),
            description = stringResource(R.string.zen_session_failed_desc),
            confirmText = stringResource(R.string.understood),
            onConfirm = { viewModel.dismissSessionFailed() },
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        )
    }
}

@Composable
private fun PermissionItemRow(title: String, isGranted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isGranted) TextPrimary else TextDisabled,
            modifier = Modifier.weight(1f)
        )
        Text(if (isGranted) "✅" else "⭕", fontSize = 14.sp)
    }
}
