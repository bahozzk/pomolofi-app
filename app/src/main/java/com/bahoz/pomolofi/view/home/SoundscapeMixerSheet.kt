package com.bahoz.pomolofi.view.home

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.monetization.AdManager
import com.bahoz.pomolofi.monetization.SessionManager
import com.bahoz.pomolofi.service.AVAILABLE_TRACKS
import com.bahoz.pomolofi.service.TrackState
import com.bahoz.pomolofi.service.TrackType
import com.bahoz.pomolofi.ui.components.ZenDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundscapeMixerSheet(
    tracks: List<TrackState>,
    isPremium: Boolean,
    onVolumeChange: (String, Float) -> Unit,
    onTrackChange: (String, Int, Boolean) -> Unit,
    onRemoveTrack: (String) -> Unit,
    saveDefaultMix: Boolean = false,
    onSaveDefaultMixChange: (Boolean) -> Unit = {},
    autoPlayOnStart: Boolean = false,
    onAutoPlayOnStartChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState()
    var selectedTab by remember { mutableStateOf(0) } // 0 = MUSIC, 1 = AMBIANCE
    
    val musicUnlockExpiry by SessionManager.premiumMusicUnlockTimestamp.collectAsState()
    val ambianceUnlockExpiry by SessionManager.multipleAmbianceUnlockTimestamp.collectAsState()
    
    val hasMusicAccess = isPremium || (System.currentTimeMillis() < musicUnlockExpiry)
    val hasAmbianceAccess = isPremium || (System.currentTimeMillis() < ambianceUnlockExpiry)

    val currentAmbianceCount = tracks.count { t -> 
        AVAILABLE_TRACKS.find { it.resId == t.resId }?.type == TrackType.AMBIANCE 
    }
    
    var showRewardedDialog by remember { mutableStateOf(false) }
    var rewardedReason by remember { mutableStateOf("Premium Music") } // "Premium Music" or "Multiple Slots"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        dragHandle = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            }
        },
        modifier = Modifier.wrapContentHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 40.dp)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                divider = {}
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.track_music), fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.track_ambiance), fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Selection Area
            val filterType = if (selectedTab == 0) TrackType.MUSIC else TrackType.AMBIANCE
            val availableOfType = AVAILABLE_TRACKS.filter { it.type == filterType }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(availableOfType) { info ->
                    val isSelected = tracks.any { it.resId == info.resId }
                    val isLocked = if (info.type == TrackType.MUSIC) {
                        info.isPremium && !hasMusicAccess
                    } else {
                        (info.isPremium && !hasMusicAccess) || (!isSelected && currentAmbianceCount >= 1 && !hasAmbianceAccess)
                    }

                    SoundSelectionCard(
                        info = info,
                        isSelected = isSelected,
                        isLocked = isLocked,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = {
                            if (info.type == TrackType.MUSIC && info.isPremium && !hasMusicAccess) {
                                rewardedReason = "Premium Music"
                                showRewardedDialog = true
                            } else if (info.type == TrackType.AMBIANCE && !isSelected && currentAmbianceCount >= 1 && !hasAmbianceAccess) {
                                rewardedReason = "Multiple Slots"
                                showRewardedDialog = true
                            } else if (info.isPremium && !hasMusicAccess) {
                                // Ambiance that is premium
                                rewardedReason = "Premium Music" // Reusing same logic for premium ambiance sounds
                                showRewardedDialog = true
                            } else {
                                val id = if (info.type == TrackType.MUSIC) "lofi" else "ambiance_${info.resId}"
                                onTrackChange(id, info.resId, info.isPremium)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Active Mixers Title
            Text(
                text = "ACTIVE MIX",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tracks.filter { it.resId != 0 }.forEach { track ->
                    CompactMixerRow(
                        track = track,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onVolumeChange = { onVolumeChange(track.id, it) },
                        onRemove = { onRemoveTrack(track.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Mix Settings
            Text(
                text = "MIX SETTINGS",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            MixSettingRow(
                label = "Save as default mix",
                checked = saveDefaultMix,
                onCheckedChange = onSaveDefaultMixChange
            )
            MixSettingRow(
                label = "Auto-play on start",
                checked = autoPlayOnStart,
                onCheckedChange = onAutoPlayOnStartChange
            )
        }
    }

    if (showRewardedDialog) {
        val title = if (rewardedReason == "Multiple Slots") "Unlock Multiple Sounds" else "Unlock Premium Music"
        val desc = if (rewardedReason == "Multiple Slots") 
            "Watch a short video to mix multiple ambiance sounds for 24 hours." 
            else "Watch a short video to unlock all premium music for 24 hours."
        
        ZenDialog(
            onDismissRequest = { showRewardedDialog = false },
            title = title,
            description = desc,
            confirmText = "Watch Video",
            dismissText = "Not Now",
            onConfirm = {
                showRewardedDialog = false
                AdManager.showRewardedAd(context as Activity) {
                    if (rewardedReason == "Multiple Slots") {
                        SessionManager.grantMultipleAmbiance24h()
                    } else {
                        SessionManager.grantPremiumMusic24h()
                    }
                }
            },
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (rewardedReason == "Multiple Slots") Icons.Default.MusicNote else Icons.Default.MusicNote, 
                        contentDescription = null, 
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        )
    }
}

@Composable
fun MixSettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
            )
        )
    }
}

@Composable
fun SoundSelectionCard(
    info: com.bahoz.pomolofi.service.TrackInfo,
    isSelected: Boolean,
    isLocked: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .border(
                width = 1.dp,
                color = if (isSelected) accentColor else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = info.icon,
                contentDescription = null,
                tint = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
            if (isLocked) {
                Text("🎬", modifier = Modifier.align(Alignment.BottomEnd), fontSize = 10.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = info.name.split(" ").first(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
fun CompactMixerRow(
    track: TrackState,
    accentColor: Color,
    onVolumeChange: (Float) -> Unit,
    onRemove: () -> Unit
) {
    val trackInfo = AVAILABLE_TRACKS.find { it.resId == track.resId }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = trackInfo?.icon ?: Icons.Default.MusicNote,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(0.4f)) {
            Text(
                text = trackInfo?.name ?: "Unknown",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        Slider(
            value = track.volume,
            onValueChange = onVolumeChange,
            modifier = Modifier.weight(0.6f).height(20.dp),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = accentColor.copy(alpha = 0.1f)
            )
        )

        if (track.id != "lofi") {
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
            }
        }
    }
}
