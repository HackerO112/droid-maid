package com.freedroid.maid.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

data class SettingsUiState(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val largeImageThresholdMb: Int = 5,
    val largeVideoThresholdMb: Int = 50,
    val scheduledNotificationsEnabled: Boolean = true
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.value = _uiState.value.copy(themeMode = mode)
    }

    fun setScheduledNotifications(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(scheduledNotificationsEnabled = enabled)
    }
}
