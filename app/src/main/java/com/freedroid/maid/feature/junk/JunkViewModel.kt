package com.freedroid.maid.feature.junk

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.model.CleaningResult
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.model.JunkItem
import com.freedroid.maid.core.model.ScanProgress
import com.freedroid.maid.core.storage.FileSystemScanner
import com.freedroid.maid.core.storage.SafManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class JunkUiState(
    val progress: ScanProgress = ScanProgress(),
    val items: List<JunkItem> = emptyList(),
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val isCleaning: Boolean = false,
    val cleaningResult: CleaningResult? = null,
    val selectedItemForPreview: JunkItem? = null
) {
    val totalFoundBytes: Long
        get() = items.sumOf { it.size }

    val selectedBytes: Long
        get() = items.filter { it.isSelected }.sumOf { it.size }

    val selectedCount: Int
        get() = items.count { it.isSelected }

    val groupedItems: Map<JunkCategory, List<JunkItem>>
        get() = items.groupBy { it.category }
}

class JunkViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database
    private val scanner = FileSystemScanner(application)

    private val _uiState = MutableStateFlow(JunkUiState())
    val uiState: StateFlow<JunkUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
    private var cleanJob: Job? = null

    fun startScan() {
        if (_uiState.value.isScanning) return
        scanJob?.cancel()

        scanJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isScanning = true,
                hasScanned = false,
                cleaningResult = null,
                items = emptyList()
            )

            val exclusions = withContext(Dispatchers.IO) {
                db.exclusionDao().getExclusionsList()
            }
            val customRules = withContext(Dispatchers.IO) {
                db.customRuleDao().getActiveRules()
            }

            withContext(Dispatchers.IO) {
                scanner.scanJunkFiles(exclusions, customRules).collect { (progress, items) ->
                    _uiState.value = _uiState.value.copy(
                        progress = progress,
                        items = items,
                        isScanning = progress.isScanning,
                        hasScanned = !progress.isScanning
                    )
                }
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _uiState.value = _uiState.value.copy(
            isScanning = false,
            progress = _uiState.value.progress.copy(isScanning = false)
        )
    }

    fun toggleSelectAll(select: Boolean) {
        val updated = _uiState.value.items.map { it.copy(isSelected = select) }
        _uiState.value = _uiState.value.copy(items = updated)
    }

    fun toggleCategory(category: JunkCategory, select: Boolean) {
        val updated = _uiState.value.items.map {
            if (it.category == category) it.copy(isSelected = select) else it
        }
        _uiState.value = _uiState.value.copy(items = updated)
    }

    fun toggleItem(itemId: String) {
        val updated = _uiState.value.items.map {
            if (it.id == itemId) it.copy(isSelected = !it.isSelected) else it
        }
        _uiState.value = _uiState.value.copy(items = updated)
    }

    fun setPreviewItem(item: JunkItem?) {
        _uiState.value = _uiState.value.copy(selectedItemForPreview = item)
    }

    fun cleanSelected() {
        if (_uiState.value.isCleaning) return
        cleanJob?.cancel()

        cleanJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCleaning = true)

            val toClean = _uiState.value.items.filter { it.isSelected }
            var freedBytes = 0L
            var successCount = 0
            var failCount = 0
            val errors = mutableListOf<String>()

            withContext(Dispatchers.IO) {
                for (item in toClean) {
                    val file = item.file
                    val length = if (item.isDirectory) item.size else file.length()
                    val deleted = SafManager.deleteFileVerified(file)
                    if (deleted) {
                        freedBytes += length
                        successCount++
                    } else {
                        failCount++
                        errors.add("Could not delete ${file.name}")
                    }
                }

                // Record into Room Database
                if (successCount > 0) {
                    db.cleaningDao().insertRecord(
                        CleaningRecordEntity(
                            operationType = "Junk Cleaner",
                            fileCount = successCount,
                            bytesFreed = freedBytes,
                            isSuccess = failCount == 0,
                            details = "Removed $successCount items"
                        )
                    )
                }
            }

            val remaining = _uiState.value.items.filter { !it.isSelected }
            val result = CleaningResult(
                operationType = "Junk Cleanup",
                totalFilesAttempted = toClean.size,
                successfulDeletions = successCount,
                failedDeletions = failCount,
                bytesFreed = freedBytes,
                errors = errors
            )

            _uiState.value = _uiState.value.copy(
                isCleaning = false,
                items = remaining,
                cleaningResult = result
            )
        }
    }

    fun dismissResult() {
        _uiState.value = _uiState.value.copy(cleaningResult = null)
    }
}
