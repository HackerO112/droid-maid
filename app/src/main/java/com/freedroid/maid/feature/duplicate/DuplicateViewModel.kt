package com.freedroid.maid.feature.duplicate

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.model.CleaningResult
import com.freedroid.maid.core.model.DuplicateFileItem
import com.freedroid.maid.core.model.DuplicateGroup
import com.freedroid.maid.core.model.FileCategory
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DuplicateUiState(
    val groups: List<DuplicateGroup> = emptyList(),
    val isScanning: Boolean = false,
    val hasScanned: Boolean = false,
    val isCleaning: Boolean = false,
    val scanProgressText: String = "",
    val filesExaminedCount: Int = 0,
    val candidatesCount: Int = 0,
    val selectedCategoryFilter: FileCategory? = null,
    val cleaningResult: CleaningResult? = null
) {
    val totalWastedBytes: Long
        get() = groups.sumOf { it.wastedBytes }

    val selectedBytes: Long
        get() = groups.sumOf { it.selectedBytes }

    val selectedCount: Int
        get() = groups.flatMap { it.files }.count { it.isSelectedForDeletion }
}

class DuplicateViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database

    private val _uiState = MutableStateFlow(DuplicateUiState())
    val uiState: StateFlow<DuplicateUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
    private var cleanJob: Job? = null

    fun startScan() {
        if (_uiState.value.isScanning) return
        scanJob?.cancel()

        scanJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isScanning = true,
                hasScanned = false,
                groups = emptyList(),
                cleaningResult = null,
                scanProgressText = "Gathering files by size..."
            )

            val duplicateGroups = withContext(Dispatchers.IO) {
                val root = Environment.getExternalStorageDirectory() ?: return@withContext emptyList()
                val sizeMap = mutableMapOf<Long, MutableList<File>>()
                var filesCount = 0

                // Stage 1: Traverse and group by size
                val targetFolders = listOf("DCIM", "Pictures", "Download", "Documents", "Music", "Movies")
                for (folderName in targetFolders) {
                    if (!isActive) return@withContext emptyList()
                    val folder = File(root, folderName)
                    if (!folder.exists() || !folder.isDirectory) continue

                    folder.walkTopDown().maxDepth(5).forEach { file ->
                        if (!isActive) return@withContext emptyList()
                        if (file.isFile && file.length() > 4096) { // Skip empty / tiny files (< 4KB)
                            filesCount++
                            val list = sizeMap.getOrPut(file.length()) { mutableListOf() }
                            list.add(file)
                        }
                    }
                }

                // Stage 2: Exclude files that have unique sizes
                val candidates = sizeMap.filter { it.value.size > 1 }
                val totalCandidates = candidates.values.sumOf { it.size }

                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        scanProgressText = "Fast sampling $totalCandidates candidate files...",
                        filesExaminedCount = filesCount,
                        candidatesCount = totalCandidates
                    )
                }

                // Stage 3: Two-Stage Fast-Hash (Head + Tail 16KB) to discard false collisions instantly
                val partialHashMap = mutableMapOf<Pair<Long, String>, MutableList<File>>()
                var sampledCount = 0
                for ((size, files) in candidates) {
                    for (file in files) {
                        if (!isActive) return@withContext emptyList()
                        val partial = StorageUtils.computePartialHash(file) { !isActive }
                        if (partial != null) {
                            partialHashMap.getOrPut(Pair(size, partial)) { mutableListOf() }.add(file)
                        }
                        sampledCount++
                        if (sampledCount % 20 == 0) {
                            withContext(Dispatchers.Main) {
                                _uiState.value = _uiState.value.copy(
                                    scanProgressText = "Fast sampling $sampledCount / $totalCandidates files..."
                                )
                            }
                        }
                    }
                }

                val confirmedCollisions = partialHashMap.filter { it.value.size > 1 }
                val collisionTotal = confirmedCollisions.values.sumOf { it.size }

                withContext(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        scanProgressText = "Cryptographic SHA-256 verification on $collisionTotal confirmed matches...",
                        candidatesCount = collisionTotal
                    )
                }

                // Stage 4: Compute full SHA-256 ONLY on confirmed partial collisions
                val hashMap = mutableMapOf<String, MutableList<File>>()
                var hashedCount = 0
                for ((_, files) in confirmedCollisions) {
                    for (file in files) {
                        if (!isActive) return@withContext emptyList()
                        val hash = StorageUtils.computeSha256(file) { !isActive }
                        if (hash != null) {
                            val list = hashMap.getOrPut(hash) { mutableListOf() }
                            list.add(file)
                        }
                        hashedCount++
                        if (hashedCount % 5 == 0) {
                            withContext(Dispatchers.Main) {
                                _uiState.value = _uiState.value.copy(
                                    scanProgressText = "Verified $hashedCount / $collisionTotal files..."
                                )
                            }
                        }
                    }
                }

                // Stage 5: Construct DuplicateGroup objects with keep-original recommendation
                val results = mutableListOf<DuplicateGroup>()
                for ((hash, files) in hashMap) {
                    if (files.size > 1) {
                        // Original recommendation: prefer older modification time or DCIM location
                        val sorted = files.sortedWith(
                            compareBy(
                                { !it.absolutePath.contains("DCIM", ignoreCase = true) },
                                { it.lastModified() }
                            )
                        )
                        val items = sorted.mapIndexed { index, file ->
                            val isOriginal = index == 0
                            DuplicateFileItem(
                                path = file.absolutePath,
                                name = file.name,
                                size = file.length(),
                                lastModified = file.lastModified(),
                                sha256 = hash,
                                isOriginalRecommendation = isOriginal,
                                isSelectedForDeletion = !isOriginal // Auto select redundant copies
                            )
                        }
                        results.add(
                            DuplicateGroup(
                                sha256 = hash,
                                fileSize = files.first().length(),
                                files = items
                            )
                        )
                    }
                }
                results.sortedByDescending { it.wastedBytes }
            }

            _uiState.value = _uiState.value.copy(
                isScanning = false,
                hasScanned = true,
                groups = duplicateGroups,
                scanProgressText = if (duplicateGroups.isEmpty()) "Scan complete. No duplicate files found." else "Finished. Found ${duplicateGroups.size} duplicate sets."
            )
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    fun toggleFileSelection(hash: String, path: String) {
        val updated = _uiState.value.groups.map { group ->
            if (group.sha256 == hash) {
                val newFiles = group.files.map { file ->
                    if (file.path == path) {
                        file.copy(isSelectedForDeletion = !file.isSelectedForDeletion)
                    } else file
                }
                group.copy(files = newFiles)
            } else group
        }
        _uiState.value = _uiState.value.copy(groups = updated)
    }

    fun selectAllDuplicates() {
        val updated = _uiState.value.groups.map { group ->
            val newFiles = group.files.map { file ->
                file.copy(isSelectedForDeletion = !file.isOriginalRecommendation)
            }
            group.copy(files = newFiles)
        }
        _uiState.value = _uiState.value.copy(groups = updated)
    }

    fun deselectAll() {
        val updated = _uiState.value.groups.map { group ->
            val newFiles = group.files.map { file ->
                file.copy(isSelectedForDeletion = false)
            }
            group.copy(files = newFiles)
        }
        _uiState.value = _uiState.value.copy(groups = updated)
    }

    fun cleanSelected() {
        if (_uiState.value.isCleaning) return
        cleanJob?.cancel()

        cleanJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCleaning = true)

            val toDelete = _uiState.value.groups.flatMap { group ->
                // Safety check: Never delete all files in a group
                val selectedInGroup = group.files.filter { it.isSelectedForDeletion }
                if (selectedInGroup.size == group.files.size) {
                    // Force keep the original recommendation
                    selectedInGroup.filter { !it.isOriginalRecommendation }
                } else {
                    selectedInGroup
                }
            }

            var freedBytes = 0L
            var successCount = 0
            var failCount = 0
            val errors = mutableListOf<String>()

            withContext(Dispatchers.IO) {
                for (item in toDelete) {
                    val file = item.file
                    val len = file.length()
                    val deleted = SafManager.deleteFileVerified(file)
                    if (deleted) {
                        freedBytes += len
                        successCount++
                    } else {
                        failCount++
                        errors.add("Failed to delete ${item.name}")
                    }
                }

                if (successCount > 0) {
                    db.cleaningDao().insertRecord(
                        CleaningRecordEntity(
                            operationType = "Duplicate Finder",
                            fileCount = successCount,
                            bytesFreed = freedBytes,
                            isSuccess = failCount == 0,
                            details = "Removed $successCount duplicate copies"
                        )
                    )
                }
            }

            // Remove deleted files from groups
            val remainingGroups = _uiState.value.groups.mapNotNull { group ->
                val remainingFiles = group.files.filter { file ->
                    !toDelete.any { it.path == file.path } || file.file.exists()
                }
                if (remainingFiles.size > 1) {
                    group.copy(files = remainingFiles)
                } else null
            }

            val result = CleaningResult(
                operationType = "Duplicate Cleanup",
                totalFilesAttempted = toDelete.size,
                successfulDeletions = successCount,
                failedDeletions = failCount,
                bytesFreed = freedBytes,
                errors = errors
            )

            _uiState.value = _uiState.value.copy(
                isCleaning = false,
                groups = remainingGroups,
                cleaningResult = result
            )
        }
    }

    fun dismissResult() {
        _uiState.value = _uiState.value.copy(cleaningResult = null)
    }
}
