package com.freedroid.maid.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_rules")
data class CustomRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val targetDirectory: String,
    val fileExtension: String,
    val minAgeDays: Int = 0,
    val isRecursive: Boolean = true,
    val isEnabled: Boolean = true
)
