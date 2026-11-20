package com.freedroid.maid.core.model

data class CleaningResult(
    val operationType: String,
    val totalFilesAttempted: Int,
    val successfulDeletions: Int,
    val failedDeletions: Int,
    val bytesFreed: Long,
    val errors: List<String> = emptyList(),
    val isComplete: Boolean = true
)
