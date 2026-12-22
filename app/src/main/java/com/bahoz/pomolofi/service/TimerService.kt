package com.bahoz.pomolofi.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.app.PendingIntent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.content.pm.ServiceInfo
import android.os.PowerManager
import android.provider.Settings
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.media.app.NotificationCompat as MediaNotificationCompat
import com.bahoz.pomolofi.R
import com.bahoz.pomolofi.MainActivity
import com.bahoz.pomolofi.monetization.SessionManager
import com.google.firebase.auth.FirebaseAuth
import com.bahoz.pomolofi.repository.PreferenceRepository
import com.bahoz.pomolofi.repository.StatisticsRepository
import com.bahoz.pomolofi.widget.WidgetStateManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TimerService : LifecycleService() {

    private var mediaSession: MediaSessionCompat? = null
    private val repository = PreferenceRepository()
    private val auth = FirebaseAuth.getInstance()


    private val players = mutableMapOf<String, MediaPlayer>()
    private var softLandingPlayer: MediaPlayer? = null

    private var timerJob: Job? = null
    private var fadeJob: Job? = null

    companion object {
        const val CHANNEL_ID = "pomolofi_timer_channel"
        const val ALARM_CHANNEL_ID = "pomolofi_alarm_channel"
        const val NOTIFICATION_ID = 1
        const val ALARM_NOTIFICATION_ID = 999

        const val ACTION_START_TIMER = "start_timer"
        const val ACTION_PAUSE_TIMER = "pause_timer"
        const val ACTION_STOP_SERVICE = "stop_service"
        const val ACTION_UPDATE_VOLUME = "update_volume"
        const val ACTION_UPDATE_TRACKS = "update_tracks"
        
        const val ACTION_PLAY_PAUSE = "play_pause"
        const val ACTION_TOGGLE_TIMER = "TOGGLE_TIMER"
        const val ACTION_STOP = "stop"
        const val ACTION_FORCE_STOP = "force_stop"
        const val ACTION_SKIP_BREAK = "skip_break"
        const val ACTION_FAIL_SESSION = "fail_session"
        const val ACTION_SESSION_TERMINATED = "com.bahoz.pomolofi.SESSION_TERMINATED"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        createAlarmNotificationChannel()
    }

    private fun setupMediaSession() {
        if (mediaSession != null) return
        
        mediaSession = MediaSessionCompat(this, "TimerServiceMediaSession").apply {
            isActive = true
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    startTimer()
                    updateNotification()
                }

                override fun onPause() {
                    pauseTimer()
                    updateNotification()
                }

                override fun onStop() {
                    handleStop()
                }
            })
        }

        updateMediaMetadata()
    }

    private fun updateMediaMetadata() {
        val ms = mediaSession ?: return
        val minutes = TimerStateManager.timeRemainingSeconds / 60
        val seconds = TimerStateManager.timeRemainingSeconds % 60
        val timeString = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        
        val stateString = if (TimerStateManager.isFocusMode.value) getString(R.string.timer_service_session_state_focus) else getString(R.string.timer_service_session_state_break)

        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, timeString)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, stateString)
            .build()
        ms.setMetadata(metadata)
    }

    private fun updatePlaybackState() {
        val ms = mediaSession ?: return
        val isPlaying = TimerStateManager.isPlaying.value
        val state = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        
        val playbackState = PlaybackStateCompat.Builder()
            .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
            .setActions(PlaybackStateCompat.ACTION_PLAY_PAUSE or PlaybackStateCompat.ACTION_PAUSE or PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_STOP)
            .build()
            
        ms.setPlaybackState(playbackState)
    }

    private fun setupMediaPlayers() {
        releasePlayers()
        
        TimerStateManager.tracks.value.forEach { track ->
            if (track.resId != 0) {
                MediaPlayer.create(this, track.resId)?.apply {
                    isLooping = true
                    setVolume(track.volume, track.volume)
                    players[track.id] = this
                    if (TimerStateManager.isPlaying.value) {
                        try { start() } catch (_: IllegalStateException) {}
                    }
                }
            }
        }
    }

    private fun releasePlayers() {
        players.values.forEach {
            try {
                it.stop()
                it.release()
            } catch (_: IllegalStateException) {}
        }
        players.clear()
        softLandingPlayer?.release()
        softLandingPlayer = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        if (intent == null) {
            if (TimerStateManager.isTimerActive.value) {
                setupMediaSession()
                setupMediaPlayers()
                updateNotification()
            } else {
                handleStop()
            }
            return START_STICKY
        }

        when (intent.action) {
            ACTION_START_TIMER -> {
                setupMediaSession()
                setupMediaPlayers()
                startTimer()
                updateNotification()
            }
            ACTION_PAUSE_TIMER -> {
                setupMediaSession()
                setupMediaPlayers()
                pauseTimer()
                updateNotification()
            }
            ACTION_STOP_SERVICE -> handleStop()
            ACTION_UPDATE_VOLUME -> updateVolumes()
            ACTION_UPDATE_TRACKS -> setupMediaPlayers()
            ACTION_PLAY_PAUSE, ACTION_TOGGLE_TIMER -> {
                setupMediaSession()
                setupMediaPlayers()
                handlePlayPause()
            }
            ACTION_STOP -> handleStop()
            ACTION_SKIP_BREAK -> handleSkipBreak()
            ACTION_FAIL_SESSION -> handleFail()
            ACTION_FORCE_STOP -> {
                if (!TimerStateManager.isTimerActive.value) {
                    handleStop()
                }
            }
        }

        return START_NOT_STICKY
    }
    
    private fun handleSkipBreak() {
        TimerStateManager.setTimerState(TimerState.FOCUSING)
        startTimer()
        updateNotification()
    }

    private fun updateVolumes() {
        TimerStateManager.tracks.value.forEach { track ->
            players[track.id]?.setVolume(track.volume, track.volume)
        }
    }

    private fun handlePlayPause() {
        if (TimerStateManager.isPlaying.value) pauseTimer() else startTimer()
        updateNotification()
    }

    private fun handleStop() {
        sendBroadcast(Intent(ACTION_SESSION_TERMINATED))
        // Stop Strict Zen if active
        if (TimerStateManager.isStrictZen.value) {
            val zenIntent = Intent(this, ZenService::class.java).apply {
                action = ZenService.ACTION_STOP_ZEN
            }
            startService(zenIntent)
        }

        resetSessionUnlockStateAndSelections()
        pauseTimer()
        TimerStateManager.setTimerActive(false)
        TimerStateManager.setShowSummary(false)
        TimerStateManager.resetCycles()
        
        // Ensure we reset to Focus duration for next session
        TimerStateManager.prepareForNextFocus()
        
        WidgetStateManager.updateLiveState(this)
        
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
        
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleFail() {
        android.util.Log.e("TimerService", "Handling Session FAILURE")
        TimerStateManager.setSessionFailed(true)
        handleStop()
    }

    // ═══════════════════════════════════════════════════════════
    // NUCLEAR ALARM — WakeLock + Direct Launch + FullScreenIntent
    // ═══════════════════════════════════════════════════════════
    @Suppress("DEPRECATION")
    private fun handleTimerComplete() {
        val isFocusMode = TimerStateManager.isFocusMode.value
        val isLoopEnabled = TimerStateManager.isLoopModeEnabled

        sendBroadcast(Intent(ACTION_SESSION_TERMINATED))
        resetSessionUnlockStateAndSelections()
        
        // Grab ACTUAL session duration in seconds
        val durationSeconds = TimerStateManager.totalTimeSeconds.toLong()

        // ── RECORD FOCUS SESSION ──
        if (isFocusMode) {
            SessionManager.incrementCompletedSessions()
            lifecycleScope.launch {
                StatisticsRepository(this@TimerService).recordSession(
                    durationSeconds = durationSeconds,
                    tag = TimerStateManager.selectedTag.value
                )
            }
        }

        if (!isLoopEnabled) {
            // ORIGINAL BEHAVIOR
            TimerStateManager.setPlaying(false)
            TimerStateManager.setTimerActive(false)
            TimerStateManager.setTimerState(TimerState.IDLE)
            updatePlaybackState()
            WidgetStateManager.updateLiveState(this)
            
            timerJob?.cancel()
            fadeJob?.cancel()
            players.values.forEach { try { it.pause() } catch (_: IllegalStateException) {} }
            softLandingPlayer?.pause()

            // Stop Strict Zen
            if (TimerStateManager.isStrictZen.value) {
                val zenIntent = Intent(this, ZenService::class.java).apply {
                    action = ZenService.ACTION_STOP_ZEN
                }
                startService(zenIntent)
            }

            showSummaryAndAlarm(isFocusMode)
            
            mediaSession?.isActive = false
            mediaSession?.release()
            mediaSession = null
            
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            // POMODORO LOOP LOGIC
            val currentState = TimerStateManager.timerState.value
            
            if (isFocusMode) {
                // Focus session ended -> Always increment the cycle count first
                TimerStateManager.incrementCycle()
                
                val current = TimerStateManager.currentCycle.value
                val target = TimerStateManager.targetCycles
                
                if (current <= target) {
                    // We just finished a focus session that belongs to the current set.
                    // If it was the absolute last one, take a long break. Otherwise, short.
                    if (current == target) {
                        TimerStateManager.setTimerState(TimerState.LONG_BREAK)
                    } else {
                        TimerStateManager.setTimerState(TimerState.SHORT_BREAK)
                    }
                } else {
                    // Safety fallback: if we somehow exceeded the target, just finish
                    TimerStateManager.resetCycles()
                    handleStop()
                    showSummaryAndAlarm(true)
                    return
                }
            } else {
                // A break just ended
                if (currentState == TimerState.LONG_BREAK) {
                    // The long break is over -> The whole set is complete!
                    TimerStateManager.resetCycles()
                    handleStop()
                    showSummaryAndAlarm(false)
                    return
                } else {
                    // Short break ended -> Start the next focus session
                    TimerStateManager.setTimerState(TimerState.FOCUSING)
                }
            }
            
            // Auto-start next phase
            startTimer()
            updateNotification()
        }
    }

    private fun showSummaryAndAlarm(isFocusMode: Boolean) {
        val alarmIntent = Intent(this, com.bahoz.pomolofi.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("SHOW_SUMMARY", true)
        }

        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "PomoLofi:AlarmWakeLock"
        )
        wakeLock.acquire(5000L)

        val notificationManager = getSystemService(NotificationManager::class.java)

        if (Settings.canDrawOverlays(this)) {
            try {
                TimerStateManager.setShowSummary(true)
                startActivity(alarmIntent)
            } catch (e: Exception) {
                android.util.Log.w("TimerService", "Direct MainActivity launch blocked", e)
            }
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 100, alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val modeText = if (isFocusMode) getString(R.string.timer_service_focus_complete) else getString(R.string.timer_service_break_complete)
        val alarmNotification = NotificationCompat.Builder(this, ALARM_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.timer_service_alarm_title))
            .setContentText(modeText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .setOngoing(true)
            .build()
        
        notificationManager.notify(ALARM_NOTIFICATION_ID, alarmNotification)

        lifecycleScope.launch {
            delay(4000)
            try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) { }
        }
    }

    private fun resetSessionUnlockStateAndSelections() {
        SessionManager.resetSessionUnlocks()
        // Simple logic for now: keep non-premium tracks, reset others
        val currentTracks = TimerStateManager.tracks.value
        currentTracks.forEach { track ->
            if (track.isPremium) {
                TimerStateManager.updateTrack(track.id, 0)
                TimerStateManager.updateVolume(track.id, 0f)
            }
        }
    }

    private fun startTimer() {
        if (TimerStateManager.timeRemainingSeconds <= 0) return
        TimerStateManager.setTimerActive(true) // Ensure App UI switches to active session
        TimerStateManager.setPlaying(true)
        updatePlaybackState()
        updateMediaMetadata()
        WidgetStateManager.updateLiveState(this)
        players.values.forEach { try { it.start() } catch (_: IllegalStateException) {} }

        timerJob?.cancel()
        timerJob = lifecycleScope.launch {
            while (TimerStateManager.timeRemainingSeconds > 0 && TimerStateManager.isPlaying.value) {
                delay(1000)
                val remaining = TimerStateManager.timeRemainingSeconds - 1
                TimerStateManager.setTime(remaining, TimerStateManager.totalTimeSeconds)
                
                // ── Task 1: Soft Landing (10s before end) ──
                if (remaining == 10 && TimerStateManager.isFocusMode.value) {
                    startSoftLandingFade()
                }

                updateMediaMetadata()
                updateNotification()
                // Update widget every second for active timer
                WidgetStateManager.updateLiveState(this@TimerService)
            }
            if (TimerStateManager.timeRemainingSeconds <= 0) {
                handleTimerComplete()
            }
        }
    }

    private fun startSoftLandingFade() {
        fadeJob?.cancel()
        fadeJob = lifecycleScope.launch {
            // Prepare soft landing player
            softLandingPlayer?.release()
            softLandingPlayer = MediaPlayer.create(this@TimerService, R.raw.birds)?.apply {
                isLooping = true
                setVolume(0f, 0f)
                start()
            }

            val steps = 20
            val initialVolumes = TimerStateManager.tracks.value.associate { it.id to it.volume }
            
            for (i in 1..steps) {
                val fraction = i.toFloat() / steps
                val inverseFraction = 1f - fraction
                
                TimerStateManager.tracks.value.forEach { track ->
                    val fadedVol = (initialVolumes[track.id] ?: 0.5f) * inverseFraction
                    players[track.id]?.setVolume(fadedVol, fadedVol)
                }
                
                // Fade in birds to a gentle 0.6f of max
                val birdsVol = 0.6f * fraction
                softLandingPlayer?.setVolume(birdsVol, birdsVol)
                
                delay(500) // 20 steps * 500ms = 10s total
            }
        }
    }

    private fun pauseTimer() {
        TimerStateManager.setPlaying(false)
        updatePlaybackState()
        updateMediaMetadata()
        WidgetStateManager.updateLiveState(this)
        timerJob?.cancel()
        fadeJob?.cancel()
        players.values.forEach { try { it.pause() } catch (_: IllegalStateException) {} }
        softLandingPlayer?.pause()
    }

    private fun updateNotification() {
        val ms = mediaSession ?: return
        val isPlaying = TimerStateManager.isPlaying.value

        val playPauseTitle = if (isPlaying) getString(R.string.pause) else getString(R.string.resume)
        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val playPauseIntent = Intent(this, TimerService::class.java).apply { action = ACTION_TOGGLE_TIMER }
        val playPausePendingIntent = PendingIntent.getService(this, 1, playPauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val stopIntent = Intent(this, TimerService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val openAppIntent = Intent(this, MainActivity::class.java)
        val openAppPendingIntent = PendingIntent.getActivity(this, 3, openAppIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        // Ensure playback state reflects correct state for media session
        updatePlaybackState()
        updateMediaMetadata()

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(playPauseIcon, playPauseTitle, playPausePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.stop), stopPendingIntent)
            .setStyle(
                MediaNotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0)
                    .setMediaSession(ms.sessionToken)
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, builder.build())
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        timerJob?.cancel()
        releasePlayers()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.channel_music_timer_name)
            val descriptionText = getString(R.string.channel_music_timer_desc)
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createAlarmNotificationChannel() {
        val channel = NotificationChannel(
            ALARM_CHANNEL_ID,
            getString(R.string.channel_session_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.channel_session_alarm_desc)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500)
        }
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }
}
