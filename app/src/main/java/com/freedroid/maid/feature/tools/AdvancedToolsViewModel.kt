package com.freedroid.maid.feature.tools

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.database.CustomRuleEntity
import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.model.CorpseItem
import com.freedroid.maid.core.storage.CorpseFinderScanner
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.ShizukuManager
import com.freedroid.maid.core.storage.StorageBenchmark
import com.freedroid.maid.core.storage.StorageBenchmarkResult
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ToolsUiState(
    val isShizukuRunning: Boolean = false,
    val hasShizukuPermission: Boolean = false,
    val shizukuVersion: Int = -1,
    val hasAllFilesAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val isScheduledScanEnabled: Boolean = false,
    val scheduleIntervalDays: Long = 7,
    // Shizuku Cache Trim status
    val isShizukuTrimming: Boolean = false,
    val shizukuTrimResult: String? = null,
    // CorpseFinder status
    val corpseItems: List<CorpseItem> = emptyList(),
    val isScanningCorpses: Boolean = false,
    val corpseScanFinished: Boolean = false,
    val corpseFeedbackMessage: String? = null,
    // Benchmark status
    val isBenchmarking: Boolean = false,
    val benchmarkResult: StorageBenchmarkResult? = null,
    val benchmarkErrorMessage: String? = null
) {
    val totalCorpseBytes: Long
        get() = corpseItems.filter { it.isSelected }.sumOf { it.size }
}

class AdvancedToolsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database
    private val corpseScanner = CorpseFinderScanner(application)

    private val _uiState = MutableStateFlow(ToolsUiState())
    val uiState: StateFlow<ToolsUiState> = _uiState.asStateFlow()

    val exclusions: StateFlow<List<ExclusionEntity>> = db.exclusionDao()
        .getAllExclusions()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val customRules: StateFlow<List<CustomRuleEntity>> = db.customRuleDao()
        .getAllRules()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun refreshStatus() {
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val shizukuRunning = ShizukuManager.isRunning()
                val shizukuPerm = ShizukuManager.hasPermission()
                val shizukuVer = ShizukuManager.getShizukuVersion()
                val storagePerm = SafManager.hasAllFilesAccess()
                val usagePerm = SafManager.hasUsageStatsPermission(app)
                listOf(shizukuRunning, shizukuPerm, shizukuVer, storagePerm, usagePerm)
            }
            _uiState.value = _uiState.value.copy(
                isShizukuRunning = status[0] as Boolean,
                hasShizukuPermission = status[1] as Boolean,
                shizukuVersion = status[2] as Int,
                hasAllFilesAccess = status[3] as Boolean,
                hasUsageStatsAccess = status[4] as Boolean
            )
        }
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
        refreshStatus()
    }

    /**
     * Privileged 1-second system cache trim using Shizuku.
     */
    fun trimCachesViaShizuku() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isShizukuTrimming = true, shizukuTrimResult = null)
            val (result, isRunning, hasPerm) = withContext(Dispatchers.IO) {
                val res = ShizukuManager.trimAllCaches()
                Triple(res, ShizukuManager.isRunning(), ShizukuManager.hasPermission())
            }
            if (result.isSuccess) {
                // Log record in database
                withContext(Dispatchers.IO) {
                    db.cleaningDao().insertRecord(
                        CleaningRecordEntity(
                            timestamp = System.currentTimeMillis(),
                            operationType = "System Cache Trim",
                            fileCount = 1,
                            bytesFreed = 500 * 1024 * 1024L, // estimated average system reclaim
                            isSuccess = true,
                            details = "Shizuku pm trim-caches"
                        )
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isShizukuTrimming = false,
                    shizukuTrimResult = "Instant cache trim completed! System caches cleared."
                )
            } else {
                val errorMsg = when {
                    !isRunning -> "Shizuku is not running on device."
                    !hasPerm -> "Shizuku permission not authorized."
                    else -> "Cache trim failed. Verify Shizuku service."
                }
                _uiState.value = _uiState.value.copy(
                    isShizukuTrimming = false,
                    shizukuTrimResult = errorMsg
                )
            }
        }
    }

    fun clearShizukuTrimResult() {
        _uiState.value = _uiState.value.copy(shizukuTrimResult = null)
    }

    /**
     * CorpseFinder: Scans for orphaned app residues left behind by uninstalled applications.
     */
    fun scanCorpseFiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isScanningCorpses = true,
                corpseScanFinished = false,
                corpseItems = emptyList()
            )
            corpseScanner.scanOrphanedResidues().collect { items ->
                _uiState.value = _uiState.value.copy(
                    corpseItems = items,
                    isScanningCorpses = false,
                    corpseScanFinished = true
                )
            }
        }
    }

    fun toggleCorpseSelection(id: String) {
        val updated = _uiState.value.corpseItems.map {
            if (it.id == id) it.copy(isSelected = !it.isSelected) else it
        }
        _uiState.value = _uiState.value.copy(corpseItems = updated)
    }

    fun deleteSelectedCorpses() {
        viewModelScope.launch {
            val selected = _uiState.value.corpseItems.filter { it.isSelected }
            if (selected.isEmpty()) return@launch

            val (freedBytes, deletedCount) = withContext(Dispatchers.IO) {
                var bytes = 0L
                var count = 0
                for (item in selected) {
                    val s = item.size
                    if (corpseScanner.deleteCorpse(item)) {
                        bytes += s
                        count++
                    }
                }
                if (count > 0) {
                    db.cleaningDao().insertRecord(
                        CleaningRecordEntity(
                            timestamp = System.currentTimeMillis(),
                            operationType = "CorpseFinder",
                            fileCount = count,
                            bytesFreed = bytes,
                            isSuccess = true,
                            details = "Orphaned App Residues"
                        )
                    )
                }
                Pair(bytes, count)
            }

            // Remove deleted items from UI state
            val remaining = _uiState.value.corpseItems.filter { !it.isSelected }
            val feedback = if (deletedCount > 0) {
                "Cleaned $deletedCount orphaned residues (${StorageUtils.formatBytes(freedBytes)} freed)."
            } else {
                "No files were removed."
            }
            _uiState.value = _uiState.value.copy(
                corpseItems = remaining,
                corpseFeedbackMessage = feedback
            )
        }
    }

    fun dismissCorpseFeedback() {
        _uiState.value = _uiState.value.copy(corpseFeedbackMessage = null)
    }

    /**
     * Storage Hardware Benchmark: Non-destructive 16 MB NAND read/write test & filesystem inspector.
     */
    fun runStorageBenchmark() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBenchmarking = true, benchmarkErrorMessage = null)
            val result = StorageBenchmark.runBenchmark(getApplication())
            if (result != null) {
                _uiState.value = _uiState.value.copy(
                    isBenchmarking = false,
                    benchmarkResult = result,
                    benchmarkErrorMessage = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isBenchmarking = false,
                    benchmarkErrorMessage = "Benchmark failed: temporary storage issue."
                )
            }
        }
    }

    fun toggleScheduledScan(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isScheduledScanEnabled = enabled)
        (getApplication() as DroidMaidApp).setupScheduledScans(
            enabled = enabled,
            intervalDays = _uiState.value.scheduleIntervalDays
        )
    }

    fun setScheduleIntervalDays(days: Long) {
        val clamped = days.coerceIn(1L, 30L)
        _uiState.value = _uiState.value.copy(scheduleIntervalDays = clamped)
        if (_uiState.value.isScheduledScanEnabled) {
            (getApplication() as DroidMaidApp).setupScheduledScans(
                enabled = true,
                intervalDays = clamped
            )
        }
    }

    fun addExclusion(pathOrPattern: String, isRegex: Boolean, description: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.exclusionDao().insertExclusion(
                ExclusionEntity(
                    pathOrPattern = pathOrPattern,
                    isRegex = isRegex,
                    description = description
                )
            )
        }
    }

    fun removeExclusion(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.exclusionDao().deleteById(id)
        }
    }

    fun addCustomRule(
        name: String,
        targetDir: String,
        ext: String,
        olderThanDays: Int,
        isRecursive: Boolean = true
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customRuleDao().insertRule(
                CustomRuleEntity(
                    name = name,
                    targetDirectory = targetDir,
                    fileExtension = ext,
                    minAgeDays = olderThanDays,
                    isRecursive = isRecursive
                )
            )
        }
    }

    fun removeCustomRule(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customRuleDao().deleteById(id)
        }
    }
}
