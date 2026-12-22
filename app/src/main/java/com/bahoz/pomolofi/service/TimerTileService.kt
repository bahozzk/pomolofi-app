package com.bahoz.pomolofi.service

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class TimerTileService : TileService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val isPlaying = TimerStateManager.isPlaying.value
        val isTimerActive = TimerStateManager.isTimerActive.value

        tile.state = if (isTimerActive && isPlaying) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (isTimerActive) TimerStateManager.timeString.value else "PomoLofi"
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_TOGGLE_TIMER
        }
        startService(intent)
        
        // Brief delay to allow state update before refreshing tile UI
        serviceScope.launch {
            kotlinx.coroutines.delay(200)
            updateTile()
        }
    }
}
