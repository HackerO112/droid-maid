package com.freedroid.maid.feature.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database

    val records: StateFlow<List<CleaningRecordEntity>> = db.cleaningDao()
        .getAllRecords()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalFreed: StateFlow<Long?> = db.cleaningDao()
        .getTotalBytesFreed()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    private val _exportedFilePath = MutableStateFlow<String?>(null)
    val exportedFilePath: StateFlow<String?> = _exportedFilePath.asStateFlow()

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.cleaningDao().clearAll()
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.cleaningDao().deleteRecord(id)
        }
    }

    fun exportHistory() {
        viewModelScope.launch {
            val list = records.value
            val exportFile = withContext(Dispatchers.IO) {
                val dir = getApplication<Application>().getExternalFilesDir(null) ?: getApplication<Application>().filesDir
                val file = File(dir, "CleaningHistory_${System.currentTimeMillis()}.txt")
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val sb = StringBuilder()
                sb.append("=== DROID MAID CLEANING HISTORY ===\n")
                sb.append("Total Lifetime Reclaimed: ${StorageUtils.formatBytes(totalFreed.value ?: 0L)}\n\n")

                for (r in list) {
                    sb.append("[${dateFormat.format(Date(r.timestamp))}] ${r.operationType}\n")
                    sb.append("  Files Cleaned: ${r.fileCount}\n")
                    sb.append("  Bytes Freed: ${StorageUtils.formatBytes(r.bytesFreed)}\n")
                    sb.append("  Status: ${if (r.isSuccess) "SUCCESS" else "PARTIAL/FAILED"}\n")
                    sb.append("  Details: ${r.details}\n\n")
                }
                file.writeText(sb.toString())
                file.absolutePath
            }
            _exportedFilePath.value = exportFile
        }
    }

    fun dismissExportDialog() {
        _exportedFilePath.value = null
    }
}
