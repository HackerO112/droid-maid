package com.freedroid.maid.core.model

import java.io.File

enum class FileCategory(val displayName: String) {
    DIRECTORY("Folders"),
    IMAGE("Images"),
    VIDEO("Videos"),
    AUDIO("Audio"),
    DOCUMENT("Documents"),
    ARCHIVE("Archives"),
    APK("Installation Packages"),
    OTHER("Other Files")
}

data class StorageItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val childCount: Int = 0,
    val lastModified: Long = 0L,
    val category: FileCategory = FileCategory.OTHER,
    val mimeType: String? = null
) {
    val file: File get() = File(path)
}
