package com.bahoz.pomolofi.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.pomolofi.repository.StatisticsRepository
import com.bahoz.pomolofi.repository.TagTimeRecord
import com.bahoz.pomolofi.service.TimerStateManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StatisticsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = StatisticsRepository(application)
    private val auth = FirebaseAuth.getInstance()

    private val _tagDistribution = MutableStateFlow<List<TagTimeRecord>>(emptyList())
    val tagDistribution: StateFlow<List<TagTimeRecord>> = _tagDistribution.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun loadStats() {
        val userId = auth.currentUser?.uid ?: "guest"
        val activeTags = TimerStateManager.userTags.value
        _isLoading.value = true
        viewModelScope.launch {
            repository.getStatsData(userId, activeTags).collect { stats ->
                _tagDistribution.value = stats.tagDistribution
                _isLoading.value = false
            }
        }
    }
}
