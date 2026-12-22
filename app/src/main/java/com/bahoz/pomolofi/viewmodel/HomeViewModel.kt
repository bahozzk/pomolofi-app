package com.bahoz.pomolofi.viewmodel

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.pomolofi.service.TimerService
import com.bahoz.pomolofi.service.TimerStateManager
import com.bahoz.pomolofi.service.TrackState
import com.bahoz.pomolofi.service.ZenStrictness
import com.bahoz.pomolofi.service.AVAILABLE_TRACKS
import com.bahoz.pomolofi.service.TrackType
import com.bahoz.pomolofi.repository.SettingsRepository
import com.bahoz.pomolofi.service.TimerState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.facebook.CallbackManager
import com.facebook.login.LoginManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginResult
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.bahoz.pomolofi.repository.PreferenceRepository
import com.bahoz.pomolofi.repository.UserPreferences
import com.bahoz.pomolofi.repository.StatsData
import com.bahoz.pomolofi.repository.StatisticsRepository
import com.bahoz.pomolofi.service.ZenService
import com.bahoz.pomolofi.widget.WidgetStateManager
import com.bahoz.pomolofi.monetization.SessionManager
import com.bahoz.pomolofi.BuildConfig
import com.bahoz.pomolofi.R
import android.app.AlarmManager
import android.app.usage.UsageStatsManager
import android.provider.Settings
import com.bahoz.pomolofi.billing.BillingManager
import com.bahoz.pomolofi.repository.ThemePreferences

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    enum class DeleteAccountResult {
        SUCCESS,
        RECENT_LOGIN_REQUIRED,
        FAILED
    }

    // ═══════════════════════════════════════════════════════════
    // STATS & GAMIFICATION
    // ═══════════════════════════════════════════════════════════
    private val _statsData = MutableStateFlow<StatsData?>(null)
    val statsData: StateFlow<StatsData?> = _statsData.asStateFlow()

    private val _statsLoading = MutableStateFlow(false)
    val statsLoading: StateFlow<Boolean> = _statsLoading.asStateFlow()

    // ── Zen Mode ────────────────────────────────────────────
    val isStrictZen: StateFlow<Boolean> = TimerStateManager.isStrictZen
    val zenWarningApp: StateFlow<String?> = TimerStateManager.zenWarningApp
    val sessionFailed: StateFlow<Boolean> = TimerStateManager.sessionFailed

    val timerState: StateFlow<TimerState> = TimerStateManager.timerState
    val currentCycle: StateFlow<Int> = TimerStateManager.currentCycle

    private val settingsRepository = SettingsRepository(application)
    val isLoopModeEnabled = settingsRepository.isLoopModeEnabledFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val targetCycles = settingsRepository.targetCyclesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 4)
    val shortBreakDuration = settingsRepository.shortBreakDurationFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)
    val longBreakDuration = settingsRepository.longBreakDurationFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)
    val whitelistedPackages = settingsRepository.whitelistedPackagesFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    init {
        viewModelScope.launch {
            combine(
                isLoopModeEnabled,
                targetCycles,
                shortBreakDuration,
                longBreakDuration
            ) { enabled, target, short, long ->
                TimerStateManager.setLoopSettings(enabled, target, short, long)
            }.collect()
        }
    }

    fun setLoopModeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLoopModeEnabled(enabled) }
    }

    fun setTargetCycles(cycles: Int) {
        viewModelScope.launch { settingsRepository.setTargetCycles(cycles) }
    }

    fun setShortBreakDuration(minutes: Int) {
        viewModelScope.launch { settingsRepository.setShortBreakDuration(minutes) }
    }

    fun setLongBreakDuration(minutes: Int) {
        viewModelScope.launch { settingsRepository.setLongBreakDuration(minutes) }
    }

    fun toggleWhitelistedPackage(packageName: String) {
        viewModelScope.launch { settingsRepository.toggleWhitelistedPackage(packageName) }
    }

    fun skipBreak() {
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_SKIP_BREAK
        }
        getApplication<Application>().startService(intent)
    }

    fun dismissZenWarning() {
        TimerStateManager.setZenWarning(null)
    }

    fun dismissSessionFailed() {
        TimerStateManager.setSessionFailed(false)
    }

    fun hasUsageStatsPermission(): Boolean {
        val usageStatsManager = getApplication<Application>().getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, endTime - 60000, endTime)
        return stats != null && stats.isNotEmpty()
    }

    fun hasOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(getApplication())
    }

    /** Both permissions required for ruthless Strict Zen */
    fun hasAllZenPermissions(): Boolean {
        return hasUsageStatsPermission() && hasOverlayPermission()
    }

    fun openUsageStatsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    /** API 34+: Full screen intent is a restricted permission — check if granted */
    fun canUseFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            return nm.canUseFullScreenIntent()
        }
        return true // Pre-API 34: always allowed
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                android.net.Uri.parse("package:${context.packageName}")
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun canScheduleExactAlarms(context: Context = getApplication()): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (canScheduleExactAlarms(context)) return
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun startStrictZen() {
        val intent = Intent(getApplication(), ZenService::class.java).apply {
            action = ZenService.ACTION_START_ZEN
        }
        getApplication<Application>().startForegroundService(intent)
    }

    fun stopStrictZen() {
        val intent = Intent(getApplication(), ZenService::class.java).apply {
            action = ZenService.ACTION_STOP_ZEN
        }
        getApplication<Application>().startService(intent)
    }

    private val statisticsRepository = StatisticsRepository(application)
    private var statsJob: Job? = null

    fun loadStats() {
        val uid = auth.currentUser?.uid ?: return
        val activeTags = TimerStateManager.userTags.value
        statsJob?.cancel()
        statsJob = viewModelScope.launch {
            _statsLoading.value = true
            // Trigger Widget Sync on Stats Load
            statisticsRepository.refreshWidgets(uid)
            statisticsRepository.getStatsData(uid, activeTags).collect { stats ->
                _statsData.value = stats
                _statsLoading.value = false
            }
        }
    }

    /**
     * Records a completed session and updates the widget.
     */
    fun recordCompletedSession(focusMinutes: Int) {
        viewModelScope.launch {
            statisticsRepository.recordSession(focusMinutes.toLong() * 60)
        }
    }

    // ═══════════════════════════════════════════════════════════
    // AUTH STATE
    // ═══════════════════════════════════════════════════════════
    private val auth = FirebaseAuth.getInstance()
    private val _isLoggedIn = MutableStateFlow(auth.currentUser != null)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    // FIXED: Use a version counter to force recomposition on link/unlink
    private val _userVersion = MutableStateFlow(0)
    val userVersion: StateFlow<Int> = _userVersion.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    // Derived reactive provider list that updates on link/unlink
    private val _providerIds = MutableStateFlow<List<String>>(
        auth.currentUser?.providerData?.map { it.providerId } ?: emptyList()
    )
    val providerIds: StateFlow<List<String>> = _providerIds.asStateFlow()
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()
    private val _isAdFree = MutableStateFlow(false)
    val isAdFree: StateFlow<Boolean> = _isAdFree.asStateFlow()
    private var premiumJob: Job? = null
    private val _isRestoringPurchases = MutableStateFlow(false)
    val isRestoringPurchases: StateFlow<Boolean> = _isRestoringPurchases.asStateFlow()
    private val _restoreMessage = MutableStateFlow<String?>(null)
    val restoreMessage: StateFlow<String?> = _restoreMessage.asStateFlow()
    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    /**
     * Force-refreshes the current user and emits new providerIds.
     * This is the single source of truth for profile state sync.
     */
    private fun refreshUser() {
        auth.currentUser?.reload()?.addOnCompleteListener {
            val user = auth.currentUser
            _currentUser.value = user
            _providerIds.value = user?.providerData?.map { it.providerId } ?: emptyList()
            _userVersion.value += 1
            if (user != null) {
                // Once we have a real user, we are definitely no longer a "Guest"
                _isGuest.value = false
                if (!user.isAnonymous) {
                    applyEntitlements(user.email, premiumFromBilling = false)
                    observePremiumStatus(user.uid)
                }
            } else {
                premiumJob?.cancel()
                _isPremium.value = false
                _isAdFree.value = false
            }
        }
    }

    private fun applyEntitlements(email: String?, premiumFromBilling: Boolean) {
        when (email?.lowercase()) {
            "premium@pomolofi.com" -> {
                _isPremium.value = true
                _isAdFree.value = true
            }
            "adfree@pomolofi.com" -> {
                _isPremium.value = false
                _isAdFree.value = true
            }
            else -> {
                _isPremium.value = premiumFromBilling
                _isAdFree.value = premiumFromBilling
            }
        }
    }

    private fun observePremiumStatus(uid: String) {
        premiumJob?.cancel()
        premiumJob = viewModelScope.launch {
            preferenceRepository.getPremiumStatusFlow(uid).collect { premium ->
                applyEntitlements(auth.currentUser?.email, premium)
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // USER PREFERENCES (Firestore)
    // ═══════════════════════════════════════════════════════════
    private val preferenceRepository = PreferenceRepository()
    private val _userPreferences = MutableStateFlow<UserPreferences?>(null)
    val userPreferences: StateFlow<UserPreferences?> = _userPreferences.asStateFlow()

    fun checkIfUserIsOnboarded(uid: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val exists = preferenceRepository.checkUserExists(uid)
            if (exists) {
                val prefs = preferenceRepository.getUserPreferences(uid)
                _userPreferences.value = prefs
                // HYDRATE TIMER: Apply user's chosen durations
                prefs?.let { hydrateTimer(it) }
            }
            onResult(exists)
        }
    }

    fun saveUserPreferences(focusDuration: Int, breakDuration: Int, focusGoal: String, onComplete: (Boolean) -> Unit) {
        val user = auth.currentUser
        if (user != null) {
            val current = _userPreferences.value ?: UserPreferences()
            val prefs = current.copy(
                focusDuration = focusDuration,
                breakDuration = breakDuration,
                focusGoal = focusGoal
            )
            viewModelScope.launch {
                val success = preferenceRepository.saveUserPreferences(user.uid, prefs)
                if (success) {
                    _userPreferences.value = prefs
                    hydrateTimer(prefs)
                }
                onComplete(success)
            }
        } else {
            onComplete(false)
        }
    }

    fun updateZenStrictness(level: ZenStrictness) {
        val user = auth.currentUser ?: return
        val current = _userPreferences.value ?: UserPreferences()
        val prefs = current.copy(zenStrictness = level.ordinal)
        viewModelScope.launch {
            if (preferenceRepository.saveUserPreferences(user.uid, prefs)) {
                _userPreferences.value = prefs
                TimerStateManager.setZenStrictness(level)
            }
        }
    }

    fun updateZenEnabled(enabled: Boolean) {
        val user = auth.currentUser ?: return
        val current = _userPreferences.value ?: UserPreferences()
        val prefs = current.copy(isZenEnabled = enabled)
        viewModelScope.launch {
            if (preferenceRepository.saveUserPreferences(user.uid, prefs)) {
                _userPreferences.value = prefs
            }
        }
    }

    fun addTag(tagName: String) {
        val currentTags = userTags.value.toMutableList()
        if (tagName.isNotBlank() && !currentTags.contains(tagName)) {
            currentTags.add(tagName)
            TimerStateManager.setUserTags(currentTags)
            // Ideally sync to Firestore here too
        }
    }

    fun removeTag(tagName: String) {
        val currentTags = userTags.value.toMutableList()
        if (currentTags.remove(tagName)) {
            TimerStateManager.setUserTags(currentTags)
            if (selectedTag.value == tagName) {
                setSelectedTag(null)
            }
        }
    }

    /**
     * Hydrates the timer with user-chosen durations from Firestore.
     * Fixes the "25/5 bug" — timer now reflects onboarding choices.
     */
    private fun hydrateTimer(prefs: UserPreferences) {
        TimerStateManager.setDurations(prefs.focusDuration, prefs.breakDuration)
        TimerStateManager.setZenStrictness(ZenStrictness.entries[prefs.zenStrictness.coerceIn(0, 2)])
        TimerStateManager.setSaveDefaultMix(prefs.saveDefaultMix)
        TimerStateManager.setAutoPlayOnStart(prefs.autoPlayOnStart)
    }

    // ═══════════════════════════════════════════════════════════
    // AUTH METHODS
    // ═══════════════════════════════════════════════════════════
    fun signInWithEmail(email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        if(email.isBlank() || pass.isBlank()) {
            onResult(false, "Please fill in all fields.")
            return
        }
        auth.signInWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _isLoggedIn.value = true
                    refreshUser()
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message ?: "Login failed")
                }
            }
    }

    fun registerWithEmail(name: String, email: String, pass: String, onResult: (Boolean, String?) -> Unit) {
        if (name.isBlank() || email.isBlank() || pass.isBlank()) {
            onResult(false, "Please fill in all fields.")
            return
        }
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _isLoggedIn.value = true
                    refreshUser()
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message ?: "Registration failed")
                }
            }
    }

    private val _isGuest = MutableStateFlow(false)
    val isGuest: StateFlow<Boolean> = _isGuest.asStateFlow()

    fun continueAsGuest() {
        _isGuest.value = true
        _isLoggedIn.value = true
        _isPremium.value = false
        _isAdFree.value = false
    }

    fun signOut() {
        auth.signOut()
        _isLoggedIn.value = false
        _isGuest.value = false
        _currentUser.value = null
        _providerIds.value = emptyList()
        premiumJob?.cancel()
        _isPremium.value = false
        _isAdFree.value = false
    }

    fun deleteAccount(onResult: (DeleteAccountResult) -> Unit) {
        val user = auth.currentUser
        if (user == null || user.isAnonymous) {
            onResult(DeleteAccountResult.FAILED)
            return
        }
        _isDeletingAccount.value = true
        val uid = user.uid
        user.delete().addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                _isDeletingAccount.value = false
                if (task.exception is FirebaseAuthRecentLoginRequiredException) {
                    signOut()
                    onResult(DeleteAccountResult.RECENT_LOGIN_REQUIRED)
                } else {
                    onResult(DeleteAccountResult.FAILED)
                }
                return@addOnCompleteListener
            }
            viewModelScope.launch {
                // Best-effort remote cleanup after successful auth deletion
                preferenceRepository.deleteUserData(uid)

                // Clear local app/session state
                SessionManager.resetSessionUnlocks()
                TimerStateManager.setTimerActive(false)
                TimerStateManager.setShowSummary(false)
                TimerStateManager.setPlaying(false)
                TimerStateManager.setMode(true)
                TimerStateManager.setDurations(25, 5)
                TimerStateManager.setTime(TimerStateManager.totalTimeSeconds, TimerStateManager.totalTimeSeconds)

                ThemePreferences(getApplication()).resetToDefaults()
                getApplication<Application>()
                    .getSharedPreferences("pomolofi_widget", Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()

                auth.signOut()
                _isGuest.value = false
                _isLoggedIn.value = false
                _currentUser.value = null
                _providerIds.value = emptyList()
                premiumJob?.cancel()
                _isPremium.value = false
                _isAdFree.value = false
                _userPreferences.value = null
                _statsData.value = null
                _restoreMessage.value = null
                _isDeletingAccount.value = false
                onResult(DeleteAccountResult.SUCCESS)
            }
        }
    }

    fun clearRestoreMessage() {
        _restoreMessage.value = null
    }

    fun restorePurchases() {
        val user = auth.currentUser
        if (user == null || user.isAnonymous) {
            _restoreMessage.value = "Sign in to restore purchases."
            return
        }
        when (user.email?.lowercase()) {
            "premium@pomolofi.com", "adfree@pomolofi.com" -> {
                applyEntitlements(user.email, premiumFromBilling = false)
                _restoreMessage.value = "Reviewer VIP bypass applied."
                _isRestoringPurchases.value = false
                return
            }
        }
        _isRestoringPurchases.value = true
        BillingManager(getApplication()).restorePurchases { hasPurchase ->
            viewModelScope.launch {
                preferenceRepository.setPremiumStatus(user.uid, hasPurchase)
                applyEntitlements(user.email, hasPurchase)
                _isRestoringPurchases.value = false
                _restoreMessage.value = if (hasPurchase) {
                    "Purchases restored."
                } else {
                    "No active purchases found."
                }
            }
        }
    }

    fun signInWithGoogle(context: Context, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(
                    request = request,
                    context = context
                )

                val credential = result.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)

                    auth.signInWithCredential(firebaseCredential)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                _isLoggedIn.value = true
                                refreshUser()
                                onResult(true, null)
                            } else {
                                val exception = task.exception
                                if (exception is FirebaseAuthUserCollisionException) {
                                    onResult(false, "An account already exists with a different provider for this email. Please sign in with that provider first.")
                                } else {
                                    onResult(false, exception?.message ?: "Google sign-in failed.")
                                }
                            }
                        }
                } else {
                    onResult(false, "Unknown credential type returned.")
                }
            } catch (e: GetCredentialException) {
                e.printStackTrace()
                onResult(false, e.message)
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message)
            }
        }
    }

    fun signInWithFacebookToken(token: String, onResult: (Boolean, String?) -> Unit) {
        val credential = FacebookAuthProvider.getCredential(token)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _isLoggedIn.value = true
                    refreshUser()
                    onResult(true, null)
                } else {
                    val exception = task.exception
                    if (exception is FirebaseAuthUserCollisionException) {
                        val collisionEmail = exception.email
                        if (collisionEmail != null) {
                            onResult(false, "Account exists with a different provider for $collisionEmail. Please login with that provider first, then link Facebook in Profile.")
                        } else {
                            onResult(false, exception.message ?: "Facebook login failed due to account collision")
                        }
                    } else {
                        onResult(false, exception?.message ?: "Facebook login failed")
                    }
                }
            }
    }

    // Call this instance from LoginScreen/ProfileScreen before clicking facebook button
    val callbackManager = CallbackManager.Factory.create()

    init {
        LoginManager.getInstance().registerCallback(callbackManager, object : FacebookCallback<LoginResult> {
            override fun onSuccess(result: LoginResult) { }
            override fun onCancel() { }
            override fun onError(error: FacebookException) { }
        })
    }

    // ═══════════════════════════════════════════════════════════
    // LINK/UNLINK — Fixed for immediate recomposition
    // ═══════════════════════════════════════════════════════════
    fun linkFacebook(token: String, onResult: (Boolean, String?) -> Unit) {
        val credential = FacebookAuthProvider.getCredential(token)
        auth.currentUser?.linkWithCredential(credential)
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    refreshUser() // Immediately push new providerData to UI
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message ?: "Failed to link Facebook")
                }
            }
    }

    fun linkGoogle(context: Context, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
                    .setAutoSelectEnabled(true)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val result = credentialManager.getCredential(
                    request = request,
                    context = context
                )

                val credential = result.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                    auth.currentUser?.linkWithCredential(firebaseCredential)
                        ?.addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                refreshUser() // Immediately push new providerData to UI
                                onResult(true, null)
                            } else {
                                onResult(false, task.exception?.message ?: "Failed to link Google.")
                            }
                        }
                } else {
                    onResult(false, "Unknown credential type returned.")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                onResult(false, e.message)
            }
        }
    }

    fun unlinkProvider(providerId: String, onResult: (Boolean, String?) -> Unit) {
        auth.currentUser?.unlink(providerId)
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    refreshUser() // Immediately push updated providerData to UI
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message ?: "Failed to unlink")
                }
            }
    }

    fun updatePassword(password: String, onResult: (Boolean, String?) -> Unit) {
        auth.currentUser?.updatePassword(password)
            ?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    refreshUser()
                    onResult(true, null)
                } else {
                    onResult(false, task.exception?.message ?: "Failed to set password")
                }
            }
    }

    fun startFacebookLogin(activity: androidx.activity.ComponentActivity) {
        LoginManager.getInstance().logInWithReadPermissions(activity, listOf("email", "public_profile"))
    }

    // ═══════════════════════════════════════════════════════════
    // TIMER STATE DELEGATION
    // ═══════════════════════════════════════════════════════════
    val isTimerActive: StateFlow<Boolean> = TimerStateManager.isTimerActive
    val showSummary: StateFlow<Boolean> = TimerStateManager.showSummary
    val timeString: StateFlow<String> = TimerStateManager.timeString
    val progress: StateFlow<Float> = TimerStateManager.progress
    val totalTimeSeconds: StateFlow<Int> = TimerStateManager.totalTimeSecondsFlow
    val isPlaying: StateFlow<Boolean> = TimerStateManager.isPlaying
    val isFocusMode: StateFlow<Boolean> = TimerStateManager.isFocusMode

    val tracks: StateFlow<List<TrackState>> = TimerStateManager.tracks
    val saveDefaultMix: StateFlow<Boolean> = TimerStateManager.saveDefaultMix
    val autoPlayOnStart: StateFlow<Boolean> = TimerStateManager.autoPlayOnStart

    val selectedTag: StateFlow<String?> = TimerStateManager.selectedTag
    val userTags: StateFlow<List<String>> = TimerStateManager.userTags

    // Compatibility getters (will be removed after UI migration)
    val lofiTrack: StateFlow<Int> = tracks.map { it.find { t -> t.id == "lofi" }?.resId ?: 0 }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val ambient1Track: StateFlow<Int> = tracks.map { it.find { t -> t.id == "ambient1" }?.resId ?: 0 }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    val ambient2Track: StateFlow<Int> = tracks.map { it.find { t -> t.id == "ambient2" }?.resId ?: 0 }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)
    
    val lofiVolume: StateFlow<Float> = tracks.map { it.find { t -> t.id == "lofi" }?.volume ?: 0f }.stateIn(viewModelScope, SharingStarted.Eagerly, 0f)
    val ambient1Volume: StateFlow<Float> = tracks.map { it.find { t -> t.id == "ambient1" }?.volume ?: 0f }.stateIn(viewModelScope, SharingStarted.Eagerly, 0f)
    val ambient2Volume: StateFlow<Float> = tracks.map { it.find { t -> t.id == "ambient2" }?.volume ?: 0f }.stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    // ═══════════════════════════════════════════════════════════
    // UNIFIED 3-CHANNEL PREVIEW ENGINE
    // ═══════════════════════════════════════════════════════════
    private val previewPlayers = mutableMapOf<String, android.media.MediaPlayer>()
    private var unifiedPreviewJob: Job? = null
    private val previewVolumes = mutableMapOf<String, Float>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.bahoz.pomolofi.PLAY_PAUSE" -> toggleTimer()
                "com.bahoz.pomolofi.STOP" -> resetTimer()
            }
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction("com.bahoz.pomolofi.PLAY_PAUSE")
            addAction("com.bahoz.pomolofi.STOP")
        }

        ContextCompat.registerReceiver(
            getApplication<Application>(),
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        auth.currentUser?.takeIf { !it.isAnonymous }?.let {
            applyEntitlements(it.email, premiumFromBilling = false)
            observePremiumStatus(it.uid)
            loadStats()
        }

        // Global Sync: Stop app-level previews if timer starts (e.g. from widget)
        viewModelScope.launch {
            TimerStateManager.isTimerActive.collect { active ->
                if (active) {
                    stopAllPreviews()
                }
            }
        }
        
        // Initial widget refresh for guests or when starting up
        viewModelScope.launch {
            statisticsRepository.refreshWidgets(auth.currentUser?.uid)
        }
    }

    fun updateVolume(id: String, volume: Float) {
        TimerStateManager.updateVolume(id, volume)

        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_UPDATE_VOLUME
        }
        getApplication<Application>().startService(intent)

        // Unified Preview
        if (!isTimerActive.value) {
            val track = tracks.value.find { it.id == id }
            val trackResId = track?.resId ?: 0
            if (trackResId != 0 && volume > 0f) {
                previewVolumes[id] = volume
                ensurePreviewPlaying(id, trackResId, volume)
                resetUnifiedPreviewTimer()
            } else if (volume <= 0f) {
                stopSlotPreview(id)
            }
        }
    }

    private fun ensurePreviewPlaying(slot: String, trackResId: Int, volume: Float) {
        val existing = previewPlayers[slot]
        if (existing != null) {
            try {
                existing.setVolume(volume, volume)
            } catch (_: IllegalStateException) {
                previewPlayers.remove(slot)
                createPreviewPlayer(slot, trackResId, volume)
            }
        } else {
            createPreviewPlayer(slot, trackResId, volume)
        }
    }

    private fun createPreviewPlayer(slot: String, trackResId: Int, volume: Float) {
        android.media.MediaPlayer.create(getApplication(), trackResId)?.apply {
            setVolume(volume, volume)
            isLooping = true
            start()
            previewPlayers[slot] = this
        }
    }

    private fun stopSlotPreview(slot: String) {
        try {
            previewPlayers[slot]?.stop()
            previewPlayers[slot]?.release()
        } catch (_: IllegalStateException) { }
        previewPlayers.remove(slot)
        previewVolumes.remove(slot)
        if (previewPlayers.isEmpty()) {
            unifiedPreviewJob?.cancel()
            unifiedPreviewJob = null
        }
    }

    private fun resetUnifiedPreviewTimer() {
        unifiedPreviewJob?.cancel()
        unifiedPreviewJob = viewModelScope.launch {
            delay(6000)
            val steps = 15
            for (i in steps downTo 0) {
                val fraction = i.toFloat() / steps
                previewPlayers.forEach { (slot, player) ->
                    val targetVol = (previewVolumes[slot] ?: 0.5f) * fraction
                    try { player.setVolume(targetVol, targetVol) } catch (_: IllegalStateException) { }
                }
                delay(60)
            }
            previewPlayers.forEach { (_, player) ->
                try { player.stop(); player.release() } catch (_: IllegalStateException) { }
            }
            previewPlayers.clear()
            previewVolumes.clear()
        }
    }

    private fun stopAllPreviews() {
        unifiedPreviewJob?.cancel()
        unifiedPreviewJob = null
        previewPlayers.forEach { (_, player) ->
            try { player.stop(); player.release() } catch (_: IllegalStateException) { }
        }
        previewPlayers.clear()
        previewVolumes.clear()
    }

    fun updateTrack(id: String, trackResId: Int, isPremium: Boolean = false) {
        if (trackResId == 0) {
            TimerStateManager.updateTrack(id, 0)
            val intent = Intent(getApplication(), TimerService::class.java).apply {
                action = TimerService.ACTION_UPDATE_TRACKS
            }
            getApplication<Application>().startService(intent)
            stopSlotPreview(id)
            return
        }

        val trackInfo = AVAILABLE_TRACKS.find { it.resId == trackResId } ?: return
        val hasMusicAccess = SessionManager.isPremiumMusicUnlocked()
        val hasAmbianceAccess = SessionManager.isMultipleAmbianceUnlocked()
        val isUserPremium = _isPremium.value

        // Block Premium if not unlocked
        if (trackInfo.isPremium && !isUserPremium && !hasMusicAccess) return

        // Enforce Limits
        if (trackInfo.type == TrackType.MUSIC) {
            // Music limit is 1, handled by using the "lofi" ID
            TimerStateManager.updateTrack("lofi", trackResId, isPremium)
        } else {
            // Ambiance limit: 1 for free users
            val currentAmbianceCount = tracks.value.count { t -> 
                val info = AVAILABLE_TRACKS.find { it.resId == t.resId }
                info?.type == TrackType.AMBIANCE 
            }
            val isExistingActive = tracks.value.any { it.id == id && it.resId != 0 }
            
            if (!isUserPremium && !hasAmbianceAccess && !isExistingActive && currentAmbianceCount >= 1) {
                // Limit reached for free user, and not updating an existing slot
                return 
            }
            TimerStateManager.updateTrack(id, trackResId, isPremium)
        }

        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_UPDATE_TRACKS
        }
        getApplication<Application>().startService(intent)

        // Categorical exclusivity: stop old player for this slot, start new preview
        if (!isTimerActive.value) {
            stopSlotPreview(id)
            if (trackResId != 0) {
                val volume = tracks.value.find { it.id == id }?.volume ?: 0.5f
                if (volume > 0f) {
                    previewVolumes[id] = volume
                    createPreviewPlayer(id, trackResId, volume)
                    resetUnifiedPreviewTimer()
                }
            }
        }
    }

    fun removeTrack(id: String) {
        TimerStateManager.updateTrack(id, 0)
        stopSlotPreview(id)
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_UPDATE_TRACKS
        }
        getApplication<Application>().startService(intent)
    }

    fun setSaveDefaultMix(enabled: Boolean) {
        TimerStateManager.setSaveDefaultMix(enabled)
    }

    fun setAutoPlayOnStart(enabled: Boolean) {
        TimerStateManager.setAutoPlayOnStart(enabled)
    }

    fun setSelectedTag(tag: String?) {
        TimerStateManager.setSelectedTag(tag)
    }

    fun exportStatsToCsv(context: Context) {
        val stats = statsData.value ?: return
        val csv = StringBuilder()
        csv.append("Date,Focus Minutes,Sessions\n")
        stats.last30Days.forEach {
            csv.append("${it.date},${it.focusMinutes},${it.sessionCount}\n")
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "PomoLofi Stats Export")
            putExtra(Intent.EXTRA_TEXT, csv.toString())
        }
        context.startActivity(Intent.createChooser(intent, "Export Stats"))
    }

    // ═══════════════════════════════════════════════════════════
    // TIMER ACTIONS
    // ═══════════════════════════════════════════════════════════
    fun adjustTime(minutes: Int) {
        TimerStateManager.adjustTime(minutes)
    }

    fun startTimer() {
        stopAllPreviews()
        TimerStateManager.setTimerActive(true)
        if (!isPlaying.value) {
            val intent = Intent(getApplication(), TimerService::class.java).apply {
                action = TimerService.ACTION_START_TIMER
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                getApplication<Application>().startForegroundService(intent)
            } else {
                getApplication<Application>().startService(intent)
            }
        }
    }

    fun toggleTimer() {
        if (!isPlaying.value) {
            TimerStateManager.setTimerActive(true)
        }
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = if (isPlaying.value) TimerService.ACTION_PAUSE_TIMER else TimerService.ACTION_START_TIMER
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isPlaying.value) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    fun setMode(isFocus: Boolean) {
        TimerStateManager.setMode(isFocus)
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_PAUSE_TIMER
        }
        getApplication<Application>().startService(intent)
    }

    fun resetTimer() {
        // Stop Strict Zen if active
        if (TimerStateManager.isStrictZen.value) {
            stopStrictZen()
        }
        SessionManager.resetSessionUnlocks()
        
        // Clear all premium tracks
        val currentTracks = TimerStateManager.tracks.value
        currentTracks.forEach { track ->
            if (track.isPremium) {
                TimerStateManager.updateTrack(track.id, 0)
                TimerStateManager.updateVolume(track.id, 0f)
            }
        }

        TimerStateManager.setZenWarning(null)
        TimerStateManager.setTimerActive(false)
        TimerStateManager.setShowSummary(false)
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_STOP_SERVICE
        }
        getApplication<Application>().startService(intent)
    }

    fun startNextPhase() {
        TimerStateManager.setShowSummary(false)
        TimerStateManager.setZenWarning(null)
        setMode(!TimerStateManager.isFocusMode.value)
        startTimer()
    }

    fun dismissSummary() {
        TimerStateManager.setShowSummary(false)
        TimerStateManager.setTimerActive(false)
        TimerStateManager.setZenWarning(null)
        TimerStateManager.setMode(TimerStateManager.isFocusMode.value)
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().unregisterReceiver(receiver)
        stopAllPreviews()
    }
}
