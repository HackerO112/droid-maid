package com.freedroid.maid.core.model

import android.net.Uri

enum class MediaCleanupType(val title: String) {
    LARGE_IMAGES("Large Images"),
    LARGE_VIDEOS("Large Videos"),
    SCREENSHOTS("Screenshots"),
    OLD_DOWNLOADS("Downloads"),
    MESSENGER_MEDIA("WhatsApp & Telegram"),
    BURST_PHOTOS("Burst Sequences")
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
    val isSelected: Boolean = false,
    val subtitle: String? = null
)
