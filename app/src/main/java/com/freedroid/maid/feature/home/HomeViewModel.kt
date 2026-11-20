package com.freedroid.maid.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.model.StorageStats
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.ShizukuManager
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.service.AppCleanerAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val storageStats: StorageStats = StorageStats(),
    val hasAllFilesAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isShizukuRunning: Boolean = false,
    val isRefreshing: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentCleanings: StateFlow<List<CleaningRecordEntity>> = db.cleaningDao()
        .getRecentRecords(5)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalBytesFreed: StateFlow<Long?> = db.cleaningDao()
        .getTotalBytesFreed()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    init {
        refreshStats()
    }

    fun refreshStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            val stats = withContext(Dispatchers.IO) {
                StorageUtils.getStorageStats(getApplication())
            }
            val hasStorage = SafManager.hasAllFilesAccess()
            val hasUsage = SafManager.hasUsageStatsPermission(getApplication())
            val accessibilityEnabled = AppCleanerAccessibilityService.isAccessibilityServiceEnabled(getApplication())
            val shizuku = ShizukuManager.isRunning()

            _uiState.value = HomeUiState(
                storageStats = stats,
                hasAllFilesAccess = hasStorage,
                hasUsageStatsAccess = hasUsage,
                isAccessibilityEnabled = accessibilityEnabled,
                isShizukuRunning = shizuku,
                isRefreshing = false
            )
        }
    }
}
