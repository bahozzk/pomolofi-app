package com.bahoz.pomolofi.service

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TrackType { MUSIC, AMBIANCE }

data class TrackInfo(
    val name: String,
    val resId: Int,
    val isPremium: Boolean,
    val type: TrackType,
    val icon: ImageVector
)

val AVAILABLE_TRACKS = listOf(
    TrackInfo("Calm Lo-Fi", com.bahoz.pomolofi.R.raw.calm, false, TrackType.MUSIC, Icons.Default.Headphones),
    TrackInfo("Deep Beats", com.bahoz.pomolofi.R.raw.beats, true, TrackType.MUSIC, Icons.Default.GraphicEq),
    TrackInfo("Chill Session", com.bahoz.pomolofi.R.raw.chill, true, TrackType.MUSIC, Icons.Default.SelfImprovement),
    TrackInfo("Monumental", com.bahoz.pomolofi.R.raw.monume, true, TrackType.MUSIC, Icons.Default.Castle),
    TrackInfo("Rainy Cafe", com.bahoz.pomolofi.R.raw.rain, false, TrackType.AMBIANCE, Icons.Default.Cloud),
    TrackInfo("Night Forest", com.bahoz.pomolofi.R.raw.night, false, TrackType.AMBIANCE, Icons.Default.Park),
    TrackInfo("Crackling Fire", com.bahoz.pomolofi.R.raw.fire, false, TrackType.AMBIANCE, Icons.Default.LocalFireDepartment),
    TrackInfo("Beach Waves", com.bahoz.pomolofi.R.raw.beach, false, TrackType.AMBIANCE, Icons.Default.Waves),
    TrackInfo("Summer Birds", com.bahoz.pomolofi.R.raw.birds, false, TrackType.AMBIANCE, Icons.Default.Nature),
    TrackInfo("Library Ambience", com.bahoz.pomolofi.R.raw.library, false, TrackType.AMBIANCE, Icons.Default.LibraryBooks)
)

data class TrackState(
    val id: String,
    val resId: Int,
    val volume: Float = 0.5f,
    val isPremium: Boolean = false
)

enum class ZenStrictness { LIGHT, MEDIUM, HARD }

enum class TimerState { IDLE, FOCUSING, SHORT_BREAK, LONG_BREAK }

object TimerStateManager {
    // ── Dynamic Durations (hydrated from Firestore/DataStore) ──
    var focusTimeSeconds = 25 * 60
        private set
    var breakTimeSeconds = 5 * 60
        private set

    // Loop settings
    var isLoopModeEnabled = false
    var targetCycles = 4
    var shortBreakDurationSeconds = 5 * 60
    var longBreakDurationSeconds = 15 * 60

    fun setDurations(focusMinutes: Int, breakMinutes: Int) {
        focusTimeSeconds = focusMinutes * 60
        breakTimeSeconds = breakMinutes * 60
        // If timer isn't running, update to reflect new duration
        if (!_isPlaying.value && !_isTimerActive.value) {
            totalTimeSeconds = if (_isFocusMode.value) focusTimeSeconds else breakTimeSeconds
            timeRemainingSeconds = totalTimeSeconds
            updateUI()
        }
    }

    fun setLoopSettings(enabled: Boolean, target: Int, shortBreak: Int, longBreak: Int) {
        isLoopModeEnabled = enabled
        targetCycles = target
        shortBreakDurationSeconds = shortBreak * 60
        longBreakDurationSeconds = longBreak * 60
    }

    private val _timerState = MutableStateFlow(TimerState.IDLE)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _currentCycle = MutableStateFlow(1)
    val currentCycle: StateFlow<Int> = _currentCycle.asStateFlow()

    private val _timeString = MutableStateFlow("25:00")
    val timeString: StateFlow<String> = _timeString.asStateFlow()

