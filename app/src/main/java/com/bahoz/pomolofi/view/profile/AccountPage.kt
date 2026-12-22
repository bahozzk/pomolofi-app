package com.bahoz.pomolofi.view.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.UserPreferences
import com.bahoz.pomolofi.ui.components.ZenDialog
import com.bahoz.pomolofi.ui.theme.*
import com.bahoz.pomolofi.viewmodel.HomeViewModel
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult

@Composable
fun AccountPage(
    viewModel: HomeViewModel,
    onLogoutComplete: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val providerIds by viewModel.providerIds.collectAsState()
    val userPrefs by viewModel.userPreferences.collectAsState()
    
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsState()

    val callbackManager = remember { CallbackManager.Factory.create() }
    val facebookLauncher = rememberLauncherForActivityResult(
        contract = LoginManager.getInstance().createLogInActivityResultContract(callbackManager, null)
    ) { }

    DisposableEffect(Unit) {
        LoginManager.getInstance().registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) {
                viewModel.linkFacebook(result.accessToken.token) { _, _ -> }
            }
            override fun onCancel() {}
            override fun onError(error: FacebookException) {}
        })
        onDispose {
            LoginManager.getInstance().unregisterCallback(callbackManager)
        }
    }

    val hasPassword = "password" in providerIds
    val hasGoogle = "google.com" in providerIds
    val hasFacebook = "facebook.com" in providerIds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        if (userPrefs != null) {
            PreferencesInlineEditor(
                currentPrefs = userPrefs!!,
                onSave = { focus, breakTime, goal ->
                    viewModel.saveUserPreferences(focus, breakTime, goal) { }
                }
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        if (!hasPassword && currentUser != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.no_password_set),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showPasswordDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        shape = CircleShape,
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(stringResource(R.string.set), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Text(
                    text = stringResource(R.string.linked_providers_upper),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 2.sp,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp)
                )

                ProviderRow(
                    iconResId = R.drawable.ic_google_logo,
                    name = stringResource(R.string.provider_google),
                    isLinked = hasGoogle,
                    onLink = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.linkGoogle(context) { _, _ -> }
                    },
                    onUnlink = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.unlinkProvider("google.com") { _, _ -> }
                    }
                )

                ProviderRow(
                    iconResId = R.drawable.ic_facebook_logo,
                    name = stringResource(R.string.provider_facebook),
                    isLinked = hasFacebook,
                    onLink = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        facebookLauncher.launch(listOf("email", "public_profile"))
                    },
                    onUnlink = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.unlinkProvider("facebook.com") { _, _ -> }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showDeleteConfirm = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            enabled = !isDeletingAccount
        ) {
            if (isDeletingAccount) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    stringResource(R.string.delete_account).uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showPasswordDialog) {
        var newPassword by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        val passwordMinError = stringResource(R.string.password_min_length_error)

        ZenDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = stringResource(R.string.set_password),
            confirmText = stringResource(R.string.save),
            dismissText = stringResource(R.string.cancel_label),
            onConfirm = {
                if (newPassword.length >= 6) {
                    viewModel.updatePassword(newPassword) { success, msg ->
                        if (success) showPasswordDialog = false
                        else error = msg
                    }
                } else {
                    error = passwordMinError
                }
            },
            content = {
                Column {
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text(stringResource(R.string.new_password)) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(
                            error ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        )
    }

    if (showDeleteConfirm) {
        ZenDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteConfirm = false },
            title = stringResource(R.string.delete_account_confirm_title),
            description = stringResource(R.string.delete_account_confirm_text),
            confirmText = if (isDeletingAccount) null else stringResource(R.string.delete),
            dismissText = if (isDeletingAccount) null else stringResource(R.string.cancel_label),
            isDestructive = true,
            onConfirm = {
                viewModel.deleteAccount { result ->
                    when (result) {
                        HomeViewModel.DeleteAccountResult.SUCCESS -> {
                            Toast.makeText(context, R.string.account_delete_success, Toast.LENGTH_SHORT).show()
                            showDeleteConfirm = false
                            onLogoutComplete()
                        }
                        HomeViewModel.DeleteAccountResult.RECENT_LOGIN_REQUIRED -> {
                            Toast.makeText(context, R.string.delete_account_recent_login_required, Toast.LENGTH_LONG).show()
                            showDeleteConfirm = false
                            onLogoutComplete()
                        }
                        HomeViewModel.DeleteAccountResult.FAILED -> {
                            Toast.makeText(context, R.string.delete_account_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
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
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(text = "⚠️", fontSize = 28.sp)
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesInlineEditor(
    currentPrefs: UserPreferences,
    onSave: (Int, Int, String) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current

    var focusDuration by remember { mutableStateOf(currentPrefs.focusDuration.toFloat()) }
    var breakDuration by remember { mutableStateOf(currentPrefs.breakDuration.toFloat()) }
    var selectedGoal by remember { mutableStateOf(currentPrefs.focusGoal) }

    val goals = listOf(
        stringResource(R.string.goal_study),
        stringResource(R.string.goal_work),
        stringResource(R.string.goal_create),
        stringResource(R.string.goal_read),
        stringResource(R.string.goal_code),
        stringResource(R.string.goal_meditate)
    )

    DisposableEffect(focusDuration, breakDuration, selectedGoal) {
        onDispose {
            onSave(focusDuration.toInt(), breakDuration.toInt(), selectedGoal)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.focus_goal_upper),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            items(goals.size) { index ->
                val goal = goals[index]
                val isSelected = goal == selectedGoal
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedGoal = goal
                    },
                    label = { Text(goal) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = primary.copy(alpha = 0.15f),
                        selectedLabelColor = primary,
                        selectedLeadingIconColor = primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        selectedBorderColor = primary.copy(alpha = 0.4f),
                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.focus_time_upper), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 2.sp)
            Text(
                text = "${focusDuration.toInt()} min",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary
            )
        }
        Slider(
            value = focusDuration,
            onValueChange = { focusDuration = it },
            valueRange = 5f..120f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.break_time_upper), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 2.sp)
            Text(
                text = "${breakDuration.toInt()} min",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = primary
            )
        }
        Slider(
            value = breakDuration,
            onValueChange = { breakDuration = it },
            valueRange = 1f..30f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun ProviderRow(
    iconResId: Int,
    name: String,
    isLinked: Boolean,
    onLink: () -> Unit,
    onUnlink: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painter = painterResource(id = iconResId), contentDescription = name, tint = Color.Unspecified, modifier = Modifier.size(24.dp).padding(end = 12.dp))
            Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        }

        if (isLinked) {
            OutlinedButton(
                onClick = onUnlink,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.height(36.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            ) {
                Text(stringResource(R.string.unlink), style = MaterialTheme.typography.labelMedium)
            }
        } else {
            OutlinedButton(
                onClick = onLink,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.height(36.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.link), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
