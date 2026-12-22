package com.bahoz.pomolofi

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bahoz.pomolofi.ui.theme.PomoLofiTheme
import com.bahoz.pomolofi.view.onboard_login.login.LoginPage
import com.bahoz.pomolofi.view.onboard_login.login.RegisterPage
import com.bahoz.pomolofi.view.onboard_login.onboarding.OnboardingPage
import com.bahoz.pomolofi.view.home.HomePage
import com.bahoz.pomolofi.view.statics.StatisticsPage
import com.bahoz.pomolofi.view.settings.SettingsPage
import com.bahoz.pomolofi.view.settings.SettingsSection
import com.bahoz.pomolofi.view.profile.SubscriptionPage
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bahoz.pomolofi.viewmodel.HomeViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bahoz.pomolofi.service.TimerStateManager
import com.bahoz.pomolofi.service.TimerService

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Track lifecycle for Zen Mode
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> TimerStateManager.setAppInForeground(true)
                Lifecycle.Event.ON_STOP -> TimerStateManager.setAppInForeground(false)
                else -> {}
            }
        })
        
        // Wake device and show over lock screen for Alarm/Summary
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )

        handleAlarmIntent(intent)
        
        setContent {
            val context = LocalContext.current
            val viewModel: HomeViewModel = viewModel()
            val zenCountdown by TimerStateManager.zenCountdown.collectAsState()
            val zenStrictness by TimerStateManager.zenStrictness.collectAsState()
            val isStrictZen by TimerStateManager.isStrictZen.collectAsState()

            LaunchedEffect(isStrictZen, zenStrictness) {
                if (isStrictZen && zenStrictness == com.bahoz.pomolofi.service.ZenStrictness.HARD) {
                    try { startLockTask() } catch (_: Exception) {}
                } else {
                    try { stopLockTask() } catch (_: Exception) {}
                }
            }

            val isLoggedIn by viewModel.isLoggedIn.collectAsState()
            val isPremium by viewModel.isPremium.collectAsState()
            val isAdFree by viewModel.isAdFree.collectAsState()

            DisposableEffect(Unit) {
                val receiver = object : android.content.BroadcastReceiver() {
                    override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                        if (intent?.action == com.bahoz.pomolofi.service.TimerService.ACTION_SESSION_TERMINATED) {
                            try { stopLockTask() } catch (_: Exception) {}
                            
                            // ── AdMob Interstitial Trigger ──
                            if (com.bahoz.pomolofi.monetization.SessionManager.shouldShowInterstitial() && !isAdFree) {
                                com.bahoz.pomolofi.monetization.AdManager.showInterstitial(this@MainActivity)
                            }
                        }
                    }
                }
                val filter = android.content.IntentFilter(com.bahoz.pomolofi.service.TimerService.ACTION_SESSION_TERMINATED)
                androidx.core.content.ContextCompat.registerReceiver(
                    this@MainActivity,
                    receiver,
                    filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                )
                onDispose {
                    unregisterReceiver(receiver)
                }
            }

            val themePrefs = remember { com.bahoz.pomolofi.repository.ThemePreferences(context) }
            val themeMode by themePrefs.themeModeFlow.collectAsState(initial = 0)
            val isOledPureBlack by themePrefs.isOledPureBlackFlow.collectAsState(initial = true)
            val selectedPalette by themePrefs.selectedPaletteFlow.collectAsState(initial = 0)
            val isSystemColorSyncEnabled by themePrefs.isSystemColorSyncEnabledFlow.collectAsState(initial = true)

            PomoLofiTheme(
                themeMode = themeMode,
                isOledPureBlack = isOledPureBlack,
                selectedPalette = selectedPalette,
                isSystemColorSyncEnabled = isSystemColorSyncEnabled,
                isPremium = isPremium
            ) {
                val navController = rememberNavController()
                val startDestination = if (isLoggedIn) "splash" else "login"

                LaunchedEffect(isLoggedIn) {
                    if (!isLoggedIn) {
                        navController.navigate("login") {
                            popUpTo(0)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = startDestination
                        ) {
                            composable("login") {
                                LoginPage(
                                    viewModel = viewModel,
                                    onNavigateToRegister = { navController.navigate("register") },
                                    onLoginSuccess = {
                                        navController.navigate("splash") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("register") {
                                RegisterPage(
                                    viewModel = viewModel,
                                    onNavigateToLogin = { navController.navigate("login") },
                                    onRegisterSuccess = {
                                        navController.navigate("splash") {
                                            popUpTo("register") { inclusive = true }
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("splash") {
                                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                val isGuest by viewModel.isGuest.collectAsState()
                                val currentUser by viewModel.currentUser.collectAsState()

                                LaunchedEffect(currentUser, isGuest) {
                                    if (isGuest) {
                                        navController.navigate("home") {
                                            popUpTo("splash") { inclusive = true }
                                        }
                                        return@LaunchedEffect
                                    }
                                    currentUser?.let { user ->
                                        viewModel.checkIfUserIsOnboarded(user.uid) { isOnboarded ->
                                            if (isOnboarded) {
                                                navController.navigate("home") {
                                                    popUpTo("splash") { inclusive = true }
                                                }
                                            } else {
                                                navController.navigate("onboarding") {
                                                    popUpTo("splash") { inclusive = true }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            composable("onboarding") {
                                OnboardingPage(
                                    viewModel = viewModel,
                                    onOnboardingComplete = {
                                        navController.navigate("home") {
                                            popUpTo("onboarding") { inclusive = true }
                                        }
                                    },
                                )
                            }
                            composable("home") {
                                HomePage(
                                    viewModel = viewModel,
                                    onNavigateToProfile = { section -> 
                                        val route = if (section != null) "settings?section=$section" else "settings"
                                        navController.navigate(route)
                                    },
                                    onNavigateToStats = { navController.navigate("stats") },
                                    onNavigateToSubscription = { navController.navigate("subscription") }
                                )
                            }
                            composable("stats") {
                                StatisticsPage(
                                    viewModel = viewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = "settings?section={section}",
                                arguments = listOf(navArgument("section") { 
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                })
                            ) { backStackEntry ->
                                val sectionStr = backStackEntry.arguments?.getString("section")
                                val initialSection = try {
                                    if (sectionStr != null) SettingsSection.valueOf(sectionStr) 
                                    else SettingsSection.MENU
                                } catch (_: Exception) {
                                    SettingsSection.MENU
                                }

                                SettingsPage(
                                    viewModel = viewModel,
                                    isPremium = isPremium,
                                    initialSection = initialSection,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToSubscription = { navController.navigate("subscription") },
                                    onLogout = {
                                        viewModel.signOut()
                                        navController.navigate("login") {
                                            popUpTo(0)
                                        }
                                    }
                                )
                            }
                            composable("subscription") {
                                val currentUser by viewModel.currentUser.collectAsState()
                                SubscriptionPage(
                                    isPremium = isPremium,
                                    isAdFree = isAdFree,
                                    userEmail = currentUser?.email,
                                    onNavigateBack = { navController.popBackStack() },
                                    onRestorePurchases = { viewModel.restorePurchases() }
                                )
                            }
                        }

                        if (zenCountdown != null) {
                            com.bahoz.pomolofi.ui.components.ZenCountdownOverlay(
                                seconds = zenCountdown!!,
                                appName = TimerStateManager.zenWarningApp.collectAsState().value ?: "Unknown App"
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlarmIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!TimerStateManager.isTimerActive.value) {
            val intent = Intent(this, com.bahoz.pomolofi.service.TimerService::class.java).apply {
                action = com.bahoz.pomolofi.service.TimerService.ACTION_FORCE_STOP
            }
            startService(intent)
        }
    }

    private fun handleAlarmIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("SHOW_SUMMARY", false) == true) {
            TimerStateManager.setShowSummary(true)
        }
    }
}
