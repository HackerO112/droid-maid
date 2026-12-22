package com.freedroid.maid.core.model

import java.io.File

/**
 * Represents an orphaned residue directory left behind on storage
 * after an application has been uninstalled from Android.
 */
data class CorpseItem(
    val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val fileCount: Int,
    val suspectedPackage: String,
    val lastModified: Long,
    val isSelected: Boolean = false
) {
    val file: File get() = File(path)
}
