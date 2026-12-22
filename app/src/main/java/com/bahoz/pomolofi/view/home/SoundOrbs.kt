package com.bahoz.pomolofi.view.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.ui.components.EqualizerIndicator

data class TrackOption(
    val titleRes: Int,
    val resId: Int,
    val icon: ImageVector,
    val isPremium: Boolean = false
)

val lofiOptions = listOf(
    TrackOption(R.string.track_none, 0, Icons.AutoMirrored.Rounded.VolumeOff),
    TrackOption(R.string.track_calm, R.raw.calm, Icons.Rounded.NightsStay),
    TrackOption(R.string.track_beats, R.raw.beats, Icons.Rounded.MusicNote, isPremium = true),
    TrackOption(R.string.track_chill, R.raw.chill, Icons.Rounded.Headset, isPremium = true),
    TrackOption(R.string.track_monume, R.raw.monume, Icons.Rounded.Waves, isPremium = true)
)

val ambientOptions = listOf(
    TrackOption(R.string.track_rain, R.raw.rain, Icons.Rounded.WaterDrop),
    TrackOption(R.string.track_fire, R.raw.fire, Icons.Rounded.LocalFireDepartment),
    TrackOption(R.string.track_birds, R.raw.birds, Icons.Rounded.Nature),
    TrackOption(R.string.track_beach, R.raw.beach, Icons.Rounded.BeachAccess),
    TrackOption(R.string.track_library, R.raw.library, Icons.AutoMirrored.Rounded.MenuBook),
    TrackOption(R.string.track_night, R.raw.night, Icons.Rounded.Bedtime)
)

@Composable
fun SoundOrbRow(
    onOpenMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoundOrb(
            icon = Icons.Rounded.Tune,
            label = "Mixer",
            isActive = true,
            onClick = onOpenMixer,
            modifier = Modifier.width(120.dp)
        )
    }
}

@Composable
fun SoundOrb(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    val containerBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Box(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(containerBg)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                
                if (isActive) {
                    Spacer(modifier = Modifier.width(6.dp))
                    EqualizerIndicator(
                        isActive = true,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (badge != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 4.dp
            ) {
                Text(
                    text = badge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LofiConfigSheet(
    selectedId: Int,
    volume: Float,
    onTrackSelect: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    isPremium: Boolean,
    isPremiumUnlockedForSession: Boolean,
    isOledMode: Boolean,
    onNavigateToSubscription: () -> Unit,
    onUnlockPremiumContent: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isOledMode) Color.Black else MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                stringResource(R.string.lofi_music).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                items(lofiOptions) { option ->
                    GlassmorphicTrackCard(
                        option = option,
                        isSelected = option.resId == selectedId,
                        isPremium = isPremium,
                        isUnlockedForSession = isPremiumUnlockedForSession,
                        onClick = { 
                            if (option.isPremium && !isPremium && !isPremiumUnlockedForSession) {
                                onUnlockPremiumContent()
                            } else {
                                onTrackSelect(option.resId)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            VolumeSlider(
                modifier = Modifier.padding(horizontal = 24.dp),
                value = volume, 
                onValueChange = onVolumeChange
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbienceConfigSheet(
    ambient1Id: Int,
    ambient2Id: Int,
    ambient1Vol: Float,
    ambient2Vol: Float,
    onAmbient1Select: (Int) -> Unit,
    onAmbient2Select: (Int) -> Unit,
    onAmbient1VolChange: (Float) -> Unit,
    onAmbient2VolChange: (Float) -> Unit,
    isPremium: Boolean,
    isAmbienceUnlockedForSession: Boolean,
    isOledMode: Boolean,
    onNavigateToSubscription: () -> Unit,
    onUnlockPremiumContent: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isOledMode) Color.Black else MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                stringResource(R.string.ambience).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Text(
                stringResource(R.string.select_up_to_two).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp)
            ) {
                items(ambientOptions) { option ->
                    val isSelected = option.resId == ambient1Id || option.resId == ambient2Id
                    GlassmorphicTrackCard(
                        option = option,
                        isSelected = isSelected,
                        isPremium = false,
                        isUnlockedForSession = true,
                        onClick = {
                            when {
                                option.resId == ambient1Id -> onAmbient1Select(0)
                                option.resId == ambient2Id -> onAmbient2Select(0)
                                ambient1Id == 0 -> onAmbient1Select(option.resId)
                                ambient2Id == 0 -> {
                                    if (isPremium || isAmbienceUnlockedForSession) {
                                        onAmbient2Select(option.resId)
                                    } else {
                                        onUnlockPremiumContent()
                                    }
                                }
                                else -> onAmbient1Select(option.resId)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            if (ambient1Id != 0) {
                val opt = ambientOptions.find { it.resId == ambient1Id }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(imageVector = opt?.icon ?: Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(opt?.titleRes ?: R.string.ambience).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                }
                VolumeSlider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    value = ambient1Vol, 
                    onValueChange = onAmbient1VolChange
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            if (ambient2Id != 0) {
                val opt = ambientOptions.find { it.resId == ambient2Id }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(imageVector = opt?.icon ?: Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(opt?.titleRes ?: R.string.ambience).uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                }
                VolumeSlider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    value = ambient2Vol, 
                    onValueChange = onAmbient2VolChange
                )
            }
        }
    }
}

@Composable
fun VolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.onSurface,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
        )
    )
}

@Composable
fun GlassmorphicTrackCard(
    option: TrackOption,
    isSelected: Boolean,
    isPremium: Boolean,
    isUnlockedForSession: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val primaryColor = MaterialTheme.colorScheme.primary
    val isLocked = option.isPremium && !isPremium && !isUnlockedForSession

    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 84.dp)
            .clip(cardShape)
            .background(if (isSelected) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .clickable(onClick = onClick)
            .border(
                width = 1.5.dp,
                color = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                shape = cardShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(if (isLocked) 0.4f else 1f)
        ) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = if (isSelected) primaryColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(option.titleRes).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1
            )
        }

        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(18.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(primaryColor, primaryColor.copy(alpha = 0.8f))
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}
