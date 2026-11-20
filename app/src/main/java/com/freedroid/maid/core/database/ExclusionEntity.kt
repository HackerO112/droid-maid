package com.freedroid.maid.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "exclusions")
data class ExclusionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val pathOrPattern: String,
    val isRegex: Boolean = false,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