    private val _progress = MutableStateFlow(1.0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _totalTimeSecondsFlow = MutableStateFlow(25 * 60)
    val totalTimeSecondsFlow: StateFlow<Int> = _totalTimeSecondsFlow.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isTimerActive = MutableStateFlow(false)
    val isTimerActive: StateFlow<Boolean> = _isTimerActive.asStateFlow()

    private val _isFocusMode = MutableStateFlow(true)
    val isFocusMode: StateFlow<Boolean> = _isFocusMode.asStateFlow()

    // ── Modern Soundscape Mixer State ───────────────────────
    private val _tracks = MutableStateFlow<List<TrackState>>(
        listOf(TrackState("lofi", com.bahoz.pomolofi.R.raw.calm, 0.5f))
    )
    val tracks: StateFlow<List<TrackState>> = _tracks.asStateFlow()

    private val _saveDefaultMix = MutableStateFlow(true)
    val saveDefaultMix: StateFlow<Boolean> = _saveDefaultMix.asStateFlow()

    private val _autoPlayOnStart = MutableStateFlow(true)
    val autoPlayOnStart: StateFlow<Boolean> = _autoPlayOnStart.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _userTags = MutableStateFlow<List<String>>(listOf("Study", "Code", "Read"))
    val userTags: StateFlow<List<String>> = _userTags.asStateFlow()

    fun updateTrack(id: String, resId: Int, isPremium: Boolean = false) {
        val current = _tracks.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            if (resId == 0) {
                current.removeAt(index)
            } else {
                current[index] = current[index].copy(resId = resId, isPremium = isPremium)
            }
        } else if (resId != 0) {
            current.add(TrackState(id, resId, isPremium = isPremium))
        }
        _tracks.value = current
    }

    fun updateVolume(id: String, volume: Float) {
        val current = _tracks.value.toMutableList()
        val index = current.indexOfFirst { it.id == id }
        if (index != -1) {
            current[index] = current[index].copy(volume = volume.coerceIn(0f, 1f))
            _tracks.value = current
        }
    }

