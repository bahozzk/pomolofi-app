package com.bahoz.pomolofi.view.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.ui.components.ZenButton
import com.bahoz.pomolofi.ui.components.ZenDialog
import com.bahoz.pomolofi.ui.theme.TextDisabled
import com.bahoz.pomolofi.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestLockSheet(
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("🔒", fontSize = 36.sp)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = stringResource(R.string.sign_in_to_unlock),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = stringResource(R.string.guest_lock_description),
                style = MaterialTheme.typography.bodyMedium,
                color = TextDisabled,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            ZenButton(
                text = stringResource(R.string.sign_in),
                onClick = onDismiss // Usually triggers navigation
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.maybe_later), color = TextDisabled)
            }
        }
    }
}

@Composable
fun ZenPermissionDialog(
    needsUsageStats: Boolean,
    needsOverlay: Boolean,
    onGrantUsageStats: () -> Unit,
    onGrantOverlay: () -> Unit,
    onDismiss: () -> Unit
) {
    ZenDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.strict_zen_mode),
        description = stringResource(R.string.strict_zen_needs_permissions),
        confirmText = if (needsUsageStats) stringResource(R.string.usage_access) else stringResource(R.string.display_over_apps),
        dismissText = stringResource(R.string.maybe_later),
        onConfirm = {
            if (needsUsageStats) onGrantUsageStats() else onGrantOverlay()
        },
        onDismiss = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(
                        MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "🛡️", fontSize = 28.sp)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionItem(
                title = stringResource(R.string.usage_access),
                subtitle = stringResource(R.string.usage_access_subtitle),
                isGranted = !needsUsageStats
            )
            PermissionItem(
                title = stringResource(R.string.display_over_apps),
                subtitle = stringResource(R.string.display_over_apps_subtitle),
                isGranted = !needsOverlay
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.data_never_leaves_device),
                style = MaterialTheme.typography.labelSmall,
                color = TextDisabled,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PermissionItem(
    title: String,
    subtitle: String,
    isGranted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextDisabled)
        }
        Text(if (isGranted) "✅" else "⭕", fontSize = 16.sp)
    }
}
