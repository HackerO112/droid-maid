package com.freedroid.maid.feature.tools

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CustomRuleEntity
import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.ShizukuManager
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
    val scheduleIntervalDays: Long = 7
)

class AdvancedToolsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database

    private val _uiState = MutableStateFlow(ToolsUiState())
    val uiState: StateFlow<ToolsUiState> = _uiState.asStateFlow()

    val exclusions: StateFlow<List<ExclusionEntity>> = db.exclusionDao()
        .getAllExclusions()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val customRules: StateFlow<List<CustomRuleEntity>> = db.customRuleDao()
        .getAllRules()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    init {
        refreshStatus()
    }

    fun refreshStatus() {
        val app = getApplication<Application>()
        val shizukuRunning = ShizukuManager.isRunning()
        val shizukuPerm = ShizukuManager.hasPermission()
        val shizukuVer = ShizukuManager.getShizukuVersion()
        val storagePerm = SafManager.hasAllFilesAccess()
        val usagePerm = SafManager.hasUsageStatsPermission(app)

        _uiState.value = _uiState.value.copy(
            isShizukuRunning = shizukuRunning,
            hasShizukuPermission = shizukuPerm,
            shizukuVersion = shizukuVer,
            hasAllFilesAccess = storagePerm,
            hasUsageStatsAccess = usagePerm
        )
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
        refreshStatus()
    }

    fun toggleScheduledScan(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isScheduledScanEnabled = enabled)
        (getApplication() as DroidMaidApp).setupScheduledScans(
            enabled = enabled,
            intervalDays = _uiState.value.scheduleIntervalDays
        )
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
        minAgeDays: Int,
        isRecursive: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            db.customRuleDao().insertRule(
                CustomRuleEntity(
                    name = name,
                    targetDirectory = targetDir,
                    fileExtension = ext,
                    minAgeDays = minAgeDays,
                    isRecursive = isRecursive,
                    isEnabled = true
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