    fun setSaveDefaultMix(enabled: Boolean) { _saveDefaultMix.value = enabled }
    fun setAutoPlayOnStart(enabled: Boolean) { _autoPlayOnStart.value = enabled }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag
    }

    fun setUserTags(tags: List<String>) {
        _userTags.value = tags
    }

    private val _showSummary = MutableStateFlow(false)
    val showSummary: StateFlow<Boolean> = _showSummary.asStateFlow()

    // ── Strict Zen Mode ─────────────────────────────────────
    private val _isStrictZen = MutableStateFlow(false)
    val isStrictZen: StateFlow<Boolean> = _isStrictZen.asStateFlow()

    private val _zenStrictness = MutableStateFlow(ZenStrictness.LIGHT)
    val zenStrictness: StateFlow<ZenStrictness> = _zenStrictness.asStateFlow()

    // In-app zen warning banner (app name that triggered return)
    private val _zenWarningApp = MutableStateFlow<String?>(null)
    val zenWarningApp: StateFlow<String?> = _zenWarningApp.asStateFlow()

    private val _zenCountdown = MutableStateFlow<Int?>(null)
    val zenCountdown: StateFlow<Int?> = _zenCountdown.asStateFlow()

    private val _sessionFailed = MutableStateFlow(false)
    val sessionFailed: StateFlow<Boolean> = _sessionFailed.asStateFlow()

    private val _isAppInForeground = MutableStateFlow(true)
    val isAppInForeground: StateFlow<Boolean> = _isAppInForeground.asStateFlow()

    fun setStrictZen(enabled: Boolean) {
        _isStrictZen.value = enabled
    }

    fun setZenStrictness(level: ZenStrictness) {
        _zenStrictness.value = level
    }

    fun setZenCountdown(seconds: Int?) {
        _zenCountdown.value = seconds
    }

    fun setZenWarning(appName: String?) {
        _zenWarningApp.value = appName
    }

    fun setSessionFailed(failed: Boolean) {
        _sessionFailed.value = failed
    }

    fun setAppInForeground(foreground: Boolean) {
        _isAppInForeground.value = foreground
    }

    var timeRemainingSeconds = focusTimeSeconds
    var totalTimeSeconds = focusTimeSeconds

    fun setPlaying(playing: Boolean) {
        _isPlaying.value = playing
    }

    fun setTimerActive(active: Boolean) {
        _isTimerActive.value = active
        if (active) {
            if (_timerState.value == TimerState.IDLE) {
                _timerState.value = if (_isFocusMode.value) TimerState.FOCUSING else {
                    // This case shouldn't normally happen from IDLE unless specifically set
                    TimerState.SHORT_BREAK
                }
            }
            updateUI()
        } else {
            _timerState.value = TimerState.IDLE
        }
    }

    fun setShowSummary(show: Boolean) {
        _showSummary.value = show
    }

    fun setTimerState(state: TimerState) {
        _timerState.value = state
        when (state) {
            TimerState.IDLE -> {
                _isPlaying.value = false
                _isTimerActive.value = false
            }
            TimerState.FOCUSING -> {
                _isFocusMode.value = true
                totalTimeSeconds = focusTimeSeconds
                timeRemainingSeconds = totalTimeSeconds
            }
            TimerState.SHORT_BREAK -> {
                _isFocusMode.value = false
                totalTimeSeconds = shortBreakDurationSeconds
                timeRemainingSeconds = totalTimeSeconds
            }
            TimerState.LONG_BREAK -> {
                _isFocusMode.value = false
                totalTimeSeconds = longBreakDurationSeconds
                timeRemainingSeconds = totalTimeSeconds
            }
        }
        updateUI()
    }

    fun incrementCycle() {
        _currentCycle.value += 1
    }

    fun resetCycles() {
        _currentCycle.value = 1
    }

    fun setMode(isFocus: Boolean) {
        _isFocusMode.value = isFocus
        _timerState.value = if (isFocus) TimerState.FOCUSING else TimerState.SHORT_BREAK
        totalTimeSeconds = if (isFocus) focusTimeSeconds else {
            if (isLoopModeEnabled) shortBreakDurationSeconds else breakTimeSeconds
        }
        timeRemainingSeconds = totalTimeSeconds
        updateUI()
    }

    fun toggleMode() {
        if (_isPlaying.value) return
        setMode(!_isFocusMode.value)
    }

    fun setTime(remaining: Int, total: Int) {
        timeRemainingSeconds = remaining
        totalTimeSeconds = total
        updateUI()
    }

    fun adjustTime(seconds: Int) {
        if (_isPlaying.value) return
        val newTime = timeRemainingSeconds + seconds
        if (newTime in 10..7200) {
            timeRemainingSeconds = newTime
            totalTimeSeconds = timeRemainingSeconds
            if (_isFocusMode.value) {
                focusTimeSeconds = newTime
            } else {
                breakTimeSeconds = newTime
            }
            updateUI()
        }
    }

    fun resetToDefault() {
        if (_isPlaying.value) return
        totalTimeSeconds = if (_isFocusMode.value) focusTimeSeconds else {
            if (isLoopModeEnabled) shortBreakDurationSeconds else breakTimeSeconds
        }
        timeRemainingSeconds = totalTimeSeconds
        updateUI()
    }

    fun prepareForNextFocus() {
        _isFocusMode.value = true
        _timerState.value = TimerState.IDLE
        _isPlaying.value = false
        _isTimerActive.value = false
        totalTimeSeconds = focusTimeSeconds
        timeRemainingSeconds = totalTimeSeconds
        updateUI()
    }

    private val focusPresets = listOf(15 * 60, 25 * 60, 45 * 60, 60 * 60, 90 * 60)
    private val breakPresets = listOf(5 * 60, 10 * 60, 15 * 60)

    fun cyclePresets(forward: Boolean) {
        if (_isPlaying.value) return
        val presets = if (_isFocusMode.value) focusPresets else breakPresets
        val currentIndex = presets.indexOf(timeRemainingSeconds)
        
        val nextIndex = if (forward) {
            if (currentIndex == -1 || currentIndex == presets.lastIndex) 0 else currentIndex + 1
        } else {
            if (currentIndex <= 0) presets.lastIndex else currentIndex - 1
        }
        
        timeRemainingSeconds = presets[nextIndex]
        totalTimeSeconds = timeRemainingSeconds
        if (_isFocusMode.value) {
            focusTimeSeconds = timeRemainingSeconds
        } else {
            breakTimeSeconds = timeRemainingSeconds
        }
        updateUI()
    }

    fun setManualTime(minutes: Int, seconds: Int) {
        if (_isPlaying.value) return
        val total = (minutes * 60) + seconds
        if (total in 10..7200) {
            timeRemainingSeconds = total
            totalTimeSeconds = timeRemainingSeconds
            if (_isFocusMode.value) {
                focusTimeSeconds = total
            } else {
                breakTimeSeconds = total
            }
            updateUI()
        }
    }

    private fun updateUI() {
        val minutes = timeRemainingSeconds / 60
        val seconds = timeRemainingSeconds % 60
        _timeString.value = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        _progress.value = if (totalTimeSeconds > 0) timeRemainingSeconds.toFloat() / totalTimeSeconds.toFloat() else 1.0f
        _totalTimeSecondsFlow.value = totalTimeSeconds
    }
}
