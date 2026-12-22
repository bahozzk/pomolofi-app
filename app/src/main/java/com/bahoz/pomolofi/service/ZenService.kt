package com.bahoz.pomolofi.service

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.bahoz.pomolofi.MainActivity
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.repository.SettingsRepository
import kotlinx.coroutines.*

class ZenService : Service() {

    companion object {
        const val CHANNEL_ID = "pomolofi_zen_channel"
        const val NOTIFICATION_ID = 42
        const val ACTION_START_ZEN = "start_zen"
        const val ACTION_STOP_ZEN = "stop_zen"

        private val EXEMPT_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.android.server.telecom",
            "com.android.incallui",
            "com.android.mms",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.android.systemui",
            "com.bahoz.pomolofi",
            "com.android.settings",
            "com.samsung.android.app.settings",
            "com.google.android.permissioncontroller"
        )
    }

    private var monitorJob: Job? = null
    private var countdownJob: Job? = null
    private var lifecycleJob: Job? = null
    private var whitelistJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private lateinit var settingsRepository: SettingsRepository
    private var whitelistedPackages = emptySet<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        observeWhitelistedPackages()
        createNotificationChannel()
    }

    private fun observeWhitelistedPackages() {
        whitelistJob?.cancel()
        whitelistJob = serviceScope.launch {
            settingsRepository.whitelistedPackagesFlow.collect {
                whitelistedPackages = it
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ZEN -> {
                startForeground(NOTIFICATION_ID, buildForegroundNotification())
                startMonitoring()
                observeAppLifecycle()
                TimerStateManager.setStrictZen(true)
            }
            ACTION_STOP_ZEN -> {
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun observeAppLifecycle() {
        lifecycleJob?.cancel()
        lifecycleJob = serviceScope.launch {
            TimerStateManager.isAppInForeground.collect { isForeground ->
                if (isForeground) {
                    android.util.Log.d("ZenService", "App in foreground, stopping countdown")
                    stopCountdown()
                } else {
                    // CRITICAL: Disable strictness during breaks
                    if (!TimerStateManager.isFocusMode.value) return@collect

                    android.util.Log.d("ZenService", "App in background, checking strictness")
                    
                    // Check if newly opened app is whitelisted before triggering
                    val currentApp = getCurrentForegroundApp()
                    if (currentApp == "com.bahoz.pomolofi" || currentApp in EXEMPT_PACKAGES || currentApp in whitelistedPackages) {
                        return@collect
                    }

                    if (TimerStateManager.zenStrictness.value == ZenStrictness.MEDIUM && TimerStateManager.isTimerActive.value) {
                        startMediumMode("Home / Other App")
                    }
                }
            }
        }
    }

    private fun startMonitoring() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                delay(800) // Faster polling for better "immediate" feel
                if (TimerStateManager.isFocusMode.value) {
                    checkForegroundApp()
                }
            }
        }
    }

    private fun getCurrentForegroundApp(): String? {
        try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val endTime = System.currentTimeMillis()
            val beginTime = endTime - 3000

            val usageStats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                beginTime,
                endTime
            )

            if (usageStats.isNullOrEmpty()) return null

            return usageStats
                .filter { it.lastTimeUsed > 0 }
                .maxByOrNull { it.lastTimeUsed }
                ?.packageName
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun checkForegroundApp() {
        val currentApp = getCurrentForegroundApp() ?: return

        // CRITICAL: Stale UsageStats check. 
        // Do NOT call stopCountdown() here. Return logic is handled by observeAppLifecycle.
        if (currentApp == "com.bahoz.pomolofi") return

        if (currentApp !in EXEMPT_PACKAGES && currentApp !in whitelistedPackages) {
            // Ignore internal android packages that are not user-facing apps
            if (currentApp.startsWith("com.android.systemui")) return
            
            val appName = if (currentApp.startsWith("com.android.")) "System Distraction" 
                          else getAppDisplayName(currentApp)
            handleDistraction(appName)
        }
    }

    private fun getAppDisplayName(packageName: String): String {
        return try {
            val pm = packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            packageName.split(".").lastOrNull()?.replaceFirstChar { it.uppercase() } ?: "Distraction"
        }
    }

    private fun handleDistraction(appName: String) {
        // Double check if app is actually in background before triggering
        if (TimerStateManager.isAppInForeground.value) return
        
        val strictness = TimerStateManager.zenStrictness.value
        TimerStateManager.setZenWarning(appName)

        when (strictness) {
            ZenStrictness.LIGHT -> {
                fireLightNotification(appName)
            }
            ZenStrictness.MEDIUM -> {
                startMediumMode(appName)
            }
            ZenStrictness.HARD -> {
                // Handled via startLockTask in MainActivity
            }
        }
    }

    private fun fireLightNotification(appName: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.zen_distraction_detected))
            .setContentText(getString(R.string.zen_avoid_app, appName))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID + 2, notification)
    }

    private fun startMediumMode(appName: String) {
        if (countdownJob != null) return
        
        android.util.Log.d("ZenService", "Starting Medium Mode Countdown for $appName")
        val baseTime = System.currentTimeMillis() + 10000
        fireMediumModeAlert(appName, baseTime)
        
        countdownJob = serviceScope.launch {
            for (i in 10 downTo 0) {
                TimerStateManager.setZenCountdown(i)
                if (i == 0) {
                    // CRITICAL: Final check - only fail if STILL in background
                    if (!TimerStateManager.isAppInForeground.value) {
                        android.util.Log.w("ZenService", "Countdown reached 0, killing session")
                        fireFailNotification()
                        killSession()
                    } else {
                        android.util.Log.d("ZenService", "Countdown reached 0 but app in foreground, stopping")
                        stopCountdown()
                    }
                }
                delay(1000)
            }
        }
    }

    private fun fireMediumModeAlert(appName: String, baseTime: Long) {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 300, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.session_failing_soon))
            .setContentText(getString(R.string.zen_return_now, appName))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(baseTime)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(false)
            .setOngoing(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID + 1, notification)
    }

    private fun stopCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        TimerStateManager.setZenCountdown(null)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.cancel(NOTIFICATION_ID + 1)
    }

    private fun fireFailNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.session_failed))
            .setContentText(getString(R.string.zen_stay_away_canceled))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID + 3, notification)
    }

    private fun killSession() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_FAIL_SESSION
        }
        startService(intent)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Zen Mode",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Focus monitoring and alerts"
            setBypassDnd(true)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private fun buildForegroundNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.strict_zen_mode))
            .setContentText(getString(R.string.zen_monitoring))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        monitorJob?.cancel()
        stopCountdown()
        TimerStateManager.setStrictZen(false)
        TimerStateManager.setZenWarning(null)
        serviceScope.cancel()
    }
}
