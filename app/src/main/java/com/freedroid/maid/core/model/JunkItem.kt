package com.freedroid.maid.core.model

import java.io.File

enum class JunkCategory(val displayName: String, val description: String) {
    EMPTY_DIRECTORIES("Empty Directories", "Folders with no files or contents"),
    CACHE_FILES("Cache & Temp Files", "Temporary cache and scratch files"),
    LOG_FILES("Log Files", "Application and system log records"),
    THUMBNAIL_CACHE("Thumbnail Caches", "Outdated image and media preview caches"),
    OBSOLETE_APK("Obsolete APKs", "Already installed or leftover package files"),
    APP_LEFTOVERS("App Leftovers", "Orphaned folders and files from uninstalled apps"),
    CUSTOM_RULES("Custom Rules", "Files matched by user-defined scan rules")
}

data class JunkItem(
    val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val category: JunkCategory,
    val isDirectory: Boolean = false,
    val isSelected: Boolean = true,
    val mimeType: String? = null
) {
    val file: File get() = File(path)
}
