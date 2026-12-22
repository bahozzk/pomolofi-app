package com.bahoz.pomolofi.view.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import coil.compose.AsyncImage
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.ThemePreferences
import com.bahoz.pomolofi.view.profile.AccountPage
import com.bahoz.pomolofi.view.profile.DashboardBadge
import com.bahoz.pomolofi.view.profile.ProfileRowItem
import com.bahoz.pomolofi.view.profile.SubscriptionPage
import com.bahoz.pomolofi.viewmodel.HomeViewModel
import com.bahoz.pomolofi.ui.components.ZenDialog
import com.bahoz.pomolofi.ui.components.ZenButton
import com.bahoz.pomolofi.repository.UserPreferences
import com.bahoz.pomolofi.service.ZenStrictness
import kotlinx.coroutines.launch

enum class SettingsSection {
    MENU, THEME, SOUND, BEHAVIOR, TAGS, TERMS, ACCOUNT, WHITELIST
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(
    viewModel: HomeViewModel,
    isPremium: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onLogout: () -> Unit,
    initialSection: SettingsSection = SettingsSection.MENU
) {
    var currentSection by remember { mutableStateOf(initialSection) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePrefs = remember { ThemePreferences(context) }
    
    val isAdFree by viewModel.isAdFree.collectAsState()
    
    val themeMode by themePrefs.themeModeFlow.collectAsState(initial = 0)
    val isOledPureBlack by themePrefs.isOledPureBlackFlow.collectAsState(initial = true)
    val selectedPalette by themePrefs.selectedPaletteFlow.collectAsState(initial = 0)
    val isSystemColorSyncEnabled by themePrefs.isSystemColorSyncEnabledFlow.collectAsState(initial = true)

    var currentLanguageTag by remember { 
        mutableStateOf(AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: "")
    }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    var autoStartBreaks by remember { mutableStateOf(false) }
    var autoStartNextFocus by remember { mutableStateOf(false) }
    var keepScreenOn by remember { mutableStateOf(false) }
    var vibrationEnabled by remember { mutableStateOf(true) }
    var vibrateOnSessionEnd by remember { mutableStateOf(true) }
    var vibrateOnPause by remember { mutableStateOf(false) }
    var tickTockEnabled by remember { mutableStateOf(false) }
    var alarmSound by remember { mutableStateOf("Lo-Fi Chime") }

    BackHandler(enabled = currentSection != SettingsSection.MENU) {
        currentSection = SettingsSection.MENU
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = when(currentSection) {
                            SettingsSection.MENU -> stringResource(R.string.settings_title)
                            SettingsSection.THEME -> stringResource(R.string.theme_settings_title)
                            SettingsSection.SOUND -> stringResource(R.string.sound_vibration_title)
                            SettingsSection.BEHAVIOR -> stringResource(R.string.behaviors_title)
                            SettingsSection.TAGS -> "Manage Tags"
                            SettingsSection.TERMS -> stringResource(R.string.terms_privacy_title)
                            SettingsSection.ACCOUNT -> stringResource(R.string.account_settings_title)
                            SettingsSection.WHITELIST -> stringResource(R.string.whitelisted_apps_title)
                        },
                        fontWeight = FontWeight.SemiBold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentSection == SettingsSection.MENU) onNavigateBack()
                        else currentSection = SettingsSection.MENU
                    }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            Crossfade(targetState = currentSection, label = "settings_fade") { section ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                ) {
                    when (section) {
                        SettingsSection.MENU -> {
                            SettingsMenu(
                                viewModel = viewModel,
                                isPremium = isPremium,
                                isAdFree = isAdFree,
                                currentLanguageTag = currentLanguageTag,
                                onSectionSelect = { currentSection = it },
                                onShowLanguage = { showLanguageSheet = true },
                                onLogoutClick = { showLogoutConfirm = true },
                                onSignInClick = onLogout,
                                onNavigateToSubscription = onNavigateToSubscription
                            )
                        }
                        SettingsSection.THEME -> {
                            SectionTheme(
                                themeMode = themeMode,
                                isOledPureBlack = isOledPureBlack,
                                selectedPalette = selectedPalette,
                                isSystemColorSyncEnabled = isSystemColorSyncEnabled,
                                isPremium = isPremium,
                                onThemeModeChange = { scope.launch { themePrefs.setThemeMode(it) } },
                                onOledChange = { scope.launch { themePrefs.setOledPureBlack(it) } },
                                onPaletteChange = { scope.launch { themePrefs.setSelectedPalette(it) } },
                                onSystemColorSyncChange = { scope.launch { themePrefs.setSystemColorSyncEnabled(it) } },
                                onNavigateToSubscription = onNavigateToSubscription
                            )
                        }
                        SettingsSection.SOUND -> {
                            SectionSound(
                                vibrationEnabled = vibrationEnabled,
                                onVibrationChange = { vibrationEnabled = it },
                                tickTockEnabled = tickTockEnabled,
                                onTickTockChange = { tickTockEnabled = it },
                                vibrateOnSessionEnd = vibrateOnSessionEnd,
                                onVibrateOnSessionEndChange = { vibrateOnSessionEnd = it },
                                vibrateOnPause = vibrateOnPause,
                                onVibrateOnPauseChange = { vibrateOnPause = it },
                                alarmSound = alarmSound,
                                onAlarmSoundChange = { alarmSound = it }
                            )
                        }
                        SettingsSection.BEHAVIOR -> {
                            val prefs = viewModel.userPreferences.collectAsState().value ?: UserPreferences()
                            val isLoopModeEnabled by viewModel.isLoopModeEnabled.collectAsState()
                            val targetCycles by viewModel.targetCycles.collectAsState()
                            val shortBreakDuration by viewModel.shortBreakDuration.collectAsState()
                            val longBreakDuration by viewModel.longBreakDuration.collectAsState()
                            
                            SectionBehavior(
                                autoStartBreaks = autoStartBreaks,
                                onAutoStartBreaksChange = { autoStartBreaks = it },
                                autoStartNextFocus = autoStartNextFocus,
                                onAutoStartNextFocusChange = { autoStartNextFocus = it },
                                keepScreenOn = keepScreenOn,
                                onKeepScreenOnChange = { keepScreenOn = it },
                                zenStrictness = ZenStrictness.entries[prefs.zenStrictness.coerceIn(0, 2)],
                                onZenStrictnessChange = { viewModel.updateZenStrictness(it) },
                                isPremium = isPremium,
                                isLoopModeEnabled = isLoopModeEnabled,
                                onLoopModeEnabledChange = { viewModel.setLoopModeEnabled(it) },
                                targetCycles = targetCycles,
                                onTargetCyclesChange = { viewModel.setTargetCycles(it) },
                                shortBreakDuration = shortBreakDuration,
                                onShortBreakDurationChange = { viewModel.setShortBreakDuration(it) },
                                longBreakDuration = longBreakDuration,
                                onLongBreakDurationChange = { viewModel.setLongBreakDuration(it) }
                            )
                        }
                        SettingsSection.TAGS -> {
                            SectionTags(
                                tags = viewModel.userTags.collectAsState().value,
                                onAddTag = { viewModel.addTag(it) },
                                onDeleteTag = { viewModel.removeTag(it) },
                                isPremium = isPremium
                            )
                        }
                        SettingsSection.TERMS -> {
                            SectionTerms()
                        }
                        SettingsSection.ACCOUNT -> {
                            AccountPage(
                                viewModel = viewModel,
                                onLogoutComplete = onLogout
                            )
                        }
                        SettingsSection.WHITELIST -> {
                            WhitelistedAppsScreen(
                                onNavigateBack = { currentSection = SettingsSection.MENU }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguagePickerSheet(
            currentLanguageTag = currentLanguageTag,
            onLanguageSelected = { tag ->
                val locales = if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() 
                              else LocaleListCompat.forLanguageTags(tag)
                AppCompatDelegate.setApplicationLocales(locales)
                currentLanguageTag = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: ""
                showLanguageSheet = false
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showLogoutConfirm) {
        ZenDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = stringResource(R.string.logout),
            description = stringResource(R.string.settings_logout_subtitle),
            confirmText = stringResource(R.string.logout),
            dismissText = stringResource(R.string.cancel_label),
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            isDestructive = true,
            icon = {
                Box(modifier = Modifier.size(56.dp).background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(28.dp))
                }
            }
        )
    }
}

@Composable
private fun SettingsMenu(
    viewModel: HomeViewModel,
    isPremium: Boolean,
    isAdFree: Boolean,
    currentLanguageTag: String,
    onSectionSelect: (SettingsSection) -> Unit,
    onShowLanguage: () -> Unit,
    onLogoutClick: () -> Unit,
    onSignInClick: () -> Unit,
    onNavigateToSubscription: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val userPrefs by viewModel.userPreferences.collectAsState()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ── Authentication State Check ──────────────────────
        if (currentUser == null) {
            // ── Guest CTA Card ────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(28.dp))
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.sign_in_to_unlock),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.guest_lock_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ZenButton(
                        text = stringResource(R.string.sign_in),
                        onClick = onSignInClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // ── Authenticated Account Card ──────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(onClick = { onSectionSelect(SettingsSection.ACCOUNT) })
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(72.dp).border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                            if (currentUser?.photoUrl != null) {
                                AsyncImage(model = currentUser?.photoUrl, contentDescription = null, modifier = Modifier.size(68.dp).clip(CircleShape))
                            } else {
                                val initial = currentUser?.email?.firstOrNull()?.uppercase() ?: "P"
                                Box(modifier = Modifier.size(68.dp).background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) {
                                    Text(initial, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = currentUser?.displayName ?: stringResource(R.string.zen_user), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(text = currentUser?.email ?: stringResource(R.string.guest_email_fallback), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    Spacer(modifier = Modifier.height(20.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardBadge(icon = "⏱️", text = stringResource(R.string.time_minutes, userPrefs?.focusDuration ?: 25), modifier = Modifier.weight(1f))
                        DashboardBadge(icon = "☕", text = stringResource(R.string.time_minutes, userPrefs?.breakDuration ?: 5), modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Preference Sections
        Text(
            text = stringResource(R.string.settings_preferences).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )

        ProfileRowItem(
            icon = Icons.Default.Star,
            title = stringResource(R.string.settings_appearance_theme),
            subtitle = stringResource(R.string.settings_appearance_theme_subtitle),
            onClick = { onSectionSelect(SettingsSection.THEME) }
        )

        ProfileRowItem(
            icon = Icons.Outlined.Language,
            title = stringResource(R.string.settings_language),
            subtitle = run {
                val opt = appLanguageOptions.find { it.tag == currentLanguageTag }
                if (opt != null) "${opt.flag} ${opt.label}" else "🌐 System Default"
            },
            onClick = onShowLanguage
        )

        ProfileRowItem(
            icon = Icons.Default.Notifications,
            title = stringResource(R.string.settings_sound_vibration),
            subtitle = stringResource(R.string.settings_sound_vibration_subtitle),
            onClick = { onSectionSelect(SettingsSection.SOUND) }
        )

        if (!isAdFree) {
            com.bahoz.pomolofi.monetization.NativeAdViewWrapper(
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }

        ProfileRowItem(
            icon = Icons.Default.Star,
            title = stringResource(R.string.settings_behaviors),
            subtitle = stringResource(R.string.settings_behaviors_subtitle),
            onClick = { onSectionSelect(SettingsSection.BEHAVIOR) }
        )

        ProfileRowItem(
            icon = Icons.Default.Lock, // TODO: Use Shield icon if available
            title = stringResource(R.string.settings_allowed_apps),
            subtitle = stringResource(R.string.settings_allowed_apps_subtitle),
            onClick = { onSectionSelect(SettingsSection.WHITELIST) }
        )

        ProfileRowItem(
            icon = Icons.Default.Star,
            title = "Tags & Categories",
            subtitle = "Manage your focus categories",
            onClick = { onSectionSelect(SettingsSection.TAGS) }
        )

        ProfileRowItem(
            icon = Icons.Default.Star,
            title = stringResource(R.string.subscription_tab_premium),
            subtitle = stringResource(R.string.subscription_unlock_everything),
            onClick = onNavigateToSubscription
        )

        Spacer(modifier = Modifier.height(20.dp))

        // About Section
        Text(
            text = stringResource(R.string.settings_about).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
        )

        ProfileRowItem(
            icon = Icons.Default.Star,
            title = stringResource(R.string.settings_rate_app),
            subtitle = stringResource(R.string.settings_rate_app_subtitle),
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")))
                } catch (_: Exception) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")))
                }
            }
        )

        ProfileRowItem(
            icon = Icons.Default.Lock,
            title = stringResource(R.string.settings_terms_privacy),
            subtitle = stringResource(R.string.settings_terms_privacy_subtitle),
            onClick = { onSectionSelect(SettingsSection.TERMS) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        SectionData()

        // HIDE LOGOUT IF UN-AUTHENTICATED (GUEST)
        if (currentUser != null) {
            ProfileRowItem(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                title = stringResource(R.string.logout),
                subtitle = stringResource(R.string.settings_logout_subtitle),
                titleColor = MaterialTheme.colorScheme.error,
                iconTint = MaterialTheme.colorScheme.error,
                onClick = onLogoutClick
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
        Text(text = stringResource(R.string.settings_version), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(text = stringResource(R.string.settings_made_with_love), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        
        Spacer(modifier = Modifier.height(20.dp))
    }
}
