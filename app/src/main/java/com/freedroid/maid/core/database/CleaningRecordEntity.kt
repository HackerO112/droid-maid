package com.freedroid.maid.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cleaning_records")
data class CleaningRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val operationType: String,
    val fileCount: Int,
    val bytesFreed: Long,
    val isSuccess: Boolean,
    val details: String = ""
)
