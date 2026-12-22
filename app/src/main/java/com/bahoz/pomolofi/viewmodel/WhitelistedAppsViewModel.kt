package com.bahoz.pomolofi.viewmodel

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.pomolofi.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppInfo(
    val packageName: String,
    val name: String,
    val icon: Drawable?,
    val isSystemApp: Boolean
)

class WhitelistedAppsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepository = SettingsRepository(application)
    private val packageManager = application.packageManager

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps = _installedApps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    val whitelistedPackages = settingsRepository.whitelistedPackagesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet()
    )

    init {
        loadInstalledApps()
    }

    private fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoading.value = true
            val apps = withContext(Dispatchers.IO) {
                val allApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                allApps.filter { app ->
                    // Filter out system apps that don't have a launcher intent, 
                    // or keep specific ones if needed. 
                    // We primarily want user-installed apps or productivity tools.
                    packageManager.getLaunchIntentForPackage(app.packageName) != null
                }.map { app ->
                    AppInfo(
                        packageName = app.packageName,
                        name = packageManager.getApplicationLabel(app).toString(),
                        icon = packageManager.getApplicationIcon(app),
                        isSystemApp = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    )
                }.sortedBy { it.name.lowercase() }
            }
            _installedApps.value = apps
            _isLoading.value = false
        }
    }

    fun toggleWhitelistedPackage(packageName: String) {
        viewModelScope.launch {
            settingsRepository.toggleWhitelistedPackage(packageName)
        }
    }
}
