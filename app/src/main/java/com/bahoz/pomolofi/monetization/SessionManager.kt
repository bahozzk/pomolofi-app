package com.bahoz.pomolofi.monetization

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SessionManager {
    private val _isAmbienceUnlockedForSession = MutableStateFlow(false)
    val isAmbienceUnlockedForSession: StateFlow<Boolean> = _isAmbienceUnlockedForSession.asStateFlow()

    private val _isPremiumMusicUnlockedForSession = MutableStateFlow(false)
    val isPremiumMusicUnlockedForSession: StateFlow<Boolean> = _isPremiumMusicUnlockedForSession.asStateFlow()

    private val _completedSessionsCount = MutableStateFlow(0)
    val completedSessionsCount: StateFlow<Int> = _completedSessionsCount.asStateFlow()

    private val _premiumMusicUnlockTimestamp = MutableStateFlow(0L)
    val premiumMusicUnlockTimestamp: StateFlow<Long> = _premiumMusicUnlockTimestamp.asStateFlow()

    private val _multipleAmbianceUnlockTimestamp = MutableStateFlow(0L)
    val multipleAmbianceUnlockTimestamp: StateFlow<Long> = _multipleAmbianceUnlockTimestamp.asStateFlow()

    private val _premiumThemesUnlockTimestamp = MutableStateFlow(0L)
    val premiumThemesUnlockTimestamp: StateFlow<Long> = _premiumThemesUnlockTimestamp.asStateFlow()

    fun incrementCompletedSessions() {
        _completedSessionsCount.value += 1
    }

    fun isPremiumMusicUnlocked(): Boolean {
        return System.currentTimeMillis() < _premiumMusicUnlockTimestamp.value
    }

    fun isMultipleAmbianceUnlocked(): Boolean {
        return System.currentTimeMillis() < _multipleAmbianceUnlockTimestamp.value
    }

    fun isPremiumThemesUnlocked(): Boolean {
        return System.currentTimeMillis() < _premiumThemesUnlockTimestamp.value
    }

    fun grantPremiumMusic24h() {
        _premiumMusicUnlockTimestamp.value = System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
    }

    fun grantMultipleAmbiance24h() {
        _multipleAmbianceUnlockTimestamp.value = System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
    }

    fun grantPremiumThemes24h() {
        _premiumThemesUnlockTimestamp.value = System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
    }

    fun shouldShowInterstitial(): Boolean {
        // Show every 3 sessions
        return _completedSessionsCount.value > 0 && _completedSessionsCount.value % 3 == 0
    }

    fun unlockAmbienceForSession() {
        _isAmbienceUnlockedForSession.value = true
    }

    fun unlockPremiumMusicForSession() {
        _isPremiumMusicUnlockedForSession.value = true
    }

    fun resetSessionUnlocks() {
        _isAmbienceUnlockedForSession.value = false
        _isPremiumMusicUnlockedForSession.value = false
    }
}
