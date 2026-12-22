package com.freedroid.maid.feature.analyzer

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.core.model.FileCategory
import com.freedroid.maid.core.model.StorageItem
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SortMode {
    SIZE_DESC,
    SIZE_ASC,
    NAME_ASC,
    DATE_DESC
}

data class AnalyzerUiState(
    val currentDirectory: File = Environment.getExternalStorageDirectory() ?: File("/sdcard"),
    val breadcrumbs: List<File> = emptyList(),
    val items: List<StorageItem> = emptyList(),
    val largestFiles: List<StorageItem> = emptyList(),
    val categoryTotals: Map<FileCategory, Long> = emptyMap(),
    val isScanning: Boolean = false,
    val searchQuery: String = "",
    val sortMode: SortMode = SortMode.SIZE_DESC,
    val reportExportedPath: String? = null
)

class StorageAnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AnalyzerUiState())
    val uiState: StateFlow<AnalyzerUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun refreshCurrentDirectory() {
        loadDirectory(_uiState.value.currentDirectory)
    }

    fun navigateToDirectory(directory: File) {
        if (!directory.exists() || !directory.isDirectory) return
        loadDirectory(directory)
    }

    fun navigateUp(): Boolean {
        val current = _uiState.value.currentDirectory
        val parent = current.parentFile
        val root = Environment.getExternalStorageDirectory()
        if (parent != null && (current != root && current.path != "/sdcard")) {
            loadDirectory(parent)
            return true
        }
        return false
    }

    fun setSortMode(sortMode: SortMode) {
        _uiState.value = _uiState.value.copy(sortMode = sortMode)
        applySortingAndFiltering()
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applySortingAndFiltering()
    }

    private fun loadDirectory(directory: File) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isScanning = true,
                currentDirectory = directory,
                breadcrumbs = generateBreadcrumbs(directory)
            )

            val (itemsList, largest, categorySums) = withContext(Dispatchers.IO) {
                val files = directory.listFiles() ?: emptyArray()
                val result = mutableListOf<StorageItem>()
                val catMap = mutableMapOf<FileCategory, Long>()

                for (f in files) {
                    val isDir = f.isDirectory
                    val size = if (isDir) {
                        val (folderSize, _) = StorageUtils.calculateFolderSize(f)
                        folderSize
                    } else {
                        f.length()
                    }
                    val cat = StorageUtils.getFileCategory(f)
                    catMap[cat] = (catMap[cat] ?: 0L) + size

                    val childCount = if (isDir) (f.listFiles()?.size ?: 0) else 0

                    result.add(
                        StorageItem(
                            name = f.name,
                            path = f.absolutePath,
                            isDirectory = isDir,
                            size = size,
                            childCount = childCount,
                            lastModified = f.lastModified(),
                            category = cat,
                            mimeType = StorageUtils.getMimeType(f)
                        )
                    )
                }

                val largestList = result.filter { !it.isDirectory }
                    .sortedByDescending { it.size }
                    .take(10)

                Triple(result, largestList, catMap)
            }

            _rawItems = itemsList
            _uiState.value = _uiState.value.copy(
                items = sortAndFilterItems(itemsList, _uiState.value.sortMode, _uiState.value.searchQuery),
                largestFiles = largest,
                categoryTotals = categorySums,
                isScanning = false
            )
        }
    }

    private var _rawItems: List<StorageItem> = emptyList()

    private fun applySortingAndFiltering() {
        val sorted = sortAndFilterItems(_rawItems, _uiState.value.sortMode, _uiState.value.searchQuery)
        _uiState.value = _uiState.value.copy(items = sorted)
    }

    private fun sortAndFilterItems(
        list: List<StorageItem>,
        sortMode: SortMode,
        query: String
    ): List<StorageItem> {
        val filtered = if (query.isBlank()) {
            list
        } else {
            list.filter { it.name.contains(query, ignoreCase = true) }
        }

        return when (sortMode) {
            SortMode.SIZE_DESC -> filtered.sortedByDescending { it.size }
            SortMode.SIZE_ASC -> filtered.sortedBy { it.size }
            SortMode.NAME_ASC -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
            SortMode.DATE_DESC -> filtered.sortedByDescending { it.lastModified }
        }
    }

    private fun generateBreadcrumbs(dir: File): List<File> {
        val list = mutableListOf<File>()
        var curr: File? = dir
        while (curr != null) {
            list.add(0, curr)
            if (curr.path == "/storage/emulated/0" || curr.path == "/sdcard" || curr.parentFile == null) {
                break
            }
            curr = curr.parentFile
        }
        return list
    }

    fun exportScanReport() {
        viewModelScope.launch {
            val reportFile = withContext(Dispatchers.IO) {
                val dir = getApplication<Application>().getExternalFilesDir(null) ?: getApplication<Application>().filesDir
                val file = File(dir, "StorageReport_${System.currentTimeMillis()}.txt")
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val sb = StringBuilder()
                sb.append("=== DROID MAID STORAGE REPORT ===\n")
                sb.append("Generated: ${dateFormat.format(Date())}\n")
                sb.append("Directory: ${_uiState.value.currentDirectory.absolutePath}\n")
                sb.append("Total Items: ${_uiState.value.items.size}\n\n")

                sb.append("--- Category Breakdown ---\n")
                _uiState.value.categoryTotals.forEach { (cat, bytes) ->
                    sb.append("${cat.displayName}: ${StorageUtils.formatBytes(bytes)}\n")
                }

                sb.append("\n--- Top Largest Files ---\n")
                _uiState.value.largestFiles.forEach { item ->
                    sb.append("${item.name} (${StorageUtils.formatBytes(item.size)}) -> ${item.path}\n")
                }

                sb.append("\n--- Directory Contents ---\n")
                _uiState.value.items.forEach { item ->
                    sb.append("[${if (item.isDirectory) "DIR" else "FILE"}] ${item.name} | ${StorageUtils.formatBytes(item.size)} | ${item.path}\n")
                }

                file.writeText(sb.toString())
                file.absolutePath
            }
            _uiState.value = _uiState.value.copy(reportExportedPath = reportFile)
        }
    }

    fun dismissReportDialog() {
        _uiState.value = _uiState.value.copy(reportExportedPath = null)
    }
}
