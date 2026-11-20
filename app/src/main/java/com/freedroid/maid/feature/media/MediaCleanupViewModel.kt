package com.freedroid.maid.feature.media

import android.app.Application
import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.DroidMaidApp
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.model.CleaningResult
import com.freedroid.maid.core.model.MediaCleanupType
import com.freedroid.maid.core.model.MediaItem
import com.freedroid.maid.core.storage.MessengerScanner
import com.freedroid.maid.core.storage.PhotoCullerScanner
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class MediaCleanupUiState(
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val selectedTab: MediaCleanupType = MediaCleanupType.LARGE_IMAGES,
    val isCompressing: Boolean = false,
    val compressedResultPath: String? = null,
    val compressedSizeSavings: Long = 0L,
    val cleaningResult: CleaningResult? = null
) {
    val filteredItems: List<MediaItem>
        get() = items.filter { it.cleanupType == selectedTab }

    val selectedItems: List<MediaItem>
        get() = filteredItems.filter { it.isSelected }

    val selectedBytes: Long
        get() = selectedItems.sumOf { it.size }
}

class MediaCleanupViewModel(application: Application) : AndroidViewModel(application) {

    private val db = (application as DroidMaidApp).database
    private val messengerScanner = MessengerScanner(application)
    private val photoCullerScanner = PhotoCullerScanner(application)

