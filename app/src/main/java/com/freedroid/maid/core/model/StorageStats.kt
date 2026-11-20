package com.freedroid.maid.core.model

data class StorageStats(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val documentsBytes: Long = 0L,
    val appsBytes: Long = 0L,
    val junkEstimateBytes: Long = 0L,
    val otherBytes: Long = 0L
) {
    val usedPercent: Float
        get() = if (totalBytes > 0) (usedBytes.toFloat() / totalBytes.toFloat()) else 0f

    val freePercent: Float
        get() = if (totalBytes > 0) (freeBytes.toFloat() / totalBytes.toFloat()) else 0f
}
