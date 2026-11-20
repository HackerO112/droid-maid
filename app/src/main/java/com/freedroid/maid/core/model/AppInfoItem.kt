package com.freedroid.maid.core.model

import android.graphics.drawable.Drawable

data class AppInfoItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val apkSize: Long = 0L,
    val dataSize: Long = 0L,
    val cacheSize: Long = 0L,
    val totalSize: Long = 0L,
    val firstInstallTime: Long = 0L,
    val lastUpdateTime: Long = 0L,
    val icon: Drawable? = null,
    val sourceDir: String? = null
)
