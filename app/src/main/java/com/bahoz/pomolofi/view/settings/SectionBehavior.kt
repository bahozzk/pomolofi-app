package com.bahoz.pomolofi.view.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.service.ZenStrictness

@Composable
fun SectionBehavior(
    autoStartBreaks: Boolean,
    onAutoStartBreaksChange: (Boolean) -> Unit,
    autoStartNextFocus: Boolean,
    onAutoStartNextFocusChange: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    zenStrictness: ZenStrictness,
    onZenStrictnessChange: (ZenStrictness) -> Unit,
    isPremium: Boolean = false,
    isLoopModeEnabled: Boolean = false,
    onLoopModeEnabledChange: (Boolean) -> Unit = {},
    targetCycles: Int = 4,
    onTargetCyclesChange: (Int) -> Unit = {},
    shortBreakDuration: Int = 5,
    onShortBreakDurationChange: (Int) -> Unit = {},
    longBreakDuration: Int = 15,
    onLongBreakDurationChange: (Int) -> Unit = {}
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top
    ) {
        SettingsSectionHeader(title = "Automation")
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.auto_start_breaks),
                checked = autoStartBreaks,
                onCheckedChange = onAutoStartBreaksChange
            )
            SettingsDivider()
            SettingsToggleRow(
                title = "Auto-start Next Focus",
                checked = autoStartNextFocus,
                onCheckedChange = onAutoStartNextFocusChange
            )
        }

        SettingsSectionHeader(title = "Pomodoro Loop")
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.enable_pomodoro_loop),
                checked = isLoopModeEnabled,
                onCheckedChange = onLoopModeEnabledChange,
                subtitle = stringResource(R.string.enable_pomodoro_loop_desc)
            )
            if (isLoopModeEnabled) {
                SettingsDivider()
                NumberSettingRow(
                    title = stringResource(R.string.target_cycles),
                    value = targetCycles,
                    onValueChange = onTargetCyclesChange,
                    range = 2..8
                )
                SettingsDivider()
                NumberSettingRow(
                    title = stringResource(R.string.short_break_duration),
                    value = shortBreakDuration,
                    onValueChange = onShortBreakDurationChange,
                    range = 1..15,
                    suffix = " min"
                )
                SettingsDivider()
                NumberSettingRow(
                    title = stringResource(R.string.long_break_duration),
                    value = longBreakDuration,
                    onValueChange = onLongBreakDurationChange,
                    range = 5..45,
                    suffix = " min"
                )
            }
        }

        SettingsSectionHeader(title = "Display")
        SettingsGroupCard {
            SettingsToggleRow(
                title = "Keep Screen On during Focus",
                checked = keepScreenOn,
                onCheckedChange = onKeepScreenOnChange
            )
        }

        SettingsSectionHeader(title = "Strict Zen Mode")
        SettingsGroupCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ZenStrictness.entries.forEach { level ->
                    val enabled = if (level == ZenStrictness.LIGHT) true else isPremium

                    FilterChip(
                        selected = zenStrictness == level,
                        onClick = { if (enabled) onZenStrictnessChange(level) },
                        label = {
                            Text(
                                text = level.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        shape = CircleShape,
                        enabled = enabled,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Text(
            text = "Low: Notification reminders.\nMedium: 10s countdown consequence.\nHard: App Lock (Screen Pinning).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun NumberSettingRow(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    suffix: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$value$suffix",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(50))
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = { if (value > range.first) onValueChange(value - 1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("-", fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = { if (value < range.last) onValueChange(value + 1) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("+", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
