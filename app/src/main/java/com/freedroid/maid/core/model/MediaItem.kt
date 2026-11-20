package com.freedroid.maid.core.model

import android.net.Uri

enum class MediaCleanupType(val title: String) {
    LARGE_IMAGES("Large Images (>5MB)"),
    LARGE_VIDEOS("Large Videos (>50MB)"),
    SCREENSHOTS("Screenshots"),
    OLD_DOWNLOADS("Old Downloads (>30 Days)")
}

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val name: String,
    val size: Long,
    val mimeType: String,
    val dateAdded: Long,
    val width: Int = 0,
    val height: Int = 0,
    val cleanupType: MediaCleanupType,
    val isSelected: Boolean = false
)
