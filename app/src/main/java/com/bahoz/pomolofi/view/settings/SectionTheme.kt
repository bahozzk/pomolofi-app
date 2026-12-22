package com.bahoz.pomolofi.view.settings

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.monetization.AdManager
import com.bahoz.pomolofi.monetization.SessionManager
import com.bahoz.pomolofi.ui.theme.*
import com.bahoz.pomolofi.ui.components.ZenDialog

@Composable
fun SectionTheme(
    themeMode: Int,
    isOledPureBlack: Boolean,
    selectedPalette: Int,
    isSystemColorSyncEnabled: Boolean,
    isPremium: Boolean,
    onThemeModeChange: (Int) -> Unit,
    onOledChange: (Boolean) -> Unit,
    onPaletteChange: (Int) -> Unit,
    onSystemColorSyncChange: (Boolean) -> Unit,
    onNavigateToSubscription: () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val effectiveIsDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }

    val rewardedExpiry by SessionManager.premiumThemesUnlockTimestamp.collectAsState()
    val effectiveIsPremium = isPremium || (System.currentTimeMillis() < rewardedExpiry)

    var showRewardedDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.Top) {
        // Theme Mode
        SettingsSectionHeader(title = stringResource(R.string.base_theme))
        SettingsGroupCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                val tabs = listOf(
                    stringResource(R.string.theme_system),
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark)
                )
                tabs.forEachIndexed { index, title ->
                    val isSelected = themeMode == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onThemeModeChange(index) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                        )
                    }
                }
            }
            
            if (effectiveIsDark || (themeMode == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)) {
                SettingsDivider()
            }

            if (effectiveIsDark) {
                SettingsToggleRow(
                    title = stringResource(R.string.pure_black_oled),
                    checked = isOledPureBlack,
                    onCheckedChange = onOledChange,
                    subtitle = stringResource(R.string.pure_black_oled_desc)
                )
            }

            if (themeMode == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val systemColorLocked = !effectiveIsPremium
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (systemColorLocked) showRewardedDialog = true }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        Text(
                            text = stringResource(R.string.system_theme_color),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (systemColorLocked) stringResource(R.string.premium_material_you_sync) else stringResource(R.string.use_dynamic_system_colors),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (systemColorLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.cd_locked),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Switch(
                            checked = isSystemColorSyncEnabled,
                            onCheckedChange = onSystemColorSyncChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // Palettes
        SettingsSectionHeader(title = stringResource(R.string.theme_palette))
        
        val colors = listOf(
            FlamePrimary, MatchaPrimary, OceanPrimary, LavenderPrimary, SunsetPrimary, BlossomPrimary, AshPrimary
        )
            
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(colors.size) { index ->
                val color = colors[index]
                val isSelected = selectedPalette == index
                val isLocked = index >= 2 && !effectiveIsPremium
                
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(color)
                        .clickable {
                            if (isLocked) showRewardedDialog = true
                            else onPaletteChange(index)
                        }
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.cd_locked),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.cd_selected),
                            tint = if (index == 0) Color.White else Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRewardedDialog) {
        ZenDialog(
            onDismissRequest = { showRewardedDialog = false },
            title = "Unlock Premium Themes",
            description = "Watch a short video to unlock all premium themes for 24 hours.",
            confirmText = "Watch Video",
            dismissText = "Not Now",
            onConfirm = {
                showRewardedDialog = false
                AdManager.showRewardedAd(context as Activity) {
                    SessionManager.grantPremiumThemes24h()
                }
            },
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}
