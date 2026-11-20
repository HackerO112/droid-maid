package com.freedroid.maid.core.model

import java.io.File

data class BurstPhotoItem(
    val id: String,
    val path: String,
    val name: String,
    val size: Long,
    val dateTaken: Long,
    val isOriginalRecommendation: Boolean,
    val isSelectedForDeletion: Boolean
) {
    val file: File get() = File(path)
}

data class BurstPhotoGroup(
    val id: String,
    val timestamp: Long,
    val photos: List<BurstPhotoItem>
) {
    val wastedBytes: Long
        get() = photos.filter { it.isSelectedForDeletion }.sumOf { it.size }

    val totalBytes: Long
        get() = photos.sumOf { it.size }
}