    private val _uiState = MutableStateFlow(MediaCleanupUiState())
    val uiState: StateFlow<MediaCleanupUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadMedia()
    }

    fun setTab(type: MediaCleanupType) {
        _uiState.value = _uiState.value.copy(selectedTab = type)
    }

    fun loadMedia() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val mediaList = withContext(Dispatchers.IO) {
                val results = mutableListOf<MediaItem>()
                val context = getApplication<Application>()
                val resolver = context.contentResolver

                // 1. Query Images (>5MB or Screenshots)
                val imageProjection = arrayOf(
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.DISPLAY_NAME,
                    MediaStore.Images.Media.SIZE,
                    MediaStore.Images.Media.MIME_TYPE,
                    MediaStore.Images.Media.DATE_ADDED,
                    MediaStore.Images.Media.DATA
                )

                try {
                    resolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        imageProjection,
                        null,
                        null,
                        "${MediaStore.Images.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)

                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val name = cursor.getString(nameCol) ?: "image"
                            val size = cursor.getLong(sizeCol)
                            val mime = cursor.getString(mimeCol) ?: "image/jpeg"
                            val date = cursor.getLong(dateCol) * 1000L
                            val path = cursor.getString(dataCol) ?: ""
                            val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                            val isScreenshot = path.contains("screenshot", ignoreCase = true) ||
                                    name.contains("screenshot", ignoreCase = true)

                            if (isScreenshot) {
                                results.add(
                                    MediaItem(id, uri, path, name, size, mime, date, cleanupType = MediaCleanupType.SCREENSHOTS)
                                )
                            } else if (size > 5L * 1024 * 1024) { // Large image (> 5MB)
                                results.add(
                                    MediaItem(id, uri, path, name, size, mime, date, cleanupType = MediaCleanupType.LARGE_IMAGES)
                                )
                            }
                        }
                    }
                } catch (_: Exception) {}

                // 2. Query Videos (>50MB)
                val videoProjection = arrayOf(
                    MediaStore.Video.Media._ID,
                    MediaStore.Video.Media.DISPLAY_NAME,
                    MediaStore.Video.Media.SIZE,
                    MediaStore.Video.Media.MIME_TYPE,
                    MediaStore.Video.Media.DATE_ADDED,
                    MediaStore.Video.Media.DATA
                )

                try {
                    resolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        videoProjection,
                        null,
                        null,
                        "${MediaStore.Video.Media.DATE_ADDED} DESC"
                    )?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                        val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)

                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val name = cursor.getString(nameCol) ?: "video"
                            val size = cursor.getLong(sizeCol)
                            val mime = cursor.getString(mimeCol) ?: "video/mp4"
                            val date = cursor.getLong(dateCol) * 1000L
                            val path = cursor.getString(dataCol) ?: ""
                            val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                            if (size > 50L * 1024 * 1024) { // Large video (> 50MB)
                                results.add(
                                    MediaItem(id, uri, path, name, size, mime, date, cleanupType = MediaCleanupType.LARGE_VIDEOS)
                                )
                            }
                        }
                    }
                } catch (_: Exception) {}

                // 3. Scan Old Downloads (>30 Days)
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (downloadDir != null && downloadDir.exists() && downloadDir.isDirectory) {
                    val now = System.currentTimeMillis()
                    val thirtyDaysMillis = 30L * 86400000L

                    downloadDir.listFiles()?.forEach { file ->
                        if (file.isFile && (now - file.lastModified() > thirtyDaysMillis)) {
                            results.add(
                                MediaItem(
                                    id = file.hashCode().toLong(),
                                    uri = Uri.fromFile(file),
                                    path = file.absolutePath,
                                    name = file.name,
                                    size = file.length(),
                                    mimeType = StorageUtils.getMimeType(file),
                                    dateAdded = file.lastModified(),
                                    cleanupType = MediaCleanupType.OLD_DOWNLOADS
                                )
                            )
                        }
                    }
                }

                // 4. Scan WhatsApp & Telegram Messenger Media
                try {
                    val messengerItems = messengerScanner.scanMessengerMedia().firstOrNull() ?: emptyList()
                    for (item in messengerItems) {
                        results.add(
                            MediaItem(
                                id = item.path.hashCode().toLong(),
                                uri = Uri.fromFile(item.file),
                                path = item.path,
                                name = item.name,
                                size = item.size,
                                mimeType = StorageUtils.getMimeType(item.file),
                                dateAdded = item.lastModified,
                                cleanupType = MediaCleanupType.MESSENGER_MEDIA,
                                subtitle = "${item.type.title} • ${item.category.title}"
                            )
                        )
                    }
                } catch (_: Exception) {}

                // 5. Scan Burst Photo Sequences
                try {
                    val burstGroups = photoCullerScanner.scanBurstAndSimilarPhotos().firstOrNull() ?: emptyList()
                    for (group in burstGroups) {
                        for (photo in group.photos) {
                            results.add(
                                MediaItem(
                                    id = photo.path.hashCode().toLong(),
                                    uri = Uri.fromFile(photo.file),
                                    path = photo.path,
                                    name = photo.name,
                                    size = photo.size,
                                    mimeType = StorageUtils.getMimeType(photo.file),
                                    dateAdded = photo.dateTaken,
                                    cleanupType = MediaCleanupType.BURST_PHOTOS,
                                    isSelected = photo.isSelectedForDeletion,
                                    subtitle = if (photo.isOriginalRecommendation) "Best Shot (Preserve)" else "Redundant Burst Shot"
                                )
                            )
                        }
                    }
                } catch (_: Exception) {}

                results
            }

            _uiState.value = _uiState.value.copy(
                items = mediaList,
                isLoading = false
            )
        }
    }

    fun toggleItemSelection(id: Long) {
        val updated = _uiState.value.items.map {
            if (it.id == id) it.copy(isSelected = !it.isSelected) else it
        }
        _uiState.value = _uiState.value.copy(items = updated)
    }

    fun selectAllInTab(select: Boolean) {
        val currentTab = _uiState.value.selectedTab
        val updated = _uiState.value.items.map {
            if (it.cleanupType == currentTab) it.copy(isSelected = select) else it
        }
        _uiState.value = _uiState.value.copy(items = updated)
    }

    fun compressSelectedImages(qualityPercent: Int = 75, preserveOriginal: Boolean = true) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCompressing = true)

            val toCompress = _uiState.value.selectedItems.filter {
                it.cleanupType == MediaCleanupType.LARGE_IMAGES || it.cleanupType == MediaCleanupType.SCREENSHOTS
            }

            var totalOriginalBytes = 0L
            var totalCompressedBytes = 0L
            var savedPath: String? = null

            withContext(Dispatchers.IO) {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "DroidMaid_Compressed"
                )
                if (!outDir.exists()) outDir.mkdirs()

                for (item in toCompress) {
                    val originalFile = File(item.path)
                    if (!originalFile.exists() || !originalFile.canRead()) continue

                    val originalSize = originalFile.length()
                    totalOriginalBytes += originalSize

                    try {
                        val bitmap = BitmapFactory.decodeFile(originalFile.absolutePath)
                        if (bitmap != null) {
                            val targetFile = File(outDir, "cmp_${originalFile.nameWithoutExtension}.jpg")
                            FileOutputStream(targetFile).use { fos ->
                                bitmap.compress(Bitmap.CompressFormat.JPEG, qualityPercent.coerceIn(10, 100), fos)
                            }

                            val compressedSize = targetFile.length()
                            totalCompressedBytes += compressedSize
                            savedPath = outDir.absolutePath

                            if (!preserveOriginal && compressedSize < originalSize) {
                                originalFile.delete()
                            }
                        }
                    } catch (_: Exception) {}
                }
            }

            val savings = (totalOriginalBytes - totalCompressedBytes).coerceAtLeast(0L)
            _uiState.value = _uiState.value.copy(
                isCompressing = false,
                compressedResultPath = savedPath,
                compressedSizeSavings = savings
            )

            loadMedia()
        }
    }

    fun deleteSelectedMedia() {
        viewModelScope.launch {
            val toDelete = _uiState.value.selectedItems
            if (toDelete.isEmpty()) return@launch

            var success = 0
            var failed = 0
            var freedBytes = 0L

            withContext(Dispatchers.IO) {
                for (item in toDelete) {
                    try {
                        val file = File(item.path)
                        val s = file.length()
                        if (file.delete()) {
                            success++
                            freedBytes += s
                        } else {
                            failed++
                        }
                    } catch (_: Exception) {
                        failed++
                    }
                }

                if (success > 0) {
                    db.cleaningDao().insertRecord(
                        CleaningRecordEntity(
                            timestamp = System.currentTimeMillis(),
                            operationType = "Media Cleanup",
                            fileCount = success,
                            bytesFreed = freedBytes,
                            isSuccess = true,
                            details = _uiState.value.selectedTab.title
                        )
                    )
                }
            }

            _uiState.value = _uiState.value.copy(
                cleaningResult = CleaningResult(
                    operationType = "Media Cleanup",
                    totalFilesAttempted = success + failed,
                    successfulDeletions = success,
                    failedDeletions = failed,
                    bytesFreed = freedBytes
                )
            )

            loadMedia()
        }
    }

    fun dismissResult() {
        _uiState.value = _uiState.value.copy(cleaningResult = null, compressedResultPath = null)
    }
}
