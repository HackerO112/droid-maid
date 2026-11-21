package com.freedroid.maid.feature.home

import android.app.Application
import android.content.Context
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
    val healthScore: Int = 100,
    val healthGrade: String = "A+ · Optimal",
    val hasAllFilesAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isShizukuRunning: Boolean = false,
    val isRefreshing: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database
    private val prefs = application.getSharedPreferences("droidmaid_storage_cache", Context.MODE_PRIVATE)

    private fun getCachedStats(): StorageStats {
        val total = prefs.getLong("total_bytes", 0L)
        val used = prefs.getLong("used_bytes", 0L)
        val free = prefs.getLong("free_bytes", 0L)
        return if (total > 0) StorageStats(totalBytes = total, usedBytes = used, freeBytes = free)
        else StorageStats()
    }

    private val _uiState = MutableStateFlow(
        HomeUiState(storageStats = getCachedStats()).let { initial ->
            val cached = initial.storageStats
            val usedPct = if (cached.totalBytes > 0) (cached.usedBytes.toDouble() / cached.totalBytes.toDouble() * 100).toInt() else 0
            val score = (100 - usedPct).coerceIn(10, 100)
            val grade = when {
                score >= 85 -> "A+ · Optimal"
                score >= 70 -> "B · Good"
                score >= 50 -> "C · Needs Optimization"
                else -> "D · Storage Critical"
            }
            initial.copy(healthScore = score, healthGrade = grade)
        }
    )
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

            // Persist to warm-start cache
            if (stats.totalBytes > 0) {
                prefs.edit()
                    .putLong("total_bytes", stats.totalBytes)
                    .putLong("used_bytes", stats.usedBytes)
                    .putLong("free_bytes", stats.freeBytes)
                    .apply()
            }

            val hasStorage = SafManager.hasAllFilesAccess()
            val hasUsage = SafManager.hasUsageStatsPermission(getApplication())
            val accessibilityEnabled = AppCleanerAccessibilityService.isAccessibilityServiceEnabled(getApplication())
            val shizuku = ShizukuManager.isRunning()

            val usedPercent = if (stats.totalBytes > 0) (stats.usedBytes.toDouble() / stats.totalBytes.toDouble() * 100).toInt() else 0
            val score = (100 - usedPercent).coerceIn(10, 100)
            val grade = when {
                score >= 85 -> "A+ · Optimal"
                score >= 70 -> "B · Good"
                score >= 50 -> "C · Needs Optimization"
                else -> "D · Storage Critical"
            }

            _uiState.value = HomeUiState(
                storageStats = stats,
                healthScore = score,
                healthGrade = grade,
                hasAllFilesAccess = hasStorage,
                hasUsageStatsAccess = hasUsage,
                isAccessibilityEnabled = accessibilityEnabled,
                isShizukuRunning = shizuku,
                isRefreshing = false
            )
        }
    }
}
