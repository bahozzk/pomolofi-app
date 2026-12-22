package com.bahoz.pomolofi.view.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bahoz.pomolofi.R

@Composable
fun SectionSound(
    vibrationEnabled: Boolean,
    onVibrationChange: (Boolean) -> Unit,
    tickTockEnabled: Boolean,
    onTickTockChange: (Boolean) -> Unit,
    vibrateOnSessionEnd: Boolean,
    onVibrateOnSessionEndChange: (Boolean) -> Unit,
    vibrateOnPause: Boolean,
    onVibrateOnPauseChange: (Boolean) -> Unit,
    alarmSound: String,
    onAlarmSoundChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.Top) {
        SettingsSectionHeader(title = stringResource(R.string.settings_vibration))
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.enable_vibration),
                checked = vibrationEnabled,
                onCheckedChange = onVibrationChange
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_vibrate_on_end),
                checked = vibrateOnSessionEnd,
                onCheckedChange = onVibrateOnSessionEndChange
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_vibrate_on_pause),
                checked = vibrateOnPause,
                onCheckedChange = onVibrateOnPauseChange
            )
        }

        SettingsSectionHeader(title = stringResource(R.string.settings_audio))
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.tick_tock_sound),
                checked = tickTockEnabled,
                onCheckedChange = onTickTockChange,
                subtitle = stringResource(R.string.settings_tick_tock_subtitle)
            )
            SettingsDivider()
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.settings_alarm_sound),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = alarmSound,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(onClick = { /* Open sound picker */ }) {
                    Text(stringResource(R.string.change))
                }
            }
        }
    }
}
