package com.freedroid.maid.feature.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.core.model.StorageStats
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.ShizukuManager
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.service.AppCleanerAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val storageStats: StorageStats = StorageStats(),
    val measuredJunkBytes: Long? = null,
    val measuredJunkCount: Int = 0,
    val healthScore: Int = 0,
    val healthGrade: String = "Storage unavailable",
    val hasAllFilesAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isShizukuRunning: Boolean = false,
    val isRefreshing: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("droidmaid_storage_cache", Context.MODE_PRIVATE)

    private fun getCachedStats(): StorageStats {
        val total = prefs.getLong("total_bytes", 0L)
        val used = prefs.getLong("used_bytes", 0L)
        val free = prefs.getLong("free_bytes", 0L)
        return if (total > 0) StorageStats(totalBytes = total, usedBytes = used, freeBytes = free)
        else StorageStats()
    }

    private fun getCachedJunkSnapshot(): Pair<Long?, Int> {
        val bytes = prefs.getLong("last_junk_bytes", -1L)
        val count = prefs.getInt("last_junk_count", 0)
        return if (bytes >= 0L) bytes to count.coerceAtLeast(0) else null to 0
    }

    private val _uiState = MutableStateFlow(
        getCachedJunkSnapshot().let { (junkBytes, junkCount) ->
            val cached = getCachedStats()
            val hasStorageStats = cached.totalBytes > 0
            val usedPct = if (hasStorageStats) (cached.usedBytes.toDouble() / cached.totalBytes.toDouble() * 100).toInt() else 0
            val score = if (hasStorageStats) (100 - usedPct).coerceIn(10, 100) else 0
            val grade = if (!hasStorageStats) "Storage unavailable" else when {
                score >= 85 -> "A+ · Optimal"
                score >= 70 -> "B · Good"
                score >= 50 -> "C · Needs Optimization"
                else -> "D · Storage Critical"
            }
            HomeUiState(
                storageStats = cached,
                measuredJunkBytes = junkBytes,
                measuredJunkCount = junkCount,
                healthScore = score,
                healthGrade = grade
            )
        }
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun updateMeasuredJunk(bytes: Long?, count: Int) {
        val current = _uiState.value
        val safeCount = count.coerceAtLeast(0)
        val safeBytes = bytes?.coerceAtLeast(0L)
        if (current.measuredJunkBytes != safeBytes || current.measuredJunkCount != safeCount) {
            _uiState.value = current.copy(
                measuredJunkBytes = safeBytes,
                measuredJunkCount = safeCount,
                storageStats = current.storageStats.copy(junkEstimateBytes = safeBytes ?: 0L)
            )
        }
    }

    private data class RefreshSnapshot(
        val stats: StorageStats,
        val measuredJunkBytes: Long?,
        val measuredJunkCount: Int,
        val hasStorage: Boolean,
        val hasUsage: Boolean,
        val a11y: Boolean,
        val shizuku: Boolean
    )

    fun refreshStats() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            val snapshot = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val fetchedStats = StorageUtils.getStorageStats(app)
                val (junkBytes, junkCount) = getCachedJunkSnapshot()
                // Persist to warm-start cache on IO thread
                if (fetchedStats.totalBytes > 0) {
                    prefs.edit()
                        .putLong("total_bytes", fetchedStats.totalBytes)
                        .putLong("used_bytes", fetchedStats.usedBytes)
                        .putLong("free_bytes", fetchedStats.freeBytes)
                        .apply()
                }
                RefreshSnapshot(
                    stats = fetchedStats.copy(junkEstimateBytes = junkBytes ?: 0L),
                    measuredJunkBytes = junkBytes,
                    measuredJunkCount = junkCount,
                    hasStorage = SafManager.hasAllFilesAccess(),
                    hasUsage = SafManager.hasUsageStatsPermission(app),
                    a11y = AppCleanerAccessibilityService.isAccessibilityServiceEnabled(app),
                    shizuku = ShizukuManager.isRunning()
                )
            }
            val stats = snapshot.stats
            val hasStorageStats = stats.totalBytes > 0
            val usedPercent = if (hasStorageStats) (stats.usedBytes.toDouble() / stats.totalBytes.toDouble() * 100).toInt() else 0
            val score = if (hasStorageStats) (100 - usedPercent).coerceIn(10, 100) else 0
            val grade = if (!hasStorageStats) "Storage unavailable" else when {
                score >= 85 -> "A+ · Optimal"
                score >= 70 -> "B · Good"
                score >= 50 -> "C · Needs Optimization"
                else -> "D · Storage Critical"
            }

            _uiState.value = HomeUiState(
                storageStats = stats,
                measuredJunkBytes = snapshot.measuredJunkBytes,
                measuredJunkCount = snapshot.measuredJunkCount,
                healthScore = score,
                healthGrade = grade,
                hasAllFilesAccess = snapshot.hasStorage,
                hasUsageStatsAccess = snapshot.hasUsage,
                isAccessibilityEnabled = snapshot.a11y,
                isShizukuRunning = snapshot.shizuku,
                isRefreshing = false
            )
        }
    }
}
