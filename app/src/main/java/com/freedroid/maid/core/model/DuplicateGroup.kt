package com.freedroid.maid.core.model

import java.io.File

data class DuplicateFileItem(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val sha256: String,
    val isOriginalRecommendation: Boolean = false,
    val isSelectedForDeletion: Boolean = false
) {
    val file: File get() = File(path)
}

data class DuplicateGroup(
    val sha256: String,
    val fileSize: Long,
    val files: List<DuplicateFileItem>
) {
    val wastedBytes: Long
        get() = if (files.size > 1) fileSize * (files.size - 1) else 0L

    val selectedBytes: Long
        get() = files.filter { it.isSelectedForDeletion }.sumOf { it.size }
}
